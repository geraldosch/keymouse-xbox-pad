package br.com.tecladopad;

import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;

/** Junta teclado, mouse e toque na tela e calcula o estado do controle a cada passo. */
final class Engine {
    interface OnProfile { void changed(int profile); }

    static final int STEP_MS = 10;
    /** Toque muito rápido ainda fica apertado tempo suficiente para o jogo perceber. */
    static final int MIN_HOLD_MS = 50;
    static final int FOOT = 0, CAR = 1, PLANE = 2;
    static final String[] PROFILE_NAME = {"A pé", "Carro", "Avião"};

    final MouseStick mouse = new MouseStick();
    /** No avião o mouse pode mexer o analógico esquerdo (manche), parado onde você deixar. */
    private final MouseStick fly = new MouseStick();
    volatile boolean planeMouse = true;
    /** Teclas que vão direto para cada conjunto (1, 2 e 3 do teclado). */
    final int[] profileKeys = {8, 9, 10};
    private final Mapping[] maps = new Mapping[3];
    private int profile = FOOT;
    /** Tecla que só troca entre a pé e carro. */
    int switchKey = 115; // Caps Lock
    /** Tecla de entrar/sair do carro: aperta o botão dela e troca junto. -1 = desligado. */
    int carKey = 34; // F
    /** Se o F troca o conjunto de teclas sozinho. Desligado, ele só aperta o botão (Y). */
    volatile boolean carKeySwitches = true;
    OnProfile onProfile;

    private final Map<Integer, Integer> held = new HashMap<>(); // tecla -> botão
    private final Set<Integer> touched = new HashSet<>();
    private final long[] holdUntil = new long[Pad.COUNT];
    private long wheelFreeAt;
    private float dx, dy, tlx, tly, trx, try_;

    Engine(Mapping foot, Mapping car, Mapping plane) {
        maps[FOOT] = foot; maps[CAR] = car; maps[PLANE] = plane;
        fly.mode = MouseStick.HOLD;
    }

    synchronized Mapping mapping() { return maps[profile]; }
    synchronized Mapping mapping(int p) { return maps[p]; }
    synchronized int profile() { return profile; }

    synchronized void setMappings(Mapping foot, Mapping car, Mapping plane) {
        releaseAll();
        maps[FOOT] = foot;
        maps[CAR] = car;
        maps[PLANE] = plane;
    }

    synchronized void setProfile(int p) {
        if (p == profile) return;
        profile = p;
        fly.reset();
        // teclas que continuam seguradas passam a valer o botão do outro perfil (W segurado vira acelerar)
        for (Iterator<Map.Entry<Integer, Integer>> it = held.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<Integer, Integer> e = it.next();
            if (e.getKey() == carKey) continue;
            int t = maps[p].target(e.getKey());
            if (t < 0) it.remove(); else e.setValue(t);
        }
        if (onProfile != null) onProfile.changed(p);
    }

    synchronized boolean press(int input, long now) {
        for (int p = 0; p < 3; p++) if (input == profileKeys[p]) { setProfile(p); return true; }
        if (input == switchKey) { setProfile(profile == FOOT ? CAR : FOOT); return true; }
        int t = maps[profile].target(input);
        if (t < 0) return false;
        if (t == Pad.RECENTER) { fly.reset(); return true; }
        if (held.put(input, t) == null) holdUntil[t] = now + MIN_HOLD_MS;
        // F: a pé entra no carro; de carro ou avião, sai a pé
        if (input == carKey && carKeySwitches) setProfile(profile == FOOT ? CAR : FOOT);
        return true;
    }

    synchronized void release(int input) { held.remove(input); }

    synchronized void wheel(boolean up, long now) {
        int t = maps[profile].target(up ? Mapping.WHEEL_UP : Mapping.WHEEL_DOWN);
        if (t < 0 || now < wheelFreeAt) return;
        holdUntil[t] = now + MIN_HOLD_MS;
        wheelFreeAt = now + 2 * MIN_HOLD_MS;
    }

    synchronized void move(float x, float y) { dx += x; dy += y; }

    synchronized void touch(int target, boolean down, long now) {
        if (down) { if (touched.add(target)) holdUntil[target] = now + MIN_HOLD_MS; }
        else touched.remove(target);
    }

    synchronized void tap(int target, long now) { holdUntil[target] = now + 2 * MIN_HOLD_MS; }

    synchronized void touchStick(boolean left, float x, float y) {
        if (left) { tlx = x; tly = y; } else { trx = x; try_ = y; }
    }

    synchronized void releaseAll() {
        held.clear();
        touched.clear();
        Arrays.fill(holdUntil, 0);
        dx = dy = tlx = tly = trx = try_ = 0;
        mouse.reset();
        fly.reset();
    }

    private float forced = Float.NaN;

    /** Calibração: analógico direito fixo nesse valor para a direita, todo o resto solto. NaN = normal. */
    synchronized void force(float rx) { forced = rx; }

    synchronized void step(Pad.State s, long now) {
        if (!Float.isNaN(forced)) {
            Arrays.fill(s.on, false);
            s.lx = s.ly = s.ry = 0;
            s.rx = forced;
            return;
        }
        for (int i = 0; i < Pad.COUNT; i++) s.on[i] = now < holdUntil[i] || touched.contains(i);
        for (int t : held.values()) s.on[t] = true;
        if (s.on[Pad.SPECIAL]) s.on[Pad.LS] = s.on[Pad.RS] = true;
        boolean flying = profile == PLANE && planeMouse;
        if (flying) {
            fly.sensitivity = mouse.sensitivity;
            fly.minPush = mouse.minPush;
            fly.curve = mouse.curve;
            fly.invertY = mouse.invertY;
            fly.step(dx, dy, now);
            mouse.step(0, 0, now);
        } else mouse.step(dx, dy, now);
        dx = dy = 0;
        float lx = dir(s, Pad.LRIGHT) - dir(s, Pad.LLEFT), ly = dir(s, Pad.LDOWN) - dir(s, Pad.LUP);
        float n = (float) Math.hypot(lx, ly);
        if (n > 1) { lx /= n; ly /= n; }
        float rx = dir(s, Pad.RRIGHT) - dir(s, Pad.RLEFT), ry = dir(s, Pad.RDOWN) - dir(s, Pad.RUP);
        n = (float) Math.hypot(rx, ry);
        if (n > 1) { rx /= n; ry /= n; }
        s.lx = clamp(lx + tlx + (flying ? fly.outX : 0));
        s.ly = clamp(ly + tly + (flying ? fly.outY : 0));
        s.rx = clamp(rx + trx + (flying ? 0 : mouse.outX));
        s.ry = clamp(ry + try_ + (flying ? 0 : mouse.outY));
    }

    private static float dir(Pad.State s, int t) { return s.on[t] ? 1 : 0; }
    private static float clamp(float v) { return Math.max(-1, Math.min(1, v)); }
}
