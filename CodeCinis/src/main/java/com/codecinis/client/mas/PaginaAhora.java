package com.codecinis.client.mas;

import static com.codecinis.client.mas.Cuaderno.*;

import com.codecinis.client.*;
import com.codecinis.hilo.Hilo;
import com.codecinis.mas.Guia;
import java.util.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;

/** La primera hoja del libro: una sola cosa que hacer ahora, otras que se pueden hacer, y el paso a paso. Nunca queda vacia. */
final class PaginaAhora {
    private static CompoundTag ya = new CompoundTag(); private static final String T = "codecinis.guia.";
    private PaginaAhora() { }
    static void olvida() { ya = new CompoundTag(); }
    static void suma() {
        Hilo.escucha(Guia.QUE, t -> { ya = t.getCompound("ya"); if (t.contains("nueva") && !com.codecinis.client.aprende.VistaAprende.hay() && com.codecinis.client.claro.Ajustes.pistas()) { Guia.Leccion s = sigue(0); BookLine.say(Component.translatable(s == null ? T + "listo.todo" : T + "listo", Component.translatable(T + t.getString("nueva")), s == null ? "" : Component.translatable(T + s.id()))); } });
        Cuaderno.suma("ahora", () -> true, PaginaAhora::hoja, PaginaAhora::pregunta);
        Cuaderno.suma("lecciones", com.codecinis.client.aprende.VistaAprende::hay, com.codecinis.client.aprende.VistaAprende::pagina, null);
        Cuaderno.suma("guia", () -> true, PaginaAhora::pasos, () -> Hilo.pide(Guia.QUE));
        Cuaderno.suma("hoy", () -> true, PaginaAhora::hoy, null);
    }
    /** Lo que cada sistema sabe se pide al abrir. */
    private static void pregunta() { Hilo.pide(Guia.QUE); PaginaCaminos.pregunta(); Hilo.pide("pueblos"); Hilo.pide("arcano"); if (com.codecinis.client.story.ClientStory.archetype() == 3) { CompoundTag t = new CompoundTag(); t.putString("hace", "ve"); Hilo.pide("guerra", t); } }

    /** La que toca, o la que viene despues de esa. */
    private static Guia.Leccion sigue(int salta) { for (Guia.Leccion l : Guia.TODAS) if (!ya.contains(l.id()) && salta-- == 0) return l; return null; }
    private static Renglon va(Renglon r, String capitulo) { return r.haz(capitulo.equals("@botones") ? T + "ve.botones" : capitulo.equals("@conjuros") ? T + "ve.conjuros" : T + "ve", () -> BookScreen.ve(capitulo)); }
    private static Renglon de(Guia.Leccion l) { return va(renglon(T + l.id()).dice(T + l.id() + ".dice").chico(icono(l.capitulo())), l.capitulo()); }

    private static List<Renglon> hoja() {
        List<Renglon> l = new ArrayList<>(), mas = new ArrayList<>(); Renglon c = PaginaCaminos.ahora(); int n = 0;
        if (c != null) c.chico(icono("caminos")); for (Guia.Leccion x; mas.size() < 3 && (x = sigue(n)) != null; n++) if (c == null || !x.capitulo().equals("caminos")) mas.add(de(x));
        if (c != null) mas.add(0, va(c, "caminos")); Renglon e = Gente.ahora(); if (e != null) mas.add(Math.min(1, mas.size()), va(e.chico(icono("pueblos")), "pueblos")); Renglon a = Capitulos.ahora(); if (a != null) mas.add(va(a.chico(icono("arcano")), "arcano"));
        Renglon p = com.codecinis.client.grimorios.VistaGrimorios.ahora(); if (p != null) mas.add(0, va(p.chico(icono("portadores")), "portadores"));
        Renglon as = com.codecinis.client.grimorios.VistaAsunto.ahora(); if (as != null) mas.add(0, va(as.chico(icono("portadores")), "portadores"));
        Renglon gu = com.codecinis.client.canciller.VistaMando.ahora(); if (gu != null) mas.add(0, va(gu, "canciller"));
        if (mas.isEmpty()) mas.add(va(renglon(T + "libre").dice(T + "libre.dice").chico(icono("mapa")), "mapa"));
        l.add(renglon(T + "sigue").titulo()); l.add(mas.remove(0).color(EMBER)); if (!mas.isEmpty()) { l.add(renglon(T + "tambien").titulo()); l.addAll(mas.subList(0, Math.min(4, mas.size()))); }
        l.add(renglon(T + "libro").titulo()); int van = (int) Guia.TODAS.stream().filter(x -> ya.contains(x.id())).count(), son = Guia.TODAS.size();
        if (com.codecinis.client.aprende.VistaAprende.hay()) l.add(abreme("lecciones")); /* en el mundo del curso: repetir o saltar, como dice la bitacora */
        l.add(abreme("guia").valor(van + "/" + son).barra((g, x, y, w, h, t) -> barra(g, x, y, w, 100 * van / son))); l.add(com.codecinis.client.logros.PaginaLogros.van(abreme("logros"))); l.add(abreme("hoy")); l.add(abreme("novedades")); return l;
    }
    private static Renglon abreme(String c) { return renglon("codecinis.cuaderno." + c).chico(icono(c)).dice("codecinis.cuaderno." + c + ".dice").haz("codecinis.cuaderno.abre", () -> ve(c)); }
    static void barra(GuiGraphics g, int x, int y, int w, int por) { int n = 20, a = Math.max(3, (w - 4) / n); for (int i = 0; i < n; i++) g.fill(x + i * a, y + 1, x + i * a + a - 1, y + 5, i * 100 < por * n ? 0xFFB5480F : 0x509A8260); }

