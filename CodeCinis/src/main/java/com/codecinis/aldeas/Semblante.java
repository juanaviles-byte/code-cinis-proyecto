package com.codecinis.aldeas;

import com.codecinis.core.aldeas.*;
import com.codecinis.memoria.Memoria;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.*;
import net.minecraft.tags.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Como esta la aldea, dicho con bloques: el humo de las cocinas, los huertos mustios, la mesa puesta, las puertas cerradas temprano, las
 * velas de quien no duerme, las flores y los faroles. Solo toca lo que es de la aldea; en lo que nadie sabe de quien es, no se mete.
 */
final class Semblante {
    private static final Map<String, List<Entity>> SERVIDO = new HashMap<>(); private static final Block[] FLORES = {Blocks.POPPY, Blocks.DANDELION, Blocks.CORNFLOWER, Blocks.OXEYE_DAISY, Blocks.AZURE_BLUET};
    private Semblante() { }
    static void olvida() { SERVIDO.clear(); } static void deja(Pueblo p) { List<Entity> l = SERVIDO.remove(p.clave); if (l != null) for (Entity e : l) e.discard(); }

    /** Una vez al dia. */
    static void dia(ServerLevel l, Pueblo p) {
        Comunidad c = p.c; var r = l.random; Sitios s = p.sitios; if (c.nivel[0] == 0) { int n = 0; for (BlockPos b : s.hay.getOrDefault(Sitios.CULTIVO, List.of())) if (n < 6 && r.nextInt(3) == 0 && s.deLaAldea(b) && com.codecinis.mas.Cargado.esta(l, b) && l.getBlockState(b).getBlock() instanceof CropBlock q) { int a = q.getAge(l.getBlockState(b)); if (a > 1) l.setBlock(b, q.getStateForAge(a - 1), 2); if (l.getBlockState(b.below()).getBlock() instanceof FarmBlock) l.setBlock(b.below(), l.getBlockState(b.below()).setValue(FarmBlock.MOISTURE, 0), 2); n++; } }
        c.adornos.removeIf(x -> com.codecinis.mas.Cargado.esta(l, BlockPos.of(x)) && !nuestro(l.getBlockState(BlockPos.of(x)))); if (c.nivel[4] == 3 && c.adornos.size() < 8) for (int i = 0; i < 2; i++) adorna(l, p); else if (c.nivel[4] <= 1) for (int i = 0; i < 2 && !c.adornos.isEmpty(); i++) { BlockPos b = BlockPos.of(c.adornos.get(0)); if (!com.codecinis.mas.Cargado.esta(l, b)) break; l.removeBlock(b, false); c.adornos.remove(0); c.cambio(); }
    }
    private static boolean nuestro(BlockState s) { return s.getBlock() instanceof FlowerBlock || s.getBlock() instanceof CandleBlock; }
    private static Block vela(Tipo t) { return switch (t) { case LLANURA -> Blocks.YELLOW_CANDLE; case DESIERTO -> Blocks.ORANGE_CANDLE; case SABANA -> Blocks.RED_CANDLE; case NIEVE, ISLAS -> Blocks.WHITE_CANDLE; case TAIGA, HONGAL -> Blocks.GREEN_CANDLE; case COPAS -> Blocks.LIME_CANDLE; case HERREROS, SOCAVON -> Blocks.CANDLE; case PALAFITOS, CASCADA -> Blocks.CYAN_CANDLE; case CALETA -> Blocks.LIGHT_BLUE_CANDLE; case CERRO -> Blocks.PINK_CANDLE; }; }
    /** Una flor donde hay tierra, o tres velas donde no. Nunca en medio de la calle ni sobre lo que puso alguien. */
    static boolean adorna(ServerLevel l, Pueblo p) { var r = l.random; for (int i = 0; i < 24; i++) { double x = r.nextFloat() * 6.283, d = 3 + r.nextFloat() * 8; BlockPos b = Sitios.pisa(l, BlockPos.containing(p.campana.getX() + Math.cos(x) * d, p.campana.getY(), p.campana.getZ() + Math.sin(x) * d)); if (b == null || !l.getBlockState(b).isAir()) continue; BlockState bajo = l.getBlockState(b.below()), s; if (bajo.getBlock() instanceof DirtPathBlock || bajo.getBlock() instanceof FarmBlock || bajo.getBlock() instanceof DoorBlock) continue; int libre = 0; for (Direction q : Direction.Plane.HORIZONTAL) if (Sitios.libre(l, b.relative(q))) libre++; if (libre < 3) continue; if (bajo.is(BlockTags.DIRT) && !p.t().hondo()) s = FLORES[r.nextInt(FLORES.length)].defaultBlockState(); else if (bajo.isFaceSturdy(l, b.below(), Direction.UP)) s = vela(p.t()).defaultBlockState().setValue(CandleBlock.CANDLES, 3).setValue(CandleBlock.LIT, true); else continue; if (!s.canSurvive(l, b)) continue; l.setBlock(b, s, 3); p.c.adornos.add(b.asLong()); p.c.cambio(); return true; } return false; }

