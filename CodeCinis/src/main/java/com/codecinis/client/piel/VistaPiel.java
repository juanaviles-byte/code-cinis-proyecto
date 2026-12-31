package com.codecinis.client.piel;

import com.codecinis.core.piel.Arma;
import com.codecinis.core.piel.Armadura;
import java.util.function.Function;
import net.minecraft.world.entity.player.Player;

/**
 * Lo único que el dibujo necesita saber de un jugador. Quien integra conecta {@link #DE} con los datos sincronizados.
 *
 * @param cubre   de 0 a 1: cuánta piel está puesta sobre la completa de esa armadura
 * @param arma    nada si no hay
 * @param crece   de 0 a 1: el arma saliendo del brazo
 * @param alRojo  venas blancas
 * @param estira  cuántas veces su largo mide la hoja de la espada; uno es lo normal
 * @param giro    cuánto giró la punta del taladro
 */
public record VistaPiel(Armadura armadura, float cubre, Arma arma, float crece, boolean alRojo, float estira, float giro) {
    public static final VistaPiel NADA = new VistaPiel(Armadura.CENIDA, 0, null, 0, false);

    /** Sin ningún gesto en curso. */
    public VistaPiel(Armadura armadura, float cubre, Arma arma, float crece, boolean alRojo) { this(armadura, cubre, arma, crece, alRojo, 1, 0); }

    public static Function<Player, VistaPiel> DE = p -> NADA;
}
