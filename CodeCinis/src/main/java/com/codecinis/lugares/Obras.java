package com.codecinis.lugares;

import com.codecinis.core.lugares.Zona;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.nbt.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Lo que un lugar levanta solo: un paso sobre un hueco, un refugio o un corro de flores. Crece de a un bloque, nada mas en el aire y
 * sobre suelo del mundo. Si alguien construyo cerca, o si algo cambia mientras crece, se detiene y no vuelve a intentar.
 */
final class Obras {
    record Pieza(BlockPos b, BlockState s) { }
    private Obras() { }
    private static BlockState d(Block b) { return b.defaultBlockState(); }
    /** De que se hace: raices y musgo, o micelio si la 41 lo ayudo. */
    private static BlockState piso(boolean m, RandomSource r) { return m ? (r.nextInt(3) == 0 ? d(Blocks.PODZOL) : d(Blocks.MUSHROOM_STEM)) : r.nextInt(3) == 0 ? d(Blocks.MOSS_BLOCK) : d(Blocks.ROOTED_DIRT); }
    private static BlockState techo(boolean m, RandomSource r) { return m ? d(Blocks.BROWN_MUSHROOM_BLOCK) : d(r.nextInt(3) == 0 ? Blocks.FLOWERING_AZALEA_LEAVES : Blocks.AZALEA_LEAVES).setValue(LeavesBlock.PERSISTENT, true); }

