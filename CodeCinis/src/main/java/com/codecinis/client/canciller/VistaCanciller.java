package com.codecinis.client.canciller;

import com.codecinis.client.*;
import com.codecinis.client.interfaz.ParaNexo;
import com.codecinis.client.mas.Cuaderno;
import com.codecinis.core.canciller.Terminos;
import com.codecinis.hilo.Hilo;
import com.codecinis.manos.Manos;
import java.util.*;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.*;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import net.minecraftforge.client.event.*;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** Lo que el Canciller ve: las ruedas para conversar, el trato antes de firmarlo, la lectura de El Ojo y que forma toma lo de su mano. */
public final class VistaCanciller {
    private static final String T = "codecinis.canciller."; private static final int COLOR = 0xCB9B54, /* la segunda pagina de la clase */ SELLO = 807; private static boolean apretado;
    private static final Map<String, Item> ICONO = Map.ofEntries(Map.entry("cuenta", Items.WRITABLE_BOOK), Map.entry("escolta", Items.CHEST), Map.entry("releva", Items.SHIELD), Map.entry("retira", Items.OAK_DOOR), Map.entry("reten", Items.BELL), Map.entry("sumar", Items.IRON_HELMET), Map.entry("otras", Items.POPPY), Map.entry("pacto", Items.BELL), Map.entry("entrega", Items.CHEST), Map.entry("obra_agua", Items.WATER_BUCKET), Map.entry("obra_comida", Items.WHEAT), Map.entry("obra_abrigo", Items.WHITE_WOOL), Map.entry("obra_seguridad", Items.SHIELD), Map.entry("obra_animo", Items.POPPY), Map.entry("provisiones", Items.BARREL), Map.entry("trae", Items.CHEST), Map.entry("vela", Items.LANTERN), Map.entry("ley", Items.LECTERN), Map.entry("nopuedo", Items.FEATHER), Map.entry("bulto", Items.HONEY_BOTTLE), Map.entry("repara", Items.BREAD), Map.entry("deja", Items.FEATHER), Map.entry("reanuda", Items.CLOCK), Map.entry("suelta", Items.PAPER), Map.entry("firma", Items.WRITABLE_BOOK), Map.entry("propone", Items.PAPER), Map.entry("cuaderno", Items.BOOK),
        Map.entry("vigila", Items.TORCH), Map.entry("avisa", Items.SPYGLASS), Map.entry("precio", Items.EMERALD), Map.entry("cubre", Items.SHIELD), Map.entry("paga", Items.EMERALD), Map.entry("cuida", Items.POPPY), Map.entry("mano", Items.WRITABLE_BOOK), Map.entry("cambia", Items.FEATHER), Map.entry("retirar", Items.BARRIER), Map.entry("insiste", Items.GOLDEN_CARROT), Map.entry("deja_asi", Items.BARRIER));
    static CompoundTag son = new CompoundTag(); static CompoundTag leyo = new CompoundTag(); private static List<Component> titulo = List.of(); private static Component linea; private static int queda, ojo, forma, formaHasta; private static Runnable sigue; public static long nanos, cuadros;
    private VistaCanciller() { }

    public static void conecta(IEventBus bus) {
        Hilo.escucha("canciller", VistaCanciller::llega); com.codecinis.client.memoria.VistaMemoria.icono("pacto", Items.BELL); MinecraftForge.EVENT_BUS.register(VistaCanciller.class); ParaNexo.SUMAN.add(VistaCanciller::paraNexo);
        bus.addListener((FMLClientSetupEvent e) -> e.enqueueWork(() -> { Cuaderno.suma("canciller", PaginaCanciller::hay, PaginaCanciller::hoja, () -> { forma = 3; formaHasta = 60; pide(-1, "ve"); }); Cuaderno.suma("posta", PaginaPosta::hay, PaginaPosta::hoja, () -> pide(-1, "ve")); ItemProperties.register(Manos.suyo(3).getItem(), ResourceLocation.fromNamespaceAndPath("codecinis", "forma"), (s, l, q, n) -> q != null && q == Minecraft.getInstance().player ? forma / 10F : 0); ItemProperties.register(Manos.suyo(3).getItem(), ResourceLocation.fromNamespaceAndPath("codecinis", "manera"), (s, l, q, n) -> { if (q == null || q != Minecraft.getInstance().player) return 0; var v = com.codecinis.client.viva.VistaViva.yo(); return v == null || v.clase() != 3 ? 0 : (v.modo() >> 2) / 10F; }); }));
    }
    static void pide(int ser, String hace, Object... con) { CompoundTag t = new CompoundTag(); t.putString("hace", hace); t.putInt("ser", ser); for (int i = 0; i + 1 < con.length; i += 2) if (con[i + 1] instanceof Integer n) t.putInt((String) con[i], n); else if (con[i + 1] instanceof String s) t.putString((String) con[i], s); else t.putBoolean((String) con[i], (Boolean) con[i + 1]); Hilo.pide("canciller", t); }

