package nexo.red;

import java.io.Closeable;
import java.io.IOException;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/**
 * Lado del PC. Lo usan el simulador y, más adelante, el mod. Busca a la tablet, la llama y se
 * reconecta solo. Todo ocurre en un hilo propio: el juego nunca espera a la red.
 */
public final class EnlacePC {
    public interface Oyente extends Vinculo.MuestraCodigo {
        void conectado(String nombre, String direccion);
        void cortado(String motivo);
        void llego(Mensaje m);
        void demora(double ms);
        void aviso(String texto);
    }

    private static final int SILENCIO_MS = 6000, LATIDO_MS = 1000;
    private final byte[] id;
    private final Vinculo.Claves claves;
    private final Oyente oyente;
    private final int udp;
    private final List<InetAddress> fijas = new ArrayList<>();
    /** Cada encendido lleva su número: salir de un mundo y entrar en otro muy rápido no deja dos hilos buscando. */
    private volatile int turno; private int turnos;
    private boolean vivo(int k) { return turno == k; }
    private volatile Canal canal;
    /** Lo que está abierto mientras busca o se presenta: apagar lo cierra, y el hilo viejo no llega a ocupar la puerta de la tablet. */ private Closeable abierto;
    private synchronized boolean abre(Closeable c, int k) { if (!vivo(k)) return false; abierto = c; return true; }

    public EnlacePC(byte[] id, Vinculo.Claves claves, Oyente oyente) { this(id, claves, oyente, Tipos.PUERTO_UDP); }
    public EnlacePC(byte[] id, Vinculo.Claves claves, Oyente oyente, int udp) { this.id = id; this.claves = claves; this.oyente = oyente; this.udp = udp; }

    /** Dirección escrita a mano, por si la red bloquea la búsqueda. */
    public void agregarDireccion(String ip) throws UnknownHostException { synchronized (fijas) { fijas.add(InetAddress.getByName(ip)); } }
    public boolean conectado() { return canal != null; }
    public synchronized void iniciar() { if (turno == 0) { int k = turno = ++turnos; EnlaceTablet.hilo("nexo-pc", () -> vida(k)); } }

    public synchronized void detener() {
        turno = 0;
        Canal c = canal;
        if (c != null) { try { c.enviar(new Mensaje(Tipos.ADIOS, new byte[0])); } catch (IOException e) { /* ya cortado */ } c.close(); }
        EnlaceTablet.cerrar(abierto); abierto = null;
    }

    public boolean enviar(Mensaje m) {
        Canal c = canal;
        if (c == null) return false;
        try { c.enviar(m); return true; } catch (IOException e) { c.close(); return false; }
    }

    private void vida(int k) {
        int intento = 0;
        while (vivo(k)) {
            try {
                Hallazgo h = buscar(intento++ % 4 == 3, k);
                if (h != null) { conversar(h, k); intento = 0; }
                else if (vivo(k)) EnlaceTablet.dormir(Math.min(4000, 500L * intento));
            } catch (IOException e) { if (vivo(k)) EnlaceTablet.dormir(1500); }
        }
    }

    private static final class Hallazgo { InetAddress donde; int puerto; byte[] id; String nombre; }

