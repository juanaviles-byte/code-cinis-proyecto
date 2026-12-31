package nexo.pruebas;

import java.io.*;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;
import java.util.concurrent.*;
import nexo.red.*;

/** Actualiza la app por el vínculo real, dentro de este PC: envío, corte a la mitad, archivos dañados y versiones viejas. */
public final class PruebaActualizacion {
    static int bien, mal; static void ver(String q, boolean ok) { if (ok) bien++; else mal++; System.out.println((ok ? "  bien  " : "  MAL   ") + q); }
    static final class Oye implements Descarga.Oyente {
        final BlockingQueue<String> q = new LinkedBlockingQueue<>(); volatile File apk; volatile Version v;
        public void nueva(Version v) { this.v = v; q.add("nueva " + v.nombre); } public void alDia(boolean p) { q.add("al día " + p); } public void avance(int c) { q.add("avance " + c); }
        public void lista(Version v, File f) { apk = f; q.add("lista"); } public void fallo(String m) { q.add("fallo " + m); }
        String espera(String e, int seg) throws InterruptedException { long fin = System.nanoTime() + seg * 1_000_000_000L; while (System.nanoTime() < fin) { String s = q.poll(100, TimeUnit.MILLISECONDS); if (s != null && s.startsWith(e)) return s; } return null; }
    }
    static String hexa(byte[] d) throws Exception { StringBuilder s = new StringBuilder(); for (byte b : MessageDigest.getInstance("SHA-256").digest(d)) s.append(String.format("%02x", b)); return s.toString(); }
    static void publica(Path dir, int edicion, String archivo, int codigo, String nombre, String huella) throws IOException { publica(dir, Reparto.ficha(edicion), "edicion=" + edicion + "\n", archivo, codigo, nombre, huella); }
    static void publica(Path dir, String ficha, String dice, String archivo, int codigo, String nombre, String huella) throws IOException { Files.write(dir.resolve(ficha), (dice + "codigo=" + codigo + "\nnombre=" + nombre + "\narchivo=" + archivo + "\nhuella=" + huella + "\nnovedades=Más ceniza, ñandú incluido.\n").getBytes(StandardCharsets.UTF_8)); }
    static int restos(File d) { File[] f = d.listFiles(); return f == null ? 0 : f.length; }