    private static List<Renglon> pasos() {
        List<Renglon> l = new ArrayList<>(); int etapa = -1; Guia.Leccion s = sigue(0);
        for (Guia.Leccion x : Guia.TODAS) { if (x.etapa() != etapa) { etapa = x.etapa(); l.add(renglon(T + "etapa." + etapa).titulo()); } boolean lista = ya.contains(x.id()); l.add(de(x).valor(lista ? "✔" : "").color(lista ? FADED : x == s ? EMBER : INK)); }
        return l;
    }
    private static List<Renglon> hoy() {
        List<Renglon> l = new ArrayList<>(); l.add(renglon("codecinis.today.ember", ClientBook.ember()).titulo()); if (ClientBook.state().debt() > 0) l.add(renglon("codecinis.today.debt", ClientBook.state().debt()).color(EMBER).dice("codecinis.today.debt.dice"));
        l.add(renglon("codecinis.today.said").titulo()); for (String s : ClientVoice.today()) l.add(tal(s)); if (ClientVoice.today().isEmpty()) l.add(renglon(T + "calla").color(FADED).dice("codecinis.book.first_note")); return l;
    }

    // ------------------------------------------------------------------ el dibujo de cada capitulo

    private static final Map<String, ItemStack> ICONO = new HashMap<>();
    static ItemStack icono(String c) {
        if (c.equals("personaje") || c.equals("clases")) { int n = com.codecinis.client.story.ClientStory.archetype(); if (n >= 0) return com.codecinis.manos.Manos.suyo(n); }
        return ICONO.computeIfAbsent(c, k -> { Item i = switch (k) {
            case "guia" -> Items.WRITABLE_BOOK; case "lecciones" -> Items.LECTERN; case "logros" -> Items.ITEM_FRAME; case "hoy" -> Items.CLOCK; case "novedades" -> Items.BELL; case "caminos" -> Items.COMPASS; case "personaje", "clases" -> Items.LEATHER_CHESTPLATE; case "hongos" -> Items.BROWN_MUSHROOM; case "red" -> Items.STRING; case "metal" -> Items.IRON_INGOT; case "rostro" -> Items.CARVED_PUMPKIN;
            case "criaturas" -> Items.BONE; case "mapa" -> Items.FILLED_MAP; case "viajes" -> Items.LODESTONE; case "lugares" -> Items.OAK_SAPLING; case "pueblos" -> Items.EMERALD; case "portadores" -> Items.PLAYER_HEAD; case "cronica" -> Items.FEATHER; case "posta" -> Items.CHEST; case "herreria" -> Items.ANVIL; case "alquimia" -> Items.CAULDRON;
            case "cuerpos" -> Items.SHEARS; case "materia" -> Items.CLAY_BALL; case "cartas", "almacen" -> Items.PAPER; case "mazo" -> Items.ITEM_FRAME; case "arcano" -> Items.SPYGLASS; case "@conjuros" -> Items.BLAZE_POWDER; case "@botones" -> Items.STONE_BUTTON; default -> Items.BOOK; }; return new ItemStack(i); });
    }
}
