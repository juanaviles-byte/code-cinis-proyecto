package com.codecinis.client.grimorios;

import com.codecinis.client.*;
import com.codecinis.client.armadura.Vetas;
import com.codecinis.client.cuerpos.Grano;
import com.codecinis.client.story.ClientStory;
import com.codecinis.core.grimorios.*;
import com.codecinis.core.grimorios.Golpe.Forma;
import com.codecinis.grimorios.*;
import com.codecinis.hilo.Hilo;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.*;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.*;
import net.minecraft.util.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.*;
import net.minecraftforge.client.event.*;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.*;

/** El combate entre grimorios: lo que solo existe en el juego de quien juega. El servidor dice que pasa; aqui se dibuja y se aprieta. */
public final class VistaGrimorios {
    private static final String QUE = "portador";
    private record Lado(int ser, int lado, int clase, String nombre) { }
    private static Campo campo; private static int lado = -1; private static final List<Lado> SON = new ArrayList<>(); private static int[] barra = {}; private static float[] suave = {}; private static final List<Campo.Aviso> AVISOS = new ArrayList<>();
    private static Component linea; private static int queda, lineaColor; private static boolean apretado; private static int acompana; private static String quien = ""; static CompoundTag visto = new CompoundTag(); private static int mira;
    private VistaGrimorios() { }

