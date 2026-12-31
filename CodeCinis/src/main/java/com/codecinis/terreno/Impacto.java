package com.codecinis.terreno;

import com.codecinis.aprende.Aprende;
import com.codecinis.core.terreno.Cuenco;
import com.codecinis.hilo.Hilo;
import com.codecinis.lugares.*;
import com.codecinis.maestro.RedDelSuelo;
import com.codecinis.mas.Cargado;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.nbt.*;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.*;
import net.minecraftforge.common.Tags;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * Lo que un golpe de magia le hace al terreno, y lo que el terreno hace despues. El hoyo sale solo en suelo del mundo: nunca en lo que
 * alguien puso, en una aldea ni cerca de una casa. No suelta nada. Si la red del micelio llega a su orilla, se cierra de a un bloque;
 * si no, la marca queda, y si algun dia la red llega, recien ahi se cierra.
 */
public final class Impacto {
    private static final int SANA = 1200, MIRA = 200, CADA = 7, CABEN = 300;
    private record Pieza(BlockPos b, BlockState era, BlockState queda) { }
    private static final class Hoyo { String en; BlockPos c; long nace, mira; boolean cierra; final List<Pieza> son = new ArrayList<>(); }
    private Impacto() { }

    /** Un golpe en ese punto. Siempre se ve su onda; el suelo cambia solo donde se puede. Devuelve cuantos bloques cambio. */
    public static int golpea(ServerLevel l, Vec3 v, int fuerza, @org.jetbrains.annotations.Nullable Entity quien, int color) {
        int f = Cuenco.fuerza(fuerza); BlockPos c = piso(l, BlockPos.containing(v.x, v.y + .1, v.z)); CompoundTag t = new CompoundTag(); Vec3 en = c == null ? v : new Vec3(v.x, c.getY() + 1, v.z);
        t.putDouble("x", en.x); t.putDouble("y", en.y); t.putDouble("z", en.z); t.putInt("f", f); t.putInt("color", color); t.putBoolean("suelo", c != null); if (c != null) t.putInt("s", Block.getId(l.getBlockState(c)));
        int n = c == null || f < Cuenco.RASPA ? 0 : abre(l, c, f, quien); t.putInt("n", n); for (ServerPlayer p : l.players()) if (p.distanceToSqr(en) < 48 * 48) Hilo.a(p, "terreno", t);
        if (n > 0) l.playSound(null, c, f >= Cuenco.HONDO ? SoundEvents.ROOTED_DIRT_BREAK : SoundEvents.GRAVEL_BREAK, SoundSource.BLOCKS, .5F + .15F * f, 1.1F - .1F * f); return n;
    }
    /** El suelo bajo ese punto, a no mas de dos bloques. */
    private static BlockPos piso(ServerLevel l, BlockPos b) { if (!Cargado.esta(l, b)) return null; for (int i = 0; i < 4; i++) { BlockPos q = b.below(i); if (!l.getFluidState(q).isEmpty()) return null; if (!libre(l.getBlockState(q))) return q; } return null; }
    private static boolean libre(BlockState s) { return s.isAir() || s.canBeReplaced() && s.getFluidState().isEmpty(); }

