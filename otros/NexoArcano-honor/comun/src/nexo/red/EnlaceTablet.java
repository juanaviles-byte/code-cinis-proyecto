package nexo.red;

import java.io.IOException;
import java.net.*;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

/** Lado de la tablet: responde cuando el PC la busca y espera su llamada. El PC siempre inicia. */
public final class EnlaceTablet {
    public interface Oyente {
        void conectado(String direccion);
        void cortado(String motivo);
        void llego(Mensaje m);
        /** Se llama en un hilo de red: puede esperar a que la persona escriba el código. */
        String pedirCodigo() throws IOException;
        void aviso(String texto);
    }

    private static final int SILENCIO_MS = 6000;
    private final byte[] id;
    private final String nombre;
    private final Vinculo.Claves claves;
    private final Oyente oyente;
    private final int tcp, udp;
    private volatile boolean vivo, vinculando;
    private volatile ServerSocket puerta;
    private volatile DatagramSocket oreja;
    private volatile Canal canal;

    public EnlaceTablet(byte[] id, String nombre, Vinculo.Claves claves, Oyente oyente) { this(id, nombre, claves, oyente, Tipos.PUERTO_TCP, Tipos.PUERTO_UDP); }
    public EnlaceTablet(byte[] id, String nombre, Vinculo.Claves claves, Oyente oyente, int tcp, int udp) {
        this.id = id; this.nombre = nombre; this.claves = claves; this.oyente = oyente; this.tcp = tcp; this.udp = udp;
    }

    public void vincular(boolean si) { vinculando = si; }
    public boolean conectado() { return canal != null; }

    public synchronized void iniciar() {
        if (vivo) return;
        vivo = true;
        hilo("nexo-oreja", this::escuchar);
        hilo("nexo-puerta", this::atender);
    }

    public synchronized void detener() {
        vivo = false;
        cerrar(puerta); cerrar(oreja); cerrar(canal);
    }

    /** Devuelve falso si no hay conexión: quien llama decide qué mostrar. No llamar desde la pantalla. */
    public boolean enviar(Mensaje m) {
        Canal c = canal;
        if (c == null) return false;
        try { c.enviar(m); return true; } catch (IOException e) { c.close(); return false; }
    }

    private void escuchar() {
        while (vivo) {
            try (DatagramSocket s = new DatagramSocket(null)) {
                s.setReuseAddress(true);
                s.bind(new InetSocketAddress(udp));
                s.setBroadcast(true);
                oreja = s;
                byte[] b = new byte[64];
                while (vivo) {
                    DatagramPacket p = new DatagramPacket(b, b.length);
                    s.receive(p);
                    int n = Tipos.PREGUNTA.length;
                    if (p.getLength() < n + 16 || !Arrays.equals(Arrays.copyOf(b, n), Tipos.PREGUNTA)) continue;
                    boolean conocido = claves.buscar(Arrays.copyOfRange(b, n, n + 16)) != null;
                    if (!conocido && !vinculando) continue;
                    byte[] nom = nombre.getBytes(StandardCharsets.UTF_8);
                    byte[] r = ByteBuffer.allocate(Tipos.RESPUESTA.length + 19 + nom.length).put(Tipos.RESPUESTA).put(id)
                        .putShort((short) tcp).put((byte) (vinculando ? 1 : 0)).put(nom).array();
                    s.send(new DatagramPacket(r, r.length, p.getSocketAddress()));
                }
            } catch (IOException e) { if (vivo) dormir(1000); }
        }
    }

    private void atender() {
        while (vivo) {
            try (ServerSocket ss = new ServerSocket()) {
                ss.setReuseAddress(true);
                ss.bind(new InetSocketAddress(tcp));
                puerta = ss;
                while (vivo) conversar(ss.accept());
            } catch (IOException e) { if (vivo) { oyente.aviso("No pude abrir la puerta de red: " + e.getMessage()); dormir(1500); } }
        }
    }

    private void conversar(Socket s) {
        String motivo = "se cortó la conexión";
        boolean estuvo = false;
        try {
            s.setTcpNoDelay(true);
            s.setSoTimeout(vinculando ? 120_000 : 8000);
            Canal c = Vinculo.desdeTablet(s, id, claves, vinculando, oyente::pedirCodigo);
            vinculando = false;
            c.limiteDeSilencio(SILENCIO_MS);
            canal = c; estuvo = true;
            oyente.conectado(s.getInetAddress().getHostAddress());
            c.enviar(Mensaje.letras(Tipos.ESTADO, "aparato=" + nombre));
            while (vivo) {
                Mensaje m = c.recibir();
                if (m.tipo == Tipos.IDA) { c.enviar(new Mensaje(Tipos.VUELTA, m.datos)); continue; }
                if (m.tipo == Tipos.ADIOS) { motivo = "el PC se despidió"; break; }
                oyente.llego(m);
            }
        } catch (Vinculo.CodigoErrado e) { oyente.aviso("El código no coincide. Prueba con el código nuevo.");
        } catch (IOException e) { if (!estuvo && vivo) oyente.aviso("Intento fallido: " + e.getMessage());
        } finally {
            canal = null;
            cerrar(s);
            if (estuvo) oyente.cortado(motivo);
        }
    }

    static void hilo(String n, Runnable r) { Thread t = new Thread(r, n); t.setDaemon(true); t.start(); }
    static void dormir(long ms) { try { Thread.sleep(ms); } catch (InterruptedException e) { Thread.currentThread().interrupt(); } }
    static void cerrar(java.io.Closeable c) { if (c != null) try { c.close(); } catch (IOException e) { /* nada que hacer */ } }
}
