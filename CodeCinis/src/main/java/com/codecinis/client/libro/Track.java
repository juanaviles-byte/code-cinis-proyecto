package com.codecinis.client.libro;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.Mth;

/**
 * Un movimiento de una pieza: una serie de poses clave sobre un canal. Los valores se suman a la pose de reposo:
 * posición en píxeles, giro en grados, escala, brillo y opacidad.
 */
final class Track {
    enum Channel {
        ABRIR, LANZAR, REPOSO, ONDA, ARRANCAR, COSER
    }

    enum When {
        SIEMPRE, ABIERTO, CERRADO
    }

    /** pos 0-2, giro 3-5, escala 6-8, brillo 9, opacidad 10. */
    static final int SIZE = 11;

    private final Channel channel;
    private final When when;
    private final float period;
    private final float phase;
    private final float[] times;
    private final float[][] values;
    private final Ease[] eases;

    private Track(Channel channel, When when, float period, float phase, float[] times, float[][] values, Ease[] eases) {
        this.channel = channel;
        this.when = when;
        this.period = period;
        this.phase = phase;
        this.times = times;
        this.values = values;
        this.eases = eases;
    }

    static float[] identity() {
        float[] v = new float[SIZE];
        v[6] = v[7] = v[8] = 1;
        v[10] = 1;
        return v;
    }

    static Track read(JsonObject json) {
        Channel channel = Channel.valueOf(GsonHelper.getAsString(json, "canal").toUpperCase(java.util.Locale.ROOT));
        When when = When.valueOf(GsonHelper.getAsString(json, "cuando", "siempre").toUpperCase(java.util.Locale.ROOT));
        float period = GsonHelper.getAsFloat(json, "periodo", 3);
        float phase = GsonHelper.getAsFloat(json, "fase", 0);
        if (channel == Channel.ONDA) {
            float[] amplitude = new float[SIZE];
            fill(amplitude, json);
            return new Track(channel, when, period, phase, new float[] {0}, new float[][] {amplitude}, new Ease[] {Ease.LINEAL});
        }
        JsonArray keys = GsonHelper.getAsJsonArray(json, "claves");
        float[] times = new float[keys.size()];
        float[][] values = new float[keys.size()][];
        Ease[] eases = new Ease[keys.size()];
        float[] current = identity();
        for (int i = 0; i < keys.size(); i++) {
            JsonObject key = keys.get(i).getAsJsonObject();
            times[i] = GsonHelper.getAsFloat(key, "t");
            fill(current, key);
            values[i] = current.clone();
            eases[i] = Ease.of(GsonHelper.getAsString(key, "suave", "suave"));
        }
        return new Track(channel, when, period, phase, times, values, eases);
    }

    private static void fill(float[] v, JsonObject json) {
        three(v, 0, json.get("pos"));
        three(v, 3, json.get("rot"));
        three(v, 6, json.get("esc"));
        if (json.has("brillo")) {
            v[9] = json.get("brillo").getAsFloat();
        }
        if (json.has("alfa")) {
            v[10] = json.get("alfa").getAsFloat();
        }
    }

    private static void three(float[] v, int at, JsonElement json) {
        if (json == null) {
            return;
        }
        if (json.isJsonArray()) {
            for (int i = 0; i < 3; i++) {
                v[at + i] = json.getAsJsonArray().get(i).getAsFloat();
            }
        } else {
            v[at] = v[at + 1] = v[at + 2] = json.getAsFloat();
        }
    }

    /**
     * Al cerrar, lo que se apartó de la tapa vuelve junto con ella. Las piezas se apartan antes de que la tapa empiece a
     * abrirse; contado al revés llegarían cuando el libro ya se cerró y se va, y se verían sueltas. Aquí el mismo camino
     * se recorre mientras la tapa gira (de 0,92 a 0,30): cuando ella termina, ya están posadas.
     */
    static float closingTime(float open) {
        if (open >= 0.92F) {
            return open;
        }
        if (open <= 0.30F) {
            return open * 0.2F;
        }
        return 0.06F + (open - 0.30F) / 0.62F * 0.86F;
    }

    /** Suma este movimiento a {@code acc}, que parte de {@link #identity()}. */
    void apply(Pose pose, float[] acc) {
        float weight = switch (when) {
            case SIEMPRE -> 1;
            case ABIERTO -> Ease.SUAVE.apply(pose.open);
            case CERRADO -> 1 - Ease.SUAVE.apply(pose.open);
        };
        if (weight <= 0) {
            return;
        }
        switch (channel) {
            case ABRIR -> blend(pose.closing ? closingTime(pose.open) : pose.open, 1, acc);
            // Fuera de su momento, la pieza queda como en la última clave: así algo puede existir solo mientras dura.
            case LANZAR -> blend(pose.cast >= 0 ? pose.cast : 1, weight, acc);
            case ARRANCAR -> blend(pose.tear >= 0 ? pose.tear : 1, weight, acc);
            case COSER -> blend(pose.sew >= 0 ? pose.sew : 1, weight, acc);
            case REPOSO -> blend(Mth.frac(pose.time / period + phase), weight, acc);
            case ONDA -> {
                // Dos ritmos que no calzan entre sí: nunca se repite igual y no parece una máquina.
                float wave = Mth.sin(Mth.TWO_PI * (pose.time / period + phase))
                        * (0.78F + 0.22F * Mth.sin(Mth.TWO_PI * pose.time / (period * 2.618F) + 1.3F + phase * 5));
                float[] amplitude = values[0];
                for (int i = 0; i < SIZE; i++) {
                    float delta = amplitude[i] * wave * weight;
                    if (i >= 6 && i <= 8 || i == 10) {
                        acc[i] *= 1 + delta;
                    } else {
                        acc[i] += delta;
                    }
                }
            }
        }
    }

    private void blend(float t, float weight, float[] acc) {
        int next = 0;
        while (next < times.length && times[next] <= t) {
            next++;
        }
        float[] from;
        float[] to;
        float k;
        if (next == 0) {
            from = to = values[0];
            k = 0;
        } else if (next == times.length) {
            from = to = values[times.length - 1];
            k = 0;
        } else {
            from = values[next - 1];
            to = values[next];
            k = eases[next].apply((t - times[next - 1]) / (times[next] - times[next - 1]));
        }
        for (int i = 0; i < SIZE; i++) {
            float value = from[i] + (to[i] - from[i]) * k;
            if (i >= 6 && i <= 8 || i == 10) {
                acc[i] *= 1 + (value - 1) * weight;
            } else {
                acc[i] += value * weight;
            }
        }
    }
}
