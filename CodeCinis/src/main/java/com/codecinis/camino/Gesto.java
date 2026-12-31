package com.codecinis.camino;

import com.codecinis.CodeCinis;
import com.codecinis.core.camino.Recorrido;
import com.codecinis.core.viva.*;
import com.codecinis.core.viva.Trabajo.Da;
import com.codecinis.ritual.PedestalBlock;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.particles.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.*;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.LeftClickBlock;

/** El gesto de un camino, hecho con las manos en un Pedestal. Nada se gasta hasta el final: si se deja a medias, no cuesta nada. */
final class Gesto {
    /** Desde cuándo aprieta, y por dónde pasó la mirada. */
    private static final class Mano { long desde = -1; double x = Double.NaN, y; Direction cara; int vio = -1; long hasta; }
    private static final Map<UUID, Mano> DE = new HashMap<>();

    private Gesto() { }
    private static Mano m(ServerPlayer p) { return DE.computeIfAbsent(p.getUUID(), u -> new Mano()); }
    private static long t(ServerPlayer p) { return p.server.overworld().getGameTime(); }
    private static Caminos.Suyo toca(ServerPlayer p) { Caminos.Suyo s = Caminos.de(p); return Caminos.anda(p, s) && s.va.paso() == Recorrido.Paso.GESTO ? s : null; }
    private static boolean pedestal(ServerPlayer p, BlockPos b) { return p.level().getBlockState(b).getBlock() instanceof PedestalBlock; }

    /** Botón de usar. Verdadero si el gesto se lo quedó. */
    static boolean usa(ServerPlayer p, BlockPos b, ItemStack mano) {
        Caminos.Suyo s = toca(p); if (s == null || mano.is(CodeCinis.TUNER.get()) || p.isShiftKeyDown()) return false;
        boolean ped = pedestal(p, b); BlockState q = p.level().getBlockState(b);
        if (s.gesto == null) { if (!ped) return false; s.gesto = new Trabajo(s.va.camino.gesto, t(p)); s.taller = b.immutable(); m(p).vio = -1; Caminos.suena(p, SoundEvents.NOTE_BLOCK_XYLOPHONE.value(), .8F, .7F); Caminos.cuenta(p); }
        Receta.Paso x = s.gesto.ahora();
        if (x.gesto == Receta.Gesto.TOCA) { if (ped || !Caminos.es(q, x.que)) { dice(p, s); return ped; } granos(p, b); sigue(p, s, s.gesto.toca(b.asLong(), t(p))); return true; }
        if (!ped || !b.equals(s.taller)) return false;
        if (x.gesto == Receta.Gesto.PON && mano.getCount() < x.cuantos) { dice(p, s); return true; }
        Da d = s.gesto.usa(que -> Caminos.es(mano, que), t(p)); if (d == Da.NADA) { dice(p, s); return true; }
        if (!mano.isEmpty()) p.serverLevel().sendParticles(new ItemParticleOption(ParticleTypes.ITEM, mano.copyWithCount(1)), b.getX() + .5, b.getY() + 1.1, b.getZ() + .5, 6, .15, .05, .15, .03);
        sigue(p, s, d); return true;
    }

    /** Botón de atacar sobre el Pedestal: golpear, mantener o seguir los puntos. */
    static boolean pega(ServerPlayer p, BlockPos b, LeftClickBlock.Action a) {
        Caminos.Suyo s = toca(p); if (s == null || s.gesto == null || !b.equals(s.taller)) return false; Mano m = m(p); Receta.Gesto g = s.gesto.ahora().gesto;
        if (a == LeftClickBlock.Action.START) { if (m.hasta == 0) m.x = Double.NaN; m.desde = t(p); m.hasta = 0; if (g == Receta.Gesto.SIGUE && Double.isNaN(m.x)) m.cara = p.getXRot() > 62 ? Direction.UP : p.getDirection().getOpposite(); if (g == Receta.Gesto.GOLPEA) sigue(p, s, s.gesto.golpea(t(p))); else if (g != Receta.Gesto.MANTEN && g != Receta.Gesto.SIGUE) dice(p, s); }
        else if (a != LeftClickBlock.Action.CLIENT_HOLD && m.desde >= 0) suelta(p, s, m);
        return true;
    }
    private static void suelta(ServerPlayer p, Caminos.Suyo s, Mano m) { if (s.gesto.ahora().gesto == Receta.Gesto.SIGUE && m.hasta == 0) { m.hasta = t(p) + 15; return; } m.hasta = 0; long van = t(p) - m.desde; m.desde = -1; m.x = Double.NaN; s.gesto.corta(); if (s.gesto.ahora().gesto == Receta.Gesto.MANTEN) { Da d = s.gesto.suelta(van, t(p)); if (d == Da.NADA) Caminos.di(p, "corto"); else sigue(p, s, d); } }

