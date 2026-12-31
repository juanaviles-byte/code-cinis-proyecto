package com.codecinis.client.canciller;

import static com.codecinis.client.mas.Cuaderno.*;

import com.codecinis.client.story.ClientStory;
import java.util.*;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;
import net.minecraft.world.item.Item;

/** El capitulo «Acuerdos»: lo que rige, lo que ya se resolvio, lo que se sabe del paso y un tablero para mover una sola pieza. */
final class PaginaCanciller {
    private static final String T = "codecinis.canciller."; private static final int PETROLEO = 0xFF103E40, TINTA = 0xFF171B22, LATON = 0xFFCB9B54, LACRE = 0xFF812936, PAPEL = 0xFFE8D2A5, SOMBRA = 0xFFB79C6C;
    private static int pieza, lugar = -1; private PaginaCanciller() { } static void olvida() { pieza = 0; lugar = -1; }
    /** Quien la dejo sigue viendo lo que firmo. */
    static boolean hay() { if (ClientStory.archetype() == 3) return true; for (Tag x : VistaCanciller.son.getList("acuerdos", Tag.TAG_COMPOUND)) if (!episodio((CompoundTag) x)) return true; return false; }
    /** Lo prometido en el puente y la posta es de cualquiera: va en su propia hoja. */
    static boolean episodio(CompoundTag a) { var p = com.codecinis.core.canciller.Terminos.pide(a.getString("pide")); return p != null && p.hace().equals("episodio"); }
    // ------------------------------------------------------------------ de que manera la lleva

    /** Las tres, con lo que gana y pierde cada una dicho en palabras. La suya va primero; la que asoma lo dice. */
    private static void maneras(List<Renglon> l, CompoundTag s) {
        String es = s.getString("manera"), asoma = s.getString("asoma"); l.add(renglon(T + "m.titulo").titulo()); List<String> m = new ArrayList<>(List.of("ley", "acuerdo", "senuelo")); if (m.remove(es)) m.add(0, es);
        for (String k : m) { boolean mia = k.equals(es); Renglon r = renglon(T + "m." + k).valor(mia ? tr("m.tuya") : k.equals(asoma) ? tr("m.asoma") : Component.empty()).color(mia ? EMBER : k.equals(asoma) ? INK : FADED).alto(23).dibujo((g, x, y, w, h, t) -> emblema(g, x + w / 2 - 10, y, 2, k)); r.dice(tr("m." + k + ".gana"), tr("m." + k + ".pierde")); l.add(r); }
        if (es.equals("ley")) l.add(renglon(T + "m.rompe").dice(T + "m.rompe.dice")); Renglon r = renglon(T + "m.toma").dice(T + (s.getBoolean("rango") ? "m.cambia" : "m.todavia")); for (String k : m) if (!k.equals(es)) r.dice(tr("m." + k + ".como")); l.add(r);
    }
    /** El mismo que lleva en la espalda: dos cuadros, uno dentro de otro; dos aros enlazados; una figura a medias. */
    private static final Map<String, String[]> EMBLEMA = Map.of("ley", new String[] {"##########", "#........#", "#.oooooo.#", "#.o....o.#", "#.o.##.o.#", "#.o.##.o.#", "#.o....o.#", "#.oooooo.#", "#........#", "##########"}, "acuerdo", new String[] {"..........", "######....", "#....#....", "#..oooooo.", "#..o.#..o.", "#..o.#..o.", "####.#..o.", "...o....o.", "...oooooo.", ".........."}, "senuelo", new String[] {"...##o....", ".#####ooo.", "...##oo...", "...##oo...", "..###ooo..", ".####oooo.", ".####oooo.", ".####oooo.", ".####oooo.", "..###ooo.."});
    private static void emblema(GuiGraphics g, int x, int y, int k, String cual) { g.fill(x - 2, y, x + 10 * k + 2, y + 10 * k + 2, PETROLEO); String[] d = EMBLEMA.get(cual); for (int j = 0; j < 10; j++) for (int i = 0; i < 10; i++) { char c = d[j].charAt(i); if (c != '.') g.fill(x + i * k, y + 1 + j * k, x + i * k + k, y + 1 + j * k + k, c == '#' ? LATON : cual.equals("senuelo") ? 0xFF2F6E70 : cual.equals("ley") ? 0xFFF0C880 : LACRE); } }