    public static void main(String[] a) throws Exception {
        Path dir = Files.createTempDirectory("nexo-act"), pc = Files.createDirectory(dir.resolve("pc")); File guarda = dir.resolve("tablet").toFile();
        byte[] app = new byte[1_500_123]; new Random(5).nextBytes(app); Files.write(pc.resolve("App-9.9.apk"), app); publica(pc, 2, "App-9.9.apk", 20, "9.9", hexa(app));
        Reparto rep = new Reparto(pc.toFile()); Oye oye = new Oye();

        // por el vínculo real, con un corte a la mitad
        ClavesArchivo cp = new ClavesArchivo(dir.resolve("cp").toFile()), ct = new ClavesArchivo(dir.resolve("ct").toFile()); byte[] clave = new byte[32]; Arrays.fill(clave, (byte) 3); cp.guardar(ct.id(), clave); ct.guardar(cp.id(), clave);
        Descarga[] des = new Descarga[1]; EnlaceTablet[] et = new EnlaceTablet[1]; EnlacePC[] ep = new EnlacePC[1]; List<Integer> pedidos = Collections.synchronizedList(new ArrayList<>()); int[] corta = {8}; CountDownLatch cortada = new CountDownLatch(1); boolean[] solo = {false}; java.util.concurrent.atomic.AtomicInteger llegados = new java.util.concurrent.atomic.AtomicInteger();
        EnlaceTablet.Oyente ot = new EnlaceTablet.Oyente() { public void conectado(String d) { if (solo[0]) des[0].alUnirse(); } public void cortado(String m) {} public void aviso(String t) {} public String pedirCodigo() { return ""; } public void llego(Mensaje m) { llegados.incrementAndGet(); des[0].llego(m); } };
        CountDownLatch unidos = new CountDownLatch(1); EnlacePC.Oyente op = new EnlacePC.Oyente() {
            public void mostrar(String c) {} public void ocultar() {} public void demora(double ms) {} public void aviso(String t) {} public void cortado(String m) {}
            public void conectado(String n, String d) { unidos.countDown(); }
            public void llego(Mensaje m) { if (m.tipo == Tipos.PIDE_PARTE) { pedidos.add(ByteBuffer.wrap(m.datos).getInt(4)); if (--corta[0] == 0) { et[0].detener(); cortada.countDown(); return; } } Mensaje r = rep.atender(m); if (r != null) ep[0].enviar(r); }
        };
        et[0] = new EnlaceTablet(ct.id(), "Tablet", ct, ot, 47921, 47922); des[0] = new Descarga(guarda, 2, 10, m -> et[0].enviar(m), oye); ep[0] = new EnlacePC(cp.id(), cp, op, 47922); ep[0].agregarDireccion("127.0.0.1"); et[0].iniciar(); ep[0].iniciar();
        ver("al conectarse, el PC no ofrece nada por su cuenta", unidos.await(15, TimeUnit.SECONDS) && nada(llegados)); solo[0] = true; des[0].alUnirse();
        ver("si la app pregunta con su edición, recibe la suya", oye.espera("nueva 9.9", 15) != null && oye.v.novedades.equals("Más ceniza, ñandú incluido.")); ver("sin tocar el botón no se descarga nada", pedidos.isEmpty() && restos(guarda) == 0);
        des[0].empezar(); ver("la conexión se corta a la mitad", cortada.await(10, TimeUnit.SECONDS)); Thread.sleep(300); ver("lo recibido queda guardado y no se da por listo", oye.apk == null && restos(guarda) == 1); int antes = pedidos.size();
        et[0] = new EnlaceTablet(ct.id(), "Tablet", ct, ot, 47921, 47922); et[0].iniciar(); ver("al volver, sigue sola hasta terminar", oye.espera("lista", 20) != null); ver("y sigue donde iba, sin empezar de nuevo", pedidos.size() > antes && pedidos.get(antes) >= 6 * Version.TROZO);
        ver("el archivo llega idéntico", oye.apk != null && Arrays.equals(app, Files.readAllBytes(oye.apk.toPath()))); oye.q.clear(); des[0].empezar(); ver("si ya está completa, no la baja otra vez", "lista".equals(oye.q.poll(1, TimeUnit.SECONDS)));
        oye.q.clear(); des[0].buscar(); ver("preguntar otra vez responde", oye.espera("nueva", 5) != null); ep[0].detener(); et[0].detener(); ver("sin PC, buscar avisa que no pudo", esperaFalso(des[0]));

        // casos malos, sin red
        for (Object[] c : new Object[][] {{"una versión igual no se ofrece", 20L}, {"una versión anterior tampoco", 31L}}) { Oye o = new Oye(); Descarga d = new Descarga(dir.resolve("v" + c[1]).toFile(), 2, (Long) c[1], m -> true, o); d.buscar(); d.llego(oferta(rep, 2)); ver((String) c[0], "al día true".equals(o.q.poll())); }
        Oye o = new Oye(); File g = dir.resolve("mala").toFile(); Descarga[] d = new Descarga[1]; Deque<Mensaje> cola = new ArrayDeque<>(); d[0] = new Descarga(g, 2, 1, m -> cola.add(m), o); d[0].llego(oferta(rep, 2)); d[0].empezar();
        while (!cola.isEmpty()) { Mensaje r = rep.atender(cola.poll()); if (r.tipo == Tipos.PARTE) r.datos[20] ^= 1; d[0].llego(r); } ver("un archivo alterado se borra y no se instala", o.apk == null && o.espera("fallo", 1) != null && restos(g) == 0);
        d[0].empezar(); d[0].llego(Mensaje.conId(Tipos.PARTE, 20, new byte[4 + Version.TROZO + 1])); ver("una parte demasiado grande se rechaza", o.apk == null && restos(g) == 0); d[0].llego(new Mensaje(Tipos.PARTE, new byte[2])); d[0].llego(new Mensaje(Tipos.VERSION_NUEVA, new byte[50])); ver("mensajes sin sentido no botan nada", o.apk == null);
        Files.write(pc.resolve("App-9.9.apk"), Arrays.copyOf(app, 900)); ver("el PC no ofrece un archivo que no calza con su huella", rep.hay(2) == null); publica(pc, 2, "..\\\\secreto.txt", 21, "9.9", hexa(app)); ver("el PC no entrega archivos de otra carpeta", rep.hay(2) == null); Files.delete(pc.resolve(Reparto.ficha(2))); ver("sin versión publicada, contesta que no hay", Version.leer(oferta(rep, 2)) == null);
        ediciones(dir);
        System.out.println("Actualización: " + bien + " bien, " + mal + " mal"); System.exit(mal == 0 ? 0 : 1);
    }
    static Mensaje oferta(Reparto r, int edicion) { return r.atender(new Mensaje(Tipos.BUSCA_VERSION, new byte[] {(byte) edicion})); }
    static Mensaje parte(Reparto r, int codigo, int... edicion) { ByteBuffer b = ByteBuffer.allocate(4 + edicion.length).putInt(0); for (int e : edicion) b.put((byte) e); return r.atender(Mensaje.conId(Tipos.PIDE_PARTE, codigo, b.array())); }
    static boolean sin(Mensaje m) { return m.tipo == Tipos.VERSION_NUEVA && m.id() == 0 && Version.leer(m) == null; }
    static boolean nada(java.util.concurrent.atomic.AtomicInteger n) throws InterruptedException { Thread.sleep(1500); return n.get() == 0; }
    static String responde(Descarga d, Oye o, Mensaje m) { o.q.clear(); d.buscar(); d.llego(m); String s = o.q.poll(); return s == null ? "" : s; }

