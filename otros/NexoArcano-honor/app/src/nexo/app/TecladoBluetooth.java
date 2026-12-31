package nexo.app;

import android.annotation.SuppressLint;
import android.bluetooth.*;
import android.content.Context;
import android.os.*;
import java.util.*;

/** Hace que la tablet se presente ante el PC como un teclado y un mouse Bluetooth comunes. */
@SuppressLint("MissingPermission")
public final class TecladoBluetooth {
    public interface Oyente { void estado(String texto, boolean conectado); }
    private static final byte[] FORMA = b(
        0x05,0x01,0x09,0x06,0xA1,0x01,0x85,0x01, 0x05,0x07,0x19,0xE0,0x29,0xE7,0x15,0x00,0x25,0x01,0x75,0x01,0x95,0x08,0x81,0x02, 0x95,0x01,0x75,0x08,0x81,0x03,
        0x95,0x05,0x75,0x01,0x05,0x08,0x19,0x01,0x29,0x05,0x91,0x02,0x95,0x01,0x75,0x03,0x91,0x03, 0x95,0x06,0x75,0x08,0x15,0x00,0x25,0x65,0x05,0x07,0x19,0x00,0x29,0x65,0x81,0x00,0xC0,
        0x05,0x01,0x09,0x02,0xA1,0x01,0x85,0x02,0x09,0x01,0xA1,0x00, 0x05,0x09,0x19,0x01,0x29,0x03,0x15,0x00,0x25,0x01,0x95,0x03,0x75,0x01,0x81,0x02,0x95,0x01,0x75,0x05,0x81,0x03,
        0x05,0x01,0x09,0x30,0x09,0x31,0x09,0x38,0x15,0x81,0x25,0x7F,0x75,0x08,0x95,0x03,0x81,0x06,0xC0,0xC0);
    private static byte[] b(int... v) { byte[] r = new byte[v.length]; for (int i = 0; i < r.length; i++) r[i] = (byte) v[i]; return r; }

    private final Context c; private final Oyente oye; private final BluetoothAdapter radio; private BluetoothHidDevice hid; private BluetoothDevice pc; private boolean registrado; private final HandlerThread hilo = new HandlerThread("teclas"); private final Handler h;
    /** Teclado de Windows en español de España: la tilde está en otra tecla que en el latinoamericano. */
    public volatile boolean espana;

    public TecladoBluetooth(Context c, Oyente o) { this.c = c; oye = o; BluetoothManager m = c.getSystemService(BluetoothManager.class); radio = m == null ? null : m.getAdapter(); hilo.start(); h = new Handler(hilo.getLooper()); }

