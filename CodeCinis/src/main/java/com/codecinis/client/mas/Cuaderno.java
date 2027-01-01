package com.codecinis.client.mas;

import java.util.*;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * La cinta «Cuaderno» del libro: un indice y un capitulo por sistema. A la izquierda la lista, a la derecha lo elegido. Cada
 * sistema dice sus renglones y nada mas: el dibujo, el mando y el teclado son los mismos para todos.
 */
public final class Cuaderno {
    public interface Dibujo { void dibuja(GuiGraphics g, int x, int y, int ancho, int alto, float t); }

    /** Un renglon. {@code haz} es el boton principal y {@code otra} el segundo; nulos si no hace nada. {@code lado} cambia a los lados. */
    public static final class Renglon {
        final Component nombre; Component valor = Component.empty(), accion, accion2; int color = INK; final List<Component> dice = new ArrayList<>();
        ItemStack icono = ItemStack.EMPTY; boolean puede = true, titulo; Runnable haz, otra; java.util.function.IntConsumer lado; Dibujo dibujo; int altoDibujo = 92; ItemStack chico = ItemStack.EMPTY;
        public Renglon(Component n) { nombre = n; }
        public Renglon valor(Component v) { valor = v; return this; }
        public Renglon valor(String v) { valor = Component.literal(v); return this; }
        public Renglon color(int c) { color = c; return this; }
        public Renglon dice(Component... c) { dice.addAll(Arrays.asList(c)); return this; }
        public Renglon dice(String clave, Object... con) { dice.add(Component.translatable(clave, con)); return this; }
        public Renglon icono(ItemStack s) { icono = s; return this; }
        /** Un dibujo al comienzo del renglon. */ public Renglon chico(ItemStack s) { chico = s; return this; }
        public Renglon puede(boolean b) { puede = b; return this; }
        public Renglon titulo() { titulo = true; color = EMBER; return this; }
        public Renglon haz(String clave, Runnable r) { accion = Component.translatable(clave); haz = r; return this; }
        public Renglon otra(String clave, Runnable r) { accion2 = Component.translatable(clave); otra = r; return this; }
        public Renglon lado(java.util.function.IntConsumer r) { lado = r; return this; }
        public Renglon dibujo(Dibujo d) { dibujo = d; return this; }
        /** Cuanto puede medir el dibujo. */ public Renglon alto(int a) { altoDibujo = a; return this; }
        /** Un dibujo bajo, como una barra: lo escrito queda justo debajo. */ public Renglon barra(Dibujo d) { dibujo = d; altoDibujo = 9; return this; }
    }
    public static Renglon renglon(String clave, Object... con) { return new Renglon(Component.translatable(clave, con)); }
    public static Renglon tal(String s) { return new Renglon(Component.literal(s)); }

    private record Capitulo(String clave, Supplier<Boolean> hay, Supplier<List<Renglon>> renglones, @Nullable Runnable alAbrir) { }
    private static final Map<String, Capitulo> TODOS = new LinkedHashMap<>();
    /** El orden del indice es el orden en que se suman. */
    public static void suma(String clave, Supplier<Boolean> hay, Supplier<List<Renglon>> renglones, @Nullable Runnable alAbrir) { if (!com.codecinis.core.Edicion.capitulo(clave)) return; TODOS.put(clave, new Capitulo(clave, hay, renglones, alAbrir)); }

    public static final int INK = 0x3A2418, FADED = 0x9A8260, EMBER = 0xB5480F, ALTO = 12, CABEN = 11;
    private static final Map<String, Integer> FILA = new HashMap<>();
    @Nullable private static String abierto;
    /** Cada pestaña guarda por donde iba: su capitulo abierto y su renglon del indice. */
    private static String grupo = "ahora"; private static final Map<String, String> SEGUIA = new HashMap<>();
    private static final Map<String, List<String>> GRUPOS = Map.of("ahora", List.of("ahora", "lecciones", "guia", "logros", "hoy", "novedades"), "mundo", List.of("mapa", "viajes", "lugares", "pueblos", "portadores", "libros", "cronica", "posta"), "oficios", List.of("cuerpos", "herreria", "alquimia", "materia"), "cartas", List.of("cartas", "mazo", "almacen", "arcano"));
    /** Lo que no esta en otra pestaña es de la clase. */ private static String grupoDe(String c) { for (var e : GRUPOS.entrySet()) if (e.getValue().contains(c)) return e.getKey(); return "clase"; }
    public static String grupo() { return grupo; }
    /** Pasa a esa pestaña, donde habia quedado. */
    public static void grupo(String g) { if (!g.equals(grupo)) { SEGUIA.put(grupo, abierto == null ? "" : abierto); grupo = g; String s = SEGUIA.getOrDefault(g, ""); abierto = s.isEmpty() ? null : s; } mueble = ""; String a = g.equals("ahora") && abierto == null ? "ahora" : abierto; ve(a); }
    /** Desde donde se abrio: una mesa o un altar del mundo, o vacio si es solo el libro. */
    private static String mueble = "";
    private static List<Renglon> estos = List.of();
    private static int vez = -1;

