package com.codecinis.client.mas;

import com.codecinis.client.BookScreen;
import com.codecinis.client.cuerpos.Grano;
import com.codecinis.hilo.Hilo;
import com.codecinis.mas.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.*;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.*;

/** Lo que solo existe en el juego de quien juega: dibujos, capitulos del Cuaderno y pixeles. */
public final class ConectaMas {
    private static CompoundTag cruce; private static int cruceEdad;
    private ConectaMas() { }
    public static void conecta(IEventBus bus) {
        bus.addListener((EntityRenderersEvent.RegisterRenderers e) -> { e.registerEntityRenderer(Registro.LEVANTADO.get(), Dibujos.DeLevantado::new); e.registerEntityRenderer(Registro.CADAVER.get(), Dibujos.DeCadaver::new); e.registerEntityRenderer(Registro.LANZADO.get(), net.minecraft.client.renderer.entity.ThrownItemRenderer::new); });
        bus.addListener((EntityRenderersEvent.AddLayers e) -> { Quimera.olvida(); com.codecinis.client.armadura.CapaArmadura.capas(e); com.codecinis.client.carga.VistaCarga.capas(e); com.codecinis.client.mascara.VistaMascara.capas(e); });
        com.codecinis.client.mascara.VistaMascara.conecta();
        com.codecinis.client.carga.VistaCarga.conecta(bus);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(com.codecinis.client.armadura.CapaArmadura::alLeer);
        Materia.aire = ConectaMas::aire; Capitulos.suma(); com.codecinis.metal.client.ConectaMetal.conecta(bus); MinecraftForge.EVENT_BUS.register(Oficios.class);
        bus.addListener((RegisterColorHandlersEvent.Item e) -> e.register((q, i) -> i == 1 && q.hasTag() ? 0xFFFFFF & q.getTag().getInt("color") : -1, Registro.BREBAJE.get(), Registro.POLVO.get()));
        com.codecinis.manos.Pestana.esconde = s -> net.minecraft.client.Minecraft.getInstance().screen instanceof net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen && com.codecinis.client.ClientSecrets.hidesItem(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(s.getItem()));
        Hilo.escucha("abre", t -> { String c = t.getString("cual"); if (c.equals("rueda_cuerpo")) Capitulos.rueda(); else BookScreen.capitulo(c, c.equals("novedades") || c.equals("mazo") ? "" : c); });
        com.codecinis.client.bloques.ConectaBloques.conecta(bus); com.codecinis.client.luces.Luces.conecta(bus); com.codecinis.client.vivo.Vivo.conecta(bus);
        com.codecinis.client.duelo.Invitaciones.conecta(); com.codecinis.client.lugares.VistaLugares.conecta(bus); com.codecinis.client.bloques.VidrioUnido.conecta(bus); Pixeles.conecta(); Atrapa.conecta(); com.codecinis.client.tarot.VistaTarot.conecta(); Hilo.escucha("cruce", t -> { cruce = t; cruceEdad = 0; });
        bus.addListener((net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent e) -> { if (net.minecraftforge.fml.ModList.get().isLoaded("curios")) e.enqueueWork(MazoEnCadera::conecta); });
        com.codecinis.client.libros.OtrosLibros.conecta(bus); com.codecinis.client.memoria.VistaMemoria.conecta(bus); com.codecinis.client.grimorios.VistaGrimorios.conecta(bus); com.codecinis.client.vacio.VistaVacio.conecta(bus); com.codecinis.client.pulso.VistaPulso.conecta(bus); com.codecinis.client.libros.PaginaLibros.conecta(bus);
        com.codecinis.client.aprende.VistaAprende.conecta(bus); com.codecinis.client.aspecto.Aspecto.conecta();
        com.codecinis.maestro.Esbirro.SE_TOCA = () -> { var p = Minecraft.getInstance().player; if (p == null || com.codecinis.client.ClientBook.isActive() || com.codecinis.client.story.ClientStory.archetype() != 41) return false; var s = p.getMainHandItem(); return alimento(s) || s.is(Registro.BREBAJE.get()); };
        MinecraftForge.EVENT_BUS.register(ConectaMas.class);
    }
    /** Lo que se le puede dar a un honguito. */ public static boolean alimento(net.minecraft.world.item.ItemStack s) { return s.isEdible() || s.is(net.minecraft.world.item.Items.BONE_MEAL) || s.is(net.minecraft.world.item.Items.BROWN_MUSHROOM) || s.is(net.minecraft.world.item.Items.RED_MUSHROOM) || s.is(net.minecraft.world.item.Items.SUGAR); }
    /** Mantener el boton no repite el pedido: cuesta una vez. */
    private static boolean apretado;
    private static void pideUna(String que, CompoundTag t) { if (apretado) return; apretado = true; Hilo.pide(que, t); }
    /** Antes que las clases: si se apunta a un mueble, a un caldero o a un cuerpo, el boton es para eso. */
    @SubscribeEvent(priority = EventPriority.HIGHEST) public static void aprieta(InputEvent.InteractionKeyMappingTriggered e) {
        Minecraft m = Minecraft.getInstance(); if (m.player == null || m.level == null || m.hitResult == null || m.player.isSpectator() || com.codecinis.client.ClientBook.isActive()) return; net.minecraft.world.item.ItemStack s = m.player.getMainHandItem(); CompoundTag t = new CompoundTag();
        if (m.hitResult instanceof net.minecraft.world.phys.BlockHitResult h && h.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK) { net.minecraft.world.level.block.state.BlockState b = m.level.getBlockState(h.getBlockPos()); boolean usa = e.isUseItem() && (Alquimia.sirve(b, s) || !m.player.isShiftKeyDown() && (b.getBlock() instanceof Mueble || b.is(Registro.MORTERO.get()))), pega = e.isAttack() && Alquimia.revuelve(b, s) && Oficios.hayCaldo(h.getBlockPos()); if (!usa && !pega) return; t.putLong("b", h.getBlockPos().asLong()); t.putBoolean("pega", pega); }
        else if (e.isUseItem() && m.hitResult instanceof net.minecraft.world.phys.EntityHitResult z && z.getEntity() instanceof com.codecinis.maestro.Esbirro && alimento(s)) { t.putInt("ser", z.getEntity().getId()); e.setCanceled(true); e.setSwingHand(true); if (e.getHand() == net.minecraft.world.InteractionHand.MAIN_HAND) pideUna("micelio", t); return; }
        else if (e.isUseItem() && m.player.isShiftKeyDown() && m.hitResult instanceof net.minecraft.world.phys.EntityHitResult z && Pueblos.esHerrero(z.getEntity()) && Herreria.arma(s)) { t.putString("hace", "herrero"); t.putInt("ser", z.getEntity().getId()); e.setCanceled(true); e.setSwingHand(true); if (e.getHand() == net.minecraft.world.InteractionHand.MAIN_HAND) pideUna("pueblos", t); return; }
        else if (e.isUseItem() && m.hitResult instanceof net.minecraft.world.phys.EntityHitResult h) { Entity q = h.getEntity(); boolean mio = q instanceof OwnableEntity o && m.player.getUUID().equals(o.getOwnerUUID()); if (!(q instanceof Cadaver || q instanceof Levantado || q instanceof LivingEntity && s.is(Registro.CARTA.get()) || s.is(Registro.BREBAJE.get()) && !m.player.isShiftKeyDown() && (mio || q instanceof com.codecinis.maestro.Esbirro))) return; t.putInt("ser", q.getId()); }
        else return; e.setCanceled(true); e.setSwingHand(true); if (e.getHand() == net.minecraft.world.InteractionHand.MAIN_HAND) { if (e.isUseItem()) pideUna("toca", t); else Hilo.pide("toca", t); }
    }
    @SubscribeEvent public static void entra(ClientPlayerNetworkEvent.LoggingIn e) { Mapa.entra(); }
    @SubscribeEvent public static void sale(ClientPlayerNetworkEvent.LoggingOut e) { Mapa.guarda(); Capitulos.olvida(); PaginaAhora.olvida(); Oficios.olvida(); Gente.olvida(); cruce = null; }
    @SubscribeEvent public static void pasa(TickEvent.ClientTickEvent e) { if (apretado && !Minecraft.getInstance().options.keyUse.isDown()) apretado = false; if (e.phase != TickEvent.Phase.END || Minecraft.getInstance().isPaused()) return; Mapa.pasa(); rompe(); Hongos.pasa(); if (cruce != null) cruza(); }
    /** Al recibir un golpe, un cuerpo de cajas suelta pixeles y vuelve a cerrarse. */
    private static void rompe() {
        ClientLevel l = Minecraft.getInstance().level; if (l == null || Minecraft.getInstance().player == null) return;
        // Mientras cambia de cuerpo, los pixeles lo tapan entero de principio a fin.
        for (net.minecraft.world.entity.player.Player p : l.players()) { var v = com.codecinis.client.cuerpos.VistaCuerpos.de(p.getId()); if (v == null || v.cuerpo() == null || v.fase() == com.codecinis.core.cuerpos.Cambio.Fase.DENTRO) continue; boolean yo = p == Minecraft.getInstance().player && Minecraft.getInstance().options.getCameraType().isFirstPerson(); if (yo) continue; for (int i = 0; i < 22; i++) { float a = l.random.nextFloat() * Mth.TWO_PI, w = .34F + l.random.nextFloat() * .16F; int c = i % 4 == 0 ? v.cuerpo().brillo : i % 4 == 1 ? 0xA86EFF : i % 4 == 2 ? v.cuerpo().color : 0x2A2434; Grano.suelta(l, p.getX() + Mth.cos(a) * w, p.getY() + l.random.nextFloat() * 1.95F, p.getZ() + Mth.sin(a) * w, -Mth.sin(a) * .05, .02 + l.random.nextFloat() * .05, Mth.cos(a) * .05, c, .06F, 0, 7 + l.random.nextInt(6), i % 4 < 2); } }
        for (Entity e : l.entitiesForRendering()) { if (!(e instanceof LivingEntity q) || q.hurtTime != 9 || q.hurtDuration < 9 || e.distanceToSqr(Minecraft.getInstance().player) > 1600) continue; int c; if (e instanceof Levantado v) { org.joml.Vector3f k = Quimera.costuraDe(v.hecho()); c = (int) (k.x * 255) << 16 | (int) (k.y * 255) << 8 | (int) (k.z * 255); } else if (com.codecinis.client.cuerpos.VistaCuerpos.de(e.getId()) != null && com.codecinis.client.cuerpos.VistaCuerpos.de(e.getId()).cuerpo() != null) c = 0xA86EFF; else if (com.codecinis.client.ingeniero.VistaTraje.cubierto(e.getId())) c = 0xFF9A34; else continue;
            for (int i = 0; i < 14; i++) { float a = l.random.nextFloat() * Mth.TWO_PI; double y = e.getY() + l.random.nextDouble() * e.getBbHeight(), w = e.getBbWidth() * .5; Grano.suelta(l, e.getX() + Mth.cos(a) * w, y, e.getZ() + Mth.sin(a) * w, Mth.cos(a) * .1, .08 + l.random.nextDouble() * .08, Mth.sin(a) * .1, i % 3 == 0 ? c : 0x4A4650, .06F, .7F, 16 + l.random.nextInt(8), i % 3 == 0); } }
    }
    static String haciendo() { return cruce == null ? "" : switch (cruce.getString("que")) { case "parte" -> "prepara|" + Math.max(0, 3 - cruceEdad / 20); case "corta" -> "cortado|0"; case "llega" -> "llego|0"; default -> ""; }; }

