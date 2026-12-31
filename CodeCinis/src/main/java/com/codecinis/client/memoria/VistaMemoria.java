package com.codecinis.client.memoria;

import static com.codecinis.client.mas.Cuaderno.*;

import com.codecinis.client.*;
import com.codecinis.client.interfaz.ParaNexo;
import com.codecinis.client.lugares.VistaLugares;
import com.codecinis.client.mas.Cuaderno;
import com.codecinis.core.lugares.Zona;
import com.codecinis.hilo.Hilo;
import com.codecinis.mas.*;
import java.util.*;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.*;
import net.minecraft.sounds.*;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraftforge.client.event.*;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.*;

/** La memoria del mundo: lo que solo existe en el juego de quien juega. La Cronica del Cuaderno, la rueda para hablar y una linea breve. */
public final class VistaMemoria {
    private static final int LARGO = 140; private static final Map<String, Item> ICONO = new HashMap<>(Map.of("pregunta", Items.WRITABLE_BOOK, "trato", Items.POPPY, "ensena", Items.OAK_DOOR, "puerta", Items.IRON_DOOR, "gente", Items.SHIELD, "cuenta", Items.PAPER, "cronica", Items.BOOK, "reten", Items.BELL, "repara", Items.BREAD)); /** Lo que otros suman a la rueda trae su dibujo. */ public static void icono(String k, Item i) { ICONO.put(k, i); }
    private static CompoundTag son = new CompoundTag(); private static Component linea; private static boolean enGlobo; private static int queda, hablo, quien = -1, desdeQuien; private static Component deQuien; private static boolean apretado, ensenado; private static final Map<Integer, Integer> DESDE = new HashMap<>(); public static long nanos, cuadros;
    private VistaMemoria() { }
    public static void conecta(IEventBus bus) { Hilo.escucha("memoria", VistaMemoria::llega); MinecraftForge.EVENT_BUS.register(VistaMemoria.class); ParaNexo.SUMAN.add(VistaMemoria::paraNexo); }
    /** Sus capitulos del Cuaderno. */
    public static void capitulos() { Cuaderno.suma("cronica", () -> true, VistaMemoria::hoja, () -> { pide("ve", 0); pide("leyo", 0); }); }
    private static void pide(String hace, int n) { CompoundTag t = new CompoundTag(); t.putString("hace", hace); t.putInt("n", n); Hilo.pide("memoria", t); }

