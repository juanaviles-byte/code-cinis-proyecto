package com.codecinis.mascara;

import com.codecinis.CodeCinis;
import com.codecinis.armadura.Armaduras;
import com.codecinis.core.*;
import com.codecinis.hilo.Hilo;
import com.codecinis.magic.Fights;
import com.codecinis.mind.Mente;
import com.codecinis.soberano.*;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.world.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.registries.*;

/**
 * La máscara, con cualquier clase. Una noche la lleva puesta un monstruo; quien lo vence puede ponérsela, y desde ahí la relación
 * avanza en cinco pasos. No se saca. El libro es el único que habla.
 */
public final class Mascara {
    private static final DeferredRegister<Item> OBJETOS = DeferredRegister.create(ForgeRegistries.ITEMS, CodeCinis.ID);
    public static final RegistryObject<Item> SUELTA = OBJETOS.register("mascara", Suelta::new);
    public static final int NADA = 0, AJENA = 1, ESTUDIA = 2, ROSTRO = 3, ENTIENDEN = 4, UNA = 5, PAR = 6;
    /** Para pasar de cada paso al siguiente: enemigos vencidos y días. */
    private static final int[] VENCE = {0, 4, 10, 16, 25}, DIAS = {0, 1, 1, 2, 2};
    private static final int SEGUNDO = 20;
    private Mascara() { }

    /** @param paso en qué va; {@code van}, vencidos en este paso; {@code dia}, cuándo empezó el paso o, antes de tenerla, la clase */
    private static final class M { int paso, van, dia = -1, clase = -1, noche = -1, marcas; boolean abierta, pelea; int vista = -2; long corrupto, acorde; UUID quien; final Set<String> dichas = new HashSet<>(); }
    private static final Map<UUID, M> DE = new HashMap<>();
    private static M de(ServerPlayer p) { return DE.computeIfAbsent(p.getUUID(), u -> { CompoundTag t = Hilo.lee(p, "mascara"); M m = new M(); if (t.isEmpty()) return m; m.paso = t.getInt("paso"); m.van = t.getInt("van"); m.dia = t.getInt("dia"); m.clase = t.getInt("clase"); m.noche = t.getInt("noche"); m.marcas = t.getInt("marcas"); m.abierta = t.getBoolean("abierta"); if (t.hasUUID("quien")) m.quien = t.getUUID("quien"); for (String s : t.getString("dichas").split(" ")) if (!s.isEmpty()) m.dichas.add(s); return m; }); }
    private static void guarda(ServerPlayer p, M m) { CompoundTag t = new CompoundTag(); t.putInt("paso", m.paso); t.putInt("van", m.van); t.putInt("dia", m.dia); t.putInt("clase", m.clase); t.putInt("noche", m.noche); t.putInt("marcas", m.marcas); if (m.abierta) t.putBoolean("abierta", true); if (m.quien != null) t.putUUID("quien", m.quien); t.putString("dichas", String.join(" ", m.dichas)); Hilo.guarda(p, "mascara", t); }

    public static void conecta(IEventBus bus) { OBJETOS.register(bus); if (com.codecinis.core.Edicion.hay()) return; MinecraftForge.EVENT_BUS.register(Mascara.class); MarcasVivas.conecta(); Hilo.atiende("mascara_elige", (p, t) -> elige(p, t.getBoolean("par"))); Hilo.atiende("mascara_abre", (p, t) -> abre(p)); }

    private static int clase(Player p) { return p.getCapability(PlayerDataEvents.DATA).map(CodeCinisPlayerData::archetype).orElse(-1); }
    private static int rango(Player p) { return p.getCapability(PlayerDataEvents.DATA).map(CodeCinisPlayerData::tier).orElse(0); }
    private static int dia(ServerPlayer p) { return com.codecinis.memoria.Memoria.dia(p.server); }
    /** Cada frase, una vez en la vida. */
    private static void habla(ServerPlayer p, M m, String k) { if (m.dichas.add(k)) { Mente.anotar(p, Component.translatable("codecinis.mascara." + k).getString()); guarda(p, m); } }
    /** El rostro: el primer pilar de su clase, de 1 a 7; antes del tercer paso, ninguno. */
    private static int rostro(int clase) { for (Pillar q : Pillar.values()) if (Armaduras.suyo(clase, q)) return q.ordinal() + 1; return 0; }
    private static Pillar magia(ServerPlayer p, M m) { int r = m.paso >= ROSTRO ? rostro(clase(p)) : 0; return r == 0 ? null : Pillar.values()[r - 1]; }

