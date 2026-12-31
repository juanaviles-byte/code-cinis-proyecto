package com.codecinis.soberano;

import net.minecraft.server.level.ServerPlayer;

/**
 * Lo único que esta clase necesita saber del resto del mod. Quien integra lo implementa una vez, sobre sus propios datos,
 * y lo entrega en {@link Soberano#enchufa}. Todo se llama en el servidor.
 */
public interface Enchufe {
    boolean esSoberano(ServerPlayer jugador);
    /** De 0, Ascua, a 4, Ceniza Eterna. */
    int rango(ServerPlayer jugador);
    int brasa(ServerPlayer jugador);
    void gastaBrasa(ServerPlayer jugador, int cuanta);
    /** El libro está con su dueño y no en su altar. Sin él no hay corte ni avisos. */
    boolean tieneLibro(ServerPlayer jugador);
    /** La grieta guardada, de 0 a 100: un byte. */
    int grieta(ServerPlayer jugador);
    void guardaGrieta(ServerPlayer jugador, int grieta);
    /** Día del mundo en que engañó a la muerte por última vez, o −1. */
    int diaDelEngano(ServerPlayer jugador);
    void guardaDiaDelEngano(ServerPlayer jugador, int dia);
}