    // ------------------------------------------------------------------ la aldea entera

    private static final Item[] COSA = {Items.WATER_BUCKET, Items.BREAD, Items.WHITE_WOOL, Items.SHIELD, Items.POPPY};
    private static void aldea(List<Renglon> l, CompoundTag a) {
        if (a.isEmpty()) return; int[] n = a.getIntArray("nivel"); int f = a.getInt("falta"); String quien = a.getString("alcalde"); if (n.length < 5) return; Renglon r = renglon(T + (f < 0 ? "h.estado" : "h.le_falta")).valor(f < 0 ? tr("h.nada_falta") : tr("cosa." + f)).color(f < 0 ? INK : EMBER).alto(40).dibujo((g, x, y, w, h, t) -> { int p = w / 5; for (int i = 0; i < 5; i++) { int c = x + i * p + p / 2; g.renderItem(new ItemStack(COSA[i]), c - 8, y); for (int k = 0; k < 3; k++) g.fill(c - 8 + k * 6, y + 19, c - 4 + k * 6, y + 23, k < n[i] ? n[i] == 1 ? LACRE : PETROLEO : 0x309A8260); } });
        for (int i = 0; i < 5; i++) r.dice(tr("nivel." + n[i], tr("nom." + i))); l.add(r); l.add(renglon(T + "h.decide").valor(quien.isEmpty() ? tr("h.nadie") : Component.literal(quien)).dice(T + (quien.isEmpty() ? "h.decide.nadie" : "h.decide.dice")));
    }
    private static Component tr(String k, Object... o) { return Component.translatable(T + k, o); }

