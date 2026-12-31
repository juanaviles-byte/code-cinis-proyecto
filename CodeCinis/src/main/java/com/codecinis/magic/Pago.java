package com.codecinis.magic;

import com.codecinis.aprende.Aprende;
import com.codecinis.book.*;
import com.codecinis.core.*;
import com.codecinis.memoria.Memoria;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.world.phys.Vec3;

/**
 * Como se paga la Deuda. Con actos: ayudar a la gente, cuidar un lugar, cumplir la palabra o reparar una falta la bajan, sin tope;
 * cada uno tiene ya su propio ritmo. Y con Brasa: agachado y quieto junto al fuego, con el libro guardado, la propia se va a las
 * llamas y la Deuda baja. Cuesta {@value #CUESTA} de Brasa por cada una y hasta {@value #POR_DIA} al dia, la mitad de lo que se puede contraer:
 * vivir debiendo se nota. Mientras se paga, el fuego no devuelve Brasa. Lo llama la comprobacion de cada segundo.
 */
public final class Pago {
    public static final int CUESTA = 4, POR_DIA = 20; private static final int ESPERA = 2;
    /** Lo que baja cada acto. */ public static final int CUIDADO = 4, AYUDA = 5, PALABRA = 6, REPARA = 8;
    private static final class E { int van; Vec3 donde = Vec3.ZERO; boolean dijo; }
    private static final Map<UUID, E> EN = new HashMap<>();
    private Pago() { }
    public static void olvida(UUID u) { EN.remove(u); }
    /** Lo que todavia se puede pagar hoy. */
    public static int queda(ServerPlayer p) { return Math.max(0, POR_DIA - CodeCinisColecciones.get(p.server).of(p.getUUID()).paidDebt(Memoria.dia(p.server))); }
    private static void di(ServerPlayer p, String c, Object... q) { p.displayClientMessage(Component.translatable("codecinis.pago." + c, q), true); }

    /** Hizo algo por alguien, o por un lugar. */
    public static void acto(ServerPlayer p, int cuanto) {
        p.getCapability(PlayerDataEvents.DATA).ifPresent(d -> { if (d.debt() <= 0) return; d.setDebt(d.debt() - cuanto, d.debtExpiry()); BookSync.send(p); com.codecinis.lugares.Lugares.avisa(p, d.debt() == 0 ? "codecinis.pago.listo" : "codecinis.pago.acto");
            p.serverLevel().sendParticles(new DustParticleOptions(new org.joml.Vector3f(.42F, .42F, .45F), 1.1F), p.getX(), p.getY(1), p.getZ(), 8, .3, .25, .3, 0); p.playNotifySound(SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, .6F, .8F); });
    }
    /** Esta en posicion de pagar: antes de buscar el fuego, que es lo que cuesta. */
    public static boolean quiere(ServerPlayer p, CodeCinisPlayerData d) {
        if (d.debt() <= 0 || !p.isShiftKeyDown() || !p.onGround() || p.isSpectator() || !p.isAlive() || BookLooks.abierto(p) || Fights.recent(p) || com.codecinis.grimorios.Combate.jugando(p.getUUID())) { EN.remove(p.getUUID()); return false; }
        E e = EN.computeIfAbsent(p.getUUID(), u -> new E()); if (e.donde.distanceToSqr(p.position()) > .04) { e.donde = p.position(); e.van = 0; e.dijo = false; } return true;
    }
    /** Un segundo junto al fuego. Verdadero si pago: ese segundo el fuego no devuelve nada. */
    public static boolean segundo(ServerPlayer p, CodeCinisPlayerData d, BlockPos fuego) {
        E e = EN.get(p.getUUID()); if (e == null || e.dijo || ++e.van < ESPERA) return false; long ahora = p.level().getGameTime();
        if (queda(p) <= 0) { e.dijo = true; di(p, "tope"); return false; } if (d.emberAt(ahora) < CUESTA) { e.dijo = true; di(p, "sin"); return false; }
        CodeCinisColecciones todo = CodeCinisColecciones.get(p.server); d.spendEmber(CUESTA, ahora); d.setDebt(d.debt() - 1, d.debtExpiry()); todo.of(p.getUUID()).addPaidDebt(Memoria.dia(p.server), 1); todo.setDirty(); Aprende.hizo(p, "paga");
        // La Brasa va del jugador al fuego, y de las llamas se suelta la ceniza.
        ServerLevel l = p.serverLevel(); Vec3 a = p.position().add(0, .9, 0), b = Vec3.atCenterOf(fuego); for (int i = 1; i <= 7; i++) { Vec3 v = a.lerp(b, i / 7.0); l.sendParticles(new DustParticleOptions(new org.joml.Vector3f(1, .5F, .12F), .9F), v.x, v.y, v.z, 1, .04, .04, .04, 0); } l.sendParticles(new DustParticleOptions(new org.joml.Vector3f(.42F, .42F, .45F), 1.1F), b.x, b.y + .6, b.z, 5, .18, .25, .18, 0);
        l.playSound(null, fuego, SoundEvents.CAMPFIRE_CRACKLE, SoundSource.PLAYERS, .8F, .8F);
        if (d.debt() == 0) { e.dijo = true; di(p, "listo"); l.playSound(null, p.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1, .8F); } else di(p, "va", d.debt(), queda(p)); return true;
    }
}
