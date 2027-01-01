package com.codecinis.client.mas;

import static com.codecinis.client.mas.Cuaderno.*;

import com.codecinis.camino.Caminos;
import com.codecinis.hilo.Hilo;
import com.google.gson.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.*;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.*;

/** La guia del libro: que hacer ahora, como llegar a cada clase y como subir la que se tiene. */
final class PaginaCaminos {
    private static final class Guia { int clase; String nota, vive, acto, otra, a, b; }
    private static final Map<Integer, Guia> GUIA = new TreeMap<>();
    static {
        try (Reader r = new InputStreamReader(PaginaCaminos.class.getResourceAsStream("/data/codecinis/caminos_guia.json"), StandardCharsets.UTF_8)) { JsonObject j = JsonParser.parseReader(r).getAsJsonObject(); for (String k : j.keySet()) { Guia g = new Gson().fromJson(j.get(k), Guia.class); GUIA.put(g.clase, g); } }
        catch (IOException | RuntimeException e) { org.slf4j.LoggerFactory.getLogger("Code Cinis").error("Code Cinis: la guia de caminos no se pudo leer", e); }
    }
    private static CompoundTag t = new CompoundTag();
    private PaginaCaminos() { }
    static void olvida() { t = new CompoundTag(); }
    static void suma() { Hilo.escucha(Caminos.QUE, x -> t = x); Cuaderno.suma("caminos", () -> true, PaginaCaminos::hoja, () -> pide("mira", -1)); }
    private static void pide(String hace, int n) { CompoundTag x = new CompoundTag(); x.putString("hace", hace); x.putInt("n", n); Hilo.pide(Caminos.QUE, x); }
    static void pregunta() { pide("mira", -1); }
    /** Lo que toca de su camino, en un renglon: la mision, la oferta de hoy o lo mas cerca de subir. Nulo si no hay nada propio que decir. */
    static Renglon ahora() {
        if (!t.contains("clase")) return null; int[] o = t.getIntArray("ofrece");
        if (t.contains("hoja") || t.contains("va") && t.getInt("clase") < 0) { List<Renglon> l = new ArrayList<>(); mision(l); for (Renglon r : l) if (!r.titulo && r.puede && r.color == EMBER) return r; return null; }
        if (t.getInt("clase") < 0) return o.length == 0 ? null : renglon("codecinis.guia.ofrece").valor("◆").dice("codecinis.guia.ofrece.dice");
        ListTag f = t.getList("falta", Tag.TAG_COMPOUND); CompoundTag c = null; float k = -1; for (Tag x : f) { CompoundTag q = (CompoundTag) x; float v = q.getInt("van") / (float) Math.max(1, q.getInt("de")); if (v < 1 && v > k) { k = v; c = q; } } if (c == null) return null;
        List<Renglon> l = new ArrayList<>(); sube(l); String va = c.getInt("van") + "/" + c.getInt("de"); for (Renglon r : l) if (r.valor.getString().equals(va)) return r.dice("codecinis.guia.sube", Component.translatable("codecinis.rangos." + Math.min(4, t.getInt("rango") + 1))); return null;
    }
    private static Component nombre(int n) { return Caminos.Vista.nombre(n); }

