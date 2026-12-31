package nexo.enlace;

import java.util.*;
import java.util.concurrent.*;
import nexo.red.*;

/** Lleva los datos del juego a la tablet, solo lo que cambió y solo cuando cambió, y trae de vuelta lo que el jugador quiere hacer. No sabe nada de Minecraft, así se prueba sin abrirlo. Usa el mismo vínculo, código y cifrado que el simulador. */
public final class Mensajero implements EnlacePC.Oyente {
    /** Lo que se le muestra al jugador. Puede llamarse desde un hilo de red. */
    public interface Pantalla { /** Seis números, o nada si ya no hace falta. */ void codigo(String c); void registro(String t); }
    /** Lo único que puede salir hacia la tablet. Un dato con otro nombre se queda en el juego. */
    static final Set<String> NOMBRES = new LinkedHashSet<>(Arrays.asList("clase", "libro", "aceptado", "brasa", "mala", "hora", "clima", "lugar", "tiempo", "metales",
        "rango", "granos", "piel", "cuna", "marcas", "viaje", "mapa", "mapa-0", "mapa-1", "mapa-2", "mapa-3", "mapa-4", "mapa-5", "mapa-6", "mapa-7", "pueblos", "encargo", "cartas", "arcano", "mazo", "partes", "levantado", "novedades", "tope", "trato", "brebaje", "almacen", "rostro", "rostros", "cuerpo", "cuerpos", "metal", "metal-ordenes", "metal-cuerpo", "ficha", "ficha-botones", "ficha-conjuros"));
    /** Estos solo salen si en el PC está la edición del autor. */ static final Set<String> DEL_AUTOR = new HashSet<>(Arrays.asList("rostro", "rostros", "cuerpo", "cuerpos", "metal", "metal-ordenes", "metal-cuerpo", "ficha", "ficha-botones", "ficha-conjuros")); private volatile boolean autor; public Mensajero deAutor(boolean si) { autor = si; return this; }
    /** Lo más largo que va junto. Lo que no cabe sale en el mensaje siguiente. */ static final int JUNTO = 8000;
    private static final long MINUTO = 60_000_000_000L; private static final int LARGO = 1200;
    private final Lector lector; private final Pantalla pantalla; private final EnlacePC enlace; private final Map<String, String> dicho = new HashMap<>(); private final ExecutorService envios = Executors.newSingleThreadExecutor(r -> { Thread t = new Thread(r, "nexo-envios"); t.setDaemon(true); return t; });
    private int visto; private boolean fallo; private long cuandoHora; private volatile boolean deNuevo = true;

    // ---------- lo que pide la tablet ----------
    /** Lo único que puede llegar al juego. Todo lo demás se contesta «aquí no» sin tocarlo. */ static final Map<String, int[]> CLAVES = new HashMap<>(); static { CLAVES.put("forjar", new int[] {0, 1100}); CLAVES.put("viajar", new int[] {1, 1}); CLAVES.put("olvidar", new int[] {1, 1}); CLAVES.put("marcar", new int[] {0, 96}); CLAVES.put("arcano", new int[] {0, 0}); CLAVES.put("dorso", new int[] {1, 64}); CLAVES.put("carta", new int[] {4, 96}); CLAVES.put("metal", new int[] {7, 200}); } /** Con cuántos bytes puede llegar cada pedido. */ private static boolean cabe(String clave, int n) { int[] c = CLAVES.get(clave); return c != null && n >= c[0] && n <= c[1]; }
    /** La tablet se cansa a los 2,5 segundos: antes de eso hay que contestarle. */ private static final long PLAZO = 2_300_000_000L; private static final int JUNTOS = 8;
    private static final class Pide { final int suyo; final String clave; final byte[] datos; int mio; boolean salio; long desde; Pide(int suyo, String clave, byte[] datos) { this.suyo = suyo; this.clave = clave; this.datos = datos; } }
    private final Pedidos juego; private final Reparto reparto; private final Queue<Pide> llegan = new ConcurrentLinkedQueue<>(); private final List<Pide> esperan = new ArrayList<>();
    /** La numeración que ve el juego es propia: la tablet vuelve a contar desde uno cada vez que se abre, y un número repetido recibiría la respuesta vieja. */ private int cuenta = new Random().nextInt(1 << 30);

