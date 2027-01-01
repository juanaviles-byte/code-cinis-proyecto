package com.codecinis.client.animales;

import com.codecinis.CodeCinis;
import com.codecinis.animales.*;
import com.codecinis.client.bloques.Gusto;
import com.codecinis.client.cuerpos.Grano;
import com.codecinis.core.animales.*;
import com.codecinis.hilo.Hilo;
import com.mojang.math.Axis;
import java.lang.reflect.Field;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.*;
import net.minecraft.tags.*;
import net.minecraft.util.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.*;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.*;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.registries.ForgeRegistries;

/** Lo que este juego sabe de cada animal que ve, y como responde al lugar: pisa, se ensucia, se moja, se sacude y hace sus cosas. Solo se ve. */
@Mod.EventBusSubscriber(modid = CodeCinis.ID, value = Dist.CLIENT)
public final class VistaAnimales {
    static final class Uno { Tierra tierra; int manera, mal; float fuerza = 1; Pinturas.Hecha piel; /** Lo que lleva pegado, de 0 a 1. */ float agua, abajo, arriba; int colorAbajo = 0x6A4A30, colorArriba = 0xF4F8FC; float anduvo; boolean enAire; double cae; int sacude = -1, seco, muda; Costumbre.Gesto gesto; BlockPos donde; int desde, dura; long visto; }
    private static final Map<Integer, Uno> SON = new HashMap<>(); private static int ticks, presupuesto; public static long nanos; private static ClientLevel mundo;
    private VistaAnimales() { }
    static boolean va() { return Gusto.VIVO.si(); }
    static Uno de(Entity e) { Uno u = SON.get(e.getId()); if (u != null) u.visto = ticks; return u; }

    @Mod.EventBusSubscriber(modid = CodeCinis.ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD) public static final class Arranca {
        @SubscribeEvent public static void listo(FMLClientSetupEvent e) { e.enqueueWork(() -> { Hilo.escucha("animal", VistaAnimales::llega); Hilo.escucha("costumbre", VistaAnimales::hace); com.codecinis.client.calidad.Calidad.alCambiar(Pinturas::olvida); }); }
        /** La piel va primero de todo, para que la montura, el collar o las manchas del caballo queden encima. */
        @SubscribeEvent @SuppressWarnings({"unchecked", "rawtypes"}) public static void capas(EntityRenderersEvent.AddLayers e) {
            Pinturas.olvida(); for (String n : Animales.nombres()) { EntityType<?> t = ForgeRegistries.ENTITY_TYPES.getValue(new net.minecraft.resources.ResourceLocation(n)); EntityRenderer<?> r = Minecraft.getInstance().getEntityRenderDispatcher().renderers.get(t); if (!(r instanceof LivingEntityRenderer q)) continue; CapaAnimal c = new CapaAnimal(q, e.getEntityModels(), false); List<RenderLayer> l = lista(q); if (l != null) l.add(0, c); else q.addLayer(c); if (t == EntityType.SLIME && l != null) for (int i = 0; i < l.size(); i++) if (l.get(i) instanceof net.minecraft.client.renderer.entity.layers.SlimeOuterLayer) l.set(i, new CapaBaba(q, e.getEntityModels())); if (t == EntityType.SHEEP) q.addLayer(new CapaAnimal(q, e.getEntityModels(), true)); }
        }
        private static Field cual; @SuppressWarnings({"unchecked", "rawtypes"}) private static List<RenderLayer> lista(LivingEntityRenderer q) { try { if (cual == null) for (Field f : LivingEntityRenderer.class.getDeclaredFields()) if (f.getType() == List.class) { f.setAccessible(true); cual = f; } return cual == null ? null : (List<RenderLayer>) cual.get(q); } catch (IllegalAccessException | RuntimeException x) { return null; } }
    }