    private Cuaderno() { }

    public static String mueble() { return mueble; }
    /** El capitulo que se esta leyendo, o vacio. */ public static String leyendo() { return abierto == null ? "" : abierto; }
    /** Abre ese capitulo. Si se pide desde un mueble, lo que solo se hace ahi queda disponible. */
    public static void abre(@Nullable String clave, String desde) { mueble = desde; ve(clave); }
    static void ve(@Nullable String clave) { abierto = clave != null && TODOS.containsKey(clave) && TODOS.get(clave).hay.get() ? clave : null; if (abierto != null && !grupoDe(abierto).equals(grupo)) { SEGUIA.remove(grupo); grupo = grupoDe(abierto); } vez = -1; if (abierto == null || TODOS.get(abierto).alAbrir == null) return; long ya = net.minecraft.Util.getMillis(); /* al abrir el libro se pasa dos veces por aqui: se pregunta una */ if (abierto.equals(pregunto) && ya - cuando < 250) return; pregunto = abierto; cuando = ya; TODOS.get(abierto).alAbrir.run(); }
    private static String pregunto = ""; private static long cuando;
    public static void cierra() { mueble = ""; }

    private static List<Capitulo> indice() { return TODOS.values().stream().filter(c -> grupoDe(c.clave).equals(grupo) && c.hay.get()).toList(); }
    private static List<Renglon> lista() {
        int ya = (int) (net.minecraft.Util.getMillis() / 100 & 0x3FFFFFFF); if (ya == vez) return estos; vez = ya;
        // Un capitulo de una clase no queda a la vista si el jugador cambio de clase.
        if (abierto != null && !TODOS.get(abierto).hay.get()) abierto = null;
        if (abierto != null) return estos = TODOS.get(abierto).renglones.get();
        List<Renglon> l = new ArrayList<>(); for (Capitulo c : indice()) l.add(renglon("codecinis.cuaderno." + c.clave).chico(PaginaAhora.icono(c.clave)).dice("codecinis.cuaderno." + c.clave + ".dice").haz("codecinis.cuaderno.abre", () -> ve(c.clave))); return estos = l;
    }
    private static int fila(List<Renglon> l) { int f = FILA.getOrDefault(abierto == null ? "@" + grupo : abierto, 0); f = Math.max(0, Math.min(l.size() - 1, f)); return l.isEmpty() || !l.get(f).titulo ? f : busca(l, f, 1); }
    private static int busca(List<Renglon> l, int f, int paso) { for (int i = f; i >= 0 && i < l.size(); i += paso) if (!l.get(i).titulo) return i; for (int i = f; i >= 0 && i < l.size(); i -= paso) if (!l.get(i).titulo) return i; return f; }
    private static void pone(int f) { FILA.put(abierto == null ? "@" + grupo : abierto, f); }

