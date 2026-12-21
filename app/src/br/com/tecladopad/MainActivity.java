package br.com.tecladopad;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.hardware.input.InputManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.provider.Settings;
import android.view.Gravity;
import android.view.InputDevice;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.CheckBox;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import java.util.Arrays;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.IntConsumer;

@SuppressLint({"MissingPermission", "SetTextI18n"})
public final class MainActivity extends Activity implements InputManager.InputDeviceListener {
    private static final int REQ_PERMISSION = 1, REQ_ENABLE = 2, REQ_DISCOVERABLE = 3;
    private static final String PAD_NAME = "Xbox Wireless Controller";

    private final Handler ui = new Handler(Looper.getMainLooper());
    private SharedPreferences prefs;
    private static final int LISTEN_SWITCH = 100, LISTEN_CAR = 101;
    private TextView profileButton;
    private Engine engine;
    private HidLink link;
    private volatile int layout;

    private FrameLayout root;
    private PadView pad;
    private TextView status, devices, hint, playButton;
    private View panel;
    private boolean connectPanel, playing, resumed, receiverOn;
    private int listening = -1;
    private boolean addKey;
    private int mouseButtons;
    private float touchX, touchY;
    private long pairingUntil, noteUntil;
    private String noteText;
    private ScheduledExecutorService loop;