    private static List<Renglon> hoja() {
        List<Renglon> l = new ArrayList<>(); if (!t.contains("clase")) return l; if (t.contains("hoja")) mision(l); else hallados(l); if (t.getInt("clase") >= 0) { sube(l); return l; }
        if (t.contains("hoja")) return l; if (t.contains("va")) { mision(l); return l; }
        int[] o = t.getIntArray("ofrece"); int dia = t.getInt("dia");
        if (o.length > 0) {
            l.add(renglon("codecinis.caminos.tres").titulo());
            for (int i = 0; i < o.length; i++) { int n = o[i]; Renglon r = new Renglon(nombre(n)).color(EMBER).valor("◆").icono(com.codecinis.manos.Manos.suyo(n)); if (i == 0) r.dice(Component.literal(t.getString("voz"))); if (i == 2) r.dice(Component.literal(t.getString("contra"))); r.dice(Component.literal("«" + t.getCompound("dice").getString(String.valueOf(n)) + "»")); Guia g = GUIA.get(n); if (g != null) r.dice(Component.literal("1. " + g.vive)); l.add(r.haz("codecinis.caminos.toma", () -> pide("toma", n)).otra("codecinis.caminos.no", () -> pide("no", n))); }
        } else l.add(renglon("codecinis.caminos.empieza").color(EMBER).dice("codecinis.caminos.empieza.dice").dice(dia < 3 ? "codecinis.caminos.empieza.dias" : "codecinis.caminos.empieza.sigue"));
        l.add(renglon("codecinis.caminos.rastros").titulo()); int sigo = t.getInt("rastro"); CompoundTag v = t.getCompound("vale");
        List<Guia> g = new ArrayList<>(GUIA.values()); g.removeIf(x -> !com.codecinis.core.Activas.es(x.clase) || !com.codecinis.core.Edicion.ofrece(x.clase)); g.sort(Comparator.<Guia>comparingInt(x -> x.clase == sigo ? -1000 : -v.getInt(String.valueOf(x.clase))).thenComparing(x -> nombre(x.clase).getString()));
        for (Guia x : g) { int k = v.getInt(String.valueOf(x.clase)); l.add(new Renglon(nombre(x.clase)).color(x.clase == sigo ? EMBER : INK).valor((x.clase == sigo ? "◆ " : "") + k + " %").icono(com.codecinis.manos.Manos.suyo(x.clase)).barra((q, a, b, w, h, u) -> barra(q, a, b, w, k)).dice(Component.literal(x.nota)).dice("codecinis.caminos.luego").haz(x.clase == sigo ? "codecinis.caminos.rastro.deja" : "codecinis.caminos.rastro", () -> pide("rastro", x.clase))); }
        return l;
    }
    private static void barra(GuiGraphics g, int x, int y, int w, int por) { int n = 20, a = Math.max(3, (w - 4) / n); for (int i = 0; i < n; i++) g.fill(x + i * a, y + 1, x + i * a + a - 1, y + 5, i * 100 < por * n ? 0xFFB5480F : 0x509A8260); }

