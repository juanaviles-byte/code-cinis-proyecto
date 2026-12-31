package com.codecinis.monstruos;

import com.codecinis.CodeCinis;
import com.codecinis.core.monstruos.*;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.*;
import net.minecraft.tags.*;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.*;
import net.minecraft.world.entity.monster.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.*;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.Tags;
import net.minecraftforge.event.*;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.event.entity.player.*;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;

/**
 * Los monstruos comunes del juego, con la forma de lo que son. Aquí se decide qué historia le tocó a cada uno, qué le pasó y qué
 * está haciendo; dibujarlo es cosa de cada cliente. No cambia su vida, su daño, su botín, su camino ni sus ataques: ninguna línea
 * de aquí le da una orden. Solo mira a los del juego; los de otros mods quedan como son. La fama va aparte, en {@link Fama}.
 */
@Mod.EventBusSubscriber(modid = CodeCinis.ID)
public final class Monstruos {
    /** Apagado, todos se ven y se portan como siempre. Lo guardado queda, y vuelve al encenderlo. De fábrica va apagado: lo decide el interruptor, al abrir el juego. */
    public static final boolean ENCENDIDO = com.codecinis.golem.Interruptor.MONSTRUOS.vale();
    static final String GUARDA = "codecinis_monstruo";
    /** Cada cuánto mira alrededor uno que está cerca de un jugador, y hasta dónde es cerca. */
    public static final int CADA = 60, CERCA = 24;
    /** Cuántos miran, como mucho, en un mismo ciclo. */
    private static final int POR_CICLO = 2;

    public static final Map<EntityType<?>, String> SERES = Map.ofEntries(Map.entry(EntityType.ZOMBIE, "zombi"), Map.entry(EntityType.SKELETON, "esqueleto"), Map.entry(EntityType.SPIDER, "arana"), Map.entry(EntityType.CREEPER, "creeper"),
            Map.entry(EntityType.ENDERMAN, "enderman"), Map.entry(EntityType.WITCH, "bruja"), Map.entry(EntityType.SLIME, "slime"), Map.entry(EntityType.DROWNED, "ahogado"), Map.entry(EntityType.HUSK, "desierto"), Map.entry(EntityType.STRAY, "hielo"),
            Map.entry(EntityType.CAVE_SPIDER, "cueva"), Map.entry(EntityType.PHANTOM, "fantasma"));

    /** Lo que se sabe de uno mientras alguien lo ve. Nada de esto se guarda, salvo su estado. */
    static final class Vivo {
        final Mob m; final String ser; Estado e; Quien q; Quien.Mana otra; boolean fama; long mandado; int mira, verbo = -1, cosa = -1, pego = -100, avisaDesde = -100, mojadas; Cosa urge; Vec3 donde; LivingEntity presa;
        /** El último jugador con quien se pegó, y cuándo. */
        UUID rival; int rivalCuando;
        Vivo(Mob m, String ser, Estado e) { this.m = m; this.ser = ser; pon(e); }
        void pon(Estado e) { this.e = e; q = Quien.de(ser, e.historia); }
    }
    private static final List<Vivo> VIVOS = new ArrayList<>();
    private static final Map<Integer, Vivo> POR_ID = new HashMap<>();
    /** Lo último que se vio hacer, en todo el servidor: así nadie ve dos veces seguidas lo mismo. */
    private static final Elige.Visto VISTO = new Elige.Visto();
    /** Los últimos cuerpos que nacieron, por su forma: no se repiten entre ellos. */
    private static final ArrayDeque<Long> CUERPOS = new ArrayDeque<>();
    static final Random AZAR = new Random();
    private static final Mirada MIRADA = new Mirada();
    /** Para medir: nanosegundos gastados, miradas y gestos. */
    public static long nanos, miradas, gestos;

    private Monstruos() { }

