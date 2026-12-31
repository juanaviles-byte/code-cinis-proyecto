package com.codecinis.vacio;

import static com.codecinis.vacio.Queda.*;

import com.codecinis.core.vacio.*;
import com.codecinis.core.vacio.Escena.*;
import com.codecinis.magic.*;
import com.codecinis.memoria.Memoria;
import com.codecinis.vacio.Suyo.Sitio;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.*;
import net.minecraft.server.level.*;
import net.minecraft.tags.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.Structure;

/**
 * Las paginas pegadas. Aparecen por algo que paso, se pueden ignorar para siempre y solo se abren si quien juega lo pide, en calma. Lo
 * que una escena afirma de su casa o de sus animales se comprueba una vez, antes de ofrecerla.
 */
final class Vislumbres {
    private Vislumbres() { }

    // ------------------------------------------------------------------ aparecer

    /** Paso lo que hace aparecer esa escena. */
    static void sucede(ServerPlayer p, Escena e) {
        Suyo u = Suyo.de(p); int d = dia(p); if (u.c.cerrado || u.c.fin == Camino.SILENCIO || p.level().dimension().location().getNamespace().equals("aether") || !u.q.ofrecible(e, d) || !cierta(p, u, e)) return;
        // La que cuenta sabe de un cofre. Si no hay ninguno a mano, la escena espera.
        if (e.voz == Voz.CUENTA) { Sitio s = cofre(p, u); if (s == null) return; u.cofres.add(s); }
        if (!u.q.ofrece(e, d)) return; u.guarda(p); cuenta(p); di(p, V + "aviso.pegada");
    }
    private static boolean cierta(ServerPlayer p, Suyo u, Escena e) {
        ServerLevel l = p.serverLevel(); return switch (e) {
            case LISTA_DE_LA_CASA -> { if (u.casa == null || !u.casa.cerca(p, 40)) yield false; for (BlockPos b : BlockPos.betweenClosed(u.casa.b.offset(-9, -4, -9), u.casa.b.offset(9, 6, 9))) if (l.getBlockState(b).is(BlockTags.STAIRS) || l.getBlockState(b).is(Blocks.LADDER)) yield false; yield true; }
            case PIEZA_SIN_NOMBRE -> u.casa != null && u.casa.aqui(l) && com.codecinis.mas.Cargado.esta(l, u.casa.b) && detras(l, u.casa.b);
            case CUENTA_DEL_CORRAL -> !u.bestia.isEmpty() && !l.getEntitiesOfClass(Animal.class, p.getBoundingBox().inflate(16), a -> a.hasCustomName() && a.getCustomName().getString().equals(u.bestia)).isEmpty() && l.getEntitiesOfClass(Animal.class, p.getBoundingBox().inflate(24)).size() >= 8;
            default -> true; };
    }
    /** Detras de la pared de la cama hay pasto, al aire libre. */
    private static boolean detras(ServerLevel l, BlockPos cama) {
        BlockState s = l.getBlockState(cama); if (!(s.getBlock() instanceof BedBlock)) return false; Direction d = s.getValue(BedBlock.FACING); BlockPos b = s.getValue(BedBlock.PART) == net.minecraft.world.level.block.state.properties.BedPart.HEAD ? cama : cama.relative(d);
        BlockPos q = b.relative(d); if (l.getBlockState(q).isAir()) return false; for (int i = 0; i < 3; i++) { q = q.relative(d); for (int y = 1; y >= -3; y--) if (l.getBlockState(q.above(y)).isAir() && l.getBlockState(q.above(y - 1)).is(Blocks.GRASS_BLOCK) && l.canSeeSky(q.above(y))) return true; } return false;
    }

    private static final String[] GUARDAN = {"shipwreck", "ruined_portal", "desert_pyramid", "jungle_pyramid", "igloo", "pillager_outpost", "ocean_ruin_cold", "ocean_ruin_warm", "shipwreck_beached", "ruined_portal_desert", "ruined_portal_jungle", "ruined_portal_mountain", "ruined_portal_swamp"};
    /** Un lugar con cofre que no haya senalado antes, de cien a novecientos pasos. Mira a lo mas cuatro tipos de lugar, y solo al ofrecer. */
    static Sitio cofre(ServerPlayer p, Suyo u) {
        ServerLevel l = p.serverLevel(); if (l.dimension() != net.minecraft.world.level.Level.OVERWORLD || !p.server.getWorldData().worldGenOptions().generateStructures()) return null; Registry<Structure> r = l.registryAccess().registryOrThrow(Registries.STRUCTURE); List<String> son = new ArrayList<>(List.of(GUARDAN)); Collections.shuffle(son, new Random(p.getRandom().nextLong()));
        for (int i = 0; i < 4; i++) { var h = r.getHolder(ResourceKey.create(Registries.STRUCTURE, new ResourceLocation(son.get(i)))); if (h.isEmpty()) continue; var x = l.getChunkSource().getGenerator().findNearestMapStructure(l, HolderSet.direct(h.get()), p.blockPosition(), 1, false); if (x == null) continue; BlockPos b = x.getFirst(); double lejos = Math.sqrt(b.distToCenterSqr(p.getX(), b.getY(), p.getZ())); int n = (int) Math.round(lejos / 100); if (n < 1 || n > 9 || u.cofres.stream().anyMatch(s -> s.b.closerThan(b, 64))) continue; return new Sitio(l, b, n); }
        return null;
    }

