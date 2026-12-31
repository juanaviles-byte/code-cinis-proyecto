package nexo.pruebas;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import nexo.red.*;

/** Recorre el enlace completo dentro de este PC: vínculo, código malo, texto, signo, demora y reconexión. */
public final class PruebaRed {
    static int bien, mal;
    static void ver(String que, boolean ok) { if (ok) bien++; else mal++; System.out.println((ok ? "  bien  " : "  MAL   ") + que); }

    static final class PC implements EnlacePC.Oyente {
        final BlockingQueue<String> codigos = new LinkedBlockingQueue<>(), sucesos = new LinkedBlockingQueue<>();
        final BlockingQueue<Mensaje> llegados = new LinkedBlockingQueue<>(); final BlockingQueue<Double> demoras = new LinkedBlockingQueue<>();
        public void mostrar(String c) { codigos.add(c); } public void ocultar() {}
        public void conectado(String n, String d) { sucesos.add("conectado " + n); } public void cortado(String m) { sucesos.add("cortado"); }
        public void llego(Mensaje m) { llegados.add(m); } public void demora(double ms) { demoras.add(ms); } public void aviso(String t) { sucesos.add("aviso " + t); }
    }
    static final class Tablet implements EnlaceTablet.Oyente {
        final BlockingQueue<String> sucesos = new LinkedBlockingQueue<>(), teclado = new LinkedBlockingQueue<>(); final BlockingQueue<Mensaje> llegados = new LinkedBlockingQueue<>();
        public void conectado(String d) { sucesos.add("conectado"); } public void cortado(String m) { sucesos.add("cortado"); }
        public void llego(Mensaje m) { llegados.add(m); } public void aviso(String t) { sucesos.add("aviso " + t); }
        public String pedirCodigo() throws IOException { try { return teclado.poll(15, TimeUnit.SECONDS); } catch (InterruptedException e) { throw new IOException(e); } }
    }
    static String esperar(BlockingQueue<String> q, String empieza, int seg) throws InterruptedException {
        long fin = System.nanoTime() + seg * 1_000_000_000L;
        while (System.nanoTime() < fin) { String s = q.poll(200, TimeUnit.MILLISECONDS); if (s != null && s.startsWith(empieza)) return s; }
        return null;
    }

