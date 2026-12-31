package com.codecinis.mas;

import com.codecinis.core.*;
import com.codecinis.hilo.Hilo;
import com.codecinis.maestro.Maestro;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.particles.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.tags.*;
import net.minecraft.world.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.event.entity.player.*;
import net.minecraftforge.eventbus.api.*;
import org.jetbrains.annotations.Nullable;

/**
 * Se cocina en el caldero de Minecraft, mirando el liquido: fuego debajo, se echa lo que se lleva, se revuelve a tiempo y se
 * envasa. Nada corre mientras nadie mira: el punto se calcula con la hora. Cada clase le hace algo propio a su brebaje, y eso
 * viaja en el frasco.
 */
public final class Alquimia {
    private static final String QUE = "caldo"; static final int CABEN = 6, CRUDO = 120, PUNTO = 480, PASADO = 1100;
    private static final MobEffect[] BIEN = {MobEffects.DAMAGE_BOOST, MobEffects.FIRE_RESISTANCE, MobEffects.REGENERATION, MobEffects.LUCK, MobEffects.DAMAGE_RESISTANCE, MobEffects.MOVEMENT_SPEED, MobEffects.NIGHT_VISION, MobEffects.INVISIBILITY};
    private static final MobEffect[] MAL = {null, MobEffects.MOVEMENT_SLOWDOWN, MobEffects.HUNGER, MobEffects.POISON, MobEffects.WEAKNESS, MobEffects.LEVITATION, MobEffects.GLOWING, MobEffects.BLINDNESS};
    /** Segundos que dura cada una al beberla. */
    private static final int[] DURA = {40, 60, 12, 50, 35, 50, 90, 25};
    private record Luego(long cuando, Runnable haz) { }
    private static final class E { long ensena; int ponzona, flechas, cede, guardada; long hasta; CompoundTag de, espera; final List<Luego> luego = new ArrayList<>(); }
    private static final Map<UUID, E> QUIEN = new HashMap<>();
    private Alquimia() { }
    private static E de(Player p) { return QUIEN.computeIfAbsent(p.getUUID(), u -> new E()); }
    private static int clase(Player p) { return com.codecinis.viva.Lista.hermana(p.getCapability(PlayerDataEvents.DATA).map(CodeCinisPlayerData::archetype).orElse(-1)); }
    private static void di(Player p, String c, Object... con) { p.displayClientMessage(Component.translatable("codecinis.alquimia." + c, con), true); }

    // ------------------------------------------------------------------ los calderos

    static final class Calderos extends SavedData {
        final Map<Long, CompoundTag> son = new HashMap<>();
        static Calderos de(ServerLevel l) { return l.getDataStorage().computeIfAbsent(t -> { Calderos c = new Calderos(); for (String k : t.getAllKeys()) c.son.put(Long.parseLong(k), t.getCompound(k)); return c; }, Calderos::new, "codecinis_calderos"); }
        @Override public CompoundTag save(CompoundTag t) { son.forEach((k, v) -> t.put(Long.toString(k), v)); return t; }
    }
    private static boolean caldero(BlockState s) { return s.is(Blocks.WATER_CAULDRON) || s.is(Blocks.LAVA_CAULDRON); }
    /** 0 nada, 1 fuego, 2 fuego de almas, 3 hielo. */
    private static int calor(ServerLevel l, BlockPos b) { BlockState s = l.getBlockState(b.below()); return s.is(Blocks.SOUL_FIRE) || s.is(Blocks.SOUL_CAMPFIRE) && s.getValue(CampfireBlock.LIT) ? 2 : s.is(BlockTags.ICE) || s.is(Blocks.SNOW_BLOCK) ? 3 : s.is(BlockTags.FIRE) || s.is(Blocks.MAGMA_BLOCK) || s.getBlock() instanceof CampfireBlock && s.getValue(CampfireBlock.LIT) || Materia.es(s, Materia.Tipo.BRASA) || Materia.es(s, Materia.Tipo.RESCOLDO) || s.is(Blocks.LAVA) ? 1 : 0; }
    /** 0 crudo, 1 a punto, 2 pasado. Reposar tarda el doble y aguanta mas. */
    private static int punto(ServerLevel l, CompoundTag c, int calor) { long t = l.getGameTime() - c.getLong("desde"); if (calor == 0) t /= 3; return t < CRUDO ? 0 : t < PASADO ? 1 : 2; }

