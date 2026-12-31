package com.codecinis.metal.client;

import com.codecinis.CodeCinis;
import com.codecinis.client.*;
import com.codecinis.client.claro.Condicion;
import com.codecinis.client.cuerpos.VistaCuerpos;
import com.codecinis.client.ingeniero.EntradaIngeniero;
import com.codecinis.client.interfaz.ParaNexo;
import com.codecinis.client.mas.Cuaderno;
import com.codecinis.client.mas.Cuaderno.Renglon;
import com.codecinis.client.story.ClientStory;
import com.codecinis.hilo.Hilo;
import com.codecinis.metal.cartas.*;
import com.codecinis.metal.core.*;
import com.codecinis.metal.vivo.*;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import java.util.*;
import java.util.function.BooleanSupplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.*;
import net.minecraftforge.client.event.*;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.*;

/** El metal y el mazo, en el juego de cada uno: los botones, las hojas del libro y lo que se le cuenta a la app. */
public final class ConectaMetal {
    private static final int MANTIENE = 9, CLASE = 44; private static int ataca = -1, usa = -1, abajo = -1, mal; private static boolean antes, rueda, avisado;
    private ConectaMetal() { }

    public static void conecta(IEventBus bus) {
        bus.addListener((EntityRenderersEvent.AddLayers e) -> VistaViva.prepara(e.getEntityModels()));
        bus.addListener((EntityRenderersEvent.RegisterRenderers e) -> { e.registerEntityRenderer(Terminal.DOBLE.get(), VistaAzogue.DibujaDoble::new); e.registerBlockEntityRenderer(Terminal.ES.get(), VistaAzogue.DibujaTerminal::new); });
        bus.addListener((RegisterShadersEvent e) -> { try { e.registerShader(new ShaderInstance(e.getResourceProvider(), ResourceLocation.fromNamespaceAndPath(CodeCinis.ID, "viva"), DefaultVertexFormat.NEW_ENTITY), p -> NubeViva.programa = p); } catch (java.io.IOException x) { com.mojang.logging.LogUtils.getLogger().error("Code Cinis: sin el programa del metal vivo", x); } });
        for (Class<?> c : new Class<?>[] {VistaAzogue.class, VistaCartas.class, VistaViva.class, ConectaMetal.class}) MinecraftForge.EVENT_BUS.register(c);
        VistaCartas.AL_ELEGIR = (c, q) -> { if (clase() == CLASE) Red7.pide(q.equals("cuerpo") ? "cuerpo " + c.especie() : "traje " + c.especie()); else mazo(q, c.especie()); };
        Condicion.registra("metal_puesto", (p, a) -> mia() && cubre(p.getId())); Condicion.registra("metal_guardado", (p, a) -> mia() && !cubre(p.getId())); Condicion.registra("metal_en_mano", (p, a) -> mia() && metal(p.getMainHandItem())); Condicion.registra("con_cartas", (p, a) -> !VistaCartas.TODAS.isEmpty());
        Condicion.registra("se_deja_doblar", (p, a) -> seDeja());
        Cuaderno.suma("metal", ConectaMetal::mia, ConectaMetal::hoja, null); Cuaderno.suma("almacen", () -> true, ConectaMetal::almacen, null); ParaNexo.SUMAN.add(ConectaMetal::paraNexo); ParaNexo.SUMAN.add(com.codecinis.client.claro.ParaApp::pone);
    }
    static int clase() { return ClientStory.archetype(); }
    public static boolean mia() { return clase() == CLASE; }
    public static boolean cubre(int id) { VistaAzogue.Est e = VistaAzogue.de(id); return e != null && e.puesta && e.t >= Enjambre.TARDA; }
    /** El visor del metal ocupa la esquina de abajo a la izquierda. */
    public static boolean visor() { return mia() && puesta(); }
    private static boolean puesta() { VistaAzogue.Est e = VistaAzogue.mio(); return e != null && e.puesta; }
    static void mazo(String hace, String especie) { CompoundTag t = new CompoundTag(); t.putString("hace", hace); t.putString("especie", especie); Hilo.pide("mazo", t); }
    static boolean metal(ItemStack s) { return s.is(Items.IRON_INGOT) || s.is(Items.IRON_NUGGET) || s.is(Items.GOLD_NUGGET) || s.is(Items.COPPER_INGOT) || s.is(Items.GOLD_INGOT) || s.is(Items.NETHERITE_SCRAP) || Enjambre.ENSENA.containsKey(s.getItem()); }