    private static boolean sePuede(ServerLevel l, BlockPos c, int f, Entity quien) {
        if (!Lugares.vive(l) || Aprende.es(l.getServer()) || l.isVillage(c)) return false; int r = f >= Cuenco.CRATER ? 6 : 5; if (!Ajeno.delMundo(l, c, r)) return false;
        for (int[] q : new int[][] {{r, r}, {r, -r}, {-r, r}, {-r, -r}}) if (Ajeno.puesto(l, c.offset(q[0], 0, q[1]))) return false; Entity d = quien instanceof OwnableEntity o && o.getOwner() != null ? o.getOwner() : quien; return !(d instanceof ServerPlayer p) || l.mayInteract(p, c) && p.mayBuild();
    }
    private static boolean cede(ServerLevel l, BlockPos b) {
        BlockState s = l.getBlockState(b); if (!Crecer.terreno(s) || s.is(Tags.Blocks.ORES) || s.is(Blocks.OBSIDIAN) || s.is(Blocks.MAGMA_BLOCK) || s.hasBlockEntity() || s.getDestroySpeed(l, b) < 0) return false;
        for (Direction d : Direction.values()) if (!l.getFluidState(b.relative(d)).isEmpty()) return false; return !libre(l.getBlockState(b.below())); // nunca destapa una cueva ni deja entrar agua
    }
    private static int abre(ServerLevel l, BlockPos c, int f, Entity quien) {
        if (!sePuede(l, c, f, quien)) return 0; Guarda g = de(l); Hoyo h = new Hoyo(); h.en = l.dimension().location().toString(); h.c = c; h.nace = h.mira = l.getGameTime(); Set<Long> ya = g.columnas(h.en, c);
        for (int[] q : Cuenco.columnas(f)) {
            int x = c.getX() + q[0], z = c.getZ() + q[1]; if (ya.contains(BlockPos.asLong(x, 0, z))) continue; BlockPos b = null; for (int y = c.getY() + 2; y >= c.getY() - 2 && b == null; y--) { BlockPos w = new BlockPos(x, y, z); if (!libre(l.getBlockState(w)) && libre(l.getBlockState(w.above()))) b = w; } if (b == null) continue;
            int baja = Cuenco.baja(f, q[0], q[1]);
            if (baja == 0) { BlockState s = l.getBlockState(b); if ((s.is(Blocks.GRASS_BLOCK) || s.is(Blocks.PODZOL) || s.is(Blocks.MYCELIUM)) && l.random.nextInt(4) > 0) { BlockState n = (l.random.nextBoolean() ? Blocks.COARSE_DIRT : Blocks.DIRT).defaultBlockState(); l.setBlock(b, n, 2); h.son.add(new Pieza(b, s, n)); } continue; }
            if (!cede(l, b)) continue; for (int y = 2; y >= 1; y--) { BlockPos w = b.above(y); BlockState s = l.getBlockState(w); if (s.isAir()) continue; if (!libre(s)) break; h.son.add(new Pieza(w, s, Blocks.AIR.defaultBlockState())); l.setBlock(w, Blocks.AIR.defaultBlockState(), 2 | 16); }
            for (int i = 0; i < baja; i++) { BlockPos w = b.below(i); if (!cede(l, w)) break; h.son.add(new Pieza(w, l.getBlockState(w), Blocks.AIR.defaultBlockState())); l.setBlock(w, Blocks.AIR.defaultBlockState(), 2 | 16); }
        }
        if (h.son.isEmpty()) return 0; h.son.sort(Comparator.comparingInt(p -> p.b.getY())); g.son.add(h); while (g.son.size() > CABEN) g.son.remove(0); g.setDirty(); return h.son.size();
    }

    // ------------------------------------------------------------------ cerrar

