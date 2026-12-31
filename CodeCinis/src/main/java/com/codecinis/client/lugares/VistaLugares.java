package com.codecinis.client.lugares;

import com.codecinis.client.ClientBook;
import com.codecinis.client.cuerpos.Grano;
import com.codecinis.core.duelo.Naipes;
import com.codecinis.core.lugares.*;
import com.codecinis.hilo.Hilo;
import com.codecinis.maestro.*;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.*;
import net.minecraft.util.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.*;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.*;

/** Como se ve y se oye un lugar: lo que brota, lo que flota en el aire, la senal que corre por el suelo y el momento de escuchar. */
public final class VistaLugares {
    private static CompoundTag son = new CompoundTag(), red = new CompoundTag(), aqui = new CompoundTag(); private static int quieto, une = -1, uneRumbo; private static long base; private static BlockPos uneEn = BlockPos.ZERO; private static boolean oyo; private static Vec3 donde = Vec3.ZERO;
    /** Una senal en camino. */ private static final class Senal { double x, y, z, a, b; int color, edad, dura; } private static final List<Senal> VAN = new ArrayList<>();
    /** 0 cuidado, 1 micelio, 2 solo, 3 seco. */ private static final int[][] COLOR = {{0x8FD05A, 0xF4F0B0, 0xF08CA8}, {0xF0DCA8, 0xC9A227, 0xFFF6E2}, {0x5E8A4A, 0x8FA86A, 0xC8D8A8}, {0xC8A878, 0x8A6E50, 0xE0CCA0}};
    private static final int[][] ETAPA = {{0xE8E0D0, 0xB8B0A0}, {0xE8A060, 0xB87848}, {0x9EE070, 0xF8F0B0}, {0xD0B080, 0x94785A}, {0x9CC0A0, 0xD0E0C8}};
    private VistaLugares() { }
    public static CompoundTag son() { return son; } public static CompoundTag red() { return red; } static int hoy() { return red.getInt("hoy"); }