    private static void llega(CompoundTag t) {
        switch (t.getString("que")) {
            case "son" -> son = t; case "rastro" -> com.codecinis.client.bloques.Huellas.rastro(new net.minecraft.world.phys.Vec3(t.getDouble("x"), t.getDouble("y"), t.getDouble("z")), t.getDouble("dx"), t.getDouble("dz"), t.getBoolean("n")); case "forma" -> { forma = t.getInt("n"); formaHasta = t.getInt("t"); }
            case "dice" -> { ListTag a = t.getList("a", Tag.TAG_STRING); Object[] o = new Object[a.size()]; for (int i = 0; i < o.length; i++) o[i] = dato(a.getString(i)); linea = Component.translatable(t.getString("c"), o); queda = 60 + Math.min(120, linea.getString().length()); }
            case "ojo" -> { ListTag h = t.getList("h", Tag.TAG_COMPOUND); if (h.isEmpty() && !t.getBoolean("cayo")) return; leyo = t; ojo = 150; }
            case "rueda" -> rueda(t); case "trato" -> trato(t); case "pacto" -> { son.put("aldea", t.getCompound("aldea")); sigue = () -> pacto(t.getInt("ser")); } case "insiste" -> { int ser = t.getInt("ser"); String p = t.getString("pide"), d = t.getString("da"); titulo = List.of(tr("insiste.titulo")); abre("insiste", List.of(g("insiste", () -> pide(ser, "propone", "pide", p, "da", d, "insiste", true)), g("deja_asi", () -> { }))); }
            default -> { }
        }
    }
    /** {@code #usa} es el boton de conversar, segun con que se juega. */ static Component dato(String s) { return s.equals("#usa") ? com.codecinis.client.ArcaneBridge.controllerLive() ? Component.literal("L2") : Minecraft.getInstance().options.keyUse.getTranslatedKeyMessage() : s.startsWith("@") ? Component.translatable(s.substring(1)) : Component.literal(s); }
    static MutableComponent tr(String k, Object... o) { return Component.translatable(T + k, o); }
    private static RuedaDeGestos.Gesto g(String k, Runnable r) { return new RuedaDeGestos.Gesto(T + "r." + k, new ItemStack(ICONO.getOrDefault(k, Items.PAPER)), 0, () -> true, r); }
    private static void abre(String k, List<RuedaDeGestos.Gesto> l) { RuedaDeGestos.abre(T + "rueda." + k, COLOR, l); }

