package com.codecinis.client.pulso;

import static com.codecinis.client.cuerpos.Trazos.*;
import static com.codecinis.client.mas.Cuaderno.*;

import com.codecinis.client.BookScreen;
import com.codecinis.client.libros.OtrosLibros;
import com.codecinis.client.mas.Cuaderno;
import com.codecinis.core.pulso.*;
import com.codecinis.pulso.Cosas;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.math.Axis;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.*;

/** El capitulo del pulso. Aparece al encontrar el libro. La historia se abre con cada lugar que se pisa, con sus propias palabras. */
final class PaginaPulso {
    private static final String[] SITIO = {"hravgard", "skuldrim", "ysgrald", "krohmdal"}, TROZO = {"hilo", "mesa", "oficio", "cuenta"};
    /** Que lugar abre cada parte de la historia, y cuantas hojas tiene. */
    private static final int[] ABRE = {0, 2, 3, 1}, HOJAS = {4, 2, 3, 4}; private static final int[] va = new int[4];
    private static final int GRANA = 0x8E2036, TINTA = 0xFF8E2036, CLARA = 0xFFC83048;
    private PaginaPulso() { }
    static void suma() { Cuaderno.suma("pulso", VistaPulso::tiene, PaginaPulso::hoja, () -> VistaPulso.pide("ve")); }
    private static Renglon r(String c, Object... con) { return renglon("codecinis.pulso." + c, con); }
    private static ItemStack i(Item x) { return new ItemStack(x); }

