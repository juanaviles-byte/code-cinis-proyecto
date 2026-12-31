package com.codecinis.core.tumba;

import java.util.Map;
import java.util.function.IntFunction;

/** Decide qué tumba se ve. No conoce Minecraft ni toca objetos. */
public final class EleccionTumba {
    public static final String SIN_CLASE = "sin_clase";
    public static final String CUBIERTA = "cubierta";

    /** {@code gema} y {@code canto} son colores; {@code ficha} es {@code null} cuando se dibuja la lápida original. */
    public record Vista(FichaTumba ficha, int gema, int canto) {
        public static final Vista ORIGINAL = new Vista(null, 0xFFFFFF, ColorPilar.CANTO);

        public boolean original() {
            return ficha == null;
        }
    }

    private EleccionTumba() {
    }

    /**
     * @param nombre de número de clase a nombre interno; {@code null} si no la conoce
     * @param dueno  si quien mira es quien murió
     */
    public static Vista elige(MarcaTumba marca, boolean dueno, IntFunction<String> nombre, Map<String, FichaTumba> lista) {
        FichaTumba base = lista.get(SIN_CLASE);
        if (marca == null || base == null) return Vista.ORIGINAL;
        if (marca.clase() == MarcaTumba.NINGUNA) return new Vista(base, base.color(), ColorPilar.CANTO);
        String id = nombre.apply(marca.clase());
        FichaTumba ficha = id == null ? null : lista.get(id);
        // Una clase sin dibujo propio todavía: la sencilla, con la gema de sus pilares.
        if (ficha == null) return new Vista(base, ColorPilar.deMascara(marca.pilares()), canto(marca, nombre, lista));
        if (ficha.cubierta() && !dueno) {
            FichaTumba tapada = lista.get(CUBIERTA);
            return tapada == null ? new Vista(base, base.color(), ColorPilar.CANTO) : new Vista(tapada, 0xFFFFFF, ColorPilar.CANTO);
        }
        return new Vista(ficha, ficha.color(), canto(marca, nombre, lista));
    }

    /** El canto de la placa recuerda la clase anterior. Si esa era reservada, no se dice nada. */
    private static int canto(MarcaTumba marca, IntFunction<String> nombre, Map<String, FichaTumba> lista) {
        String antes = marca.origen() == MarcaTumba.NINGUNA ? null : nombre.apply(marca.origen());
        FichaTumba ficha = antes == null ? null : lista.get(antes);
        return ficha == null || ficha.cubierta() ? ColorPilar.CANTO : ficha.color();
    }

    /** Tamaño del nombre, en bloques por píxel de letra. El tope es el que ya usa la lápida de hoy. */
    public static float escala(int anchoTexto, float anchoPlaca) {
        return anchoTexto <= 0 ? 0.02F : Math.min(0.02F, anchoPlaca / 16F / anchoTexto);
    }
}