    // ------------------------------------------------------------------ el mazo, para cualquiera

    private static final Map<Integer, String> PILAR = Map.ofEntries(Map.entry(0, "virtud"), Map.entry(1, "corrupcion"), Map.entry(2, "alquimia"), Map.entry(3, "vigilia"), Map.entry(4, "alquimia"), Map.entry(5, "temple"), Map.entry(6, "vigilia"), Map.entry(7, "temple"), Map.entry(8, "sombras"), Map.entry(9, "temple"), Map.entry(11, "naturaleza"), Map.entry(14, "sombras"), Map.entry(15, "virtud"), Map.entry(20, "corrupcion"), Map.entry(22, "virtud"), Map.entry(41, "naturaleza"), Map.entry(43, "alquimia"), Map.entry(44, "vigilia"));
    /** Abre el mazo en el brazo. El mundo sigue: solo se eligen cartas. */
    public static void abreMazo() { VistaCartas.estilo = VistaCartas.PILAR.getOrDefault(PILAR.getOrDefault(clase(), "sombras"), VistaCartas.OSCURO); if (VistaCartas.abierto()) return; VistaCartas.alterna(); if (VistaCartas.abierto()) Minecraft.getInstance().setScreen(new PantallaMazo()); }
    public static void abreTerminal() { PantallaTerminal.abre(null); }

    // ------------------------------------------------------------------ los botones de la clase

