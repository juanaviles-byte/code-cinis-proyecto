package nexo.enlace;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;
import java.util.concurrent.*;
import nexo.red.*;

/** La app que viaja dentro de Code Cinis llega al teléfono por el mod de enlace, con el vínculo de verdad. */
public final class PruebaEntrega {
    static int bien, mal; static void ver(String q, boolean si) { if (si) bien++; else mal++; System.out.println((si ? "  bien  " : "  MAL   ") + q); }
    static String hexa(byte[] d) throws Exception { StringBuilder s = new StringBuilder(); for (byte b : MessageDigest.getInstance("SHA-256").digest(d)) s.append(String.format("%02x", b)); return s.toString(); }
    static Entrega.Trae trae(int codigo, byte[] app, String huella) { return trae("actualizacion-1.properties", "edicion=1\n", codigo, app, huella); }
    static Entrega.Trae trae(String ficha, String dice, int codigo, byte[] app, String huella) { Map<String, byte[]> m = new HashMap<>(); m.put(ficha, (dice + "codigo=" + codigo + "\nnombre=0." + codigo + "\narchivo=Nexo-" + codigo + ".apk\nhuella=" + huella + "\nnovedades=Ñandú.\n").getBytes(StandardCharsets.UTF_8)); m.put("Nexo-" + codigo + ".apk", app); return n -> m.containsKey(n) ? new ByteArrayInputStream(m.get(n)) : null; }
    static final class Oye implements Descarga.Oyente { final BlockingQueue<String> q = new LinkedBlockingQueue<>(); volatile File apk; public void nueva(Version v) { q.add("nueva " + v.codigo); } public void alDia(boolean p) { q.add("al día"); } public void avance(int c) { } public void lista(Version v, File f) { apk = f; q.add("lista"); } public void fallo(String m) { q.add("fallo " + m); } String espera(int s) throws InterruptedException { String x = q.poll(s, TimeUnit.SECONDS); return x == null ? "" : x; } }

