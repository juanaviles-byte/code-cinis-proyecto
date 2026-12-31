package com.codecinis.client.vacio;

import com.codecinis.client.*;
import com.codecinis.client.cuerpos.Grano;
import com.codecinis.client.interfaz.ParaNexo;
import com.codecinis.client.libros.OtrosLibros;
import com.codecinis.core.vacio.Escena.Reverso;
import com.codecinis.hilo.Hilo;
import com.codecinis.vacio.*;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.*;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.*;

/** El que Queda y las Vislumbres: lo que solo existe en el juego de quien juega. Guarda lo que conto el servidor y nada mas. */
public final class VistaVacio {
    static CompoundTag estado = new CompoundTag(); static int quietud; private static final int[] dura = new int[8]; private static int acecha = -1; private static boolean llevaba; private static final Deque<Component> NARRA = new ArrayDeque<>(); private static int calla;
    private VistaVacio() { }

    public static void conecta(IEventBus bus) {
        Hilo.escucha("vacio", VistaVacio::llega); MinecraftForge.EVENT_BUS.register(VistaVacio.class);
        bus.addListener((EntityRenderersEvent.RegisterRenderers e) -> e.registerBlockEntityRenderer(ConectaVacio.LLAMA.get(), c -> new DibujoVela()));
        bus.addListener((RegisterGuiOverlaysEvent e) -> e.registerAbove(VanillaGuiOverlay.HOTBAR.id(), "quietud", (gui, g, parcial, w, h) -> BarraQuietud.dibuja(g, w, h)));
        ParaNexo.SUMAN.add(m -> m.put("pegada", estado.getBoolean("pegada")));
    }
    /** Sus capitulos del Cuaderno. */
    public static void capitulos() { PaginaVacio.suma(); }

    /** Para medir: lo que cuesta la vela por cuadro. */
    public static String gasto() { String s = "vela " + DibujoVela.nanos / 1e6 / Math.max(1, DibujoVela.cuadros) + " ms, " + DibujoVela.caras + " caras, " + DibujoVela.cuadros + " cuadros"; DibujoVela.nanos = 0; DibujoVela.cuadros = 0; return s; }
    static int etapa() { return estado.getBoolean("cerrado") ? 0 : estado.getInt("etapa"); }
    /** Quien termino callando: el libro le habla distinto. */
    public static boolean callado() { return estado.getInt("fin") == 3 && !estado.getBoolean("cerrado"); }
    static void pide(String hace) { CompoundTag t = new CompoundTag(); t.putString("hace", hace); Hilo.pide("vacio", t); }
    static void pide(String hace, String k, int n) { CompoundTag t = new CompoundTag(); t.putString("hace", hace); t.putInt(k, n); Hilo.pide("vacio", t); }

    private static void llega(CompoundTag t) {
        Minecraft m = Minecraft.getInstance(); switch (t.getString("que")) {
            case "estado" -> { estado = t; quietud = t.getInt("quietud"); }
            case "quietud" -> quietud = t.getInt("n");
            case "dice" -> { Component c = Component.Serializer.fromJson(t.getString("c")); if (c != null) BookLine.say(c); }
            case "narra" -> { for (Tag x : t.getList("l", Tag.TAG_STRING)) NARRA.add(Component.Serializer.fromJson(x.getAsString())); }
            case "muestra" -> { if (m.screen instanceof PantallaVacio p) p.llega(t); else m.setScreen(new PantallaVacio(t)); }
            case "cierra" -> { if (m.screen instanceof PantallaVacio p) p.cierra(); }
            case "rueda" -> rueda();
            case "rayo" -> acecha = t.getInt("ser");
            case "reverso" -> { Reverso r = Reverso.valueOf(t.getString("r").toUpperCase(Locale.ROOT)); Entity e = m.level == null ? null : m.level.getEntity(t.getInt("ser")); if (e == m.player) dura[r.ordinal()] = t.getInt("dura"); if (e != null) sale(e, r); }
            default -> { } }
    }

    // ------------------------------------------------------------------ la rueda de este libro

    private static final Item[] ICONO = {Items.LANTERN, Items.PACKED_ICE, Items.GLOWSTONE_DUST, Items.GRAY_WOOL, Items.WATER_BUCKET, Items.STONE, Items.LIGHTNING_ROD, Items.HANGING_ROOTS};
    private static void rueda() {
        List<RuedaDeGestos.Gesto> l = new ArrayList<>(); int sabe = estado.getInt("sabe"); for (Reverso r : Reverso.values()) if ((sabe >> r.ordinal() & 1) != 0) l.add(new RuedaDeGestos.Gesto("codecinis.vacio.rueda." + r.id(), new ItemStack(ICONO[r.ordinal()]), 0, () -> quietud >= r.brasa, () -> pide("reverso", "r", r.ordinal())));
        int f = estado.getInt("fin"); if (f == 1 || f == 2) l.add(new RuedaDeGestos.Gesto("codecinis.vacio.rueda.don" + f, new ItemStack(f == 1 ? Items.BLACK_CANDLE : Items.CLOCK), 0, () -> !estado.getBoolean("uso"), () -> pide("don")));
        if (l.isEmpty()) BookLine.say(Component.translatable("codecinis.vacio.aviso.rueda")); else RuedaDeGestos.abre("codecinis.vacio.rueda", 0xB8AE9E, l);
    }