    /** El camino tomado: que toca ahora, con sus cuentas, y lo que viene. */
    private static void mision(List<Renglon> l) {
        int n = t.getInt("va"), paso = t.getInt("paso"), veces = t.getInt("veces"), de = t.getInt("pide"); CompoundTag o = t.getCompound("hoja"); Guia g = GUIA.get(n); if (!o.isEmpty()) { g = new Guia(); g.acto = o.getString("acto"); g.otra = o.getString("otra"); } if (g == null) return; String va = veces + "/" + de; l.add((o.isEmpty() ? new Renglon(nombre(n)) : renglon("codecinis.caminos.sinnombre")).titulo());
        if (!o.isEmpty()) l.add(new Renglon(Component.literal(o.getString("senal"))).color(FADED).dice(o.getString("dice").isEmpty() ? Component.translatable("codecinis.caminos.hallado.dice") : Component.literal("«" + o.getString("dice") + "»"))); else l.add(renglon("codecinis.caminos.uno").valor(paso > 0 ? "✔" : va).color(paso == 0 ? EMBER : FADED).puede(paso == 0).barra((q, a, b, w, h, u) -> barra(q, a, b, w, paso > 0 ? 100 : 100 * veces / Math.max(1, de))).dice(Component.literal(g.vive)));
        Renglon m = renglon("codecinis.caminos.dos").valor(paso > 1 ? "✔" : "").color(paso == 1 ? EMBER : FADED).puede(paso == 1).icono(cosa("codecinis:pedestal_de_resonancia")).dice(paso == 1 ? "codecinis.caminos.dos.dice" : paso < 1 ? "codecinis.caminos.dos.antes" : "codecinis.caminos.dos.listo"); l.add(m);
        if (paso == 1) { ListTag z = t.getList("gesto", Tag.TAG_COMPOUND); for (int i = 0; i < z.size(); i++) { CompoundTag x = z.getCompound(i); String que = x.getString("que"); boolean ya = i < t.getInt("en"), este = i == Math.max(0, t.getInt("en")); l.add(tal("  " + (i + 1) + ". " + (x.getString("dice").isEmpty() ? "…" : x.getString("dice"))).valor(ya ? "✔" : "").color(este ? EMBER : ya ? FADED : INK).icono(cosa(que)).dice(Component.translatable("codecinis.caminos.g." + (x.getString("h").isEmpty() || x.getString("h").equals("QUIETO") ? x.getString("g") : x.getString("h")).toLowerCase(Locale.ROOT), x.getString("dice").isEmpty() ? "…" : x.getString("dice"), x.getInt("n"))).dice(lleva(que))); } }
        l.add(renglon("codecinis.caminos.tresy").valor(paso == 2 ? va : "").color(paso == 2 ? EMBER : FADED).puede(paso == 2).dice(Component.literal(g.acto)).dice("codecinis.caminos.otra", g.otra));
        l.add(renglon("codecinis.caminos.deja").dice("codecinis.caminos.deja.dice").otra("codecinis.caminos.deja", () -> pide("deja", -1)));
    }
    /** Los que encontró y todavía no sigue. No se dice adónde llevan. */
    private static void hallados(List<Renglon> l) { ListTag h = t.getList("hallados", Tag.TAG_COMPOUND); if (h.isEmpty()) return; l.add(renglon("codecinis.caminos.hallados").titulo()); for (int i = 0; i < h.size(); i++) { CompoundTag x = h.getCompound(i); int n = x.getInt("n"); l.add(new Renglon(Component.literal(x.getString("senal"))).color(EMBER).dice("codecinis.caminos.hallado.dice").dice(t.getInt("clase") >= 0 ? "codecinis.caminos.hallado.clase" : "codecinis.caminos.hallado.sin").haz("codecinis.caminos.hallado", () -> pide("sigue", n))); } }
    private static ItemStack cosa(String que) {
        if (que.isEmpty()) return ItemStack.EMPTY; if (!que.startsWith("#")) return new ItemStack(BuiltInRegistries.ITEM.get(new ResourceLocation(que)));
        var q = BuiltInRegistries.ITEM.getTag(TagKey.create(Registries.ITEM, new ResourceLocation(que.substring(1)))); if (q.isEmpty() || q.get().size() == 0) return ItemStack.EMPTY; return new ItemStack(q.get().get((int) (net.minecraft.Util.getMillis() / 1200 % q.get().size())));
    }
    private static Component lleva(String que) { ItemStack s = cosa(que); return que.equals("#codecinis:pieza_propia") ? Component.translatable("codecinis.caminos.propia") : que.equals("#codecinis:roto") ? Component.translatable("codecinis.caminos.roto") : s.isEmpty() ? Component.empty() : Component.translatable(que.startsWith("#") ? "codecinis.caminos.sirve" : "codecinis.caminos.pide", s.getHoverName()); }

    /** Con clase: el proximo rango y lo que falta, contado. */
    private static void sube(List<Renglon> l) {
        int n = t.getInt("clase"), r = t.getInt("rango"); Guia g = GUIA.get(n); ListTag f = t.getList("falta", Tag.TAG_COMPOUND);
        l.add(renglon("codecinis.caminos.rango").valor(Component.translatable("codecinis.rangos." + r)).color(EMBER).icono(com.codecinis.manos.Manos.suyo(n)).dice(f.isEmpty() ? "codecinis.caminos.tope" : "codecinis.caminos.rango.dice", Component.translatable("codecinis.rangos." + Math.min(4, r + 1))));
        if (!f.isEmpty()) l.add(renglon("codecinis.caminos.falta").titulo());
        for (Tag x : f) { CompoundTag c = (CompoundTag) x; String h = c.getString("h"); int van = c.getInt("van"), de = c.getInt("de"); String suyo = g == null ? "" : h.equals("PROPIO_A") ? g.a : h.equals("PROPIO_B") ? g.b : ""; Component k = suyo.isEmpty() ? Component.translatable("codecinis.hecho." + h.toLowerCase(Locale.ROOT)) : Component.literal(suyo); l.add(new Renglon(k).valor(van + "/" + de).color(van >= de ? FADED : INK).barra((q, a, b, w, z, u) -> barra(q, a, b, w, 100 * van / Math.max(1, de))).dice(h.startsWith("PROPIO") ? "codecinis.hecho.propio.dice" : "codecinis.hecho." + h.toLowerCase(Locale.ROOT) + ".dice")); }
        l.add(renglon("codecinis.caminos.oficio").dice("codecinis.caminos.oficio.dice"));
    }
}