    /** Cada base se ve distinta: puerta, raiz, sombra, chispa o llamado. Siempre pixeles. */
    private static void cruza() {
        ClientLevel l = Minecraft.getInstance().level; Entity x = l == null ? null : l.getEntity(cruce.getInt("ser")); String q = cruce.getString("que"); int dura = q.equals("parte") ? 60 : q.equals("deja") ? 14 : 16; if (l == null || cruceEdad++ > dura) { cruce = null; return; } RandomSource r = l.random; int b = cruce.getInt("base"), clase = cruce.getInt("clase"); int[] c = clase == 42 ? new int[] {0x1A1424, 0xA86EFF} : clase == 41 ? new int[] {0xE8DCC0, 0xC09058} : new int[][] {{0x6EC8E8, 0xE8F4FF}, {0x7EAA4C, 0x8A6A40}, {0x3A2E48, 0x7A6AA8}, {0xFFB050, 0xFFF0C0}, {0xFFD890, 0xF8F0D8}}[Math.max(0, b)];
        Vec3 p = x != null && !q.equals("deja") ? x.position() : new Vec3(cruce.getDouble("x"), cruce.getDouble("y"), cruce.getDouble("z")); float k = Math.min(1, cruceEdad / (float) dura); int n = q.equals("parte") ? 6 + (int) (k * 10) : 14;
        for (int i = 0; i < n; i++) { float a = r.nextFloat() * Mth.TWO_PI; int color = c[r.nextInt(2)]; boolean brilla = r.nextInt(3) == 0; double px, py, pz, vx = 0, vy = 0, vz = 0;
            if (q.equals("corta")) { px = p.x; py = p.y + r.nextFloat() * 2; pz = p.z; vx = Mth.cos(a) * .12; vz = Mth.sin(a) * .12; Grano.suelta(l, px, py, pz, vx, .05, vz, color, .05F, .6F, 20, false); continue; }
            switch (b) {
                case 0 -> { float y = r.nextFloat() * 2.4F, lado = r.nextBoolean() ? 1 : -1; Vec3 d = x == null ? new Vec3(1, 0, 0) : Vec3.directionFromRotation(0, x.getYRot() + 90), f = x == null ? Vec3.ZERO : Vec3.directionFromRotation(0, x.getYRot()).scale(-.8); boolean marco = r.nextInt(3) > 0; double w = marco ? lado * .8 : (r.nextFloat() * 1.6 - .8) * k; px = p.x + d.x * w + f.x; pz = p.z + d.z * w + f.z; py = p.y + y * (marco ? 1 : 1); }
                case 1 -> { float h = r.nextFloat() * k * 2, rr = .75F - h * .15F, g = a + h * 3; px = p.x + Mth.cos(g) * rr; pz = p.z + Mth.sin(g) * rr; py = p.y + h; vy = .02; }
                case 2 -> { float rr = r.nextFloat() * 1.4F * (.3F + k); px = p.x + Mth.cos(a) * rr; pz = p.z + Mth.sin(a) * rr; py = p.y + .05 + r.nextFloat() * k * 1.6; vx = -Mth.cos(a) * .03; vz = -Mth.sin(a) * .03; }
                case 3 -> { px = p.x + (r.nextFloat() - .5); py = p.y + r.nextFloat() * 2; pz = p.z + (r.nextFloat() - .5); vy = .25 + r.nextFloat() * .3; brilla = true; }
                default -> { float h = cruceEdad * .06F + i * .4F; px = p.x + Mth.cos(h * 4) * .9; pz = p.z + Mth.sin(h * 4) * .9; py = p.y + 2.6 - (h % 2.6); brilla = true; }
            }
            if (q.equals("llega")) { vx += Mth.cos(a) * .08; vz += Mth.sin(a) * .08; vy += .06; } Grano.suelta(l, px, py, pz, vx, vy, vz, color, .06F, q.equals("llega") ? .4F : 0, 12 + r.nextInt(10), brilla);
        }
    }
    private static void aire(Materia.Tipo t, BlockPos b) {
        ClientLevel l = Minecraft.getInstance().level; if (l == null) return; RandomSource r = l.random; double x = b.getX() + r.nextDouble(), y = b.getY() + .2 + r.nextDouble() * .8, z = b.getZ() + r.nextDouble();
        switch (t) { case BRASA -> Grano.suelta(l, x, b.getY() + 1.02, z, 0, .03 + r.nextDouble() * .04, 0, r.nextBoolean() ? 0xFF9A34 : 0xFFD070, .05F, 0, 16, true); case VAHO -> Grano.suelta(l, x, y, z, 0, .04, 0, 0xE8F0F4, .06F, 0, 20, false); case ESPORA -> Grano.suelta(l, x, y + .3, z, (r.nextDouble() - .5) * .03, .01, (r.nextDouble() - .5) * .03, r.nextBoolean() ? 0xF0D890 : 0xB98A3C, .05F, 0, 34, false); case CENIZA -> Grano.suelta(l, x, y, z, 0, 0, 0, 0x8A8794, .05F, .3F, 14, false); case SAVIA -> Grano.suelta(l, x, b.getY() - .02, z, 0, 0, 0, 0xF0A848, .05F, .25F, 24, false); case RESCOLDO -> Grano.suelta(l, x, b.getY() + 1.02, z, 0, .02, 0, 0xC8501C, .04F, 0, 14, true); default -> { } }
    }
}