    public Mensajero(Lector lector, Pantalla pantalla, byte[] id, Vinculo.Claves claves, int udp) { this(lector, null, pantalla, id, claves, udp); }
    /** Sin «juego», los pedidos se contestan «aquí no». */
    public Mensajero(Lector lector, Pedidos juego, Pantalla pantalla, byte[] id, Vinculo.Claves claves, int udp) { this(lector, juego, null, pantalla, id, claves, udp); }
    /** Con «reparto», contesta si hay una app nueva cuando se lo preguntan. Por su cuenta no ofrece nada: al conectarse todavía no sabe qué edición es. */
    public Mensajero(Lector lector, Pedidos juego, Reparto reparto, Pantalla pantalla, byte[] id, Vinculo.Claves claves, int udp) { this.reparto = reparto; this.lector = lector; this.juego = juego; this.pantalla = pantalla; enlace = new EnlacePC(id, claves, this, udp); }
    public EnlacePC enlace() { return enlace; } public void iniciar() { deNuevo = true; envios.execute(enlace::iniciar); } public void detener() { pantalla.codigo(null); envios.execute(enlace::detener); }

    /** Una vez por ciclo del juego, en su hilo. Si nada cambió, mira un número y vuelve. Nunca espera a la red. */
    public void pulso(long ahora) {
        if (!llegan.isEmpty() || !esperan.isEmpty()) pedidos(ahora); if (!enlace.conectado()) return; String sale; try { int c = lector.cambio(); boolean todo = deNuevo; if (!todo && c == visto) return; deNuevo = false; visto = c; if (todo) dicho.clear(); sale = nuevo(lector.datos(), ahora); fallo = false; }
        catch (RuntimeException | LinkageError e) { if (!fallo) pantalla.registro("No pude leer el juego: " + e); fallo = true; return; }
        if (!sale.isEmpty()) envios.execute(() -> { for (String s : partes(sale)) if (!enlace.enviar(Mensaje.letras(Tipos.ESTADO, s))) { deNuevo = true; return; } });
    }
    /** Corta por renglones enteros. */
    static List<String> partes(String t) { List<String> r = new ArrayList<>(); StringBuilder s = new StringBuilder(); for (String l : t.split("\n")) { if (s.length() > 0 && s.length() + 1 + l.length() > JUNTO) { r.add(s.toString()); s.setLength(0); } if (s.length() > 0) s.append('\n'); s.append(l); } r.add(s.toString()); return r; }
    /** Los renglones que cambiaron. */
    String nuevo(Map<String, String> datos, long ahora) {
        StringBuilder s = new StringBuilder(); if (datos == null) return ""; for (String n : NOMBRES) { if (!autor && DEL_AUTOR.contains(n)) continue; String v = limpio(n, datos.get(n)); if (v == null || v.equals(dicho.get(n)) || n.equals("hora") && !salto(v, datos, ahora)) continue; dicho.put(n, v); if (n.equals("hora")) cuandoHora = ahora; s.append(s.length() == 0 ? "" : "\n").append(n).append('=').append(v); } return s.toString();
    }
    /** La tablet adelanta la hora sola: basta decírsela una vez por minuto, o cuando salta. */
    private boolean salto(String v, Map<String, String> datos, long ahora) { String antes = dicho.get("hora"); if (antes == null || ahora - cuandoHora >= MINUTO) return true; long corre = "no".equals(datos.get("tiempo")) ? 0 : (ahora - cuandoHora) / 50_000_000L; int d = Math.floorMod(Integer.parseInt(v) - Integer.parseInt(antes) - (int) corre, 24000); return Math.min(d, 24000 - d) > 200; }
    /** Un dato raro no viaja. La brasa va en pasos de 0,05. */
    static String limpio(String n, String v) {
        if (v == null) return null; if (NUEVOS.contains(n)) return nuevo(n, v); if (v.isEmpty() && !n.equals("metales") || v.length() > 200) return null; try { switch (n) {
            case "libro": return v.matches("[a-z0-9_]{1,64}") ? v : null; case "aceptado": case "mala": case "tiempo": return v.equals("si") || v.equals("no") ? v : null;
            case "brasa": { float f = Float.parseFloat(v); return Float.isNaN(f) ? null : String.format(Locale.ROOT, "%.2f", Math.round(Math.max(0, Math.min(1, f)) * 20) / 20f); }
            case "hora": return String.valueOf(Math.floorMod(Long.parseLong(v), 24000L)); case "clima": case "lugar": return v.matches("[0-2]") ? v : null; case "metales": return v.matches("(\\d{1,2}:\\d{1,5}(,\\d{1,2}:\\d{1,5})*)?") ? v : null; default: return null; } } catch (NumberFormatException e) { return null; }
    }
    private static final Set<String> NUEVOS = new HashSet<>(NOMBRES); static { NUEVOS.removeAll(Arrays.asList("libro", "aceptado", "brasa", "mala", "hora", "clima", "lugar", "tiempo", "metales")); }
    /** Los datos del 28-12-2026. Vacío es un valor: «no tiene». Una lista demasiado larga se corta en su último elemento entero. */
    private static String nuevo(String n, String v) {
        if (n.startsWith("mapa-")) return v.isEmpty() || v.matches("[.a-o]{512}") ? v : null; for (int i = 0; i < v.length(); i++) if (v.charAt(i) < ' ') return null;
        if (v.length() > LARGO) { int i = v.lastIndexOf(';', LARGO); if (i < 0) return null; v = v.substring(0, i); } return n.equals("clase") && !v.matches("-?\\d{1,3}") || (n.equals("rango") || n.equals("cuna") || n.equals("novedades")) && !v.matches("\\d{0,3}") || n.equals("granos") && !v.matches("muchos|pocos|cajas|") ? null : v;
    }
    @Override public void mostrar(String c) { pantalla.codigo(c); } @Override public void ocultar() { pantalla.codigo(null); }
    @Override public void conectado(String nombre, String ip) { pantalla.codigo(null); deNuevo = true; pantalla.registro("Tablet conectada."); } @Override public void cortado(String m) { pantalla.registro("Tablet: " + m); } @Override public void demora(double ms) { } @Override public void aviso(String t) { pantalla.registro(t); }
    private void contesta(int id, boolean si, String razon) { envios.execute(() -> enlace.enviar(Mensaje.respuesta(id, si, razon))); }
    /** En el hilo del juego: pasa los pedidos nuevos y busca la respuesta de los que esperan. */
    private void pedidos(long ahora) {
        for (Pide p; (p = llegan.poll()) != null; ) { if (esperan.size() >= JUNTOS) { contesta(p.suyo, false, "lugar"); continue; } p.desde = ahora; p.mio = ++cuenta; esperan.add(p); }
        for (Iterator<Pide> i = esperan.iterator(); i.hasNext(); ) {
            Pide p = i.next(); String r = null; try { if (!p.salio) { p.salio = true; if (!juego.pide(p.mio, p.clave, p.datos)) r = "lugar"; } if (r == null) r = juego.respuesta(p.mio); } catch (RuntimeException | LinkageError e) { pantalla.registro("El juego no pudo recibir el pedido: " + e); r = "lugar"; }
            if (r == null && ahora - p.desde > PLAZO) r = "lugar"; if (r == null) continue; i.remove(); boolean si = r.equals("aceptado"); contesta(p.suyo, si, si ? "" : r.equals("materiales") || r.equals("mala") ? r : "lugar");
        }
    }
    /** En el hilo de la red: aquí solo se separa lo que el juego entiende. */
    @Override public void llego(Mensaje m) { if (reparto != null && (m.tipo == Tipos.BUSCA_VERSION || m.tipo == Tipos.PIDE_PARTE)) { envios.execute(() -> { Mensaje r = reparto.atender(m); if (r != null) enlace.enviar(r); }); return; } if (m.tipo != Tipos.PEDIDO || !m.sano()) return; byte[] d = m.datosPedido(); if (juego == null || !cabe(m.clave(), d.length) || !autor && DEL_AUTOR.contains(m.clave()) || llegan.size() >= JUNTOS) contesta(m.id(), false, "lugar"); else llegan.add(new Pide(m.id(), m.clave(), d)); }
}
