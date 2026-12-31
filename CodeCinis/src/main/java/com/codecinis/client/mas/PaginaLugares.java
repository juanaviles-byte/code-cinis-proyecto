package com.codecinis.client.mas;

import static com.codecinis.client.mas.Cuaderno.*;

import com.codecinis.client.lugares.VistaLugares;
import com.codecinis.client.maestro.VistaMaestro;
import com.codecinis.core.lugares.*;
import com.codecinis.hilo.Hilo;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/** Dos capitulos: los lugares que recuerdan, para todos, y la red, solo para quien la tiene. */
final class PaginaLugares {
    private static int de, a, modo; private PaginaLugares() { }
    static void suma() { Cuaderno.suma("lugares", () -> true, PaginaLugares::lugares, () -> pide("lugares", "ve")); Cuaderno.suma("red", () -> VistaMaestro.es() && VistaLugares.red().getInt("paso") > 0, PaginaLugares::red, () -> { pide("red", "ve"); pide("lugares", "ve"); }); }
    private static void pide(String que, String hace, Object... con) { CompoundTag t = new CompoundTag(); t.putString("hace", hace); for (int i = 0; i < con.length; i += 2) if (con[i + 1] instanceof Integer n) t.putInt((String) con[i], n); else t.putString((String) con[i], (String) con[i + 1]); Hilo.pide(que, t); }
    private static List<CompoundTag> son() { List<CompoundTag> l = new ArrayList<>(); for (Tag x : VistaLugares.son().getList("son", Tag.TAG_COMPOUND)) l.add((CompoundTag) x); l.sort(Comparator.comparing((CompoundTag q) -> !q.getBoolean("aqui")).thenComparingDouble(PaginaLugares::lejos)); return l; }
    private static double lejos(CompoundTag q) { var p = Minecraft.getInstance().player; return p == null || !otro(q).isEmpty() ? 1e9 : Math.hypot(q.getInt("x") - p.getX(), q.getInt("z") - p.getZ()); }
    private static String otro(CompoundTag q) { var l = Minecraft.getInstance().level; String m = q.getString("mundo"); return l != null && l.dimension().location().toString().equals(m) ? "" : m.substring(m.indexOf(':') + 1).replace('_', ' '); }
    private static Component nombre(CompoundTag q) { return q.getString("nombre").isEmpty() ? Component.translatable("codecinis.viajes.lugar") : Component.translatable(q.getString("nombre")); }