    // ------------------------------------------------------------------ lo que llega
    private static void llega(CompoundTag t) {
        int i = t.getInt("i"); boolean nuevo = !SON.containsKey(i); Uno u = SON.computeIfAbsent(i, k -> new Uno()); Tierra o = Tierra.de(t.getByte("o")); int c = t.getByte("c"); boolean cambia = !nuevo && u.tierra != null && (u.tierra != o || u.mal < c); u.tierra = o; u.mal = c; u.visto = ticks; ClientLevel l = Minecraft.getInstance().level; Entity e = l == null ? null : l.getEntity(i); if (e != null) u.manera = Pelaje.manera(e.getUUID().getMostSignificantBits() ^ e.getUUID().getLeastSignificantBits()); else u.manera = -1;
        if (cambia && e != null) u.muda = 34;
    }
    private static void hace(CompoundTag t) { Uno u = SON.get(t.getInt("i")); if (u == null) return; int g = t.getByte("g"); if (g < 0 || g >= Costumbre.Gesto.values().length) { u.gesto = null; return; } u.gesto = Costumbre.Gesto.values()[g]; u.donde = BlockPos.of(t.getLong("b")); u.desde = ticks; u.dura = t.getShort("t"); }

    // ------------------------------------------------------------------ cada paso del tiempo
    @SubscribeEvent public static void alPasar(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return; Minecraft m = Minecraft.getInstance(); Pinturas.otroTick(); if (m.level != mundo) { mundo = m.level; SON.clear(); } if (m.level == null || m.player == null || m.isPaused() || !va()) return; ticks++; long t0 = System.nanoTime(); presupuesto = switch (com.codecinis.client.calidad.Calidad.actual()) { case LIGERO -> 12; case NORMAL -> 40; case ALTO -> 80; case MAXIMO -> 140; };
        for (Iterator<Map.Entry<Integer, Uno>> i = SON.entrySet().iterator(); i.hasNext(); ) { var q = i.next(); Uno u = q.getValue(); if (!(m.level.getEntity(q.getKey()) instanceof LivingEntity a)) { if (ticks - u.visto > 400) i.remove(); continue; } u.visto = ticks; if (u.manera < 0) u.manera = Pelaje.manera(a.getUUID().getMostSignificantBits() ^ a.getUUID().getLeastSignificantBits()); double d = a.distanceToSqr(m.gameRenderer.getMainCamera().getPosition()); u.fuerza = Animales.fuerza(a.getType()); if (d < 48 * 48) vive(m.level, a, u, d < 24 * 24); }
        nanos += System.nanoTime() - t0;
    }
    private static boolean barro(BlockState s) { return s.is(Blocks.MUD) || s.is(Blocks.CLAY) || s.is(Blocks.MUDDY_MANGROVE_ROOTS) || s.is(Blocks.FARMLAND) || s.is(Blocks.SOUL_SOIL); } private static boolean polvo(BlockState s) { return s.is(BlockTags.SAND) || s.is(Blocks.DIRT_PATH) || s.is(Blocks.COARSE_DIRT) || s.is(Blocks.SOUL_SAND) || s.is(Blocks.GRAVEL); } private static boolean nieve(BlockState s) { return s.is(BlockTags.SNOW) || s.is(Blocks.POWDER_SNOW); }

