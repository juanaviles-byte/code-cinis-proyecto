package com.codecinis.client.mas;

import static com.codecinis.client.mas.Cuaderno.*;

import com.codecinis.client.cuerpos.Grano;
import com.codecinis.core.Notas;
import com.codecinis.core.herreria.*;
import com.codecinis.core.herreria.Materia;
import com.codecinis.hilo.Hilo;
import com.codecinis.mas.*;
import com.codecinis.viva.Lista;
import java.util.*;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.*;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.*;
import net.minecraftforge.client.event.*;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/** Lo que se ve de la herreria y la alquimia: pixeles del trato, rastro del brebaje, el caldero y sus dos capitulos. */
public final class Oficios {
    private static final class Suelta { int ser, de, m, t, edad, semilla; Vec3 v, hacia; } private static final class Rastro { int a, b, color, queda; }
    private static final List<Suelta> SUELTAS = new ArrayList<>(); private static final Map<Integer, Rastro> RASTRO = new HashMap<>(); private static CompoundTag caldo = new CompoundTag(), taller = new CompoundTag(); private static final float[] O = new float[6];
    private Oficios() { }

    static void suma() {
        Hilo.escucha("herreria", t -> taller = t); Hilo.escucha("caldo", t -> caldo = t);
        Hilo.escucha("trato", t -> { if (SUELTAS.size() > 8) SUELTAS.remove(0); ClientLevel l = Minecraft.getInstance().level; Entity e = l == null ? null : l.getEntity(t.getInt("ser")), d = l == null ? null : l.getEntity(t.getInt("de")); if (e == null) return; Suelta s = new Suelta(); s.ser = t.getInt("ser"); s.m = t.getInt("m"); s.t = t.getInt("t"); s.semilla = l.random.nextInt(9999); s.v = e.position().add(0, e.getBbHeight() * .55, 0); s.hacia = d == null || d == e ? new Vec3(0, 0, 1) : e.position().subtract(d.position()).multiply(1, 0, 1).normalize(); SUELTAS.add(s); });
        Hilo.escucha("lleva", t -> LLEVA.put(t.getInt("ser"), t.getInt("m"))); Hilo.escucha("brebaje", t -> { Rastro r = new Rastro(); r.a = t.getInt("a"); r.b = t.getInt("b"); r.color = t.getInt("color"); r.queda = t.getInt("t"); RASTRO.put(t.getInt("ser"), r); });
        Cuaderno.suma("herreria", () -> true, Oficios::herreria, () -> Hilo.pide("herreria")); Cuaderno.suma("alquimia", () -> true, Oficios::alquimia, null);
    }
    static String paraNexo() { Rastro r = RASTRO.get(Minecraft.getInstance().player.getId()); return r == null ? "" : Notas.CLAVE[r.a] + "|" + Notas.CLAVE[r.b] + "|" + r.queda / 20; }
    static boolean hayCaldo(BlockPos b) { return caldo.contains("notas") && caldo.getLong("b") == b.asLong(); }
    static void olvida() { SUELTAS.clear(); RASTRO.clear(); LLEVA.clear(); caldo = new CompoundTag(); taller = new CompoundTag(); }
    /** El color del brebaje que lleva encima, o -1. Lo miran la mascara, el traje y las criaturas. */
    public static int tinte(int ser) { Rastro r = RASTRO.get(ser); if (r != null) return r.color; Integer m = LLEVA.get(ser); return m == null || m < 0 ? -1 : VIVO.computeIfAbsent(m, k -> { int[] c = Materia.comun().mineral(k).color(); int q = c[0]; float hay = -1; for (int x : c) { float[] h = java.awt.Color.RGBtoHSB(x >> 16 & 255, x >> 8 & 255, x & 255, null); if (h[1] * (.4F + h[2]) > hay) { hay = h[1] * (.4F + h[2]); q = java.awt.Color.HSBtoRGB(h[0], h[1], Math.max(.85F, h[2])); } } return q & 0xFFFFFF; }); }
    private static final Map<Integer, Integer> VIVO = new HashMap<>();
    public static boolean bebido(int ser) { return RASTRO.containsKey(ser); }
    /** El mineral del arma que alimenta a quien no la tiene en la mano. */
    private static final Map<Integer, Integer> LLEVA = new HashMap<>();