    private static Component corto(CompoundTag q) { return q.getBoolean("aqui") ? Component.translatable("codecinis.lugares.aqui") : Component.literal(otro(q).isEmpty() ? (int) lejos(q) + " m" : otro(q)); }
    private static Renglon cual(Renglon r, CompoundTag q) { var p = Minecraft.getInstance().player; r.dice(nombre(q)); if (!q.getBoolean("aqui") && otro(q).isEmpty() && p != null) r.dice("codecinis.lugares.hacia", VistaLugares.rumbo(q.getInt("x") - p.getX(), q.getInt("z") - p.getZ())); return r; }
    private static List<Renglon> lugares() {
        List<Renglon> l = new ArrayList<>(); var p = Minecraft.getInstance().player;
        for (CompoundTag q : son()) { int e = Mth.clamp(q.getInt("etapa"), 0, 4), g = q.getInt("grado"); boolean aqui = q.getBoolean("aqui"); Renglon r = new Renglon(nombre(q)).valor(aqui ? Component.translatable("codecinis.lugares.aqui") : otro(q).isEmpty() ? Component.literal((int) lejos(q) + " m") : Component.literal(otro(q))).color(aqui ? EMBER : INK).dibujo((gr, x, y, w, h, t) -> parche(gr, x, y, w, h, t, e, g, q.getInt("obra"), q.getBoolean("ajena")));
            r.altoDibujo = 46; r.dice("codecinis.lugares.es." + Zona.ETAPA[e]); if (!aqui && otro(q).isEmpty() && p != null) r.dice("codecinis.lugares.hacia", VistaLugares.rumbo(q.getInt("x") - p.getX(), q.getInt("z") - p.getZ())); if (q.getInt("obra") > 0) r.dice("codecinis.lugares.tiene." + q.getInt("obra")); if (e > 0 && q.getInt("hace") > 0) r.dice("codecinis.lugares.hace", q.getInt("hace")); if (!q.getBoolean("oida")) r.dice("codecinis.lugares.sinoir"); l.add(r); }
        l.add(renglon("codecinis.lugares.como").titulo()); for (String k : new String[] {"marca", "oye", "tres", "obras"}) l.add(renglon("codecinis.lugares.t." + k).dice("codecinis.lugares.t." + k + ".dice")); if (VistaLugares.son().getBoolean("corre")) l.add(renglon("codecinis.lugares.corre").dice("codecinis.lugares.corre.dice"));
        if (VistaLugares.son().getBoolean("manda")) l.add(renglon("codecinis.lugares.crecen").valor(Component.translatable(VistaLugares.son().getBoolean("crecen") ? "codecinis.lugares.si" : "codecinis.lugares.no")).dice("codecinis.lugares.crecen.dice").haz("codecinis.cuaderno.cambia", () -> pide("lugares", "crecen"))); return l;
    }
    /** El lugar en chico, en pixeles que se mueven. */
    private static void parche(GuiGraphics g, int x, int y, int w, int h, float t, int e, int gr, int obra, boolean ajena) {
        int px = 3, nx = w / px, ny = h / px; int[] cielo = {0xFFBFD4EC, 0xFFD8C8B0, 0xFFCBE6F0, 0xFFE0CDA8, 0xFFB8C8C0}, pasto = {0xFF7EA05A, 0xFF7EA05A, 0xFF7CB650, 0xFFA89A60, 0xFF5E8650}; g.fill(x, y, x + nx * px, y + ny * px, cielo[e]); int medio = nx / 2;
        for (int i = 0; i < nx; i++) { double al = ny * .52 + Math.sin(i * .35) * 1.3; int hoyo = e == 0 ? 0 : (int) Math.max(0, 6 - Math.abs(i - medio) * .8), top = (int) al + hoyo; for (int j = top; j < ny; j++) { int c = j == top ? (hoyo > 1 ? e == 2 && gr > 1 ? 0xFF6E9A54 : 0xFF8A8478 : pasto[e]) : j < top + 3 && hoyo < 2 ? 0xFF8A6A48 : ((i * 7 + j * 13) % 5 == 0 ? 0xFF6E6A64 : 0xFF807A72); g.fill(x + i * px, y + j * px, x + i * px + px, y + j * px + px, c); }
            int s = (i * 31 + 7) % 11; if (hoyo < 2) { if (e == 2 && s < 2 + gr) { int m = (int) Math.round(Math.sin(t * .08 + i) * .6); g.fill(x + i * px, y + (top - 1) * px, x + i * px + px, y + top * px, 0xFF5C8F3A); g.fill(x + i * px + m, y + (top - 2) * px, x + i * px + px + m, y + (top - 1) * px, ajena ? 0xFFC9A227 : new int[] {0xFFE8607A, 0xFFF4D84A, 0xFF7A90E0}[i % 3]); } else if (e == 4 && s < 3 + gr) g.fill(x + i * px, y + (top - 2 - s % 2) * px, x + i * px + 1, y + top * px, 0xFF4A7040); else if (e == 3 && s < gr) g.fill(x + i * px, y + (top - 2) * px, x + i * px + 1, y + top * px, 0xFF7A5A3A); } }
        int base = (int) (ny * .52); if (obra == Zona.PASO) g.fill(x + (medio - 8) * px, y + (base) * px, x + (medio + 9) * px, y + (base + 1) * px, ajena ? 0xFFE8DCC0 : 0xFF7A5A3E); if (obra == Zona.REFUGIO) { int rx = x + (nx / 6) * px, ry = y + (base - 4) * px; g.fill(rx, ry, rx + 6 * px, ry + 5 * px, ajena ? 0xFFE8DCC0 : 0xFF6A5038); g.fill(rx - px, ry - 2 * px, rx + 7 * px, ry, ajena ? 0xFFA07850 : 0xFF6E9A4A); g.fill(rx + 2 * px, ry + 2 * px, rx + 4 * px, ry + 5 * px, 0xFF2A2018); } if (obra == Zona.JARDIN) for (int i = 0; i < 5; i++) g.fill(x + (nx * 3 / 4 + i * 2) * px, y + (base - 2) * px, x + (nx * 3 / 4 + i * 2) * px + px, y + (base - 1) * px, i % 2 == 0 ? 0xFFF08CA8 : 0xFFF8F0B0);
        for (int i = 0; i < 7; i++) { float k = Mth.frac(t * (e == 3 ? .012F : .005F) + i * .143F); int qx = (int) (e == 3 ? k * nx : (i * 37 % nx + Math.sin(t * .04 + i) * 2)), qy = (int) (e == 3 ? base - 1 - i % 3 : e == 4 ? k * base : base - k * base); if (e > 0 && qx >= 0 && qx < nx && qy >= 0) g.fill(x + qx * px, y + qy * px, x + qx * px + 2, y + qy * px + 2, e == 1 ? 0xFF5A9AD0 : e == 2 ? 0xFFFFF8C0 : e == 3 ? 0xFFC8A878 : 0xFF6E8A58); }
    }

