package com.codecinis.camino;

import com.codecinis.core.*;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.*;
import net.minecraft.tags.*;
import net.minecraft.world.*;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.monster.piglin.AbstractPiglin;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.*;
import net.minecraft.world.entity.monster.*;
import net.minecraft.world.entity.npc.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.*;
import net.minecraftforge.common.Tags;
import net.minecraftforge.event.*;
import net.minecraftforge.event.brewing.PlayerBrewedPotionEvent;
import net.minecraftforge.event.entity.*;
import net.minecraftforge.event.entity.item.ItemTossEvent;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.event.entity.player.*;
import net.minecraftforge.event.level.*;
import net.minecraftforge.eventbus.api.*;

/** Lo que hace en el mundo quien todavía no tiene clase, dicho con las palabras de los caminos. Solo mira cuando algo pasa. */
public final class Sucesos {
    private record Herido(LivingEntity q, long cuando, boolean borde, boolean ajeno) { }
    private record Lado(Vec3 v, long t) { }
    /** Lo reciente. No se guarda: al volver a entrar se empieza de cero. */
    private static final class R {
        long golpe, recibio = -9999, blanco = -9999, conHumo = -9999; int corre, quieto, clima = -1, corrio; double x, y, z, x0, z0; long firme;
        final Deque<BlockPos> puestos = new ArrayDeque<>(), sembrados = new ArrayDeque<>(), fuegos = new ArrayDeque<>(); final Map<BlockPos, Block> sacados = new LinkedHashMap<>();
        final Map<Integer, Herido> heridos = new HashMap<>(); final Set<Integer> desprevenidos = new HashSet<>(); final Map<Integer, Long> primero = new HashMap<>();
        final Set<String> hoy = new HashSet<>(), biomas = new LinkedHashSet<>(), mezclas = new HashSet<>(), mezclaEn = new HashSet<>(), vencidoPor = new HashSet<>(), vistos = new HashSet<>(); final Map<String, Integer> especies = new HashMap<>();
        int dia = -1, deuda; String bioma; int[] cofre; boolean aldeaHerida; long hiere = -9999;
        // Lo que solo miran los caminos que no se ofrecen.
        long pelea = -9999, firmeza = -9999, elementoT = -9999, nota = -9999, ruido; String elemento = ""; boolean hirioNoche, enemigoNoche; int quietoEnPrimero; List<String> hojas = List.of();
        final Map<Integer, Long> meHirio = new HashMap<>(), calmas = new HashMap<>(); final Map<Integer, Integer> golpes = new HashMap<>(); final Map<Integer, Lado> lados = new HashMap<>(); final Map<Integer, Set<UUID>> mordidas = new HashMap<>(); final Set<UUID> pelearon = new HashSet<>();
    }
    private static final Map<UUID, R> DE = new HashMap<>();
    private static final TagKey<Item> LINGOTES = Tags.Items.INGOTS;