    /** Busca donde cabe. Vacio si no hay un lugar seguro. */
    static List<Pieza> busca(ServerLevel l, Zona z, int que, Lugares todo) {
        RandomSource r = l.random; BlockPos c = new BlockPos(z.x, z.y, z.z);
        for (int i = 0; i < 40; i++) { BlockPos b = c.offset(r.nextInt(41) - 20, 0, r.nextInt(41) - 20); if (!com.codecinis.mas.Cargado.esta(l, b)) continue; List<Pieza> p = switch (que) { case Zona.PASO -> paso(l, z, b, r); case Zona.REFUGIO -> refugio(l, z, b, r); default -> jardin(l, z, b, r); }; if (!p.isEmpty() && p.stream().noneMatch(q -> todo.puesto(l, q.b)) && Suelo.deNadie(l, p.get(p.size() / 2).b, 9, 5)) return p; }
        return List.of();
    }
    /** Dos orillas a la misma altura con un hueco de cuatro a once entre medio. */
    private static List<Pieza> paso(ServerLevel l, Zona z, BlockPos b, RandomSource r) {
        Direction d = Direction.Plane.HORIZONTAL.getRandomDirection(r), w = d.getClockWise(); int h0 = Suelo.alto(l, b.getX(), b.getZ()); if (h0 < l.getMinBuildHeight() + 4 || !Suelo.terreno(l.getBlockState(new BlockPos(b.getX(), h0, b.getZ())))) return List.of(); int n = 0;
        for (int i = 1; i <= 12; i++) { BlockPos q = b.relative(d, i); if (!com.codecinis.mas.Cargado.esta(l, q)) return List.of(); int h = Suelo.alto(l, q.getX(), q.getZ()); if (h <= h0 - 3) { n++; continue; } if (n < 4 || Math.abs(h - h0) > 1 || i != n + 1 || !Suelo.terreno(l.getBlockState(new BlockPos(q.getX(), h, q.getZ())))) return List.of();
            List<Pieza> p = new ArrayList<>(); for (int k = 1; k <= n; k++) { int y = Math.round(h0 + (h - h0) * k / (float) (n + 1)); for (int a = 0; a < 2; a++) { BlockPos t = new BlockPos(b.getX(), y, b.getZ()).relative(d, k).relative(w, a); if (!libre(l, t) || !libre(l, t.above()) || !libre(l, t.above(2))) { if (a == 0) return List.of(); continue; } p.add(new Pieza(t, piso(z.ajena, r))); if (!z.ajena && r.nextInt(3) == 0 && libre(l, t.below())) p.add(new Pieza(t.below(), d(Blocks.HANGING_ROOTS))); if (r.nextInt(6) == 0) p.add(new Pieza(t.above(), d(z.ajena ? Blocks.BROWN_MUSHROOM : Blocks.MOSS_CARPET))); } }
            return p; }
        return List.of();
    }
    /** Cinco por cinco de suelo parejo con cuatro de aire. */
    private static List<Pieza> refugio(ServerLevel l, Zona z, BlockPos b, RandomSource r) {
        int h = Suelo.alto(l, b.getX(), b.getZ()); BlockPos c = new BlockPos(b.getX(), h + 1, b.getZ()); if (!l.canSeeSky(c.above(6))) return List.of(); for (int x = -2; x <= 2; x++) for (int k = -2; k <= 2; k++) { if (Suelo.alto(l, c.getX() + x, c.getZ() + k) != h || !Suelo.terreno(l.getBlockState(c.offset(x, -1, k)))) return List.of(); for (int y = 0; y < 5; y++) if (!libre(l, c.offset(x, y, k))) return List.of(); }
        List<Pieza> p = new ArrayList<>(); Direction puerta = Direction.Plane.HORIZONTAL.getRandomDirection(r); BlockState pared = z.ajena ? d(Blocks.MUSHROOM_STEM) : d(Blocks.MANGROVE_ROOTS);
        for (int y = 0; y < 3; y++) for (int x = -2; x <= 2; x++) for (int k = -2; k <= 2; k++) { if (Math.max(Math.abs(x), Math.abs(k)) != 2 || Math.abs(x) == 2 && Math.abs(k) == 2) continue; if (y < 2 && x == puerta.getStepX() * 2 && k == puerta.getStepZ() * 2) continue; if (y == 1 && (x == 0 || k == 0)) continue; p.add(new Pieza(c.offset(x, y, k), pared)); }
        for (int x = -2; x <= 2; x++) for (int k = -2; k <= 2; k++) if (Math.abs(x) + Math.abs(k) < 4) p.add(new Pieza(c.offset(x, 3, k), x == 0 && k == 0 ? d(Blocks.SHROOMLIGHT) : techo(z.ajena, r))); for (int x = -1; x <= 1; x++) for (int k = -1; k <= 1; k++) p.add(new Pieza(c.offset(x, 4, k), techo(z.ajena, r))); return p;
    }
    /** Un corro de flores, o de hongos. */
    private static List<Pieza> jardin(ServerLevel l, Zona z, BlockPos b, RandomSource r) {
        List<Pieza> p = new ArrayList<>(); Block[] flor = z.ajena ? new Block[] {Blocks.BROWN_MUSHROOM, Blocks.RED_MUSHROOM} : new Block[] {Blocks.POPPY, Blocks.DANDELION, Blocks.CORNFLOWER, Blocks.OXEYE_DAISY, Blocks.AZURE_BLUET, Blocks.ALLIUM};
        for (int i = 0; i < 16; i++) { double a = i * Math.PI / 8; int x = b.getX() + (int) Math.round(Math.cos(a) * 4), k = b.getZ() + (int) Math.round(Math.sin(a) * 4), h = Suelo.alto(l, x, k); BlockPos q = new BlockPos(x, h + 1, k); BlockState s = d(flor[r.nextInt(flor.length)]); if (libre(l, q) && l.getBlockState(q.below()).is(net.minecraft.tags.BlockTags.DIRT) && s.canSurvive(l, q)) p.add(new Pieza(q, s)); }
        int h = Suelo.alto(l, b.getX(), b.getZ()); BlockPos q = new BlockPos(b.getX(), h + 1, b.getZ()); if (libre(l, q) && l.getBlockState(q.below()).is(net.minecraft.tags.BlockTags.DIRT)) p.add(new Pieza(q, d(z.ajena ? Blocks.BROWN_MUSHROOM : Blocks.FLOWERING_AZALEA))); return p.size() < 10 ? List.of() : p;
    }
    static boolean libre(ServerLevel l, BlockPos b) { BlockState s = l.getBlockState(b); return s.isAir() || s.canBeReplaced() && s.getFluidState().isEmpty() && !s.is(Blocks.FIRE); }