    /** Cada edición con su descarga: la 1 y la 2 no se cruzan nunca, tengan los números que tengan. */
    static void ediciones(Path dir) throws Exception {
        Path pc = Files.createDirectory(dir.resolve("dos")); byte[] una = new byte[4000], otra = new byte[7000]; new Random(1).nextBytes(una); new Random(2).nextBytes(otra); Files.write(pc.resolve("Una.apk"), una); Files.write(pc.resolve("Otra.apk"), otra); Reparto r = new Reparto(pc.toFile());
        publica(pc, 2, "Otra.apk", 46, "0.6.8", hexa(otra)); ver("con solo la 2 publicada, a la 1 no le ofrece nada", sin(oferta(r, 1)) && oferta(r, 2).id() == 46); ver("y tampoco le entrega sus partes, aunque pida ese número", sin(parte(r, 46, 1)) && parte(r, 46, 2).tipo == Tipos.PARTE);
        ver("una app de antes, que no dice su edición, no recibe nada", sin(r.atender(new Mensaje(Tipos.BUSCA_VERSION, new byte[0])))); ver("ni las partes, aunque sepa el número", sin(parte(r, 46)));
        boolean raras = true; for (int e : new int[] {0, 3, 9, 10, 127, -1, -2}) raras &= sin(oferta(r, e)) && sin(parte(r, 46, e)); ver("una edición que no existe tampoco", raras && sin(r.atender(new Mensaje(Tipos.BUSCA_VERSION, new byte[] {2, 2}))));
        publica(pc, 1, "Una.apk", 99, "0.7", hexa(una)); Oye g = new Oye(), t = new Oye(); Descarga dg = new Descarga(dir.resolve("g").toFile(), 1, 45, m -> true, g), dt = new Descarga(dir.resolve("t").toFile(), 2, 46, m -> true, t);
        ver("con las dos, la 1 encuentra la suya", responde(dg, g, oferta(r, 1)).equals("nueva 0.7") && g.v.edicion == 1); ver("la 2 está al día aunque la 1 tenga un número mayor", responde(dt, t, oferta(r, 2)).equals("al día true"));
        publica(pc, 1, "Una.apk", 30, "0.6.4", hexa(una)); publica(pc, 2, "Otra.apk", 200, "0.9", hexa(otra)); ver("y al revés: la 1 está al día y la 2 encuentra la suya", responde(dg, g, oferta(r, 1)).equals("al día true") && responde(dt, t, oferta(r, 2)).equals("nueva 0.9"));
        ver("con el mismo número, cada una recibe sus propios bytes", mismos(r, pc, una, otra)); ver("la app descarta una oferta de la otra edición, aunque llegue", responde(dg, g, oferta(r, 2)).equals("al día true"));
        ByteBuffer v = ByteBuffer.allocate(80); v.putInt(7000).put(new byte[32]).put((byte) 5).put("0.6.5".getBytes()).put("Una frase cualquiera.".getBytes()); ver("la oferta de un PC de antes, que no dice edición, se descarta", responde(dg, g, Mensaje.conId(Tipos.VERSION_NUEVA, 300, Arrays.copyOf(v.array(), v.position()))).equals("al día true"));
        publica(pc, Reparto.ficha(1), "edicion=2\n", "Otra.apk", 300, "0.9", hexa(otra)); ver("si el archivo de una dice ser de la otra, no se ofrece", sin(oferta(r, 1)) && sin(parte(r, 300, 1))); publica(pc, Reparto.ficha(1), "", "Una.apk", 300, "0.9", hexa(una)); ver("si no dice de cuál es, tampoco", sin(oferta(r, 1)));
        Files.delete(pc.resolve(Reparto.ficha(1))); Files.delete(pc.resolve(Reparto.ficha(2))); publica(pc, "actualizacion.properties", "", "Otra.apk", 400, "0.9", hexa(otra)); ver("el archivo único de antes ya no lo mira nadie", sin(oferta(r, 1)) && sin(oferta(r, 2)));
    }
    static boolean mismos(Reparto r, Path pc, byte[] una, byte[] otra) throws Exception { publica(pc, 1, "Una.apk", 200, "0.9", hexa(una)); oferta(r, 1); oferta(r, 2); byte[] a = parte(r, 200, 1).datos, b = parte(r, 200, 2).datos; return Arrays.equals(Arrays.copyOfRange(a, 8, a.length), una) && Arrays.equals(Arrays.copyOfRange(b, 8, b.length), otra); }
    static boolean esperaFalso(Descarga d) throws InterruptedException { for (int i = 0; i < 30; i++) { if (!d.buscar()) return true; Thread.sleep(100); } return false; }
}
