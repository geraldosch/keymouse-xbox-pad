package br.com.tecladopad;

import android.annotation.SuppressLint;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothHidDevice;
import android.bluetooth.BluetoothHidDeviceAppSdpSettings;
import android.bluetooth.BluetoothManager;
import android.bluetooth.BluetoothProfile;
import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import java.util.ArrayList;
import java.util.List;

/** Faz o celular se apresentar como controle Bluetooth (perfil HID Device do Android 9+). */
@SuppressLint("MissingPermission") // a Activity só chama depois de receber a permissão
final class HidLink {
    interface Listener { void onLinkChanged(); }

    enum Status { NO_BLUETOOTH, OFF, STARTING, UNSUPPORTED, BLOCKED, READY, CONNECTING, CONNECTED }

    private final Context ctx;
    private final Listener listener;
    private final Handler ui = new Handler(Looper.getMainLooper());
    final BluetoothAdapter adapter;
    private BluetoothHidDevice hid;
    private volatile BluetoothDevice host;
    private BluetoothDevice connecting;
    private boolean registered, asked, unsupported, active;
    private int failures, layout;
    private String autoAddress;
    /** Última tentativa automática de conectar na TV salva. */
    private long lastAutoTry;

    /** Durante o pareamento com outra TV, não tenta a TV salva. */
    void holdAuto(long ms) { lastAutoTry = android.os.SystemClock.elapsedRealtime() + ms; }

    HidLink(Context c, Listener l) {
        ctx = c.getApplicationContext();
        listener = l;
        BluetoothManager bm = (BluetoothManager) ctx.getSystemService(Context.BLUETOOTH_SERVICE);
        adapter = bm == null ? null : bm.getAdapter();
    }

    Status status() {
        if (adapter == null) return Status.NO_BLUETOOTH;
        if (!adapter.isEnabled()) return Status.OFF;
        if (unsupported) return Status.UNSUPPORTED;
        if (host != null) return Status.CONNECTED;
        if (!registered) return failures > 4 ? Status.BLOCKED : Status.STARTING;
        return connecting != null ? Status.CONNECTING : Status.READY;
    }

    String hostName() { BluetoothDevice d = host != null ? host : connecting; return d == null ? "" : label(d); }

    static String label(BluetoothDevice d) {
        String n = d.getName();
        return n == null || n.isEmpty() ? d.getAddress() : n;
    }

    /** Chamar com a tela aberta: o Android só aceita o registro de app em primeiro plano. */
    void start(int layout, String autoAddress) {
        this.layout = layout;
        this.autoAddress = autoAddress;
        active = true;
        ui.removeCallbacks(watch);
        ui.post(watch);
    }

    void pause() {
        active = false;
        ui.removeCallbacks(watch);
    }

    private final Runnable watch = new Runnable() {
        @Override public void run() {
            if (!active) return;
            ensure();
            ui.postDelayed(this, 1500);
        }
    };

    private void ensure() {
        if (adapter == null) return;
        if (!adapter.isEnabled()) { forget(); changed(); return; }
        if (hid == null) {
            if (asked || unsupported) return;
            asked = true;
            if (!adapter.getProfileProxy(ctx, service, BluetoothProfile.HID_DEVICE)) unsupported = true;
            else ui.postDelayed(() -> {
                if (hid == null && asked && adapter.isEnabled()) { unsupported = true; changed(); }
            }, 6000);
            changed();
            return;
        }
        if (!registered) { register(); return; }
        // TV caiu, desligou ou foi ligada depois do app: tenta de novo a cada 6 s enquanto o app está aberto
        long now = android.os.SystemClock.elapsedRealtime();
        if (host == null && connecting == null && autoAddress != null && now - lastAutoTry > 6000) {
            lastAutoTry = now;
            for (BluetoothDevice d : paired()) if (d.getAddress().equals(autoAddress)) { connect(d); break; }
        }
    }