    // ------------------------------------------------------------------ lo que se ve en el mundo

    private static final int[][] COLOR = {{0xFFE8A8, 0xF0B860}, {0xDCF2FA, 0x9AC8DC}, {0xF8F0D0, 0xCFC3A8}, {0x3A3A44, 0x5A5864}, {0xA8D0E8, 0x5A90B8}, {0x8C8690, 0x6A6670}, {0xF4F0FF, 0xC8D8F0}, {0x8A7A50, 0x6A8A4A}};
    /** Al salir, unos pocos pixeles con peso, desde los pies y hacia afuera. */
    private static void sale(Entity e, Reverso r) { var l = Minecraft.getInstance().level; if (l == null) return; int[] c = COLOR[r.ordinal()]; for (int i = 0; i < 18; i++) { double a = l.random.nextDouble() * Math.PI * 2, v = .05 + l.random.nextDouble() * .09; Grano.suelta(l, e.getX() + Math.cos(a) * .3, e.getY() + .1 + l.random.nextDouble() * .9, e.getZ() + Math.sin(a) * .3, Math.cos(a) * v, .04 + l.random.nextDouble() * .08, Math.sin(a) * v, c[i & 1], .06F, .5F, 16 + l.random.nextInt(10), r == Reverso.FUEGO || r == Reverso.LUZ || r == Reverso.RAYO); } }

    @SubscribeEvent public static void alPasar(TickEvent.ClientTickEvent e) {
        Minecraft m = Minecraft.getInstance(); LocalPlayer p = m.player; if (e.phase != TickEvent.Phase.END || p == null || m.level == null) return;
        if (calla > 0) calla--; if (calla == 0 && !NARRA.isEmpty() && !BookLine.busy()) { BookLine.speak(NARRA.poll()); calla = 100; }
        boolean lleva = etapa() > 0 && (p.getMainHandItem().is(ConectaVacio.HUECO.get()) || p.getOffhandItem().is(ConectaVacio.HUECO.get())); if (lleva != llevaba) { llevaba = lleva; if (lleva) OtrosLibros.lleva(OtrosLibros.FALTA, etapa()); else if (OtrosLibros.lleva().equals(OtrosLibros.FALTA)) { OtrosLibros.lleva("", 0); /* si llevaba otro, vuelve ese y no el suyo */ com.codecinis.client.pulso.VistaPulso.libro(); } }
        if (m.isPaused()) return; BarraQuietud.pasa(lleva); for (int i = 0; i < 8; i++) if (dura[i] > 0) dura[i]--;
        if (dura[Reverso.RAYO.ordinal()] > 0) chispa(p);
    }
    /** Lenta y muda, a un lado de la vista. Se inclina hacia quien venga por detras. */
    private static void chispa(LocalPlayer p) {
        Vec3 m = p.getViewVector(1), lado = m.cross(new Vec3(0, 1, 0)); if (lado.lengthSqr() < .01) return; lado = lado.normalize(); double t = p.tickCount * .12; Vec3 q = p.getEyePosition().add(m.scale(1.1)).add(lado.scale(.62)).add(0, -.32 + Math.sin(t) * .03, 0); Entity e = acecha < 0 ? null : p.level().getEntity(acecha); if (e != null) { Vec3 a = e.position().subtract(p.position()).normalize(); q = q.add(lado.scale(Math.signum(a.dot(lado)) * .16)).add(0, .06, 0); }
        for (int i = 0; i < 3; i++) Grano.suelta(p.clientLevel, q.x, q.y + (i - 1) * .045 + (e == null ? 0 : (i - 1) * .02), q.z, 0, 0, 0, i == 1 ? 0xFFFFFF : e == null ? 0xC8D8F0 : 0xFFE0A0, .04F, 0, 2, true);
    }
    @SubscribeEvent public static void alSonar(net.minecraftforge.client.event.sound.PlaySoundEvent e) { if (e.getSound() != null && PantallaVacio.calla(e.getSound().getSource())) e.setSound(null); }
    /** El agua lo sostiene: solo la de arriba, y agachado se hunde como siempre. */
    @SubscribeEvent public static void sostiene(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.START || !(e.player instanceof LocalPlayer p) || dura[Reverso.AGUA.ordinal()] <= 0 || p.isShiftKeyDown() || p.getAbilities().flying) return; BlockPos b = BlockPos.containing(p.getX(), p.getY() - .12, p.getZ()); FluidState f = p.level().getFluidState(b); if (!f.is(FluidTags.WATER) || p.level().getFluidState(b.above()).is(FluidTags.WATER)) return;
        double alto = b.getY() + f.getHeight(p.level(), b); Vec3 v = p.getDeltaMovement(); if (p.getY() < alto - .02) p.setDeltaMovement(v.x, Math.min(.16, (alto - p.getY()) * .6 + .04), v.z); else if (v.y < 0) p.setDeltaMovement(v.x, 0, v.z); p.setOnGround(true); p.fallDistance = 0;
    }
    @SubscribeEvent public static void alSalir(ClientPlayerNetworkEvent.LoggingOut e) { estado = new CompoundTag(); quietud = 0; Arrays.fill(dura, 0); acecha = -1; NARRA.clear(); if (llevaba) { llevaba = false; OtrosLibros.lleva("", 0); } BarraQuietud.olvida(); }
}