    public static void conecta(IEventBus bus) {
        bus.addListener((EntityRenderersEvent.RegisterRenderers e) -> e.registerEntityRenderer(ConectaGrimorios.PORTADOR.get(), DibujoPortador::new)); Hilo.escucha(QUE, VistaGrimorios::llega); MinecraftForge.EVENT_BUS.register(VistaGrimorios.class); com.codecinis.client.interfaz.ParaNexo.SUMAN.add(PaginaPortadores::paraNexo);
    }
    /** Sus capitulos del Cuaderno. */
    public static void capitulos() { PaginaPortadores.suma(); }
    /** Es de quien juega contra mi, ahora. */
    public static boolean rival(Entity q) { if (campo == null || lado < 0 || campo.cierra >= 0 || q == null) return false; for (Lado x : SON) if (x.ser == q.getId()) return x.lado != lado; return false; }
    /** En un duelo, o con una invitacion a acompanar sin contestar: L2 es para eso. */
    public static boolean enDuelo() { return campo != null && lado >= 0 && campo.cierra < 0 || acompana > 0; }
    static void pide(String hace, int ser) { CompoundTag t = new CompoundTag(); t.putString("hace", hace); t.putInt("ser", ser); Hilo.pide(QUE, t); }
    private static String boton() { return ArcaneBridge.controllerLive() ? "L2" : Minecraft.getInstance().options.keyUse.getTranslatedKeyMessage().getString(); }
    private static void suena(SoundEvent e, float v, float t) { Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(e, t, v)); }
    private static void di(Component c, int dura, int color) { linea = c; queda = dura; lineaColor = color; }
    private static Component tr(String c, Object... con) { return Component.translatable("codecinis.portador." + c, con); }

    // ------------------------------------------------------------------ lo que cuenta el servidor

    private static int clase(int lado) { for (Lado x : SON) if (x.lado == lado) return x.clase; return -1; }
    private static void llega(CompoundTag t) {
        Minecraft m = Minecraft.getInstance(); ClientLevel l = m.level; if (l == null || m.player == null) return;
        switch (t.getString("que")) {
            case "campo" -> {
                if (campo != null) campo.suelta(); SON.clear(); AVISOS.clear(); int[] s = t.getIntArray("ser"), d = t.getIntArray("lados"), c = t.getIntArray("clase"); lado = t.getInt("lado"); for (int i = 0; i < s.length; i++) SON.add(new Lado(s[i], d[i], c[i], t.getCompound("nombre").getString("" + i))); barra = new int[s.length]; Arrays.fill(barra, 200); suave = new float[s.length];
                Vec3 en = new Vec3(t.getDouble("x"), t.getDouble("y"), t.getDouble("z")); int yo = Math.max(0, lado); double hacia = 0; for (Lado x : SON) if (x.lado != yo && l.getEntity(x.ser) != null) { Vec3 v = l.getEntity(x.ser).position().subtract(en); hacia = Math.atan2(v.z, v.x); break; } campo = new Campo(en, clase(yo), clase(1 - yo), hacia); if (lado >= 0) { di(tr("empieza"), Fuerza.ENTRA, 0xFFF0D8); /* con un cofre abierto, el servidor tambien tiene que saberlo */ if (m.player.containerMenu != m.player.inventoryMenu) m.player.closeContainer(); else m.setScreen(null); } acompana = 0;
            }
            case "barras" -> { int[] v = t.getIntArray("v"); if (v.length == SON.size()) barra = v; }
            case "anuncia" -> {
                Golpe g = Portadores.golpe(t.getString("golpe")); if (g == null) return; int s = t.getInt("ser"), c = -1, su = 0; for (Lado x : SON) if (x.ser == s) { c = x.clase; su = x.lado; } AVISOS.removeIf(a -> a.ser == s); AVISOS.add(new Campo.Aviso(l, s, g, t.getInt("dura"), new Vec3(t.getDouble("x"), t.getDouble("y"), t.getDouble("z")), new Vec3(t.getDouble("ax"), t.getDouble("ay"), t.getDouble("az")), su == lado, color(g, c), claro(g, c)));
            }
            case "golpea" -> { for (Campo.Aviso a : AVISOS) if (a.ser == t.getInt("ser")) estalla(l, a); AVISOS.removeIf(a -> a.ser == t.getInt("ser")); }
            case "corta" -> { for (Campo.Aviso a : AVISOS) if (a.ser == t.getInt("ser")) { Entity e = l.getEntity(a.ser); if (e != null) for (int i = 0; i < 22; i++) suelta(l, e.position().add(0, 1.2, 0), i % 2 == 0 ? a.color : a.luz, .12, .5F); if (!a.mio && lado >= 0) di(tr("cortado"), 30, 0xB8F0A0); } AVISOS.removeIf(a -> a.ser == t.getInt("ser")); }
            case "cae" -> { AVISOS.removeIf(a -> a.ser == t.getInt("ser")); Entity e = l.getEntity(t.getInt("ser")); for (Lado x : SON) if (x.ser == t.getInt("ser") && e != null) for (int i = 0; i < 50; i++) suelta(l, e.position().add(0, .3 + l.random.nextDouble() * 1.4, 0), i % 3 == 0 ? segundo(x.clase) : primero(x.clase), .16, .6F); }
            case "cruce" -> { Vec3 v = new Vec3(t.getDouble("x"), t.getDouble("y"), t.getDouble("z")); int[] c = materia(t.getString("sale")); for (int i = 0; i < 60; i++) suelta(l, v, c[i % c.length], .22, t.getString("sale").equals("vaho") || t.getString("sale").equals("nube") ? -.05F : .45F); if (lado >= 0) di(tr("cruce", tr("sale." + t.getString("sale"))), 45, 0xFFE9B0); }
            case "fin" -> { if (campo == null) return; campo.cierra = campo.edad; AVISOS.clear(); if (lado < 0) return; int g = t.getInt("gana"); String c = g == -2 ? "fin.corta." + t.getString("por") : g == -1 ? "fin.igual" : g == lado ? "fin.gana" : "fin.pierde"; di(tr(c), 90, g == lado ? 0xFFE08A : 0xF0E4D4); suena(g == lado ? SoundEvents.UI_TOAST_CHALLENGE_COMPLETE : SoundEvents.BOOK_PUT, .5F, 1); }
            case "rueda" -> rueda(t);
            case "premio" -> { Component que = t.getString("c").endsWith("pagina") ? Component.translatable(t.getString("con")) : Component.literal(t.getString("con")); tarde = tr(t.getString("c"), que); }
            case "visto" -> visto = t;
            case "acompana" -> { acompana = t.getInt("dura"); quien = t.getString("nombre"); suena(SoundEvents.BELL_BLOCK, .7F, 1.4F); }
            default -> { }
        }
    }
    private static Component tarde;
    static int primero(int clase) { return clase < 0 ? 0xE8D8B0 : Vetas.color(clase, false); } static int segundo(int clase) { return clase < 0 ? 0xFFF6E2 : Vetas.color(clase, true); }
    private static final int[][] MAGIA = {{0xC4622E, 0xFFB23E}, {0x4C82C0, 0xD9F0FF}, {0x4A5563, 0xB8C6D0}, {0x8E1C26, 0xFF6A50}, {0xD0A848, 0xFFF4C0}, {0x6E8A3E, 0xB8F09A}, {0x8A7A68, 0xFFC890}};
    private static int[] deMagia(Golpe g) { return g.clave().startsWith("clase.") ? null : MAGIA[Magia.valueOf(g.clave().substring(0, g.clave().indexOf('.')).toUpperCase(Locale.ROOT)).ordinal()]; }
    private static int color(Golpe g, int clase) { int[] c = deMagia(g); return c == null ? primero(clase) : c[0]; } private static int claro(Golpe g, int clase) { int[] c = deMagia(g); return c == null ? segundo(clase) : c[1]; }
    private static int[] materia(String s) { return switch (s) { case "barro" -> new int[] {0x6B5A48, 0x8A7560}; case "rescoldo" -> new int[] {0xC8501C, 0x4A3A34}; case "costra" -> new int[] {0x4A4650, 0x8A8794}; case "vaho", "nube" -> new int[] {0xE8F0F4, 0xC8D8E0}; case "fuego", "destello" -> new int[] {0xFF9A34, 0xFFF0C0}; case "ambar" -> new int[] {0xF0A848, 0xFFD890}; default -> new int[] {0x8FD05A, 0xF0DCA8}; }; }
    private static void suelta(ClientLevel l, Vec3 v, int c, double f, float cae) { RandomSource r = l.random; Grano.suelta(l, v.x + r.nextGaussian() * .2, v.y + r.nextGaussian() * .15, v.z + r.nextGaussian() * .2, r.nextGaussian() * f, r.nextGaussian() * f + f * .7, r.nextGaussian() * f, c, .06F, cae, 14 + r.nextInt(14), r.nextInt(3) == 0); }
    /** Cae: los pixeles del suelo saltan, y cada magia a su manera. */
    private static void estalla(ClientLevel l, Campo.Aviso a) {
        List<float[]> q = a.celdas(); RandomSource r = l.random; if (q.isEmpty()) { Entity e = l.getEntity(a.ser); if (e != null) for (int i = 0; i < 36; i++) { double w = i * Math.PI / 18; Grano.suelta(l, e.getX() + Math.cos(w) * .8, e.getY() + .1, e.getZ() + Math.sin(w) * .8, -Math.cos(w) * .02, .08 + r.nextDouble() * .08, -Math.sin(w) * .02, i % 2 == 0 ? a.color : a.luz, .06F, 0, 18 + r.nextInt(8), i % 3 == 0); } return; }
        String m = a.g.clave(); int n = Math.min(110, q.size()); for (int i = 0; i < n; i++) { float[] c = q.get(r.nextInt(q.size())); double x = a.o.x + c[0] + c[3] / 2, y = a.o.y + c[1] + .06, z = a.o.z + c[2] + c[3] / 2, vx = r.nextGaussian() * .04, vz = r.nextGaussian() * .04, vy = .12 + r.nextDouble() * .3; float cae = .7F; int dura = 16 + r.nextInt(12);
            if (m.startsWith("vigilia")) { vy = .3 + r.nextDouble() * .35; cae = 0; dura = 9 + r.nextInt(6); } else if (m.startsWith("sombras")) { vy = .03; cae = 0; Vec3 v = a.a.subtract(a.o).normalize(); vx += v.x * .18; vz += v.z * .18; } else if (m.startsWith("corrupcion")) { vy = .05 + r.nextDouble() * .1; cae = -.04F; dura = 26; } else if (m.startsWith("virtud")) { vy = .5 * r.nextDouble() + .1; cae = .15F; } else if (m.startsWith("oficio")) { vy = .16 + r.nextDouble() * .16; cae = .9F; } else if (m.startsWith("temple")) { vy = .1 + r.nextDouble() * .42; cae = 1.3F; }
            Grano.suelta(l, x, y, z, vx, vy, vz, c[5] == 0 ? a.luz : a.color, .06F, cae, dura, r.nextInt(3) == 0); }
    }

    // ------------------------------------------------------------------ hablarle

    private static RuedaDeGestos.Gesto g(String c, Item i, int cuantos, boolean puede, Runnable haz) { return new RuedaDeGestos.Gesto("codecinis.portador.rueda." + c, new ItemStack(i, cuantos), 0, () -> puede, haz); }
    private static void rueda(CompoundTag t) {
        int s = t.getInt("ser"), c = t.getInt("clase"), tr = t.getInt("trato"); boolean dos = t.getBoolean("dos"); List<RuedaDeGestos.Gesto> l = new ArrayList<>(); if (t.getBoolean("asunto")) l.add(g("asunto", Items.PAPER, 1, true, () -> pide("asunto", s)));
        l.add(g(t.getBoolean("reta") ? "acepta" : "uno", Items.WRITABLE_BOOK, 1, true, () -> pide("uno", s))); l.add(g(dos ? "dos" : "dos.falta", Items.BOOK, 2, dos, () -> pide("dos", s))); l.add(g(!dos ? "pareja.falta" : t.getBoolean("con") ? "pareja" : "pareja.sola", Items.KNOWLEDGE_BOOK, 2, dos && t.getBoolean("con"), () -> pide("pareja", s)));
        if (t.getBoolean("mio")) l.add(g("deja", Items.LEATHER_BOOTS, 1, true, () -> pide("deja", s))); else if (tr > 0) l.add(g(t.getBoolean("otro") ? "sigue.otro" : "sigue", Items.LEATHER_BOOTS, 1, !t.getBoolean("otro"), () -> pide("sigue", s)));
        l.add(g("mira", Items.SPYGLASS, 1, true, () -> { PaginaPortadores.primero = c; BookScreen.capitulo("portadores", ""); })); di(tr("trato." + (tr < 0 ? "rival" : tr > 0 ? "amigo" : "neutral"), Portador.titulo(c), Component.translatable("codecinis.clases.rango." + t.getInt("nivel"))), 100, primero(c) | 0x404040); RuedaDeGestos.abre("codecinis.portador.rueda", segundo(c), l);
    }
    @SubscribeEvent(priority = EventPriority.HIGHEST) public static void aprieta(InputEvent.InteractionKeyMappingTriggered e) {
        Minecraft m = Minecraft.getInstance(); if (!e.isUseItem() || m.player == null || m.screen != null || m.player.isSpectator()) return; if (apretado) { if (m.hitResult instanceof EntityHitResult h && h.getEntity() instanceof Portador && !(campo != null && lado >= 0 && campo.cierra < 0)) { e.setCanceled(true); e.setSwingHand(false); } return; }
        if (acompana > 0) for (Player p : m.level.players()) if (p != m.player && p.getGameProfile().getName().equals(quien) && p.distanceToSqr(m.player) < 24 * 24 && m.player.getViewVector(1).dot(p.getEyePosition().subtract(m.player.getEyePosition()).normalize()) > .9) { e.setCanceled(true); e.setSwingHand(false); apretado = true; acompana = 0; pide("acompana", -1); return; }
        if (campo != null && lado >= 0 && campo.cierra < 0 || !(m.hitResult instanceof EntityHitResult h) || !(h.getEntity() instanceof Portador q)) return; e.setCanceled(true); e.setSwingHand(false); if (e.getHand() != InteractionHand.MAIN_HAND) return; apretado = true; pide("habla", q.getId());
    }

    // ------------------------------------------------------------------ el tiempo, el aire y la pantalla

    @SubscribeEvent public static void pasa(TickEvent.ClientTickEvent e) {
        Minecraft m = Minecraft.getInstance(); if (e.phase != TickEvent.Phase.END || m.player == null || m.level == null || m.isPaused()) return; if (apretado && !m.options.keyUse.isDown()) apretado = false; if (queda > 0 && --queda == 0 && tarde != null) { di(tarde, 110, 0xFFE9B0); tarde = null; suena(SoundEvents.PLAYER_LEVELUP, .4F, 1.5F); } if (tarde != null && linea == null) { di(tarde, 110, 0xFFE9B0); tarde = null; }
        if (acompana > 0) { if (acompana-- % 40 == 0) m.player.displayClientMessage(tr("acompana", quien, boton()), true); }
        // La primera vez que se mira a uno de cerca, se dice con que boton.
        boolean ve = campo == null && m.hitResult instanceof EntityHitResult h && h.getEntity() instanceof Portador; if (ve && m.screen == null && mira == Portadores.AVISA) m.player.displayClientMessage(tr("mira", ((EntityHitResult) m.hitResult).getEntity().getName(), boton()), true); mira = Portadores.mirada(mira, ve, m.screen != null);
        if (campo == null) return; campo.edad++; for (int i = 0; i < suave.length; i++) suave[i] += ((barra[i] % 1000) / 200F - suave[i]) * .22F; for (Campo.Aviso a : AVISOS) { a.edad++; if (a.g.propio() && a.edad % 2 == 0) { Entity q = m.level.getEntity(a.ser); if (q != null) { double w = m.level.random.nextDouble() * Math.PI * 2; Grano.suelta(m.level, q.getX() + Math.cos(w) * 1.1, q.getY() + .1, q.getZ() + Math.sin(w) * 1.1, -Math.cos(w) * .05, .06, -Math.sin(w) * .05, a.edad % 4 == 0 ? a.luz : a.color, .06F, 0, 18, a.edad % 4 == 0); } } } AVISOS.removeIf(a -> a.edad > a.dura + 12); if (campo.termino()) { campo.suelta(); campo = null; SON.clear(); lado = -1; }
    }
    @SubscribeEvent public static void alDibujarMundo(RenderLevelStageEvent e) { if (campo != null && e.getStage() == RenderLevelStageEvent.Stage.AFTER_ENTITIES) campo.dibuja(e.getPoseStack(), e.getProjectionMatrix(), e.getCamera().getPosition(), e.getPartialTick(), AVISOS); }
    private static float adentro(float parcial) { if (campo == null) return 0; double d = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().distanceTo(campo.c); return campo.hay(parcial) * (float) Mth.clamp((26 - d) / 8, 0, 1); }
    /** El aire toma el color de los dos libros. */
    @SubscribeEvent public static void alPintarElAire(ViewportEvent.ComputeFogColor e) { float k = adentro((float) e.getPartialTick()) * .55F; if (k <= 0) return; int c = Campo.mezcla(primero(campo.uno), primero(campo.otro), .5F); float l = .25F + .75F * Math.max(e.getRed(), Math.max(e.getGreen(), e.getBlue())); e.setRed(Mth.lerp(k, e.getRed(), (c >> 16 & 255) / 255F * l)); e.setGreen(Mth.lerp(k, e.getGreen(), (c >> 8 & 255) / 255F * l)); e.setBlue(Mth.lerp(k, e.getBlue(), (c & 255) / 255F * l)); }
    @SubscribeEvent public static void alCerrarElAire(ViewportEvent.RenderFog e) { float k = adentro((float) e.getPartialTick()); if (k <= 0 || e.getMode() != net.minecraft.client.renderer.FogRenderer.FogMode.FOG_TERRAIN || e.getType() != net.minecraft.world.level.material.FogType.NONE) return; float n = Mth.lerp(k, e.getNearPlaneDistance(), Math.min(e.getNearPlaneDistance(), 16)), f = Mth.lerp(k, e.getFarPlaneDistance(), Math.min(e.getFarPlaneDistance(), 90)); e.setNearPlaneDistance(n); e.setFarPlaneDistance(f); e.setCanceled(true); }

    /** Todo en un solo envio a la tarjeta: suelto, cada cajita de las barras era uno. */
    @SubscribeEvent public static void alDibujar(RenderGuiEvent.Post e) { if ((campo != null && lado >= 0) || linea != null) e.getGuiGraphics().drawManaged(() -> pinta(e)); }
    private static void pinta(RenderGuiEvent.Post e) {
        Minecraft m = Minecraft.getInstance(); if (m.options.hideGui || m.player == null) return; GuiGraphics g = e.getGuiGraphics(); int w = e.getWindow().getGuiScaledWidth(), medio = w / 2, y = 6; Font f = m.font;
        if (campo != null && lado >= 0 && campo.cierra < 0) { int a = 0, b = 0; for (int i = 0; i < SON.size(); i++) { Lado x = SON.get(i); boolean mio = x.lado == lado; int fila = mio ? a++ : b++; barra(g, f, i, x, mio, medio, y + fila * 15); } y += Math.max(a, b) * 15 + 2; } else y = 24;
        Campo.Aviso v = null; if (lado >= 0) for (Campo.Aviso x : AVISOS) if (!x.mio && (v == null || x.dura - x.edad < v.dura - v.edad)) v = x;
        if (v != null && m.screen == null) {
            String k = "codecinis.portador.golpe." + v.g.clave(); Component n = Component.translatable(k), q = Component.translatable(k + ".que"); int an = Math.max(f.width(n), f.width(q)) + 14, x = medio - an / 2; float t = Mth.clamp((v.edad + e.getPartialTick()) / v.dura, 0, 1); g.fill(x, y, x + an, y + 24, 0xB0140E0A); g.fill(x, y, x + 2, y + 24, 0xFF000000 | v.color); g.drawCenteredString(f, n, medio, y + 3, 0xFF000000 | Campo.mezcla(v.luz, 0xFFFFFF, .35F)); g.drawCenteredString(f, q, medio, y + 13, 0xFFF6E8C8);
            int van = Math.round(an / 4F * (1 - t)); for (int i = 0; i < van; i++) g.fill(x + i * 4, y + 24, x + i * 4 + 3, y + 26, t > .7F ? 0xFFE0402C : 0xFF000000 | v.color);
        } else if (linea != null && queda > 0 && m.screen == null) { int al = Math.min(255, queda * 20); if (al < 12) return; for (net.minecraft.network.chat.FormattedText s : lineas(f, linea)) { int an = f.width(s) + 12; g.fill(medio - an / 2, y, medio + an / 2, y + 13, al * 6 / 10 << 24 | 0x140E0A); g.drawCenteredString(f, Component.literal(s.getString()), medio, y + 3, al << 24 | lineaColor & 0xFFFFFF); y += 13; } }
        if (queda <= 0) linea = null;
    }
    private static List<net.minecraft.network.chat.FormattedText> lineas(Font f, Component c) { return f.getSplitter().splitLines(c, 260, net.minecraft.network.chat.Style.EMPTY); }
    /** Una barra de cajitas: la mia a la izquierda y la suya a la derecha, y se vacian hacia afuera. */
    private static void barra(GuiGraphics g, Font f, int i, Lado x, boolean mio, int medio, int y) {
        int n = 22, paso = 4, an = n * paso, x0 = mio ? medio - 6 - an : medio + 6; float v = suave.length > i ? suave[i] : 0; int q = barra.length > i ? barra[i] : 0, a = primero(x.clase), b = segundo(x.clase); boolean escudo = q / 1000 % 2 == 1, guarda = q >= 2000; int mal = Campo.mezcla(a, 0x808080, .2F); g.fill(x0 - 2, y + 6, x0 + an + 1, y + 13, 0xC0140E0A);
        if (escudo || guarda) g.renderOutline(x0 - 3, y + 5, an + 5, 9, guarda ? 0xFFF0C860 : 0xFF8FD0E8); for (int j = 0; j < n; j++) { int k = mio ? n - 1 - j : j; if ((k + .5F) / n > v) continue; int c = v < .3F ? 0xD84830 : (j & 1) == 0 ? mal : Campo.mezcla(mal, b, .35F); g.fill(x0 + j * paso, y + 8, x0 + j * paso + 3, y + 11, 0xFF000000 | c); g.fill(x0 + j * paso, y + 7, x0 + j * paso + 3, y + 8, 0xFF000000 | Campo.mezcla(c, 0xFFFFFF, .4F)); }
        String s = !x.nombre.isEmpty() ? x.nombre : Portador.titulo(x.clase).getString(); float e = Math.min(.75F, an / (float) Math.max(1, f.width(s))); g.pose().pushPose(); g.pose().translate(mio ? x0 + an - f.width(s) * e : x0, y - 1, 0); g.pose().scale(e, e, 1); g.drawString(f, s, 0, 0, 0xFFF6E8C8, true); g.pose().popPose();
    }
    /** Hay un portador conocido a la vista: es lo primero que conviene hacer. */
    public static com.codecinis.client.mas.Cuaderno.Renglon ahora() { CompoundTag cs = visto.getCompound("c"); for (String k : cs.getAllKeys()) if (cs.getCompound(k).getBoolean("cerca")) return com.codecinis.client.mas.Cuaderno.renglon("codecinis.guia.cerca", Portador.titulo(Integer.parseInt(k))).dice("codecinis.guia.cerca.dice"); return null; }
    @SubscribeEvent public static void sale(ClientPlayerNetworkEvent.LoggingOut e) { if (campo != null) campo.suelta(); campo = null; SON.clear(); AVISOS.clear(); lado = -1; linea = tarde = null; queda = acompana = 0; visto = new CompoundTag(); VistaAsunto.sale(); }
    /** Para medir: milesimas por cuadro de todo lo del suelo. */
    public static String costo() { String s = String.format(Locale.ROOT, "%.3f ms en %d cuadros", Campo.nanos / 1e6 / Math.max(1, Campo.cuadros), Campo.cuadros); Campo.nanos = 0; Campo.cuadros = 0; return s; }
    public static String estado() { return "duelo " + (campo != null) + " lado " + lado + " barras " + Arrays.toString(barra) + " avisos " + AVISOS.stream().map(a -> a.g.clave() + " " + a.edad + "/" + a.dura + " " + a.celdas().size()).toList() + " dice " + (linea == null ? "" : linea.getString()); }
}
