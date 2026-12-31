package com.codecinis.cuerpos;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

/**
 * Quién puede tomar otro cuerpo y con qué lo paga. Una clase que quiera cuerpos entrega la suya en {@link Cuerpos#suma}; el
 * resto de este paquete no sabe de clases. Todo se llama en el servidor.
 */
public interface Fuente {
    /** Le toca y tiene lo necesario encima, para empezar. */
    boolean puede(ServerPlayer jugador);
    /** Le sigue tocando. Si deja de ser cierto a mitad, vuelve a su cuerpo. Se mira en cada tick. */
    boolean sigue(ServerPlayer jugador);
    int brasa(ServerPlayer jugador);
    void gastaBrasa(ServerPlayer jugador, int cuanta);
    /** Puñados que nadie usa ahora. */
    int libres(ServerPlayer jugador);
    /** El cuerpo ocupa ahora esa cantidad en total; 0 al soltarla. */
    void ocupa(ServerPlayer jugador, int punados);
    /** Lo echaron del cuerpo: se rompió la costra o se acabó la arena. */
    void rompe(ServerPlayer jugador);
    /** A quién puede herir lo que alcanza a varios. */
    boolean enemigo(ServerPlayer jugador, LivingEntity ser);
}