    /** Cada dos ticks: los puntos que hay que seguir y el aviso de que ya aguantó bastante. */
    static void pasa(ServerPlayer p) {
        if (!DE.containsKey(p.getUUID())) return; Caminos.Suyo s = toca(p); if (s == null) { DE.remove(p.getUUID()); return; } if (s.gesto == null || s.taller == null) return; Mano m = m(p); BlockPos b = s.taller; Receta.Paso x = s.gesto.ahora();
        if (p.tickCount % 10 == 0) p.serverLevel().sendParticles(p, new DustParticleOptions(new org.joml.Vector3f(1, .69F, .25F), .8F), true, b.getX() + .5, b.getY() + 1.15, b.getZ() + .5, 2, .28, .04, .28, 0);
        if (x.gesto == Receta.Gesto.MANTEN && m.desde >= 0) { long van = t(p) - m.desde; if (van >= x.ticks && van < x.ticks + 2) { Caminos.suena(p, SoundEvents.NOTE_BLOCK_BELL.value(), .7F, 1.2F); Caminos.di(p, "suelta"); } if (van > x.ticks + x.margen + 60) { suelta(p, s, m); return; } }
        if (x.gesto == Receta.Gesto.ESPERA) { long van = m.vio == s.gesto.paso() ? t(p) - m.desde : -1; if (m.vio != s.gesto.paso()) { m.vio = s.gesto.paso(); m.desde = t(p); } else if (van >= x.ticks && van < x.ticks + 2) { Caminos.suena(p, SoundEvents.NOTE_BLOCK_BELL.value(), .8F, 1.5F); Caminos.di(p, "saca"); } }
        float[] f = s.gesto.punto(); if (f == null) return;
        if (m.desde < 0) m.cara = p.getXRot() > 62 ? Direction.UP : p.getDirection().getOpposite();
        if (m.cara != null) { Vec3 o = Vec3.atCenterOf(b).add(Vec3.atLowerCornerOf(m.cara.getNormal()).scale(.55)).add(der(m.cara).scale((f[0] - 8) / 16)).add(arr(m.cara).scale((f[1] - 8) / 16)); p.serverLevel().sendParticles(p, ParticleTypes.WAX_ON, true, o.x, o.y, o.z, 1, 0, 0, 0, 0); }
        if (m.desde < 0) return; if (m.hasta > 0 && t(p) > m.hasta) { suelta(p, s, m); return; }
        // Donde cruza la mirada el plano de esa cara: vale aunque pase por al lado de la columna.
        Vec3 n = Vec3.atLowerCornerOf(m.cara.getNormal()), ojo = p.getEyePosition(), mira = p.getViewVector(1), plano = Vec3.atCenterOf(b).add(n.scale(.5)); double baja = mira.dot(n); if (baja > -.05) return; double lejos = plano.subtract(ojo).dot(n) / baja; if (lejos < 0 || lejos > 6) return;
        Vec3 v = ojo.add(mira.scale(lejos)).subtract(Vec3.atCenterOf(b)); double a = 8 + 16 * v.dot(der(m.cara)), c = 8 + 16 * v.dot(arr(m.cara)); boolean una = Double.isNaN(m.x); Da d = s.gesto.mira(una ? a : m.x, una ? c : m.y, a, c, t(p)); m.x = a; m.y = c; sigue(p, s, d);
    }
    private static Vec3 der(Direction c) { return Vec3.atLowerCornerOf((c.getAxis().isVertical() ? Direction.EAST : c.getCounterClockWise()).getNormal()); }
    private static Vec3 arr(Direction c) { return c.getAxis().isVertical() ? new Vec3(0, 0, c == Direction.UP ? -1 : 1) : new Vec3(0, 1, 0); }

