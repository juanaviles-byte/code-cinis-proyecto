package com.codecinis.maestro;

import com.codecinis.core.micelio.Vivero;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Lo sembrado en una Cama: dos lugares. No trabaja por tick: guarda cuánto faltaba y desde cuándo, y saca la cuenta al mirarla.
 * Lo plantado no es una criatura.
 */
public final class CamaBlockEntity extends BlockEntity {
    /** Los de la primera etapa del vivero, sin macetas. */
    public static final int LUGARES = Vivero.lugares(0, 0);
    private static final int MINUTO = 1200;

    static final class Lugar {
        /** -1 si está libre. */
        int hongo = -1, caracter;
        /** El que lo acompaña, si es una mezcla. */
        int otro = -1;
        /** El día en que estará lista una mezcla: dormir también cuenta. Cero, si no es una mezcla creciendo. */
        int alba;
        float faltan;
        boolean agua, abono;
        long desde;

        boolean libre() { return hongo < 0; }
        boolean listo() { return hongo >= 0 && faltan <= 0; }
        void vacia() {
            hongo = otro = -1;
            alba = 0;
            agua = abono = false;
            faltan = 0;
        }
    }

    private final Lugar[] lugares = new Lugar[LUGARES];

    public CamaBlockEntity(BlockPos p, BlockState s) {
        super(RegistroMaestro.CAMA_DATOS.get(), p, s);
        for (int i = 0; i < LUGARES; i++) lugares[i] = new Lugar();
    }

    Lugar lugar(int i) { return lugares[i]; }

    /** Lleva la cuenta hasta este momento. Se llama antes de mirar o cambiar cualquier cosa. */
    void alDia(long ahora) {
        for (Lugar l : lugares) {
            if (l.libre()) continue;
            l.faltan = Vivero.crece(l.faltan, Math.max(0, ahora - l.desde) / (float) MINUTO, l.agua, l.abono);
            if (l.alba > 0 && level != null && level.getDayTime() / 24000 >= l.alba) l.faltan = 0;
            if (l.faltan <= 0) l.alba = 0;
            // Los restos de una división no lo dejan esperando un tick de más.
            if (l.faltan < .5F / MINUTO) l.faltan = 0;
            l.desde = ahora;
        }
    }

    /** Falso si no queda lugar. */
    /** Dos brotes listos y distintos se vuelven uno: manda el primer lugar. Está al amanecer. Falso si no hay con qué. */
    boolean mezcla(long ahora, float minutos) {
        if (LUGARES < 2) return false;
        Lugar a = lugares[0], b = lugares[1];
        if (!a.listo() || !b.listo() || a.hongo == b.hongo || a.otro >= 0 || b.otro >= 0) return false;
        a.otro = b.hongo;
        b.vacia();
        a.faltan = Math.max(1, Math.min(Vivero.BROTA, minutos));
        a.agua = true;
        a.abono = false;
        a.desde = ahora;
        a.alba = level == null ? 0 : (int) (level.getDayTime() / 24000) + 1;
        setChanged();
        return true;
    }

    boolean siembra(int hongo, int otro, int caracter, long ahora) {
        if (!siembra(hongo, caracter, ahora)) return false;
        for (Lugar l : lugares) if (l.hongo == hongo && l.desde == ahora && l.faltan == Vivero.BROTA) l.otro = otro;
        return true;
    }

    boolean siembra(int hongo, int caracter, long ahora) {
        for (Lugar l : lugares) if (l.libre()) {
            l.hongo = hongo;
            l.otro = -1;
            l.caracter = caracter;
            l.faltan = Vivero.BROTA;
            l.agua = l.abono = false;
            l.desde = ahora;
            setChanged();
            return true;
        }
        return false;
    }

    /** Un balde riega los dos lugares. Falso si no había nada seco. */
    boolean riega() {
        boolean si = false;
        for (Lugar l : lugares) if (!l.libre() && !l.agua && !l.listo()) si = l.agua = true;
        if (si) setChanged();
        return si;
    }

    /** El abono va a uno solo, y una vez: crece el doble de rápido. */
    boolean abona() {
        for (Lugar l : lugares) if (!l.libre() && !l.abono && !l.listo()) {
            l.abono = true;
            setChanged();
            return true;
        }
        return false;
    }

    /** El primero que ya brotó, o -1. */
    int listo() {
        for (int i = 0; i < LUGARES; i++) if (lugares[i].listo()) return i;
        return -1;
    }

    /** Ticks hasta que valga la pena volver a mirarla, o -1 si nada está creciendo. */
    int espera() {
        float menos = Float.MAX_VALUE;
        for (Lugar l : lugares) if (!l.libre() && !l.listo() && l.agua) menos = Math.min(menos, l.faltan / (l.abono ? 2 : 1));
        return menos == Float.MAX_VALUE ? -1 : Math.max(1, Math.min(MINUTO, (int) Math.ceil(menos * MINUTO)));
    }

    /** Minutos de juego que faltan, o -1 si está libre. */
    public int minutos(int i) {
        Lugar l = lugares[i];
        return l.libre() ? -1 : (int) Math.ceil(l.faltan / (l.abono ? 2 : 1));
    }

    /** Cómo se ve ese lugar: 0 libre, 1 sembrado, 2 asoma, y de 3 en adelante ya brotó, según su hongo. */
    int seVe(int i) {
        Lugar l = lugares[i];
        return l.libre() ? 0 : l.listo() ? 3 + l.hongo : l.faltan > Vivero.BROTA / 2F ? 1 : 2;
    }

    boolean mojada() {
        for (Lugar l : lugares) if (!l.libre() && l.agua) return true;
        return false;
    }

    @Override protected void saveAdditional(CompoundTag t) {
        super.saveAdditional(t);
        t.putByte("v", (byte) 1);
        ListTag todos = new ListTag();
        for (Lugar l : lugares) {
            CompoundTag c = new CompoundTag();
            c.putByte("h", (byte) l.hongo);
            c.putByte("m", (byte) (l.otro + 1));
            if (l.alba > 0) c.putInt("n", l.alba);
            c.putByte("c", (byte) l.caracter);
            c.putFloat("f", l.faltan);
            c.putByte("a", (byte) ((l.agua ? 1 : 0) | (l.abono ? 2 : 0)));
            c.putLong("d", l.desde);
            todos.add(c);
        }
        t.put("l", todos);
    }

    @Override public void load(CompoundTag t) {
        super.load(t);
        ListTag todos = t.getList("l", Tag.TAG_COMPOUND);
        for (int i = 0; i < LUGARES; i++) {
            Lugar l = lugares[i];
            l.vacia();
            if (i >= todos.size()) continue;
            CompoundTag c = todos.getCompound(i);
            int h = c.getByte("h");
            if (h < 0 || h >= Hongo.CUANTOS) continue;
            l.hongo = h;
            l.alba = c.getInt("n");
            l.otro = c.getByte("m") - 1;
            if (l.otro >= Hongo.CUANTOS || l.otro == h) l.otro = -1;
            l.caracter = c.getByte("c");
            l.faltan = Math.max(0, Math.min(Vivero.BROTA, c.getFloat("f")));
            l.agua = (c.getByte("a") & 1) != 0;
            l.abono = (c.getByte("a") & 2) != 0;
            l.desde = c.getLong("d");
        }
    }
}