    /** De a poco, mientras alguien la mira. */
    static void pasa(ServerLevel l, Pueblo p, int t) {
        if ((t + p.campana.hashCode()) % 40 != 0) return; int h = (int) (l.getDayTime() % 24000); int[] n = p.c.nivel; int vez = t / 40 % 3; Sitios s = p.sitios;
        if (vez == 0) { // El humo dice cuanta comida hay. En la nieve el fuego no se apaga nunca.
            int i = 0, van = n[1] == 0 ? p.t() == Tipo.NIEVE ? 1 : 0 : n[1] == 1 ? 34 : n[1] == 2 ? 67 : 100; List<BlockPos> f = s.hay.getOrDefault(Sitios.HOGUERA, List.of()); for (BlockPos b : f) { if (!com.codecinis.mas.Cargado.esta(l, b) || !s.deLaAldea(b)) continue; BlockState e = l.getBlockState(b); if (!(e.getBlock() instanceof CampfireBlock) || e.getValue(CampfireBlock.WATERLOGGED)) continue; boolean si = van > 0 && (i == 0 || i * 100 / f.size() < van); i++; if (e.getValue(CampfireBlock.LIT) != si) l.setBlock(b, e.setValue(CampfireBlock.LIT, si), 3); }
        } else if (vez == 1) { // Con miedo, las puertas se cierran antes de que baje el sol. La vela de quien esta mal sigue prendida de madrugada.
            if (h > (n[3] <= 1 ? 11300 : 13200) && h < 23000) for (BlockPos b : s.hay.getOrDefault(Sitios.PUERTA, List.of())) if (com.codecinis.mas.Cargado.esta(l, b) && s.deLaAldea(b)) { BlockState e = l.getBlockState(b); if (e.getBlock() instanceof DoorBlock q && e.getValue(DoorBlock.OPEN) && p.estan.stream().noneMatch(v -> v.distanceToSqr(b.getCenter()) < 7) && l.getNearestPlayer(b.getX(), b.getY(), b.getZ(), 4, false) == null) q.setOpen(null, l, e, b, false); }
            for (BlockPos b : s.hay.getOrDefault(Sitios.VELA, List.of())) if (com.codecinis.mas.Cargado.esta(l, b) && s.deLaAldea(b) && !p.c.adornos.contains(b.asLong())) { Alguien a = null; double d = 49; for (Alguien x : p.c.gente.values()) if (x.cama != Long.MIN_VALUE && BlockPos.of(x.cama).distSqr(b) < d) { d = BlockPos.of(x.cama).distSqr(b); a = x; } boolean vela = a != null && (a.animo < -35 || a.pena > 40 || a.es(Rasgo.MIEDOSA) && n[3] <= 1), si = h > 12200 && h < (vela ? 23400 : 14200); BlockState e = l.getBlockState(b); if (e.getBlock() instanceof CandleBlock && !e.getValue(CandleBlock.WATERLOGGED) && e.getValue(CandleBlock.LIT) != si) l.setBlock(b, e.setValue(CandleBlock.LIT, si), 3); }
        } else { boolean si = n[1] >= 2 && (h > 10300 && h < 14300 || h > 5400 && h < 7300) || p.c.fiesta(Memoria.dia(l.getServer())) && h > 10000 && h < 15000; List<Entity> ya = SERVIDO.get(p.clave); if (si && ya == null) SERVIDO.put(p.clave, sirve(l, p)); else if (!si && ya != null) deja(p); }
    }
    /** Lo servido se ve sobre la mesa y no se puede tomar: es de quienes se sientan. */
    private static List<Entity> sirve(ServerLevel l, Pueblo p) {
        List<Entity> r = new ArrayList<>(); int caben = p.c.nivel[1] == 3 ? 7 : 4; for (String uso : new String[] {"comida", "taberna", "plaza"}) for (BlockPos o : p.sitios.de(l, p, uso)) for (BlockPos q : BlockPos.betweenClosed(o.offset(-4, 0, -4), o.offset(4, 0, 4))) { if (r.size() >= caben) return r; if (!com.codecinis.mas.Cargado.esta(l, q) || l.random.nextInt(3) == 0) continue; BlockState s = l.getBlockState(q), a = l.getBlockState(q.above()); boolean mesa = s.isFaceSturdy(l, q, Direction.UP) && (s.is(Blocks.BARREL) || s.is(BlockTags.WOODEN_SLABS) || s.is(BlockTags.PLANKS) || s.is(Blocks.CRAFTING_TABLE) || s.is(BlockTags.WOODEN_TRAPDOORS)) || s.is(BlockTags.FENCES) && (a.is(BlockTags.WOODEN_PRESSURE_PLATES) || a.is(BlockTags.WOOL_CARPETS)); if (!mesa || !(a.isAir() || a.is(BlockTags.WOODEN_PRESSURE_PLATES) || a.is(BlockTags.WOOL_CARPETS)) || !Sitios.piso(l, q) || r.stream().anyMatch(e -> e.blockPosition().closerThan(q.above(), 1))) continue; Entity e = EntityType.ITEM_DISPLAY.create(l); if (e == null) return r; CompoundTag t = new CompoundTag(), i = new CompoundTag(), f = new CompoundTag(); i.putString("id", BuiltInRegistries.ITEM.getKey(Tareas.come(p.t(), l.random.nextInt(9))).toString()); i.putByte("Count", (byte) 1); t.put("item", i); f.put("translation", n(0, .04F, 0)); f.put("scale", n(.45F, .45F, .45F)); f.put("left_rotation", n(.7071F, 0, 0, .7071F)); f.put("right_rotation", n(0, 0, 0, 1)); t.put("transformation", f); t.putFloat("view_range", .5F); e.load(t); e.addTag(Vida.SENA); e.moveTo(q.getX() + .5, q.getY() + (a.isAir() ? 1 : 1.07), q.getZ() + .5, l.random.nextInt(4) * 90, 0); if (l.addFreshEntity(e)) r.add(e); } return r;
    }
    private static ListTag n(float... v) { ListTag l = new ListTag(); for (float x : v) l.add(FloatTag.valueOf(x)); return l; }
    /** Alguien apaga un fuego que no deberia estar. */ static boolean apaga(ServerLevel l, BlockPos b) { boolean si = false; for (BlockPos q : BlockPos.betweenClosed(b.offset(-3, -1, -3), b.offset(3, 3, 3))) if (l.getBlockState(q).getBlock() instanceof BaseFireBlock) { l.removeBlock(q, false); si = true; } if (si) l.playSound(null, b, SoundEvents.FIRE_EXTINGUISH, SoundSource.NEUTRAL, .8F, 1); return si; }
}