    // ---------- ciclo de vida ----------

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        prefs = getSharedPreferences("config", MODE_PRIVATE);
        engine = new Engine(Mapping.parse(prefs.getString("mapFoot", null), Engine.FOOT),
                Mapping.parse(prefs.getString("mapCar", null), Engine.CAR),
                Mapping.parse(prefs.getString("mapPlane", null), Engine.PLANE));
        engine.planeMouse = prefs.getBoolean("planeMouse", true);
        // só uma vez: quem já tinha teclas salvas ganha o especial na bolinha, se ela estiver livre
        if (!prefs.getBoolean("specialSet", false)) {
            for (int p = 0; p < 3; p++)
                if (engine.mapping(p).inputs(Pad.SPECIAL).isEmpty() && engine.mapping(p).target(Mapping.MOUSE_MIDDLE) < 0)
                    engine.mapping(p).bind(Mapping.MOUSE_MIDDLE, Pad.SPECIAL, true);
            prefs.edit().putBoolean("specialSet", true).apply();
        }
        engine.carKeySwitches = prefs.getBoolean("carSwitch", true);
        engine.switchKey = prefs.getInt("swKey", 115);
        engine.carKey = prefs.getInt("carKey", 34);
        engine.onProfile = p -> ui.post(this::profileChanged);
        engine.mouse.mode = prefs.getInt("mouseMode2", MouseStick.MOUSE);
        engine.mouse.returnPosition = prefs.getInt("retPos", MouseStick.NEVER);
        engine.mouse.curve = prefs.getInt("curve", 15);
        engine.mouse.sensitivity = prefs.getInt("sens", 50);
        engine.mouse.minPush = prefs.getInt("min", 18);
        engine.mouse.invertY = prefs.getBoolean("inv", false);
        layout = prefs.getInt("layout", Pad.LAYOUT_XBOX);
        link = new HidLink(this, this::onLinkChanged);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        build();
        IntentFilter f = new IntentFilter(BluetoothDevice.ACTION_BOND_STATE_CHANGED);
        f.addAction(BluetoothAdapter.ACTION_STATE_CHANGED);
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(bt, f, Context.RECEIVER_EXPORTED);
        else registerReceiver(bt, f);
        receiverOn = true;
        getSystemService(InputManager.class).registerInputDeviceListener(this, ui);
    }

    @Override protected void onResume() {
        super.onResume();
        resumed = true;
        if (hasPermission()) {
            if (SystemClock.elapsedRealtime() > pairingUntil) restoreName();
            startLink();
        }
        loop = Executors.newSingleThreadScheduledExecutor();
        lastSent = null;
        loop.scheduleAtFixedRate(this::tick, 0, Engine.STEP_MS, TimeUnit.MILLISECONDS);
        refresh();
    }

    @Override protected void onPause() {
        resumed = false;
        if (calStep >= 0) closePanel(); // solta o analógico se sair do app no meio da calibração
        setPlaying(false);
        loop.shutdownNow();
        link.send(Pad.report(new Pad.State(), layout)); // solta tudo
        link.pause();
        super.onPause();
    }

    @Override protected void onStop() {
        // no meio do pareamento a TV ainda precisa ver o nome; nesse caso volta na próxima abertura
        if (hasPermission() && SystemClock.elapsedRealtime() > pairingUntil) restoreName();
        super.onStop();
    }

    @Override protected void onDestroy() {
        if (receiverOn) unregisterReceiver(bt);
        getSystemService(InputManager.class).unregisterInputDeviceListener(this);
        link.close();
        super.onDestroy();
    }

    @Override public void onWindowFocusChanged(boolean focus) {
        super.onWindowFocusChanged(focus);
        if (focus) {
            immersive();
            if (playing || listening >= 0) grabMouse();
        } else {
            mouseButtons = 0;
            engine.releaseAll();
        }
    }

    // ---------- passo de 10 ms: calcula e envia ----------

    private final Pad.State state = new Pad.State();
    private byte[] lastSent, lastShown;
    private int tickCount;

    private void tick() {
        try {
            engine.step(state, SystemClock.uptimeMillis());
            byte[] r = Pad.report(state, layout);
            if (!link.connected()) lastSent = null;
            else if (!Arrays.equals(r, lastSent) && link.send(r)) lastSent = r;
            if (++tickCount % 3 == 0 && !Arrays.equals(r, lastShown)) {
                lastShown = r;
                Pad.State copy = new Pad.State();
                System.arraycopy(state.on, 0, copy.on, 0, Pad.COUNT);
                copy.lx = state.lx; copy.ly = state.ly; copy.rx = state.rx; copy.ry = state.ry;
                ui.post(() -> pad.show(copy));
            }
        } catch (RuntimeException e) {
            android.util.Log.e("TecladoPad", "passo falhou", e);
        }
    }

    // ---------- teclado ----------

    @Override public boolean dispatchKeyEvent(KeyEvent e) {
        int k = e.getKeyCode();
        if (k == KeyEvent.KEYCODE_VOLUME_UP || k == KeyEvent.KEYCODE_VOLUME_DOWN || k == KeyEvent.KEYCODE_VOLUME_MUTE
                || k == KeyEvent.KEYCODE_POWER) return super.dispatchKeyEvent(e);
        InputDevice dev = e.getDevice();
        boolean mouseKey = e.isFromSource(InputDevice.SOURCE_MOUSE) || e.isFromSource(InputDevice.SOURCE_MOUSE_RELATIVE);
        boolean down = e.getAction() == KeyEvent.ACTION_DOWN;
        if (mouseKey && (playing || listening >= 0)) return true; // botões do mouse chegam por onMouse
        if (k == KeyEvent.KEYCODE_BACK) {
            boolean realKeyboard = dev != null && !dev.isVirtual() && dev.getKeyboardType() == InputDevice.KEYBOARD_TYPE_ALPHABETIC;
            if (realKeyboard) k = KeyEvent.KEYCODE_ESCAPE; // alguns celulares trocam Esc por Voltar
            else {
                if (!playing && panel == null) return super.dispatchKeyEvent(e);
                if (!down) { if (panel != null) closePanel(); else setPlaying(false); }
                return true;
            }
        }
        if (calStep >= 0) {
            if (down && e.getRepeatCount() == 0) {
                if (k == KeyEvent.KEYCODE_ESCAPE) closePanel();
                else if (k == KeyEvent.KEYCODE_SPACE || k == KeyEvent.KEYCODE_ENTER || k == KeyEvent.KEYCODE_NUMPAD_ENTER) calMark();
            }
            return true;
        }
        if (listening >= 0) {
            if (down && e.getRepeatCount() == 0) bind(k);
            return true;
        }
        if (playing) {
            if (!down) engine.release(k);
            else if (e.getRepeatCount() == 0) engine.press(k, e.getEventTime());
            return true;
        }
        return super.dispatchKeyEvent(e);
    }

    // ---------- mouse (preso ao app) ----------

    private void grabMouse() {
        pad.requestFocus();
        pad.requestPointerCapture();
    }

    private boolean onMouse(View v, MotionEvent e) {
        int a = e.getActionMasked();
        boolean touchpad = e.isFromSource(InputDevice.SOURCE_TOUCHPAD);
        int now = e.getButtonState();
        if (now != mouseButtons) {
            mouseButton(now, MotionEvent.BUTTON_PRIMARY, Mapping.MOUSE_LEFT);
            mouseButton(now, MotionEvent.BUTTON_SECONDARY, Mapping.MOUSE_RIGHT);
            mouseButton(now, MotionEvent.BUTTON_TERTIARY, Mapping.MOUSE_MIDDLE);
            mouseButton(now, MotionEvent.BUTTON_BACK, Mapping.MOUSE_BACK);
            mouseButton(now, MotionEvent.BUTTON_FORWARD, Mapping.MOUSE_FORWARD);
            mouseButtons = now;
        }
        if (a == MotionEvent.ACTION_SCROLL) {
            float s = e.getAxisValue(MotionEvent.AXIS_VSCROLL);
            if (s != 0) {
                if (listening >= 0) bind(s > 0 ? Mapping.WHEEL_UP : Mapping.WHEEL_DOWN);
                else if (playing) engine.wheel(s > 0, SystemClock.uptimeMillis());
            }
        } else if (playing && touchpad) {
            if (a == MotionEvent.ACTION_MOVE) engine.move(e.getX() - touchX, e.getY() - touchY);
            touchX = e.getX();
            touchY = e.getY();
        } else if (playing && a == MotionEvent.ACTION_MOVE) {
            float x = e.getX(), y = e.getY();
            for (int i = 0; i < e.getHistorySize(); i++) { x += e.getHistoricalX(i); y += e.getHistoricalY(i); }
            engine.move(x, y);
        }
        return true;
    }

    private void mouseButton(int now, int mask, int input) {
        boolean on = (now & mask) != 0, was = (mouseButtons & mask) != 0;
        if (on == was) return;
        if (listening >= 0) { if (on) bind(input); }
        else if (playing && on) engine.press(input, SystemClock.uptimeMillis());
        else engine.release(input);
    }

    // ---------- escolher teclas ----------

    private void pick(int target) {
        listening = target;
        addKey = false;
        grabMouse();
        showBindPanel();
    }

    private void showBindPanel() {
        int t = listening;
        Mapping mapping = engine.mapping();
        if (t == LISTEN_SWITCH || t == LISTEN_CAR) {
            boolean sw = t == LISTEN_SWITCH;
            int cur = sw ? engine.switchKey : engine.carKey;
            LinearLayout c = openPanel(sw ? "Tecla que troca a pé / carro" : "Tecla de entrar e sair do carro", 460);
            c.addView(text(sw ? "Só troca o conjunto de teclas, sem apertar nada no controle. Use se o app ficar no modo errado."
                    : "Aperta o botão dela no controle (Y no GTA) e já troca o conjunto de teclas junto.", 14, PadView.MUTED));
            c.addView(space(14));
            c.addView(text("Aperte a tecla nova", 18, PadView.ACCENT));
            c.addView(space(6));
            c.addView(text("Agora: " + (cur < 0 ? "nenhuma" : Keys.name(cur)), 15, PadView.TEXT));
            c.addView(space(16));
            LinearLayout row = new LinearLayout(this);
            if (cur >= 0) row.addView(button("Desligar", false, v -> { setSpecial(sw, -1); closePanel(); }), gap());
            row.addView(button("Cancelar", false, v -> closePanel()));
            c.addView(row);
            return;
        }
        int prof = engine.profile();
        LinearLayout c = openPanel("Botão " + Pad.NAME[t] + " · " + Engine.PROFILE_NAME[prof].toLowerCase(), 440);
        c.addView(text("No GTA 6: " + (prof == Engine.PLANE ? Pad.HINT_PLANE : prof == Engine.CAR ? Pad.HINT_CAR : Pad.HINT_FOOT)[t],
                14, PadView.MUTED));
        c.addView(space(14));
        c.addView(text(addKey ? "Aperte a tecla extra" : "Aperte a tecla, o botão do mouse ou gire a rodinha", 18, PadView.ACCENT));
        c.addView(space(6));
        c.addView(text("Agora: " + Keys.join(mapping.inputs(t), "nenhuma tecla"), 15, PadView.TEXT));
        c.addView(space(16));
        LinearLayout row = new LinearLayout(this);
        if (!mapping.inputs(t).isEmpty()) {
            if (!addKey) row.addView(button("Somar outra tecla", false, v -> { addKey = true; showBindPanel(); }), gap());
            row.addView(button("Limpar", false, v -> { mapping.clear(t); saveMap(); closePanel(); }), gap());
        }
        row.addView(button("Cancelar", false, v -> closePanel()));
        c.addView(row);
    }

    private void setSpecial(boolean sw, int key) {
        if (sw) engine.switchKey = key; else engine.carKey = key;
        prefs.edit().putInt(sw ? "swKey" : "carKey", key).apply();
        engine.releaseAll();
    }

    private void bind(int input) {
        int t = listening;
        if (t < 0) return;
        String reserved = reservedUse(input);
        if (t == LISTEN_SWITCH || t == LISTEN_CAR) {
            boolean sw = t == LISTEN_SWITCH;
            int mine = sw ? engine.switchKey : engine.carKey;
            String why = input == mine ? null
                    : input >= 1000 ? "Use uma tecla do teclado para isso, não o mouse."
                    : reserved != null ? Keys.name(input) + " já é " + reserved + "."
                    : sw && usedByButton(input) != null ? Keys.name(input) + " já é " + usedByButton(input)
                            + " no jogo e deixaria de funcionar. Escolha uma tecla livre."
                    : null;
            if (why != null) { closePanel(); note(why); return; }
            setSpecial(sw, input);
            closePanel();
            showSettings();
            return;
        }
        if (reserved != null && input != engine.carKey) {
            closePanel();
            note(Keys.name(input) + " já é " + reserved + ". Escolha outra tecla ou mude isso em Ajustes.");
            return;
        }
        Mapping mapping = engine.mapping();
        int old = mapping.target(input);
        mapping.bind(input, t, addKey);
        saveMap();
        closePanel();
        note(Keys.name(input) + " agora é " + Pad.NAME[t]
                + (old >= 0 && old != t ? ". Saiu de " + Pad.NAME[old] + "." : ".")
                + (input == engine.carKey && engine.carKeySwitches ? " Ela também troca a pé / carro." : ""));
    }

    /** Se a tecla já é atalho do app (1/2/3, troca, entrar no carro), diz qual. */
    private String reservedUse(int input) {
        for (int p = 0; p < 3; p++)
            if (input == engine.profileKeys[p]) return "o atalho para " + Engine.PROFILE_NAME[p].toLowerCase();
        if (input == engine.switchKey) return "a tecla que troca a pé / carro";
        if (input == engine.carKey) return "a tecla de entrar e sair do carro";
        return null;
    }

    /** Botão que a tecla aperta em algum conjunto, ou null. */
    private String usedByButton(int input) {
        for (int p = 0; p < 3; p++) {
            int t = engine.mapping(p).target(input);
            if (t >= 0) return Pad.NAME[t] + " (" + Engine.PROFILE_NAME[p].toLowerCase() + ")";
        }
        return null;
    }

    /** Aviso curto no rodapé. */
    private void note(String s) {
        noteText = s;
        noteUntil = SystemClock.elapsedRealtime() + 4000;
        refresh();
        ui.postDelayed(this::refresh, 4100);
    }

    private void saveMap() {
        prefs.edit().putString("mapFoot", engine.mapping(Engine.FOOT).save())
                .putString("mapCar", engine.mapping(Engine.CAR).save())
                .putString("mapPlane", engine.mapping(Engine.PLANE).save()).apply();
        engine.releaseAll();
        pad.setMapping(engine.mapping());
    }

    private android.media.ToneGenerator tone;

    private void profileChanged() {
        if (prefs.getBoolean("beep", true)) {
            try {
                if (tone == null) tone = new android.media.ToneGenerator(android.media.AudioManager.STREAM_MUSIC, 70);
                // 1 bipe = a pé, 2 = carro, 3 = avião (dá para saber sem olhar o celular)
                int p = engine.profile();
                tone.startTone(p == Engine.FOOT ? android.media.ToneGenerator.TONE_PROP_BEEP
                        : android.media.ToneGenerator.TONE_PROP_BEEP2, 150);
                if (p == Engine.PLANE) ui.postDelayed(() -> {
                    try { tone.startTone(android.media.ToneGenerator.TONE_PROP_BEEP, 120); } catch (RuntimeException ignored) { }
                }, 330);
            } catch (RuntimeException ignored) { }
        }
        pad.setMapping(engine.mapping());
        refresh();
    }

    // ---------- jogar ----------

    private void setPlaying(boolean on) {
        if (on == playing) return;
        playing = on;
        engine.releaseAll();
        mouseButtons = 0;
        pad.setPlaying(on);
        if (on) grabMouse();
        else pad.releasePointerCapture();
        refresh();
    }

    // ---------- Bluetooth ----------

    private boolean hasPermission() {
        return Build.VERSION.SDK_INT < 31
                || (checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED
                && checkSelfPermission(Manifest.permission.BLUETOOTH_ADVERTISE) == PackageManager.PERMISSION_GRANTED);
    }

    private void startLink() { link.start(layout, prefs.getString("tv", null)); }

    private void openConnect() {
        if (!hasPermission()) {
            requestPermissions(new String[]{Manifest.permission.BLUETOOTH_CONNECT, Manifest.permission.BLUETOOTH_ADVERTISE}, REQ_PERMISSION);
            return;
        }
        if (link.adapter != null && !link.adapter.isEnabled()) {
            startActivityForResult(new Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE), REQ_ENABLE);
            return;
        }
        showConnectPanel();
    }

    @Override public void onRequestPermissionsResult(int req, String[] p, int[] r) {
        if (req != REQ_PERMISSION) return;
        if (hasPermission()) { startLink(); openConnect(); return; }
        LinearLayout c = openPanel("Falta a permissão de Bluetooth", 460);
        c.addView(text("Sem ela a TV não enxerga o celular. Libere \"Dispositivos próximos\" nas permissões do app.", 15, PadView.TEXT));
        c.addView(space(16));
        LinearLayout row = new LinearLayout(this);
        row.addView(button("Abrir permissões", true, v -> {
            closePanel();
            startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName())));
        }), gap());
        row.addView(button("Fechar", false, v -> closePanel()));
        c.addView(row);
    }

    @Override protected void onActivityResult(int req, int result, Intent data) {
        if (req == REQ_ENABLE && result == RESULT_OK) showConnectPanel();
        if (req == REQ_DISCOVERABLE) {
            if (result == RESULT_CANCELED) { pairingUntil = 0; restoreName(); }
            showConnectPanel();
        }
    }

    private void showConnectPanel() {
        LinearLayout c = openPanel("Conectar na TV", 520);
        connectPanel = true;
        HidLink.Status s = link.status();
        boolean pairing = SystemClock.elapsedRealtime() < pairingUntil;
        if (s == HidLink.Status.NO_BLUETOOTH || s == HidLink.Status.UNSUPPORTED || s == HidLink.Status.BLOCKED) {
            c.addView(text(statusText(s), 15, PadView.TEXT));
        } else if (s == HidLink.Status.CONNECTED) {
            c.addView(text("Conectado em " + link.hostName() + ".", 15, PadView.TEXT));
            c.addView(space(12));
            c.addView(button("Desconectar", false, v -> { prefs.edit().remove("tv").apply(); link.disconnect(); closePanel(); }), wrap());
        } else if (pairing) {
            c.addView(text("Procure o controle na TV agora", 18, PadView.ACCENT));
            c.addView(space(6));
            c.addView(text("Na TV, abra a lista de controles Bluetooth e escolha \"" + link.adapter.getName()
                    + "\". Aceite o pedido que aparecer no celular.", 15, PadView.TEXT));
        } else {
            c.addView(text("Primeira vez nesta TV", 16, PadView.TEXT));
            c.addView(space(4));
            c.addView(text("O celular fica visível por 5 minutos para a TV encontrar.", 14, PadView.MUTED));
            CheckBox box = check("Aparecer com o nome \"" + PAD_NAME + "\"", prefs.getBoolean("name", true));
            box.setOnCheckedChangeListener((v, on) -> prefs.edit().putBoolean("name", on).apply());
            c.addView(box);
            c.addView(space(4));
            c.addView(button("Parear com a TV", true, v -> pair()), wrap());
        }
        if (s == HidLink.Status.READY || s == HidLink.Status.CONNECTING) {
            boolean first = true;
            for (BluetoothDevice d : link.paired()) {
                if (first) { c.addView(space(18)); c.addView(text("Já pareados com o celular", 16, PadView.TEXT)); c.addView(space(6)); }
                first = false;
                LinearLayout.LayoutParams lp = wrap();
                lp.bottomMargin = px(8);
                c.addView(button(HidLink.label(d), false, v -> link.connect(d)), lp);
            }
        }
        c.addView(space(14));
        c.addView(button("Fechar", false, v -> closePanel()), wrap());
    }

    private void pair() {
        if (prefs.getBoolean("name", true) && !PAD_NAME.equals(link.adapter.getName())) {
            prefs.edit().putString("realName", link.adapter.getName()).apply();
            link.adapter.setName(PAD_NAME);
        }
        pairingUntil = SystemClock.elapsedRealtime() + 300_000;
        link.holdAuto(300_000);
        startActivityForResult(new Intent(BluetoothAdapter.ACTION_REQUEST_DISCOVERABLE)
                .putExtra(BluetoothAdapter.EXTRA_DISCOVERABLE_DURATION, 300), REQ_DISCOVERABLE);
    }

    /** Devolve o nome Bluetooth normal do celular. */
    private void restoreName() {
        String real = prefs.getString("realName", null);
        if (real == null || link.adapter == null || !link.adapter.isEnabled()) return;
        if (link.adapter.setName(real)) prefs.edit().remove("realName").apply();
    }

    private final BroadcastReceiver bt = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) {
            if (!BluetoothDevice.ACTION_BOND_STATE_CHANGED.equals(i.getAction())) { onLinkChanged(); return; }
            BluetoothDevice d = i.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE);
            int st = i.getIntExtra(BluetoothDevice.EXTRA_BOND_STATE, 0);
            // pareou mas a TV não abriu o canal do controle: abrimos daqui
            if (d != null && st == BluetoothDevice.BOND_BONDED && SystemClock.elapsedRealtime() < pairingUntil)
                ui.postDelayed(() -> { if (!link.connected() && hasPermission()) link.connect(d); }, 3000);
        }
    };

    private void onLinkChanged() {
        if (isDestroyed()) return;
        if (link.connected()) {
            pairingUntil = 0;
            prefs.edit().putString("tv", link.host().getAddress()).apply();
            if (connectPanel) closePanel();
        } else if (connectPanel) showConnectPanel();
        refresh();
    }

    private String statusText(HidLink.Status s) {
        switch (s) {
            case NO_BLUETOOTH: return "Este aparelho não tem Bluetooth";
            case OFF: return "Bluetooth desligado";
            case STARTING: return "Preparando o controle…";
            case UNSUPPORTED: return "Este celular não tem a função de controle Bluetooth";
            case BLOCKED: return "O Bluetooth recusou o controle. Feche outros apps de controle e religue o Bluetooth";
            case CONNECTING: return "Conectando em " + link.hostName() + "…";
            case CONNECTED: return "Conectado em " + link.hostName();
            default: return "Pronto para conectar na TV";
        }
    }

    // ---------- calibração ----------
    // 1) o analógico sobe devagar; a pessoa avisa quando a câmera começa a mexer = zona morta
    // 2) analógico no máximo; a pessoa marca uma volta completa = tempo rápido
    // 3) analógico na metade (depois da zona morta); marca uma volta = tempo médio
    // a razão entre os dois tempos dá a curva do jogo

    private int calStep = -1;
    private float calValue, calDz, calHalf;
    private long calStart, calFast, calMid;
    private boolean calTiming;

    private final Runnable calRamp = new Runnable() {
        @Override public void run() {
            if (calStep != 1) return;
            calValue += 0.0025f; // 0 até 50% em 10 segundos
            if (calValue > 0.5f) {
                calDz = engine.mouse.minPush / 100f;
                engine.force(0f);
                calStep = 2;
                showCalib("A câmera não mexeu até a metade. Mantive a zona morta atual.");
                return;
            }
            engine.force(calValue);
            ui.postDelayed(this, 50);
        }
    };

    private void showCalib() { showCalib(null); }

    private void showCalib(String warn) {
        LinearLayout c = openPanel(calStep == 4 ? "Calibração pronta" : "Calibrar o mouse no GTA · passo " + Math.max(1, calStep) + " de 3", 560);
        if (warn != null) { c.addView(text(warn, 14, PadView.ACCENT)); c.addView(space(8)); }
        LinearLayout row = new LinearLayout(this);
        switch (calStep) {
            case 0:
                if (!link.connected()) {
                    c.addView(text("Conecte na TV primeiro: a calibração mexe a câmera do jogo de verdade.", 15, PadView.TEXT));
                    row.addView(button("Fechar", false, v -> closePanel()));
                    break;
                }
                c.addView(text("No GTA, pare o personagem a pé num lugar calmo e olhe para algo fácil de reconhecer, "
                        + "como um poste ou uma placa. Se o jogo tiver zona morta do controle, deixe no mínimo.", 15, PadView.TEXT));
                c.addView(space(6));
                c.addView(text("Durante a calibração, olhe para a TV e use só a barra de Espaço. Esc cancela.", 14, PadView.MUTED));
                row.addView(button("Começar", true, v -> {
                    calStep = 1; calValue = 0; engine.releaseAll(); engine.force(0f);
                    showCalib(); ui.postDelayed(calRamp, 1500);
                }), gap());
                row.addView(button("Cancelar", false, v -> closePanel()));
                break;
            case 1:
                c.addView(text("A câmera vai começar a girar para a direita, bem devagar.", 15, PadView.TEXT));
                c.addView(text("Aperte Espaço no instante em que ela começar a se mexer.", 18, PadView.ACCENT));
                row.addView(button("Agora", true, v -> calMark()), gap());
                row.addView(button("Cancelar", false, v -> closePanel()));
                break;
            case 2:
            case 3:
                c.addView(text(calStep == 2 ? "Agora a câmera gira rápido." : "Por último, a câmera gira em velocidade média.", 15, PadView.TEXT));
                c.addView(text(calTiming ? "Girando… aperte Espaço quando o objeto passar de novo pelo meio da tela (uma volta completa)."
                        : "Deixe o objeto no meio da tela e aperte Espaço para começar.", 18, PadView.ACCENT));
                row.addView(button(calTiming ? "Deu a volta" : "Começar a girar", true, v -> calMark()), gap());
                row.addView(button("Cancelar", false, v -> closePanel()));
                break;
            case 4:
                float ratio = (float) calFast / calMid;
                float g = ratio > 0.02f && ratio < 0.98f ? (float) (Math.log(ratio) / Math.log(0.5)) : 1f;
                int curve = Math.max(10, Math.min(30, Math.round(g * 10)));
                int dz = Math.max(0, Math.min(40, Math.round(calDz * 100)));
                java.util.Locale br = java.util.Locale.forLanguageTag("pt-BR");
                c.addView(text(String.format(br, "Zona morta do jogo: %d%%\nCurva do jogo: %.1f\nUma volta rápida: %.1f s · média: %.1f s",
                        dz, curve / 10f, calFast / 1000f, calMid / 1000f), 16, PadView.TEXT));
                if (g * 10 > 30 || g * 10 < 10)
                    c.addView(text("A curva saiu fora do normal e foi limitada. Se o mouse ficar estranho, refaça.", 13, PadView.MUTED));
                c.addView(space(4));
                c.addView(text("Depois de salvar, ajuste só a sensibilidade ao seu gosto.", 14, PadView.MUTED));
                row.addView(button("Salvar", true, v -> {
                    engine.mouse.minPush = dz;
                    engine.mouse.curve = curve;
                    prefs.edit().putInt("min", dz).putInt("curve", curve).apply();
                    closePanel();
                    note("Mouse calibrado.");
                }), gap());
                row.addView(button("Refazer", false, v -> { calStep = 0; showCalib(); }), gap());
                row.addView(button("Descartar", false, v -> closePanel()));
                break;
            default:
        }
        c.addView(space(14));
        c.addView(row);
    }

    private void calMark() {
        long now = SystemClock.uptimeMillis();
        if (calStep == 1) {
            ui.removeCallbacks(calRamp);
            calDz = Math.max(0f, calValue - 0.015f); // desconta o tempo de reação
            engine.force(0f);
            calStep = 2;
            calTiming = false;
        } else if (calStep == 2 || calStep == 3) {
            if (!calTiming) {
                calHalf = calDz + (1 - calDz) * 0.5f;
                engine.force(calStep == 2 ? 1f : calHalf);
                calStart = now;
                calTiming = true;
            } else {
                long t = now - calStart;
                if (t < 400) return; // apertou duas vezes sem querer
                engine.force(0f);
                calTiming = false;
                if (calStep == 2) { calFast = t; calStep = 3; } else { calMid = t; calStep = 4; }
            }
        } else return;
        showCalib();
    }

    private void calStop() {
        if (calStep < 0) return;
        calStep = -1;
        calTiming = false;
        ui.removeCallbacks(calRamp);
        engine.force(Float.NaN);
    }

    // ---------- ajustes ----------

    private void showSettings() {
        LinearLayout c = openPanel("Ajustes", 520);
        c.addView(button("Calibrar no GTA", true, v -> { calStep = 0; showCalib(); }), wrap());
        c.addView(text("Mede a zona morta e a curva do jogo e ajusta o mouse sozinho. Leva uns 2 minutos.", 13, PadView.MUTED));
        c.addView(space(14));
        boolean hold = engine.mouse.mode == MouseStick.HOLD;
        LinearLayout modes = new LinearLayout(this);
        modes.addView(button("Mouse de verdade", !hold, v -> setMouseMode(MouseStick.MOUSE)), gap());
        modes.addView(button("Segurar o analógico", hold, v -> setMouseMode(MouseStick.HOLD)));
        c.addView(modes);
        c.addView(space(4));
        c.addView(text(hold ? "Empurrou o mouse para o lado, a câmera continua girando até você voltar o mouse."
                : "A câmera gira a distância que o mouse andou, em qualquer direção, e para quando o mouse para.",
                13, PadView.MUTED));
        c.addView(space(10));
        slider(c, "Sensibilidade do mouse", "", 0, 100, engine.mouse.sensitivity,
                v -> { engine.mouse.sensitivity = v; prefs.edit().putInt("sens", v).apply(); });
        slider(c, "Zona morta do jogo", "%", 0, 40, engine.mouse.minPush,
                v -> { engine.mouse.minPush = v; prefs.edit().putInt("min", v).apply(); });
        c.addView(text("Aumente se movimentos pequenos do mouse não mexem a câmera. Diminua se a câmera pula ou treme.", 13, PadView.MUTED));
        c.addView(space(8));
        slider(c, "Curva do jogo", 10, 30, engine.mouse.curve, v -> { engine.mouse.curve = v; prefs.edit().putInt("curve", v).apply(); },
                v -> String.format(java.util.Locale.forLanguageTag("pt-BR"), "%.1f", v / 10f));
        c.addView(text("Aumente se o mouse devagar gira quase nada e rápido gira demais. Diminua se for o contrário.", 13, PadView.MUTED));
        c.addView(space(8));
        if (hold) returnSlider(c, engine.mouse.returnPosition == MouseStick.NEVER ? 20 : Math.min(19, engine.mouse.returnPosition / 50), v -> {
            engine.mouse.returnPosition = v >= 20 ? MouseStick.NEVER : v * 50;
            prefs.edit().putInt("retPos", engine.mouse.returnPosition).apply();
        });
        CheckBox inv = check("Inverter cima e baixo", engine.mouse.invertY);
        inv.setOnCheckedChangeListener((v, on) -> { engine.mouse.invertY = on; prefs.edit().putBoolean("inv", on).apply(); });
        c.addView(inv);
        c.addView(space(10));
        c.addView(space(10));
        c.addView(text("A pé e no carro", 16, PadView.TEXT));
        c.addView(space(6));
        LinearLayout keys = new LinearLayout(this);
        keys.addView(button("Trocar: " + (engine.switchKey < 0 ? "nenhuma" : Keys.name(engine.switchKey)), false,
                v -> { listening = LISTEN_SWITCH; grabMouse(); showBindPanel(); }), gap());
        keys.addView(button("Entrar/sair do carro: " + (engine.carKey < 0 ? "nenhuma" : Keys.name(engine.carKey)), false,
                v -> { listening = LISTEN_CAR; grabMouse(); showBindPanel(); }));
        c.addView(keys);
        c.addView(space(8));
        c.addView(button("Especial (L3 + R3): " + Keys.join(engine.mapping().inputs(Pad.SPECIAL), "nenhuma")
                + " · " + Engine.PROFILE_NAME[engine.profile()].toLowerCase(), false,
                v -> { listening = Pad.SPECIAL; addKey = false; grabMouse(); showBindPanel(); }), wrap());
        CheckBox autoCar = check("F troca para carro sozinho", engine.carKeySwitches);
        autoCar.setOnCheckedChangeListener((v, on) -> { engine.carKeySwitches = on; prefs.edit().putBoolean("carSwitch", on).apply(); });
        c.addView(autoCar);
        c.addView(text("Se o personagem não entrar no carro, aperte 1 para voltar a pé (só troca o modo). "
                + "Desligado, você troca só com 1, 2, 3 ou Caps. Atalhos: 1 = a pé, 2 = carro, 3 = avião.", 13, PadView.MUTED));
        CheckBox fly = check("No avião, o mouse pilota (manche fica onde você deixar)", engine.planeMouse);
        fly.setOnCheckedChangeListener((v, on) -> { engine.planeMouse = on; prefs.edit().putBoolean("planeMouse", on).apply(); });
        c.addView(fly);
        c.addView(text("Mouse para frente = nariz para baixo, para trás = sobe, para os lados = inclina. "
                + "Espaço solta o manche no meio. Desligado, o mouse mexe a câmera.", 13, PadView.MUTED));
        CheckBox beep = check("Bipe ao trocar: 1 a pé, 2 carro, 3 avião", prefs.getBoolean("beep", true));
        beep.setOnCheckedChangeListener((v, on) -> prefs.edit().putBoolean("beep", on).apply());
        c.addView(beep);
        c.addView(space(10));
        CheckBox alt = check("Formato alternativo do controle (XInput)", layout == Pad.LAYOUT_XINPUT);
        alt.setOnCheckedChangeListener((v, on) -> {
            layout = on ? Pad.LAYOUT_XINPUT : Pad.LAYOUT_XBOX;
            prefs.edit().putInt("layout", layout).apply();
            if (hasPermission()) { link.changeLayout(layout); }
        });
        c.addView(alt);
        c.addView(text("Use se os botões saírem trocados na TV. Depois de mudar, esqueça o celular na TV e pareie de novo.", 13, PadView.MUTED));
        c.addView(space(16));
        LinearLayout row = new LinearLayout(this);
        row.addView(button("Voltar teclas ao padrão", false, v -> {
            engine.setMappings(Mapping.defaults(Engine.FOOT), Mapping.defaults(Engine.CAR), Mapping.defaults(Engine.PLANE));
            setSpecial(true, 115);  // Caps
            setSpecial(false, 34);  // F
            engine.carKeySwitches = true;
            prefs.edit().putBoolean("carSwitch", true).apply();
            saveMap();
            closePanel();
            note("Teclas de volta ao padrão.");
        }), gap());
        row.addView(button("Pronto", true, v -> closePanel()));
        c.addView(row);
    }

    private void returnSlider(LinearLayout c, int value, IntConsumer set) {
        String name = "Voltar ao centro com o mouse parado";
        java.util.function.IntFunction<String> label = v -> name + ": " + (v >= 20 ? "nunca" : v == 0 ? "na hora"
                : String.format(java.util.Locale.forLanguageTag("pt-BR"), "%.2f s", v * 0.05));
        TextView t = text(label.apply(value), 15, PadView.TEXT);
        c.addView(t);
        SeekBar s = new SeekBar(this);
        s.setMax(20);
        s.setProgress(value);
        s.setContentDescription(name);
        s.setPadding(px(16), px(10), px(16), px(14));
        s.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar b, int v, boolean user) { t.setText(label.apply(v)); if (user) set.accept(v); }
            @Override public void onStartTrackingTouch(SeekBar b) { }
            @Override public void onStopTrackingTouch(SeekBar b) { }
        });
        c.addView(s, new LinearLayout.LayoutParams(-1, -2));
    }

    private void setMouseMode(int mode) {
        engine.mouse.mode = mode;
        engine.mouse.reset();
        prefs.edit().putInt("mouseMode2", mode).apply();
        showSettings();
    }

    private void slider(LinearLayout c, String name, String unit, int min, int max, int value, IntConsumer set) {
        slider(c, name, min, max, value, set, v -> v + unit);
    }

    private void slider(LinearLayout c, String name, int min, int max, int value, IntConsumer set,
                        java.util.function.IntFunction<String> show) {
        TextView t = text(name + ": " + show.apply(value), 15, PadView.TEXT);
        c.addView(t);
        SeekBar s = new SeekBar(this);
        s.setMin(min);
        s.setMax(max);
        s.setProgress(value);
        s.setContentDescription(name);
        s.setPadding(px(16), px(10), px(16), px(14));
        s.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar b, int v, boolean user) { t.setText(name + ": " + show.apply(v)); if (user) set.accept(v); }
            @Override public void onStartTrackingTouch(SeekBar b) { }
            @Override public void onStopTrackingTouch(SeekBar b) { }
        });
        c.addView(s, new LinearLayout.LayoutParams(-1, -2));
    }

    // ---------- tela ----------

    private void build() {
        root = new FrameLayout(this);
        root.setBackgroundColor(PadView.BG);
        root.setFitsSystemWindows(false);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(px(20), px(10), px(20), px(8));
        root.addView(col, new FrameLayout.LayoutParams(-1, -1));

        LinearLayout bar = new LinearLayout(this);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout info = new LinearLayout(this);
        info.setOrientation(LinearLayout.VERTICAL);
        status = text("", 15, PadView.TEXT);
        status.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        status.setMaxLines(1);
        status.setEllipsize(android.text.TextUtils.TruncateAt.END);
        devices = text("", 13, PadView.MUTED);
        devices.setMaxLines(1);
        info.addView(status);
        info.addView(devices);
        bar.addView(info, new LinearLayout.LayoutParams(0, -2, 1));
        profileButton = button("", false, v -> engine.setProfile((engine.profile() + 1) % 3));
        profileButton.setMinWidth(px(118));
        bar.addView(profileButton, gap());
        bar.addView(button("Conectar", false, v -> { setPlaying(false); openConnect(); }), gap());
        bar.addView(button("Ajustes", false, v -> { setPlaying(false); showSettings(); }), gap());
        playButton = button("Jogar", true, v -> setPlaying(!playing));
        playButton.setMinWidth(px(96));
        bar.addView(playButton);
        col.addView(bar);

        pad = new PadView(this, engine, engine.mapping(), this::pick);
        pad.setFocusable(true);
        pad.setFocusableInTouchMode(true);
        pad.setDefaultFocusHighlightEnabled(false);
        pad.setOnCapturedPointerListener(this::onMouse);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, 0, 1);
        lp.topMargin = px(10);
        lp.bottomMargin = px(4);
        col.addView(pad, lp);

        hint = text("", 13, PadView.MUTED);
        hint.setGravity(Gravity.CENTER);
        col.addView(hint, new LinearLayout.LayoutParams(-1, -2));
        setContentView(root);
        pad.requestFocus();
    }

    private void refresh() {
        status.setText(hasPermission() ? statusText(link.status()) : "Toque em Conectar para liberar o Bluetooth");
        boolean kb = false, ms = false;
        for (int id : InputDevice.getDeviceIds()) {
            InputDevice d = InputDevice.getDevice(id);
            if (d == null || d.isVirtual()) continue;
            boolean external = Build.VERSION.SDK_INT < 29 || d.isExternal();
            if (external && d.getKeyboardType() == InputDevice.KEYBOARD_TYPE_ALPHABETIC) kb = true;
            if (d.supportsSource(InputDevice.SOURCE_MOUSE) || d.supportsSource(InputDevice.SOURCE_MOUSE_RELATIVE)) ms = true; // muda quando preso
        }
        devices.setText((kb ? "Teclado ligado" : "Sem teclado") + "  ·  " + (ms ? "Mouse ligado" : "Sem mouse"));
        playButton.setText(playing ? "Parar" : "Jogar");
        int prof = engine.profile();
        String pname = Engine.PROFILE_NAME[prof];
        profileButton.setText(pname);
        profileButton.setTextColor(prof == Engine.FOOT ? PadView.TEXT : PadView.ACCENT);
        String sw = " 1 a pé, 2 carro, 3 avião.";
        hint.setText(!playing && SystemClock.elapsedRealtime() < noteUntil ? noteText
                : !playing ? "Toque em um botão para escolher a tecla dele (" + pname.toLowerCase() + ")."
                        + " Toque em \"" + pname + "\" para ver os outros conjuntos."
                : link.connected() ? pname + "." + sw + " Toque em Parar para soltar o mouse."
                : "Teste: sem TV conectada, os botões só acendem aqui." + sw);
    }

    @Override public void onInputDeviceAdded(int id) { refresh(); }
    @Override public void onInputDeviceRemoved(int id) { mouseButtons = 0; engine.releaseAll(); refresh(); }
    @Override public void onInputDeviceChanged(int id) { refresh(); }

    private LinearLayout openPanel(String title, int widthDp) {
        if (panel != null) root.removeView(panel);
        connectPanel = false;
        FrameLayout shade = new FrameLayout(this);
        shade.setBackgroundColor(0xB3000000);
        shade.setOnClickListener(v -> closePanel());
        ScrollView sc = new ScrollView(this);
        sc.setFocusable(false);
        sc.setClickable(true);
        GradientDrawable g = new GradientDrawable();
        g.setColor(0xFF1C2129);
        g.setCornerRadius(px(16));
        sc.setBackground(g);
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(px(24), px(20), px(24), px(20));
        c.setOnClickListener(v -> { });
        c.setFocusable(false);
        TextView t = text(title, 20, PadView.TEXT);
        t.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        c.addView(t);
        c.addView(space(8));
        sc.addView(c);
        int w = Math.min(px(widthDp), getResources().getDisplayMetrics().widthPixels - px(32));
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(w, -2, Gravity.CENTER);
        lp.topMargin = lp.bottomMargin = px(12);
        shade.addView(sc, lp);
        shade.setFocusable(false);
        root.addView(shade, new FrameLayout.LayoutParams(-1, -1));
        panel = shade;
        return c;
    }

    private void closePanel() {
        calStop();
        if (panel != null) root.removeView(panel);
        panel = null;
        connectPanel = false;
        if (listening >= 0) {
            listening = -1;
            if (!playing) pad.releasePointerCapture();
        }
        refresh();
    }

    private TextView text(String s, int sp, int color) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        return t;
    }

    private TextView button(String s, boolean strong, View.OnClickListener l) {
        TextView b = new TextView(this);
        b.setText(s);
        b.setTextSize(15);
        b.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        b.setTextColor(strong ? PadView.BG : PadView.TEXT);
        b.setGravity(Gravity.CENTER);
        b.setMinHeight(px(46));
        b.setPadding(px(18), 0, px(18), 0);
        GradientDrawable g = new GradientDrawable();
        g.setCornerRadius(px(12));
        g.setColor(strong ? PadView.ACCENT : 0xFF2B323D);
        b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x40FFFFFF), g, null));
        b.setOnClickListener(l);
        b.setFocusable(false);
        b.setAccessibilityDelegate(new View.AccessibilityDelegate() {
            @Override public void onInitializeAccessibilityNodeInfo(View v, android.view.accessibility.AccessibilityNodeInfo i) {
                super.onInitializeAccessibilityNodeInfo(v, i);
                i.setClassName("android.widget.Button");
            }
        });
        return b;
    }

    private CheckBox check(String s, boolean on) {
        CheckBox b = new CheckBox(this);
        b.setText(s);
        b.setTextSize(15);
        b.setTextColor(PadView.TEXT);
        b.setChecked(on);
        b.setMinHeight(px(46));
        b.setFocusable(false);
        return b;
    }

    private View space(int h) {
        View v = new View(this);
        v.setLayoutParams(new LinearLayout.LayoutParams(1, px(h)));
        return v;
    }

    private LinearLayout.LayoutParams gap() {
        LinearLayout.LayoutParams p = wrap();
        p.rightMargin = px(10);
        return p;
    }

    private static LinearLayout.LayoutParams wrap() { return new LinearLayout.LayoutParams(-2, -2); }

    private int px(int dp) { return Math.round(dp * getResources().getDisplayMetrics().density); }

    @SuppressWarnings("deprecation")
    private void immersive() {
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_FULLSCREEN
                | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
    }
}
