package com.codecinis.core.vivo;

import com.google.gson.*;
import java.util.*;

/**
 * Una regla de {@code assets/codecinis/vivo.json}: quien suelta algo, donde, cuando y como se mueve. Sumar un bioma o un bloque es escribir
 * otra entrada. Aqui solo se lee y se dice cuanto vale en este momento; plantar es de {@link Siembra} y mover, de la tarjeta.
 */
public final class Regla {
    public static final int CABEN = 128;
    /** El orden es el de {@code mota.vsh}. */
    public static final List<String> MODOS = List.of("nada", "espora", "hoja", "vaga", "corre", "gota", "destello", "chispa", "burbuja", "vaho", "vilano", "arrastra", "ascua", "bruma", "polvo", "anillo", "ronda", "columna", "pulso");
    /** Lo que pasa y por donde viaja. El orden es el de los bits que oye cada mota. */
    public static final List<String> MEDIOS = List.of("respiro", "raiz", "piedra", "agua", "aire", "conjuro", "fuego", "gente");
    /** Que hace una señal con la materia que encuentra. */ public static final List<String> GESTOS = List.of("abre", "tiembla", "atrae", "aparta", "gira", "cae", "aquieta", "cierra", "corre", "enciende");
    public enum Cara { ARRIBA, ABAJO, LADO, DENTRO, COPA, ORILLA, PIE }
    public int numero; public String id; public final List<String> de = new ArrayList<>(), en = new ArrayList<>(); public Cara cara; public int unoDe; public final int[] cuantos = new int[4]; public int modo, vida, lado, cae, anda; public int[] color; public float brilla; public boolean techo, cielo, piso, solo; public int oye, sobre, bajo; public float cuanto; public boolean tinte; /** Solo si el bloque esta asi: {@code lit=true}. */ public String si = "", /** Junto a que: {@code agua} da el triple cerca del agua; {@code yunque}, solo donde hay uno. */ junto = "";
    private float dia, noche, ocaso, seco, llueve, despues, luna, tormenta; /** A que biomas toca: un bit por familia. Cero: a todos. */ public long biomas;

    /** Lo que pasa afuera, de 0 a 1. */ public static final class Momento { public float noche, ocaso, lluvia, tormenta, humedo, luna = 1; }

    public static Regla lee(JsonObject o, int numero, Map<String, Integer> familias) {
        Regla r = new Regla(); r.numero = numero; r.id = o.get("id").getAsString(); for (JsonElement x : o.getAsJsonArray("de")) r.de.add(x.getAsString()); if (o.has("en")) for (JsonElement x : o.getAsJsonArray("en")) { Integer f = familias.get(x.getAsString()); if (f == null) throw new IllegalArgumentException(r.id + ": no hay bioma " + x); r.en.add(x.getAsString()); r.biomas |= 1L << f; }
        r.cara = o.has("cara") ? Cara.valueOf(o.get("cara").getAsString().toUpperCase(Locale.ROOT)) : Cara.ARRIBA; r.unoDe = entero(o, "uno_de", 1); JsonArray c = o.getAsJsonArray("cuantos"); for (int i = 1; i < 4; i++) r.cuantos[i] = c.get(i - 1).getAsInt();
        r.modo = MODOS.indexOf(o.get("modo").getAsString()); if (r.modo < 0) throw new IllegalArgumentException(r.id + ": no hay modo " + o.get("modo")); r.vida = Math.round(numero(o, "vida", 6) * 10); r.lado = Math.round(numero(o, "lado", 1) * 8); r.cae = Math.round(numero(o, "cae", 1) * 8); r.anda = Math.round(numero(o, "anda", 1) * 16);
        if (o.has("color")) { JsonArray k = o.getAsJsonArray("color"); r.color = new int[k.size()]; for (int i = 0; i < r.color.length; i++) r.color[i] = Integer.parseInt(k.get(i).getAsString().substring(1), 16); } else r.color = null; r.tinte = o.has("tinte") && o.get("tinte").getAsBoolean(); r.brilla = numero(o, "brilla", 0); r.junto = o.has("junto") ? o.get("junto").getAsString() : ""; r.si = o.has("si") ? o.get("si").getAsString() : "";
        r.techo = si(o, "techo"); r.cielo = si(o, "cielo"); r.piso = si(o, "piso"); r.solo = si(o, "solo"); r.sobre = entero(o, "sobre", -999); r.bajo = entero(o, "bajo", 999); r.cuanto = numero(o, "cuanto", .8F); if (o.has("oye")) for (JsonElement x : o.getAsJsonArray("oye")) { int m = MEDIOS.indexOf(x.getAsString()); if (m < 0) throw new IllegalArgumentException(r.id + ": no hay medio " + x); r.oye |= 1 << m; }
        JsonObject h = o.has("hora") ? o.getAsJsonObject("hora") : new JsonObject(); r.dia = numero(h, "dia", 1); r.noche = numero(h, "noche", 1); r.ocaso = numero(h, "ocaso", Math.max(r.dia, r.noche)); JsonObject k = o.has("clima") ? o.getAsJsonObject("clima") : new JsonObject(); r.seco = numero(k, "seco", 1); r.llueve = numero(k, "lluvia", .4F); r.tormenta = numero(k, "tormenta", r.llueve); r.despues = numero(k, "despues", r.seco); r.luna = numero(o, "luna", 0); return r;
    }
    private static float numero(JsonObject o, String c, float si) { return o.has(c) ? o.get(c).getAsFloat() : si; } private static int entero(JsonObject o, String c, int si) { return o.has(c) ? o.get(c).getAsInt() : si; } private static boolean si(JsonObject o, String c) { return o.has(c) && o.get(c).getAsBoolean(); }

    /** Cuanto suelta ahora: la hora, por el clima, por la luna si le importa. */
    public float vale(Momento m) {
        float h = dia + (noche - dia) * m.noche; h += (ocaso - h) * m.ocaso; float c = seco + (despues - seco) * m.humedo * (1 - m.lluvia); c += ((m.tormenta > .5F ? tormenta : llueve) - c) * m.lluvia; return cuanto * h * c * (1 - luna * (1 - m.luna));
    }
}
