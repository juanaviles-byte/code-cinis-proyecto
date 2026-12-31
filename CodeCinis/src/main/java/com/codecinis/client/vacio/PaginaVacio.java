package com.codecinis.client.vacio;

import static com.codecinis.client.mas.Cuaderno.*;
import static com.codecinis.client.vacio.VistaVacio.*;

import com.codecinis.client.libros.OtrosLibros;
import com.codecinis.client.mas.Cuaderno;
import com.codecinis.core.vacio.Escena.Reverso;
import com.codecinis.hilo.Hilo;
import com.codecinis.vacio.ConectaVacio;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.*;

/** Los dos capitulos del Cuaderno: las paginas pegadas, que aparecen con la primera, y el del camino, que aparece desde la primera etapa. */
final class PaginaVacio {
    private static final String V = "codecinis.vacio."; private static final int GRIS = 0x6A6258; private static boolean opina; private static long seguro;
    private PaginaVacio() { }
    static void suma() {
        Runnable pide = () -> { opina = false; seguro = 0; Hilo.pide("vacio"); };
        Cuaderno.suma("pegadas", () -> estado.getBoolean("pegada") || estado.getInt("sabe") != 0 || !estado.getList("abiertas", 8).isEmpty() || !estado.getList("saberes", 10).isEmpty() || !estado.getList("cofres", 10).isEmpty(), PaginaVacio::pegadas, pide);
        Cuaderno.suma("vacio", () -> etapa() > 0, PaginaVacio::camino, pide);
    }
    private static Component json(String s) { Component c = Component.Serializer.fromJson(s); return c == null ? Component.empty() : c; }
    private static Component t(String k, Object... con) { return Component.translatable(V + k, con); }

    // ------------------------------------------------------------------ las paginas pegadas