    /** @param si el boton del mando o la tecla para la accion principal; {@code no}, la segunda */
    public static void dibuja(GuiGraphics g, Font font, int x1, int x2, int y, int ancho, int alto, boolean mando) {
        List<Renglon> l = lista(); int f = fila(l), desde = Math.max(0, Math.min(l.size() - CABEN, f - CABEN / 2)); float t = net.minecraft.Util.getMillis() % 7200000 / 50F;
        g.drawString(font, Component.translatable(abierto == null ? "codecinis.ribbon." + grupo : "codecinis.cuaderno." + abierto), x1, y, EMBER, false);
        g.fill(x1, y + 10, x1 + ancho, y + 11, 0x509A8260);
        if (l.isEmpty()) { parrafo(g, font, Component.translatable("codecinis.cuaderno." + abierto + ".vacio"), x1, y + 16, ancho, FADED); return; }
        for (int i = desde; i < Math.min(l.size(), desde + CABEN); i++) {
            Renglon r = l.get(i); int yy = y + 15 + (i - desde) * ALTO; if (i == f) g.fill(x1 - 3, yy - 2, x1 + ancho + 3, yy + 9, 0x38B5480F);
            String va = r.valor.getString(); int nw = font.width(r.nombre), cabe = Math.max(ancho * 2 / 5, ancho - nw - 4); if (font.width(va) > cabe) va = font.plainSubstrByWidth(va, cabe - 3) + "."; int av = font.width(va); int mete = r.chico.isEmpty() ? 0 : 13, lugar = ancho - mete - (av == 0 ? 0 : av + 4); float aprieta = Math.max(.78F, Math.min(1, lugar / (float) Math.max(1, nw))); String n = font.plainSubstrByWidth(r.nombre.getString(), (int) (lugar / aprieta)); if (mete > 0) { g.pose().pushPose(); g.pose().translate(x1 - 1, yy - 2, 0); g.pose().scale(.7F, .7F, .7F); g.renderItem(r.chico, 0, 0); g.pose().popPose(); } g.pose().pushPose(); g.pose().translate(x1 + mete, yy, 0); g.pose().scale(aprieta, 1, 1); g.drawString(font, n, 0, 0, !r.puede && !r.titulo ? FADED : i == f ? EMBER : r.color, false); g.pose().popPose();
            if (av > 0) g.drawString(font, va, x1 + ancho - av, yy, r.puede ? INK : FADED, false);
        }
        if (desde > 0) g.drawString(font, "▲", x1 + ancho - 4, y, EMBER, false);
        if (desde + CABEN < l.size()) g.drawString(font, "▼", x1 + ancho - 4, y + 15 + CABEN * ALTO, EMBER, false);
        if (abierto != null && !abierto.equals("ahora") && mueble.isEmpty()) boton(g, font, ancho - 12, mando ? "○" : "Esc", Component.translatable("codecinis.cuaderno.vuelve"), x1, y + 16 + CABEN * ALTO, FADED);
        Renglon r = l.get(f); int yy = y; if (!r.icono.isEmpty()) g.renderItem(r.icono, x2 + ancho - 16, yy - 3);
        for (FormattedCharSequence s : font.split(r.nombre, ancho - (r.icono.isEmpty() ? 0 : 18))) { g.drawString(font, s, x2, yy, EMBER, false); yy += 10; }
        yy += 3; int pie = y + alto - 22;
        if (r.dibujo != null) { int filas = 0; for (Component c : r.dice) filas += font.split(c, ancho).size(); /* primero cabe todo lo escrito; el dibujo toma lo que queda */ int h = Math.min(r.altoDibujo, Math.max(Math.min(r.altoDibujo, 30), pie - yy - 3 - 10 * filas)); r.dibujo.dibuja(g, x2, yy, ancho, h, t); yy += h + 3; }
        for (Component c : r.dice) for (FormattedCharSequence s : font.split(c, ancho)) { if (yy > pie - 9) break; g.drawString(font, s, x2, yy, INK, false); yy += 10; }
        if (r.haz != null) boton(g, font, ancho, mando ? "✕" : "R", r.accion, x2, pie, r.puede ? EMBER : FADED);
        if (r.otra != null) boton(g, font, ancho, mando ? "□" : "M", r.accion2, x2, pie + 11, INK); else if (r.lado != null) boton(g, font, ancho, "◀▶", Component.translatable("codecinis.cuaderno.cambia"), x2, pie + 11, INK);
    }
    private static void boton(GuiGraphics g, Font font, int ancho, String b, Component dice, int x, int y, int color) { int w = font.width(b); g.fill(x, y - 1, x + w + 4, y + 9, 0x40B5480F); g.drawString(font, b, x + 2, y, color, false); float k = Math.max(.7F, Math.min(1, (ancho - w - 8) / (float) Math.max(1, font.width(dice)))); g.pose().pushPose(); g.pose().translate(x + w + 8, y, 0); g.pose().scale(k, 1, 1); g.drawString(font, dice, 0, 0, color, false); g.pose().popPose(); }
    static int parrafo(GuiGraphics g, Font font, Component c, int x, int y, int ancho, int color) { for (FormattedCharSequence s : font.split(c, ancho)) { g.drawString(font, s, x, y, color, false); y += 10; } return y; }

    // ------------------------------------------------------------------ botones. Verdadero: algo cambio y suena la hoja

    public static boolean mueve(int paso) {
        List<Renglon> l = lista(); if (l.isEmpty()) return false; int f = fila(l), n = Math.max(0, Math.min(l.size() - 1, f + paso));
        n = busca(l, n, Integer.signum(paso)); if (n == f) return false; pone(n); return true;
    }
    public static boolean lado(int paso) { List<Renglon> l = lista(); if (l.isEmpty()) return false; Renglon r = l.get(fila(l)); if (r.lado == null) return false; r.lado.accept(paso); vez = -1; return true; }
    public static boolean principal() { List<Renglon> l = lista(); if (l.isEmpty()) return false; Renglon r = l.get(fila(l)); if (r.haz == null || !r.puede) return false; r.haz.run(); vez = -1; return true; }
    public static boolean segunda() { List<Renglon> l = lista(); if (l.isEmpty()) return false; Renglon r = l.get(fila(l)); if (r.otra == null) return false; r.otra.run(); vez = -1; return true; }
    /** Vuelve al indice. Falso si ya estaba ahi o si se abrio desde un mueble: entonces se cierra el libro. */
    public static boolean vuelve() { if (abierto == null || abierto.equals("ahora") || !mueble.isEmpty()) return false; if (grupo.equals("ahora")) { ve("ahora"); return true; } abierto = null; vez = -1; return true; }
    public static boolean toca(double x, double y, int x1, int y1, int ancho) { int i = (int) Math.floor((y - y1 - 13) / ALTO); List<Renglon> l = lista(); if (x < x1 - 3 || x > x1 + ancho + 3 || i < 0 || i >= CABEN || l.isEmpty()) return false; int f = fila(l), n = Math.max(0, Math.min(l.size() - CABEN, f - CABEN / 2)) + i; if (n >= l.size() || l.get(n).titulo) return false; if (n == f) return principal(); pone(n); return true; }
}