    public static void main(String[] a) throws Exception {
        int tcp = 47911, udp = 47912;
        Path dir = Files.createTempDirectory("nexo-prueba");
        ClavesArchivo cp = new ClavesArchivo(dir.resolve("pc").toFile()), ct = new ClavesArchivo(dir.resolve("tab").toFile());
        PC pc = new PC(); Tablet tab = new Tablet();
        EnlaceTablet et = new EnlaceTablet(ct.id(), "Tablet de prueba", ct, tab, tcp, udp);
        EnlacePC ep = new EnlacePC(cp.id(), cp, pc, udp);
        ep.agregarDireccion("127.0.0.1");
        et.iniciar(); ep.iniciar();
        Thread.sleep(2500);
        ver("sin permiso para vincular, nadie se conecta", !ep.conectado() && pc.codigos.isEmpty());

        et.vincular(true);
        String c1 = pc.codigos.poll(12, TimeUnit.SECONDS);
        ver("el PC muestra un código de seis números", c1 != null && c1.matches("\\d{6}"));
        tab.teclado.add(c1.equals("111111") ? "222222" : "111111");
        ver("un código equivocado se rechaza", esperar(tab.sucesos, "aviso El código", 12) != null && !ep.conectado() && cp.buscar(ct.id()) == null && ct.buscar(cp.id()) == null);
        String c2 = pc.codigos.poll(15, TimeUnit.SECONDS);
        ver("el siguiente código existe", c2 != null);
        tab.teclado.add(c2);
        ver("con el código correcto se vinculan", esperar(pc.sucesos, "conectado Tablet", 12) != null);
        esperar(tab.sucesos, "conectado", 5);
        ver("ambos guardan la misma clave", Arrays.equals(cp.buscar(ct.id()), ct.buscar(cp.id())) && cp.buscar(ct.id()) != null);

        String frase = "¡El ñandú comió piñones, qué güeno! ÁÉÍÓÚÜÑ 🔥";
        et.enviar(Mensaje.texto(7, frase));
        byte[] signo = new byte[1024]; for (int i = 0; i < 1024; i++) signo[i] = (byte) (i * 7);
        et.enviar(Mensaje.signo(8, signo));
        Mensaje m = null; for (int i = 0; i < 5 && (m == null || m.tipo != Tipos.TEXTO); i++) m = pc.llegados.poll(3, TimeUnit.SECONDS);
        ver("el texto llega idéntico, con ñ y tildes", m != null && m.id() == 7 && frase.equals(m.textoConId()));
        m = pc.llegados.poll(3, TimeUnit.SECONDS);
        ver("el signo de 32×32 llega idéntico", m != null && m.tipo == Tipos.SIGNO && m.id() == 8 && Arrays.equals(signo, m.cuerpo()));
        ep.enviar(Mensaje.letras(Tipos.ESTADO, "pide=letrero"));
        m = tab.llegados.poll(3, TimeUnit.SECONDS);
        ver("el estado del juego llega a la tablet", m != null && m.letras().equals("pide=letrero"));
        et.enviar(Mensaje.pedido(9, "trazo:chispa", signo)); m = null; for (int i = 0; i < 5 && (m == null || m.tipo != Tipos.PEDIDO); i++) m = pc.llegados.poll(3, TimeUnit.SECONDS); // el saludo de la tablet puede llegar en medio
        ver("un pedido llega con su clave y sus datos", m != null && m.tipo == Tipos.PEDIDO && m.sano() && m.id() == 9 && m.clave().equals("trazo:chispa") && Arrays.equals(signo, m.datosPedido()));
        ep.enviar(Mensaje.respuesta(9, false, "materiales")); m = tab.llegados.poll(3, TimeUnit.SECONDS);
        ver("el «no» del juego vuelve con su razón", m != null && m.sano() && m.id() == 9 && !m.si() && m.razon().equals("materiales"));
        ver("un pedido dañado se reconoce", !new Mensaje(Tipos.PEDIDO, new byte[] {0, 0, 0, 1, 90, 1}).sano() && !new Mensaje(Tipos.PEDIDO, new byte[2]).sano() && !new Mensaje(Tipos.RESPUESTA_JUEGO, new byte[4]).sano());
        Double d = pc.demoras.poll(4, TimeUnit.SECONDS);
        ver("se mide la demora" + (d == null ? "" : String.format(" (%.2f ms dentro del PC)", d)), d != null);

        pc.sucesos.clear(); pc.codigos.clear();
        et.detener();
        ver("el PC nota el corte", esperar(pc.sucesos, "cortado", 9) != null);
        ver("enviar sin conexión no falla, solo avisa", !et.enviar(Mensaje.texto(9, "x")));
        EnlaceTablet et2 = new EnlaceTablet(ct.id(), "Tablet de prueba", ct, tab, tcp, udp);
        et2.iniciar();
        ver("se reconecta solo y sin pedir código", esperar(pc.sucesos, "conectado", 15) != null && pc.codigos.isEmpty());
        // salir y volver muy rápido: nunca queda apagada ni con dos puertas
        for (int i = 0; i < 25; i++) { et2.detener(); et2.iniciar(); if (i % 5 == 0) Thread.sleep(15); }
        pc.sucesos.clear(); tab.sucesos.clear(); long fin = System.nanoTime() + 15_000_000_000L; while (System.nanoTime() < fin && !(et2.conectado() && ep.conectado())) Thread.sleep(50); Thread.sleep(300);
        pc.llegados.clear(); ver("salir y volver 25 veces seguidas: la red sigue viva", et2.enviar(Mensaje.texto(10, "ñ")) && (m = pc.llegados.poll(3, TimeUnit.SECONDS)) != null);
        long hilos = Thread.getAllStackTraces().keySet().stream().filter(t -> t.getName().equals("nexo-puerta") || t.getName().equals("nexo-oreja")).count(); ver("queda una sola puerta y una sola oreja (" + hilos + " hilos)", hilos == 2);
        ver("ningún aviso de puerta ocupada", tab.sucesos.stream().noneMatch(s -> s.contains("puerta")));
        ep.detener(); et2.detener();
        System.out.println("Red: " + bien + " bien, " + mal + " mal");
        System.exit(mal == 0 ? 0 : 1);
    }
}
