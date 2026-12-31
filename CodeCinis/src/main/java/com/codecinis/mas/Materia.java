package com.codecinis.mas;

import java.util.*;
import java.util.function.BiConsumer;
import net.minecraft.core.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.tags.*;
import net.minecraft.util.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.*;
import net.minecraftforge.event.*;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.level.*;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * Materia viva. Cada bloque solo conoce a sus seis vecinos: con eso cae, resbala, sube, se pega y reacciona. Nadie ordena una
 * cadena; sale de que cada uno haga lo suyo. Para que no pese: hay un tope de miradas por turno para todo el mundo, solo se mueve
 * cerca de un jugador, y lo que mira tres veces sin cambiar se duerme hasta que un vecino lo despierte.
 */
public final class Materia extends Block {
    public enum Tipo { CENIZA, BRASA, VAHO, ESPORA, SAVIA, BARRO, RESCOLDO, COSTRA, AMBAR }
    public static final IntegerProperty CAPAS = BlockStateProperties.LAYERS, QUIETA = IntegerProperty.create("quieta", 0, 3);
    /** Miradas por turno de cuatro ticks, para todo el mundo. */
    static final int TOPE = 96, TURNO = 4, CERCA = 48;
    private static final VoxelShape[] FORMA = new VoxelShape[9];
    static { for (int i = 1; i <= 8; i++) FORMA[i] = Block.box(0, 0, 0, 16, i * 2, 16); }
    private static long turno; private static int usadas; public static int miradas;
    /** Los pixeles que suelta en la pantalla. Lo pone el juego de quien mira. */
    public static BiConsumer<Tipo, BlockPos> aire = (t, b) -> { };
    public final Tipo tipo;