    private Sucesos() { }
    private static R r(ServerPlayer p) { return DE.computeIfAbsent(p.getUUID(), u -> new R()); }
    private static void suma(Deque<BlockPos> d, BlockPos b, int n) { d.remove(b); d.addLast(b.immutable()); if (d.size() > n) d.removeFirst(); }
    private static boolean cerca(Deque<BlockPos> d, BlockPos b, double r) { for (BlockPos x : d) if (x.distSqr(b) <= r * r) return true; return false; }
    private static String id(Item i) { return BuiltInRegistries.ITEM.getKey(i).toString(); }
    private static String id(Entity e) { return BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).toString(); }
    private static long t(ServerPlayer p) { return p.server.overworld().getGameTime(); }

    // ------------------------------------------------------------------ marcas

    private static Set<String> m(String... s) { return new HashSet<>(Arrays.asList(s)); }
    private static void si(Set<String> s, boolean b, String... n) { if (b) s.addAll(Arrays.asList(n)); }

    /** Con clase, casi nada de esto le importa a nadie: si ningún camino espera ese hecho, no se mira alrededor. */
    private static Set<String> aqui(ServerPlayer p, String... hechos) { if (Caminos.mira(p) || com.codecinis.carga.Cargas.espera(p)) return aqui(p); for (String h : hechos) if (Callados.quiere(p, h)) return aqui(p); return new HashSet<>(); }
    /** Cómo está el jugador y dónde. */
    private static Set<String> aqui(ServerPlayer p) {
        Set<String> s = new HashSet<>(); R r = r(p); ServerLevel l = p.serverLevel(); BlockPos b = p.blockPosition(); long h = l.getDayTime() % 24000, t = t(p); int d = p.getCapability(PlayerDataEvents.DATA).map(CodeCinisPlayerData::debt).orElse(0);
        si(s, l.isNight(), "noche"); si(s, h >= 12000 && h <= 13000, "atardece"); si(s, h >= 23400 || h <= 500, "amanece"); si(s, l.getMaxLocalRawBrightness(b) <= 4, "oscuro"); si(s, l.isRaining(), "mal_tiempo"); si(s, l.canSeeSky(b.above()), "a_cielo_abierto");
        si(s, p.getHealth() < p.getMaxHealth() * .35F, "vida_baja"); si(s, d > 0, "con_deuda"); si(s, p.getAirSupply() < p.getMaxAirSupply() / 2, "sin_aire"); si(s, b.getY() >= 110 && l.canSeeSky(b.above()), "en_altura");
        si(s, r.corre >= 3 || p.isSprinting() && r.corre >= 2, "corriendo"); si(s, r.corrio >= 1 && r.corrio <= 6, "tras_correr"); si(s, borde(l, b), "borde_luz"); si(s, t - r.blanco > 200, "sin_ser_visto"); si(s, t - r.hiere > 200, "sin_pelear");
        si(s, bestia(p) != null, "con_bestia"); si(s, !l.getEntitiesOfClass(AbstractGolem.class, p.getBoundingBox().inflate(12), g -> !(g instanceof Shulker)).isEmpty(), "con_constructo"); si(s, aldea(l, b), "cerca_de_aldea");
        long sello = Caminos.de(p).sello; si(s, sello != 0 && BlockPos.of(sello).distSqr(b) <= 144, "dentro_de_lo_suyo"); si(s, !com.codecinis.hilo.Hilo.lee(p, "pueblos").getCompound("encargo").isEmpty(), "con_encargo"); si(s, humo(l, b), "dentro_del_humo"); si(s, cerca(r.sembrados, b, 8), "junto_a_lo_sembrado");
        ItemStack k = p.getMainHandItem(); si(s, k.isDamageableItem() && k.getDamageValue() * 10 >= k.getMaxDamage() * 9, "herramienta_gastada");
        return s;
    }
    private static boolean borde(ServerLevel l, BlockPos b) {
        int a = l.getMaxLocalRawBrightness(b); boolean clara = a >= 8, oscura = a <= 6;
        for (Direction d : Direction.Plane.HORIZONTAL) for (int i = 1; i <= 2; i++) { int v = l.getMaxLocalRawBrightness(b.relative(d, i)); clara |= v >= 8; oscura |= v <= 6; if (l.getBlockState(b.relative(d, i)).canOcclude()) break; }
        // Al atardecer el borde es el cielo mismo.
        long h = l.getDayTime() % 24000; return clara && oscura || h >= 12500 && h <= 13500 && l.canSeeSky(b);
    }
    private static TamableAnimal bestia(ServerPlayer p) { List<TamableAnimal> x = p.level().getEntitiesOfClass(TamableAnimal.class, p.getBoundingBox().inflate(12), a -> a.isAlive() && p.getUUID().equals(a.getOwnerUUID())); return x.isEmpty() ? null : x.get(0); }
    private static boolean aldea(ServerLevel l, BlockPos b) { return l.isCloseToVillage(b, 2) || !l.getEntitiesOfClass(AbstractVillager.class, new AABB(b).inflate(24)).isEmpty(); }
    private static boolean humo(ServerLevel l, BlockPos b) { if (!com.codecinis.mas.Cargado.esta(l, b.offset(-1, 0, -1), b.offset(1, 0, 1))) return false; for (int y = 0; y < 5; y++) for (int i = -1; i <= 1; i++) for (int k = -1; k <= 1; k++) if (CampfireBlock.isLitCampfire(l.getBlockState(b.offset(i, -y, k)))) return true; return false; }
    private static boolean espalda(ServerPlayer p, LivingEntity q) { Vec3 a = q.getViewVector(1).multiply(1, 0, 1).normalize(), d = p.position().subtract(q.position()).multiply(1, 0, 1).normalize(); return a.dot(d) < -.17; }
    /** A quien atacaba ese enemigo, si no era el jugador: un aldeano, un animal, un gólem u otro jugador. */
    private static LivingEntity victima(ServerPlayer p, LivingEntity q) {
        LivingEntity v = q instanceof Mob x ? x.getTarget() : null; if (v == null || v == p) v = q.getLastHurtMob() != p && q.getLastHurtMob() != null && q.tickCount - q.getLastHurtMobTimestamp() < 200 ? q.getLastHurtMob() : null;
        if (v != null && v != p && !(v instanceof Enemy)) return v;
        // Un enemigo pegado a quien no se defiende también lo pone en peligro.
        List<LivingEntity> l = p.level().getEntitiesOfClass(LivingEntity.class, q.getBoundingBox().inflate(6), x -> x.isAlive() && (x instanceof AbstractVillager || x instanceof OwnableEntity o && o.getOwnerUUID() != null || x instanceof Player && x != p)); return l.isEmpty() ? null : l.get(0);
    }
    private static String[] elementos(ServerPlayer p, LivingEntity q, DamageSource s) {
        List<String> e = new ArrayList<>(); ServerLevel l = p.serverLevel(); BlockPos b = q.blockPosition(); if (q.isOnFire() || s.is(DamageTypeTags.IS_FIRE)) e.add("fuego"); if (q.isInWaterRainOrBubble()) e.add("agua");
        if (q.isFullyFrozen() || s.is(DamageTypeTags.IS_FREEZING) || l.getBlockState(b).is(BlockTags.SNOW) || l.getBlockState(b.below()).is(BlockTags.SNOW) || l.getBlockState(b.below()).is(BlockTags.ICE)) e.add("frio");
        boolean rayo = l.isThundering() || s.is(DamageTypeTags.IS_LIGHTNING); for (BlockPos x : BlockPos.betweenClosed(b.offset(-3, -1, -3), b.offset(3, 3, 3))) if (l.getBlockState(x).is(Blocks.LIGHTNING_ROD)) { rayo = true; break; } if (rayo) e.add("rayo"); return e.toArray(new String[0]);
    }

    // ------------------------------------------------------------------ pelear

    @SubscribeEvent(priority = EventPriority.LOWEST) public static void alHerir(LivingHurtEvent e) {
        LivingEntity q = e.getEntity(); Entity a = e.getSource().getEntity();
        if (q instanceof ServerPlayer p && Caminos.atento(p)) {
            R r = r(p); r.recibio = t(p); Set<String> s = aqui(p); boolean suyo = false; for (ItemStack x : p.getArmorSlots()) suyo |= x.hasTag() && x.getTag().contains("codecinis_manos"); si(s, suyo && a instanceof LivingEntity, "cubierto_por_lo_suyo"); recibe(p, r, s, e.getSource(), a);
        }
        muerde(q, a);
        if (q instanceof AbstractVillager) for (Player x : q.level().players()) if (x.distanceToSqr(q) < 6400 && Caminos.atento(x)) r((ServerPlayer) x).aldeaHerida = true;
        if (!(a instanceof ServerPlayer p) || q == p || !Caminos.atento(p)) return;
        R r = r(p); long t = t(p); double lejos = p.distanceTo(q); Set<String> s = aqui(p, "GOLPEA"); r.hiere = t; r.primero.putIfAbsent(q.getId(), t); if (r.primero.size() > 64) r.primero.clear();
        boolean no = !(q instanceof Mob x && x.getTarget() == p); if (no && !r.desprevenidos.contains(q.getId())) { if (r.desprevenidos.size() > 64) r.desprevenidos.clear(); r.desprevenidos.add(q.getId()); } if (!no) s.remove("sin_ser_visto"); else s.add("sin_ser_visto");
        si(s, lejos >= 20, "lejos"); si(s, lejos >= 40, "muy_lejos"); si(s, lejos <= 3.5, "muy_cerca"); si(s, espalda(p, q), "de_espalda"); si(s, t - r.golpe < 30, "seguidos"); si(s, lejos <= 3.5 && p.getDeltaMovement().horizontalDistanceSqr() > .02 && e.getSource().getDirectEntity() != p, "lo_bota_a_el"); r.golpe = t;
        if (q instanceof Enemy || q instanceof Animal) { if (r.heridos.size() > 8) r.heridos.clear(); r.heridos.put(q.getId(), new Herido(q, t, s.contains("borde_luz"), Callados.quiere(p, "protegia_a_otro") && victima(p, q) != null)); }
        if (q instanceof Enemy) golpea(p, r, s, q, e.getSource(), lejos); Caminos.pasa(p, "GOLPEA", s, id(q));
    }
    @SubscribeEvent public static void alTomarBlanco(LivingChangeTargetEvent e) { if (e.getEntity() instanceof Mob m && m instanceof Enemy && m.isAlive() && m.getTarget() instanceof ServerPlayer p && e.getNewTarget() != p && Caminos.atento(p)) calma(p, m); if (e.getNewTarget() instanceof ServerPlayer p && Caminos.atento(p)) r(p).blanco = t(p); }
    @SubscribeEvent public static void alParar(ShieldBlockEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || !Caminos.atento(p)) return; R r = r(p); Set<String> s = aqui(p); si(s, t(p) - r.firme >= 40, "sin_retroceder"); si(s, e.getOriginalBlockedDamage() >= p.getHealth() + p.getAbsorptionAmount(), "golpe_mortal");
        si(s, !p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(3), x -> x != p && x != e.getDamageSource().getEntity() && !(x instanceof Enemy)).isEmpty(), "cubre_a_otro"); Caminos.pasa(p, "BLOQUEA", s);
    }
    @SubscribeEvent(priority = EventPriority.LOWEST) public static void alMorir(LivingDeathEvent e) {
        LivingEntity q = e.getEntity(); if (q instanceof ServerPlayer p && Caminos.atento(p)) { if (e.getSource().getEntity() != null) r(p).vencidoPor.add(id(e.getSource().getEntity())); return; }
        if (!(e.getSource().getEntity() instanceof ServerPlayer)) { deOtro(q, e.getSource().getEntity()); return; }
        if (!(e.getSource().getEntity() instanceof ServerPlayer p) || !Caminos.atento(p) || !(q instanceof Enemy)) return; R r = r(p); Set<String> s = aqui(p); String id = id(q); long t = t(p); int van = r.especies.merge(id, 1, Integer::sum);
        si(s, q.getMaxHealth() >= 30, "contra_fuerte"); si(s, van > 3, "especie_conocida"); si(s, r.hoy.add(id), "especie_nueva_hoy"); si(s, r.vencidoPor.contains(id), "lo_vencio_antes"); si(s, r.recibio < r.primero.getOrDefault(q.getId(), t), "sin_dano"); si(s, q.isInvisible() || r.desprevenidos.contains(q.getId()), "estaba_oculto"); si(s, espalda(p, q), "de_espalda");
        si(s, t - r.primero.getOrDefault(q.getId(), t) <= 400, "dentro_del_plazo"); si(s, humo(p.serverLevel(), q.blockPosition()), "dentro_del_humo"); if (!s.contains("oscuro")) si(s, p.level().getMaxLocalRawBrightness(q.blockPosition()) <= 4, "oscuro"); vence(p, r, s, q); r.heridos.remove(q.getId()); r.primero.remove(q.getId()); r.desprevenidos.remove(q.getId());
        LivingEntity v = victima(p, q); if (v != null) { Set<String> u = new HashSet<>(s); protege(p, r, u, q); Caminos.pasa(p, "PROTEGE", u, id(v)); } r.golpes.remove(q.getId()); r.meHirio.remove(q.getId()); r.mordidas.remove(q.getId()); String[] el = elementos(p, q, e.getSource());
        // Los caminos que piden elementos distintos cuentan elementos; los demás, especies.
        if (Caminos.pideElemento(p)) Caminos.pasa(p, "VENCE", s, el.length == 0 ? new String[] {null} : el); else Caminos.pasa(p, "VENCE", s, id);
    }

    // ------------------------------------------------------------------ construir, romper y sembrar

    @SubscribeEvent(priority = EventPriority.LOWEST) public static void alPoner(BlockEvent.EntityPlaceEvent e) {
        if (e.isCanceled() || !(e.getEntity() instanceof ServerPlayer p) || !Caminos.atento(p)) return; R r = r(p); BlockPos b = e.getPos(); BlockState q = e.getPlacedBlock(); ServerLevel l = p.serverLevel(); Set<String> s = aqui(p, "PONE", "SIEMBRA");
        if (q.getBlock() instanceof BaseFireBlock) suma(r.fuegos, b, 48);
        if (q.getBlock() instanceof BushBlock || q.getBlock() instanceof SaplingBlock || q.is(BlockTags.CROPS)) { boolean f = cerca(r.fuegos, b, 3); if (!f) for (BlockPos x : BlockPos.betweenClosed(b.offset(-2, -1, -2), b.offset(2, 1, 2))) { BlockState y = l.getBlockState(x); if (y.is(BlockTags.FIRE) || CampfireBlock.isLitCampfire(y) || y.is(Blocks.MAGMA_BLOCK)) { f = true; break; } } si(s, f, "tierra_quemada"); suma(r.sembrados, b, 64); if (q.getBlock() instanceof MushroomBlock) espora(p, b); Caminos.pasa(p, "SIEMBRA", s, id(q.getBlock().asItem())); return; }
        r.quietoEnPrimero = 0;
        boolean n = lleno(l, b.north()), u = lleno(l, b.south()), o = lleno(l, b.west()), i = lleno(l, b.east()); si(s, cerca(r.fuegos, b, 3), "cerca_del_fuego"); si(s, r.sacados.remove(b) == q.getBlock(), "devuelto_a_su_lugar"); suma(r.puestos, b, 64);
        if (n != u && o != i && q.canOcclude()) Caminos.pasa(p, "PONE", s, (b.getX() >> 1) + "," + (b.getZ() >> 1)); else Caminos.pasa(p, "PONE", s);
    }
    private static boolean lleno(ServerLevel l, BlockPos b) { return l.getBlockState(b).canOcclude(); }
    @SubscribeEvent(priority = EventPriority.LOWEST) public static void alRomper(BlockEvent.BreakEvent e) {
        if (e.isCanceled() || !(e.getPlayer() instanceof ServerPlayer p) || !Caminos.atento(p)) return; R r = r(p); BlockState q = e.getState(); r.quietoEnPrimero = 0; Set<String> s = aqui(p, "ROMPE"); si(s, r.puestos.remove(e.getPos()), "puesto_por_el"); si(s, q.is(BlockTags.MINEABLE_WITH_PICKAXE), "piedra"); r.sacados.put(e.getPos().immutable(), q.getBlock()); if (r.sacados.size() > 32) r.sacados.remove(r.sacados.keySet().iterator().next());
        Caminos.pasa(p, "ROMPE", s, BuiltInRegistries.BLOCK.getKey(q.getBlock()).toString());
    }
    @SubscribeEvent public static void alCrecer(BlockEvent.CropGrowEvent.Post e) { brota(e.getLevel(), e.getPos()); }
    @SubscribeEvent public static void alCrecerArbol(SaplingGrowTreeEvent e) { brota(e.getLevel(), e.getPos()); }
    @SubscribeEvent(priority = EventPriority.LOWEST) public static void alAbonar(BonemealEvent e) { if (e.isCanceled() || e.getLevel().isClientSide || !(e.getBlock().getBlock() instanceof BonemealableBlock)) return; brota(e.getLevel(), e.getPos()); }
    private static void brota(net.minecraft.world.level.LevelAccessor l, BlockPos b) { if (!(l instanceof ServerLevel w)) return; for (ServerPlayer p : w.players()) if (Caminos.atento(p) && p.distanceToSqr(b.getCenter()) < 256 && DE.containsKey(p.getUUID()) && r(p).sembrados.remove(b)) { Set<String> s = aqui(p); s.add("brota"); Caminos.pasa(p, "SIEMBRA", s, String.valueOf(b.asLong())); } }

    // ------------------------------------------------------------------ abrir, cambiar y curar

    @SubscribeEvent public static void alUsar(PlayerInteractEvent.RightClickBlock e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || e.getHand() != InteractionHand.MAIN_HAND || !Caminos.atento(p)) return; if (Gesto.usa(p, e.getPos(), e.getItemStack())) { e.setCanceled(true); e.setCancellationResult(InteractionResult.SUCCESS); return; }
        ItemStack k = e.getItemStack(); if (k.is(Items.FLINT_AND_STEEL) || k.is(Items.FIRE_CHARGE)) suma(r(p).fuegos, e.getPos().relative(e.getFace() == null ? Direction.UP : e.getFace()), 48);
        if (p.level().getBlockEntity(e.getPos()) instanceof RandomizableContainerBlockEntity c && c.saveWithoutMetadata().contains("LootTable")) { Set<String> s = aqui(p); s.add("escondido"); r(p).cofre = new int[] {e.getPos().getX(), e.getPos().getY(), e.getPos().getZ(), -1}; Caminos.pasa(p, "ABRE", s, (e.getPos().getX() >> 4) + "," + (e.getPos().getZ() >> 4)); }
    }
    @SubscribeEvent public static void alGolpearBloque(PlayerInteractEvent.LeftClickBlock e) { if (e.getEntity() instanceof ServerPlayer p && Gesto.pega(p, e.getPos(), e.getAction())) e.setCanceled(true); }
    @SubscribeEvent public static void alAbrir(PlayerContainerEvent.Open e) { if (e.getEntity() instanceof ServerPlayer p && Caminos.atento(p) && r(p).cofre != null) r(p).cofre[3] = cuantos(p, r(p).cofre); }
    @SubscribeEvent public static void alCerrar(PlayerContainerEvent.Close e) { if (!(e.getEntity() instanceof ServerPlayer p) || !Caminos.atento(p) || r(p).cofre == null) return; int[] c = r(p).cofre; r(p).cofre = null; int n = cuantos(p, c); if (n > 0 && n >= c[3]) { Set<String> s = aqui(p); s.add("escondido"); s.add("no_se_lleva_nada"); Caminos.pasa(p, "ABRE", s, c[0] + "," + c[1] + "," + c[2]); } }
    private static int cuantos(ServerPlayer p, int[] c) { if (!(p.level().getBlockEntity(new BlockPos(c[0], c[1], c[2])) instanceof net.minecraft.world.Container x)) return -1; int n = 0; for (int i = 0; i < x.getContainerSize(); i++) n += x.getItem(i).getCount(); return n; }
    @SubscribeEvent public static void alLlenar(PlayerInteractEvent.RightClickItem e) {
        if (e.getEntity() instanceof ServerPlayer j && Caminos.atento(j)) { if (e.getItemStack().is(Items.WRITABLE_BOOK)) { r(j).nota = t(j) + 12000; r(j).hojas = hojas(e.getItemStack()); } else if (e.getItemStack().is(Items.MAP)) anota(j, 0); }
        if (!(e.getEntity() instanceof ServerPlayer p) || !e.getItemStack().is(Items.GLASS_BOTTLE) || !Caminos.atento(p)) return; HitResult h = p.pick(5, 1, true); if (!(h instanceof BlockHitResult b) || !p.level().getFluidState(b.getBlockPos()).is(FluidTags.WATER)) return;
        Set<String> s = aqui(p); s.add("toma_agua"); String q = bioma(p); R r = r(p); si(s, !r.biomas.isEmpty() && r.biomas.iterator().next().equals(q) && r.biomas.size() > 1, "vuelve_al_primero"); r.biomas.add(q); Caminos.pasa(p, "BIOMA", s, q);
    }
    private static String bioma(ServerPlayer p) { return p.level().getBiome(p.blockPosition()).unwrapKey().map(k -> k.location().toString()).orElse("?"); }
    @SubscribeEvent public static void alTratar(TradeWithVillagerEvent e) { if (e.getEntity() instanceof ServerPlayer p && Caminos.atento(p)) { Set<String> s = aqui(p); si(s, s.contains("con_deuda") || s.contains("con_encargo"), "con_riesgo"); Caminos.pasa(p, "INTERCAMBIA", s, id(e.getMerchantOffer().getResult().getItem())); if (e.getMerchantOffer().getResult().is(Items.EMERALD)) { s.add("le_pagan_a_el"); Caminos.calla(p, "PAGA", s, "trato"); s.remove("le_pagan_a_el"); } if (s.contains("con_deuda")) { s.add("deuda_de_otro"); Caminos.pasa(p, "PAGA", s, "trato"); } } }
    /** Curar a mano: lo que ya cura en Minecraft, y además manzana, miel o pan a un aldeano o un animal herido. */
    @SubscribeEvent public static void alTocar(PlayerInteractEvent.EntityInteract e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || e.getHand() != InteractionHand.MAIN_HAND || !(e.getTarget() instanceof LivingEntity q) || !Caminos.atento(p) || q.getHealth() >= q.getMaxHealth()) return; ItemStack k = e.getItemStack(); float antes = q.getHealth(); boolean mio = q instanceof TamableAnimal a && p.getUUID().equals(a.getOwnerUUID()), mal = q instanceof Enemy;
        boolean cura = (q instanceof AbstractVillager || q instanceof Animal) && !mal && (k.is(Items.APPLE) || k.is(Items.HONEY_BOTTLE) || k.is(Items.BREAD)) && !(q instanceof Animal a && a.isFood(k));
        boolean cosido = q instanceof com.codecinis.mas.Levantado v && p.getUUID().equals(v.getOwnerUUID()); if (cosido) { cura = k.is(Items.APPLE) || k.is(Items.HONEY_BOTTLE) || k.is(Items.BREAD); if (!cura) return; }
        if (cura) { q.heal(4); if (!p.getAbilities().instabuild) { boolean miel = k.is(Items.HONEY_BOTTLE); k.shrink(1); if (miel) p.getInventory().placeItemBackInInventory(new ItemStack(Items.GLASS_BOTTLE)); } p.serverLevel().sendParticles(net.minecraft.core.particles.ParticleTypes.HAPPY_VILLAGER, q.getX(), q.getY(.7), q.getZ(), 6, .3, .3, .3, 0); e.setCanceled(true); e.setCancellationResult(InteractionResult.SUCCESS); }
        Set<String> s = aqui(p); s.add("a_otro"); si(s, antes < q.getMaxHealth() * .25F, "muy_herido"); si(s, mio, "a_su_bestia"); si(s, mal, "a_un_enemigo"); si(s, cosido, "a_su_criatura", "cosida"); si(s, q instanceof MushroomCow, "a_un_hongo"); if (cura) { Caminos.pasa(p, "CURA", s, id(q)); return; }
        p.server.tell(new net.minecraft.server.TickTask(p.server.getTickCount() + 1, () -> { if (q.isAlive() && (q.getHealth() > antes || mal && q instanceof ZombieVillager z && z.isConverting())) Caminos.pasa(p, "CURA", s, id(q)); }));
    }
    @SubscribeEvent public static void alCurarDeLejos(MobEffectEvent.Added e) { if (!(e.getEffectSource() instanceof ServerPlayer p) || e.getEntity() == p || !Caminos.atento(p) || !(e.getEffectInstance().getEffect() == net.minecraft.world.effect.MobEffects.REGENERATION || e.getEffectInstance().getEffect() == net.minecraft.world.effect.MobEffects.HEAL)) return; LivingEntity q = e.getEntity(); Set<String> s = aqui(p); s.add("a_otro"); si(s, q.getHealth() < q.getMaxHealth() * .25F, "muy_herido"); si(s, q instanceof Enemy, "a_un_enemigo"); Caminos.pasa(p, "CURA", s, id(q)); }

    // ------------------------------------------------------------------ hacer

    @SubscribeEvent public static void alHacer(PlayerEvent.ItemCraftedEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || !Caminos.atento(p)) return; ItemStack k = e.getCrafting(); if (k.is(Items.FILLED_MAP)) Caminos.calla(p, "HACE", new HashSet<>(Set.of("sello_repetido"))); if (!k.isDamageableItem()) return; k.getOrCreateTag().putBoolean("codecinis_manos", true); Set<String> s = aqui(p); Set<Item> metales = new HashSet<>(); for (int i = 0; i < e.getInventory().getContainerSize(); i++) { ItemStack x = e.getInventory().getItem(i); if (x.is(LINGOTES) || x.is(Tags.Items.NUGGETS)) metales.add(x.is(Items.IRON_NUGGET) ? Items.IRON_INGOT : x.is(Items.GOLD_NUGGET) ? Items.GOLD_INGOT : x.getItem()); }
        si(s, metales.size() >= 2, "dos_metales"); si(s, p.getRandom().nextInt(6) == 0, "salio_raro"); Caminos.pasa(p, "HACE", s, id(k.getItem()));
    }
    @SubscribeEvent public static void alForjar(AnvilRepairEvent e) { if (e.getEntity() instanceof ServerPlayer p && Caminos.atento(p)) { Set<String> s = aqui(p); s.add("dos_metales"); Caminos.pasa(p, "HACE", s, id(e.getOutput().getItem())); } }
    @SubscribeEvent public static void alFundir(PlayerEvent.ItemSmeltedEvent e) { if (e.getEntity() instanceof ServerPlayer p && Caminos.atento(p) && (e.getSmelting().is(LINGOTES) || e.getSmelting().is(Items.NETHERITE_SCRAP))) { Caminos.pasa(p, "FUNDE", aqui(p), id(e.getSmelting().getItem())); metal(p, id(e.getSmelting().getItem())); } }
    @SubscribeEvent public static void alQuebrar(PlayerDestroyItemEvent e) { if (e.getEntity() instanceof ServerPlayer p && Caminos.atento(p) && e.getOriginal().isDamageableItem()) Caminos.pasa(p, "QUIEBRA", aqui(p), id(e.getOriginal().getItem())); }
    @SubscribeEvent public static void alSoltar(ItemTossEvent e) { if (!(e.getPlayer() instanceof ServerPlayer p) || !Caminos.atento(p)) return; ItemStack k = e.getEntity().getItem(); if (!k.hasTag() || !k.getTag().contains("codecinis_manos") || p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(5), x -> x != p && (x instanceof Player || x instanceof AbstractVillager || x instanceof AbstractPiglin)).isEmpty()) return; Set<String> s = aqui(p); s.add("para_otro"); s.add("de_restos"); s.add("entrega_reliquia"); Caminos.pasa(p, "HACE", s, id(k.getItem())); }
    @SubscribeEvent public static void alDestilar(PlayerBrewedPotionEvent e) { if (e.getEntity() instanceof ServerPlayer p) mezcla(p, net.minecraft.world.item.alchemy.PotionUtils.getPotion(e.getStack()).getName("")); }
    /** También la llama el caldero de la alquimia. */
    public static void mezcla(ServerPlayer p, String receta) { com.codecinis.logros.Logros.junta(p, "mezclas", receta); if (!Caminos.atento(p)) return; R r = r(p); Set<String> s = aqui(p); si(s, r.mezclas.add(receta), "nuevo"); si(s, r.mezclaEn.add(bioma(p)), "bioma_nuevo"); Caminos.pasa(p, "MEZCLA", s, receta); }
    /** La llama el pueblo al recibir un encargo. */
    public static void cumple(ServerPlayer p, String cual, boolean mismoDia) { cumple(p, cual, mismoDia, false); }
    public static void cumple(ServerPlayer p, String cual, boolean mismoDia, boolean aPrueba) { if (!Caminos.atento(p)) return; Set<String> s = aqui(p); si(s, aPrueba, "voto_a_prueba"); Caminos.Suyo y = Caminos.de(p); if (y.rotos.remove(cual)) { s.add("voto_que_rompio"); y.sucio = true; } si(s, mismoDia, "antes_del_plazo"); Caminos.pasa(p, "CUMPLE", s, cual); }
    @SubscribeEvent public static void alComer(LivingEntityUseItemEvent.Finish e) { if (e.getEntity() instanceof ServerPlayer p && Caminos.atento(p)) { Set<String> s = aqui(p); si(s, e.getItem().is(Items.POTION), "toma_agua"); Caminos.pasa(p, "COME", s); } }

    // ------------------------------------------------------------------ lo que solo miran los que no se ofrecen

    private static void recibe(ServerPlayer p, R r, Set<String> s, DamageSource f, Entity a) {
        long t = t(p); if (a instanceof LivingEntity) { r.pelea = t; if (r.meHirio.size() > 32) r.meHirio.clear(); r.meHirio.put(a.getId(), t); lado(p, r, a); peleo(p); }
        si(s, t - r.pelea < 200, "en_pelea"); si(s, a instanceof Mob m && a instanceof Enemy && (m.getTarget() != p || Callados.quiere(p, "ajeno") && victima(p, m) != null), "ajeno");
        String[] el = {}; if (Callados.quiere(p, "elemento") || Callados.quiere(p, "devuelve_elemento")) { el = elementos(p, p, f); if (el.length > 0) { s.add("elemento"); r.elemento = el[0]; r.elementoT = t; } }
        Caminos.pasa(p, "RECIBE", s, el); Gesto.pasa(p, com.codecinis.core.viva.Hecho.RECIBE);
        // Un encargo que pasó por una pelea ya no es lo mismo que uno tranquilo.
        if (a instanceof LivingEntity && s.contains("con_encargo")) com.codecinis.mas.Pueblos.aPrueba(p);
    }
    private static void peleo(ServerPlayer p) { Caminos.Suyo y = Caminos.de(p); int hoy = com.codecinis.memoria.Memoria.dia(p.server); if (y.peleo != hoy) { y.peleo = hoy; y.sucio = true; } }
    private static void lado(ServerPlayer p, R r, Entity q) { if (r.lados.size() > 32) r.lados.clear(); r.lados.put(q.getId(), new Lado(plano(p, q), t(p))); }
    private static Vec3 plano(ServerPlayer p, Entity q) { return p.position().subtract(q.position()).multiply(1, 0, 1).normalize(); }
    private static boolean cruzo(ServerPlayer p, R r, Entity q, int ticks) { Lado x = r.lados.get(q.getId()); return x != null && t(p) - x.t <= ticks && x.v.dot(plano(p, q)) < -.3; }
    /** A punto de disparar, conjurar o estallar. */
    private static boolean porSonar(LivingEntity q) { return q instanceof Creeper c && (c.getSwellDir() > 0 || c.isIgnited()) || q instanceof SpellcasterIllager i && i.isCastingSpell() || q instanceof Mob && q.isUsingItem(); }

    private static void golpea(ServerPlayer p, R r, Set<String> s, LivingEntity q, DamageSource f, double lejos) {
        r.hirioNoche = true; peleo(p); if (r.golpes.size() > 64) r.golpes.clear(); r.golpes.merge(q.getId(), 1, Integer::sum); ItemStack k = p.getMainHandItem();
        si(s, p.getActiveEffects().stream().anyMatch(x -> x.getEffect().isBeneficial()), "con_bendicion"); si(s, cruzo(p, r, q, 80), "atraviesa"); lado(p, r, q); si(s, porSonar(q), "corta_un_llamado");
        si(s, q.getMaxHealth() >= 30 && k.hasTag() && k.getTag().contains("codecinis_manos"), "con_voto_fundido"); si(s, com.codecinis.mas.Herreria.lee(k) >= 0, "con_metal_vivo");
        if (Callados.quiere(p, "devuelve_elemento") && t(p) - r.elementoT < 1200) si(s, Arrays.asList(elementos(p, q, f)).contains(r.elemento), "devuelve_elemento");
        if (Callados.quiere(p, "firma_antigua") && !k.isEmpty()) for (int n = 0; n < 44; n++) if (n != Caminos.clase(p) && Callados.rango(p, n) >= 0 && com.codecinis.manos.Manos.suyo(n).is(k.getItem())) { Caminos.calla(p, "HACE", new HashSet<>(Set.of("firma_antigua"))); break; }
    }
    private static void vence(ServerPlayer p, R r, Set<String> s, LivingEntity q) {
        long t = t(p); si(s, q instanceof Mob m && m.getTarget() == p, "te_buscaba"); si(s, porSonar(q), "corta_un_llamado"); si(s, r.golpes.getOrDefault(q.getId(), 1) <= 1, "un_solo_golpe"); si(s, t - r.firmeza < 60, "tras_quieto");
        Set<UUID> d = r.mordidas.getOrDefault(q.getId(), Set.of()); si(s, d.size() >= 2, "dos_bestias_a_la_vez");
        if (Callados.quiere(p, "con_mascara")) { boolean m = com.codecinis.mascara.Mascara.paso(p) > 0; si(s, m, "con_mascara"); si(s, m && p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(24), x -> x instanceof com.codecinis.soberano.Corrupto c && p.getUUID().equals(c.dueno()) || x instanceof OwnableEntity o && p.getUUID().equals(o.getOwnerUUID())).isEmpty(), "sin_corte"); }
        for (UUID u : d) if (p.serverLevel().getEntity(u) instanceof LivingEntity x && x.isAlive()) { Set<String> y = new HashSet<>(s); y.add("con_su_criatura"); Caminos.calla(p, "VENCE", y, id(x)); }
    }
    private static void protege(ServerPlayer p, R r, Set<String> s, LivingEntity q) {
        si(s, r.meHirio.containsKey(q.getId()), "recibe_por_otro"); si(s, !s.contains("con_encargo"), "sin_votos"); si(s, s.contains("con_constructo"), "con_guardian");
        if (Callados.quiere(p, "orden_escrita")) for (ItemStack k : p.getInventory().items) if (k.is(Items.WRITTEN_BOOK) || k.is(Items.WRITABLE_BOOK) && hojas(k).stream().anyMatch(x -> !x.isBlank())) { s.add("orden_escrita"); break; }
    }
    /** El dueño de quien pega, si está jugando: su animal, su cuerpo cosido. */
    private static ServerPlayer dueno(Entity a) { return a instanceof OwnableEntity o && !(a instanceof Player) && o.getOwnerUUID() != null && a.getServer() != null ? a.getServer().getPlayerList().getPlayer(o.getOwnerUUID()) : null; }
    private static void muerde(LivingEntity q, Entity a) {
        if (q.level().isClientSide) return; ServerPlayer p = q instanceof Enemy ? dueno(a) : null; if (p != null && Caminos.atento(p)) { R r = r(p); if (r.mordidas.size() > 32) r.mordidas.clear(); r.mordidas.computeIfAbsent(q.getId(), n -> new HashSet<>()).add(a.getUUID()); if (a instanceof Animal) r.pelearon.add(a.getUUID()); }
        // Un gólem que recibe por la gente también para el golpe.
        if (q instanceof AbstractGolem && !(q instanceof Enemy) && a instanceof Enemy) for (Player x : q.level().players()) if (x.distanceToSqr(q) < 576 && Caminos.atento(x) && Callados.quiere((ServerPlayer) x, "con_golem")) Caminos.calla((ServerPlayer) x, "BLOQUEA", new HashSet<>(Set.of("con_golem")));
    }
    /** Lo que vencen, o pierden, los que están de su lado. */
    private static void deOtro(LivingEntity q, Entity a) {
        if (q.level().isClientSide || a == null) return;
        if (q instanceof Enemy) {
            ServerPlayer p = dueno(a); if (p != null && Caminos.atento(p)) { Set<String> s = aqui(p); s.add("con_su_criatura"); si(s, a instanceof com.codecinis.mas.Levantado, "con_criatura_cosida"); si(s, r(p).mordidas.getOrDefault(q.getId(), Set.of()).size() >= 2, "dos_bestias_a_la_vez"); Caminos.calla(p, "VENCE", s, id(a)); }
            if (a instanceof AbstractGolem) for (Player x : q.level().players()) if (x instanceof ServerPlayer j && Caminos.atento(j) && Callados.quiere(j, "golem_cuida_casa") && j.getRespawnPosition() != null && j.getRespawnDimension() == q.level().dimension() && j.getRespawnPosition().distSqr(q.blockPosition()) < 1024) Caminos.calla(j, "PROTEGE", new HashSet<>(Set.of("golem_cuida_casa")), id(a));
        } else if (q instanceof AbstractGolem && a instanceof Enemy) for (Player x : q.level().players()) if (x.distanceToSqr(q) < 1024 && Caminos.atento(x)) Caminos.calla((ServerPlayer) x, "MUERE_CONSTRUCTO", new HashSet<>(Set.of("defendia")), id(q));
    }
    private static void calma(ServerPlayer p, Mob m) {
        R r = r(p); long t = t(p); if (r.quieto < 3 || r.primero.containsKey(m.getId()) || !Callados.quiere(p, "calma_a_dos")) return; r.calmas.values().removeIf(x -> t - x > 600); r.calmas.put(m.getId(), t);
        if (r.calmas.size() >= 2) { r.calmas.clear(); Caminos.calla(p, "PERDONA", new HashSet<>(Set.of("calma_a_dos")), id(m)); }
    }
    /** Con la mano vacía le quita un mal a un animal: ese golpe no le duele. */
    @SubscribeEvent public static void alTocarConLaMano(AttackEntityEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || !(e.getTarget() instanceof Animal q) || !p.getMainHandItem().isEmpty() || !Caminos.atento(p) || !Callados.quiere(p, "suelta_lo_pegado")) return;
        List<net.minecraft.world.effect.MobEffect> malos = q.getActiveEffects().stream().map(net.minecraft.world.effect.MobEffectInstance::getEffect).filter(x -> x.getCategory() == net.minecraft.world.effect.MobEffectCategory.HARMFUL).toList(); if (malos.isEmpty() && !q.isOnFire()) return;
        malos.forEach(q::removeEffect); q.clearFire(); e.setCanceled(true); p.serverLevel().sendParticles(net.minecraft.core.particles.ParticleTypes.POOF, q.getX(), q.getY(.6), q.getZ(), 8, .3, .3, .3, .02); Caminos.calla(p, "GOLPEA", new HashSet<>(Set.of("suelta_lo_pegado")), id(q));
    }
    @SubscribeEvent public static void alArmarUno(EntityJoinLevelEvent e) {
        if (e.getLevel().isClientSide || e.loadedFromDisk() || !(e.getEntity() instanceof IronGolem g && g.isPlayerCreated() || e.getEntity() instanceof SnowGolem)) return;
        for (Player x : e.getLevel().players()) if (x.distanceToSqr(e.getEntity()) < 64 && Caminos.atento(x) && Callados.quiere((ServerPlayer) x, "guardian_en_puerta_ajena") && aldea((ServerLevel) e.getLevel(), x.blockPosition())) Caminos.calla((ServerPlayer) x, "PONE", new HashSet<>(Set.of("guardian_en_puerta_ajena")));
    }
    @SubscribeEvent public static void alSonar(VanillaGameEvent e) {
        if (!(e.getLevel() instanceof ServerLevel l) || !e.getVanillaEvent().is(GameEventTags.VIBRATIONS)) return;
        for (ServerPlayer p : l.players()) if (e.getCause() != p && Gesto.espera(p, com.codecinis.core.viva.Hecho.RUIDO) && p.distanceToSqr(e.getEventPosition()) < 256 && t(p) >= r(p).ruido) { r(p).ruido = t(p) + 10; Gesto.pasa(p, com.codecinis.core.viva.Hecho.RUIDO); }
    }

    /** Un encargo que se deja sin entregar. */
    public static void rompe(ServerPlayer p, String cual, boolean aPrueba) { if (!Caminos.atento(p)) return; Caminos.Suyo y = Caminos.de(p); y.rotos.remove(cual); y.rotos.add(cual); if (y.rotos.size() > 8) y.rotos.remove(0); y.sucio = true; Set<String> s = aqui(p); si(s, aPrueba, "voto_a_prueba"); Caminos.calla(p, "ROMPE_VOTO", s, cual); }
    /** Un metal distinto pasó por sus manos: del horno o de la herrería. */
    public static void metal(ServerPlayer p, String cual) { if (Caminos.atento(p)) Caminos.calla(p, "FUNDE", new HashSet<>(Set.of("metal_especial")), cual); }
    public static void selevanta(ServerPlayer p) { if (Caminos.atento(p)) Caminos.calla(p, "HACE", new HashSet<>(Set.of("primer_corrupto"))); }

    private static List<String> hojas(ItemStack k) { List<String> l = new ArrayList<>(); if (k.hasTag()) { net.minecraft.nbt.ListTag g = k.getTag().getList("pages", 8); for (int i = 0; i < g.size(); i++) l.add(g.getString(i).strip()); } return l; }
    /** Dejó dicho algo de este lugar: una página escrita o un mapa empezado. */
    private static void anota(ServerPlayer p, int hoja) {
        Caminos.Suyo y = Caminos.de(p); String b = bioma(p); int lugar = b.hashCode();
        if (hoja != 0) { for (int i = 0; i + 1 < y.notas.length; i += 2) if (y.notas[i] == hoja && y.notas[i + 1] != lugar) { Caminos.calla(p, "HACE", new HashSet<>(Set.of("sello_repetido"))); break; } int n = Math.min(14, y.notas.length); int[] z = new int[n + 2]; System.arraycopy(y.notas, y.notas.length - n, z, 0, n); z[n] = hoja; z[n + 1] = lugar; y.notas = z; }
        if (y.primero1.isEmpty()) y.primero1 = b; y.sucio = true; Set<String> s = aqui(p); s.add("anotado"); Caminos.calla(p, "BIOMA", s, b);
    }
    private static void espora(ServerPlayer p, BlockPos b) { if (!Callados.quiere(p, "espora_sin_quemar") || p.level().dimension() != net.minecraft.world.level.Level.OVERWORLD) return; Caminos.Suyo y = Caminos.de(p); int n = Math.min(14, y.esporas.length); long[] z = new long[n + 2]; System.arraycopy(y.esporas, y.esporas.length - n, z, 0, n); z[n] = b.asLong(); z[n + 1] = com.codecinis.memoria.Memoria.dia(p.server); y.esporas = z; y.sucio = true; }

    private static void amanece(ServerPlayer p, R r, Set<String> s) {
        si(s, r.enemigoNoche && !r.hirioNoche, "enemigo_cerca"); si(s, r.pelearon.size() >= 2, "pelearon");
        si(s, p.level().getEntitiesOfClass(TamableAnimal.class, p.getBoundingBox().inflate(24), a -> a.isAlive() && p.getUUID().equals(a.getOwnerUUID())).size() >= 2, "con_dos_bestias");
    }
    private static void callado(ServerPlayer p, R r, ServerLevel l, long t) {
        Caminos.Suyo y = Caminos.de(p); int c = Caminos.clase(p), hoy = com.codecinis.memoria.Memoria.dia(p.server);
        if (y.clase != c) { int antes = y.clase; y.clase = c; y.sucio = true; Callados.olvida(p); if (antes >= 0 && c >= 0) { Set<String> s = aqui(p); si(s, Callados.rango(p, antes) >= 1, "llego_a_llama"); Caminos.calla(p, "CAMBIA", s, String.valueOf(antes)); } }
        // El rango puede haber subido, o haberse entendido con lo que lleva: cada tanto se vuelve a mirar qué le corresponde.
        if (p.tickCount % 1200 < 20) Callados.olvida(p);
        int m = com.codecinis.mascara.Mascara.paso(p); if (m > y.mascara) { if (m < com.codecinis.mascara.Mascara.PAR) y.mascara = m; else { Callados.olvida(p); for (y.mascara = m, m = 0; m < 5; m++) Caminos.calla(p, "MASCARA", new HashSet<>(Set.of("paso_completo")), String.valueOf(m)); } y.sucio = true; }
        if (r.quieto >= 5) r.firmeza = t;
        if (p.isSprinting()) { Gesto.pasa(p, com.codecinis.core.viva.Hecho.CORRE); if (t - r.hiere > 200 && Callados.quiere(p, "CORRE")) for (LivingEntity q : l.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(7), x -> x instanceof Enemy && x.isAlive())) { if (cruzo(p, r, q, 60)) { r.lados.remove(q.getId()); Caminos.calla(p, "CORRE", new HashSet<>(Set.of("atraviesa", "sin_pelear"))); break; } lado(p, r, q); } }
        if (!r.enemigoNoche && l.isNight() && p.tickCount % 100 < 20 && Callados.quiere(p, "enemigo_cerca")) r.enemigoNoche = !l.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(16), x -> x instanceof Enemy && x.isAlive()).isEmpty();
        if (r.nota > t) for (ItemStack k : new ItemStack[] {p.getMainHandItem(), p.getOffhandItem()}) if (k.is(Items.WRITABLE_BOOK)) { List<String> h = hojas(k); if (!h.equals(r.hojas)) { for (int i = 0; i < h.size(); i++) if (!h.get(i).isBlank() && (i >= r.hojas.size() || !h.get(i).equals(r.hojas.get(i)))) anota(p, h.get(i).hashCode() | 1); r.hojas = h; } break; }
        if (Callados.quiere(p, "no_cambia_nada")) { if (bioma(p).equals(y.primero1)) { if (++r.quietoEnPrimero == 20) Caminos.calla(p, "BIOMA", new HashSet<>(Set.of("vuelve_al_primero", "no_cambia_nada")), y.primero1); } else r.quietoEnPrimero = 0; }
        if (y.esporas.length > 0 && y.esporas[1] < hoy && l.dimension() == net.minecraft.world.level.Level.OVERWORLD) { long[] e = y.esporas; List<Long> q = new ArrayList<>(); boolean sirve = false; for (int i = 0; i + 1 < e.length; i += 2) { BlockPos b = BlockPos.of(e[i]); if (e[i + 1] >= hoy) { q.add(e[i]); q.add(e[i + 1]); continue; } if (!com.codecinis.mas.Cargado.esta(l, b)) { if (hoy - e[i + 1] <= 4) { q.add(e[i]); q.add(e[i + 1]); } continue; } sirve |= l.getBlockState(b).getBlock() instanceof MushroomBlock && y.peleo >= e[i + 1]; }
            if (q.size() != e.length) { y.esporas = q.stream().mapToLong(x -> x).toArray(); y.sucio = true; if (sirve) Caminos.calla(p, "SIEMBRA", new HashSet<>(Set.of("espora_sin_quemar", "pudo_usarla"))); } }
        Callados.pequeno(p, y, r.quieto, r.quieto >= 6 && l.getBlockStates(p.getBoundingBox().inflate(3)).anyMatch(b -> b.getBlock() instanceof MushroomBlock || b.is(Blocks.MYCELIUM)));
        Caminos.guarda(p, y);
    }

    // ------------------------------------------------------------------ cada segundo

    @SubscribeEvent public static void alPasar(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p)) return; if (p.tickCount % 2 == 0) Gesto.pasa(p); if (p.tickCount % 20 != 11 || !Caminos.atento(p) || !p.isAlive()) return; R r = r(p); ServerLevel l = p.serverLevel(); long t = t(p); if (Caminos.mira(p)) Caminos.segundo(p); callado(p, r, l, t);
        double anduvo = Math.hypot(p.getX() - r.x, p.getZ() - r.z); boolean movio = anduvo + Math.abs(p.getY() - r.y) > .1; r.x = p.getX(); r.y = p.getY(); r.z = p.getZ(); if (Math.hypot(p.getX() - r.x0, p.getZ() - r.z0) > 1) { r.x0 = p.getX(); r.z0 = p.getZ(); r.firme = t; }
        r.quieto = movio ? 0 : r.quieto + 1; if (p.isSprinting()) { r.corre++; r.corrio = 0; } else { if (r.corre >= 5) r.corrio = 1; else if (r.corrio > 0) r.corrio++; r.corre = 0; } Gesto.segundo(p, r.quieto, anduvo);
        if (r.quieto >= 3 && r.quieto % 3 == 0) Caminos.pasa(p, "QUIETO", aqui(p, "QUIETO")); if (r.corre > 0 && r.corre % 4 == 0) { Set<String> s = aqui(p, "CORRE"); si(s, t - r.conHumo < 200 && t - r.hiere > 200 && !s.contains("dentro_del_humo"), "deja_ir_la_niebla"); Caminos.pasa(p, "CORRE", s); } if (p.tickCount % 40 == 11 && humo(l, p.blockPosition())) r.conHumo = t;
        String b = bioma(p); if (!b.equals(r.bioma)) { boolean antes = r.bioma != null; r.bioma = b; if (antes) { Set<String> s = aqui(p); Holder<net.minecraft.world.level.biome.Biome> q = l.getBiome(p.blockPosition()); si(s, q.is(BiomeTags.IS_NETHER) || q.is(BiomeTags.IS_DEEP_OCEAN) || q.is(BiomeTags.IS_MOUNTAIN) || q.is(Tags.Biomes.IS_DESERT) || q.is(Tags.Biomes.IS_SWAMP) || q.is(Tags.Biomes.IS_SNOWY) || q.is(Tags.Biomes.IS_PEAK) || q.is(BiomeTags.IS_BADLANDS) || q.is(BiomeTags.HAS_DESERT_PYRAMID), "extremo"); si(s, r.vistos.contains(b), "divisado_antes"); Caminos.pasa(p, "BIOMA", s, b); } }
        if (p.isScoping() || r.quieto >= 2 && p.getY() > 90) { HitResult h = p.pick(com.codecinis.mas.Cargado.hasta(l, p.getEyePosition(), p.getLookAngle(), 160), 1, false); if (h.getType() == HitResult.Type.BLOCK && h.getLocation().distanceToSqr(p.position()) > 2500) { BlockPos x = BlockPos.containing(h.getLocation()); if (com.codecinis.mas.Cargado.esta(l, x.offset(-4, 0, -4), x.offset(4, 0, 4))) l.getBiome(x).unwrapKey().ifPresent(k -> r.vistos.add(k.location().toString())); } }
        int c = (l.isNight() ? 1 : 0) | (l.isRaining() ? 2 : 0); if (r.clima >= 0 && c != r.clima) { Set<String> s = aqui(p); BlockPos cama = p.getRespawnPosition(); si(s, cama == null || cama.distSqr(p.blockPosition()) > 2304, "fuera_de_casa"); si(s, !r.aldeaHerida, "nadie_herido"); amanece(p, r, s);
            if ((c & 1) != (r.clima & 1)) { if ((c & 1) != 0) { r.aldeaHerida = r.hirioNoche = r.enemigoNoche = false; r.pelearon.clear(); } Caminos.pasa(p, (c & 1) != 0 ? "ANOCHECE" : "AMANECE", s); if ((c & 1) == 0) r.hoy.clear(); } if ((c & 2) != (r.clima & 2)) Caminos.pasa(p, (c & 2) != 0 ? "LLUEVE" : "ESCAMPA", s); } r.clima = c;
        int d = p.getCapability(PlayerDataEvents.DATA).map(CodeCinisPlayerData::debt).orElse(0); if (r.deuda > 0 && d == 0) { Set<String> s = aqui(p); si(s, l.isDay(), "antes_de_anochecer"); Caminos.pasa(p, "PAGA", s, "suya"); } r.deuda = d;
        // Un enemigo que él hirió y sigue vivo veinte segundos después: lo dejó ir.
        for (Iterator<Herido> i = r.heridos.values().iterator(); i.hasNext(); ) { Herido h = i.next(); if (!h.q.isAlive() || h.q.isRemoved()) i.remove(); else if (t - h.cuando >= 400) { i.remove(); if (h.q.getHealth() >= h.q.getMaxHealth() && !(h.q instanceof Animal)) continue; Set<String> s = aqui(p); si(s, h.borde, "borde_luz"); si(s, h.q.getMaxHealth() >= 30, "contra_fuerte"); si(s, h.q instanceof Animal, "era_animal"); s.add("le_corre_la_fecha"); si(s, h.ajeno, "protegia_a_otro"); si(s, h.q instanceof Enemy && h.q.getHealth() < h.q.getMaxHealth() * .25F, "pelea_ganada"); si(s, r.meHirio.remove(h.q.getId()) != null, "deuda_de_otro"); Caminos.pasa(p, "PERDONA", s, id(h.q)); } }
    }
    @SubscribeEvent public static void alEntrar(PlayerEvent.PlayerLoggedInEvent e) { if (e.getEntity() instanceof ServerPlayer p) Caminos.cuenta(p); }
    /** Al cerrar el mundo no queda nada para el siguiente. */
    @SubscribeEvent public static void alCerrar(net.minecraftforge.event.server.ServerStoppedEvent e) { DE.clear(); Caminos.cierra(); }
    @SubscribeEvent public static void alSalir(PlayerEvent.PlayerLoggedOutEvent e) { if (e.getEntity() instanceof ServerPlayer p) Caminos.olvida(p); DE.remove(e.getEntity().getUUID()); }
}