    /** Pregunta a toda la red. Cada cuarto intento pregunta aparato por aparato, por si el teléfono no reparte avisos generales. */
    private Hallazgo buscar(boolean unoPorUno, int k) throws IOException {
        byte[] p = Vinculo.unir(Tipos.PREGUNTA, id);
        try (DatagramSocket s = new DatagramSocket()) {
            if (!abre(s, k)) return null;
            s.setBroadcast(true);
            Set<InetAddress> destinos = new LinkedHashSet<>();
            synchronized (fijas) { destinos.addAll(fijas); }
            for (NetworkInterface n : Collections.list(NetworkInterface.getNetworkInterfaces())) {
                if (!n.isUp() || n.isLoopback()) continue;
                for (InterfaceAddress a : n.getInterfaceAddresses()) {
                    if (!(a.getAddress() instanceof Inet4Address)) continue;
                    if (a.getBroadcast() != null) destinos.add(a.getBroadcast());
                    if (unoPorUno && a.getAddress().isSiteLocalAddress() && a.getNetworkPrefixLength() >= 20) {
                        byte[] b = a.getAddress().getAddress();
                        int propio = b[3] & 255;
                        for (int i = 1; i < 255; i++) if (i != propio) { b[3] = (byte) i; destinos.add(InetAddress.getByAddress(b.clone())); }
                    }
                }
            }
            for (InetAddress d : destinos) try { s.send(new DatagramPacket(p, p.length, d, udp)); } catch (IOException e) { /* esa red no acepta: seguimos */ }
            long hasta = System.nanoTime() + 900_000_000L;
            byte[] b = new byte[256];
            while (vivo(k)) {
                int queda = (int) ((hasta - System.nanoTime()) / 1_000_000L);
                if (queda <= 0) return null;
                s.setSoTimeout(queda);
                DatagramPacket r = new DatagramPacket(b, b.length);
                try { s.receive(r); } catch (SocketTimeoutException e) { return null; } catch (IOException e) { continue; }
                int n = Tipos.RESPUESTA.length;
                if (r.getLength() < n + 19 || !Arrays.equals(Arrays.copyOf(b, n), Tipos.RESPUESTA)) continue;
                Hallazgo h = new Hallazgo();
                h.donde = r.getAddress();
                h.id = Arrays.copyOfRange(b, n, n + 16);
                h.puerto = ((b[n + 16] & 255) << 8) | (b[n + 17] & 255);
                boolean quiereVincular = b[n + 18] == 1;
                h.nombre = new String(b, n + 19, r.getLength() - n - 19, StandardCharsets.UTF_8);
                if (claves.buscar(h.id) != null || quiereVincular) return vivo(k) ? h : null;
            }
            return null;
        }
    }

    private void conversar(Hallazgo h, int k) {
        String motivo = "se cortó la conexión";
        boolean estuvo = false; Canal mio = null;
        Socket s = new Socket();
        try {
            if (!abre(s, k)) return;
            s.setTcpNoDelay(true);
            s.connect(new InetSocketAddress(h.donde, h.puerto), 3000);
            s.setSoTimeout(claves.buscar(h.id) == null ? 120_000 : 8000);
            Canal c = Vinculo.desdePC(s, id, h.id, claves, oyente);
            c.limiteDeSilencio(SILENCIO_MS);
            synchronized (this) { if (!vivo(k)) return; canal = mio = c; estuvo = true; }
            oyente.conectado(h.nombre, h.donde.getHostAddress());
            EnlaceTablet.hilo("nexo-latido", () -> { while (vivo(k) && canal == c) { enviar(Mensaje.hora(Tipos.IDA, System.nanoTime())); EnlaceTablet.dormir(LATIDO_MS); } });
            while (vivo(k)) {
                Mensaje m = c.recibir();
                if (m.tipo == Tipos.IDA) c.enviar(new Mensaje(Tipos.VUELTA, m.datos));
                else if (m.tipo == Tipos.VUELTA) oyente.demora((System.nanoTime() - m.marca()) / 1e6);
                else if (m.tipo == Tipos.ADIOS) { motivo = "la tablet se despidió"; break; }
                else oyente.llego(m);
            }
        } catch (Vinculo.Desconocido e) { oyente.aviso("La tablet no reconoce este PC. Toca «Vincular» en ella."); EnlaceTablet.dormir(2000);
        } catch (Vinculo.CodigoErrado e) { oyente.aviso("El código no coincidió. Mostraré uno nuevo."); EnlaceTablet.dormir(1500);
        } catch (IOException e) { if (!estuvo && vivo(k)) { oyente.aviso("No pude conectar con " + h.donde.getHostAddress() + ": " + e.getMessage()); EnlaceTablet.dormir(1500); }
        } finally {
            boolean ultimo; synchronized (this) { ultimo = canal == mio; if (ultimo) canal = null; }
            EnlaceTablet.cerrar(s);
            if (estuvo && ultimo) oyente.cortado(motivo);
        }
    }
}
