package com.codecinis.maestro;

import com.codecinis.core.micelio.Ramas;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

/**
 * Los esbirros de un jugador. Va en lo que el juego guarda del jugador y conserva al morir. Es la única lista: nadie nace, muere
 * ni se cuenta fuera de aquí, y por eso no se repiten ni se pierden.
 */
public final class Colonia {
    /** Los que andan con el jugador a la vez. */
    public static final int TOPE = Ramas.PROPIOS;
    private static final String CLAVE = "codecinis_colonia";
    private static final byte VERSION = 1;

    private final List<Ficha> todos = new ArrayList<>(TOPE);
    /** Los que no se entienden o sobran: se guardan sin tocarlos. */
    private final ListTag ajenos = new ListTag();
    private int siguiente = 1;
    /** Ya recibió su primer esbirro, y ya recibió su Cama. Una sola vez en la vida del personaje. */
    boolean primero, cama;

    private static CompoundTag guardado(ServerPlayer p) {
        CompoundTag propio = p.getPersistentData();
        if (!propio.contains(Player.PERSISTED_NBT_TAG, Tag.TAG_COMPOUND)) propio.put(Player.PERSISTED_NBT_TAG, new CompoundTag());
        return propio.getCompound(Player.PERSISTED_NBT_TAG);
    }

    static Colonia lee(ServerPlayer p) {
        Colonia c = new Colonia();
        CompoundTag t = guardado(p).getCompound(CLAVE);
        c.siguiente = Math.max(1, t.getInt("sig"));
        c.primero = t.getBoolean("pri");
        c.cama = t.getBoolean("cam");
        for (Tag x : t.getList("e", Tag.TAG_COMPOUND)) {
            Ficha f = Ficha.lee((CompoundTag) x);
            if (f == null || c.todos.size() >= TOPE || c.busca(f.id) != null) {
                c.ajenos.add(x.copy());
                continue;
            }
            c.todos.add(f);
            c.siguiente = Math.max(c.siguiente, f.id + 1);
        }
        return c;
    }

    void guarda(ServerPlayer p) {
        CompoundTag t = guardado(p).getCompound(CLAVE);
        t.putByte("v", VERSION);
        t.putInt("sig", siguiente);
        t.putBoolean("pri", primero);
        t.putBoolean("cam", cama);
        ListTag l = new ListTag();
        for (Ficha f : todos) l.add(f.guarda());
        for (Tag x : ajenos) l.add(x.copy());
        t.put("e", l);
        guardado(p).put(CLAVE, t);
    }

    /** Suma uno. Nulo si ya andan todos los que pueden. */
    @Nullable
    Ficha suma(int hongo, int caracter, int etapa, int lecciones) {
        if (todos.size() >= TOPE) return null;
        Ficha f = new Ficha(siguiente++, hongo, caracter, etapa, lecciones);
        todos.add(f);
        return f;
    }

    /** Vuelve uno que ya existia, con lo suyo. Falso si no cabe. */
    boolean vuelve(Ficha f) {
        if (f == null || todos.size() >= TOPE || busca(f.id) != null) return false;
        todos.add(f);
        siguiente = Math.max(siguiente, f.id + 1);
        return true;
    }

    boolean quita(Ficha f) {
        return todos.remove(f);
    }

    @Nullable
    Ficha busca(int id) {
        for (Ficha f : todos) if (f.id == id) return f;
        return null;
    }

    /** Una copia de la lista: se puede quitar mientras se recorre. */
    public List<Ficha> todos() {
        return List.copyOf(todos);
    }

    public int cuantos() {
        return todos.size();
    }
}