    private static List<Renglon> hoja() {
        List<Renglon> l = new ArrayList<>(); boolean lleva = VistaPulso.lleva(); CompoundTag es = VistaPulso.es; int lugares = es.getInt("lugares"), notas = es.getInt("notas");
        l.add(r("kravhul").valor(lleva ? "◆" : "").color(lleva ? EMBER : INK).dibujo(PaginaPulso::libro).alto(58).dice("codecinis.pulso.kravhul.que").dice("codecinis.pulso.kravhul.dice").haz(lleva ? "codecinis.pulso.vuelve" : "codecinis.pulso.lleva", () -> VistaPulso.cambia(!lleva)));
        l.add(r("latido").barra(PaginaPulso::ritmo).dice("codecinis.pulso.latido.dice").dice("codecinis.pulso.latido.dice2").dice(es.getBoolean("oye") ? "codecinis.pulso.latido.oye" : "codecinis.pulso.latido.nooye"));
        l.add(r("prestados").valor(medios(VistaPulso.prestados())).dice("codecinis.pulso.prestados.dice", medios(es.getInt("aparte")), medios(es.getInt("cuenco")), medios(es.getInt("vraal"))).dice("codecinis.pulso.prestados.dice2"));
        l.add(r("t.gestos").titulo());
        for (Gesto g : Gesto.values()) l.add(r("gesto." + g.id).valor(g.ordinal() == VistaPulso.gesto ? "◆" : "").dibujo((q, x, y, w, a, t) -> gesto(q, x, y, w, a, t, g)).alto(38).dice("codecinis.pulso.gesto." + g.id + ".dice").dice("codecinis.pulso.gesto." + g.id + ".fuera").haz("codecinis.pulso.elige", () -> VistaPulso.pone(g.ordinal())));
        l.add(r("t.cuencos").titulo()); ListTag z = es.getList("tazas", Tag.TAG_COMPOUND); if (z.isEmpty()) l.add(r("cuenco.nada").color(FADED).icono(i(Cosas.CUENCO_ITEM.get())).dice("codecinis.pulso.cuenco.dice"));
        for (Tag x : z) { CompoundTag q = (CompoundTag) x; BlockPos b = BlockPos.of(q.getLong("b")); int e = q.getInt("e"); int[] h = q.getIntArray("h"); l.add(r("cuenco.es." + e).valor(h.length / 5 + "/" + (e + 1)).icono(i(Cosas.CUENCO_ITEM.get())).dice("codecinis.pulso.cuenco.donde", b.getX(), b.getY(), b.getZ()).dice("codecinis.pulso.cuenco.crece." + e, q.getInt("a")));
            for (int k = 0; k + 4 < h.length; k += 5) { int n = h[k]; String c = Taza.Lazo.de(n).id; boolean si = h[k + 4] == 1; l.add(new Renglon(Component.literal("  ").append(Component.translatable("codecinis.pulso.lazo." + c))).valor(Component.translatable(si ? "codecinis.pulso.lazo.si" : "codecinis.pulso.lazo.no")).color(si ? INK : FADED).dice("codecinis.pulso.lazo." + c + ".dice").dice("codecinis.pulso.lazo.toca", h[k + 1], h[k + 2], h[k + 3]).haz("codecinis.pulso.lazo.suelta", () -> VistaPulso.pide("suelta", "cuenco", b.asLong(), "lazo", n))); } }
        l.add(r("t.lazos").titulo()); for (Taza.Lazo c : Taza.Lazo.values()) l.add(r("lazo." + c.id).dice("codecinis.pulso.lazo." + c.id + ".dice").dice("codecinis.pulso.lazo." + c.id + ".como"));
        l.add(r("t.cosas").titulo()); for (var c : List.of(Cosas.CUENCO_ITEM, Cosas.HUSO, Cosas.CARRETE, Cosas.CAMPANILLA, Cosas.VENDA, Cosas.PETO)) l.add(new Renglon(c.get().getDescription()).icono(i(c.get())).dice("codecinis.pulso.cosa." + c.getId().getPath()).dice("codecinis.pulso.receta." + c.getId().getPath()));
        l.add(r("vraal").icono(i(Items.SHEARS)).dice("codecinis.pulso.vraal.que").dice("codecinis.pulso.vraal.dice").haz("codecinis.pulso.vraal.ve", () -> BookScreen.capitulo("cuerpos", "")));
        l.add(r("t.lugares").titulo()); for (int k = 0; k < 4; k++) { boolean si = (lugares >> k & 1) != 0; Renglon q = si ? r("sitio." + SITIO[k]) : tal("· · ·").color(FADED); if (si) { q.dice("codecinis.pulso.sitio." + SITIO[k] + ".es"); if ((notas >> k & 1) != 0) q.dice(Component.translatable("codecinis.pulso.nota." + SITIO[k])); } else q.dice("codecinis.pulso.sitio.falta"); l.add(q); }
        if (lugares != 15) l.add(r("busca").icono(i(Items.STRING)).dice("codecinis.pulso.busca.dice").haz("codecinis.pulso.busca.haz", () -> { VistaPulso.pide("busca"); Minecraft.getInstance().setScreen(null); }));
        l.add(r("t.historia").titulo()); for (int k = 0; k < 4; k++) { final int n = k; boolean si = (lugares >> ABRE[k] & 1) != 0; Renglon q = si ? r("historia." + TROZO[k]).valor((va[k] + 1) + "/" + HOJAS[k]) : tal("· · ·").color(FADED); if (si) q.dice("codecinis.pulso.historia." + TROZO[k] + "." + va[k]).lado(p -> va[n] = Math.floorMod(va[n] + p, HOJAS[n])); else q.dice("codecinis.pulso.historia.falta"); l.add(q); }
        return l;
    }
    /** En corazones, con su medio. */
    private static String medios(int n) { return n / 2 + (n % 2 == 0 ? "" : ",5"); }

    // ------------------------------------------------------------------ dibujos