    // ------------------------------------------------------------------ pixeles

    @SubscribeEvent public static void pasa(TickEvent.ClientTickEvent e) {
        Minecraft mc = Minecraft.getInstance(); ClientLevel l = mc.level; if (e.phase != TickEvent.Phase.END || l == null || mc.player == null || mc.isPaused()) return; Materia mat = Materia.comun();
        for (Iterator<Suelta> i = SUELTAS.iterator(); i.hasNext(); ) { Suelta s = i.next(); int[] c = mat.mineral(s.m).color(); Vec3 lado = new Vec3(-s.hacia.z, 0, s.hacia.x); for (int n = 0; n < Materia.SUELTOS; n++) if (mat.mueve(s.t, n, s.edad, s.semilla, O)) { Vec3 p = s.v.add(s.hacia.scale(O[0])).add(0, O[1], 0).add(lado.scale(O[2])); Grano.suelta(l, p.x, p.y, p.z, 0, 0, 0, c[n % c.length], .05F, 0, 3, n % 4 == 0); } if (++s.edad > 26) i.remove(); }
        for (Iterator<Map.Entry<Integer, Rastro>> i = RASTRO.entrySet().iterator(); i.hasNext(); ) { var x = i.next(); Rastro r = x.getValue(); if (--r.queda <= 0) { i.remove(); continue; } Entity q = l.getEntity(x.getKey()); if (q == null || q.isInvisible() || q.distanceToSqr(mc.player) > 1200) continue; if (l.random.nextInt(3) != 0) continue; int nota = l.random.nextInt(3) == 0 ? r.b : r.a; nota(l, q.getX(), q.getY(), q.getZ(), q.getBbWidth(), q.getBbHeight(), nota, l.random.nextInt(3) == 0 ? r.color : Notas.COLOR[nota]); }
        if (mc.hitResult instanceof BlockHitResult h && h.getType() == HitResult.Type.BLOCK && (l.getBlockState(h.getBlockPos()).is(Blocks.WATER_CAULDRON) || l.getBlockState(h.getBlockPos()).is(Blocks.LAVA_CAULDRON))) { if (mc.player.tickCount % 10 == 0) { CompoundTag t = new CompoundTag(); t.putLong("b", h.getBlockPos().asLong()); Hilo.pide("caldo", t); } if (caldo.contains("notas") && caldo.getLong("b") == h.getBlockPos().asLong()) hierve(l, h.getBlockPos()); } else if (!caldo.isEmpty()) caldo = new CompoundTag();
    }
    /** Cada nota se mueve distinto: asi se distingue aunque no se vea el color. */
    private static void nota(ClientLevel l, double x, double y, double z, float w, float h, int n, int color) {
        RandomSource r = l.random; float a = r.nextFloat() * Mth.TWO_PI; double px = x + Mth.cos(a) * w * .6, pz = z + Mth.sin(a) * w * .6, py = y + r.nextFloat() * h;
        switch (n) { case Notas.ARDOR -> Grano.suelta(l, px, py, pz, 0, .12, 0, color, .05F, 0, 12, true); case Notas.FRIO -> Grano.suelta(l, px, y + h, pz, 0, -.03, 0, color, .05F, 0, 30, false); case Notas.VIDA -> Grano.suelta(l, px, py, pz, Mth.cos(a) * .05, .04, Mth.sin(a) * .05, color, .05F, 0, 14, false); case Notas.PONZONA -> Grano.suelta(l, px, y + .05, pz, Mth.cos(a + 1.5F) * .07, 0, Mth.sin(a + 1.5F) * .07, color, .05F, 0, 20, false); case Notas.PESO -> Grano.suelta(l, px, py, pz, 0, 0, 0, color, .06F, .8F, 16, false); case Notas.AIRE -> Grano.suelta(l, px, py, pz, Mth.cos(a + 1.6F) * .16, .03, Mth.sin(a + 1.6F) * .16, color, .04F, 0, 12, false); case Notas.LUZ -> Grano.suelta(l, px, py, pz, 0, 0, 0, color, .05F, 0, 4, true); default -> Grano.suelta(l, x + Mth.cos(a) * w * 1.6, py, z + Mth.sin(a) * w * 1.6, -Mth.cos(a) * .09, 0, -Mth.sin(a) * .09, color, .05F, 0, 11, false); }
    }
    private static void hierve(ClientLevel l, BlockPos b) { int[] n = caldo.getIntArray("notas"); if (n.length < 8 || l.random.nextInt(caldo.getInt("calor") == 0 ? 6 : 2) != 0) return; int[] o = Notas.orden(n); int k = n[o[0]] == 0 ? -1 : l.random.nextInt(3) == 0 && n[o[1]] > 0 ? o[1] : o[0]; if (k < 0) return; nota(l, b.getX() + .5, b.getY() + .95, b.getZ() + .5, .45F, .15F, k, l.random.nextBoolean() ? Notas.COLOR[k] : Notas.color(n)); }

