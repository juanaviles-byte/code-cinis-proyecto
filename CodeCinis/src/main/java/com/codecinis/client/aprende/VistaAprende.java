package com.codecinis.client.aprende;

import com.codecinis.client.*;
import com.codecinis.client.claro.*;
import com.codecinis.client.mas.Cuaderno;
import com.codecinis.hilo.Hilo;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.*;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.nbt.*;
import net.minecraft.util.Mth;
import net.minecraftforge.client.event.*;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.*;

/** La leccion a la vista: que toca, con que boton y cuanto falta. Fuera de los mundos para aprender no dibuja ni pregunta nada. */
public final class VistaAprende {
    private static final String T = "codecinis.aprende."; private static final int FONDO = 0xE8140F0C, ORILLA = 0xFF6A4A2A, BRASA = 0xFFFF9A2E, TINTA = 0xFFF2E6D0, SUAVE = 0xFFB9A48A, VERDE = 0xFF7EDC6A;
    private static final Map<String, Integer> COLOR = Map.of("que", 0xFFFFC93C, "mira", 0xFF8FD8FF, "haz", BRASA, "usa", 0xFFFF6A4A);
    private static CompoundTag va; private static String dije = "", lec = ""; private static int desde, tic, aviso; private static String avisa = "";
    private VistaAprende() { }

    public static void conecta(IEventBus bus) {
        Hilo.escucha("aprende", t -> {
            if (!t.getString("que").equals("va")) { avisa = t.getString("que").equals("todo") ? I18n.get(T + "todo." + (va == null ? "clase" : va.getString("mundo"))) : I18n.get(T + "hecha", I18n.get(T + "l." + t.getString("id"))); aviso = t.getString("que").equals("todo") ? 400 : 70; return; }
            String antes = clave(va); va = t; if (!clave(va).equals(antes)) { desde = tic; dije = ""; /* cada leccion parte con las manos libres */ if (va.contains("lec") && va.getInt("paso") == 0) ClientBook.guarda(); }
        });
        bus.addListener((RegisterGuiOverlaysEvent e) -> e.registerAbove(VanillaGuiOverlay.CHAT_PANEL.id(), "lecciones", (gui, g, parcial, w, h) -> { if (Minecraft.getInstance().screen == null && !Minecraft.getInstance().options.hideGui) dibuja(g, w, h, false); }));
        MinecraftForge.EVENT_BUS.register(VistaAprende.class); Mundos.conecta();
    }
    private static String clave(CompoundTag t) { return t == null ? "" : t.getString("lec") + t.getInt("paso"); }
    public static boolean hay() { return va != null; }
    /** Hay una leccion a la vista. */ public static boolean hablando() { return va != null && (va.contains("lec") || aviso > 0); }