    public static void conecta(IEventBus bus) {
        bus.addListener((EntityRenderersEvent.RegisterRenderers e) -> e.registerBlockEntityRenderer(RegistroMaestro.ABUELO_DATOS.get(), DibujoAbuelo::new)); AbueloEntidad.aire = DibujoAbuelo::respira;
        Hilo.escucha("lugares", VistaLugares::llega); Hilo.escucha("red", t -> red = t); MinecraftForge.EVENT_BUS.register(VistaLugares.class);
    }
    private static void llega(CompoundTag t) {
        Minecraft m = Minecraft.getInstance(); ClientLevel l = m.level; if (l == null || m.player == null) return; RandomSource r = l.random;
        switch (t.getString("que")) {
            case "son" -> { son = t; aqui = new CompoundTag(); for (Tag x : t.getList("son", Tag.TAG_COMPOUND)) if (((CompoundTag) x).getBoolean("aqui")) aqui = (CompoundTag) x; }
            case "brota" -> { BlockPos b = BlockPos.of(t.getLong("b")); int[] c = COLOR[Math.floorMod(t.getInt("c"), 4)]; for (int i = 0; i < 16; i++) { double a = r.nextDouble() * Math.PI * 2; Grano.suelta(l, b.getX() + .5 + Math.cos(a) * .5, b.getY() + .02, b.getZ() + .5 + Math.sin(a) * .5, -Math.cos(a) * .012, .05 + r.nextDouble() * .06, -Math.sin(a) * .012, c[r.nextInt(3)], .06F, .12F, 22 + r.nextInt(14), i % 5 == 0); } if (m.player.blockPosition().closerThan(b, 18)) l.playLocalSound(b, t.getInt("c") == 3 ? SoundEvents.SAND_BREAK : SoundEvents.AZALEA_LEAVES_PLACE, SoundSource.BLOCKS, .35F, 1.2F + r.nextFloat() * .4F, false); }
            case "dice" -> di(Component.translatable(t.getString("c")), 90);
            case "senal" -> manda(t.getDouble("x"), t.getDouble("y"), t.getDouble("z"), t.getDouble("a"), t.getDouble("c"), t.getInt("color"), 60);
            case "oye" -> oye(m, l, t);
            case "une" -> { une = 0; uneEn = BlockPos.of(t.getLong("b")); uneRumbo = t.getInt("rumbo"); suena(SoundEvents.BEACON_ACTIVATE, .7F, .6F); suena(SoundEvents.EVOKER_PREPARE_SUMMON, .5F, 1.4F); }
            default -> { }
        }
    }
    private static void manda(double x, double y, double z, double a, double b, int color, int dura) { Senal s = new Senal(); double dx = a - x, dz = b - z, d = Math.sqrt(dx * dx + dz * dz); if (d < 1) return; double k = Math.min(1, 26 / d); s.x = x; s.y = y; s.z = z; s.a = x + dx * k; s.b = z + dz * k; s.color = color; s.dura = dura; VAN.add(s); }
    private static Component linea; private static int queda; private static void di(Component c, int dura) { linea = c; queda = dura; }
    @SubscribeEvent public static void alDibujar(RenderGuiEvent.Post e) {
        Minecraft m = Minecraft.getInstance(); if (linea == null || queda <= 0 || m.options.hideGui || m.screen != null) return; var g = e.getGuiGraphics(); int al = Math.min(255, queda * 16), w = e.getWindow().getGuiScaledWidth(), y = e.getWindow().getGuiScaledHeight() - 88; if (al < 12) return; var l = m.font.split(linea, 230); y -= (l.size() - 1) * 10;
        for (var s : l) { int a = m.font.width(s); g.fill(w / 2 - a / 2 - 5, y - 2, w / 2 + a / 2 + 5, y + 9, al * 5 / 10 << 24 | 0x140E0A); g.drawString(m.font, s, w / 2 - a / 2, y, al << 24 | 0xF6E8C8, true); y += 11; }
    }
    private static void suena(SoundEvent e, float v, float t) { Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(e, t, v)); }

    /** Lo que el lugar contesta: de donde viene, como esta y que se aprendio. */
    private static void oye(Minecraft m, ClientLevel l, CompoundTag t) {
        int e = Mth.clamp(t.getInt("etapa"), 0, 4); Vec3 p = m.player.position(); boolean medio = t.getBoolean("medio"); int[] c = ETAPA[e]; RandomSource r = l.random;
        for (int i = 0; i < 48; i++) { double a = i * Math.PI / 24; Grano.suelta(l, p.x + Math.cos(a) * .8, p.y + .05, p.z + Math.sin(a) * .8, Math.cos(a) * .22, .01, Math.sin(a) * .22, c[i % 2], .08F, 0, 26, i % 3 == 0); }
        Vec3 v = medio ? new Vec3(t.getInt("x") + .5 - p.x, 0, t.getInt("z") + .5 - p.z) : Vec3.ZERO; double d = v.length(); if (medio && d > 3) manda(p.x, p.y, p.z, t.getInt("x") + .5, t.getInt("z") + .5, c[0], 90); Vec3 s = d < 1 ? p : p.add(v.normalize().scale(8));
        SoundEvent q = switch (e) { case 1 -> SoundEvents.POINTED_DRIPSTONE_DRIP_WATER; case 2 -> SoundEvents.AMETHYST_BLOCK_CHIME; case 3 -> SoundEvents.SAND_HIT; case 4 -> SoundEvents.AZALEA_LEAVES_STEP; default -> SoundEvents.GRASS_STEP; }; for (int i = 0; i < 5; i++) { final float to = .7F + i * .12F; tarde.add(new Tarde(i * 11, () -> l.playLocalSound(s.x, s.y + 1, s.z, q, SoundSource.BLOCKS, 1.6F, to, false))); }
        List<Component> dice = new ArrayList<>(); dice.add(Component.translatable("codecinis.lugares.oye." + Zona.ETAPA[e])); String su = t.getString("suelo"); if (!su.isEmpty()) dice.add(Component.translatable("codecinis.lugares.aprende", Naipes.TODAS.get(su).nombre()));
        if (t.contains("otra")) { String[] o = t.getString("otra").split("\\|"); double ox = Double.parseDouble(o[0]) + .5, oz = Double.parseDouble(o[1]) + .5; tarde.add(new Tarde(40, () -> manda(p.x, p.y, p.z, ox, oz, 0xF0DCA8, 100))); dice.add(Component.translatable("codecinis.lugares.otra", (int) Math.hypot(ox - p.x, oz - p.z), rumbo(ox - p.x, oz - p.z))); }
        for (int i = 0; i < dice.size(); i++) { Component x = dice.get(i); tarde.add(new Tarde(i * 55, () -> { di(x, 70); if (x != dice.get(0)) suena(SoundEvents.BOOK_PAGE_TURN, .8F, 1.2F); })); }
    }
    public static Component rumbo(double x, double z) { int k = Math.floorMod((int) Math.round(Math.atan2(x, -z) / (Math.PI / 4)), 8); return Component.translatable("codecinis.lugares.rumbo." + k); }
    private record Tarde(int en, Runnable haz) { } private static final List<Tarde> tarde = new ArrayList<>(); private static final Map<Tarde, Integer> ESPERA = new IdentityHashMap<>();

    @SubscribeEvent public static void pasa(TickEvent.ClientTickEvent e) {
        Minecraft m = Minecraft.getInstance(); if (e.phase != TickEvent.Phase.END || m.level == null || m.player == null || m.isPaused()) return; ClientLevel l = m.level; RandomSource r = l.random; base++; if (queda > 0) queda--;
        for (Iterator<Tarde> i = tarde.iterator(); i.hasNext(); ) { Tarde t = i.next(); int n = ESPERA.merge(t, 1, Integer::sum); if (n < t.en) continue; i.remove(); ESPERA.remove(t); m.execute(t.haz); }
        for (Iterator<Senal> i = VAN.iterator(); i.hasNext(); ) { Senal s = i.next(); if (++s.edad > s.dura) { i.remove(); continue; } for (int j = 0; j < 3; j++) { double k = (s.edad + j / 3.0) / s.dura, on = Math.sin(k * 22) * .35, x = Mth.lerp(k, s.x, s.a), z = Mth.lerp(k, s.z, s.b), y = piso(l, x, z, s.y); double lx = s.b - s.z, lz = s.x - s.a, d = Math.max(.01, Math.hypot(lx, lz)); Grano.suelta(l, x + lx / d * on, y + .06, z + lz / d * on, 0, .012, 0, j == 0 ? 0xFFF8E0 : s.color, .09F, 0, 24 + r.nextInt(12), j == 0); } }
        aire(m, l, r); if (une >= 0) une(m, l, r); escucha(m, l, r);
    }
    private static double piso(ClientLevel l, double x, double z, double y) { BlockPos.MutableBlockPos b = new BlockPos.MutableBlockPos(x, y + 3, z); for (int i = 0; i < 9; i++) { if (!l.getBlockState(b).getCollisionShape(l, b).isEmpty()) return b.getY() + l.getBlockState(b).getCollisionShape(l, b).max(net.minecraft.core.Direction.Axis.Y); b.move(0, -1, 0); } return y; }

    /** Agachado y quieto tres segundos, con el libro abierto en la mano. A la mitad ya se nota que viene algo. */
    private static void escucha(Minecraft m, ClientLevel l, RandomSource r) {
        var p = m.player; boolean si = p.isShiftKeyDown() && p.onGround() && m.screen == null && ClientBook.isActive() && !p.isUsingItem() && !p.swinging && p.position().distanceToSqr(donde) < .0004; donde = p.position(); if (!si) { quieto = 0; if (!p.isShiftKeyDown()) oyo = false; return; } if (oyo) return; quieto++;
        if (quieto > 15) { float k = Math.min(1, (quieto - 15) / 45F); for (int i = 0; i < 2; i++) { double a = r.nextDouble() * Math.PI * 2, w = 2.6 * (1 - k) + .7; Grano.suelta(l, p.getX() + Math.cos(a) * w, p.getY() + .05, p.getZ() + Math.sin(a) * w, -Math.cos(a) * .05, .01, -Math.sin(a) * .05, r.nextBoolean() ? 0xFFE0A0 : 0xD8C8A8, .06F, 0, 18, r.nextInt(3) == 0); } if (quieto % 15 == 0) suena(SoundEvents.NOTE_BLOCK_BASEDRUM.value(), .12F + .12F * k, .5F); }
        if (quieto >= 60) { quieto = 0; oyo = true; CompoundTag t = new CompoundTag(); t.putString("hace", "oye"); Hilo.pide("lugares", t); }
    }
    /** Lo que flota en un lugar que recuerda: polen y luces, polvo, o hojas. Poco. */
    private static void aire(Minecraft m, ClientLevel l, RandomSource r) {
        if (com.codecinis.client.vivo.Vivo.anda()) return; /* con el mundo vivo, el lugar ya se nota en todo lo que hay */ int e = aqui.getInt("etapa"), g = aqui.getInt("grado"); if (e < 2 || !aqui.getBoolean("medio") || r.nextInt(e == 3 ? 6 : 5 - Math.min(3, g)) != 0) return; Vec3 p = m.player.position(); double x = aqui.getInt("x") + r.nextInt(41) - 20, z = aqui.getInt("z") + r.nextInt(41) - 20; if (p.distanceToSqr(x, p.y, z) > 30 * 30) return; double y = piso(l, x, z, p.y); int[] c = ETAPA[e]; boolean noche = l.isNight();
        switch (e) { case 2 -> Grano.suelta(l, x, y + .3 + r.nextDouble() * 1.6, z, (r.nextDouble() - .5) * .03, .006, (r.nextDouble() - .5) * .03, noche ? 0xF4F890 : c[r.nextInt(2)], noche ? .08F : .06F, 0, 90, noche || r.nextInt(3) == 0); case 3 -> Grano.suelta(l, x, y + .1 + r.nextDouble() * .5, z, .07, .004, .02, c[r.nextInt(2)], .05F, 0, 60, false); default -> Grano.suelta(l, x, y + 3 + r.nextDouble() * 2, z, .012, -.02, .008, c[r.nextInt(2)], .08F, .02F, 110, false); }
    }
    /** La union: los pixeles suben por el jugador, van al Abuelo y vuelven a la tierra en todas direcciones. */
    private static void une(Minecraft m, ClientLevel l, RandomSource r) {
        int t = une++; if (t > 200) { une = -1; return; } int[] c = uneRumbo == 0 ? new int[] {0x8FD05A, 0xF8F0B0, 0xF08CA8} : uneRumbo == 1 ? new int[] {0xF0DCA8, 0x7AB8C8, 0xFFF6E2} : new int[] {0xC85A3A, 0x3A2420, 0xE8A060}; Vec3 p = m.player.position(), b = Vec3.atBottomCenterOf(uneEn);
        if (t < 90) for (int i = 0; i < 5; i++) { double a = t * .25 + i * 1.257, h = (t % 45) / 45.0 * 2; Grano.suelta(l, p.x + Math.cos(a) * .7, p.y + h, p.z + Math.sin(a) * .7, 0, .02, 0, c[i % 3], .08F, 0, 26, i % 2 == 0); }
        if (t > 40 && t < 130) for (int i = 0; i < 6; i++) { double k = r.nextDouble(); Vec3 q = p.add(0, 1, 0).lerp(b.add(0, 1.4, 0), k); Grano.suelta(l, q.x, q.y + Math.sin(k * Math.PI) * .8, q.z, (b.x - p.x) * .02, 0, (b.z - p.z) * .02, c[r.nextInt(3)], .07F, 0, 20, true); }
        if (t == 110) { suena(SoundEvents.TOTEM_USE, .45F, .8F); suena(SoundEvents.FUNGUS_BREAK, 1, .5F); for (int i = 0; i < 10; i++) { double a = i * Math.PI / 5; manda(b.x, b.y, b.z, b.x + Math.cos(a) * 24, b.z + Math.sin(a) * 24, c[i % 3], 80); } for (int i = 0; i < 160; i++) { double a = r.nextDouble() * Math.PI * 2, f = r.nextDouble() * .35; Grano.suelta(l, b.x, b.y + 1.6, b.z, Math.cos(a) * f, .15 + r.nextDouble() * .35, Math.sin(a) * f, c[r.nextInt(3)], .10F, .5F, 50 + r.nextInt(30), i % 4 == 0); } }
    }
    @SubscribeEvent public static void sale(ClientPlayerNetworkEvent.LoggingOut e) { son = new CompoundTag(); red = new CompoundTag(); aqui = new CompoundTag(); VAN.clear(); tarde.clear(); ESPERA.clear(); une = -1; }
}
