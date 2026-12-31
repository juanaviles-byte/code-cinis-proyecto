package com.codecinis.core.monstruos;

import static com.codecinis.core.monstruos.Verbo.*;
import java.util.*;

/**
 * Cómo improvisa: junta lo que hay alrededor, lo que recuerda y lo que se acaba de ver, y de ahí sale un gesto. Sin Minecraft: el
 * servidor y la simulación usan lo mismo.
 */
public final class Elige {
    /** Lo último que se vio cerca de un jugador, para no repetir. */
    public static final class Visto { private final int[] v = {-1, -1, -1}; public void suma(int verbo) { v[2] = v[1]; v[1] = v[0]; v[0] = verbo; } public int ultimo() { return v[0]; } boolean hace(int verbo) { return v[1] == verbo || v[2] == verbo; } }
    public record Sale(int verbo, int cosa, int mana, int cierre) { }

    private static final int[] PESO = new int[Cosa.CUANTAS];
    static { Arrays.fill(PESO, 3); for (Cosa c : Cosa.values()) PESO[c.ordinal()] = switch (c) { case SOLO -> 2; case CAIDO, TRUENO -> 14; case GOLPE, CAMPANA, RUIDO -> 10; case COSA, JUGADOR -> 6; case PUERTA, FUEGO, IGUAL, ANIMAL, OTRO, CULTIVO, TELA, CAMA, COFRE -> 5; case PARED, TRONCO, TECHO -> 2; default -> 3; }; }

    private Elige() { }

    /** Con lo que recuerda, algunas cosas ya no son lo mismo. Nulo: se porta como siempre. */
    static Verbo[] conRecuerdo(Recuerdo r, Cosa c) {
        return switch (r) {
            case FUEGO -> c == Cosa.FUEGO || c == Cosa.LUZ ? new Verbo[] {ENCOGE, TAPA, ESCONDE} : null;
            case AGUA -> c == Cosa.LLUVIA || c == Cosa.AGUA ? new Verbo[] {TIRITA, SACUDE, ENCOGE} : c == Cosa.FUEGO ? new Verbo[] {CALIENTA, TIRITA} : null;
            case CAYO_OTRO -> c == Cosa.IGUAL ? new Verbo[] {TOCA, MIRA, INCLINA} : c == Cosa.SOLO ? new Verbo[] {MIRA, ESCUCHA} : null;
            case FLECHA -> c == Cosa.JUGADOR ? new Verbo[] {ENCOGE, ESCONDE, TAPA} : null;
            case CAIDA -> c == Cosa.ALTURA ? new Verbo[] {TIRITA, INCLINA, ENCOGE} : null;
            case ANIMAL -> c == Cosa.ANIMAL ? new Verbo[] {ENCOGE, TAPA, QUIETO} : null;
            case PUERTA -> c == Cosa.PUERTA ? new Verbo[] {GOLPETEA, PISOTEA, ESCUCHA} : null;
            case LUZ -> c == Cosa.LUZ || c == Cosa.SOL ? new Verbo[] {TAPA, ESCONDE} : null;
            case GOLPE_DERECHA, GOLPE_IZQUIERDA, GOLPE_ATRAS -> c == Cosa.JUGADOR || c == Cosa.GOLPE ? new Verbo[] {ESCONDE, ENCOGE, RASCA} : null;
            case TRUENO -> c == Cosa.LLUVIA || c == Cosa.TRUENO ? new Verbo[] {ENCOGE, TAPA, TIRITA} : null;
            case SE_LE_ESCAPO -> c == Cosa.PUERTA || c == Cosa.SOLO ? new Verbo[] {ESCUCHA, EMPINA, HUELE} : null;
            case COSA -> c == Cosa.COSA || c == Cosa.JUGADOR ? new Verbo[] {ESCONDE, CUENTA} : null;
            case CAMPANA -> c == Cosa.RUIDO || c == Cosa.CAMPANA ? new Verbo[] {ESCUCHA, TAPA} : null;
            default -> null;
        };
    }

    /**
     * @param hay un bit por {@link Cosa}; @param peleando con alguien en la mira hace menos, y nada que lo entretenga; @param otra la maña que aprendió con la fama, o nulo
     * @return nulo si esta vez no hace nada
     */
    public static Sale elige(Quien q, int hay, int recuerdo, int verboAnterior, int cosaAnterior, Visto visto, boolean peleando, Quien.Mana otra, Random azar) {
        Recuerdo r = Recuerdo.de(recuerdo); hay |= 1;
        int urgente = hay & (1 << Cosa.CAIDO.ordinal() | 1 << Cosa.TRUENO.ordinal() | 1 << Cosa.GOLPE.ordinal() | 1 << Cosa.CAMPANA.ordinal() | 1 << Cosa.RUIDO.ordinal());
        if (urgente == 0 && azar.nextInt(100) >= (peleando ? 30 : hay == 1 ? 55 : 85)) return null;
        // lo que acaba de pasar manda: primero se contesta eso, y solo si no sale nada distinto se mira lo demás
        int todo = hay;
        for (int prueba = 0; prueba < 10; prueba++) {
            hay = urgente != 0 && prueba < 6 ? urgente : todo;
            int total = 0; for (int i = 0; i < PESO.length; i++) if ((hay >> i & 1) != 0) total += peso(q, i, r, cosaAnterior);
            int k = azar.nextInt(total), c = 0; for (; ; c++) if ((hay >> c & 1) != 0 && (k -= peso(q, c, r, cosaAnterior)) < 0) break;
            Cosa cosa = Cosa.de(c); int mana = 0, verbo; Verbo[] cambia = conRecuerdo(r, cosa);
            for (int m = 0; m < 2; m++) if (cambia == null && q.manas[m].cuando() == cosa && azar.nextInt(100) < 55) mana = m + 1;
            if (mana == 0 && otra != null && cambia == null && otra.cuando() == cosa && azar.nextInt(100) < 60) mana = 3;
            if (mana > 0) verbo = (mana == 3 ? otra : q.manas[mana - 1]).verbo().ordinal(); else { Verbo[] v = cambia != null ? cambia : cosa.salen(); verbo = v[azar.nextInt(v.length)].ordinal(); }
            if (verbo == verboAnterior || verbo == visto.ultimo() || (prueba < 4 || prueba > 5 && prueba < 8) && visto.hace(verbo)) continue;
            if (peleando && (verbo == INCLINA.ordinal() || verbo == QUIETO.ordinal() || verbo == CUENTA.ordinal())) continue;
            visto.suma(verbo); return new Sale(verbo, c, mana, azar.nextInt(4));
        }
        return null;
    }
    private static int peso(Quien q, int c, Recuerdo r, int anterior) {
        int p = PESO[c] * 4; if (q.manas[0].cuando().ordinal() == c || q.manas[1].cuando().ordinal() == c) p *= 2; if (conRecuerdo(r, Cosa.de(c)) != null) p *= 2; if (c == anterior) p /= 4; return Math.max(1, p);
    }
}