    // ------------------------------------------------------------------ crecer, a la vista

    private static final class Faena { final ServerLevel l; final Deque<Pieza> q; final boolean m; Faena(ServerLevel l, List<Pieza> p, boolean m) { this.l = l; q = new ArrayDeque<>(p); this.m = m; } }
    private static final Map<String, Faena> VAN = new HashMap<>();
    static void levanta(String clave, ServerLevel l, List<Pieza> p, boolean m) { VAN.put(clave, new Faena(l, p, m)); }
    static boolean creciendo(String clave) { return VAN.containsKey(clave); }
    static void para() { VAN.clear(); }
    /** Lo que levanta un jugador ya se midio y se pago: un bloque puesto al lado no lo corta, y tampoco el ajuste de los lugares. */ private static final String DE_ALGUIEN = "hongo|";
    static void paraLosLugares() { VAN.keySet().removeIf(k -> !k.startsWith(DE_ALGUIEN)); }
    /** Para quien levanta algo propio por {@link Crecer}: cuanto le falta a un nombre, y dejarlo. */
    static int quedan(String clave) { Faena f = VAN.get(clave); return f == null ? 0 : f.q.size(); }
    static void deja(String clave) { VAN.remove(clave); }
    /** Lo que falta por crecer, para guardarlo. */
    static ListTag falta(String clave) { ListTag l = new ListTag(); Faena f = VAN.get(clave); if (f != null) for (Pieza p : f.q) { CompoundTag t = new CompoundTag(); t.putLong("b", p.b.asLong()); t.put("s", NbtUtils.writeBlockState(p.s)); l.add(t); } return l; }
    static List<Pieza> lee(ServerLevel l, ListTag t) { List<Pieza> p = new ArrayList<>(); for (Tag x : t) p.add(new Pieza(BlockPos.of(((CompoundTag) x).getLong("b")), NbtUtils.readBlockState(l.holderLookup(net.minecraft.core.registries.Registries.BLOCK), ((CompoundTag) x).getCompound("s")))); return p; }
    /** Un bloque cada seis pasos, mientras haya alguien cerca. Verdadero si algo cambio y hay que guardar. */
    static boolean pasa(long t, Lugares todo) {
        if (t % 6 != 0 || VAN.isEmpty()) return false; boolean algo = false;
        for (Iterator<Map.Entry<String, Faena>> i = VAN.entrySet().iterator(); i.hasNext(); ) { Map.Entry<String, Faena> x = i.next(); Faena f = x.getValue(); boolean deAlguien = x.getKey().startsWith(DE_ALGUIEN); Pieza p = f.q.peek(); if (p == null) { i.remove(); algo = true; continue; } if (!com.codecinis.mas.Cargado.esta(f.l, p.b) || !f.l.hasNearbyAlivePlayer(p.b.getX(), p.b.getY(), p.b.getZ(), 48)) continue; f.q.poll(); algo = true;
            boolean puesto = !deAlguien && todo.puesto(f.l, p.b); if (puesto || !libre(f.l, p.b)) { if (puesto) i.remove(); continue; } if (!f.l.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, new net.minecraft.world.phys.AABB(p.b)).isEmpty() && !p.s.getCollisionShape(f.l, p.b).isEmpty()) { f.q.addLast(p); continue; }
            f.l.setBlock(p.b, p.s, 3); Lugares.brota(f.l, p.b, f.m ? 1 : 0); f.l.playSound(null, p.b, p.s.getSoundType().getPlaceSound(), SoundSource.BLOCKS, .5F, .7F + f.l.random.nextFloat() * .4F); }
        return algo;
    }
}
