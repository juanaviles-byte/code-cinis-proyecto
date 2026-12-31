package com.codecinis.maestro;

import com.codecinis.core.micelio.Crianza;
import com.codecinis.core.micelio.Dieta;
import com.codecinis.core.micelio.Ramas;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;

/**
 * Lo que se guarda de un esbirro. Es lo único que existe de verdad: la criatura del mundo es solo su cuerpo y no se guarda.
 * Trae desde ya los campos de lo que viene después; lo que no conoce lo conserva tal cual. Solo números, sin textos.
 */
public final class Ficha {
    /** Versión del formato. */
    static final byte VERSION = 1;
    /** Las órdenes. Se guardan por número: lo nuevo va al final. */
    public static final int SIGUE = 0, CUIDA = 1, BUSCA = 2, ESPERA = 3;
    private static final byte NADA = -1;

    private final CompoundTag t;
    public final int id;
    /** El hongo que lo acompaña si nació de una mezcla, o −1. */
    public int otro = -1;
    public int hongo, caracter, etapa, lecciones, rama, orden;
    /** Cuánto se ve de grande: 0 normal, 1 grande, 2 enorme. Las fichas viejas parten en normal. */
    public int porte;
    public float vida;
    /** Pasos que le quedan caído; cero si está en pie. Dónde cayó, y en qué mundo: el número de su nombre. */
    public int queda, mundo;
    public BlockPos cayo = BlockPos.ZERO;
    /** Donde le dijeron que se quedara, y en que mundo. Se guarda: ahi sigue aunque su jugador se vaya lejos o salga. */
    public BlockPos puesto;
    public int puestoEn;
    /** El día de su última lección y cuántas lleva ese día. */
    int dia = -1, hoy;

    /** Uno nuevo. */
    Ficha(int id, int hongo, int caracter, int etapa, int lecciones) {
        this.id = id;
        this.hongo = hongo;
        this.caracter = caracter;
        this.etapa = etapa;
        this.lecciones = lecciones;
        rama = Ramas.SIN;
        vida = vidaEntera();
        t = new CompoundTag();
        // Lo que todavía no se usa, para que un esbirro de hoy sirva mañana.
        t.putByte("ac", NADA);
        t.putByteArray("mg", new byte[] {NADA, NADA});
        t.putByteArray("hb", new byte[] {NADA, NADA, NADA});
        t.putByte("cm", NADA);
        t.putByte("do", NADA);
        t.putByteArray("cr", new Crianza().guarda());
        t.putByteArray("di", new Dieta().guarda());
        t.putByteArray("co", new byte[] {NADA, NADA, NADA, NADA});
        t.putByte("es", (byte) 0);
        t.putByteArray("li", new byte[8]);
    }

    private Ficha(CompoundTag de) {
        t = de.copy();
        id = t.getInt("id");
        hongo = dentro(t.getByte("hg"), Hongo.CUANTOS);
        otro = t.getByte("mz") - 1;
        if (otro >= Hongo.CUANTOS || otro == hongo) otro = -1;
        caracter = Math.max(0, t.getByte("ca"));
        // Jugando llegan hasta Joven. El Adulto solo viene en la partida preparada.
        etapa = dentro(t.getByte("et"), Ramas.ADULTO + 1);
        lecciones = Math.max(0, t.getByte("le"));
        rama = t.getByte("ra");
        orden = dentro(t.getByte("or"), ESPERA + 1);
        porte = dentro(t.getByte("tm"), HongosGrandes.CRECE.length);
        float v = t.getFloat("vi");
        vida = v > 0 && v <= vidaEntera() ? v : vidaEntera();
        queda = Math.max(0, t.getInt("qu"));
        mundo = t.getInt("mu");
        cayo = BlockPos.of(t.getLong("cy"));
        if (t.contains("pt")) { puesto = BlockPos.of(t.getLong("pt")); puestoEn = t.getInt("pm"); }
        dia = t.getInt("dia");
        hoy = t.getByte("hoy");
    }

    static Ficha lee(CompoundTag de) {
        return de.contains("id", Tag.TAG_INT) ? new Ficha(de) : null;
    }

    private static int dentro(int n, int tope) {
        return n < 0 || n >= tope ? 0 : n;
    }

    CompoundTag guarda() {
        t.putByte("v", VERSION);
        t.putInt("id", id);
        t.putByte("hg", (byte) hongo);
        t.putByte("mz", (byte) (otro + 1));
        t.putByte("ca", (byte) caracter);
        t.putByte("et", (byte) etapa);
        t.putByte("le", (byte) lecciones);
        t.putByte("ra", (byte) rama);
        t.putByte("or", (byte) orden);
        t.putByte("tm", (byte) porte);
        t.putFloat("vi", vida);
        t.putInt("qu", queda);
        t.putInt("mu", mundo);
        t.putLong("cy", cayo.asLong());
        if (puesto != null) { t.putLong("pt", puesto.asLong()); t.putInt("pm", puestoEn); } else { t.remove("pt"); t.remove("pm"); }
        t.putInt("dia", dia);
        t.putByte("hoy", (byte) hoy);
        return t.copy();
    }

    public boolean caido() {
        return queda > 0;
    }

    public float[] numeros() {
        return Ramas.numeros(etapa, rama);
    }

    public float vidaEntera() {
        return Ramas.numeros(etapa, rama)[0];
    }

    /** Una lección. Valen dos al día. Devuelve 0 si hoy ya no aprende, 1 si aprendió y 2 si además creció. */
    int aprende(int hoyEs) {
        if (etapa >= Ramas.JOVEN) return 0;
        if (dia != hoyEs) {
            dia = hoyEs;
            hoy = 0;
        }
        if (hoy >= Ramas.POR_DIA) return 0;
        hoy++;
        lecciones++;
        if (!Ramas.puede(etapa, lecciones)) return 1;
        etapa++;
        lecciones = 0;
        vida = vidaEntera();
        return 2;
    }
}