    // ------------------------------------------------------------------ el encuentro

    /** Desde el cuarto día con clase, una oportunidad por noche afuera, que crece. */
    private static void noche(ServerPlayer p, M m) {
        ServerLevel l = p.serverLevel(); if (l.dimension() != Level.OVERWORLD || !l.isNight() || !l.canSeeSky(p.blockPosition().above()) || m.noche == dia(p) || l.getDifficulty() == Difficulty.PEACEFUL) return; int d = dia(p) - m.dia; if (d < 4 || p.getInventory().countItem(SUELTA.get()) > 0) return; if (l.getDayTime() % 24000 < 14000 + p.getId() % 1500) return;
        m.noche = dia(p); if (p.getRandom().nextFloat() < Math.min(.5F, .02F + .014F * (d - 4))) aparece(p); guarda(p, m);
    }
    /** Lo hace venir a esta distancia, si hay dónde. */
    public static boolean aparece(ServerPlayer p) {
        ServerLevel l = p.serverLevel(); for (int i = 0; i < 24; i++) { double a = p.getRandom().nextDouble() * Math.PI * 2, r = 18 + p.getRandom().nextInt(10); BlockPos b = l.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, BlockPos.containing(p.getX() + Math.cos(a) * r, 0, p.getZ() + Math.sin(a) * r)); if (Math.abs(b.getY() - p.getY()) > 8 || !l.getFluidState(b).isEmpty() || !l.getFluidState(b.below()).isEmpty()) continue;
            Monster q = p.getRandom().nextBoolean() ? EntityType.ZOMBIE.create(l) : EntityType.HUSK.create(l); if (q == null) return false; q.moveTo(b.getX() + .5, b.getY(), b.getZ() + .5, 0, 0); q.finalizeSpawn(l, l.getCurrentDifficultyAt(b), MobSpawnType.EVENT, null, null); if (q instanceof Zombie z) z.setBaby(false); for (EquipmentSlot s : EquipmentSlot.values()) { q.setItemSlot(s, ItemStack.EMPTY); q.setDropChance(s, 0); }
            q.setItemSlot(EquipmentSlot.HEAD, new ItemStack(SUELTA.get())); q.getAttribute(Attributes.MAX_HEALTH).setBaseValue(44); q.setHealth(44); q.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(.27); q.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(5); q.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(.5); q.setPersistenceRequired(); q.getPersistentData().putUUID("cc_mascara", p.getUUID()); q.setTarget(p); l.addFreshEntity(q); M m = de(p); m.quien = q.getUUID(); guarda(p, m); l.playSound(null, b, SoundEvents.SCULK_SHRIEKER_SHRIEK, SoundSource.HOSTILE, .5F, .6F); return true; } return false;
    }
    private static void portador(ServerPlayer p, M m) {
        if (m.quien == null || !(p.serverLevel().getEntity(m.quien) instanceof Monster q)) return; ServerLevel l = p.serverLevel(); l.sendParticles(new DustParticleOptions(new org.joml.Vector3f(.1F, .08F, .14F), 1.2F), q.getX(), q.getY() + 1.9, q.getZ(), 5, .25, .2, .25, 0); if (q.getTarget() == null && q.distanceToSqr(p) < 1600) q.setTarget(p); if (q.distanceToSqr(p) < 400 && p.hasLineOfSight(q)) habla(p, m, "encuentro_01");
        if (l.isDay() && l.canSeeSky(q.blockPosition().above())) { l.sendParticles(ParticleTypes.LARGE_SMOKE, q.getX(), q.getY() + 1, q.getZ(), 24, .3, .7, .3, .01); q.discard(); m.quien = null; guarda(p, m); }
    }
    @SubscribeEvent(priority = EventPriority.LOWEST) public static void alMorir(LivingDeathEvent e) {
        if (e.isCanceled() || e.getEntity().level().isClientSide) return; LivingEntity q = e.getEntity(); if (q.getPersistentData().hasUUID("cc_mascara")) { ItemEntity i = new ItemEntity(q.level(), q.getX(), q.getY() + .6, q.getZ(), new ItemStack(SUELTA.get())); i.setUnlimitedLifetime(); i.setInvulnerable(true); i.setGlowingTag(true); q.level().addFreshEntity(i); ServerPlayer p = q.level().getServer() == null ? null : q.level().getServer().getPlayerList().getPlayer(q.getPersistentData().getUUID("cc_mascara")); if (p != null) { M m = de(p); m.quien = null; habla(p, m, "encuentro_02"); } return; }
        if (e.getSource().getEntity() instanceof ServerPlayer p && q instanceof Enemy) vencio(p, q);
    }

    /** La que cayó: se pone con el botón de usar. Se la lleva quien ya tiene clase y no la tiene puesta. */
    private static final class Suelta extends Item {
        Suelta() { super(new Properties().stacksTo(1).fireResistant().rarity(Rarity.UNCOMMON)); }
        @Override public InteractionResultHolder<ItemStack> use(Level l, Player q, InteractionHand h) { ItemStack i = q.getItemInHand(h); if (!(q instanceof ServerPlayer p)) return InteractionResultHolder.sidedSuccess(i, true); if (!pone(p)) { p.displayClientMessage(Component.translatable("codecinis.mascara.no"), true); return InteractionResultHolder.fail(i); } i.shrink(1); return InteractionResultHolder.consume(i); }
        @Override public void appendHoverText(ItemStack s, Level l, List<Component> t, TooltipFlag f) { t.add(Component.translatable("codecinis.mascara.dice").withStyle(net.minecraft.ChatFormatting.DARK_GRAY)); }
        @Override public boolean canEquip(ItemStack s, EquipmentSlot a, Entity e) { return false; }
    }
    public static boolean pone(ServerPlayer p) { M m = de(p); int c = clase(p); if (c < 0 || c == ClaseDePrueba.NUMERO || m.paso != NADA) return false; paso(p, m, AJENA); habla(p, m, "encuentro_03"); p.level().playSound(null, p.blockPosition(), SoundEvents.ARMOR_EQUIP_NETHERITE, SoundSource.PLAYERS, 1, .6F); return true; }

    // ------------------------------------------------------------------ los cinco pasos

    private static final String[] AL_EMPEZAR = {"", "ajena_01", "estudia_01", "rostro_01", "", "una_sola_01", ""};
    private static void paso(ServerPlayer p, M m, int n) { m.paso = n; m.van = 0; m.dia = dia(p); m.clase = clase(p); guarda(p, m); avisa(p, m); if (!AL_EMPEZAR[n].isEmpty() && n != AJENA) habla(p, m, AL_EMPEZAR[n]); if (n > AJENA) { p.serverLevel().sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, net.minecraft.world.level.block.Blocks.BLACK_CONCRETE_POWDER.defaultBlockState()), p.getX(), p.getEyeY(), p.getZ(), 30, .3, .3, .3, .05); p.level().playSound(null, p.blockPosition(), SoundEvents.SCULK_BLOCK_CHARGE, SoundSource.PLAYERS, .8F, .7F); } if (n == UNA) ofrece(p); }
    /** En qué paso va con ella; cero, si no la lleva. */
    public static int paso(ServerPlayer p) { return de(p).paso; }
    public static void salta(ServerPlayer p, int n) { paso(p, de(p), n); }
    public static String estado(ServerPlayer p) { M m = de(p); return "paso " + m.paso + " van " + m.van + " dia " + m.dia + " marcas " + Integer.bitCount(m.marcas) + " rostro " + magia(p, m) + " abierta " + m.abierta + " portador " + (m.quien != null) + " dichas " + m.dichas.size(); }

    private static void vencio(ServerPlayer p, LivingEntity q) {
        M m = de(p); if (m.paso == NADA) return; m.van++; long t = p.level().getGameTime(); if (m.paso == AJENA) habla(p, m, m.van >= 2 ? "ajena_03" : "ajena_01"); if (m.paso == ESTUDIA && m.van >= 3) habla(p, m, "estudia_03"); if (m.paso == ROSTRO && m.van >= 2) habla(p, m, "rostro_03");
        // Copia la pelea: de lo vencido se levanta uno, flaco primero y a tu manera después.
        if (m.paso >= ESTUDIA && clase(p) != ClaseDePrueba.NUMERO && (m.corrupto == 0 || t - m.corrupto > (m.paso == PAR ? 30 : 45) * SEGUNDO) && Prestado.llama(p, especie(p, m), m.paso >= ENTIENDEN ? 1 : .5F)) { com.codecinis.camino.Sucesos.selevanta(p); m.corrupto = t; habla(p, m, m.paso >= ENTIENDEN ? "entienden_03" : "estudia_02"); }
        if (magia(p, m) == Pillar.CORRUPCION) brasa(p, 4); if (magia(p, m) == Pillar.VIRTUD) for (LivingEntity x : p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(7), x -> x instanceof Player || x instanceof net.minecraft.world.entity.npc.AbstractVillager || x instanceof OwnableEntity o && p.getUUID().equals(o.getOwnerUUID()))) x.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 60, 0, false, false));
        guarda(p, m);
    }
    private static int especie(ServerPlayer p, M m) { if (m.paso < ENTIENDEN) return 0; int r = rostro(clase(p)); return r == 0 ? 0 : switch (Pillar.values()[r - 1]) { case TEMPLE, VIRTUD -> 0; case VIGILIA, ALQUIMIA -> 1; default -> 2; }; }
    private static void brasa(ServerPlayer p, int n) { p.getCapability(PlayerDataEvents.DATA).ifPresent(d -> { long g = p.level().getGameTime(); d.setEmber(Math.min(100, d.emberAt(g) + n), g); }); }

    @SubscribeEvent public static void alPasar(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p) || p.tickCount % 20 != 13 || !p.isAlive() || p.isSpectator()) return; M m = de(p); int c = clase(p); pelea(p, m); if (c != m.vista) { m.vista = c; avisa(p, m); } if (c < 0 || c == ClaseDePrueba.NUMERO) return;
        if (m.paso == NADA) { if (m.dia < 0 || m.clase < 0) { m.dia = dia(p); m.clase = c; guarda(p, m); } portador(p, m); noche(p, m); return; }
        // Si cambia de clase, la aprende también, y la anterior queda como marca.
        if (c != m.clase) { if (m.clase >= 0 && m.clase < 32) m.marcas |= 1 << m.clase; MarcasVivas.gana(p, m.clase); m.clase = c; habla(p, m, "cambio_01"); guarda(p, m); avisa(p, m); }
        if (m.paso == AJENA && p.getRandom().nextInt(20) == 0) habla(p, m, "ajena_01"); if (m.paso == AJENA && dia(p) > m.dia) habla(p, m, "ajena_02"); if (m.paso == ROSTRO && !p.level().getEntitiesOfClass(net.minecraft.world.entity.npc.AbstractVillager.class, p.getBoundingBox().inflate(4)).isEmpty()) habla(p, m, "rostro_02");
        if (m.paso < UNA && m.van >= VENCE[m.paso] && dia(p) - m.dia >= DIAS[m.paso] && (m.paso < ENTIENDEN || rango(p) >= 1)) { paso(p, m, m.paso + 1); return; } if (m.paso == UNA && p.level().getDayTime() % 24000 < 20) ofrece(p);
        Pillar q = magia(p, m); if (q == null) return;
        switch (q) {
            case VIGILIA -> { for (LivingEntity x : p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(10), x -> x instanceof Enemy && x.isInvisible())) x.addEffect(new MobEffectInstance(MobEffects.GLOWING, 60, 0, false, false)); }
            case ALQUIMIA -> p.removeEffect(MobEffects.POISON);
            case OFICIO -> { for (Animal x : p.level().getEntitiesOfClass(Animal.class, p.getBoundingBox().inflate(9), x -> !x.isLeashed() && x.getRandom().nextInt(6) == 0)) { x.getLookControl().setLookAt(p); if (x.distanceToSqr(p) > 12) x.getNavigation().moveTo(p, 1); } }
            default -> { }
        }
    }
    /** El Acorde: con poca vida, el libro y ella responden a la vez. Una vez cada dos minutos. */
    @SubscribeEvent(priority = EventPriority.LOWEST) public static void alDoler(LivingDamageEvent e) {
        if (e.isCanceled() || !(e.getEntity() instanceof ServerPlayer p)) return; M m = de(p); if (m.paso < ENTIENDEN || clase(p) == ClaseDePrueba.NUMERO) return; long t = p.level().getGameTime(); if (e.getSource().getEntity() instanceof LivingEntity) habla(p, m, "entienden_01"); if (p.getHealth() - e.getAmount() > p.getMaxHealth() * .3F || m.acorde != 0 && t - m.acorde < 120 * SEGUNDO) return; m.acorde = t; brasa(p, 10); p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 70, 0, false, false)); p.serverLevel().sendParticles(new DustParticleOptions(new org.joml.Vector3f(.75F, .54F, 1), 1), p.getX(), p.getEyeY(), p.getZ(), 26, .4, .4, .4, 0); p.level().playSound(null, p.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1, .5F); habla(p, m, "entienden_02");
    }
    @SubscribeEvent public static void alParar(ShieldBlockEvent e) { if (!e.isCanceled() && e.getEntity() instanceof ServerPlayer p && magia(p, de(p)) == Pillar.TEMPLE) brasa(p, 3); }
    @SubscribeEvent public static void alVerse(LivingEvent.LivingVisibilityEvent e) { if (e.getEntity() instanceof ServerPlayer p && magia(p, de(p)) == Pillar.SOMBRAS) e.modifyVisibility(.7); }

    // ------------------------------------------------------------------ la elección

    private static void ofrece(ServerPlayer p) { Hilo.a(p, "mascara_ofrece", new CompoundTag()); }
    private static void elige(ServerPlayer p, boolean par) {
        M m = de(p); if (m.paso != UNA) return; if (par) { habla(p, m, "una_sola_par"); paso(p, m, PAR); return; } habla(p, m, "una_sola_manda"); paso(p, m, PAR); if (ClaseDePrueba.cambia(p, ClaseDePrueba.NUMERO)) { com.codecinis.manos.Manos.da(p); com.codecinis.camino.Caminos.cuenta(p); MarcasVivas.hereda(p); } com.codecinis.book.BookSync.send(p); avisa(p, m);
    }

    // ------------------------------------------------------------------ abrirla

    private static boolean lleva(ServerPlayer p, M m) { return m.paso > NADA || clase(p) == ClaseDePrueba.NUMERO; }
    /** No se saca, pero se abre como un libro y se le ve la cara. No cambia ninguna fuerza. */
    private static void abre(ServerPlayer p) {
        M m = de(p); if (!lleva(p, m) || !p.isAlive() || p.isSpectator()) return; m.pelea = Fights.recent(p); m.abierta = !m.abierta; guarda(p, m); avisa(p, m); p.displayClientMessage(Component.translatable("codecinis.mascara." + (!m.abierta ? "cierra.ya" : m.pelea ? "abre.pelea" : "abre.ya")), true); if (!m.pelea) suena(p, m.abierta);
    }
    private static void suena(ServerPlayer p, boolean abre) { p.level().playSound(null, p.blockPosition(), SoundEvents.ARMOR_EQUIP_NETHERITE, SoundSource.PLAYERS, .7F, abre ? 1.5F : 1.1F); p.level().playSound(null, p.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, .7F, abre ? .7F : .5F); }
    /** En una pelea se cierra sola, y vuelve a abrirse cuando pasa. */
    private static void pelea(ServerPlayer p, M m) { boolean ya = m.abierta && Fights.recent(p); if (ya == m.pelea) return; m.pelea = ya; if (!m.abierta) return; avisa(p, m); if (lleva(p, m)) suena(p, !ya); }

    // ------------------------------------------------------------------ que la vean

    private static CompoundTag vista(ServerPlayer p, M m) { CompoundTag t = new CompoundTag(); t.putInt("id", p.getId()); t.putInt("p", clase(p) == ClaseDePrueba.NUMERO ? 0 : m.paso); t.putInt("r", m.paso >= ROSTRO ? rostro(clase(p)) : 0); t.putBoolean("ab", m.abierta && !m.pelea && lleva(p, m)); MarcasVivas.vista(p, t); return t; }
    static void avisa(ServerPlayer p) { avisa(p, de(p)); }
    private static void avisa(ServerPlayer p, M m) { if (p.connection != null) Hilo.aTodos(p, "mascara_vista", vista(p, m)); }
    @SubscribeEvent public static void alSeguir(PlayerEvent.StartTracking e) { if (e.getTarget() instanceof ServerPlayer q && e.getEntity() instanceof ServerPlayer p && (de(q).paso > 0 || MarcasVivas.lleva(q))) Hilo.a(p, "mascara_vista", vista(q, de(q))); }
    /** Al cerrar el mundo no queda nada para el siguiente. */
    @SubscribeEvent public static void alCerrar(net.minecraftforge.event.server.ServerStoppedEvent e) { DE.clear(); }
    @SubscribeEvent public static void alEntrar(PlayerEvent.PlayerLoggedInEvent e) { if (e.getEntity() instanceof ServerPlayer p) avisa(p, de(p)); }
    @SubscribeEvent public static void alVolver(PlayerEvent.PlayerRespawnEvent e) { if (e.getEntity() instanceof ServerPlayer p) avisa(p, de(p)); }
    @SubscribeEvent public static void alCruzar(PlayerEvent.PlayerChangedDimensionEvent e) { if (e.getEntity() instanceof ServerPlayer p) avisa(p, de(p)); }
    @SubscribeEvent public static void alSalir(PlayerEvent.PlayerLoggedOutEvent e) { if (e.getEntity() instanceof ServerPlayer p) { M m = DE.remove(p.getUUID()); if (m != null) guarda(p, m); } }
}
