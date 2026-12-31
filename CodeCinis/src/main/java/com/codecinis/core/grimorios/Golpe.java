package com.codecinis.core.grimorios;

import java.util.*;

/**
 * Un conjuro de los que se anuncian. Se dibuja en el suelo antes de caer, y quien salga a tiempo de su forma no lo recibe.
 * Las medidas van en bloques y los tiempos en ticks. Sin Minecraft: la prueba de equilibrio usa esta misma clase.
 */
public record Golpe(String clave, Forma forma, float alcance, float ancho, int aviso, float dano, int descansa, Map<String, Float> efectos) {
    public enum Forma {
        /** Recta, desde quien lanza. {@code ancho} es la mitad. */ LINEA,
        /** Redondo, donde estaba el rival al anunciarlo. {@code ancho} es el radio. */ CIRCULO,
        /** Hacia adelante. {@code ancho} es la mitad del ángulo, en grados. */ ABANICO,
        /** Todo alrededor, menos lo que está más cerca que {@code ancho}. */ CORONA,
        /** Alrededor de quien lanza, hasta {@code alcance}. */ PISADA,
        /** Salta hasta el rival y golpea al llegar, a menos de {@code ancho}. */ PASO,
        /** Sobre sí mismo: no hiere. Golpearlo mientras lo prepara se lo corta. */ SI,
        /** Queda puesta en el rival: no se esquiva, se responde. */ MARCA
    }
    public float ef(String cual) { return efectos.getOrDefault(cual, 0F); }
    public boolean tiene(String cual) { return efectos.containsKey(cual); }
    /** No hiere a nadie. */
    public boolean propio() { return forma == Forma.SI; }

    /** {@code CIRCULO:12:2.5:30:13:80:lento=40+impregna} */
    public static Golpe lee(String clave, String s) {
        String[] p = s.split(":"); Map<String, Float> e = new LinkedHashMap<>();
        if (p.length > 6) for (String q : p[6].split("\\+")) { if (q.isBlank()) continue; String[] w = q.split("="); e.put(w[0], w.length > 1 ? Float.parseFloat(w[1]) : 1); }
        return new Golpe(clave, Forma.valueOf(p[0]), Float.parseFloat(p[1]), Float.parseFloat(p[2]), Integer.parseInt(p[3]), Float.parseFloat(p[4]), Integer.parseInt(p[5]), Collections.unmodifiableMap(e));
    }

    /**
     * Si alcanza a quien está en {@code x, z}. El que lanza está en {@code ox, oz}; {@code ax, az} es el punto que fijó al anunciarlo.
     * {@code cuerpo}: medio ancho de quien lo recibe.
     */
    public boolean toca(double ox, double oz, double ax, double az, double x, double z, double cuerpo) {
        double dx = x - ox, dz = z - oz, d = Math.hypot(dx, dz), vx = ax - ox, vz = az - oz, v = Math.max(1e-4, Math.hypot(vx, vz)); vx /= v; vz /= v;
        return switch (forma) {
            case LINEA -> { double a = dx * vx + dz * vz, l = Math.abs(dx * vz - dz * vx); yield a > -cuerpo && a < alcance + cuerpo && l < ancho + cuerpo * .6; }
            case CIRCULO -> Math.hypot(x - ax, z - az) < ancho + cuerpo * .6;
            case ABANICO -> d < alcance + cuerpo && (d < 1 || (dx * vx + dz * vz) / d > Math.cos(Math.toRadians(ancho)));
            case CORONA -> d > ancho && d < alcance + cuerpo;
            case PISADA -> d < alcance + cuerpo * .6;
            case PASO -> Math.hypot(x - ax, z - az) < ancho + cuerpo * .6;
            case MARCA -> d < alcance;
            case SI -> false;
        };
    }
}
