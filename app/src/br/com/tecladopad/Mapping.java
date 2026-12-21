package br.com.tecladopad;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Liga cada tecla (ou botão do mouse) a um botão do controle. */
final class Mapping {
    static final int MOUSE_LEFT = 1001, MOUSE_RIGHT = 1002, MOUSE_MIDDLE = 1003, MOUSE_BACK = 1004, MOUSE_FORWARD = 1005,
            WHEEL_UP = 1010, WHEEL_DOWN = 1011;

    private final Map<Integer, Integer> map = new TreeMap<>();

    // códigos de tecla do Android
    private static final int W = 51, A = 29, S = 47, D = 32, F = 34, E = 33, Q = 45, V = 50, C = 31, H = 36, M = 41, T = 48,
            SHIFT = 59, CTRL = 113, G = 35, I = 37, J = 38, K = 39, L = 40,
            NUM8 = 152, NUM5 = 149, NUM4 = 148, NUM6 = 150, SPACE = 62, TAB = 61, ESC = 111, HOME = 122, UP = 19, DOWN = 20, LEFT = 21, RIGHT = 22;

    /** Padrão do GTA 6 (esquema Default do controle) com as teclas do GTA no PC. */
    static Mapping defaults(int profile) {
        Mapping m = new Mapping();
        int[][] d = profile == Engine.PLANE ? new int[][]{
                {W, Pad.RT}, {S, Pad.LT}, {A, Pad.X}, {D, Pad.B},                           // motor, leme
                {NUM8, Pad.LUP}, {NUM5, Pad.LDOWN}, {NUM4, Pad.LLEFT}, {NUM6, Pad.LRIGHT},  // manche no teclado numérico
                {I, Pad.LUP}, {K, Pad.LDOWN}, {J, Pad.LLEFT}, {L, Pad.LRIGHT},              // manche para teclado sem numérico
                {G, Pad.LS}, {F, Pad.Y}, {MOUSE_LEFT, Pad.RB}, {SPACE, Pad.RECENTER},       // trem de pouso, sair, atirar
                {C, Pad.RS}, {MOUSE_MIDDLE, Pad.SPECIAL}, {Q, Pad.DL}, {T, Pad.DU},
                {M, Pad.VIEW}, {ESC, Pad.MENU}, {HOME, Pad.GUIDE},
                {UP, Pad.DU}, {DOWN, Pad.DD}, {LEFT, Pad.DL}, {RIGHT, Pad.DR}}
            : profile == Engine.CAR ? new int[][]{
                {W, Pad.RT}, {S, Pad.LT}, {A, Pad.LLEFT}, {D, Pad.LRIGHT},                  // acelerar, frear/ré, virar
                {SPACE, Pad.A}, {F, Pad.Y}, {H, Pad.B}, {E, Pad.LS}, {SHIFT, Pad.LS},       // freio de mão, sair, farol, buzina/nitro
                {MOUSE_LEFT, Pad.RB}, {V, Pad.X}, {C, Pad.RS}, {MOUSE_MIDDLE, Pad.SPECIAL},      // atirar da janela, soco, olhar para trás
                {WHEEL_UP, Pad.DL}, {WHEEL_DOWN, Pad.DL}, {Q, Pad.DL}, {T, Pad.DU},         // rádio, celular
                {M, Pad.VIEW}, {ESC, Pad.MENU}, {HOME, Pad.GUIDE},
                {UP, Pad.DU}, {DOWN, Pad.DD}, {LEFT, Pad.DL}, {RIGHT, Pad.DR}}
            : new int[][]{
                {W, Pad.LUP}, {S, Pad.LDOWN}, {A, Pad.LLEFT}, {D, Pad.LRIGHT},              // andar
                {SHIFT, Pad.LS}, {SPACE, Pad.A}, {CTRL, Pad.B}, {V, Pad.X},                 // correr, pular, agachar, soco
                {F, Pad.Y}, {E, Pad.Y},                                                      // interagir / entrar no carro
                {MOUSE_LEFT, Pad.RT}, {MOUSE_RIGHT, Pad.LT}, {Q, Pad.RB}, {TAB, Pad.LB},    // atirar, mirar, cobertura, armas
                {C, Pad.RS}, {MOUSE_MIDDLE, Pad.SPECIAL}, {T, Pad.DU},                           // olhar para trás, celular
                {M, Pad.VIEW}, {ESC, Pad.MENU}, {HOME, Pad.GUIDE},
                {UP, Pad.DU}, {DOWN, Pad.DD}, {LEFT, Pad.DL}, {RIGHT, Pad.DR}};
        for (int[] p : d) m.map.put(p[0], p[1]);
        return m;
    }

    static Mapping parse(String s, int profile) {
        if (s == null) return defaults(profile);
        Mapping m = new Mapping();
        try {
            for (String part : s.split(",")) {
                if (part.isEmpty()) continue;
                String[] kv = part.split(":");
                int t = Integer.parseInt(kv[1]);
                if (t >= 0 && t < Pad.COUNT) m.map.put(Integer.parseInt(kv[0]), t);
            }
        } catch (RuntimeException e) {
            return defaults(profile);
        }
        return m;
    }

    String save() {
        StringBuilder b = new StringBuilder();
        for (Map.Entry<Integer, Integer> e : map.entrySet()) b.append(e.getKey()).append(':').append(e.getValue()).append(',');
        return b.toString();
    }

    /** Botão ligado a essa tecla, ou -1. */
    synchronized int target(int input) {
        Integer t = map.get(input);
        return t == null ? -1 : t;
    }

    synchronized List<Integer> inputs(int target) {
        List<Integer> l = new ArrayList<>();
        for (Map.Entry<Integer, Integer> e : map.entrySet()) if (e.getValue() == target) l.add(e.getKey());
        return l;
    }

    synchronized void bind(int input, int target, boolean keepOthers) {
        if (!keepOthers) clear(target);
        map.put(input, target);
    }

    synchronized void clear(int target) {
        map.values().removeIf(v -> v == target);
    }
}
