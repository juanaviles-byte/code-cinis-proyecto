package com.codecinis.maestro;

import com.codecinis.core.micelio.Vivero;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

/** Lo que las lecciones de esta clase miran y muestran. */
public final class Leccion41 {
    private Leccion41() { }
    public static final int TOPE = Colonia.TOPE;
    @org.jetbrains.annotations.Nullable public static net.minecraft.world.entity.LivingEntity uno(ServerPlayer p) { Esbirro r = null; for (Ficha f : Maestro.fichas(p)) { Esbirro c = Maestro.cuerpo(p, f.id); if (c != null && (r == null || f.caido())) r = c; } return r; }
    public static void come(ServerPlayer p, ItemStack s) { if (uno(p) instanceof Esbirro c) com.codecinis.mas.Practica.con(p, s, () -> Micelio.come(p, c)); }
    public static void descansa(ServerPlayer p) { Micelio.descansa(p); }
    /** La cama en ese momento: 0 vacia, 1 sembrada, 2 regada, 3 lista. */
    public static void muestra(ServerPlayer p, BlockPos b, int cual) {
        if (!(p.level().getBlockEntity(b) instanceof CamaBlockEntity c)) return; if (cual <= 1) for (int i = 0; i < CamaBlockEntity.LUGARES; i++) c.lugar(i).vacia(); if (cual == 1) c.siembra(1, 0, p.level().getGameTime()); if (cual == 2) { if (c.lugar(0).libre()) c.siembra(1, 0, p.level().getGameTime()); c.riega(); }
        if (cual == 3) brota(p, b); c.setChanged(); p.level().scheduleTick(b, p.level().getBlockState(b).getBlock(), 1); p.level().playSound(null, b, cual == 2 ? net.minecraft.sounds.SoundEvents.BUCKET_EMPTY : net.minecraft.sounds.SoundEvents.FUNGUS_PLACE, net.minecraft.sounds.SoundSource.BLOCKS, .8F, 1);
    }
    public static void pega(ServerPlayer p) { Maestro.pide(p, Maestro.Accion.ATACA); p.swing(net.minecraft.world.InteractionHand.MAIN_HAND, true); }
    public static void manda(ServerPlayer p) { Maestro.pide(p, Maestro.Accion.ORDENA); p.swing(net.minecraft.world.InteractionHand.MAIN_HAND, true); }
    public static void llama(ServerPlayer p) { Maestro.pide(p, Maestro.Accion.VUELVE); }
    public static int cuantos(ServerPlayer p) { return Maestro.fichas(p).size(); }
    /** 0 sigue, 1 cuida, 2 busca, 3 espera; -1 sin ninguno. */
    public static int orden(ServerPlayer p) { return Maestro.fichas(p).stream().findFirst().map(f -> f.orden).orElse(-1); }
    public static boolean caido(ServerPlayer p) { return Maestro.fichas(p).stream().anyMatch(Ficha::caido); }
    /** Cae el primero que esta de pie, a la vista. */
    public static void tumba(ServerPlayer p) { for (Ficha f : Maestro.fichas(p)) { Esbirro c = Maestro.cuerpo(p, f.id); if (c != null && !f.caido()) { Maestro.cae(c); return; } } }
    /** Mientras se aprende a levantarlo, no se muere. */
    public static void aguanta(ServerPlayer p) { for (Ficha f : Maestro.fichas(p)) if (f.caido() && f.queda < Vivero.CAIDO / 2) f.queda = Vivero.CAIDO; }
    public static void sana(ServerPlayer p) { for (Ficha f : Maestro.fichas(p)) { Esbirro c = Maestro.cuerpo(p, f.id); if (c != null && !f.caido()) c.setHealth(c.getMaxHealth()); } }
    public static void conHambre(ServerPlayer p) { for (Ficha f : Maestro.fichas(p)) { Esbirro c = Maestro.cuerpo(p, f.id); if (c != null && !f.caido()) { c.removeAllEffects(); c.estado(Esbirro.DE_PIE); c.yaSeEscondio = true; c.setHealth(Math.max(1, c.getMaxHealth() * .6F)); } } }
    public static Block cama() { return RegistroMaestro.CAMA.get(); }
    /** Una distinta de la que ya anda con el. */
    public static ItemStack espora(ServerPlayer p, int n) { int h = Maestro.fichas(p).stream().findFirst().map(f -> f.hongo).orElse(0); ItemStack s = HongoItem.de(RegistroMaestro.ESPORA, (h + 1) % Hongo.CUANTOS); s.setCount(n); return s; }
    /** 0 libre, 1 sembrada y seca, 2 regada, 3 lista. */
    public static int cama(ServerPlayer p, BlockPos b) { if (!(p.level().getBlockEntity(b) instanceof CamaBlockEntity c)) return 0; c.alDia(p.level().getGameTime()); return c.listo() >= 0 ? 3 : c.mojada() ? 2 : c.lugar(0).libre() ? 0 : 1; }
    /** Lo que afuera toma minutos, aqui pasa en un momento. */
    public static void brota(ServerPlayer p, BlockPos b) { if (!(p.level().getBlockEntity(b) instanceof CamaBlockEntity c)) return; for (int i = 0; i < CamaBlockEntity.LUGARES; i++) if (!c.lugar(i).libre()) c.lugar(i).faltan = 0; c.setChanged(); p.level().scheduleTick(b, p.level().getBlockState(b).getBlock(), 1); }
}