    public void abrir() {
        if (radio == null) { oye.estado("Este aparato no tiene Bluetooth.", false); return; }
        if (!radio.isEnabled()) { oye.estado("El Bluetooth está apagado. Enciéndelo y vuelve a tocar aquí.", false); return; }
        if (hid != null) { registrar(); return; }
        oye.estado("Preguntando al sistema…", false);
        boolean ok = radio.getProfileProxy(c, new BluetoothProfile.ServiceListener() {
            @Override public void onServiceConnected(int p, BluetoothProfile x) { hid = (BluetoothHidDevice) x; registrar(); }
            @Override public void onServiceDisconnected(int p) { hid = null; registrado = false; pc = null; oye.estado("El sistema cerró el servicio de teclado.", false); }
        }, BluetoothProfile.HID_DEVICE);
        if (!ok) oye.estado("NO SIRVE: el fabricante desactivó el teclado Bluetooth.", false);
    }
    private void registrar() {
        if (registrado) { oye.estado(pc == null ? "Listo. Falta unirse al PC." : "Unida al PC.", pc != null); return; }
        BluetoothHidDeviceAppSdpSettings s = new BluetoothHidDeviceAppSdpSettings("Nexo Arcano", "Teclado y mouse", "Nexo Arcano", BluetoothHidDevice.SUBCLASS1_COMBO, FORMA);
        boolean ok = hid.registerApp(s, null, null, h::post, new BluetoothHidDevice.Callback() {
            @Override public void onAppStatusChanged(BluetoothDevice d, boolean r) { registrado = r; if (!r) pc = null; oye.estado(r ? "SÍ SIRVE. Ahora busca «" + radio.getName() + "» desde Windows." : "El sistema dio de baja el teclado. Toca para volver a activarlo.", false); if (r && d != null) hid.connect(d); }
            @Override public void onConnectionStateChanged(BluetoothDevice d, int e) { if (e == BluetoothProfile.STATE_CONNECTED) { pc = d; oye.estado("Unida a " + d.getName() + ". Prueba escribir.", true); } else if (e == BluetoothProfile.STATE_DISCONNECTED && d.equals(pc)) { pc = null; oye.estado("Se cortó la unión con el PC.", false); } }
            @Override public void onGetReport(BluetoothDevice d, byte t, byte id, int n) { hid.replyReport(d, t, id, new byte[id == 1 ? 8 : 4]); }
        });
        if (!ok) oye.estado("NO SIRVE: el sistema rechazó el teclado Bluetooth.", false);
    }
    public List<BluetoothDevice> conocidos() { return radio == null || !radio.isEnabled() ? Collections.emptyList() : new ArrayList<>(radio.getBondedDevices()); }
    public void unir(BluetoothDevice d) { if (hid != null && registrado) hid.connect(d); }
    public boolean listo() { return pc != null; }
    /** Ninguna tecla queda apretada: se sueltan todas antes de salir. */
    public void soltar() { manda(1, new byte[8]); manda(2, new byte[4]); }
    public void cerrar() { h.post(() -> { soltarYa(); if (hid != null && registrado) hid.unregisterApp(); registrado = false; }); }
    private void soltarYa() { if (hid != null && pc != null) { hid.sendReport(pc, 1, new byte[8]); hid.sendReport(pc, 2, new byte[4]); } }
    private void manda(int id, byte[] d) { h.post(() -> { BluetoothHidDevice x = hid; BluetoothDevice p = pc; if (x != null && p != null) x.sendReport(p, id, d); }); }

    public void mouse(int botones, int dx, int dy, int rueda) { manda(2, b(botones, lim(dx), lim(dy), lim(rueda))); }
    private static int lim(int v) { return Math.max(-127, Math.min(127, v)); }

    public void escribir(String t) { h.post(() -> { for (int i = 0; i < t.length(); i++) letra(t.charAt(i)); soltarYa(); }); }
    private void letra(char ch) {
        String tilde = "áéíóúÁÉÍÓÚüÜ"; int k = tilde.indexOf(ch);
        if (k >= 0) { boolean di = k >= 10; pulsa(espana ? 0x34 : 0x2F, di); char base = di ? (k == 10 ? 'u' : 'U') : "aeiouAEIOU".charAt(k); letra(base); return; }
        if (ch >= 'a' && ch <= 'z') pulsa(ch - 'a' + 4, false); else if (ch >= 'A' && ch <= 'Z') pulsa(ch - 'A' + 4, true); else if (ch >= '1' && ch <= '9') pulsa(ch - '1' + 0x1E, false);
        else switch (ch) { case '0': pulsa(0x27, false); break; case ' ': pulsa(0x2C, false); break; case '\n': pulsa(0x28, false); break; case '\b': pulsa(0x2A, false); break; case 'ñ': pulsa(0x33, false); break; case 'Ñ': pulsa(0x33, true); break; case ',': pulsa(0x36, false); break; case '.': pulsa(0x37, false); break; case '-': pulsa(0x38, false); break; case '!': pulsa(0x1E, true); break; case '?': pulsa(0x2D, true); break; case '¿': pulsa(0x2E, !espana ? false : true); break; case '¡': pulsa(0x2E, !espana); break; default: }
    }
    private void pulsa(int tecla, boolean mayus) { if (hid == null || pc == null) return; hid.sendReport(pc, 1, b(mayus ? 2 : 0, 0, tecla, 0, 0, 0, 0, 0)); SystemClock.sleep(9); hid.sendReport(pc, 1, new byte[8]); SystemClock.sleep(9); }
}