    // ------------------------------------------------------------------ la red

    private static List<Renglon> red() {
        List<Renglon> l = new ArrayList<>(); CompoundTag t = VistaLugares.red(); int paso = t.getInt("paso"), m = t.getInt("manda"); List<CompoundTag> todos = son(), van = todos.stream().filter(q -> q.getBoolean("oida")).toList(); boolean abuelo = t.contains("abuelo"); Dibujo mapa = (g, x, y, w, h, k) -> hilos(g, x, y, w, Math.min(h, 54), k, van, t);
        Renglon r = renglon("codecinis.red.ahora").dibujo(mapa).dice("codecinis.red.falta." + paso); r.altoDibujo = 54; if (paso == Rumbo.DECIDE && m < 0) r.dice("codecinis.red.mezclado"); l.add(r);
        if (paso >= Rumbo.APRENDE && !abuelo) l.add(renglon("codecinis.red.raiz").puede(t.getBoolean("joven")).dice("codecinis.red.raiz.dice").dice(t.getBoolean("joven") ? "codecinis.red.raiz.si" : "codecinis.red.sinjoven").haz("codecinis.red.raiz", () -> { pide("red", "raiz"); Minecraft.getInstance().setScreen(null); }));
        if (paso == Rumbo.PRUEBA) { l.add(renglon("codecinis.red.prueba").titulo()); for (int i = 0; i < 3; i++) { int n = i; l.add(renglon("codecinis.red.prueba." + Rumbo.MODO[i]).puede(t.getBoolean("lista")).dice("codecinis.red.prueba.dice").dice("codecinis.red.prueba." + Rumbo.MODO[i] + ".dice").haz("codecinis.red.elige", () -> pide("red", "prueba", "modo", n))); } }
        if (paso == Rumbo.DECIDE) l.add(renglon("codecinis.red.une").puede(m >= 0).dice(m >= 0 ? "codecinis.red.une." + Rumbo.NOMBRE[m] : "codecinis.red.mezclado").haz("codecinis.red.une", () -> { pide("red", "une"); Minecraft.getInstance().setScreen(null); }));
        if (abuelo && van.size() > 1) {
            l.add(renglon("codecinis.red.lleva").titulo()); CompoundTag va = t.getCompound("va"); if (!va.isEmpty()) { l.add(renglon("codecinis.red.va").dibujo(mapa).dice("codecinis.red.va." + Rumbo.MODO[Mth.clamp(va.getInt("modo"), 0, 2)])); }
            else { de = Math.floorMod(de, van.size()); a = Math.floorMod(a, van.size()); if (a == de) a = (a + 1) % van.size(); CompoundTag x = van.get(de), y = van.get(a); l.add(cual(renglon("codecinis.red.de").valor(corto(x)).dibujo(mapa), x).dice(estado(x)).lado(s -> de += s)); l.add(cual(renglon("codecinis.red.a").valor(corto(y)).dibujo(mapa), y).dice(estado(y)).lado(s -> { a = Math.floorMod(a + s, van.size()); if (a == Math.floorMod(de, van.size())) a += s; })); l.add(renglon("codecinis.red.modo").valor(Component.translatable("codecinis.red.modo." + Rumbo.MODO[modo])).dice("codecinis.red.modo." + Rumbo.MODO[modo] + ".dice").lado(s -> modo = Math.floorMod(modo + s, 3))); l.add(renglon("codecinis.red.envia").puede(x.getInt("etapa") >= Zona.SANA && !x.getBoolean("cansada")).dibujo(mapa).dice(x.getInt("etapa") < Zona.SANA ? "codecinis.red.noaprendio" : x.getBoolean("cansada") ? "codecinis.red.cansada" : "codecinis.red.envia.dice").haz("codecinis.red.envia", () -> pide("red", "envia", "de", x.getString("k"), "a", y.getString("k"), "modo", modo))); }
        }
        if (paso >= Rumbo.RAIZ) { int[] v = t.getIntArray("rumbo"); if (v.length == 3) { l.add(renglon("codecinis.red.rumbo").titulo()); for (int i = 0; i < 3; i++) l.add(renglon("codecinis.red.rumbo." + Rumbo.NOMBRE[i]).valor("●".repeat(v[i]) + (i == m ? " ◆" : "")).dice("codecinis.red.rumbo." + Rumbo.NOMBRE[i] + ".dice")); } } com.codecinis.client.maestro.VistaHongosGrandes.levantar(l); return l;
    }
    private static String estado(CompoundTag q) { return q.getBoolean("cansada") ? "codecinis.red.cansada" : "codecinis.lugares.es." + Zona.ETAPA[Mth.clamp(q.getInt("etapa"), 0, 4)]; }
    /** Los lugares como nudos y la senal corriendo entre ellos. */
    private static void hilos(GuiGraphics g, int x, int y, int w, int h, float t, List<CompoundTag> l, CompoundTag red) {
        g.fill(x, y, x + w, y + h, 0xFF2A2018); for (int i = 0; i < 60; i++) g.fill(x + i * 53 % w, y + i * 29 % h, x + i * 53 % w + 2, y + i * 29 % h + 2, i % 3 == 0 ? 0xFF3A2C20 : 0xFF33271C); if (l.isEmpty()) return; int n = Math.min(9, l.size()); int[][] p = new int[n][]; double x0 = 1e9, x1 = -1e9, z0 = 1e9, z1 = -1e9; for (int i = 0; i < n; i++) { x0 = Math.min(x0, l.get(i).getInt("x")); x1 = Math.max(x1, l.get(i).getInt("x")); z0 = Math.min(z0, l.get(i).getInt("z")); z1 = Math.max(z1, l.get(i).getInt("z")); }
        double k = Math.max(60, Math.max((x1 - x0) / (w - 24.0) * 1.0, (z1 - z0) / (h - 20.0))) ; k = Math.max((x1 - x0) / (w - 24.0), (z1 - z0) / (h - 20.0)); k = Math.max(k, 2.2); for (int i = 0; i < n; i++) p[i] = new int[] {x + w / 2 + (int) ((l.get(i).getInt("x") - (x0 + x1) / 2) / k), y + h / 2 + (int) ((l.get(i).getInt("z") - (z0 + z1) / 2) / k)};
        for (int i = 1; i < n; i++) { int c = 0; double me = 1e9; for (int j = 0; j < i; j++) { double d = Math.hypot(p[i][0] - p[j][0], p[i][1] - p[j][1]); if (d < me) { me = d; c = j; } } linea(g, p[c], p[i], t + i * 13, 0xFF8A6E4C, 0xFFF4E6B8, red.getCompound("va").getString("de").equals(l.get(i).getString("k")) || red.getCompound("va").getString("a").equals(l.get(i).getString("k"))); }
        int[] c = {0xFFB8B0A0, 0xFFE8A060, 0xFF9EE070, 0xFFD0B080, 0xFF9CC0A0}; for (int i = 0; i < n; i++) { int e = Mth.clamp(l.get(i).getInt("etapa"), 0, 4), r = 2 + l.get(i).getInt("grado"); r += Mth.sin(t * .08F + i) > .7F ? 1 : 0; g.fill(p[i][0] - r, p[i][1] - r + 1, p[i][0] + r, p[i][1] + r - 1, c[e]); g.fill(p[i][0] - r + 1, p[i][1] - r, p[i][0] + r - 1, p[i][1] + r, c[e]); if (l.get(i).getBoolean("aqui")) g.renderOutline(p[i][0] - r - 2, p[i][1] - r - 2, r * 2 + 4, r * 2 + 4, 0xFFFFD070); if (l.get(i).getBoolean("cansada")) g.fill(p[i][0] - 1, p[i][1] - 1, p[i][0] + 1, p[i][1] + 1, 0xFF2A2018); }
    }
    private static void linea(GuiGraphics g, int[] a, int[] b, float t, int c, int luz, boolean va) { int n = (int) Math.max(1, Math.hypot(b[0] - a[0], b[1] - a[1]) / 3); int q = (int) (t * (va ? .5F : .16F)) % (n + 8); for (int i = 0; i <= n; i++) { double k = i / (double) n; int x = (int) Mth.lerp(k, a[0], b[0]), y = (int) (Mth.lerp(k, a[1], b[1]) + Math.sin(k * 9 + a[0]) * 2 * Math.sin(k * Math.PI)); boolean l = Math.abs(i - q) < 2; g.fill(x, y, x + (l ? 3 : 2), y + (l ? 3 : 2), l ? luz : c); } }
}