    @SubscribeEvent public static void alPasar(TickEvent.LevelTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.level instanceof ServerLevel l) || l.getGameTime() % CADA != 0) return; Guarda g = de(l); if (g.son.isEmpty()) return; String en = l.dimension().location().toString(); long t = l.getGameTime(); int miro = 0;
        for (Iterator<Hoyo> i = g.son.iterator(); i.hasNext(); ) {
            Hoyo h = i.next(); if (!h.en.equals(en) || t - h.nace < SANA || !Cargado.esta(l, h.c)) continue;
            if (!h.cierra) { if (t - h.mira < MIRA || miro++ > 0) continue; h.mira = t; h.cierra = RedDelSuelo.une(l, orilla(h)); if (!h.cierra) continue; g.setDirty(); l.playSound(null, h.c, SoundEvents.ROOTED_DIRT_PLACE, SoundSource.BLOCKS, .6F, .7F); }
            if (sana(l, h)) { i.remove(); } g.setDirty();
        }
    }
    private static Set<BlockPos> orilla(Hoyo h) { Set<BlockPos> mio = new HashSet<>(), o = new HashSet<>(); for (Pieza p : h.son) if (p.queda.isAir()) mio.add(p.b); else o.add(p.b); for (BlockPos b : mio) for (Direction d : Direction.values()) if (!mio.contains(b.relative(d))) o.add(b.relative(d)); return o; }
    /** De abajo hacia arriba, un bloque por vez. Lo que alguien puso ahi mientras tanto se respeta. Verdadero al terminar. */
    private static boolean sana(ServerLevel l, Hoyo h) {
        while (!h.son.isEmpty()) {
            Pieza p = h.son.get(0); BlockState s = l.getBlockState(p.b); boolean sigue = p.queda.isAir() ? s.isAir() || libre(s) : s == p.queda || s.is(Blocks.GRASS_BLOCK) || s.is(Blocks.DIRT); if (!sigue || p.era == s || !p.era.canSurvive(l, p.b)) { h.son.remove(0); continue; }
            if (!p.era.getCollisionShape(l, p.b).isEmpty() && p.queda.isAir() && !l.getEntitiesOfClass(LivingEntity.class, new AABB(p.b)).isEmpty()) return false;
            h.son.remove(0); l.setBlock(p.b, p.era, 3); Lugares.muestra(l, p.b.above(), 1); if (l.random.nextInt(3) == 0) l.playSound(null, p.b, SoundEvents.ROOTED_DIRT_PLACE, SoundSource.BLOCKS, .35F, .9F + l.random.nextFloat() * .3F); return h.son.isEmpty();
        }
        return true;
    }
    @SubscribeEvent public static void alParar(ServerStoppedEvent e) { RedDelSuelo.olvida(); }
    /** Para las pruebas: cuantos quedan, y que el tiempo de espera ya paso. */ public static int quedan(ServerLevel l) { return de(l).son.size(); } public static void apura(ServerLevel l) { for (Hoyo h : de(l).son) h.nace = h.mira = l.getGameTime() - SANA - MIRA; }

    // ------------------------------------------------------------------ guardar

    private static Guarda de(ServerLevel l) { return l.getServer().overworld().getDataStorage().computeIfAbsent(Guarda::lee, Guarda::new, "codecinis_terreno"); }
    private static final class Guarda extends SavedData {
        final List<Hoyo> son = new ArrayList<>();
        /** Lo ya abierto no se abre mas: repetir el golpe no cava un pozo. */ Set<Long> columnas(String en, BlockPos c) { Set<Long> s = new HashSet<>(); for (Hoyo h : son) if (h.en.equals(en) && h.c.closerThan(c, 12)) for (Pieza p : h.son) if (p.queda.isAir()) s.add(BlockPos.asLong(p.b.getX(), 0, p.b.getZ())); return s; }
        static Guarda lee(CompoundTag t) { Guarda g = new Guarda(); var r = BuiltInRegistries.BLOCK.asLookup(); for (Tag x : t.getList("son", Tag.TAG_COMPOUND)) { CompoundTag q = (CompoundTag) x; Hoyo h = new Hoyo(); h.en = q.getString("en"); h.c = BlockPos.of(q.getLong("c")); h.nace = q.getLong("nace"); h.cierra = q.getBoolean("cierra"); for (Tag y : q.getList("p", Tag.TAG_COMPOUND)) { CompoundTag w = (CompoundTag) y; h.son.add(new Pieza(BlockPos.of(w.getLong("b")), NbtUtils.readBlockState(r, w.getCompound("era")), w.contains("queda") ? NbtUtils.readBlockState(r, w.getCompound("queda")) : Blocks.AIR.defaultBlockState())); } g.son.add(h); } return g; }
        @Override public CompoundTag save(CompoundTag t) { ListTag l = new ListTag(); for (Hoyo h : son) { CompoundTag q = new CompoundTag(); q.putString("en", h.en); q.putLong("c", h.c.asLong()); q.putLong("nace", h.nace); q.putBoolean("cierra", h.cierra); ListTag p = new ListTag(); for (Pieza x : h.son) { CompoundTag w = new CompoundTag(); w.putLong("b", x.b.asLong()); w.put("era", NbtUtils.writeBlockState(x.era)); if (!x.queda.isAir()) w.put("queda", NbtUtils.writeBlockState(x.queda)); p.add(w); } q.put("p", p); l.add(q); } t.put("son", l); return t; }
    }
}