    private static void rueda(CompoundTag t) {
        if (Minecraft.getInstance().screen != null) return; int ser = t.getInt("ser"); List<RuedaDeGestos.Gesto> l = new ArrayList<>(); for (Tag x : t.getList("hay", Tag.TAG_STRING)) { String k = x.getAsString(); l.add(g(k, () -> { if (k.equals("cuaderno")) BookScreen.capitulo(PaginaCanciller.hay() ? "canciller" : "posta", ""); else if (k.equals("propone")) sigue = () -> propone(ser); else pide(ser, k); })); }
        String rol = t.getString("rol"); MutableComponent n = Component.literal(t.getString("nombre")).withStyle(ChatFormatting.GOLD); if (!rol.isEmpty()) n.append(", ").append(tr("rol." + rol)); titulo = List.of(n.append(Component.literal("  ")).append(tr("cara." + t.getString("cara")).withStyle(ChatFormatting.WHITE))); abre("" + l.size(), l);
    }
    /** Dos preguntas y nada que escribir: que le pide y que da a cambio. La segunda se abre cuando la primera ya se cerro. */
    private static void propone(int ser) { titulo = List.of(tr("pregunta.pide")); List<RuedaDeGestos.Gesto> l = new ArrayList<>(); for (String p : Terminos.PARTES.get("vecino").pide()) l.add(g(p, () -> sigue = () -> ofrece(ser, p))); abre("pide", l); }
    private static void ofrece(int ser, String p) { titulo = List.of(tr("pregunta.da", tr("pide." + p))); List<RuedaDeGestos.Gesto> l = new ArrayList<>(); for (String d : Terminos.PARTES.get("vecino").da()) l.add(g(d, () -> pide(ser, "propone", "pide", p, "da", d))); abre("da", l); }
    /** Con la aldea entera: de que se ocupan ellos, y que pone el. Lo que ya sobra no se puede pedir. */
    private static void pacto(int ser) { CompoundTag a = son.getCompound("aldea"); int f = a.getInt("falta"); int[] n = a.getIntArray("nivel"); titulo = List.of(tr("pacto.titulo", a.getString("alcalde")), f < 0 ? tr("pacto.bien") : tr("pacto.falta", tr("cosa." + f)).withStyle(ChatFormatting.GOLD)); List<RuedaDeGestos.Gesto> l = new ArrayList<>(); /* primero, lo que mas falta */ List<String> son = new ArrayList<>(Terminos.PARTES.get("pueblo").pide()); if (f >= 0) son.sort(Comparator.comparingInt(p -> Terminos.pide(p).cosa() == f ? 0 : 1)); for (String p : son) { int c = Terminos.pide(p).cosa(); boolean si = c < 0 || c >= n.length || n[c] < 3; l.add(new RuedaDeGestos.Gesto(T + "r." + p, new ItemStack(ICONO.getOrDefault(p, Items.PAPER)), 0, () -> si, () -> sigue = () -> pone(ser, p))); } abre("pacto", l); }
    private static void pone(int ser, String p) { CompoundTag a = son.getCompound("aldea"); titulo = List.of(tr("pregunta.da", tr("pide." + p)), tr("pacto.trae", tr("cosa." + peor(a)))); List<RuedaDeGestos.Gesto> l = new ArrayList<>(); for (String d : Terminos.PARTES.get("pueblo").da()) l.add(g(d, () -> pide(ser, "propone", "pide", p, "da", d))); abre("pone", l); }
    private static int peor(CompoundTag a) { int f = a.getInt("falta"); if (f >= 0) return f; int[] n = a.getIntArray("nivel"); int m = 0; for (int i = 1; i < n.length; i++) if (n[i] < n[m]) m = i; return m; }
    /** Lo que pone el portador, dicho entero. */
    static MutableComponent tuyo(CompoundTag t) { return t.getInt("trae") >= 0 && t.getString("da").equals("trae") ? tr("da.trae", tr("cosa." + t.getInt("trae")), tr("sirve." + t.getInt("trae"))) : tr("da." + t.getString("da")); }
    /** El trato completo a la vista antes de decir que si. */
    private static void trato(CompoundTag t) {
        sigue = () -> { int ser = t.getInt("ser"), rev = t.getInt("rev"); forma = 2; formaHasta = 200; String da = t.getString("da"); titulo = new ArrayList<>(List.of(tr("trato.el", t.getString("nombre"), tr("pide." + t.getString("pide"))), tr("trato.tu", tuyo(t)), tr("trato.plazo", tr(t.getInt("faltan") == 0 ? "plazo.hoy" : t.getInt("faltan") == 1 ? "plazo.manana" : "plazo.dias", t.getInt("faltan"))), tr("trato.sale." + (da.equals("paga") ? "paga" : da.equals("nada") ? "nada" : "otro")), (t.getBoolean("suya") ? tr("trato.sello") : tr("trato.mano")).withStyle(ChatFormatting.GOLD))); if (t.getInt("prenda") > 0) titulo.add(titulo.size() - 1, tr("trato.prenda", t.getInt("prenda")));
            abre("trato", List.of(g("mano", () -> pide(ser, "firma", "rev", rev)), g("cambia", () -> { if (t.getString("parte").equals("pueblo")) pide(ser, "pacto"); else if (!t.getString("parte").equals("vecino")) pide(ser, "anula"); else sigue = () -> propone(ser); }), g("retirar", () -> pide(ser, "anula")))); };
    }

