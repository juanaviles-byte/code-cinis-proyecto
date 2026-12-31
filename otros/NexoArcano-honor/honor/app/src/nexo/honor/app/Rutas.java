package nexo.honor.app;

import java.net.*;
import java.util.*;

/** Los tres caminos hasta el PC, por el nombre que les pone el sistema. No depende de Android. */
final class Rutas {
    static final int USB = 0, WIFI = 1, BLUETOOTH = 2; static final String[] NOMBRE = {"Cable USB", "Wi-Fi", "Bluetooth"};
    private Rutas() { }
    static int cual(String n) { n = n.toLowerCase(Locale.ROOT); if (n.startsWith("rndis") || n.startsWith("usb") || n.startsWith("ncm") || n.startsWith("ecm")) return USB; if (n.startsWith("bt-pan") || n.startsWith("bnep") || n.startsWith("bt_pan")) return BLUETOOTH; if (n.startsWith("wlan") || n.startsWith("swlan") || n.startsWith("ap") || n.startsWith("softap") || n.startsWith("wifi") || n.startsWith("eth")) return WIFI; return -1; }
    /** Una mirada: la dirección de cada camino. */
    static String[] mira() { String[] d = new String[3]; try { for (NetworkInterface n : Collections.list(NetworkInterface.getNetworkInterfaces())) { int c = cual(n.getName()); if (c < 0 || !n.isUp()) continue; for (InterfaceAddress a : n.getInterfaceAddresses()) if (a.getAddress() instanceof Inet4Address && !a.getAddress().isLoopbackAddress() && !a.getAddress().isLinkLocalAddress() && d[c] == null) d[c] = a.getAddress().getHostAddress(); } } catch (SocketException e) { /* se vuelve a mirar */ } return d; }
    /** Por qué camino llega esa dirección, o -1. */
    static int hacia(String pc) { try { byte[] p = InetAddress.getByName(pc).getAddress(); for (NetworkInterface n : Collections.list(NetworkInterface.getNetworkInterfaces())) for (InterfaceAddress a : n.getInterfaceAddresses()) if (a.getAddress() instanceof Inet4Address && misma(a.getAddress().getAddress(), p, a.getNetworkPrefixLength())) return cual(n.getName()); } catch (java.io.IOException e) { /* no se sabe */ } return -1; }
    static boolean misma(byte[] a, byte[] b, int bits) { if (a.length != b.length) return false; for (int i = 0; i < bits; i++) if (((a[i / 8] ^ b[i / 8]) >> (7 - i % 8) & 1) != 0) return false; return true; }
}