    static void conecta() {
        // Lo que se toca con los botones: asi ninguna clase se queda con un boton que era para el mueble, el caldero o el cuerpo.
        Hilo.atiende("toca", (p, t) -> {
            ServerLevel l = p.serverLevel(); if (t.contains("ser")) { Entity q = l.getEntity(t.getInt("ser")); if (q == null || q.distanceToSqr(p) > 36) return; ItemStack m = p.getMainHandItem(); if (m.is(Registro.CARTA.get()) && q instanceof LivingEntity x) Cartas.captura(p, x, m); else if (m.is(Registro.BREBAJE.get()) && q instanceof LivingEntity x && !p.isShiftKeyDown()) m.getItem().interactLivingEntity(m, p, x, InteractionHand.MAIN_HAND); else q.interact(p, InteractionHand.MAIN_HAND); p.swing(InteractionHand.MAIN_HAND, true); return; }
            BlockPos b = BlockPos.of(t.getLong("b")); if (!com.codecinis.mas.Cargado.esta(l, b) || !p.blockPosition().closerThan(b, 7)) return; BlockState s = l.getBlockState(b); p.swing(InteractionHand.MAIN_HAND, true); if (t.getBoolean("pega")) revuelve(p, b); else if (caldero(s)) usa(p, b); else if (s.getBlock() instanceof Mueble || s.getBlock() instanceof Frascos.Mortero) s.use(l, p, InteractionHand.MAIN_HAND, new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(b), Direction.UP, b, false)); });
        Hilo.atiende(QUE, (p, t) -> { ServerLevel l = p.serverLevel(); BlockPos b = BlockPos.of(t.getLong("b")); if (!com.codecinis.mas.Cargado.esta(l, b) || !p.blockPosition().closerThan(b, 8)) return; CompoundTag c = Calderos.de(l).son.get(b.asLong()), r = new CompoundTag(); r.putLong("b", b.asLong()); if (c != null && caldero(l.getBlockState(b))) { r.merge(c); int k = calor(l, b); r.putInt("calor", k); r.putInt("punto", punto(l, c, k)); } Hilo.a(p, QUE, r); });
    }
    public static int[] notas(ItemStack s) { if (s.isEmpty()) return null; if (s.is(Registro.POLVO.get()) && s.hasTag()) { int[] v = s.getTag().getIntArray("notas"); return v.length == 8 ? v : null; } return Notas.de(BuiltInRegistries.ITEM.getKey(s.getItem()).toString()); }

    /** Si ese objeto hace algo en ese caldero. Lo preguntan los dos lados. */
    public static boolean sirve(BlockState s, ItemStack m) { return caldero(s) && (notas(m) != null || m.is(Items.HONEY_BOTTLE) || m.is(Items.MILK_BUCKET) || m.is(Items.GLASS_BOTTLE) || Herreria.arma(m) && !m.is(Items.STICK)); }
    public static boolean revuelve(BlockState s, ItemStack m) { return caldero(s) && (com.codecinis.manos.Manos.libre(m) || m.is(Items.STICK) || m.is(Items.WOODEN_SHOVEL)); }
    @SubscribeEvent(priority = EventPriority.HIGH) public static void alUsar(PlayerInteractEvent.RightClickBlock e) { if (e.getHand() != InteractionHand.MAIN_HAND || !(e.getEntity() instanceof ServerPlayer p) || !sirve(e.getLevel().getBlockState(e.getPos()), e.getItemStack())) return; if (usa(p, e.getPos())) { e.setCanceled(true); e.setCancellationResult(InteractionResult.SUCCESS); } }
    /** Echar, envasar o templar. Falso si ahi no pasa nada. */
    static boolean usa(ServerPlayer p, BlockPos b) {
        ServerLevel l = p.serverLevel(); BlockState s = l.getBlockState(b); ItemStack m = p.getMainHandItem(); if (!sirve(s, m)) return false; int[] v = notas(m); boolean base = m.is(Items.HONEY_BOTTLE) || m.is(Items.MILK_BUCKET), frasco = m.is(Items.GLASS_BOTTLE), arma = v == null && !base && !frasco;
        Calderos t = Calderos.de(l); long k = b.asLong(); CompoundTag c = t.son.get(k); int calor = calor(l, b);
        if (frasco || arma) { if (c == null || c.getInt("cosas") == 0) return false; ItemStack x = envasa(l, p, c, calor);
            if (arma) { CompoundTag q = x.getTag().copy(); q.putInt("usos", 60); m.getOrCreateTag().put("temple", q); l.playSound(null, b, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 1, .8F); vapor(l, b, x.getTag().getInt("color"), 26); di(p, "templa"); t.son.remove(k); l.setBlock(b, Blocks.CAULDRON.defaultBlockState(), 3); }
            else { if (s.is(Blocks.LAVA_CAULDRON)) x.getTag().putInt("base", 3); if (!p.getAbilities().instabuild) m.shrink(1); if (!p.getInventory().add(x)) p.drop(x, false); l.playSound(null, b, SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 1, 1); di(p, "envasa." + punto(l, c, calor)); com.codecinis.aprende.Aprende.hizo(p, "envasa"); com.codecinis.camino.Sucesos.mezcla(p, java.util.Arrays.toString(c.getIntArray("notas"))); if (s.is(Blocks.WATER_CAULDRON)) LayeredCauldronBlock.lowerFillLevel(s, l, b); else l.setBlock(b, Blocks.CAULDRON.defaultBlockState(), 3); if (l.getBlockState(b).is(Blocks.CAULDRON)) t.son.remove(k); }
            t.setDirty(); return true; }
        if (p.isShiftKeyDown()) return false; if (c == null) { if (t.son.size() >= 64) t.son.clear(); c = new CompoundTag(); c.putIntArray("notas", new int[8]); t.son.put(k, c); }
        if (base) { if (c.getInt("cosas") > 0) { di(p, "base"); return true; } c.putInt("base", m.is(Items.HONEY_BOTTLE) ? 1 : 2); vuelve(p, m, m.is(Items.HONEY_BOTTLE) ? Items.GLASS_BOTTLE : Items.BUCKET); di(p, "base." + c.getInt("base")); }
        else { if (c.getInt("cosas") >= CABEN) { di(p, "lleno"); return true; } int[] n = c.getIntArray("notas"); for (int i = 0; i < 8; i++) n[i] += v[i]; c.putIntArray("notas", n); c.putInt("cosas", c.getInt("cosas") + 1); vuelve(p, m, m.is(Items.LAVA_BUCKET) || m.is(Items.POWDER_SNOW_BUCKET) ? Items.BUCKET : null); }
        c.putLong("desde", l.getGameTime()); c.putInt("clase", clase(p)); t.setDirty(); l.playSound(null, b, SoundEvents.GENERIC_SPLASH, SoundSource.BLOCKS, .4F, 1.5F); vapor(l, b, Notas.color(c.getIntArray("notas")), 8); return true;
    }
    private static void vuelve(ServerPlayer p, ItemStack m, @Nullable Item queda) { if (p.getAbilities().instabuild) return; m.shrink(1); if (queda != null && !p.getInventory().add(new ItemStack(queda))) p.drop(new ItemStack(queda), false); }
    private static void vapor(ServerLevel l, BlockPos b, int color, int n) { l.sendParticles(new DustParticleOptions(new org.joml.Vector3f((color >> 16 & 255) / 255F, (color >> 8 & 255) / 255F, (color & 255) / 255F), 1), b.getX() + .5, b.getY() + 1.05, b.getZ() + .5, n, .25, .12, .25, 0); }

    /** Revolver. A tiempo, cada segundo y medio, le suma fuerza; apurado, lo agita y sale mas al azar. */
    @SubscribeEvent public static void alRevolver(PlayerInteractEvent.LeftClickBlock e) { if (e.getEntity() instanceof ServerPlayer p && revuelve(e.getLevel().getBlockState(e.getPos()), e.getItemStack()) && revuelve(p, e.getPos())) e.setCanceled(true); }
    static boolean revuelve(ServerPlayer p, BlockPos b) {
        ServerLevel l = p.serverLevel(); Calderos t = Calderos.de(l); CompoundTag c = t.son.get(b.asLong()); if (c == null) return false;
        long a = l.getGameTime(), d = a - c.getLong("rev"); if (d < 6) return true; c.putLong("rev", a); boolean bien = d >= 24 && d <= 40; if (bien) c.putInt("bien", Math.min(4, c.getInt("bien") + 1)); else if (d < 16) c.putInt("agita", Math.min(6, c.getInt("agita") + 1)); t.setDirty(); l.playSound(null, b, SoundEvents.BOAT_PADDLE_WATER, SoundSource.BLOCKS, .7F, bien ? 1.3F : .8F); if (bien) l.playSound(null, b, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, .5F, 1 + .1F * c.getInt("bien")); vapor(l, b, Notas.color(c.getIntArray("notas")), bien ? 14 : 6); return true;
    }
    private static ItemStack envasa(ServerLevel l, ServerPlayer p, CompoundTag c, int calor) {
        int[] n = c.getIntArray("notas"), o = Notas.orden(n); int punto = punto(l, c, calor); float f = punto == 0 ? .5F : punto == 2 ? .7F : 1; f += .1F * c.getInt("bien"); if (c.getInt("cosas") < 2) f *= .8F; int ag = c.getInt("agita"); if (ag > 2) f *= .7F + l.random.nextFloat() * .9F; if (calor == 0 && punto == 1) f *= 1.15F; ItemStack s = new ItemStack(Registro.BREBAJE.get()); CompoundTag t = s.getOrCreateTag();
        t.putIntArray("son", new int[] {o[0], n[o[1]] == 0 ? o[0] : o[1], n[o[2]] == 0 ? -1 : o[2]}); t.putFloat("f", Math.min(1.6F, f)); t.putInt("proceso", calor == 3 ? 3 : calor == 0 ? 1 : ag > 2 ? 2 : 0); t.putInt("base", c.getInt("base")); t.putInt("clase", clase(p)); t.putInt("color", Notas.color(n)); t.putBoolean("turbio", punto == 2); return s;
    }

    // ------------------------------------------------------------------ beber, lanzar, untar y regar

    private static void ef(LivingEntity q, @Nullable MobEffect e, float seg, int nivel, boolean seVe) { if (e == null || seg <= 0) return; q.addEffect(new MobEffectInstance(e, (int) (seg * 20), nivel, false, seVe, true)); }
    /** Lo bueno de una nota. */
    private static void bien(LivingEntity q, int nota, float f, boolean seVe) { if (nota < 0) return; ef(q, BIEN[nota], DURA[nota] * f, f > 1.35F && nota != Notas.LUZ && nota != Notas.SOMBRA && nota != Notas.FRIO ? 1 : 0, seVe); if (nota == Notas.AIRE) ef(q, MobEffects.SLOW_FALLING, 20 * f, 0, seVe); if (nota == Notas.PONZONA && q instanceof Player p) de(p).ponzona = Math.round(8 * f); if (q instanceof Mob) q.heal(3 * f); }
    /** Lo malo de una nota, sobre un enemigo o como contragolpe. */
    /** Un arma templada le enseña su brebaje al metal: lo toma sin gastarlo, una vez por minuto. */
    public static void ensena(ServerPlayer p, CompoundTag t) { E e = de(p); long a = p.level().getGameTime(); if (a < e.ensena) { di(p, "espera"); return; } e.ensena = a + 1200; int[] s = t.getIntArray("son"); if (s.length < 3) return; bien(p, s[0], t.getFloat("f"), true); muestra(p, t, 600); }
    /** Lo que lleva bebido el traje pasa a quien golpea. */
    public static void contagia(LivingEntity q, int nota) { mal(q, nota, 2.5F); }
    private static void mal(LivingEntity q, int nota, float seg) { if (nota < 0) return; if (nota == Notas.ARDOR) q.setSecondsOnFire(Math.max(1, Math.round(seg * .6F))); else if (nota == Notas.VIDA) { if (q.getMobType() == MobType.UNDEAD) q.hurt(q.damageSources().magic(), 4); else ef(q, MobEffects.HUNGER, seg, 0, true); } else if (nota == Notas.AIRE) ef(q, MobEffects.LEVITATION, Math.min(2.5F, seg * .3F), 0, true); else ef(q, MAL[nota], seg, nota == Notas.FRIO ? 1 : 0, true); }
    private static List<LivingEntity> suyos(ServerPlayer p, double r, boolean soloCriaturas) { return p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(r), x -> x != p && x.isAlive() && (!soloCriaturas && x instanceof Player || x instanceof OwnableEntity o && p.getUUID().equals(o.getOwnerUUID()) || x instanceof com.codecinis.maestro.Esbirro)); }
    static void muestra(LivingEntity q, CompoundTag t, int ticks) { CompoundTag g = new CompoundTag(); g.putInt("ser", q.getId()); int[] s = t.getIntArray("son"); g.putInt("a", s[0]); g.putInt("b", s[1]); g.putInt("color", t.getInt("color")); g.putInt("t", ticks); Hilo.aTodos(q, "brebaje", g); }

    static void bebe(ServerPlayer p, CompoundTag t) {
        com.codecinis.aprende.Aprende.hizo(p, "bebe");
        int[] s = t.getIntArray("son"); if (s.length < 3) return; float f = t.getFloat("f"); int c = t.getInt("clase"), a = s[0], b = s[1], z = s[2], base = t.getInt("base"); boolean ve = c != 8; long ahora = p.level().getGameTime(); ServerLevel l = p.serverLevel(); E e = de(p); if (base == 1) f *= 1.3F; float paga = base == 2 ? .4F : 1; if (t.getBoolean("turbio")) { a = l.random.nextInt(8); }
        if (t.getInt("proceso") == 3 && !t.getBoolean("ya")) { CompoundTag q = t.copy(); q.putBoolean("ya", true); e.espera = q; di(p, "helado"); muestra(p, t, 600); return; }
        // Baluarte: lo aguanta y lo suelta con el proximo golpe. Segador: hace efecto a la hora escrita.
        if (c == 9 && !t.getBoolean("ya")) { CompoundTag q = t.copy(); q.putBoolean("ya", true); q.putFloat("f", f * 1.35F); e.espera = q; di(p, "aguarda"); muestra(p, t, 600); return; }
        if (c == 23 && !t.getBoolean("ya")) { CompoundTag q = t.copy(); q.putBoolean("ya", true); q.putFloat("f", f * 1.5F); e.luego.add(new Luego(ahora + 200, () -> bebe(p, q))); di(p, "plazo"); muestra(p, t, 200); return; }
        switch (c) {
            case 0 -> f *= .8F; case 2 -> { bien(p, z, f * .7F, ve); z = -1; } case 4 -> { float w = l.getBiome(p.blockPosition()).value().getBaseTemperature(); b = p.isInWater() ? Notas.PESO : p.getY() > 120 ? Notas.AIRE : w > 1.2F ? Notas.ARDOR : w < .3F ? Notas.FRIO : Notas.VIDA; } case 5 -> bien(p, Notas.ARDOR, .4F, ve); case 6 -> e.flechas = 6; case 8 -> ef(p, MobEffects.INVISIBILITY, 10 * f, 0, false); case 10 -> { if (l.isNight()) b = b < 0 ? a : b; else z = -1; f *= 1.15F; }
            case 11 -> riega(l, p.blockPosition(), 2); case 12 -> { for (LivingEntity x : l.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(16), x -> Maestro.enemigo(x, p))) { ef(x, MobEffects.GLOWING, 12, 0, true); for (MobEffectInstance i : List.copyOf(x.getActiveEffects())) if (i.getEffect().isBeneficial()) x.removeEffect(i.getEffect()); } } case 13 -> { ef(p, MobEffects.MOVEMENT_SPEED, 20 * f, p.isSprinting() ? 1 : 0, ve); } case 16 -> f *= 1.6F; case 17 -> { bien(p, l.getBlockState(p.blockPosition().below()).is(BlockTags.SAND) ? Notas.ARDOR : l.getBlockState(p.blockPosition().below()).is(BlockTags.DIRT) ? Notas.VIDA : Notas.PESO, f * .5F, ve); }
            case 19 -> { ItemStack m = p.getMainHandItem(); if (Herreria.arma(m)) { CompoundTag q = t.copy(); q.putInt("usos", 20); m.getOrCreateTag().put("temple", q); } if (m.isDamaged()) m.setDamageValue(Math.max(0, m.getDamageValue() - 30)); } case 22 -> { z = -1; for (MobEffectInstance i : List.copyOf(p.getActiveEffects())) if (!i.getEffect().isBeneficial()) p.removeEffect(i.getEffect()); } case 42 -> e.cede = 6; case 44 -> { if (z >= 0 && com.codecinis.metal.Colada.paga(p, 12)) z = -1; f *= 1.2F; } case 43 -> { if (Herreria.sinManos(p)) { f *= 1.4F; z = -1; } } default -> { }
        }
        bien(p, a, f, ve); if (b != a) bien(p, b, f * .8F, ve); if (base == 2 || a == Notas.VIDA && base == 0) p.getFoodData().eat(1, .4F); muestra(p, t, (int) (DURA[a] * 20 * f));
        List<LivingEntity> con = switch (c) { case 1, 7, 14, 41, 20 -> suyos(p, 16, true); case 3, 18 -> suyos(p, 8, false); case 15 -> suyos(p, 14, false).stream().min(Comparator.comparingDouble(x -> x.getHealth() / x.getMaxHealth())).map(List::of).orElse(List.of()); default -> List.of(); }; for (LivingEntity x : con) { bien(x, a, f * 1.3F, ve); if (b != a) bien(x, b, f, ve); if (c == 20 || c == 41) x.heal(8); muestra(x, t, (int) (DURA[a] * 20 * f)); }
        if (c == 24) nube(p, p.position(), t, 3.2F, 160); final int cobra = z; final float pg = paga; if (z >= 0 && c != 42) { if (c == 16) e.luego.add(new Luego(ahora + 700, () -> { mal(p, cobra, 8 * pg); di(p, "cobra"); })); else mal(p, z, 5 * paga); }
    }
    /** Darselo a otro: a su bestia, a su cuerpo levantado o a un compañero. */
    static void da(ServerPlayer p, LivingEntity q, CompoundTag t) { int[] s = t.getIntArray("son"); int c = t.getInt("clase"); float f = t.getFloat("f") * (c == 0 || c == 14 || c == 7 || c == 1 ? 1.5F : 1); if (s.length < 3) return; bien(q, s[0], f, true); if (s[1] != s[0]) bien(q, s[1], f * .8F, true); if (c == 22) q.heal(6); if (s[2] >= 0 && c != 22 && c != 0) mal(q, s[2], 3); muestra(q, t, (int) (DURA[s[0]] * 20 * f)); p.level().playSound(null, q.blockPosition(), SoundEvents.GENERIC_DRINK, SoundSource.PLAYERS, 1, 1.2F); }
    private static void nube(@Nullable LivingEntity de, Vec3 v, CompoundTag t, float r, int dura) { Entity q = de; if (q == null || !(q.level() instanceof ServerLevel l)) return; AreaEffectCloud n = new AreaEffectCloud(l, v.x, v.y, v.z); n.setOwner(de); n.setRadius(r); n.setDuration(dura); n.setWaitTime(4); n.setFixedColor(t.getInt("color")); n.getPersistentData().put("codecinis_caldo", t.copy()); l.addFreshEntity(n); e(l, v, n, t); }
    /** La nube de este mod no usa los efectos de Minecraft: mira a quien toca cada segundo. */
    private static void e(ServerLevel l, Vec3 v, AreaEffectCloud n, CompoundTag t) { if (n.getOwner() instanceof ServerPlayer p) for (int i = 1; i * 20 < n.getDuration(); i++) de(p).luego.add(new Luego(l.getGameTime() + i * 20L, () -> { if (n.isAlive()) toca(p, n.position(), n.getRadius(), t, .35F, null); })); }
    /** A los enemigos, lo malo; a los propios, lo bueno. */
    private static void toca(ServerPlayer p, Vec3 v, double r, CompoundTag t, float k, @Nullable Entity directo) {
        int[] s = t.getIntArray("son"); float f = t.getFloat("f") * k; int c = t.getInt("clase"); for (LivingEntity x : p.level().getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(v, v).inflate(r, r * .7, r))) { if (Maestro.enemigo(x, p)) { mal(x, s[0], 8 * f); if (s[1] != s[0]) mal(x, s[1], 6 * f); if (t.getInt("base") == 3) { x.setSecondsOnFire(5); x.hurt(p.damageSources().indirectMagic(p, p), 4 * k); } if (c == 21 || s[0] == Notas.PONZONA || s[0] == Notas.PESO) x.hurt(p.damageSources().indirectMagic(p, p), 3 * k); } else if (x == p || suyos(p, 32, false).contains(x)) { bien(x, s[0], f * (c == 0 && x != p ? 1.6F : .7F), true); if (s[1] != s[0]) bien(x, s[1], f * .5F, true); } }
    }
    static void rompe(ServerPlayer p, Vec3 v, CompoundTag t) { ServerLevel l = p.serverLevel(); float r = t.getInt("clase") == 21 ? 5 : 3.2F; l.playSound(null, BlockPos.containing(v), SoundEvents.SPLASH_POTION_BREAK, SoundSource.PLAYERS, 1, 1); vapor(l, BlockPos.containing(v).below(), t.getInt("color"), 50); toca(p, v, r, t, 1, null); if (t.getInt("clase") == 24 || t.getInt("clase") == 3) nube(p, v, t, r, 160); int[] s = t.getIntArray("son"); BlockPos b = BlockPos.containing(v);
        if (s[0] == Notas.VIDA) riega(l, b, 2); if (s[0] == Notas.FRIO) for (BlockPos q : BlockPos.betweenClosed(b.offset(-2, -1, -2), b.offset(2, 1, 2))) { if (l.getBlockState(q).is(BlockTags.FIRE)) l.removeBlock(q, false); else if (l.getBlockState(q).is(Blocks.WATER) && l.getFluidState(q).isSource()) l.setBlock(q.immutable(), Blocks.FROSTED_ICE.defaultBlockState(), 3); } }
    static void riega(ServerLevel l, BlockPos b, int r) { for (BlockPos q : BlockPos.betweenClosed(b.offset(-r, -1, -r), b.offset(r, 1, r))) { BlockState s = l.getBlockState(q); if (s.getBlock() instanceof BonemealableBlock g && !(s.getBlock() instanceof GrassBlock) && g.isValidBonemealTarget(l, q, s, false) && l.random.nextInt(3) > 0) { g.performBonemeal(l, l.random, q.immutable(), s); l.levelEvent(2005, q, 0); } } }

    // ------------------------------------------------------------------ lo que queda en el arma, en el cuerpo y en el aire

    @SubscribeEvent public static void alHerir(LivingHurtEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) { E x = QUIEN.get(p.getUUID()); if (x != null && x.espera != null) { CompoundTag t = x.espera; x.espera = null; bebe(p, t); p.level().playSound(null, p.blockPosition(), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, .7F, 1.2F); } }
        if (!(e.getSource().getEntity() instanceof ServerPlayer p) || e.getEntity() == p || !(e.getSource().getDirectEntity() == p || e.getSource().getDirectEntity() instanceof Projectile)) return; LivingEntity q = e.getEntity(); E x = QUIEN.get(p.getUUID()); ItemStack m = p.getMainHandItem();
        if (m.hasTag() && m.getTag().contains("temple", 10)) { CompoundTag t = m.getTag().getCompound("temple"); int[] s = t.getIntArray("son"); int u = t.getInt("usos"); if (s.length == 3 && u > 0) { mal(q, s[0], 3 * t.getFloat("f")); if (u % 3 == 0) mal(q, s[1], 2.5F * t.getFloat("f")); if (t.getInt("clase") == 5) e.setAmount(e.getAmount() * 1.12F); vapor((ServerLevel) q.level(), q.blockPosition(), t.getInt("color"), 6); t.putInt("usos", u - 1); if (u <= 1) { m.getTag().remove("temple"); di(p, "seco"); } } }
        if (x == null) return; if (x.ponzona > 0) { x.ponzona--; q.addEffect(new MobEffectInstance(MobEffects.POISON, 80, 0)); } if (x.cede > 0) { x.cede--; mal(q, Notas.PESO, 4); mal(q, Notas.SOMBRA, 3); } if (x.flechas > 0 && e.getSource().getDirectEntity() instanceof Projectile) { x.flechas--; mal(q, Notas.FRIO, 5); q.addEffect(new MobEffectInstance(MobEffects.GLOWING, 120)); }
    }
    @SubscribeEvent public static void alPasar(TickEvent.PlayerTickEvent e) { if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p)) return; E x = QUIEN.get(p.getUUID()); if (x == null || x.luego.isEmpty()) return; long t = p.level().getGameTime(); for (Luego q : List.copyOf(x.luego)) if (q.cuando <= t) { x.luego.remove(q); if (p.isAlive()) q.haz.run(); } }
    @SubscribeEvent public static void alSalir(PlayerEvent.PlayerLoggedOutEvent e) { QUIEN.remove(e.getEntity().getUUID()); }
}