    /** Con el libro activo, mirar a alguien y usar es comerciar, como siempre. Solo si el par abierto empieza por el sello, se lo lanza. */
    @SubscribeEvent(priority = EventPriority.HIGHEST) public static void aprieta(InputEvent.InteractionKeyMappingTriggered e) {
        Minecraft m = Minecraft.getInstance(); if (e.isCanceled() || !e.isUseItem() || !sella() || m.player == null || m.player.isSpectator() || !(m.hitResult instanceof net.minecraft.world.phys.EntityHitResult h) || !(h.getEntity() instanceof net.minecraft.world.entity.npc.Villager)) return; e.setCanceled(true); e.setSwingHand(false); if (apretado || e.getHand() != net.minecraft.world.InteractionHand.MAIN_HAND) return; apretado = true; /* primero la mirada de este instante: el servidor conoce la del tick anterior */ m.player.connection.send(new net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.PosRot(m.player.getX(), m.player.getY(), m.player.getZ(), m.player.getYRot(), m.player.getXRot(), m.player.onGround())); com.codecinis.net.BookNetwork.ask(com.codecinis.net.BookNetwork.Act.CAST, 0);
    }

    /** Hay algo dicho en pantalla. */ public static boolean dice() { return queda > 0; }
    /** Con el Sello en la mano, agachado, el boton de usar tambien es conversar. */
    public static boolean conversa(ItemStack s) { var c = com.codecinis.viva.Vivas.clase(3); return com.codecinis.client.story.ClientStory.archetype() == 3 && c != null && !s.isEmpty() && c.suArma(s); }
    /** Alguien acepto y falta sellarlo. */ public static boolean porSellar() { for (Tag x : son.getList("acuerdos", Tag.TAG_COMPOUND)) if (((CompoundTag) x).getString("estado").equals("aceptado")) return true; return false; }
    /** Con el libro activo y el sello primero, usar mirando a alguien es sellar. */
    public static boolean sella() { return ClientBook.isActive() && com.codecinis.client.story.ClientStory.archetype() == 3 && ClientBook.state().bookmark(ClientBook.state().openPair(), false) == SELLO; }

    // ------------------------------------------------------------------ en pantalla, y solo por un rato

    @SubscribeEvent public static void alVerRueda(ScreenEvent.Render.Post e) { if (titulo.isEmpty() || !(e.getScreen() instanceof RuedaDeGestos)) return; GuiGraphics g = e.getGuiGraphics(); Font f = Minecraft.getInstance().font; int y = 6, x = e.getScreen().width / 2; g.pose().pushPose(); g.pose().translate(0, 0, 200); for (Component c : titulo) for (var s : f.split(c, Math.min(360, e.getScreen().width - 20))) { int w = f.width(s); g.fill(x - w / 2 - 6, y - 2, x + w / 2 + 6, y + 9, 0xE0101A1E); g.fill(x - w / 2 - 6, y - 2, x - w / 2 - 5, y + 9, 0xFF000000 | COLOR); g.drawString(f, s, x - w / 2, y, 0xFFF2E4C4, false); y += 11; } g.pose().popPose(); }
    @SubscribeEvent public static void alCerrar(ScreenEvent.Closing e) { if (e.getScreen() instanceof RuedaDeGestos) titulo = List.of(); }
    @SubscribeEvent public static void pasa(TickEvent.ClientTickEvent e) { Minecraft m = Minecraft.getInstance(); if (e.phase != TickEvent.Phase.END || m.player == null) return; if (apretado && !m.options.keyUse.isDown()) apretado = false; if (sigue != null && m.screen == null) { Runnable r = sigue; sigue = null; r.run(); } if (m.isPaused()) return; if (queda > 0 && m.screen == null) queda--; if (ojo > 0) ojo--; if (formaHasta > 0 && --formaHasta == 0) forma = 0; }
    @SubscribeEvent public static void sale(ClientPlayerNetworkEvent.LoggingOut e) { son = new CompoundTag(); leyo = new CompoundTag(); linea = null; queda = ojo = forma = formaHasta = 0; titulo = List.of(); sigue = null; PaginaCanciller.olvida(); }

