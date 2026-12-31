package com.codecinis.core.viva;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;

/**
 * Lo que una clase dejó para después. Sin Minecraft. Dos vías que no se quitan el lugar: lo que pasa una vez, hasta
 * {@value #TOPE}, y lo que se repite, con nombre, hasta {@value #VUELTAS}.
 */
public final class Agenda {
    public static final int TOPE = 48, VUELTAS = 16;

    private record Tarea(long cuando, Runnable que) { }

    private static final class Vuelta {
        int cada;
        long cuando;
        BooleanSupplier que;
        boolean otra;
    }

    private final List<Tarea> tareas = new ArrayList<>(2);
    private final Map<String, Vuelta> vueltas = new LinkedHashMap<>(4);
    /** Sube al olvidar todo: así lo que quedaba de ese mismo tick tampoco pasa. */
    private int vida;

    /** Falso si no cabe: entonces no va a pasar. */
    public boolean despues(long ahora, int ticks, Runnable que) {
        return tareas.size() < TOPE && tareas.add(new Tarea(ahora + Math.max(1, ticks), que));
    }

    /**
     * Cada tantos ticks, hasta que devuelva falso. Con un nombre que ya corre no se suma otra: cambia lo que hace, sin atrasar la
     * próxima. Falso solo si ya hay {@value #VUELTAS} nombres distintos.
     */
    public boolean cada(long ahora, String nombre, int ticks, BooleanSupplier que) {
        Vuelta v = vueltas.get(nombre);
        int n = Math.max(1, ticks);
        if (v == null) {
            if (vueltas.size() >= VUELTAS) return false;
            vueltas.put(nombre, v = new Vuelta());
            v.cuando = ahora + n;
        }
        v.cuando = Math.min(v.cuando, ahora + n);
        v.cada = n;
        v.que = que;
        v.otra = true;
        return true;
    }

    public boolean corre(String nombre) { return vueltas.containsKey(nombre); }
    public void corta(String nombre) { vueltas.remove(nombre); }

    public void olvida() {
        tareas.clear();
        vueltas.clear();
        vida++;
    }

    public void tick(long ahora) {
        int esta = vida;
        if (!tareas.isEmpty()) {
            List<Tarea> ya = null;
            for (int i = 0; i < tareas.size(); ) {
                if (tareas.get(i).cuando > ahora) {
                    i++;
                    continue;
                }
                if (ya == null) ya = new ArrayList<>(2);
                ya.add(tareas.remove(i));
            }
            if (ya != null) for (Tarea x : ya) {
                if (vida != esta) return;
                x.que.run();
            }
        }
        if (vueltas.isEmpty() || vida != esta) return;
        List<Map.Entry<String, Vuelta>> ya = null;
        for (Map.Entry<String, Vuelta> e : vueltas.entrySet()) {
            if (e.getValue().cuando > ahora) continue;
            if (ya == null) ya = new ArrayList<>(2);
            ya.add(Map.entry(e.getKey(), e.getValue()));
        }
        if (ya != null) for (Map.Entry<String, Vuelta> e : ya) {
            if (vida != esta) return;
            Vuelta v = e.getValue();
            // Otra cosa de este mismo tick pudo cortarla.
            if (vueltas.get(e.getKey()) != v) continue;
            v.cuando = Long.MAX_VALUE;
            v.otra = false;
            boolean sigue = v.que.getAsBoolean();
            // Si se volvió a pedir desde adentro, sigue aunque esta vez haya dicho que no.
            if (!sigue && !v.otra) vueltas.remove(e.getKey(), v);
            else v.cuando = Math.min(v.cuando, ahora + v.cada);
        }
    }
}