    public static void main(String[] a) throws Exception {
        Path dir = Files.createTempDirectory("nexo-entrega"); File pc = dir.resolve("entrega").toFile(); byte[] app = new byte[2_841_015], vieja = new byte[5000], nueva = new byte[9000]; Random z = new Random(9); z.nextBytes(app); z.nextBytes(vieja); z.nextBytes(nueva);
        ver("si no viene nada, no crea ni la carpeta", Entrega.copia(n -> null, pc).equals("nada") && !pc.exists());
        ver("una app dañada no se deja", Entrega.copia(trae(25, app, hexa(vieja)), pc).equals("mala") && new Reparto(pc).hay(1) == null);
        ver("la buena queda lista", Entrega.copia(trae(25, app, hexa(app)), pc).equals("copiada") && new Reparto(pc).hay(1) != null && new Reparto(pc).hay(2) == null); ver("la segunda vez no copia", Entrega.copia(trae(25, app, hexa(app)), pc).equals("igual"));
        ver("una anterior no pisa a la nueva", Entrega.copia(trae(24, vieja, hexa(vieja)), pc).equals("mayor") && new Reparto(pc).hay(1).codigo == 25);
        ver("la ficha de antes, sin edición, no se copia", Entrega.copia(trae("actualizacion.properties", "", 40, nueva, hexa(nueva)), pc).equals("nada") && Entrega.copia(trae("actualizacion-1.properties", "", 40, nueva, hexa(nueva)), pc).equals("mala") && Entrega.copia(trae("actualizacion-1.properties", "edicion=2\n", 40, nueva, hexa(nueva)), pc).equals("mala") && new Reparto(pc).hay(1).codigo == 25);
        Files.write(pc.toPath().resolve("Nexo-45.apk"), vieja); Files.write(pc.toPath().resolve("actualizacion-2.properties"), ("edicion=2\ncodigo=45\nnombre=0.45\narchivo=Nexo-45.apk\nhuella=" + hexa(vieja) + "\n").getBytes());
        ver("la que trae el juego no pisa el archivo de la otra", Entrega.copia(trae(45, nueva, hexa(nueva)), pc).equals("mala") && new Reparto(pc).hay(2).codigo == 45 && new Reparto(pc).hay(1).codigo == 25);
        ver("un nombre con otra carpeta no pasa", Entrega.copia(n -> n.endsWith("properties") ? new ByteArrayInputStream("codigo=99\nedicion=1\narchivo=..\\\\x.apk\nhuella=00".getBytes()) : null, pc).equals("mala"));
        ver("la edición del autor se reconoce", !Entrega.delAutor(dir.toFile()) && dir.resolve(Entrega.AUTOR).toFile().createNewFile() && Entrega.delAutor(dir.toFile()));

        Files.write(dir.resolve(Entrega.AUTOR), "libro_a=libro_b\n".getBytes()); String[] lleva = {"libro_a"}; Lector base = new Lector() { public int cambio() { return 4; } public Map<String, String> datos() { return Map.of("libro", lleva[0], "clima", "1"); } }; Lector otro = Entrega.con(base, Entrega.nombres(dir.toFile()));
        ver("la edición del autor recibe el libro con su nombre", otro.cambio() == 4 && otro.datos().equals(Map.of("libro", "libro_b", "clima", "1"))); lleva[0] = "inicial"; ver("los demás pasan igual", otro.datos().get("libro").equals("inicial") && Entrega.con(base, Map.of()) == base);

        ClavesArchivo cj = new ClavesArchivo(dir.resolve("j").toFile()), ct = new ClavesArchivo(dir.resolve("t").toFile()); byte[] k = new byte[32]; Arrays.fill(k, (byte) 7); cj.guardar(ct.id(), k); ct.guardar(cj.id(), k);
        Lector lector = new Lector() { public int cambio() { return 1; } public Map<String, String> datos() { return Map.of("libro", "inicial"); } }; Mensajero.Pantalla callada = new Mensajero.Pantalla() { public void codigo(String c) { } public void registro(String t) { } };
        Map<Integer, String> visto = new ConcurrentHashMap<>(); Pedidos juego = new Pedidos() { public boolean pide(int n, String c, byte[] d) { visto.put(n, c); return true; } public String respuesta(int n) { return "aceptado"; } };
        BlockingQueue<Mensaje> resp = new LinkedBlockingQueue<>(); Oye oye = new Oye(); Descarga[] des = new Descarga[1]; int[] partes = {0}, ofertas = {0}; CountDownLatch unido = new CountDownLatch(1);
        EnlaceTablet.Oyente ot = new EnlaceTablet.Oyente() { public void conectado(String d) { unido.countDown(); } public void cortado(String m) { } public void aviso(String t) { } public String pedirCodigo() { return ""; } public void llego(Mensaje m) { if (m.tipo == Tipos.VERSION_NUEVA) ofertas[0]++; if (m.tipo == Tipos.PARTE) partes[0]++; if (!des[0].llego(m) && m.tipo == Tipos.RESPUESTA_JUEGO) resp.add(m); } };
        Mensajero m = new Mensajero(lector, juego, new Reparto(pc), callada, cj.id(), cj, 47942); m.enlace().agregarDireccion("127.0.0.1"); EnlaceTablet t = new EnlaceTablet(ct.id(), "Teléfono", ct, ot, 47941, 47942); des[0] = new Descarga(dir.resolve("tel").toFile(), 1, 24, x -> t.enviar(x), oye);
        t.iniciar(); m.iniciar(); boolean si = unido.await(20, TimeUnit.SECONDS); Thread.sleep(1500); ver("al conectarse, el juego no ofrece nada por su cuenta", si && ofertas[0] == 0);
        t.enviar(new Mensaje(Tipos.BUSCA_VERSION, new byte[0])); ver("una app de antes pregunta y no hay nada para ella", oye.espera(5).equals("al día")); des[0].alUnirse(); ver("la general pregunta y encuentra la general, no la 45", oye.espera(5).equals("nueva 25")); ver("sin tocar el botón no baja nada", partes[0] == 0);
        Thread ciclo = new Thread(() -> { while (true) { m.pulso(System.nanoTime()); try { Thread.sleep(20); } catch (InterruptedException e) { return; } } }); ciclo.setDaemon(true); ciclo.start(); des[0].empezar();
        t.enviar(Mensaje.pedido(3, "forjar", new byte[34])); Mensaje r = resp.poll(5, TimeUnit.SECONDS); ver("mientras baja, la forja contesta", r != null && r.si() && visto.containsValue("forjar") && oye.apk == null);
        ver("llega entera", oye.espera(60).equals("lista") && Arrays.equals(app, Files.readAllBytes(oye.apk.toPath()))); Descarga d2 = new Descarga(dir.resolve("tel2").toFile(), 1, 25, x -> t.enviar(x), oye); des[0] = d2; oye.q.clear(); d2.buscar(); ver("con esa misma app, no la ofrece", oye.espera(5).equals("al día"));
        Descarga d3 = new Descarga(dir.resolve("tab").toFile(), 2, 44, x -> t.enviar(x), oye); des[0] = d3; oye.q.clear(); d3.buscar(); ver("la otra edición encuentra la suya por el mismo juego", oye.espera(5).equals("nueva 45")); d3.empezar(); ver("y la recibe entera", oye.espera(20).equals("lista") && Arrays.equals(vieja, Files.readAllBytes(oye.apk.toPath()))); des[0] = d2;
        Files.delete(pc.toPath().resolve("actualizacion-1.properties")); oye.q.clear(); d2.buscar(); ver("si ya no está, contesta que no hay", oye.espera(5).equals("al día")); t.detener(); m.detener();
        System.out.println(bien + " bien, " + mal + " mal"); System.exit(mal == 0 ? 0 : 1);
    }
}