    /** Una hipotesis: que podria ser, por que se cree y que la desmiente. */
    static List<Component> dice(CompoundTag h) { String k = "ojo." + h.getString("q"); Component r = tr("rumbo." + h.getInt("g")); return List.of(tr(k, r).append(" ").append(tr(h.getBoolean("f") ? "ojo.claro" : "ojo.dudoso").withStyle(ChatFormatting.GRAY)), tr(k + ".porque", h.getInt("n"), r), tr(k + ".cae")); }
    @SubscribeEvent public static void alDibujar(RenderGuiEvent.Post e) {
        Minecraft m = Minecraft.getInstance(); if (m.options.hideGui || m.screen != null || m.player == null || queda <= 0 && ojo <= 0) return; long de = System.nanoTime(); GuiGraphics g = e.getGuiGraphics(); Font f = m.font; int w = e.getWindow().getGuiScaledWidth(), h = e.getWindow().getGuiScaledHeight();
        if (queda > 0 && linea != null) { int al = Math.min(255, queda * 16); if (al >= 12) { var l = f.split(linea, 260); int y = h / 2 + 26; for (var s : l) { int a = f.width(s); g.fill(w / 2 - a / 2 - 5, y - 2, w / 2 + a / 2 + 5, y + 9, al * 7 / 10 << 24 | 0x101A1E); g.drawString(f, s, w / 2 - a / 2, y, al << 24 | 0xF2E4C4, false); y += 11; } } }
        // La lectura va a la izquierda, lejos de la mira y de los corazones.
        if (ojo > 0) { int al = Math.min(255, ojo * 14); if (al >= 12) { int y = h / 4, an = Math.min(190, w / 3); ListTag l = leyo.getList("h", Tag.TAG_COMPOUND); if (leyo.getBoolean("cayo")) y = caja(g, f, List.of(tr("ojo.cayo")), 6, y, an, al, 0xB8B0A0); for (int i = 0; i < l.size(); i++) y = caja(g, f, dice(l.getCompound(i)), 6, y, an, al, 0xFFFFFF); } } nanos += System.nanoTime() - de; cuadros++;
    }
    private static int caja(GuiGraphics g, Font f, List<Component> c, int x, int y, int an, int al, int color) { List<net.minecraft.util.FormattedCharSequence> l = new ArrayList<>(); int primera = 0; for (int i = 0; i < c.size(); i++) { l.addAll(f.split(c.get(i), an)); if (i == 0) primera = l.size(); } int alto = l.size() * 10 + 4; g.fill(x, y, x + an + 8, y + alto, al * 7 / 10 << 24 | 0x101A1E); g.fill(x, y, x + 1, y + alto, al << 24 | COLOR); for (int i = 0; i < l.size(); i++) g.drawString(f, l.get(i), x + 5, y + 3 + i * 10, al << 24 | (i < primera ? color : 0xC8BCA0), false); return y + alto + 3; }

    /** Para el grimorio digital: sus tratos, {@code nombre|pide|da|estado|faltan}, y el respaldo de donde esta. Lo mismo que se ve aqui. */
    private static void paraNexo(Map<String, Object> m) { if (!PaginaCanciller.hay()) { m.put("acuerdos", ""); m.put("respaldo", ""); return; } StringBuilder s = new StringBuilder(); for (Tag x : son.getList("acuerdos", Tag.TAG_COMPOUND)) { CompoundTag a = (CompoundTag) x; s.append(s.length() == 0 ? "" : ";").append(ParaNexo.limpio(a.getString("nombre"))).append('|').append(a.getString("pide")).append('|').append(a.getString("da")).append('|').append(a.getString("estado")).append('|').append(a.getInt("faltan")); } m.put("acuerdos", s.toString()); m.put("respaldo", son.getBoolean("aqui") ? "" + son.getInt("grado") : ""); }
    /** Para probar. */ public static String estado() { return "linea " + (queda > 0 && linea != null ? linea.getString() : "-") + " titulo " + titulo.stream().map(Component::getString).toList() + " ojo " + (ojo > 0 ? leyo : "-") + " forma " + forma + " son " + son; }
}