    static List<Renglon> hoja() {
        CompoundTag s = VistaCanciller.son; List<Renglon> l = new ArrayList<>(); if (ClientStory.archetype() == 3) { l.addAll(VistaMando.hoja()); maneras(l, s); l.addAll(com.codecinis.client.grimorios.VistaAsunto.tablero()); } l.add(renglon(T + "h.aqui").titulo()); int g = s.getInt("grado"); if (s.getBoolean("aqui")) l.add(renglon(T + "h.respaldo").valor(tr("grado." + g)).alto(30).dibujo((q, x, y, w, h, t) -> torres(q, x, y, w, g)).dice(T + "grado." + g + ".dice").dice(T + "h.respaldo.dice")); else l.add(renglon(T + "h.lejos").color(FADED).dice(T + "h.lejos.dice")); aldea(l, s.getCompound("aldea"));
        ListTag a = s.getList("acuerdos", Tag.TAG_COMPOUND); l.add(renglon(T + "h.acuerdos").titulo()); if (a.isEmpty()) l.add(renglon(T + "h.sin").color(EMBER).chico(new ItemStack(Items.PAPER)).dice(T + "h.sin.dice").dice(T + "h.caben", s.getInt("caben")));
        for (Tag x : a) l.add(acuerdo((CompoundTag) x)); CompoundTag z = s.getCompound("puente"); if (!z.isEmpty() && !z.getString("fase").equals("cerrado")) puente(l, z, "h.puente"); if (z.getBoolean("ensaya")) { l.add(renglon(T + "h.tablero").titulo()); l.add(tablero(z)); }
        ListTag o = VistaCanciller.leyo.getList("h", Tag.TAG_COMPOUND); if (!o.isEmpty()) { l.add(renglon(T + "h.ojo").titulo()); for (Tag x : o) { List<Component> c = VistaCanciller.dice((CompoundTag) x); l.add(new Renglon(c.get(0)).chico(new ItemStack(Items.SPYGLASS)).dice(c.get(1), c.get(2))); } }
        resuelto(l, s, false);
        if (ClientStory.archetype() == 3) l.addAll(VistaMando.como()); l.add(renglon(T + "h.como").titulo()); for (String k : new String[] {"conversa", "sella", "sale", "ojo", "hilo", "edicto"}) l.add(renglon(T + "h.c_" + k).dice(T + "h.c_" + k + ".dice")); return l;
    }
    /** @param posta solo lo del puente y la posta */
    static void resuelto(List<Renglon> l, CompoundTag s, boolean posta) {
        ListTag p = s.getList("precedentes", Tag.TAG_COMPOUND); boolean va = false; for (Tag x : p) { CompoundTag q = (CompoundTag) x; if (posta && !q.getString("fue").startsWith("puente_")) continue; if (!va) l.add(renglon(T + "h.precedentes").titulo()); va = true; String como = q.getString("como"); Renglon r = new Renglon(tr("fue." + q.getString("fue"))).valor(Component.translatable("codecinis.cronica.dia", q.getInt("dia") + 1)).color(q.getBoolean("aqui") ? INK : FADED); if (!q.getString("nombre").isEmpty()) r.dice(T + "h.con", q.getString("nombre")); if (como.contains("_")) { String[] c = como.split("_"); r.dice(T + "entrega." + c[0]).dice(T + "paso." + c[1]); } else r.dice(T + "como." + como); if (q.getBoolean("aqui")) r.dice(tr("h.deaqui").copy().withStyle(ChatFormatting.GRAY)); l.add(r); }
    }
    static Renglon acuerdo(CompoundTag a) {
        String e = a.getString("estado"), pi = a.getString("pide"), da = a.getString("da"); boolean corre = e.equals("activo"); int f = a.getInt("faltan"); Renglon r = new Renglon(tr("fue." + pi)).chico(new ItemStack(a.getBoolean("sellado") ? Items.HONEYCOMB : Items.PAPER)).valor(corre ? tr(f == 0 ? "corto.hoy" : f == 1 ? "corto.manana" : "corto.dias", f) : tr("estado." + e)).color(corre ? INK : EMBER);
        int me = a.getInt("meta"), van = a.getInt("lleva"); if (me > 0 && !e.equals("aceptado")) { r.barra((g, x, y, w, h, t) -> { g.fill(x, y + 2, x + w, y + 7, 0x409A8260); g.fill(x, y + 2, x + w * van / me, y + 7, van >= me ? PETROLEO : LATON); }); if (corre) r.dice(tr(van >= me ? "h.puesto" : "h.pone", 100 * van / me)); } r.dice(tr("trato.el", a.getString("nombre"), tr("pide." + pi)), tr("trato.tu", VistaCanciller.tuyo(a))); if (a.getInt("prenda") > 0) r.dice(tr("trato.prenda", a.getInt("prenda"))); if (corre) r.dice(tr("trato.plazo", tr(f == 0 ? "plazo.hoy" : f == 1 ? "plazo.manana" : "plazo.dias", f)), tr(a.getBoolean("sellado") ? "h.sellado" : "h.palabra"), tr("trato.sale." + (da.equals("paga") ? "paga" : da.equals("nada") ? "nada" : "otro"))); else r.dice(tr("estado." + e + ".dice")); if (!a.getString("causa").isEmpty() && (e.equals("en_revision") || e.equals("incumplido"))) r.dice(tr("causa." + a.getString("causa"))); return r;
    }
    /** Quien dijo que y que se vio. Dos que cuentan lo mismo desde el mismo aviso van juntos. */
    static void puente(List<Renglon> l, CompoundTag z, String titulo) {
        String fase = z.getString("fase"); Component paso = tr(z.getBoolean("agua") ? "puente" : "paso"), ap = Component.translatable(z.getString("alpuente")), as = Component.translatable(z.getString("alsendero")); int sabe = z.getInt("sabe"); l.add(renglon(T + titulo).titulo());
        if (fase.equals("espera")) { l.add(renglon(T + "h.situacion").color(EMBER).chico(new ItemStack(Items.CHEST)).dice(tr("h.situacion.dice", paso, ap), tr("h.situacion.hace", as))); Renglon r = renglon(T + "h.fuentes").valor(tr("claro." + z.getInt("claro"))); if (sabe == 0) r.dice(T + "h.fuentes.nada"); if ((sabe & 3) != 0) r.dice(tr((sabe & 3) == 3 ? "f.mensajero.dos" : (sabe & 1) != 0 ? "f.mensajero" : "f.jefa", paso)); if ((sabe & 4) != 0) r.dice(tr("f.guardia", Component.translatable(z.getString("oyo")))); if ((sabe & 8) != 0) r.dice(tr(z.getBoolean("huella_puente") ? "f.nuevas" : "f.viejas", ap)); if ((sabe & 16) != 0) r.dice(tr(z.getBoolean("huella_sendero") ? "f.nuevas" : "f.nada", as)); l.add(r); }
        else if (fase.equals("sin_ver")) l.add(renglon(T + "h.sin_ver").color(EMBER).chico(new ItemStack(Items.BELL)).dice(T + "h.sin_ver.dice"));
        else { Renglon r = new Renglon(tr(fase.equals("camino") ? "h.va.camino" : !fase.equals("ajeno") && !z.getBoolean("mano") ? "fue.puente_otro" : "fue.puente_" + (fase.equals("ajeno") ? "nadie" : z.getString("promesa").equals("rota") ? "deja" : z.getString("promesa").equals("avisada") ? "avisa" : z.getString("salida")))).chico(new ItemStack(Items.BELL)); if (fase.equals("camino")) r.color(EMBER).dice(tr("h.camino." + z.getString("salida"), paso)); else if (fase.equals("ajeno")) r.dice(T + "h.ajeno"); if (!fase.equals("ajeno")) r.dice(tr("entrega." + z.getString("entrega")), tr("paso." + z.getString("paso"))); if (z.getBoolean("mano") && !fase.equals("ajeno")) r.dice(tr("promesa." + z.getString("promesa"))); l.add(r); }
    }