    // ------------------------------------------------------------------ el caldero en pantalla

    @SubscribeEvent public static void pinta(RenderGuiEvent.Post e) {
        Minecraft mc = Minecraft.getInstance(); if (mc.screen != null || mc.options.hideGui || !caldo.contains("notas") || caldo.getInt("cosas") == 0 && !caldo.contains("base")) return; GuiGraphics g = e.getGuiGraphics(); Font f = mc.font; int[] n = caldo.getIntArray("notas"), o = Notas.orden(n); int punto = caldo.getInt("punto"), x = mc.getWindow().getGuiScaledWidth() / 2 + 14, y = mc.getWindow().getGuiScaledHeight() / 2 + 10; List<Component> l = new ArrayList<>();
        if (n[o[0]] > 0) l.add(n[o[1]] > 0 ? Component.translatable("codecinis.caldo.sera2", no(o[0]), no(o[1])) : Component.translatable("codecinis.caldo.sera1", no(o[0]))); l.add(Component.translatable("codecinis.caldo.punto." + punto + (caldo.getInt("calor") == 0 ? ".frio" : ""))); if (n[o[2]] > 0) l.add(Component.translatable("codecinis.brebaje.cobra", Component.translatable("codecinis.nota." + Notas.CLAVE[o[2]] + ".mal"))); int w = 0; for (Component c : l) w = Math.max(w, f.width(c)); g.fill(x - 4, y - 4, x + w + 6, y + l.size() * 11 + 10, 0xC0140E0A); g.fill(x - 4, y - 4, x - 2, y + l.size() * 11 + 10, 0xFF000000 | Notas.color(n)); for (int i = 0; i < l.size(); i++) g.drawString(f, l.get(i), x, y + i * 11, i == 1 ? punto == 1 ? 0xB8E070 : punto == 2 ? 0xE08050 : 0xE8D8B8 : 0xF4E8D0, true);
        int yy = y + l.size() * 11; for (int i = 0, xx = x; i < 8; i++) { int an = n[o[i]]; if (an <= 0) continue; int q = Math.max(2, an * 2); if (xx + q > x + w) q = Math.max(1, x + w - xx); g.fill(xx, yy, xx + q, yy + 5, 0xFF000000 | Notas.COLOR[o[i]]); xx += q; if (xx >= x + w) break; } for (int i = 0; i < caldo.getInt("bien"); i++) g.fill(x + w - 3 - i * 5, yy + 7, x + w - i * 5, yy + 9, 0xFFFFD070);
    }
    private static Component no(int n) { return Component.translatable("codecinis.nota." + Notas.CLAVE[n]); }
    @SubscribeEvent public static void dice(ItemTooltipEvent e) { int n = Herreria.lee(e.getItemStack()); if (n >= 0) { e.getToolTip().add(Component.translatable("codecinis.herreria.con_trato", Component.translatable("codecinis.metal." + Mineral.clave(n / 100)), Component.translatable("codecinis.trato." + Trato.CLAVE[n % 100])).withStyle(ChatFormatting.GOLD)); e.getToolTip().add(Component.translatable("codecinis.metal." + Mineral.clave(n / 100) + ".hace").withStyle(ChatFormatting.GRAY)); e.getToolTip().add(Component.translatable("codecinis.trato." + Trato.CLAVE[n % 100] + ".cuando").withStyle(ChatFormatting.GRAY)); } if (e.getItemStack().hasTag() && e.getItemStack().getTag().contains("temple", 10)) { CompoundTag t = e.getItemStack().getTag().getCompound("temple"); int[] s = t.getIntArray("son"); if (s.length > 1) e.getToolTip().add(Component.translatable("codecinis.alquimia.enarma", no(s[0]), no(s[1]), t.getInt("usos")).withStyle(ChatFormatting.DARK_AQUA)); } }