    @Mod.EventBusSubscriber(modid = CodeCinis.ID, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class AlArmar { @SubscribeEvent public static void listo(FMLCommonSetupEvent e) { e.enqueueWork(RedMonstruos::registra); } }

    /** Su nombre aquí, o nulo si no es uno de los doce del juego. */
    public static String ser(Entity e) { return e instanceof Mob ? SERES.get(e.getType()) : null; }
    public static Estado de(Entity e) { return e.getPersistentData().contains(GUARDA, Tag.TAG_LONG) ? Estado.abre(e.getPersistentData().getLong(GUARDA)) : null; }

    // ---- nacer ----
    /** Su lugar: 0 bosque y campo, 1 agua y pantano, 2 frío y altura, 3 seco, 4 cueva honda, 5 bosques oscuros. Solo inclina la suerte y le deja el tono. */
    public static int lugar(ServerLevel m, BlockPos p) {
        Holder<Biome> b = m.getBiome(p); String id = b.unwrapKey().map(k -> k.location().toString()).orElse("");
        if (p.getY() < 45 && m.getBrightness(LightLayer.SKY, p) == 0 || id.equals("minecraft:deep_dark")) return 4;
        if (id.startsWith("nyctophobia:") || id.equals("minecraft:dark_forest") || b.is(Tags.Biomes.IS_SPOOKY)) return 5;
        if (b.value().coldEnoughToSnow(p) || b.is(Tags.Biomes.IS_SNOWY) || b.is(Tags.Biomes.IS_PEAK) || p.getY() > 130) return 2;
        if (b.is(Tags.Biomes.IS_SWAMP) || b.is(BiomeTags.IS_RIVER) || b.is(BiomeTags.IS_OCEAN) || b.is(BiomeTags.IS_BEACH)) return 1;
        return b.is(Tags.Biomes.IS_DRY_OVERWORLD) || b.is(Tags.Biomes.IS_SANDY) || b.is(BiomeTags.IS_SAVANNA) || b.is(BiomeTags.IS_BADLANDS) ? 3 : 0;
    }

    private static Estado nace(ServerLevel m, Mob e, String ser) {
        Estado s = new Estado(); s.lugar = lugar(m, e.blockPosition()); boolean aldea = s.lugar != 4 && m.isCloseToVillage(e.blockPosition(), 3);
        for (int i = 0; i < 12; i++) { Quien q = Quien.sale(ser, s.lugar, aldea, AZAR.nextDouble()); if (q == null) return null; s.historia = q.historia; s.semilla = AZAR.nextInt(1 << 16); long c = q.cuerpo(s.semilla, 0); if (!CUERPOS.contains(c)) { CUERPOS.add(c); break; } }
        if (CUERPOS.size() > 64) CUERPOS.poll(); return s;
    }
    static void guarda(Mob e, Estado s) { e.getPersistentData().putLong(GUARDA, s.guarda()); }

    /** Se decide cuando alguien lo empieza a ver: ahí su mundo ya está cargado. */
    @SubscribeEvent public static void alVerlo(PlayerEvent.StartTracking e) {
        if (!ENCENDIDO || !(e.getEntity() instanceof ServerPlayer p)) return; String ser = ser(e.getTarget()); if (ser == null || !(e.getTarget().level() instanceof ServerLevel m) || !m.dimensionType().natural()) return;
        Vivo v = vivo(m, (Mob) e.getTarget(), ser, p); if (v != null) RedMonstruos.a(p, v.m, v.e.junta(), v.fama);
    }
    static Vivo vivo(ServerLevel m, Mob e, String ser, ServerPlayer quienLoVe) {
        Vivo v = POR_ID.get(e.getId()); if (v != null && v.m == e) return v; Estado s = de(e); boolean nuevo = s == null;
        if (nuevo) { if (!m.hasChunkAt(e.blockPosition())) return null; s = nace(m, e, ser); if (s == null) return null; } else if (Quien.de(ser, s.historia) == null) { e.getPersistentData().remove(GUARDA); return null; }
        v = new Vivo(e, ser, s); Fama.alAparecer(m, v, nuevo, quienLoVe); guarda(e, v.e);
        v.mandado = v.e.junta(); v.mira = m.getServer().getTickCount() + 20 + AZAR.nextInt(CADA); VIVOS.add(v); POR_ID.put(e.getId(), v); return v;
    }
    static Vivo busca(Entity e) { Vivo v = POR_ID.get(e.getId()); return v != null && v.m == e ? v : null; }
    /** Cómo está ahora mismo uno que alguien ve, con su gesto; nulo si nadie lo ve. Para revisar. */
    public static Estado viendo(Entity e) { Vivo v = busca(e); return v == null ? null : v.e; }
    public static long mensajes() { return RedMonstruos.mandados; }

    // ---- vivir ----
    @SubscribeEvent public static void alPasar(TickEvent.ServerTickEvent t) {
        if (t.phase != TickEvent.Phase.END) return; int hoy = t.getServer().getTickCount(), van = 0; if (!BROTES.isEmpty()) brota(hoy); if (VIVOS.isEmpty()) return; long desde = System.nanoTime();
        for (int i = VIVOS.size() - 1; i >= 0; i--) {
            Vivo v = VIVOS.get(i);
            if (v.m.isRemoved()) { VIVOS.set(i, VIVOS.get(VIVOS.size() - 1)); VIVOS.remove(VIVOS.size() - 1); POR_ID.remove(v.m.getId(), v); continue; }
            if ((hoy + v.m.getId() & 3) == 0) avisa(v, hoy);
            if (hoy >= v.mira && van < POR_CICLO) { van++; v.mira = hoy + CADA; mira(v); }
            long como = v.e.junta(); if (como != v.mandado) { v.mandado = como; RedMonstruos.aTodos(v.m, como, v.fama); }
        }
        nanos += System.nanoTime() - desde;
    }

    private static void mira(Vivo v) {
        ServerLevel m = (ServerLevel) v.m.level(); if (!v.m.isAlive() || m.getNearestPlayer(v.m, CERCA) == null) { v.urge = null; return; }
        miradas++; Estado e = v.e; MIRADA.mira(m, v.m); if (v.urge != null) { MIRADA.suma(v.urge, v.donde == null ? v.m.getEyePosition() : v.donde); v.urge = null; v.donde = null; }
        e.mojado = v.m.isInWaterOrRain(); v.mojadas = e.mojado ? v.mojadas + 1 : 0; if (v.mojadas == 3 && e.recuerdo == 0 && !v.ser.equals("ahogado")) recuerda(v, Recuerdo.AGUA);
        LivingEntity presa = v.m.getTarget(); if (v.presa != null && presa == null && v.presa.isAlive()) recuerda(v, Recuerdo.SE_LE_ESCAPO); v.presa = presa;
        if (e.avisa) return;
        Elige.Sale s = Elige.elige(v.q, MIRADA.hay, e.recuerdo, v.verbo, v.cosa, VISTO, presa != null, v.otra, AZAR); if (s == null) return;
        gestos++; e.verbo = v.verbo = s.verbo(); e.cosa = v.cosa = s.cosa(); e.mana = s.mana(); e.cierre = s.cierre(); e.rumbo = MIRADA.rumbo(s.cosa(), v.m); e.altura = MIRADA.altura(s.cosa(), v.m); e.turno = e.turno + 1 & 7;
    }

    /** Avisa que va a pegar, mirando lo que el juego ya decidió. No atrasa ni apura nada. */
    private static void avisa(Vivo v, int hoy) {
        LivingEntity p = v.m.getTarget(); boolean a = false; int falta = hoy - v.pego;
        if (p != null && p.isAlive() && v.m.isAlive()) {
            double d = v.m.distanceToSqr(p);
            a = switch (v.ser) {
                case "zombi", "desierto" -> d < 12 && falta >= 8;
                case "ahogado" -> v.m.isUsingItem() || d < 12 && falta >= 8;
                case "esqueleto", "hielo" -> v.m.isUsingItem();
                case "arana", "cueva" -> d < 26 && d > 2 && v.m.onGround();
                case "creeper" -> ((Creeper) v.m).getSwellDir() > 0;
                case "enderman" -> d < 16 && falta >= 8 || hoy - v.avisaDesde < 24;
                case "bruja" -> d < 144 && falta >= 38 && falta < 100;
                case "slime" -> d < 20 && v.m.onGround();
                case "fantasma" -> d < 330 && v.m.getDeltaMovement().y < -.12;
                default -> false;
            };
        }
        v.e.avisa = a;
    }
    @SubscribeEvent public static void alApuntar(LivingChangeTargetEvent e) { if (e.getNewTarget() == null || e.getEntity().level().isClientSide()) return; Vivo v = busca(e.getEntity()); if (v == null || v.presa == e.getNewTarget()) return; v.presa = e.getNewTarget(); v.avisaDesde = v.m.getServer().getTickCount(); if (v.ser.equals("bruja")) v.pego = v.avisaDesde; }
    /** La bruja tira cada tres segundos: el frasco que sale marca cuándo viene el siguiente. */
    @SubscribeEvent public static void alLlegar(EntityJoinLevelEvent e) {
        if (!ENCENDIDO || e.getLevel().isClientSide() || VIVOS.isEmpty()) return;
        if (e.getEntity() instanceof ThrownPotion f && f.getOwner() instanceof Witch w) { Vivo v = busca(w); if (v != null) v.pego = w.getServer().getTickCount(); }
        else if (e.getEntity() instanceof LightningBolt r) urge((ServerLevel) e.getLevel(), r.position(), 48, Cosa.TRUENO, 20, null, Recuerdo.TRUENO, 14);
    }

    // ---- lo que le pasa ----
    static void recuerda(Vivo v, Recuerdo r) { if (v.e.recuerdo == r.ordinal()) return; v.e.recuerdo = r.ordinal(); guarda(v.m, v.e); }

    /** Pasó algo que se nota al tiro: los que están cerca miran pronto, cada uno a su tiempo. */
    private static void urge(ServerLevel m, Vec3 p, double radio, Cosa c, int espera, Entity menos, Recuerdo r, double dejaHuella) {
        int hoy = m.getServer().getTickCount();
        for (Vivo v : VIVOS) { if (v.m.level() != m || v.m == menos) continue; double d = v.m.position().distanceToSqr(p); if (d > radio * radio) continue; v.urge = c; v.donde = p; v.mira = Math.min(v.mira, hoy + 3 + AZAR.nextInt(espera)); if (r != null && d < dejaHuella * dejaHuella) recuerda(v, r); }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST) public static void alRecibir(LivingDamageEvent e) {
        if (!ENCENDIDO || e.getEntity().level().isClientSide() || e.getAmount() <= 0) return;
        if (e.getSource().getEntity() instanceof Mob a) { Vivo v = busca(a); if (v != null) { v.pego = a.getServer().getTickCount(); if (e.getEntity() instanceof ServerPlayer p) { v.rival = p.getUUID(); v.rivalCuando = v.pego; } } }
        Vivo v = busca(e.getEntity()); if (v == null) return; DamageSource f = e.getSource(); Estado s = v.e;
        if (f.is(DamageTypeTags.IS_FIRE)) { if (!s.quemado) { s.quemado = true; recuerda(v, Recuerdo.FUEGO); guarda(v.m, s); } return; }
        if (f.is(DamageTypeTags.IS_FALL)) { recuerda(v, Recuerdo.CAIDA); golpea(v, 0, -1, 0); return; }
        Vec3 p = f.getSourcePosition(); if (p == null) return;
        // de dónde vino, visto desde su cuerpo: X a su izquierda, Z a su espalda
        double dx = p.x - v.m.getX(), dz = p.z - v.m.getZ(); float g = v.m.yBodyRot * (float) (Math.PI / 180), se = (float) Math.sin(g), co = (float) Math.cos(g); double largo = Math.max(.1, Math.sqrt(dx * dx + dz * dz));
        float izq = (float) ((dx * co + dz * se) / largo), atras = (float) ((dx * se - dz * co) / largo); boolean lejos = f.getDirectEntity() instanceof Projectile; float alto = lejos ? (float) ((f.getDirectEntity().getY() - v.m.getY()) / v.m.getBbHeight() * 2 - 1) : (float) Math.max(-.3, Math.min(.8, p.y + 1.2 - v.m.getY() - v.m.getBbHeight() * .5));
        golpea(v, izq, alto, atras);
        Entity quien = f.getEntity(); if (quien instanceof ServerPlayer q) { v.rival = q.getUUID(); v.rivalCuando = q.server.getTickCount(); }
        recuerda(v, lejos ? Recuerdo.FLECHA : quien instanceof Animal || quien instanceof AbstractGolem ? Recuerdo.ANIMAL : atras > .7F ? Recuerdo.GOLPE_ATRAS : izq > .5F ? Recuerdo.GOLPE_IZQUIERDA : izq < -.5F ? Recuerdo.GOLPE_DERECHA : s.recuerdo == 0 ? Recuerdo.GOLPE_ATRAS : Recuerdo.de(s.recuerdo));
        v.urge = Cosa.GOLPE; v.donde = p; v.mira = Math.min(v.mira, v.m.getServer().getTickCount() + 14 + AZAR.nextInt(20));
    }
    /** El golpe gasta el cuerpo de ese lado; el que sigue lo gasta más, o bota lo que se puede perder. */
    private static void golpea(Vivo v, float x, float y, float z) {
        int i = v.q.zonaHacia(v.e.semilla, v.e.perdidas(), x, y, z); if (i < 0) return; v.e.zonas[i]++; guarda(v.m, v.e);
    }
    @SubscribeEvent public static void alCaer(LivingDeathEvent e) { if (!ENCENDIDO || !(e.getEntity().level() instanceof ServerLevel m) || busca(e.getEntity()) == null) return; urge(m, e.getEntity().position(), 12, Cosa.CAIDO, 25, e.getEntity(), Recuerdo.CAYO_OTRO, 9); }

    // ---- donde reventó una vaina queda verde un rato: solo se ve, el mundo no cambia ----
    private record Brote(ServerLevel m, List<BlockPos> donde, int desde, int hasta) { }
    private static final List<Brote> BROTES = new ArrayList<>();
    @SubscribeEvent public static void alReventar(net.minecraftforge.event.level.ExplosionEvent.Detonate e) {
        if (!ENCENDIDO || !(e.getLevel() instanceof ServerLevel m) || !(e.getExplosion().getDirectSourceEntity() instanceof Creeper c) || busca(c) == null || BROTES.size() > 7) return;
        int hoy = m.getServer().getTickCount(); BROTES.add(new Brote(m, new ArrayList<>(List.of(c.blockPosition())), hoy + 10, hoy + 600));
    }
    private static void brota(int hoy) {
        for (int i = BROTES.size() - 1; i >= 0; i--) {
            Brote b = BROTES.get(i);
            if (hoy == b.desde) { BlockPos c = b.donde.remove(0); // lo que quedó en pie, después del reventón
                for (int k = 0; k < 24 && b.donde.size() < 10; k++) { BlockPos q = c.offset(AZAR.nextInt(9) - 4, 3, AZAR.nextInt(9) - 4); if (!b.m.hasChunkAt(q)) continue; for (int y = 0; y < 8 && b.m.getBlockState(q.below()).isAir(); y++) q = q.below();
                    if (b.m.getBlockState(q).isAir() && b.m.getBlockState(q.below()).isSolidRender(b.m, q.below()) && !b.donde.contains(q)) { b.donde.add(q); muestra(b.m, q, (k % 3 == 0 ? Blocks.FERN : Blocks.GRASS).defaultBlockState()); } } }
            else if (hoy >= b.hasta) { for (BlockPos q : b.donde) muestra(b.m, q, b.m.getBlockState(q)); BROTES.remove(i); }
        }
    }
    private static void muestra(ServerLevel m, BlockPos p, BlockState s) { var paquete = new net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket(p, s); for (ServerPlayer j : m.players()) if (j.distanceToSqr(Vec3.atCenterOf(p)) < 64 * 64) j.connection.send(paquete); }

    @SubscribeEvent public static void alSonar(VanillaGameEvent e) {
        GameEvent g = e.getVanillaEvent(); if (!ENCENDIDO || VIVOS.isEmpty() || !(e.getLevel() instanceof ServerLevel m)) return;
        if (g == GameEvent.EXPLODE) urge(m, e.getEventPosition(), 24, Cosa.RUIDO, 12, null, null, 0);
        else if (g == GameEvent.INSTRUMENT_PLAY || g == GameEvent.NOTE_BLOCK_PLAY) urge(m, e.getEventPosition(), 16, Cosa.RUIDO, 20, null, null, 0);
        else if (e.getCause() instanceof Player) {
            if (g == GameEvent.BLOCK_DESTROY || g == GameEvent.CONTAINER_OPEN || g == GameEvent.BLOCK_OPEN) urge(m, e.getEventPosition(), 10, Cosa.RUIDO, 20, null, null, 0);
            else if (g == GameEvent.BLOCK_CLOSE) { Vec3 p = e.getEventPosition(); for (Vivo v : VIVOS) if (v.presa != null && v.m.level() == m && v.m.position().distanceToSqr(p) < 30) recuerda(v, Recuerdo.PUERTA); }
            else if (g == GameEvent.BLOCK_PLACE) { BlockState b = m.getBlockState(BlockPos.containing(e.getEventPosition())); if (b.getLightEmission() >= 10) urge(m, e.getEventPosition(), 12, Cosa.LUZ, 20, null, Recuerdo.LUZ, 6); }
            else if (g == GameEvent.BLOCK_CHANGE && m.getBlockState(BlockPos.containing(e.getEventPosition())).getBlock() instanceof BellBlock) urge(m, e.getEventPosition(), 32, Cosa.CAMPANA, 16, null, Recuerdo.CAMPANA, 32);
        }
    }
    @SubscribeEvent public static void alRecoger(PlayerEvent.ItemPickupEvent e) { if (ENCENDIDO && !e.getEntity().level().isClientSide()) for (Vivo v : VIVOS) if (v.cosa == Cosa.COSA.ordinal() && v.m.level() == e.getEntity().level() && v.m.distanceToSqr(e.getEntity()) < 64) recuerda(v, Recuerdo.COSA); }

    @SubscribeEvent public static void alCerrar(ServerStoppedEvent e) { VIVOS.clear(); POR_ID.clear(); CUERPOS.clear(); BROTES.clear(); }
}