    private static boolean libre(LocalPlayer p) { return p != null && mia() && !EntradaIngeniero.libroActivo.getAsBoolean() && !p.isSpectator() && Minecraft.getInstance().screen == null; }
    private static boolean bloque() { HitResult h = Minecraft.getInstance().hitResult; return h != null && h.getType() == HitResult.Type.BLOCK; }
    /** La criatura que se mira, hasta ocho bloques. */
    static LivingEntity mirada(double lejos) { LocalPlayer p = Minecraft.getInstance().player; if (p == null) return null; Vec3 o = p.getEyePosition(), v = p.getLookAngle(); EntityHitResult h = net.minecraft.world.entity.projectile.ProjectileUtil.getEntityHitResult(p, o, o.add(v.scale(lejos)), p.getBoundingBox().expandTowards(v.scale(lejos)).inflate(1), q -> q instanceof LivingEntity && q.isAlive() && !q.isSpectator(), lejos * lejos); return h != null && h.getEntity() instanceof LivingEntity q && p.hasLineOfSight(q) ? q : null; }
    static boolean seDeja() { return clase() == 42 && mirada(8) instanceof Mob q && !(q instanceof com.codecinis.soberano.Corrupto) && !Especie.abre(Mazo.especie(q)).isEmpty() && (q.getMaxHealth() <= 10 || q.getHealth() <= q.getMaxHealth() / 2); }
    /** Con la mascara, el boton de llamar sobre una criatura herida la dobla; otra vez, la guarda. */
    @SubscribeEvent(priority = EventPriority.HIGHEST) public static void alDoblar(InputEvent.InteractionKeyMappingTriggered e) { LocalPlayer p = Minecraft.getInstance().player; if (!e.isUseItem() || p == null || clase() != 42 || mal > 0 && mal < 6 || !com.codecinis.manos.Manos.libre(p) || p.isShiftKeyDown() || EntradaIngeniero.libroActivo.getAsBoolean() || VistaCuerpos.mia() != null || !seDeja()) { if (e.isUseItem() && mal > 0) { e.setCanceled(true); e.setSwingHand(false); } return; } e.setCanceled(true); e.setSwingHand(false); if (mal == 0) mazo("corrompe", ""); mal = 12; }
    @SubscribeEvent(priority = EventPriority.HIGH) public static void alPulsar(InputEvent.InteractionKeyMappingTriggered e) {
        LocalPlayer p = Minecraft.getInstance().player; if (e.isCanceled() || !libre(p)) return; boolean si = cubre(p.getId()), mano = com.codecinis.manos.Manos.libre(p);
        if (e.isAttack()) { if (!si || !mano || ataca < 0 && bloque()) return; e.setCanceled(true); e.setSwingHand(false); if (ataca < 0) { ataca = 0; Red7.pide("hoja"); } return; }
        if (!e.isUseItem()) return; if (si && metal(p.getMainHandItem()) && !bloque()) { e.setCanceled(true); e.setSwingHand(true); if (e.getHand() == InteractionHand()) Red7.pide("come"); return; }
        if (!si || !mano || bloque() || Minecraft.getInstance().hitResult instanceof EntityHitResult h && (h.getEntity() instanceof net.minecraft.world.entity.npc.AbstractVillager || h.getEntity() instanceof net.minecraft.world.entity.vehicle.Boat || h.getEntity() instanceof net.minecraft.world.entity.vehicle.AbstractMinecart)) return; e.setCanceled(true); e.setSwingHand(false); if (usa < 0) { usa = 0; avisado = false; }
    }
    private static net.minecraft.world.InteractionHand InteractionHand() { return net.minecraft.world.InteractionHand.MAIN_HAND; }
    @SubscribeEvent public static void alPasar(TickEvent.ClientTickEvent e) {
        Minecraft m = Minecraft.getInstance(); LocalPlayer p = m.player;
        if (e.phase == TickEvent.Phase.START) {
            // Agachado y cruceta izquierda: el mazo, con cualquier clase menos la que ya usa ese gesto. Se mira antes que la rueda del libro.
            if (p == null || m.screen != null || clase() == 43 || clase() < 0 || EntradaIngeniero.libroActivo.getAsBoolean()) return; boolean baja = BookClient.BOOKMARK_WHEEL.isDown(); if (baja && !rueda && p.isShiftKeyDown() && !VistaCartas.TODAS.isEmpty()) { while (BookClient.BOOKMARK_WHEEL.consumeClick()) { } abreMazo(); } rueda = baja; return;
        }
        if (mal > 0) mal--; if (mal > 0 && m.options.keyUse.isDown()) mal = 6;
        if (ataca >= 0) { if (p == null || !m.options.keyAttack.isDown() || !libre(p)) ataca = -1; else if (++ataca == MANTIENE) Red7.pide(p.isShiftKeyDown() ? "todo" : "brazos"); else if (ataca > MANTIENE && (ataca - MANTIENE) % 13 == 0) Red7.pide("hoja"); }
        if (usa >= 0) { if (p == null || !libre(p)) usa = -1; else if (m.options.keyUse.isDown()) { if (++usa == MANTIENE) { Red7.pide("jaula"); avisado = true; } } else { if (!avisado) Red7.pide("hilos"); usa = -1; } }
    }
    private static RuedaDeGestos.Gesto gesto(String id, ItemLike icono, BooleanSupplier puede, Runnable haz) { return new RuedaDeGestos.Gesto("codecinis.formas.rueda." + id, new ItemStack(icono), 0, puede, haz); }
    private interface ItemLike extends net.minecraft.world.level.ItemLike { }
    /** Cruceta izquierda, con el libro guardado. */
    public static boolean cambia() {
        LocalPlayer p = Minecraft.getInstance().player; if (!mia() || !libre(p)) return false; BooleanSupplier con = () -> cubre(p.getId()); VistaAzogue.Est v = VistaAzogue.mio(); List<RuedaDeGestos.Gesto> l = new ArrayList<>();
        l.add(gesto("mazo", com.codecinis.mas.Registro.MAZO.get()::asItem, () -> !VistaCartas.TODAS.isEmpty(), ConectaMetal::abreMazo)); l.add(gesto(v != null && v.fuera ? "vuelve" : "sale", () -> Items.ARMOR_STAND, con, () -> Red7.pide("traje"))); l.add(gesto("gigante", () -> Items.IRON_BLOCK, con, () -> Red7.pide("gigante"))); l.add(gesto("viste", () -> Items.LEAD, con, () -> Red7.pide("viste")));
        if (v != null && v.cuerpo != null) l.add(gesto("yo", () -> Items.TOTEM_OF_UNDYING, con, () -> Red7.pide("cuerpo no"))); l.add(gesto("filo", () -> Items.IRON_SWORD, con, () -> Red7.pide("aprende_forma"))); l.add(gesto("todo", () -> Items.NETHER_STAR, con, () -> Red7.pide("todo"))); l.add(gesto("terminal", Terminal.PILA_I.get()::asItem, () -> true, ConectaMetal::abreTerminal)); RuedaDeGestos.abre("codecinis.formas.rueda", 0xBEE8FF, l); return true;
    }
    /** Cruceta abajo: un toque, el libro; mantenida, cubrirse o guardarlo. */
    public static boolean cruceta(boolean pulso, boolean sigue) { boolean bajo = pulso || sigue && !antes; antes = sigue; if (abajo < 0) { if (!bajo) return false; if (!sigue) return true; abajo = 0; return false; } if (!sigue) { boolean toque = abajo < MANTIENE; abajo = -1; return toque; } if (++abajo == MANTIENE) Red7.pide(puesta() ? "saca" : "llama"); return false; }