    @SubscribeEvent public static void alSalir(ClientPlayerNetworkEvent.LoggingOut e) { va = null; dije = ""; aviso = 0; }
    @SubscribeEvent public static void alPasar(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END || va == null || Minecraft.getInstance().player == null) return; tic++; if (aviso > 0) aviso--; noPregunta(); if (va.contains("lec")) Claro.calla();
        List<String> ve = new ArrayList<>(); if (ClientBook.isActive()) ve.add("libro"); if (Minecraft.getInstance().screen instanceof BookScreen) ve.add("pagina:" + Cuaderno.leyendo());
        if (tic % 10 == 0 && va.contains("lec") && !va.getBoolean("listo") && Minecraft.getInstance().screen instanceof BookScreen) { CompoundTag q = new CompoundTag(); q.putString("hace", "revisa"); Hilo.pide("aprende", q); }
        String d = ve.toString(); if (d.equals(dije)) return; dije = d; CompoundTag t = new CompoundTag(); t.putString("hace", "ve"); ListTag l = new ListTag(); ve.forEach(x -> l.add(StringTag.valueOf(x))); t.put("ve", l); Hilo.pide("aprende", t);
    }
    /** Otro mod pregunta por la ropa de los aldeanos la primera vez que se entra a un mundo. Aqui se elige sola, para llegar directo a la leccion. */
    private static void noPregunta() { var q = Minecraft.getInstance().screen; if (q == null || !q.getClass().getSimpleName().equals("SkinSelectionScreen")) return; List<net.minecraft.client.gui.components.Button> b = new ArrayList<>(); for (var x : q.children()) if (x instanceof net.minecraft.client.gui.components.Button z) b.add(z); if (b.size() == 2) b.get(1).onPress(); }
    /** Con el libro de paginas abierto, la leccion sigue a la vista arriba. */
    @SubscribeEvent public static void alDibujar(ScreenEvent.Render.Post e) { if (va != null && va.contains("lec") && e.getScreen() instanceof BookScreen) dibuja(e.getGuiGraphics(), e.getScreen().width, e.getScreen().height, true); }

    // ------------------------------------------------------------------ la tarjeta

    private static void dibuja(GuiGraphics g, int w, int h, boolean chica) {
        if (va == null) return; Font f = Minecraft.getInstance().font;
        if (aviso > 0 && !chica) { int iz = w < 620 ? 82 : 8, de = w < 620 ? w - 164 : w - 8; Parrafo p = new Parrafo(f, avisa, Math.min(230, de - iz - 16)); int a = p.ancho + 16, x = Math.max(iz, Math.min((w - a) / 2, de - a)); caja(g, x, 6, a, p.alto() + 10, VERDE); p.dibuja(g, x + 8, 9, TINTA); return; }
        if (!va.contains("lec")) { if (!chica) camina(g, f, w); return; }
        String id = va.getString("lec"), fase = va.getString("fase"); int paso = va.getInt("paso"), color = COLOR.getOrDefault(fase, BRASA); boolean listo = va.getBoolean("listo");
        String texto = I18n.get(T + id + "." + paso), pista = T + id + "." + paso + ".pista"; if (va.getBoolean("pista") && I18n.exists(pista)) texto = texto + " " + I18n.get(T + "pista") + " " + I18n.get(pista);
        /* con el libro abierto el mundo espera: para pasar a lo que sigue hay que cerrarlo */ if (chica && listo) texto = I18n.get(T + "cierra");
        /* a la izquierda vive el mapa y a la derecha pasan los avisos */ int izq = w < 620 && !chica ? 82 : 8, der = w < 620 && !chica ? w - 164 : w - 8, cabe = Math.min(chica ? 330 : 250, der - izq - 16); Parrafo p = new Parrafo(f, texto, cabe); String que = I18n.get(T + "fase." + fase), nombre = I18n.get(T + "l." + id); int meta = va.getInt("meta"), van = va.getInt("va");
        int a = Math.max(Math.max(p.ancho, f.width(que) + f.width(nombre) + 46), 150) + 16, alto = 17 + p.alto() + 14, x = Math.max(izq, Math.min((w - a) / 2, der - a)), y = chica ? Math.max(2, h - alto - 2) : 6;
        caja(g, x, y, a, alto, listo ? VERDE : ORILLA);
        // Arriba: que toca, de que leccion y por donde va.
        int qa = f.width(que) + 8; g.fill(x + 4, y + 2, x + 4 + qa, y + 14, listo ? VERDE : color); g.drawString(f, que, x + 8, y + 5, 0xFF140F0C, false); g.drawString(f, nombre, x + qa + 10, y + 5, SUAVE, false);
        int de = va.getInt("pasos"); for (int i = 0; i < de; i++) { int px = x + a - 6 - (de - i) * 6; g.fill(px, y + 7, px + 4, y + 11, i < paso || listo && i == paso ? VERDE : i == paso ? color : 0xFF4A3A2C); }
        p.dibuja(g, x + 8, y + 18, TINTA); int by = y + alto - 11;
        if (meta > 0) { String n = listo ? I18n.get(T + "bien") : van + "/" + meta; int nx = x + a - 8 - f.width(n), bw = nx - x - 14, k = Math.min(meta, 12); for (int i = 0; i < k; i++) { int x0 = x + 8 + i * bw / k, x1 = x + 8 + (i + 1) * bw / k - 2; g.fill(x0, by + 2, x1, by + 6, i < van * k / meta || listo ? listo ? VERDE : color : 0xFF3A2C20); } g.drawString(f, n, nx, by, listo ? VERDE : SUAVE, false); }
        else if (va.getBoolean("sigue")) { Parrafo s = new Parrafo(f, I18n.get(T + "sigue"), a); s.dibuja(g, x + 8, by - 3, SUAVE); int bx = x + 12 + s.ancho, bw = x + a - 8 - bx, m = va.getInt("mantiene"); if (bw > 10) { g.fill(bx, by + 2, bx + bw, by + 6, 0xFF3A2C20); g.fill(bx, by + 2, bx + bw * m / 100, by + 6, BRASA); } }
        else { int q = (tic - desde) / 5 % 4; for (int i = 0; i < 3; i++) g.fill(x + 8 + i * 6, by + 2, x + 12 + i * 6, by + 6, i < q ? color : 0xFF3A2C20); }
    }
    private static void camina(GuiGraphics g, Font f, int w) {
        if (!va.contains("toca")) return; var p = Minecraft.getInstance().player; double dx = va.getDouble("x") - p.getX(), dz = va.getDouble("z") - p.getZ(); int lejos = (int) Math.sqrt(dx * dx + dz * dz);
        String s = I18n.get(T + (va.getString("mundo").equals("mecanicas") ? "elige" : "camina"), I18n.get(T + "l." + va.getString("toca"))), n = String.valueOf(lejos); int a = f.width(s) + f.width(n) + 34, x = w < 620 ? Math.max(82, Math.min((w - a) / 2, w - 164 - a)) : (w - a) / 2; caja(g, x, 6, a, 17, ORILLA);
        float giro = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90 - p.getYRot(); flecha(g, x + 11, 14, giro); g.drawString(f, s, x + 21, 10, TINTA, false); g.drawString(f, n, x + a - 6 - f.width(n), 10, BRASA, false);
    }
    /** Una flecha de pixeles que apunta a donde sigue. */
    private static void flecha(GuiGraphics g, int x, int y, float grados) { double r = Math.toRadians(grados), sx = Math.sin(r), sy = -Math.cos(r); for (int i = -4; i <= 4; i++) { int px = x + (int) Math.round(sx * i), py = y + (int) Math.round(sy * i); g.fill(px, py, px + 1, py + 1, BRASA); } for (int i = 0; i < 4; i++) for (int s = -1; s <= 1; s += 2) { double q = 4 - i; int px = x + (int) Math.round(sx * q + sy * s * i), py = y + (int) Math.round(sy * q - sx * s * i); g.fill(px, py, px + 1, py + 1, BRASA); } }
    private static void caja(GuiGraphics g, int x, int y, int a, int h, int orilla) { g.fill(x + 1, y, x + a - 1, y + h, orilla); g.fill(x, y + 1, x + a, y + h - 1, orilla); g.fill(x + 1, y + 1, x + a - 1, y + h - 1, FONDO); }

    // ------------------------------------------------------------------ la pagina del libro

    public static List<Cuaderno.Renglon> pagina() {
        List<Cuaderno.Renglon> l = new ArrayList<>(); if (va == null) return l; Set<String> ya = new HashSet<>(); for (Tag x : va.getList("ya", Tag.TAG_STRING)) ya.add(x.getAsString());
        l.add(Cuaderno.renglon(T + "pagina." + va.getString("mundo")).titulo());
        for (Tag x : va.getList("son", Tag.TAG_STRING)) { String id = x.getAsString(); boolean lista = ya.contains(id), esta = id.equals(va.getString("lec")); Cuaderno.Renglon r = Cuaderno.renglon(T + "l." + id).valor(esta ? "…" : lista ? "✔" : "–").dice(T + "l." + id + ".dice").haz(T + (lista ? "repite" : "ir"), () -> pide("va", id)); if (!lista) r.otra(T + "salta", () -> pide("salta", id)); l.add(r); }
        return l;
    }
    private static void pide(String hace, String id) { CompoundTag t = new CompoundTag(); t.putString("hace", hace); t.putString("id", id); Hilo.pide("aprende", t); if (hace.equals("va")) Minecraft.getInstance().setScreen(null); }
}