    private static void llega(CompoundTag t) {
        switch (t.getString("que")) {
            case "son" -> son = t;
            case "dice" -> { if (!hay(t)) { t = new CompoundTag(); t.putString("c", "codecinis.vecino.nada"); } Component c = nota(t); for (Tag x : t.getList("mas", Tag.TAG_COMPOUND)) if (hay((CompoundTag) x)) c = c.copy().append(" ").append(nota((CompoundTag) x)); String de = nombre(t); di(c, 60 + Math.min(150, c.getString().length() * 3 / 2)); deQuien = de.isEmpty() ? null : Component.literal(de); if (t.contains("ser")) quien = t.getInt("ser"); else if (desdeQuien <= 0) quien = -1; enGlobo = quien >= 0; }
            case "recuerda" -> { if (!hay(t)) return; di(Component.translatable("codecinis.cronica.recuerda").withStyle(ChatFormatting.GOLD).append(" ").append(nota(t).copy().withStyle(ChatFormatting.WHITE)), 130); suena(SoundEvents.BOOK_PAGE_TURN, .7F, .9F); }
            case "rueda" -> rueda(t);
            default -> { }
        }
    }
    private static void suena(SoundEvent e, float v, float t) { Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(e, t, v)); }

    // ------------------------------------------------------------------ textos

    /** Lo que empieza con @ es otro texto. */ private static Component dato(String s) { return s.startsWith("@") ? Component.translatable(s.substring(1)) : Component.literal(s); }
    private static boolean hay(CompoundTag n) { return I18n.exists(n.getString("c")); }
    private static Component nota(CompoundTag n) { ListTag a = n.getList("a", Tag.TAG_STRING); Object[] o = new Object[a.size()]; for (int i = 0; i < o.length; i++) o[i] = dato(a.getString(i)); return Component.translatable(n.getString("c"), o); }
    /** «Rosa, la viajera», o solo lo que se sepa. */
    private static String nombre(CompoundTag n) { String q = n.getString("de"), r = n.getString("rol"); String a = q.isEmpty() ? "" : dato(q).getString(); return r.isEmpty() ? a : a.isEmpty() ? Component.translatable("codecinis.vecino.rol." + r).getString() : Component.translatable("codecinis.vecino.esel", a, Component.translatable("codecinis.vecino.rol." + r)).getString(); }
    private static String corta(String s, int n) { return s.length() <= n ? s : s.substring(0, n - 1).stripTrailing() + "…"; }

    // ------------------------------------------------------------------ la Cronica

    private static List<Renglon> hoja() {
        List<Renglon> l = new ArrayList<>(); var p = Minecraft.getInstance().player; ListTag g = son.getList("gente", Tag.TAG_COMPOUND);
        if (!g.isEmpty() && p != null) { l.add(renglon("codecinis.cronica.gente").titulo()); int va = son.getInt("va"), orden = son.getInt("orden"); for (Tag x : g) { CompoundTag q = (CompoundTag) x; boolean esta = q.getBoolean("esta"); double dx = q.getInt("x") - p.getX(), dz = q.getInt("z") - p.getZ(); CompoundTag n = new CompoundTag(); n.putString("de", q.getString("nombre")); n.putString("rol", q.getString("rol")); Renglon r = tal(nombre(n)).valor(esta ? (int) Math.hypot(dx, dz) + " m" : "").color(esta ? INK : FADED); if (esta) r.dice("codecinis.lugares.hacia", VistaLugares.rumbo(dx, dz)); else r.dice("codecinis.cronica.noesta"); r.dice("codecinis.cronica.gente." + q.getString("rol")); if (q.getString("rol").equals("aprendiz") && orden > 0) r.dice("codecinis.cronica.orden." + orden); l.add(r); } l.add(renglon("codecinis.cronica.ahora").color(EMBER).dice("codecinis.cronica.ahora." + (va == 3 ? orden > 0 ? "sigue" : son.getBoolean("mia") ? "pide" : "sigue" : va < 0 ? "espera" : va == 0 ? "pregunta" : "falta"))); }
        int van = 0; ListTag s = son.getList("son", Tag.TAG_COMPOUND); String aqui = son.getString("aqui"); if (!s.isEmpty()) l.add(renglon("codecinis.cronica.paso").titulo());
        for (Tag x : s) { Renglon r = pagina((CompoundTag) x, aqui); if (r != null) { l.add(r); van++; } } if (van == 0) l.add(renglon("codecinis.cronica.nada").dice("codecinis.cronica.nada.dice"));
        int[] z = son.getIntArray("resumen"); if (z.length == 3) l.add(renglon("codecinis.cronica.resumen").color(FADED).dice("codecinis.cronica.resumen.dice", z[0], z[1] + 1, z[2] + 1));
        l.add(renglon("codecinis.cronica.como").titulo()); for (String k : new String[] {"habla", "quien", "fija"}) l.add(renglon("codecinis.cronica.t_" + k).dice("codecinis.cronica.t_" + k + ".dice")); l.add(renglon("codecinis.cronica.avisa").valor(Component.translatable(son.getBoolean("calla") ? "codecinis.lugares.no" : "codecinis.lugares.si")).dice("codecinis.cronica.avisa.dice").haz("codecinis.cuaderno.cambia", () -> pide("calla", 0))); return l;
    }
    /** Lo ultimo que se sabe da el nombre; al lado, lo primero que se creyo y debajo cada correccion, con su dia y quien la conto. */
    private static Renglon pagina(CompoundTag q, String aqui) {
        List<CompoundTag> n = new ArrayList<>(); for (Tag x : q.getList("notas", Tag.TAG_COMPOUND)) if (hay((CompoundTag) x)) n.add((CompoundTag) x); if (n.isEmpty()) return null; int id = q.getInt("n"), desde = Math.min(DESDE.getOrDefault(id, Math.max(1, n.size() - 3)), Math.max(1, n.size() - 1)); boolean fija = q.getBoolean("fijada"); CompoundTag fin = n.get(n.size() - 1);
        Renglon r = tal(corta(nota(fin).getString(), 60)).valor(fija ? "◆" : q.getBoolean("abierta") ? "?" : q.getBoolean("nueva") ? "•" : "").color(q.getBoolean("abierta") ? EMBER : INK);
        r.dice(escrita(n.get(0))); for (int i = Math.max(1, desde); i < n.size(); i++) r.dice(escrita(n.get(i))); String zona = q.getString("zona"); if (zona.equals(aqui)) r.dice(Component.translatable("codecinis.lugares.aqui").withStyle(ChatFormatting.GRAY)); else { Component d = donde(q, zona); if (d != null) r.dice(d); } if (q.getInt("veces") > n.size() + 1) r.dice(Component.translatable("codecinis.cronica.veces", q.getInt("veces")).withStyle(ChatFormatting.GRAY));
        r.haz(fija ? "codecinis.cronica.suelta" : "codecinis.cronica.fija", () -> pide("fija", id)); if (n.size() > 3) r.lado(d -> DESDE.put(id, Math.max(1, Math.min(n.size() - 1, desde + d)))); return r;
    }
    private static Component escrita(CompoundTag n) { String de = nombre(n); var c = Component.literal("").append(Component.translatable("codecinis.cronica.dia", n.getInt("d") + 1).withStyle(ChatFormatting.DARK_RED)).append(" ").append(corta(nota(n).getString(), 280)); return de.isEmpty() ? c : c.append(" ").append(Component.translatable("codecinis.cronica.conto", de).withStyle(ChatFormatting.DARK_GRAY)); }
    private static Component donde(CompoundTag q, String zona) { String[] s = zona.split("\\|"); var m = Minecraft.getInstance(); if (s.length != 3 || m.player == null || m.level == null) return null; var gris = ChatFormatting.GRAY; String lugar = q.getString("lugar"); if (!m.level.dimension().location().toString().equals(s[0])) return lugar.isEmpty() ? null : Component.translatable(lugar).withStyle(gris); double dx = Integer.parseInt(s[1]) * Zona.LADO + 64 - m.player.getX(), dz = Integer.parseInt(s[2]) * Zona.LADO + 64 - m.player.getZ(); return Component.translatable("codecinis.cronica.lejos", (int) Math.hypot(dx, dz), VistaLugares.rumbo(dx, dz)).withStyle(gris); }

    // ------------------------------------------------------------------ hablar

    /** Con eso en la mano, agachado, el boton de usar es conversar. */ public static boolean conversa(Villager v, ItemStack s) { return !ClientBook.isActive() && sirve(v, s); }
    private static boolean sirve(Villager v, ItemStack s) { return v.isAlive() && (!v.isBaby() || com.codecinis.client.aldeas.VistaAldeas.rol(v) != null) && !(Pueblos.esHerrero(v) && Herreria.arma(s)) && !(s.getItem() instanceof SpawnEggItem) && !s.is(Items.NAME_TAG) && !s.is(Items.LEAD) && !s.is(Registro.CARTA.get()) && !s.is(Registro.BREBAJE.get()) && !instrumento(s); }
    /** Con el instrumento de la clase en la mano, el boton es de la clase: curar, cuidar o cambiar de lugar con un aldeano tambien va agachado. */
    private static boolean instrumento(ItemStack s) { if (s.isEmpty()) return false; if (!(s.getItem() instanceof BlockItem) && net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(s.getItem()).getNamespace().equals("codecinis")) return true; var c = com.codecinis.viva.Vivas.clase(com.codecinis.client.story.ClientStory.archetype()); return c != null && !com.codecinis.manos.Manos.libre(s) && c.suArma(s); }
    /** Agachado y con el boton de usar, lo mismo que ya se hace con un herrero. De pie, sigue siendo comerciar. */
    @SubscribeEvent(priority = EventPriority.HIGH) public static void aprieta(InputEvent.InteractionKeyMappingTriggered e) {
        Minecraft m = Minecraft.getInstance(); if (e.isCanceled() || !e.isUseItem() || m.player == null || m.player.isSpectator() || !m.player.isShiftKeyDown() || ClientBook.isActive() || !(m.hitResult instanceof EntityHitResult h) || !(h.getEntity() instanceof Villager v) || !sirve(v, m.player.getMainHandItem())) return; e.setCanceled(true); e.setSwingHand(false); if (apretado || e.getHand() != net.minecraft.world.InteractionHand.MAIN_HAND) return; apretado = true; habla(v.getId());
    }
    public static void habla(int ser) { CompoundTag t = new CompoundTag(); t.putString("hace", "habla"); t.putInt("ser", ser); Hilo.pide("memoria", t); }
    private static void rueda(CompoundTag t) {
        if (Minecraft.getInstance().screen != null) return; hablo = 3; int ser = t.getInt("ser"); quien = ser; desdeQuien = 400; queda = 0; List<RuedaDeGestos.Gesto> l = new ArrayList<>(); for (Tag x : t.getList("hay", Tag.TAG_STRING)) { String k = x.getAsString(); l.add(new RuedaDeGestos.Gesto("codecinis.vecino.r." + k, new ItemStack(ICONO.getOrDefault(k, Items.PAPER)), 0, () -> true, () -> { if (k.equals("cronica")) BookScreen.capitulo("cronica", ""); else { CompoundTag q = new CompoundTag(); q.putString("hace", "di"); q.putInt("ser", ser); q.putString("cual", k); Hilo.pide("memoria", q); } })); }
        CompoundTag n = new CompoundTag(); n.putString("de", t.getString("nombre")); n.putString("rol", t.getString("rol")); Component titulo = Component.literal(nombre(n)).withStyle(ChatFormatting.GOLD).append(Component.literal("  ")).append(Component.translatable("codecinis.vecino.cara." + t.getString("cara")).withStyle(ChatFormatting.WHITE)); RuedaDeGestos.conversa("codecinis.vecino.rueda." + l.size(), 0xD8B070, l, ser, List.of(titulo));
    }
    // ------------------------------------------------------------------ una linea a la vez

    private static void di(Component c, int dura) { deQuien = null; enGlobo = false; String s = c.getString(); linea = s.length() <= LARGO + 40 ? c : Component.literal(corta(s, LARGO)); queda = dura; }
    @SubscribeEvent public static void alDibujar(RenderGuiEvent.Post e) {
        Minecraft m = Minecraft.getInstance(); if (linea == null || queda <= 0 || m.options.hideGui || m.screen != null) return; long de = System.nanoTime(); var g = e.getGuiGraphics(); int al = Math.min(255, queda * 16), w = e.getWindow().getGuiScaledWidth(); if (al < 12) return; if (enGlobo && m.level != null && m.level.getEntity(quien) != null) { com.codecinis.client.claro.Globo.dice(g, m.level.getEntity(quien), deQuien, linea, 0xD8B070, al, w, e.getWindow().getGuiScaledHeight()); nanos += System.nanoTime() - de; cuadros++; return; } var l = m.font.split(linea, 250); int y = e.getWindow().getGuiScaledHeight() - 112 - (l.size() - 1) * 11;
        for (var s : l) { int a = m.font.width(s); g.fill(w / 2 - a / 2 - 5, y - 2, w / 2 + a / 2 + 5, y + 9, al * 6 / 10 << 24 | 0x140E0A); g.drawString(m.font, s, w / 2 - a / 2, y, al << 24 | 0xF6E8C8, true); y += 11; } nanos += System.nanoTime() - de; cuadros++;
    }
    @SubscribeEvent public static void pasa(TickEvent.ClientTickEvent e) {
        Minecraft m = Minecraft.getInstance(); if (e.phase != TickEvent.Phase.END) return; if (apretado && !m.options.keyUse.isDown()) apretado = false; if (queda > 0 && !m.isPaused()) queda--; if (desdeQuien > 0) desdeQuien--;
        // La ayuda sale al mirar a alguien de cerca, hasta que se habla con uno.
        if (ensenado || hablo >= 3 || com.codecinis.client.canciller.VistaCanciller.dice() || m.player == null || m.screen != null || queda > 0 || m.player.tickCount % 20 != 9 || !(m.hitResult instanceof EntityHitResult h) || !(h.getEntity() instanceof Villager v) || v.isBaby() || v.isSleeping() || !sirve(v, m.player.getMainHandItem())) return; ensenado = true; hablo++; di(Component.translatable("codecinis.vecino.ayuda", ArcaneBridge.controllerLive() ? "L2" : m.options.keyUse.getTranslatedKeyMessage()), 110);
    }
    @SubscribeEvent public static void sale(ClientPlayerNetworkEvent.LoggingOut e) { son = new CompoundTag(); linea = deQuien = null; quien = -1; desdeQuien = 0; queda = 0; ensenado = false; DESDE.clear(); }

    /** Para el grimorio digital: hasta doce paginas, {@code dia|fijada|abierta|texto} separadas con punto y coma. Lo mismo que se ve aqui, nada mas. */
    private static void paraNexo(Map<String, Object> m) { StringBuilder s = new StringBuilder(); int n = 0; for (Tag x : son.getList("son", Tag.TAG_COMPOUND)) { CompoundTag q = (CompoundTag) x; ListTag l = q.getList("notas", Tag.TAG_COMPOUND); if (l.isEmpty() || n >= 12) continue; CompoundTag y = l.getCompound(l.size() - 1); if (!hay(y)) continue; n++; s.append(s.length() == 0 ? "" : ";").append(y.getInt("d") + 1).append('|').append(q.getBoolean("fijada") ? 1 : 0).append('|').append(q.getBoolean("abierta") ? 1 : 0).append('|').append(ParaNexo.limpio(corta(nota(y).getString(), LARGO))); } m.put("cronica", s.toString()); }
}