    // ------------------------------------------------------------------ en el libro y en la app

    private static Component c(String k, Object... con) { return Component.translatable("codecinis.formas." + k, con); }
    private static Renglon r(String k, Object... con) { return new Renglon(c(k, con)); }
    private static final String[] USO = {"", "cuerpo", "parte", "invocada"};
    /** El almacen: todas las cartas, de cualquier clase. */
    private static List<Renglon> almacen() {
        List<Renglon> l = new ArrayList<>(); l.add(r("almacen.abre").puede(!VistaCartas.TODAS.isEmpty()).valor(VistaCartas.TODAS.size() + "/" + Especie.todas().size()).dice("codecinis.formas.almacen.dice").dice("codecinis.formas.via." + clase()).haz("codecinis.formas.almacen.abre", () -> { Minecraft.getInstance().setScreen(null); abreMazo(); }));
        for (RedCartas.Una u : VistaCartas.TODAS) { Component n = EntityType.byString(u.especie()).map(EntityType::getDescription).orElse(Component.literal(u.especie())); StringJoiner s = new StringJoiner(", "); for (String x : Especie.abre(u.especie())) { String k = "codecinis.cuerpos." + x, q = "codecinis.formas.parte." + x; s.add(net.minecraft.client.resources.language.I18n.exists(k) ? c("almacen.forma", Component.translatable(k)).getString() : c("almacen.parte", Component.translatable(q)).getString()); } String[] receta = com.codecinis.metal.cartas.Recetas.de(u.especie());
            l.add(new Renglon(n).valor("●".repeat(u.nivel()) + "○".repeat(3 - u.nivel())).color(u.uso() != 0 || u.descansa() > 0 ? Cuaderno.FADED : Cuaderno.INK).dibujo(receta == null ? null : (g, x, y, w, a, t) -> com.codecinis.client.mas.Capitulo.cuerpo(g, x, y, w, a, t, receta)).dice(Component.literal(s.toString())).dice(u.uso() != 0 ? c("almacen.uso." + USO[u.uso()]) : u.descansa() > 0 ? c("cartas.descansa", u.descansa() / 20) : c("almacen.nivel", u.nivel()))); }
        if (VistaCartas.TODAS.isEmpty()) l.add(r("almacen.nada").puede(false).dice("codecinis.formas.almacen.nada.dice")); return l;
    }
    /** La hoja de la clase: que hay, que hace cada boton y las tres ordenes. */
    private static List<Renglon> hoja() {
        VistaAzogue.Est v = VistaAzogue.mio(); List<Renglon> l = new ArrayList<>(); int hay = v == null ? 100 : v.enjambre, tope = v == null ? 100 : v.tope; boolean si = v != null && v.puesta;
        l.add(r("hoja.metal").valor(hay + "/" + tope).dice("codecinis.formas.hoja.metal.dice").haz(si ? "codecinis.formas.hoja.guarda" : "codecinis.formas.hoja.cubre", () -> Red7.pide(si ? "saca" : "llama"))); l.add(r("hoja.terminal").dice("codecinis.formas.hoja.terminal.dice").haz("codecinis.formas.hoja.terminal", ConectaMetal::abreTerminal));
        l.add(r("hoja.hace").titulo()); for (String s : new String[] {"filo", "brazos", "hilos", "jaula", "todo", "ser", "partes", "solo", "gigante", "viste", "come"}) l.add(r("hoja." + s).dice("codecinis.formas.hoja." + s + ".dice"));
        l.add(r("hoja.ordenes").titulo()); if (v != null) for (int i = 0; i < 3; i++) l.add(r("azogue.si." + Orden.id(Orden.Si.values()[v.ordenes[i]])).valor(c("azogue.haz." + Orden.id(Orden.Haz.values()[v.ordenes[i + 3]]))).dice("codecinis.formas.hoja.orden.dice"));
        l.add(r("hoja.palabras").titulo()); for (int i = 1; i < Orden.METALES; i++) { boolean sabe = v != null && (v.metales >> i & 1) != 0; l.add(new Renglon(Component.translatable("codecinis.metal." + new String[] {"azogue", "fulgurio", "resonita", "gravita", "verdacero", "nubarita", "vacuita", "rencorio"}[i])).valor(sabe ? "◆" : "").puede(sabe).dice(c("hoja.ensena", c("azogue.si." + Orden.id(Orden.Si.values()[i + 2])), c("azogue.haz." + Orden.id(Orden.Haz.values()[i + 2])))).dice("codecinis.formas.hoja.o." + i)); }
        return l;
    }
    private static void paraNexo(Map<String, Object> m) {
        StringJoiner s = new StringJoiner(";"); for (RedCartas.Una u : VistaCartas.TODAS) s.add(u.especie() + "|" + u.nivel() + "|" + (u.uso() == 0 ? u.descansa() > 0 ? "descansa" : "libre" : USO[u.uso()]) + "|" + u.descansa() / 20 + "|" + String.join(",", Especie.abre(u.especie()))); m.put("almacen", s.toString()); VistaAzogue.Est v = VistaAzogue.mio(); if (!mia() || v == null) { m.put("metal", ""); return; }
        StringJoiner o = new StringJoiner(","); for (int i = 0; i < 3; i++) o.add(Orden.id(Orden.Si.values()[v.ordenes[i]]) + ">" + Orden.id(Orden.Haz.values()[v.ordenes[i + 3]])); StringJoiner q = new StringJoiner(","); v.cambia.forEach((k, x) -> q.add(k + ":" + x[0])); m.put("metal", v.enjambre + "|" + v.tope + "|" + (v.puesta ? 1 : 0) + "|" + (v.fuera ? 1 : 0) + "|" + String.format("%06X", v.b & 0xFFFFFF) + "|" + v.metales); m.put("metal-ordenes", o.toString()); m.put("metal-cuerpo", (v.cuerpo == null ? "" : v.cuerpo) + "|" + v.receta + "|" + q);
    }
}