    // ------------------------------------------------------------------ el tablero

    private static final int[][] DONDE = {{3, 3}, {6, 1}, {1, 1}, {7, 3}};
    /** El segundo boton cambia de pieza; a los lados, su lugar. No guarda nada: es papel. */
    private static Renglon tablero(CompoundTag z) {
        int[] es = z.getIntArray("estuvo"); if (lugar < 0) lugar = es[pieza]; CompoundTag e = z.getList("ensayo", Tag.TAG_COMPOUND).getCompound(pieza * 4 + lugar); String p = new String[] {"torre", "guardia", "reten"}[pieza], u = new String[] {"campana", "puente", "sendero", "carga"}[lugar];
        return renglon(T + "h.ensaya").valor(tr("pieza." + p)).color(EMBER).alto(84).dibujo((g, x, y, w, h, t) -> pinta(g, x, y, w, h, t, z, es, e)).dice(tr("t.pieza", tr("pieza." + p), tr("lugar." + u)), tr("t." + e.getString("c"))).haz(T + "t.otra", () -> { pieza = (pieza + 1) % 3; lugar = es[pieza]; }).lado(d -> lugar = Math.floorMod(lugar + d, 4));
    }
    private static void pinta(GuiGraphics g, int x, int y, int w, int h, float t, CompoundTag z, int[] es, CompoundTag e) {
        int c = Math.max(5, Math.min(w / 9, h / 5)), x0 = x + (w - c * 9) / 2; g.fill(x0 - 2, y - 2, x0 + c * 9 + 2, y + c * 5 + 2, LACRE); for (int i = 0; i < 9; i++) for (int j = 0; j < 5; j++) g.fill(x0 + i * c, y + j * c, x0 + i * c + c, y + j * c + c, (i + j) % 2 == 0 ? PAPEL : SOMBRA);
        int v = z.getBoolean("porpuente") ? 1 : 2, fx = v == 1 ? 8 : 0, fy = 0, s = e.getInt("s"), a = e.getInt("a"); int[] m = DONDE[v], b = DONDE[0]; float[][] r = {{fx, fy}, {(fx + m[0]) / 2F, (fy + m[1]) / 2F}, {m[0], m[1]}, {b[0], b[1]}};
        // Lo sabido, entero; lo que ya no se sabe, a trozos y con mas de una salida.
        for (int i = 0; i < 3; i++) if (i < s) trazo(g, x0, y, c, r[i], r[i + 1], LACRE, false, t); if (s < 3) { float[] o = r[s]; float[][] f = {{b[0], b[1]}, {DONDE[3][0], DONDE[3][1]}, {4, 0}}; for (int i = 0; i < Math.min(a, 3); i++) trazo(g, x0, y, c, o, f[i], 0xFF5A4A36, true, t); }
        for (int i = 0; i < 4; i++) { int[] d = DONDE[i]; g.fill(x0 + d[0] * c + 1, y + d[1] * c + 1, x0 + d[0] * c + c - 1, y + d[1] * c + c - 1, i == lugar ? 0x60CB9B54 : 0x30103E40); } int[] n = new int[4]; for (int i = 0; i < 3; i++) { int en = i == pieza ? lugar : es[i], k = n[en]++; figura(g, x0 + DONDE[en][0] * c + (k % 2) * c, y + DONDE[en][1] * c + (k / 2) * c, c, i, i == pieza); } for (int i = 0; i < 3; i++) g.fill(x0 + fx * c + 1 + i * (c / 3), y + c / 3, x0 + fx * c + i * (c / 3) + c / 3, y + c - 1, LACRE);
    }
    private static void trazo(GuiGraphics g, int x0, int y0, int c, float[] a, float[] b, int color, boolean roto, float t) { float n = Math.max(1, (float) Math.hypot(b[0] - a[0], b[1] - a[1]) * c / 2); for (int i = 0; i <= n; i++) { if (roto && (i + (int) (t / 6)) % 4 > 1) continue; int x = Math.round(x0 + (a[0] + (b[0] - a[0]) * i / n + .5F) * c), y = Math.round(y0 + (a[1] + (b[1] - a[1]) * i / n + .5F) * c); g.fill(x - 1, y - 1, x + 1, y + 1, color); } }
    /** Torre, escudo y campana, de pocos cuadros. */
    private static void figura(GuiGraphics g, int x, int y, int c, int cual, boolean viva) {
        String[] d = cual == 0 ? new String[] {"#.#.#", "#####", ".###.", ".###.", "#####"} : cual == 1 ? new String[] {"#####", "#####", "#####", ".###.", "..#.."} : new String[] {"..#..", ".###.", ".###.", "#####", "..#.."}; int u = Math.max(1, (c - 2) / 5), o = (c - 5 * u) / 2; for (int j = 0; j < 5; j++) for (int i = 0; i < 5; i++) if (d[j].charAt(i) == '#') g.fill(x + o + i * u, y + o + j * u, x + o + i * u + u, y + o + j * u + u, viva ? PETROLEO : TINTA); if (viva) g.fill(x + 1, y + c - 1, x + c - 1, y + c, LATON);
    }
    /** El respaldo: hasta cuatro torres, sin cifra. */
    static void torres(GuiGraphics g, int x, int y, int w, int n) { for (int i = 0; i < 4; i++) { int xx = x + 4 + i * 24; g.fill(xx - 2, y, xx + 18, y + 22, i < n ? PETROLEO : 0x309A8260); String[] d = {"#.#.#", "#####", ".###.", ".###.", ".###.", "#####"}; for (int j = 0; j < 6; j++) for (int k = 0; k < 5; k++) if (d[j].charAt(k) == '#') g.fill(xx + k * 3 + 1, y + 2 + j * 3, xx + k * 3 + 4, y + 5 + j * 3, i < n ? LATON : 0x409A8260); } }
}
