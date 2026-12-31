package com.codecinis.client.clima;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.Mth;
import net.minecraft.world.level.biome.*;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.FogType;
import net.minecraftforge.client.event.*;
import net.minecraftforge.client.event.sound.PlaySoundEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.*;

/** El color del agua de cada bioma, menos encendido, y lo que se ve al meter la cabeza: claro cerca del dia, oscuro en lo hondo y de noche. */
public final class Aguas {
    /** Cada bioma se cambia una sola vez: sus datos siguen vivos al salir y volver a entrar. */
    private static final Map<BiomeSpecialEffects, Integer> ERA = Collections.synchronizedMap(new WeakHashMap<>()); private static Field agua; private static boolean roto; private static ClientLevel mundo;
    private static float claro = .3F, hondo; private static final float[] COLOR = {.25F, .42F, .5F};
    private Aguas() { }

    /** Menos azul electrico, apenas mas verde. El de un pantano o un mar tibio se sigue reconociendo. */
    public static int calma(int c) { float[] h = java.awt.Color.RGBtoHSB(c >> 16 & 255, c >> 8 & 255, c & 255, null); float azul = Mth.clamp(1 - Math.abs(h[0] - .61F) / .14F, 0, 1); return java.awt.Color.HSBtoRGB(h[0] - .045F * azul, h[1] * (1 - .38F * azul), h[2] * (1 - .10F * azul)) & 0xFFFFFF; }
    private static void tine(ClientLevel l) {
        if (roto) return; try { for (Biome b : l.registryAccess().registryOrThrow(Registries.BIOME)) { BiomeSpecialEffects s = b.getSpecialEffects(); if (ERA.containsKey(s)) continue; if (agua == null) agua = busca(s); int c = s.getWaterColor(); ERA.put(s, c); agua.setInt(s, calma(c)); } } catch (ReflectiveOperationException | RuntimeException x) { roto = true; com.mojang.logging.LogUtils.getLogger().warn("Code Cinis: el agua queda con su color de siempre", x); }
    }
    /** Los nombres de adentro cambian de un entorno a otro: se busca por lo que guarda. */
    private static Field busca(BiomeSpecialEffects s) throws ReflectiveOperationException { int n = 0; for (Field f : BiomeSpecialEffects.class.getDeclaredFields()) if (!Modifier.isStatic(f.getModifiers()) && f.getType() == int.class && n++ == 1) { f.setAccessible(true); if (f.getInt(s) == s.getWaterColor()) return f; } throw new NoSuchFieldException("color del agua"); }

    @SubscribeEvent public static void alPasar(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return; Minecraft m = Minecraft.getInstance(); ClientLevel l = m.level; if (l != mundo) { mundo = l; if (l != null) { tine(l); hondo = 0; } } if (l == null || m.player == null) return; var c = m.gameRenderer.getMainCamera(); if (c.getFluidInCamera() != FogType.WATER) return;
        BlockPos b = c.getBlockPosition(); float h = Math.max(0, l.getHeight(Heightmap.Types.WORLD_SURFACE, b.getX(), b.getZ()) - (float) c.getPosition().y), dia = Mth.clamp((Mth.cos(l.getSunAngle(1)) + .12F) / .45F, 0, 1) * (1 - .45F * l.getRainLevel(1)), v = l.dimensionType().hasSkyLight() ? (.075F + .02F * l.getMoonBrightness()) * (1 - dia) + .62F * dia : .12F;
        claro += (v - claro) * .06F; hondo += (h - hondo) * .08F; int a = l.getBiome(b).value().getWaterColor(); float[] q = {(a >> 16 & 255) / 255F, (a >> 8 & 255) / 255F, (a & 255) / 255F}; float t = Math.max(q[0], Math.max(q[1], q[2])); for (int i = 0; i < 3; i++) COLOR[i] += (q[i] / Math.max(.01F, t) - COLOR[i]) * .06F;
    }
    /** Lo rojo se pierde primero y lo azul al final, como en el agua de verdad. */
    @SubscribeEvent(priority = EventPriority.LOW) public static void alPintar(ViewportEvent.ComputeFogColor e) {
        if (e.getCamera().getFluidInCamera() != FogType.WATER) return; var p = Minecraft.getInstance().player; float ve = p != null && p.hasEffect(net.minecraft.world.effect.MobEffects.NIGHT_VISION) ? Math.max(claro, .4F) : claro;
        e.setRed(COLOR[0] * ve * 1.1F * (float) Math.exp(-hondo * .075)); e.setGreen(COLOR[1] * ve * 1.12F * (float) Math.exp(-hondo * .036)); e.setBlue(COLOR[2] * ve * .84F * (float) Math.exp(-hondo * .030));
    }

    /** El ruido de la lluvia sube y baja con ella. */
    @SubscribeEvent public static void alSonar(PlaySoundEvent e) { var l = Minecraft.getInstance().level; var s = e.getSound(); if (l == null || s == null || s instanceof Llueve) return; String n = s.getLocation().getPath(); if (!n.equals("weather.rain") && !n.equals("weather.rain.above")) return; float k = l.getRainLevel(1); if (k < .97F) e.setSound(new Llueve(s, k * k * .85F + .05F)); }
    private static final class Llueve implements net.minecraft.client.resources.sounds.SoundInstance {
        private final net.minecraft.client.resources.sounds.SoundInstance s; private final float k; Llueve(net.minecraft.client.resources.sounds.SoundInstance s, float k) { this.s = s; this.k = k; }
        @Override public net.minecraft.resources.ResourceLocation getLocation() { return s.getLocation(); } @Override public net.minecraft.client.sounds.WeighedSoundEvents resolve(net.minecraft.client.sounds.SoundManager m) { return s.resolve(m); } @Override public net.minecraft.client.resources.sounds.Sound getSound() { return s.getSound(); } @Override public net.minecraft.sounds.SoundSource getSource() { return s.getSource(); } @Override public boolean isLooping() { return s.isLooping(); } @Override public boolean isRelative() { return s.isRelative(); } @Override public int getDelay() { return s.getDelay(); } @Override public float getVolume() { return s.getVolume() * k; } @Override public float getPitch() { return s.getPitch(); } @Override public double getX() { return s.getX(); } @Override public double getY() { return s.getY(); } @Override public double getZ() { return s.getZ(); } @Override public Attenuation getAttenuation() { return s.getAttenuation(); }
    }
}