    Materia(Tipo t, Properties p) { super(p); tipo = t; registerDefaultState(stateDefinition.any().setValue(CAPAS, t == Tipo.CENIZA || t == Tipo.ESPORA ? 4 : 8).setValue(QUIETA, 0)); }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(CAPAS, QUIETA); }

    private boolean polvo() { return tipo == Tipo.CENIZA || tipo == Tipo.ESPORA; }
    private boolean cae() { return switch (tipo) { case CENIZA, BRASA, ESPORA, SAVIA, BARRO -> true; default -> false; }; }
    private boolean blando() { return tipo == Tipo.VAHO || tipo == Tipo.ESPORA || tipo == Tipo.SAVIA; }
    static Materia de(Tipo t) { return (Materia) Registro.MATERIA.get(t.ordinal()).get(); }
    static BlockState hay(Tipo t, int capas) { return de(t).defaultBlockState().setValue(CAPAS, Mth.clamp(capas, 1, 8)); }
    static boolean es(BlockState s, Tipo t) { return s.getBlock() instanceof Materia m && m.tipo == t; }

    @Override public VoxelShape getShape(BlockState s, BlockGetter l, BlockPos b, CollisionContext c) { return FORMA[polvo() ? s.getValue(CAPAS) : 8]; }
    @Override public VoxelShape getCollisionShape(BlockState s, BlockGetter l, BlockPos b, CollisionContext c) { return blando() ? Shapes.empty() : FORMA[polvo() ? Math.max(1, s.getValue(CAPAS) - 1) : tipo == Tipo.BARRO ? 7 : 8]; }
    @Override public boolean isPathfindable(BlockState s, BlockGetter l, BlockPos b, PathComputationType t) { return blando(); }
    @Override public boolean canBeReplaced(BlockState s, BlockPlaceContext c) { return tipo == Tipo.VAHO || polvo() && s.getValue(CAPAS) < 3 && !c.getItemInHand().is(asItem()); }

    // ------------------------------------------------------------------ despertar y dormir

    @Override public void onPlace(BlockState s, Level l, BlockPos b, BlockState antes, boolean m) { if (!antes.is(this)) l.scheduleTick(b, this, TURNO + l.random.nextInt(TURNO)); }
    @Override public BlockState updateShape(BlockState s, Direction d, BlockState v, LevelAccessor l, BlockPos b, BlockPos vb) { if (!(v.is(this) && v.getValue(QUIETA) > 0)) l.scheduleTick(b, this, TURNO); return s.getValue(QUIETA) == 0 ? s : s.setValue(QUIETA, 0); }
    @Override public boolean isRandomlyTicking(BlockState s) { return tipo == Tipo.BRASA || tipo == Tipo.ESPORA || tipo == Tipo.RESCOLDO; }
    @Override public void randomTick(BlockState s, ServerLevel l, BlockPos b, RandomSource r) {
        if (tipo == Tipo.BRASA && r.nextInt(3) == 0) cambia(l, b, hay(Tipo.CENIZA, 5), SoundEvents.FIRE_EXTINGUISH, .3F);
        else if (tipo == Tipo.ESPORA && r.nextInt(6) == 0) l.removeBlock(b, false);
        else if (tipo == Tipo.RESCOLDO && r.nextInt(12) == 0) cambia(l, b, hay(Tipo.CENIZA, 7), null, 0);
    }

    /** Si queda cupo en este turno. */
    private static boolean cupo(ServerLevel l) { long t = l.getGameTime() / TURNO; if (t != turno) { turno = t; usadas = 0; } if (usadas >= TOPE) return false; usadas++; miradas++; return true; }

    @Override public void tick(BlockState s, ServerLevel l, BlockPos b, RandomSource r) {
        if (l.getNearestPlayer(b.getX(), b.getY(), b.getZ(), CERCA, false) == null) return;
        if (!cupo(l)) { l.scheduleTick(b, this, TURNO * 2 + r.nextInt(TURNO)); return; }
        if (reacciona(s, l, b, r) || mueve(s, l, b, r)) return;
        if (tipo == Tipo.VAHO) { if (r.nextInt(14) == 0) { l.removeBlock(b, false); return; } l.scheduleTick(b, this, TURNO * 2); return; }
        int q = s.getValue(QUIETA); if (q < 3) { l.setBlock(b, s.setValue(QUIETA, q + 1), 2 | 16); l.scheduleTick(b, this, TURNO * (3 + q * 4)); }
    }

    // ------------------------------------------------------------------ moverse

    private boolean mueve(BlockState s, ServerLevel l, BlockPos b, RandomSource r) {
        if (tipo == Tipo.VAHO) { if (pasa(s, l, b, b.above())) return true; Direction d = Direction.Plane.HORIZONTAL.getRandomDirection(r); return pasa(s, l, b, b.relative(d).above()) || r.nextBoolean() && pasa(s, l, b, b.relative(d)); }
        if (!cae()) return false;
        // La espora flota: baja despacio, se corre y se pega a lo que toca de lado.
        if (tipo == Tipo.ESPORA) { if (r.nextInt(3) == 0) { Direction d = Direction.Plane.HORIZONTAL.getRandomDirection(r); if (l.getBlockState(b.below()).isAir() && pasa(s, l, b, b.relative(d))) return true; } }
        if (tipo == Tipo.SAVIA && r.nextInt(3) != 0 && libre(l, b.below())) { l.scheduleTick(b, this, TURNO * 2); return true; }
        if (junta(s, l, b, b.below()) || pasa(s, l, b, b.below())) return true;
        if (tipo == Tipo.BARRO && r.nextInt(5) < 3) return false;
        Direction d = Direction.Plane.HORIZONTAL.getRandomDirection(r);
        for (int i = 0; i < 2; i++, d = d.getOpposite()) { BlockPos q = b.relative(d); if (!libre(l, q) && !es(l.getBlockState(q), tipo)) continue; if (junta(s, l, b, q.below()) || pasa(s, l, b, q.below())) return true; }
        // El polvo muy alto se derrama a los lados.
        if (tipo == Tipo.CENIZA && s.getValue(CAPAS) > 5) { BlockPos q = b.relative(d); if (libre(l, q) && l.getBlockState(q.below()).isFaceSturdy(l, q.below(), Direction.UP)) { int k = s.getValue(CAPAS); l.setBlock(b, s.setValue(CAPAS, k - 2).setValue(QUIETA, 0), 3); l.setBlock(q, hay(tipo, 2), 3); l.scheduleTick(b, this, TURNO); return true; } }
        if (tipo == Tipo.SAVIA && r.nextInt(4) == 0) return pasa(s, l, b, b.relative(d));
        return false;
    }
    private static boolean libre(Level l, BlockPos b) { BlockState s = l.getBlockState(b); return l.isInWorldBounds(b) && (s.isAir() || es(s, Tipo.VAHO) || s.canBeReplaced() && s.getFluidState().isEmpty() && !(s.getBlock() instanceof Materia) && !(s.getBlock() instanceof BaseFireBlock)); }
    private boolean pasa(BlockState s, ServerLevel l, BlockPos de, BlockPos a) { if (!com.codecinis.mas.Cargado.esta(l, a) || !libre(l, a) || tipo == Tipo.VAHO && es(l.getBlockState(a), Tipo.VAHO)) return false; l.removeBlock(de, false); l.setBlock(a, s.setValue(QUIETA, 0), 3); l.scheduleTick(a, this, tipo == Tipo.ESPORA ? TURNO * 3 : TURNO); return true; }
    /** Las capas de polvo se suman a las de abajo. */
    private boolean junta(BlockState s, ServerLevel l, BlockPos de, BlockPos a) {
        BlockState q = l.getBlockState(a); if (!polvo() || !es(q, tipo) || q.getValue(CAPAS) == 8) return false;
        int k = s.getValue(CAPAS), c = Math.min(8 - q.getValue(CAPAS), k); l.setBlock(a, q.setValue(CAPAS, q.getValue(CAPAS) + c).setValue(QUIETA, 0), 3); l.scheduleTick(a, this, TURNO);
        if (c == k) l.removeBlock(de, false); else { l.setBlock(de, s.setValue(CAPAS, k - c).setValue(QUIETA, 0), 3); l.scheduleTick(de, this, TURNO); } return true;
    }

    // ------------------------------------------------------------------ reaccionar

    private boolean reacciona(BlockState s, ServerLevel l, BlockPos b, RandomSource r) {
        int o = r.nextInt(6);
        for (int i = 0; i < 6; i++) { Direction d = Direction.from3DDataValue((i + o) % 6); BlockPos v = b.relative(d); if (com.codecinis.mas.Cargado.esta(l, v) && choca(s, l, b, v, l.getBlockState(v), r)) return true; }
        return false;
    }
    private boolean choca(BlockState s, ServerLevel l, BlockPos b, BlockPos v, BlockState q, RandomSource r) {
        boolean agua = q.getFluidState().is(FluidTags.WATER), fuego = q.getBlock() instanceof BaseFireBlock || q.getFluidState().is(FluidTags.LAVA) || q.getBlock() instanceof CampfireBlock && q.getValue(CampfireBlock.LIT);
        switch (tipo) {
            case CENIZA -> {
                if (agua && r.nextInt(3) == 0) { cambia(l, b, hay(Tipo.BARRO, 8), SoundEvents.MUD_PLACE, .7F); return true; }
                if (es(q, Tipo.BRASA) && v.getY() <= b.getY() && r.nextInt(8) == 0) { cambia(l, v, hay(Tipo.RESCOLDO, 8), SoundEvents.FIRE_EXTINGUISH, .4F); return true; }
                if (es(q, Tipo.SAVIA) && r.nextInt(4) == 0) { l.removeBlock(v, false); cambia(l, b, hay(Tipo.COSTRA, 8), SoundEvents.DEEPSLATE_PLACE, .8F); return true; }
            }
            case BRASA -> {
                if (agua || q.is(BlockTags.SNOW) || q.is(BlockTags.ICE) && r.nextInt(4) == 0) { if (!agua) l.removeBlock(v, false); cambia(l, b, hay(Tipo.VAHO, 8), SoundEvents.FIRE_EXTINGUISH, .7F); return true; }
                if (es(q, Tipo.SAVIA) && r.nextInt(3) == 0) { l.setBlock(v, Blocks.FIRE.defaultBlockState(), 3); l.playSound(null, v, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, .5F, 1.2F); return true; }
                if (es(q, Tipo.ESPORA)) { destella(l, v); return true; }
                if (es(q, Tipo.BARRO) && r.nextInt(4) == 0) { cambia(l, v, hay(Tipo.COSTRA, 8), SoundEvents.DEEPSLATE_PLACE, .8F); return true; }
                if (q.isFlammable(l, v, Direction.UP) && r.nextInt(10) == 0) { prende(l, b.above()); return false; }
            }
            case RESCOLDO -> { if (agua) { cambia(l, b, hay(Tipo.VAHO, 8), SoundEvents.FIRE_EXTINGUISH, .7F); return true; } if (v.getY() > b.getY() && q.isFlammable(l, v, Direction.DOWN) && r.nextInt(8) == 0) prende(l, v.above()); }
            case VAHO -> {
                if (q.is(BlockTags.ICE) && r.nextInt(3) == 0) { cambia(l, b, Blocks.WATER.defaultBlockState().setValue(LiquidBlock.LEVEL, 7), SoundEvents.POINTED_DRIPSTONE_DRIP_WATER, 1); return true; }
                if (es(q, Tipo.CENIZA) && r.nextInt(8) == 0) { l.removeBlock(b, false); cambia(l, v, hay(Tipo.BARRO, 8), SoundEvents.MUD_PLACE, .6F); return true; }
                if (es(q, Tipo.ESPORA) && libre(l, v.above())) { l.removeBlock(v, false); l.setBlock(v.above(), q, 3); return false; }
            }
            case ESPORA -> {
                if (fuego) { destella(l, b); return true; }
                // La savia se gasta: donde habia savia queda espora. Asi nunca crece sin parar.
                if (es(q, Tipo.SAVIA) && r.nextInt(5) == 0) { cambia(l, v, hay(Tipo.ESPORA, 4), SoundEvents.FUNGUS_PLACE, .8F); return true; }
                if (es(q, Tipo.CENIZA) && v.getY() < b.getY() && r.nextInt(12) == 0) { l.removeBlock(b, false); cambia(l, v, Blocks.MOSS_CARPET.defaultBlockState(), SoundEvents.MOSS_CARPET_PLACE, .7F); return true; }
                if (v.getY() < b.getY() && (es(q, Tipo.BARRO) || q.is(BlockTags.DIRT) || q.is(BlockTags.LOGS)) && r.nextInt(10) == 0 && Blocks.BROWN_MUSHROOM.defaultBlockState().canSurvive(l, b)) { cambia(l, b, (r.nextBoolean() ? Blocks.BROWN_MUSHROOM : Blocks.RED_MUSHROOM).defaultBlockState(), SoundEvents.FUNGUS_PLACE, .8F); return true; }
            }
            case SAVIA -> { if (agua && r.nextInt(4) == 0) { cambia(l, b, hay(Tipo.AMBAR, 8), SoundEvents.AMETHYST_BLOCK_PLACE, .8F); return true; } if (fuego && r.nextInt(3) == 0) { l.setBlock(b, Blocks.FIRE.defaultBlockState(), 3); return true; } }
            case BARRO -> { if (fuego && r.nextInt(4) == 0) { cambia(l, b, hay(Tipo.COSTRA, 8), SoundEvents.DEEPSLATE_PLACE, .8F); return true; } }
            default -> { }
        }
        return false;
    }
    private static void cambia(ServerLevel l, BlockPos b, BlockState s, SoundEvent e, float v) { l.levelEvent(2001, b, Block.getId(l.getBlockState(b))); l.setBlock(b, s, 3); if (e != null) l.playSound(null, b, e, SoundSource.BLOCKS, v, .9F + l.random.nextFloat() * .3F); }
    /** Solo donde no se pierde nada: ni casas, ni cofres, ni camas. */
    private static void prende(ServerLevel l, BlockPos b) {
        if (!l.getGameRules().getBoolean(GameRules.RULE_DOFIRETICK) || !l.getBlockState(b).isAir() || cuidado(l, b)) return; l.setBlock(b, BaseFireBlock.getState(l, b), 3);
    }
    static boolean cuidado(ServerLevel l, BlockPos b) { if (l.isVillage(b)) return true; for (BlockPos q : BlockPos.betweenClosed(b.offset(-5, -3, -5), b.offset(5, 3, 5))) { BlockState s = l.getBlockState(q); if (s.getBlock() instanceof BedBlock || s.hasBlockEntity() && l.getBlockEntity(q) instanceof net.minecraft.world.Container) return true; } return false; }
    /** Revienta y empuja. No rompe nada; levanta la ceniza de alrededor. */
    static void destella(ServerLevel l, BlockPos b) {
        l.removeBlock(b, false); l.explode(null, b.getX() + .5, b.getY() + .5, b.getZ() + .5, 1.4F, Level.ExplosionInteraction.NONE); com.codecinis.terreno.Impacto.golpea(l, Vec3.atBottomCenterOf(b), 3, null, 0xFF5A2C); l.sendParticles(ParticleTypes.FLASH, b.getX() + .5, b.getY() + .5, b.getZ() + .5, 1, 0, 0, 0, 0);
        List<BlockPos> cerca = new ArrayList<>(); for (BlockPos q : BlockPos.betweenClosed(b.offset(-2, -1, -2), b.offset(2, 2, 2))) cerca.add(q.immutable()); vuela(l, cerca, b);
    }
    private static void vuela(ServerLevel l, List<BlockPos> son, BlockPos de) {
        int n = 0; for (BlockPos q : son) { BlockState s = l.getBlockState(q); if (!es(s, Tipo.CENIZA) || n++ > 24) continue; l.removeBlock(q, false); int dx = Integer.signum(q.getX() - de.getX()) * (1 + l.random.nextInt(3)) + l.random.nextInt(3) - 1, dz = Integer.signum(q.getZ() - de.getZ()) * (1 + l.random.nextInt(3)) + l.random.nextInt(3) - 1; BlockPos a = q.offset(dx, 2 + l.random.nextInt(4), dz); if (libre(l, a)) l.setBlock(a, s.setValue(QUIETA, 0), 3); }
    }

    // ------------------------------------------------------------------ con los cuerpos

    @Override public void entityInside(BlockState s, Level l, BlockPos b, Entity e) {
        if (tipo == Tipo.SAVIA) e.makeStuckInBlock(s, new Vec3(.45, .3, .45));
        else if (tipo == Tipo.VAHO) { BlockPos q = b.below(); boolean calor = false; for (int i = 0; i < 4 && !calor; i++, q = q.below()) { BlockState d = l.getBlockState(q); calor = es(d, Tipo.BRASA) || es(d, Tipo.RESCOLDO) || d.is(BlockTags.FIRE) || d.is(BlockTags.CAMPFIRES) || d.is(Blocks.MAGMA_BLOCK) || d.is(Blocks.LAVA); } Vec3 m = e.getDeltaMovement(); if (calor && !e.isShiftKeyDown()) { e.setDeltaMovement(m.x, Math.min(.55, m.y + .12), m.z); e.resetFallDistance(); } }
    }
    @Override public void stepOn(Level l, BlockPos b, BlockState s, Entity e) {
        if (tipo == Tipo.BRASA && !e.isSteppingCarefully() && e instanceof LivingEntity) e.hurt(l.damageSources().hotFloor(), 1); if (tipo == Tipo.BARRO) e.setDeltaMovement(e.getDeltaMovement().multiply(.55, 1, .55)); super.stepOn(l, b, s, e);
    }
    @Override public void animateTick(BlockState s, Level l, BlockPos b, RandomSource r) { if (s.getValue(QUIETA) < 3 || tipo == Tipo.BRASA || r.nextInt(6) == 0) aire.accept(tipo, b); }

    @SubscribeEvent public static void alExplotar(ExplosionEvent.Detonate e) { if (e.getLevel() instanceof ServerLevel l) { List<BlockPos> son = e.getAffectedBlocks().stream().filter(q -> es(l.getBlockState(q), Tipo.CENIZA)).toList(); if (!son.isEmpty()) { e.getAffectedBlocks().removeAll(son); vuela(l, new ArrayList<>(son), BlockPos.containing(e.getExplosion().getPosition())); } } }
    /** Lo que muere ardiendo deja ceniza donde cae. */
    @SubscribeEvent public static void alMorir(LivingDeathEvent e) { if (e.getEntity().level() instanceof ServerLevel l && e.getEntity().isOnFire() && !(e.getEntity() instanceof Player)) { BlockPos b = e.getEntity().blockPosition(); if (libre(l, b) && l.getBlockState(b.below()).isFaceSturdy(l, b.below(), Direction.UP)) l.setBlock(b, hay(Tipo.CENIZA, 2), 3); } }
}