    private static void libro(GuiGraphics g, int x, int y, int w, int a, float t) {
        g.fill(x, y, x + w, y + a, 0x30402818); g.flush(); var s = g.pose(); s.pushPose(); s.translate(x + w / 2F, y + a - 8, 120); float k = a * .82F; s.scale(k, -k, k); s.mulPose(Axis.XP.rotationDegrees(10)); s.mulPose(Axis.YP.rotationDegrees(24 + Mth.sin(t * .04F) * 10)); Lighting.setupForEntityInInventory(); var b = Minecraft.getInstance().renderBuffers().bufferSource();
        OtrosLibros.dibuja(OtrosLibros.KRAVHUL, Math.max(1, VistaPulso.es.getInt("etapa")), 0, t / 20, s, b, LightTexture.FULL_BRIGHT); b.endBatch(); s.popPose(); Lighting.setupFor3DItems();
    }
    private static void ritmo(GuiGraphics g, int x, int y, int w, int a, float t) { float f = t % 24 / 24, u = Latido.fuerza(t % 24, 24); g.fill(x, y + 4, x + w, y + 5, TINTA); int q = x + (int) (f * (w - 4)); g.fill(q - 1, y + 1, q + 1, y + 5, CLARA); g.fill(q + 1, y + 4, q + 2, y + 8, CLARA); g.fill(x + w - 3, y, x + w - 1, y + 9, u > .3F ? CLARA : 0xFF9A8260); }
    private static void cuadro(GuiGraphics g, float x, float y, int n, int c) { g.fill((int) x - n, (int) y - n, (int) x + n, (int) y + n, c); }
    /** Un hilo de tramos con la onda corriendo, como en el mundo. */
    private static void hebra(GuiGraphics g, float x, float y, float X, float Y, float t) { float o = t % 24 / 12; int n = 8; for (int i = 0; i < n; i++) { float f = i / (float) n, h = (i + 1F) / n; float d = Mth.sin(f * Mth.PI) * 5, e = Mth.sin(h * Mth.PI) * 5; raya(g, Mth.lerp(f, x, X), Mth.lerp(f, y, Y) + d, Mth.lerp(h, x, X), Mth.lerp(h, y, Y) + e, Math.abs(f - o) < .14F ? 2.4F : 1.4F, Math.abs(f - o) < .14F ? CLARA : TINTA); } }
    private static void gesto(GuiGraphics g, int x, int y, int w, int a, float t, Gesto q) {
        g.fill(x, y, x + w, y + a, 0x30402818); float m = x + w / 2F, c = y + a / 2F, l = w * .3F, u = Latido.fuerza(t % 24, 24); int yo = 0xFF6A4A30, otro = 0xFF4E5A48;
        switch (q) {
            case HILO -> { hebra(g, m - l, c, m + l, c, t); cuadro(g, m - l, c, 6, otro); cuadro(g, m + l, c, 6, otro); }
            case NUDO -> { cuadro(g, m, c, 7, otro); int n = 12 - (int) (u * 2); for (int i = 0; i < 4; i++) { boolean v = i % 2 == 0; int s = i < 2 ? -n : n; if (v) g.fill((int) m - n, (int) c + s, (int) m + n + 1, (int) c + s + 2, TINTA); else g.fill((int) m + s, (int) c - n, (int) m + s + 2, (int) c + n + 2, TINTA); } }
            case CORO -> { for (int i = 0; i < 4; i++) { float X = m + (i % 2 == 0 ? -l : l), Y = c + (i < 2 ? -a * .28F : a * .28F); hebra(g, m, c, X, Y, t); cuadro(g, X, Y, 4 + (int) (u * 2), 0xFF5A7A4A); } cuadro(g, m, c, 6, yo); }
            case TRUEQUE -> { float f = (Mth.sin(t * .06F) + 1) / 2; f = f * f * (3 - 2 * f); hebra(g, m - l, c, m + l, c, t); cuadro(g, Mth.lerp(f, m - l, m + l), c - Mth.sin(f * Mth.PI) * a * .25F, 6, yo); cuadro(g, Mth.lerp(f, m + l, m - l), c + Mth.sin(f * Mth.PI) * a * .25F, 6, otro); }
            case ECO -> { for (int i = 0; i < 3; i++) { int n = 6 + (int) ((t * .5F + i * 8) % 24); int al = Math.max(0, 200 - n * 7); int k = al << 24 | GRANA; g.fill((int) m - n, (int) c - n, (int) m + n, (int) c - n + 1, k); g.fill((int) m - n, (int) c + n, (int) m + n, (int) c + n + 1, k); g.fill((int) m - n, (int) c - n, (int) m - n + 1, (int) c + n, k); g.fill((int) m + n, (int) c - n, (int) m + n + 1, (int) c + n, k); } cuadro(g, m, c, 4, CLARA); }
        }
    }
}