    // ------------------------------------------------------------------ sus capitulos

    private static List<Renglon> herreria() {
        List<Renglon> l = new ArrayList<>(); Minecraft mc = Minecraft.getInstance(); ItemStack m = mc.player.getMainHandItem(); int n = Herreria.lee(m), t = taller.getInt("trato"); boolean cerca = taller.getBoolean("cerca"), arma = Herreria.arma(m); Materia mat = Materia.comun();
        l.add(renglon("codecinis.trata.tuyo").valor(Component.translatable("codecinis.trato." + Trato.CLAVE[t])).dice("codecinis.trato." + Trato.CLAVE[t] + ".cuando").dice("codecinis.trata.dice"));
        l.add(renglon("codecinis.altar.hoja").icono(new ItemStack(com.codecinis.ritual.CartaDeAltar.CARTA.get())).dice("codecinis.altar.hoja.dice").dice("codecinis.altar.hoja.cabe"));
        Renglon a = renglon("codecinis.trata.mano").valor(m.isEmpty() ? Component.literal("—") : m.getHoverName()).icono(m); if (n >= 0) a.dibujo((g, x, y, w, h, k) -> muestra(g, x, y, w, h, k, n / 100, n % 100, mat)).dice("codecinis.metal." + Mineral.clave(n / 100) + ".hace"); else a.dice(arma ? "codecinis.trata.sin" : "codecinis.trata.arma"); l.add(a); l.add(renglon("codecinis.trata.minerales").titulo()); Map<Integer, Integer> hay = new TreeMap<>(); for (ItemStack s : mc.player.getInventory().items) { int q = Herreria.mineral(s); if (q >= 0) hay.merge(q, s.getCount(), Integer::sum); } boolean libre = mc.player.getAbilities().instabuild;
        for (int q = 0; q < Mineral.CUANTOS; q++) { final int z = q; int k = hay.getOrDefault(q, 0), c = Herreria.cuesta(q); if (k == 0 && !libre) continue; ItemStack cosa = objeto(q); Renglon r = (cosa.isEmpty() ? renglon("codecinis.metal." + Mineral.clave(q)) : new Renglon(cosa.getHoverName()).icono(cosa)); if (q >= PROPIOS && !cosa.isEmpty()) r.dice("codecinis.trata.nombre", Component.translatable("codecinis.metal." + Mineral.clave(q))); l.add(r.valor(libre ? "" : k + "/" + c).puede(cerca && arma && t != 0 && (libre || k >= c)).dibujo((g, x, y, w, h, e) -> muestra(g, x, y, w, h, e, z, t, mat)).dice("codecinis.metal." + Mineral.clave(q) + ".hace").dice(!cerca ? "codecinis.trata.yunque" : !arma ? "codecinis.trata.arma" : t == 0 ? "codecinis.trata.clase" : "codecinis.trato." + Trato.CLAVE[t] + ".cuando").haz("codecinis.trata.pone", () -> { CompoundTag p = new CompoundTag(); p.putString("hace", "trata"); p.putInt("n", z); Hilo.pide("herreria", p); })); }
        if (hay.isEmpty() && !libre) l.add(renglon("codecinis.trata.nada").puede(false).dice("codecinis.trata.nada.dice")); return l;
    }
    /** Desde aquí la herrería les pone nombre propio: en la lista se lee el del objeto que llevas, y el otro debajo. */
    private static final int PROPIOS = 10;
    private static ItemStack objeto(int m) { Minecraft mc = Minecraft.getInstance(); for (ItemStack s : mc.player.getInventory().items) if (Herreria.mineral(s) == m) return s.copyWithCount(1); List<Item> l = Herreria.objetosDe(Mineral.clave(m)); return l.isEmpty() ? ItemStack.EMPTY : new ItemStack(l.get(0)); }
    /** El trozo de mineral con su trato, y sus pixeles moviendose como en la pelea. */
    private static void muestra(GuiGraphics g, int x, int y, int w, int h, float e, int m, int t, Materia mat) { g.drawManaged(() -> muestraDeUna(g, x, y, w, h, e, m, t, mat)); }
    private static void muestraDeUna(GuiGraphics g, int x, int y, int w, int h, float e, int m, int t, Materia mat) {
        int p = Math.max(2, h / 22), ox = x + w / 2 - 8 * p, oy = y + h / 2 - 8 * p; g.fill(x, y, x + w, y + h, 0x30402818); for (int j = 0; j < 16; j++) for (int i = 0; i < 16; i++) { int c = mat.bruto(m, t, i, j); if (c != 0) g.fill(ox + i * p, oy + j * p, ox + i * p + p, oy + j * p + p, 0xFF000000 | c); }
        int[] c = mat.mineral(m).color(); float k = e % 40; g.pose().pushPose(); g.pose().translate(0, 0, 20); for (int n = 0; n < Materia.SUELTOS; n++) if (mat.mueve(t, n, k, (int) (e / 40), O)) { int px = Math.round(x + w / 2F + O[0] * 30), py = Math.round(y + h / 2F - O[1] * 30); if (px > x && py > y && px < x + w - p && py < y + h - p) g.fill(px, py, px + p, py + p, 0xFF000000 | c[n % c.length]); } g.pose().popPose();
    }
    private static List<Renglon> alquimia() {
        List<Renglon> l = new ArrayList<>(); Minecraft mc = Minecraft.getInstance(); int c = com.codecinis.client.interfaz.Estado.clase(); l.add(renglon("codecinis.alquimia.tuyo").dice("codecinis.brebaje.clase." + c)); for (int i = 1; i <= 5; i++) l.add(renglon("codecinis.alquimia.paso" + i).dice("codecinis.alquimia.paso" + i + ".dice")); l.add(renglon("codecinis.alquimia.notas").titulo()); for (int i = 0; i < 8; i++) { final int n = i; l.add(new Renglon(no(i)).dibujo((g, x, y, w, h, e) -> { g.fill(x, y, x + w, y + h, 0x30402818); Random r = new Random(5); for (int k = 0; k < 26; k++) { float a = r.nextFloat(), b = r.nextFloat(), f = ((e / 30 + b) % 1); int px, py; switch (n) { case 0 -> { px = (int) (a * w); py = (int) ((1 - f * f) * h); } case 1 -> { px = (int) (a * w); py = (int) (f * h); } case 2 -> { px = (int) (w / 2F + (a - .5F) * w * f); py = (int) (h * (1 - f * .8F)); } case 3 -> { px = (int) (((a + f) % 1) * w); py = (int) (h * (.85F + b * .1F)); } case 4 -> { px = (int) (a * w); py = (int) (Math.min(1, f * f * 1.6F) * (h - 4)); } case 5 -> { float an = (a + f) * 6.28F; px = (int) (w / 2F + Mth.cos(an) * w * .4F * b); py = (int) (h / 2F + Mth.sin(an) * h * .35F * b); } case 6 -> { if (((int) (e / 4) + k) % 3 != 0) continue; px = (int) (a * w); py = (int) (b * h); } default -> { float an = a * 6.28F; px = (int) (w / 2F + Mth.cos(an) * w * .5F * (1 - f)); py = (int) (h / 2F + Mth.sin(an) * h * .5F * (1 - f)); } } px = Mth.clamp(px, 0, w - 3); py = Mth.clamp(py, 0, h - 3); g.fill(x + px, y + py, x + px + 3, y + py + 3, 0xFF000000 | Notas.COLOR[n]); } }).dice("codecinis.nota." + Notas.CLAVE[i] + ".bien").dice("codecinis.brebaje.cobra", Component.translatable("codecinis.nota." + Notas.CLAVE[i] + ".mal"))); }
        l.add(renglon("codecinis.alquimia.llevas").titulo()); Set<Item> ya = new HashSet<>(); for (ItemStack s : mc.player.getInventory().items) { int[] v = Alquimia.notas(s); if (v == null || !ya.add(s.getItem())) continue; int[] o = Notas.orden(v); l.add(new Renglon(s.getHoverName()).icono(s).valor(no(o[0])).dice(v[o[1]] > 0 ? Component.translatable("codecinis.alquimia.reparte2", no(o[0]), v[o[0]], no(o[1]), v[o[1]]) : Component.translatable("codecinis.alquimia.reparte1", no(o[0]), v[o[0]]))); } return l;
    }
}