    private void register() {
        BluetoothHidDeviceAppSdpSettings sdp = new BluetoothHidDeviceAppSdpSettings(
                "Gamepad", "Wireless Gamepad", "TecladoPad",
                BluetoothHidDevice.SUBCLASS2_GAMEPAD, Pad.descriptor(layout));
        boolean ok = false;
        try {
            ok = hid.registerApp(sdp, null, null, ctx.getMainExecutor(), callback);
        } catch (RuntimeException ignored) { }
        if (!ok) failures++;
        changed();
    }

    private final BluetoothProfile.ServiceListener service = new BluetoothProfile.ServiceListener() {
        @Override public void onServiceConnected(int profile, BluetoothProfile proxy) {
            ui.post(() -> { hid = (BluetoothHidDevice) proxy; unsupported = false; if (active) ensure(); });
        }
        @Override public void onServiceDisconnected(int profile) { ui.post(() -> { forget(); changed(); }); }
    };

    private void forget() {
        hid = null;
        host = null;
        connecting = null;
        registered = asked = false;
        failures = 0;
    }

    private final BluetoothHidDevice.Callback callback = new BluetoothHidDevice.Callback() {
        @Override public void onAppStatusChanged(BluetoothDevice plugged, boolean reg) {
            registered = reg;
            if (reg) {
                failures = 0;
                if (autoAddress != null && host == null) {
                    for (BluetoothDevice d : paired()) if (d.getAddress().equals(autoAddress)) connect(d);
                }
            } else {
                host = null;
                connecting = null;
            }
            changed();
        }

        @Override public void onConnectionStateChanged(BluetoothDevice d, int state) {
            if (state == BluetoothProfile.STATE_CONNECTED) { host = d; connecting = null; autoAddress = d.getAddress(); }
            else if (state == BluetoothProfile.STATE_CONNECTING) connecting = d;
            else {
                if (d.equals(host)) host = null;
                if (d.equals(connecting)) connecting = null;
            }
            changed();
        }

        @Override public void onGetReport(BluetoothDevice d, byte type, byte id, int size) {
            if (hid == null) return;
            if (type == BluetoothHidDevice.REPORT_TYPE_INPUT && id == Pad.REPORT_ID)
                hid.replyReport(d, type, id, Pad.report(new Pad.State(), layout));
            else hid.reportError(d, BluetoothHidDevice.ERROR_RSP_INVALID_RPT_ID);
        }

        @Override public void onSetReport(BluetoothDevice d, byte type, byte id, byte[] data) {
            if (hid != null) hid.reportError(d, BluetoothHidDevice.ERROR_RSP_SUCCESS);
        }
    };

    List<BluetoothDevice> paired() {
        return adapter == null || !adapter.isEnabled() ? new ArrayList<>() : new ArrayList<>(adapter.getBondedDevices());
    }

    boolean connected() { return host != null; }

    BluetoothDevice host() { return host; }

    void connect(BluetoothDevice d) {
        if (hid == null || !registered || d.equals(host)) return;
        if (host != null) hid.disconnect(host);
        connecting = hid.connect(d) ? d : null;
        changed();
        ui.postDelayed(() -> { if (d.equals(connecting)) { connecting = null; changed(); } }, 12000);
    }

    void disconnect() {
        autoAddress = null;
        if (hid != null && host != null) hid.disconnect(host);
    }

    boolean send(byte[] report) {
        BluetoothHidDevice h = hid;
        BluetoothDevice d = host;
        if (h == null || d == null) return false;
        try {
            return h.sendReport(d, Pad.REPORT_ID, report);
        } catch (RuntimeException e) {
            return false;
        }
    }

    /** Muda o formato do controle; a TV precisa parear de novo para enxergar a diferença. */
    void changeLayout(int newLayout) {
        layout = newLayout;
        if (hid != null && registered) { hid.unregisterApp(); }
    }

    void close() {
        active = false;
        ui.removeCallbacksAndMessages(null);
        if (hid != null) {
            try { hid.unregisterApp(); } catch (RuntimeException ignored) { }
            adapter.closeProfileProxy(BluetoothProfile.HID_DEVICE, hid);
        }
        forget();
    }

    private void changed() { ui.post(listener::onLinkChanged); }
}