    // ------------------------------------------------------------------ abrir

    static void abre(ServerPlayer p, Suyo u) {
        Escena e = u.q.pegada; if (e == null) return; if (u.q.llena()) { new Hoja("umbral").mas(LIBRO, "q.5").a(p, u, null); return; } if (!u.q.abrible(dia(p))) { di(p, V + "aviso.una_al_dia"); return; } String f = falta(p, false); if (f != null) { di(p, V + f); return; }
        String k = "vis." + e.id() + "."; Hoja h = new Hoja(e.id()); h.t.putBoolean("sello", true); h.t.putInt("voz", e.voz.ordinal() + 1); h.mas(CUENTA, e == Escena.CUENTA_DEL_CORRAL ? c(k + "ve", u.bestia) : c(k + "ve"));
        Sitio s = e.voz == Voz.CUENTA && !u.cofres.isEmpty() ? u.cofres.get(u.cofres.size() - 1) : null; if (s != null) { h.t.putInt("n", s.dia); h.t.putInt("x", s.b.getX()); h.t.putInt("z", s.b.getZ()); } else h.mas(DICE, k + "nota");
        h.op("op.mirar", "op.escuchar", "op.cerrar").a(p, u, i -> elige(p, u, e, k, Math.max(0, Math.min(2, i))));
    }
    private static void elige(ServerPlayer p, Suyo u, Escena e, String k, int i) {
        if (u.q.pegada != e) return; Reverso r = u.q.elige(i, dia(p)); Hoja h = new Hoja(e.id()); h.t.putInt("eligio", i + 1); String[] q = {"mirar", "escuchar", "cerrar"}; h.mas(CUENTA, e == Escena.CUENTA_DEL_CORRAL ? c(k + q[i], u.bestia) : c(k + q[i]));
        if (i == Preguntas.CIERRA) { if (e.voz == Voz.CUENTA && !u.cofres.isEmpty()) u.cofres.remove(u.cofres.size() - 1); u.guarda(p); h.a(p, u, null); cuenta(p); return; }
        if (e.voz == Voz.PREGUNTA) u.saberes.add(e); if (u.q.abiertas.size() == 2) u.cuidado = dia(p); u.guarda(p);
        if (r != null) { ConjurosDelReves.aprende(p, r); h.mas(DICE, "rev." + r.id()).mas(USO, "rev." + r.id() + ".hace"); } else if (e.voz == Voz.CUENTA) h.mas(USO, "aviso.cofre"); else h.mas(USO, k + "saber");
        h.mas(PREGUNTA, k + "pregunta").mas(LIBRO, k + "libro").a(p, u, null); com.codecinis.net.BookNetwork.said(p, "", com.codecinis.mind.Voz.Gesto.CERRARSE.ordinal()); cuenta(p);
    }

    // ------------------------------------------------------------------ cerrar una Pregunta

    /** Se lee primero como se cerro, y despues la frase de esa escena. */
    static void cierra(ServerPlayer p, Suyo u, String como) {
        Escena e = u.q.masVieja(); if (e == null || !u.q.cierra(e)) return; if (como.equals("veshune")) { for (Reverso r : u.q.olvida(e)) ConjurosDelReves.olvida(p, r); u.saberes.remove(e); } u.guarda(p);
        // Comiendo o durmiendo se cierra sola: se dice al pasar y no abre ninguna pantalla.
        if (como.equals("comer") || como.equals("dormir")) { narra(p, c("cierra." + como), c("vis." + e.id() + ".alcerrar")); cuenta(p); return; }
        new Hoja("umbral").mas(CUENTA, "cierra." + como).mas(PREGUNTA, "vis." + e.id() + ".pregunta").mas(DICE, "vis." + e.id() + ".alcerrar").a(p, u, null); cuenta(p);
    }
    static void cierraEn(ServerPlayer p, Suyo u, String como) {
        if (como.equals("confia")) { Villager v = deConfianza(p); if (v == null || u.q.abiertas.isEmpty()) return; Memoria.confirma(p, "conto_una_pregunta", v, "", List.of(v)); cierra(p, u, "confia"); }
        else if (Set.of("veshune", "quorel", "orvanne").contains(como) && altar(p)) cierra(p, u, como);
    }
    /** Alguien a menos de cinco pasos que ya confia en quien juega: por lo que recuerda, o por como lo han tratado. */
    static Villager deConfianza(ServerPlayer p) { return p.level().getEntitiesOfClass(Villager.class, p.getBoundingBox().inflate(5), v -> !v.isBaby() && !v.isSleeping() && (Memoria.lazo(v, p, Memoria.Faceta.CONFIANZA) >= 20 || v.getPlayerReputation(p) >= 5 || v.getVillagerXp() > 0 && v.getPlayerReputation(p) >= 0)).stream().min(Comparator.comparingDouble(p::distanceToSqr)).orElse(null); }
    /** El altar de todos. */
    static boolean altar(ServerPlayer p) { for (BlockPos b : BlockPos.withinManhattan(p.blockPosition(), 5, 2, 5)) if (p.level().getBlockState(b).is(com.codecinis.mas.Registro.ALTAR.get())) return true; return false; }
}