    private static List<Renglon> pegadas() {
        List<Renglon> l = new ArrayList<>(); ListTag a = estado.getList("abiertas", Tag.TAG_STRING); int n = a.size();
        if (estado.getBoolean("pegada")) l.add(renglon(V + "pegada").valor("◆").color(EMBER).dice(V + "pegada.dice").dibujo(PaginaVacio::sellada).haz(V + "abrir", () -> pide("pega")));
        if (n > 0) l.add(renglon(V + "preguntas").titulo().valor(n + "/5"));
        for (int i = 0; i < n; i++) { String k = "vis." + a.getString(i); l.add(renglon(V + k + ".titulo").dice(t(k + ".pregunta")).dice(V + "como_cierra")); }
        if (n > 0) { l.add(renglon(V + "cierra_confia").puede(estado.getBoolean("confia")).dice(V + "cierra_confia.dice").haz(V + "contar", () -> como("confia"))); if (estado.getBoolean("altar")) for (String d : new String[] {"veshune", "quorel", "orvanne"}) l.add(renglon(V + "altar." + d).dice(V + "altar." + d + ".dice").haz(V + "dejar", () -> como(d))); }
        // Lo que hacen las Preguntas: no danan, vuelven mas raro lo que se lee.
        if (n >= 1) l.add(renglon(V + "numeros").valor(t("q.1")).color(GRIS).dice(V + "numeros.dice")); if (estado.getBoolean("acuerdate")) l.add(new Renglon(t("q.2")).color(GRIS).dice(V + "margen.dice")); if (n >= 4) l.add(renglon(V + "sin_firma").color(GRIS).dice(t("q.4")));
        ListTag s = estado.getList("saberes", Tag.TAG_COMPOUND), c = estado.getList("cofres", Tag.TAG_COMPOUND); int sabe = estado.getInt("sabe"); if (s.size() + c.size() > 0 || sabe != 0) l.add(renglon(V + "saberes").titulo());
        for (Tag x : c) { CompoundTag q = (CompoundTag) x; l.add(new Renglon(t("cofre", q.getInt("n"))).puede(q.getBoolean("aqui")).dice(V + (q.getBoolean("aqui") ? "cofre.dice" : "cofre.lejos")).dibujo((g, X, Y, w, h, p) -> hoja(g, X + w / 2 - 26, Y + 6, 52, Math.min(h - 12, 70), q.getBoolean("aqui") ? haciaDonde(q.getInt("x"), q.getInt("z")) : Float.NaN))); }
        for (Tag x : s) { CompoundTag q = (CompoundTag) x; String k = "vis." + q.getString("e"); Renglon r = renglon(V + k + ".titulo").dice(t(k + ".saber")); if (q.getBoolean("sabe")) r.dice(t(k + ".sile")); l.add(r); }
        for (Reverso r : Reverso.values()) if ((sabe >> r.ordinal() & 1) != 0) l.add(renglon("codecinis.page.reverso_" + r.id()).dice(t("rev." + r.id())).dice(V + "rev." + r.id() + ".hace").dice(V + "rev.cuesta", r.brasa).haz(V + "rev.marca", () -> pide("marca", "r", r.ordinal())));
        l.add(renglon(V + "suave").valor(t(estado.getBoolean("suave") ? "si" : "no")).dice(V + "suave.dice").haz("codecinis.cuaderno.cambia", () -> pide("suave"))); return l;
    }
    private static void como(String c) { CompoundTag t = new CompoundTag(); t.putString("hace", "cierra_una"); t.putString("como", c); Hilo.pide("vacio", t); }
    /** Hacia donde queda, visto desde donde mira quien juega: 0 es adelante. */
    static float haciaDonde(int x, int z) { var p = Minecraft.getInstance().player; return p == null ? 0 : (float) (Mth.atan2(z + .5 - p.getZ(), x + .5 - p.getX()) - Math.toRadians(p.getYRot() + 90)); }
    /** Una hoja con el borde mas oscuro de un lado. */
    static void hoja(GuiGraphics g, int x, int y, int w, int h, float a) {
        g.fill(x, y, x + w, y + h, 0xFFD8CCB4); int u = 4; for (int i = 0; i * u < w; i++) for (int j = 0; j * u < h; j++) { int bx = Math.min(i, (w - 1) / u - i), by = Math.min(j, (h - 1) / u - j), b = Math.min(bx, by); if (b > 1) continue; float o = b == 0 ? .16F : .06F; if (!Float.isNaN(a)) { double dx = (i + .5) * u - w / 2.0, dy = (j + .5) * u - h / 2.0, q = Math.cos(Math.atan2(dx, -dy) - a); o += Math.max(0, q - .55) * (b == 0 ? 1.7 : 1.1); } g.fill(x + i * u, y + j * u, Math.min(x + w, x + i * u + u), Math.min(y + h, y + j * u + u), (int) (Math.min(.92F, o) * 255) << 24 | 0x14100C); }
    }
    private static void sellada(GuiGraphics g, int x, int y, int w, int h, float t) { int a = Math.min(h - 14, 72), b = 54, X = x + w / 2 - b / 2; hoja(g, X, y + 4, b, a, Float.NaN); g.fill(X + 6, y + 8, X + b - 2, y + a + 2, 0xFFC8BCA2); g.fill(X + 6, y + 8, X + b - 2, y + 9, 0xFFE8DEC8); g.fill(X + b - 3, y + 8, X + b - 2, y + a + 2, 0xFFA89A80); for (int i = 0; i < 5; i++) g.fill(X + b - 8, y + 14 + i * 11, X + b - 4, y + 18 + i * 11, 0xFF8E8068); }

    // ------------------------------------------------------------------ el camino

    private static void libro(GuiGraphics g, int x, int y, int w, int h, float t) { g.flush(); PoseStack p = g.pose(); p.pushPose(); p.translate(x + w / 2F, y + h - 8, 120); float e = h - 16; p.scale(e, -e, e); p.mulPose(com.mojang.math.Axis.YP.rotationDegrees(-22)); Lighting.setupForEntityInInventory(); OtrosLibros.dibuja(OtrosLibros.FALTA, etapa(), 0, 0, p, g.bufferSource(), 0xF000F0); g.flush(); Lighting.setupFor3DItems(); p.popPose(); }

