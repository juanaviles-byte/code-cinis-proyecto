package com.codecinis.story;

import com.codecinis.core.PageMark;
import org.jetbrains.annotations.Nullable;

/** Las reglas de las misiones 1 y 2 que se pueden decidir sin el juego: qué desenlace toca y qué mancha trae la página. */
public final class MissionRules {
    /** Avance de la misión 1, por bits: apagó algo que humeaba; juntó ceniza en un frasco; el fuego no dejó nada humeando. */
    public static final int PUT_OUT = 1;
    public static final int ASH = 2;
    public static final int NOTHING_SMOKED = 4;
    /** Paso de la misión 1 en que ya vio al lobo echado. Los pasos 1 a 3 son las marcas del rastro. */
    public static final int WOLF_SEEN = 4;
    /**
     * La luz que da el fuego de las misiones: ninguna. Cada llama con luz obliga a recalcular la luz al nacer y al apagarse,
     * y el primer estallido pone unas 250. La llama se dibuja con brillo propio, así que se ve igual de noche; solo deja de
     * iluminar el pasto de alrededor.
     */
    public static final int FIRE_LIGHT = 0;

    /** Los desenlaces de «La Mano que Estalló», en el orden de la historia. */
    public enum FirstEnd {
        QUEDARSE(PageMark.BARRO),
        ALEJARSE(PageMark.HOLLIN),
        RECOGER(PageMark.CENIZA);

        private final PageMark mark;

        FirstEnd(PageMark mark) {
            this.mark = mark;
        }

        /** La mancha con que llega Rocío. */
        public PageMark mark() {
            return mark;
        }
    }

    /** Los desenlaces de «La Maleza que Respira», en el orden de la historia. */
    public enum SecondEnd {
        QUEMAR(PageMark.HOLLIN),
        SANAR(PageMark.SAVIA),
        SEMBRAR(PageMark.ESPINAS);

        private final PageMark mark;

        SecondEnd(PageMark mark) {
            this.mark = mark;
        }

        /** La mancha con que llega Raíz. */
        public PageMark mark() {
            return mark;
        }
    }

    private MissionRules() {
    }

    /**
     * El jugador ya vio al lobo y se alejó. Si juntó ceniza, se la llevó; si apagó lo que humeaba (o no quedó nada que
     * apagar) y nunca se le acercó, se fue sin apurarlo. Si no hizo ninguna de las dos cosas, la misión sigue abierta.
     * Quedarse no se decide aquí: ocurre cuando el lobo come.
     */
    @Nullable
    public static FirstEnd onLeaving(int progress, boolean approached) {
        if ((progress & ASH) != 0) {
            return FirstEnd.RECOGER;
        }
        return !approached && (progress & (PUT_OUT | NOTHING_SMOKED)) != 0 ? FirstEnd.ALEJARSE : null;
    }

    /**
     * Si toca intentar que empiece la misión 2. No es por tiempo: es cuando el jugador entra a un bosque, o cuando amanece
     * un día nuevo y sigue en uno. La primera vez que se le mira después de entrar al mundo cuenta como entrar.
     *
     * @param wasInForest si estaba en un bosque la vez anterior que se miró
     * @param lastDay el día del mundo la vez anterior
     */
    public static boolean secondChance(boolean inForest, boolean wasInForest, long day, long lastDay) {
        return inForest && (!wasInForest || day != lastDay);
    }

    /** El rastro se puede encontrar en cualquier orden: el paso nunca retrocede. */
    public static int step(int current, int found) {
        return Math.max(current, found);
    }
}
