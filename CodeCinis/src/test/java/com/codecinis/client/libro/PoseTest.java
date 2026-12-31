package com.codecinis.client.libro;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Cuándo se dibuja la hoja que pasa, y cómo se arrima el libro. */
class PoseTest {
    /** Lo que `LiveBook` le da a un libro Cerrado: se abre a medias. */
    private static final float CERRADO = 0.72F;

    @Test
    void enCerradoPasarUnaHojaSeVe() {
        assertTrue(Pose.leafShows(0.5F, CERRADO, CERRADO), "Abierto hasta donde llega un libro Cerrado, la hoja se dibuja");
        assertTrue(Pose.leafShows(0, CERRADO, CERRADO), "Desde el primer instante");
        assertFalse(Pose.leafShows(-1, CERRADO, CERRADO), "Si no pasa ninguna hoja, no hay hoja");
        assertFalse(Pose.leafShows(0.5F, 0.3F, CERRADO), "Todavía abriéndose, no");
    }

    @Test
    void conElLibroAbiertoDelTodoSigueIgualQueAntes() {
        assertTrue(Pose.leafShows(0.5F, 1, 1));
        assertFalse(Pose.leafShows(0.5F, 0.9F, 1), "Igual que antes: tiene que estar abierto más del 90 %");
        assertFalse(Pose.leafShows(0.5F, CERRADO, 1), "Un libro que se abre del todo no muestra la hoja a medio abrir");
        assertTrue(new Pose().openLimit == 1, "Quien no diga nada (el muestrario, el libro de otro) se abre del todo");
    }

    /** Corrección del 26-12-2026: el libro ya no se entibia. Se arrima: cambia de lugar, no de color ni de brillo. */
    @Test
    void arrimarseEsSoloLugarYVuelve() {
        Actor actor = new Actor();
        Pose rest = actor.pose(1, new Pose());
        assertEquals(0, rest.near, "En su lugar");
        actor.nearTarget = 1;
        for (int tick = 0; tick < 30; tick++) {
            actor.tick();
        }
        Pose near = actor.pose(1, new Pose());
        assertEquals(1, near.near, "Se arrima en poco más de un segundo");
        assertEquals(rest.ember, near.ember, "No cambia el brillo de sus puntadas");
        assertEquals(rest.dull, near.dull, "Ni se apaga ni se enciende");
        actor.nearTarget = 0;
        actor.tick();
        float slow = actor.pose(1, new Pose()).near;
        for (int tick = 0; tick < 30; tick++) {
            actor.tick();
        }
        assertEquals(0, actor.pose(1, new Pose()).near, "Y vuelve a su lugar");
        // Cuando niega que se había arrimado, vuelve más rápido.
        actor.nearTarget = 1;
        for (int tick = 0; tick < 30; tick++) {
            actor.tick();
        }
        actor.nearTarget = 0;
        actor.nearBack = 0.12F;
        actor.tick();
        assertTrue(actor.pose(1, new Pose()).near < slow, "Negándolo se aparta más rápido");
    }
}