    private static List<Renglon> camino() {
        List<Renglon> l = new ArrayList<>(); int e = etapa(), fin = estado.getInt("fin"); boolean hecha = estado.getBoolean("hecha"); String yo = Minecraft.getInstance().getUser().getName(); if (estado.getBoolean("sin_letra") && yo.length() > 1) { int i = yo.length() / 2; yo = yo.substring(0, i) + " " + yo.substring(i + 1); }
        l.add(renglon(V + "de").valor(yo).dice(V + "hojas", estado.getInt("hojas")).dice(t("estado." + (fin > 0 ? "fin" : e + (hecha ? "b" : "a")))).dibujo(PaginaVacio::libro));
        if (e == 1 && !hecha) l.add(new Renglon(t("e1.senal")).color(EMBER).dice(V + "linea.dice").haz(V + "leer", () -> pide("linea")));
        if (e == 1 && hecha) l.add(renglon(V + "pagina").color(EMBER).valor("◆").dice(V + "pagina.dice").dibujo(PaginaVacio::sellada).haz(V + "leer", () -> pide("lee")));
        if (estado.contains("encargo")) { Renglon r = renglon(V + "encargo").color(EMBER).dice(json(estado.getString("encargo"))); if (estado.contains("donde")) r.dice(json(estado.getString("donde"))); r.dice(V + "encargo." + estado.getString("encargo_es")); r.haz(V + "negarse", () -> pide("motivo")); if (estado.getString("encargo_es").equals("obra")) r.otra(V + "ya_era", () -> pide("pared")); l.add(r); }
        if (e > 1 || hecha) { l.add(renglon(V + "vela").icono(new ItemStack(ConectaVacio.VELA_COSA.get())).dice(V + "vela.dice").haz(V + "vela.haz", () -> pide("vela"))); l.add(renglon(V + "hueco").valor(t(estado.getBoolean("guardado") ? "en_el_libro" : "contigo")).puede(estado.getBoolean("guardado")).dice(V + "hueco.dice").haz(V + "hueco.haz", () -> pide("hueco"))); }
        if (fin > 0) l.add(renglon(V + "rueda.don" + fin).valor(fin < 3 && estado.getBoolean("uso") ? t("manana") : Component.empty()).dice(V + "don." + fin));
        l.add(renglon(V + "cronica").titulo()); ListTag c = estado.getList("cronica", Tag.TAG_COMPOUND); for (int i = c.size() - 1; i >= 0; i--) { CompoundTag q = c.getCompound(i); Component w = json(q.getString("c")); l.add(new Renglon(t("dia", q.getInt("d") + 1, w)).dice(w.getString().startsWith("[") ? t("espacio") : w)); }
        if (e >= 2) { l.add(renglon(V + "gente").titulo()); for (int i = 1; i <= 3; i++) l.add(renglon(V + "gente." + i + ".quien").dice(t("gente." + i + ".dice"))); }
        if (e >= 3) { l.add(renglon(V + "nueve").titulo()); for (int i = 1; i <= 9; i++) l.add(renglon(V + "nueve." + i + ".quien").dice(t("nueve." + i + ".dice"), t("nueve." + i + ".hace"))); }
        // Donde iria su opinion, el libro deja la frase en blanco. Si se insiste, contesta.
        Renglon o = renglon(V + "opina"); if (opina) o.dice(t("opina.dice")); l.add(o.haz(V + "opina.haz", () -> opina = true));
        boolean ya = System.currentTimeMillis() - seguro < 8000; l.add(renglon(V + "cerrar").color(GRIS).dice(V + (ya ? "cerrar.seguro" : "cerrar.dice")).haz(V + (ya ? "cerrar.si" : "cerrar"), () -> { if (System.currentTimeMillis() - seguro < 8000) { seguro = 0; pide("cierra"); } else seguro = System.currentTimeMillis(); })); return l;
    }
}