    private static void vive(ClientLevel l, LivingEntity a, Uno u, boolean cerca) {
        RandomSource r = a.getRandom(); BlockPos b = a.blockPosition(), bajo = a.getOnPos(); BlockState s = l.getBlockState(bajo), en = l.getBlockState(b); if (nieve(en)) { s = en; bajo = b; } boolean acuatico = a instanceof WaterAnimal || a instanceof net.minecraft.world.entity.animal.axolotl.Axolotl || a instanceof net.minecraft.world.entity.monster.Guardian || a instanceof net.minecraft.world.entity.monster.Drowned, agua = a.isInWater(), llueve = false, nieva = false; float w = a.getBbWidth(), h = a.getBbHeight();
        if (l.isRaining() && l.canSeeSky(b.above()) && l.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, b.getX(), b.getZ()) <= b.getY() + 1) { var q = l.getBiome(b).value().getPrecipitationAt(b); llueve = q == Biome.Precipitation.RAIN; nieva = q == Biome.Precipitation.SNOW; }
        // ---- el agua, la lluvia y el calor
        if (!acuatico) {
            if (agua) { u.agua = Math.min(1, u.agua + .08F); u.abajo = Math.max(0, u.abajo - .03F); u.arriba = Math.max(0, u.arriba - .04F); u.seco = 0; } else if (llueve) { u.agua = Math.min(.8F, u.agua + .004F); u.abajo = Math.max(0, u.abajo - .0015F); u.arriba = Math.max(0, u.arriba - .01F); if (cerca && r.nextInt(3) == 0) { double[] p = lomo(a, r); grano(l, p[0], p[1], p[2], r.nextGaussian() * .03, .06 + r.nextDouble() * .05, r.nextGaussian() * .03, 0x9CC4E0, .5F, 12); } } else { boolean fuego = l.getBrightness(net.minecraft.world.level.LightLayer.BLOCK, b) > 12; u.agua = Math.max(0, u.agua - (fuego ? .008F : .0016F)); if (cerca && fuego && u.agua > .2F && r.nextInt(6) == 0) { double[] p = lomo(a, r); grano(l, p[0], p[1], p[2], 0, .03, 0, 0xDDE4E8, -.02F, 26); } u.seco++; }
            if (u.sacude < 0 && !agua && !llueve && u.seco > 16 && u.agua > .45F && a.onGround() && u.fuerza == 1 && r.nextInt(14) == 0) { u.sacude = 0; l.playLocalSound(a.getX(), a.getY(), a.getZ(), SoundEvents.WOLF_SHAKE, SoundSource.NEUTRAL, .35F, 1.5F - Math.min(.8F, w * .5F), false); }
            // ---- lo que cae del cielo se junta en el lomo
            boolean quieto = a.getDeltaMovement().horizontalDistanceSqr() < .0006; if (nieva) pega(u, true, 0xF6FAFD, quieto ? .0022F : .0008F); else if (u.arriba > 0 && a.level().getBiome(b).value().getBaseTemperature() > .5F && ticks % 4 == 0) u.arriba = Math.max(0, u.arriba - .006F);
            if (ticks % 40 == a.getId() % 40 && quieto) { BlockState copa = copa(l, b.above((int) Math.ceil(h))); if (copa != null && !nieva) pega(u, true, hoja(l, copa, b), .10F); if (l.dimension() == net.minecraft.world.level.Level.NETHER && Animales.tierra(l, b) == Tierra.BASALTO) pega(u, true, 0xA8A6A4, .08F); }
            if (u.arriba > .82F && u.sacude < 0 && u.fuerza == 1 && r.nextInt(120) == 0) u.sacude = 0;
        }
        if (u.sacude >= 0) { if (cerca) for (int i = 0; i < 6; i++) { double g = r.nextDouble() * Math.PI * 2, k = .10 + r.nextDouble() * .10; boolean deAgua = u.agua > .3F && r.nextBoolean(); grano(l, a.getX() + Math.cos(g) * w * .5, a.getY() + h * (.45 + .4 * r.nextDouble()), a.getZ() + Math.sin(g) * w * .5, Math.cos(g) * k, .08 + r.nextDouble() * .10, Math.sin(g) * k, deAgua || u.arriba + u.abajo < .1F ? 0xA8CCE6 : u.arriba > u.abajo ? u.colorArriba : u.colorAbajo, .55F, 26); } if (++u.sacude > 18) { u.sacude = -1; u.agua *= .12F; u.arriba = 0; u.abajo *= .5F; } }
        // ---- pisar
        if (a.onGround() && !agua) {
            float d = (float) Math.sqrt(a.getDeltaMovement().horizontalDistanceSqr()); d = Math.max(d, (float) Math.hypot(a.getX() - a.xo, a.getZ() - a.zo)); u.anduvo += d;
            if (u.enAire && u.cae > .8) { int c = suelo(l, bajo, s, a); int n = (int) Math.min(18, 5 + u.cae * 5); if (cerca) for (int i = 0; i < n; i++) { double g = i * Math.PI * 2 / n + r.nextDouble() * .4; grano(l, a.getX() + Math.cos(g) * w * .5, a.getY() + .05, a.getZ() + Math.sin(g) * w * .5, Math.cos(g) * .09, .05 + r.nextDouble() * .05, Math.sin(g) * .09, tono(c, r), .45F, 24); } } u.enAire = false; u.cae = 0;
            float paso = .45F + w * .5F; if (u.anduvo > paso) {
                u.anduvo = 0; boolean arena = polvo(s), lodo = barro(s) || llueve && s.is(BlockTags.DIRT), frio = nieve(s); int c = suelo(l, bajo, s, a); float rapido = Math.min(1, d * 5); if (lodo) pega(u, false, Pelaje.por(c, .72F), .05F); else if (arena) pega(u, false, c, .022F); else if (frio) pega(u, false, 0xF2F7FB, .03F); else u.abajo = Math.max(0, u.abajo - .004F);
                if (cerca && !s.isAir()) { int n = arena || frio ? 4 + (int) (rapido * 7) : lodo ? 4 + (int) (rapido * 3) : 1 + (int) (rapido * 3); double g = Math.toRadians(a.yBodyRot), bx = Math.sin(g), bz = -Math.cos(g); for (int i = 0; i < n; i++) grano(l, a.getX() + bx * w * .3 + r.nextGaussian() * w * .22, a.getY() + .04, a.getZ() + bz * w * .3 + r.nextGaussian() * w * .22, bx * .05 * (1 + rapido * 1.6) + r.nextGaussian() * .025, .04 + r.nextDouble() * (.05 + .07 * rapido), bz * .05 * (1 + rapido * 1.6) + r.nextGaussian() * .025, tono(c, r), arena ? .35F : .5F, arena ? 30 : 20); }
            }
        } else if (!agua && !a.onGround()) { u.enAire = true; if (a.getDeltaMovement().y < 0) u.cae += -a.getDeltaMovement().y; } else { u.enAire = false; u.cae = 0; }
        if (cerca) { aire(l, a, u, r); if (u.gesto != null) gesto(l, a, u, r); if (u.muda > 0) { u.muda--; Pinturas.Hecha p = u.piel; if (p != null) for (int i = 0; i < 7; i++) { double[] q = piel(a, r); grano(l, q[0], q[1], q[2], r.nextGaussian() * .015, .01, r.nextGaussian() * .015, p.colores[r.nextInt(p.colores.length)], .28F, 34); } } } else if (u.gesto != null && ticks - u.desde > u.dura) u.gesto = null;
    }
    /** Lo que sale de el sin que haga nada: vapor en el frio, petalos, chispas, esporas, y lo corrupto que se le deshace. */
    private static void aire(ClientLevel l, LivingEntity a, Uno u, RandomSource r) {
        if (u.tierra == null || u.fuerza <= 0) return; float w = a.getBbWidth(), h = a.getBbHeight(); boolean anda = a.getDeltaMovement().horizontalDistanceSqr() > .002;
        if (u.mal > 0 && r.nextInt(16 - u.mal * 4) == 0) { double[] p = piel(a, r); grano(l, p[0], p[1], p[2], r.nextGaussian() * .006, .018 + r.nextDouble() * .02, r.nextGaussian() * .006, r.nextInt(4) == 0 ? 0x9A4CF0 : 0x241A30, -.01F, 40); }
        if (a instanceof WaterAnimal) return; float calor = l.getBiome(a.blockPosition()).value().getBaseTemperature(); if (calor < .2F && (ticks + a.getId() * 7) % 64 < 5) { double g = Math.toRadians(a.yHeadRot), x = a.getX() - Math.sin(g) * w * .8, z = a.getZ() + Math.cos(g) * w * .8; grano(l, x, a.getEyeY() - .08, z, -Math.sin(g) * .035 + r.nextGaussian() * .006, .012, Math.cos(g) * .035 + r.nextGaussian() * .006, 0xE8F0F4, -.012F, 22); }
        switch (u.tierra) {
            case CEREZAL, FLORES -> { if (r.nextInt(anda ? 12 : 70) == 0) suelta(l, a, r, r.nextBoolean() ? u.tierra.a : u.tierra.b, .05F, 50); } case BOSQUE, ABEDUL, JUNGLA -> { if (r.nextInt(anda ? 20 : 140) == 0) suelta(l, a, r, u.tierra.a, .07F, 46); } case NIEVE -> { if (anda && r.nextInt(8) == 0) suelta(l, a, r, 0xF6FAFD, .08F, 34); } case DESIERTO, ROJIZA, PLAYA -> { if (anda && r.nextInt(7) == 0) suelta(l, a, r, u.tierra.pelo[2], .22F, 30); }
            case YERMO, BASALTO, ALMAS -> { if (r.nextInt(18) == 0) { double[] p = lomo(a, r); luz(l, p, u.tierra.brilla, r); } } case CREPUSCULO, PROFUNDA, TORCIDO -> { if (r.nextInt(34) == 0) { double[] p = lomo(a, r); luz(l, p, u.tierra.brilla, r); } } case HONGAL, CARMESI, OSCURO, FRONDOSA -> { if (r.nextInt(40) == 0) { double[] p = lomo(a, r); grano(l, p[0], p[1], p[2], r.nextGaussian() * .008, .02, r.nextGaussian() * .008, u.tierra.b, -.004F, 56); } } default -> { }
        }
    }
    private static void gesto(ClientLevel l, LivingEntity a, Uno u, RandomSource r) {
        int t = ticks - u.desde; if (t > u.dura || u.donde == null) { u.gesto = null; return; } BlockState s = l.getBlockState(u.donde); if (s.isAir()) return; int c = color(l, u.donde, s); float w = a.getBbWidth(), h = a.getBbHeight(); double x = u.donde.getX() + .5, z = u.donde.getZ() + .5;
        switch (u.gesto) {
            case REVUELCA, BANO -> { boolean lodo = barro(s), fri = nieve(s); if (t % 2 == 0) for (int i = 0; i < (u.gesto == Costumbre.Gesto.BANO ? 6 : 4); i++) { double g = r.nextDouble() * Math.PI * 2; grano(l, a.getX() + Math.cos(g) * w * .55, a.getY() + .06, a.getZ() + Math.sin(g) * w * .55, Math.cos(g) * .05, .07 + r.nextDouble() * .09, Math.sin(g) * .05, tono(c, r), u.gesto == Costumbre.Gesto.BANO ? .30F : .55F, 30); } pega(u, false, lodo ? Pelaje.por(c, .75F) : c, lodo ? .020F : .012F); if (!lodo || t > 30) pega(u, true, fri ? 0xF2F7FB : lodo ? Pelaje.por(c, .75F) : c, .010F); }
            case RASCA, AFILA -> { if (t % 5 == 0) { double dx = a.getX() - x, dz = a.getZ() - z, n = Math.max(.01, Math.hypot(dx, dz)); for (int i = 0; i < 3; i++) grano(l, x + dx / n * .56 + r.nextGaussian() * .1, a.getY() + h * (.4 + .5 * r.nextDouble()), z + dz / n * .56 + r.nextGaussian() * .1, dx / n * .03, .02, dz / n * .03, tono(c, r), .4F, 26); u.abajo = Math.max(0, u.abajo - .02F); u.arriba = Math.max(0, u.arriba - .02F); } }
            case ESCARBA -> { if (t % 3 == 0) { double g = Math.toRadians(a.yBodyRot); for (int i = 0; i < 4; i++) grano(l, a.getX() - Math.sin(g) * w * .6 + r.nextGaussian() * .08, a.getY() + .05, a.getZ() + Math.cos(g) * w * .6 + r.nextGaussian() * .08, Math.sin(g) * .10 + r.nextGaussian() * .03, .10 + r.nextDouble() * .07, -Math.cos(g) * .10 + r.nextGaussian() * .03, tono(c, r), .5F, 28); } }
            case PICOTEA, LAME -> { if (t % 9 == 0) { double g = Math.toRadians(a.yHeadRot); for (int i = 0; i < 2; i++) grano(l, a.getX() - Math.sin(g) * w * .8, a.getY() + (u.gesto == Costumbre.Gesto.LAME ? h * .6 : .06), a.getZ() + Math.cos(g) * w * .8, r.nextGaussian() * .03, .05, r.nextGaussian() * .03, tono(c, r), .5F, 18); } }
        }
    }

    // ------------------------------------------------------------------ el cuerpo entero se mueve al hacer lo suyo
    private static final Set<Integer> GIRADOS = new HashSet<>();
    @SubscribeEvent(priority = EventPriority.LOWEST) public static void antes(RenderLivingEvent.Pre<?, ?> e) {
        LivingEntity a = e.getEntity(); if (!Animales.es(a.getType()) || !va()) return; Uno u = SON.get(a.getId()); if (u == null || u.sacude < 0 && u.gesto == null) return; var p = e.getPoseStack(); float pa = e.getPartialTick(), h = a.getBbHeight(); p.pushPose(); GIRADOS.add(a.getId()); float cuerpo = -Mth.rotLerp(pa, a.yBodyRotO, a.yBodyRot);
        if (u.sacude >= 0) { float t = (u.sacude + pa) / 18, k = Mth.sin(t * Mth.PI) * 11 * Mth.sin((u.sacude + pa) * 2.1F); p.mulPose(Axis.YP.rotationDegrees(cuerpo)); p.mulPose(Axis.ZP.rotationDegrees(k)); p.mulPose(Axis.YP.rotationDegrees(-cuerpo)); return; }
        float t = ticks - u.desde + pa, sube = Mth.clamp(Math.min(t / 12, (u.dura - t) / 12), 0, 1); sube = sube * sube * (3 - 2 * sube); p.mulPose(Axis.YP.rotationDegrees(cuerpo));
        switch (u.gesto) {
            case REVUELCA -> { float g = sube * (96 + 34 * Mth.sin(t * .30F)); p.translate(0, a.getBbWidth() * .42F * sube, 0); p.mulPose(Axis.ZP.rotationDegrees(g)); p.translate(0, -h * .30F * sube, 0); } case BANO -> { p.translate(0, -h * .16F * sube + .02F * Mth.sin(t * 1.3F) * sube, 0); p.mulPose(Axis.ZP.rotationDegrees(9 * Mth.sin(t * .85F) * sube)); p.mulPose(Axis.YP.rotationDegrees(7 * Mth.sin(t * .55F) * sube)); }
            case RASCA -> { p.translate(0, 0, .09F * Mth.sin(t * .42F) * sube); p.mulPose(Axis.ZP.rotationDegrees(4 * sube + 2 * Mth.sin(t * .42F) * sube)); } case AFILA -> { p.mulPose(Axis.XP.rotationDegrees(-24 * sube)); p.translate(0, .03F * Mth.sin(t * 1.1F) * sube, 0); } case ESCARBA -> { p.mulPose(Axis.XP.rotationDegrees((9 + 4 * Mth.sin(t * 1.2F)) * sube)); } case PICOTEA -> p.mulPose(Axis.XP.rotationDegrees(Math.max(0, Mth.sin(t * .70F)) * 22 * sube)); case LAME -> p.mulPose(Axis.XP.rotationDegrees(3 * Mth.sin(t * .5F) * sube));
        } p.mulPose(Axis.YP.rotationDegrees(-cuerpo));
    }
    @SubscribeEvent(priority = EventPriority.HIGHEST) public static void despues(RenderLivingEvent.Post<?, ?> e) { if (GIRADOS.remove(e.getEntity().getId())) e.getPoseStack().popPose(); }

    // ------------------------------------------------------------------ ayudas
    private static void pega(Uno u, boolean arriba, int c, float k) { if (arriba) { u.colorArriba = u.arriba < .08F ? c : Pelaje.mezcla(u.colorArriba, c, .04F); u.arriba = Math.min(1, u.arriba + k); } else { u.colorAbajo = u.abajo < .08F ? c : Pelaje.mezcla(u.colorAbajo, c, .06F); u.abajo = Math.min(1, u.abajo + k); } }
    /** Un grano no alumbra: con la luz de la luna se ve como lo de al lado. */
    static int deNoche(ClientLevel l, double x, double y, double z, int c) { BlockPos b = BlockPos.containing(x, y + .2, z); int q = l.getBrightness(net.minecraft.world.level.LightLayer.BLOCK, b), s = l.getBrightness(net.minecraft.world.level.LightLayer.SKY, b); return Pelaje.por(c, Math.max(.12F, Math.max(q, s * l.getSkyDarken(1)) / Math.max(1F, Math.max(q, s)))); }
    private static int tono(int c, RandomSource r) { return Pelaje.por(c, .80F + .36F * r.nextFloat()); }
    private static void grano(ClientLevel l, double x, double y, double z, double vx, double vy, double vz, int c, float cae, int dura) { if (presupuesto-- > 0) Grano.suelta(l, x, y, z, vx, vy, vz, deNoche(l, x, y, z, c), 1, cae, dura - 4 + l.random.nextInt(9), false); }
    private static void luz(ClientLevel l, double[] p, int c, RandomSource r) { if (c != 0 && presupuesto-- > 0) Grano.suelta(l, p[0], p[1], p[2], r.nextGaussian() * .01, .02 + r.nextDouble() * .02, r.nextGaussian() * .01, c, 1, -.008F, 30 + r.nextInt(20), true); }
    private static void suelta(ClientLevel l, LivingEntity a, RandomSource r, int c, float cae, int dura) { double[] p = lomo(a, r); grano(l, p[0], p[1], p[2], r.nextGaussian() * .012, .01, r.nextGaussian() * .012, tono(c, r), cae, dura); }
    private static double[] lomo(LivingEntity a, RandomSource r) { double w = a.getBbWidth() * .42; return new double[] {a.getX() + (r.nextDouble() * 2 - 1) * w, a.getY() + a.getBbHeight() * (.78 + .2 * r.nextDouble()), a.getZ() + (r.nextDouble() * 2 - 1) * w}; } private static double[] piel(LivingEntity a, RandomSource r) { double g = r.nextDouble() * Math.PI * 2, w = a.getBbWidth() * .5; return new double[] {a.getX() + Math.cos(g) * w, a.getY() + a.getBbHeight() * (.15 + .8 * r.nextDouble()), a.getZ() + Math.sin(g) * w}; }
    private static BlockState copa(ClientLevel l, BlockPos b) { BlockPos.MutableBlockPos p = b.mutable(); for (int i = 0; i < 9; i++, p.move(0, 1, 0)) { BlockState s = l.getBlockState(p); if (s.is(BlockTags.LEAVES)) return s; if (!s.isAir() && !s.getCollisionShape(l, p).isEmpty()) return null; } return null; }
    private static int hoja(ClientLevel l, BlockState s, BlockPos b) { return Pelaje.por(color(l, b, s), 1.25F); } private static int suelo(ClientLevel l, BlockPos b, BlockState s, Entity a) { return s.isAir() ? 0x7A6248 : color(l, b, s); }
    private static final Map<BlockState, int[]> COLOR = new IdentityHashMap<>();
    /** El color medio del dibujo que este puesto, por encima. */
    static int color(ClientLevel l, BlockPos b, BlockState s) {
        int[] c = COLOR.computeIfAbsent(s, k -> { try { Minecraft m = Minecraft.getInstance(); TextureAtlasSprite t = m.getBlockRenderer().getBlockModelShaper().getParticleIcon(k); int w = t.contents().width(), h = t.contents().height(); long r = 0, g = 0, z = 0, n = 0; for (int i = 0; i < 64; i++) { int q = t.getPixelRGBA(0, (i & 7) * w / 8 + w / 16, (i >> 3) * h / 8 + h / 16); if (q >>> 24 < 30) continue; r += q & 255; g += q >> 8 & 255; z += q >> 16 & 255; n++; } if (n == 0) return new int[] {0x8A7A66, 0}; return new int[] {(int) (r / n) << 16 | (int) (g / n) << 8 | (int) (z / n), k.is(BlockTags.LEAVES) ? 1 : 0}; } catch (RuntimeException x) { return new int[] {0x8A7A66, 0}; } });
        if (c[1] == 0) return c[0]; int t = Minecraft.getInstance().getBlockColors().getColor(s, l, b, 0); return t == -1 ? c[0] : ((c[0] >> 16 & 255) * (t >> 16 & 255) / 255) << 16 | ((c[0] >> 8 & 255) * (t >> 8 & 255) / 255) << 8 | (c[0] & 255) * (t & 255) / 255;
    }
    /** Para mirarlos en el banco: todos hacen eso, o quedan con eso pegado. */ public static void prueba(int g, float agua, float abajo, float arriba, int c) { ClientLevel l = Minecraft.getInstance().level; SON.forEach((i, u) -> { Entity e = l.getEntity(i); if (e == null) return; if (g >= 0) { u.gesto = Costumbre.Gesto.values()[g]; u.donde = e.getOnPos(); u.desde = ticks; u.dura = 90; } u.agua = agua; u.abajo = abajo; u.arriba = arriba; u.colorAbajo = u.colorArriba = c; }); }
    /** Para medir. */ public static String dice() { String d = SON.size() + " animales; " + Pinturas.dice() + String.format(Locale.ROOT, "; dibujar %.4f ms cada uno; paso %.4f ms por tick", CapaAnimal.nanos / 1e6 / Math.max(1, CapaAnimal.dibujo), nanos / 1e6 / Math.max(1, ticks)); CapaAnimal.nanos = 0; CapaAnimal.dibujo = 0; nanos = 0; return d; }
}