    static void segundo(ServerPlayer p, int quieto, double anduvo) {
        Caminos.Suyo s = toca(p); if (s == null || s.gesto == null) return; long t = t(p);
        if (s.gesto.abandonado(t) || p.distanceToSqr(s.taller.getCenter()) > 24 * 24 || !pedestal(p, s.taller)) { s.gesto = null; s.taller = null; Caminos.di(p, "seenfrio"); Caminos.cuenta(p); return; }
        if (quieto > 0) sigue(p, s, s.gesto.hecho(Hecho.QUIETO, t)); if (s.gesto != null && anduvo > 0) sigue(p, s, s.gesto.camina(Math.min(12, anduvo), t));
    }

    /** Lo que pasa cerca mientras el gesto lo espera: un golpe, un ruido, una carrera. */
    static void pasa(ServerPlayer p, Hecho h) { Caminos.Suyo s = toca(p); if (s != null && s.gesto != null) sigue(p, s, s.gesto.hecho(h, t(p))); }
    static boolean espera(ServerPlayer p, Hecho h) { if (!DE.containsKey(p.getUUID())) return false; Caminos.Suyo s = toca(p); return s != null && s.gesto != null && s.gesto.ahora() != null && s.gesto.ahora().hecho == h; }

    private static void dice(ServerPlayer p, Caminos.Suyo s) { Receta.Paso x = s.gesto.ahora(); if (x != null) p.displayClientMessage(Component.translatable(clave(x.gesto.name(), x.hecho == null ? "" : x.hecho.name()), x.dice.isEmpty() ? "…" : x.dice, x.veces), true); }
    /** Cada hecho se pide con sus palabras; quedarse quieto es el de siempre. */
    static String clave(String gesto, String hecho) { return "codecinis.caminos.g." + (hecho.isEmpty() || hecho.equals("QUIETO") ? gesto : hecho).toLowerCase(Locale.ROOT); }
    /** Lo escrito y lo hecho por él se muestra, no se gasta. */
    private static boolean vuelve(String que) { return que.equals("#codecinis:pieza_propia") || que.equals("minecraft:writable_book"); }
    private static void granos(ServerPlayer p, BlockPos b) { p.serverLevel().sendParticles(ParticleTypes.WAX_ON, b.getX() + .5, b.getY() + 1.1, b.getZ() + .5, 5, .3, .1, .3, 0); }

    private static void sigue(ServerPlayer p, Caminos.Suyo s, Da d) {
        if (d == Da.NADA) return; if (d == Da.SIGUE) { Caminos.suena(p, SoundEvents.COPPER_HIT, .6F, 1); return; }
        granos(p, s.taller); Mano m = m(p); m.desde = -1; m.vio = -1; m.hasta = 0; Caminos.suena(p, d == Da.BIEN ? SoundEvents.NOTE_BLOCK_XYLOPHONE.value() : SoundEvents.NOTE_BLOCK_BASEDRUM.value(), .8F, .7F + .15F * s.gesto.paso());
        if (!s.gesto.termino()) { dice(p, s); Caminos.cuenta(p); return; }
        if (!p.getAbilities().instabuild && !gasta(p.getInventory(), s.gesto.receta)) { Caminos.di(p, "falta"); s.gesto = null; s.taller = null; Caminos.cuenta(p); return; }
        p.serverLevel().sendParticles(ParticleTypes.END_ROD, s.taller.getX() + .5, s.taller.getY() + 1.2, s.taller.getZ() + .5, 24, .25, .3, .25, .05); DE.remove(p.getUUID()); Caminos.gestoListo(p, s);
    }

    /** Todo o nada. Nunca una cosa con nombre. */
    private static boolean gasta(Inventory i, Receta r) {
        int[] quita = new int[i.getContainerSize()]; for (Receta.Paso x : r.pasos) { if (x.gesto != Receta.Gesto.PON || vuelve(x.que)) continue; int falta = x.cuantos; for (int k = 0; k < quita.length && falta > 0; k++) { ItemStack s = i.getItem(k); if (s.getCount() > quita[k] && !s.hasCustomHoverName() && Caminos.es(s, x.que)) { quita[k]++; falta--; k--; } } if (falta > 0) return false; }
        for (int k = 0; k < quita.length; k++) if (quita[k] > 0) i.removeItem(k, quita[k]); return true;
    }
}
