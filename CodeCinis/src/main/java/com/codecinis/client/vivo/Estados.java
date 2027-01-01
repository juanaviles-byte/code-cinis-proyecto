package com.codecinis.client.vivo;

import com.codecinis.core.lugares.Zona;
import java.nio.FloatBuffer;
import java.util.*;
import net.minecraft.nbt.*;
import net.minecraft.world.phys.Vec3;

/**
 * Como esta cada lugar cerca: lo que recuerda el servidor y lo corrupto que se ve. Cuando algo cambia, el cambio camina: lo que sana entra
 * desde el borde, y lo que se dana sale desde el medio.
 */
public final class Estados {
    static final int CABEN = 8, SANO = 0, CANSADO = 1, CORRUPTO = 2, CUIDADO = 3, SOLO = 4, HERIDO = 5; /** Bloques por tick que avanza un cambio. */ private static final float PASO = .045F;
    private static final class Lugar { float x, y, z, radio, frente, peso, meta = 1; int antes, ahora; boolean sana, sigue; boolean cambia() { return antes != ahora; } }
    private static final Map<String, Lugar> SON = new LinkedHashMap<>(); private static List<Lugar> cerca = List.of(); private static CompoundTag dicho = new CompoundTag(); private static int cuenta;
    private Estados() { }
    static void suelta() { SON.clear(); cerca = List.of(); dicho = new CompoundTag(); }
    /** Lo que cuenta el servidor de los lugares de alrededor. */ static void llega(CompoundTag t) { dicho = t; }
    private static int malo(int e) { return switch (e) { case CORRUPTO -> 4; case CANSADO -> 3; case HERIDO -> 2; case SANO -> 1; default -> 0; }; }

    private static void pone(String k, float x, float y, float z, float radio, int e, boolean deGolpe) {
        Lugar q = SON.get(k); if (q == null) { if (e == SANO) return; SON.put(k, q = new Lugar()); q.x = x; q.y = y; q.z = z; q.radio = radio; q.antes = deGolpe ? e : SANO; q.ahora = e; q.peso = deGolpe ? 1 : 0; q.frente = 0; q.sana = false; q.peso = 1; toca(q); }
        q.sigue = true; if (q.cambia()) return; q.x += (x - q.x) * .2F; q.y = y; q.z += (z - q.z) * .2F; if (Math.abs(q.radio - radio) > .5F) { q.radio += (radio - q.radio) * .1F; if (Math.abs(q.radio - radio) <= .5F) toca(q); } if (e == q.ahora) return; q.ahora = e; q.sana = malo(e) < malo(q.antes); q.frente = q.sana ? q.radio : 0; toca(q);
    }
    private static void toca(Lugar q) { Ojo.otraVez(q.x, q.z, q.radio); }

    static void pasa(Vec3 p) {
        for (Iterator<Lugar> i = SON.values().iterator(); i.hasNext(); ) { Lugar q = i.next(); if (!q.cambia()) { if (q.ahora == SANO) i.remove(); continue; } float paso = PASO * Math.max(1, q.radio / 14); q.frente += q.sana ? -paso : paso; if (q.sana ? q.frente <= -2 : q.frente >= q.radio + 5) { q.antes = q.ahora; q.frente = 0; toca(q); } }
        if (cuenta++ % 10 != 0) return; for (Lugar q : SON.values()) q.sigue = false; boolean primera = cuenta < 40;
        for (Tag t : dicho.getList("z", Tag.TAG_COMPOUND)) { CompoundTag c = (CompoundTag) t; int g = c.getInt("g"), e = c.getBoolean("c") ? CANSADO : switch (c.getInt("e")) { case Zona.HERIDA -> c.getInt("p") > 0 ? SANO : HERIDO; case Zona.SANA -> CUIDADO; case Zona.SECA -> CANSADO; case Zona.SOLA -> SOLO; default -> SANO; }; pone(c.getString("k"), c.getInt("x") + .5F, c.getInt("y"), c.getInt("z") + .5F, c.contains("r") ? c.getInt("r") : 20 + 9 * g, e, primera || c.getBoolean("ya")); }
        for (Ojo.Cubo c : Ojo.CUBOS.values()) if (c.malo != null) pone("m" + c.clave, c.malo[0], c.malo[1], c.malo[2], c.malo[3], CORRUPTO, primera);
        // Lo que ya no esta, sana.
        for (Lugar q : SON.values()) if (!q.sigue && !q.cambia() && q.ahora != SANO) { q.ahora = SANO; q.sana = true; q.frente = q.radio; }
        List<Lugar> l = new ArrayList<>(SON.values()); l.removeIf(q -> Math.hypot(q.x - p.x, q.z - p.z) > q.radio + 70); l.sort(Comparator.comparingDouble(q -> Math.hypot(q.x - p.x, q.z - p.z) - q.radio)); cerca = l.size() > CABEN ? new ArrayList<>(l.subList(0, CABEN)) : l;
    }
    /** Si ese cubo toca un lugar que no esta sano: ahi hacen falta las marcas del suelo. */
    static boolean toca(int cx, int cz) { for (Lugar q : SON.values()) if (Math.abs(cx * 16 + 8 - q.x) < q.radio + 14 && Math.abs(cz * 16 + 8 - q.z) < q.radio + 14 && (malo(q.ahora) > 1 || malo(q.antes) > 1 || q.cambia() || q.ahora == CUIDADO)) return true; return false; }
    static void escribe(FloatBuffer V) { int n = 0; for (Lugar q : cerca) { int k = (34 + n * 2) * 4; V.put(k, q.x - Ojo.bx).put(k + 1, q.z - Ojo.bz).put(k + 2, q.radio).put(k + 3, q.y - Ojo.by).put(k + 4, q.antes).put(k + 5, q.ahora).put(k + 6, q.cambia() ? q.sana ? Math.max(.01F, q.frente) : -Math.max(.01F, q.frente) : 0).put(k + 7, q.peso); n++; } V.put(37, n); }

    /** Para la luz del mundo: por lugar, x, z, radio y altura; antes, ahora, frente y peso. Devuelve cuantos. */
    public static int paraLaLuz(FloatBuffer u, Vec3 camara, int caben) { int n = 0; for (Lugar q : cerca) { if (n >= caben) break; u.put((float) (q.x - camara.x)).put((float) (q.z - camara.z)).put(q.radio).put((float) (q.y - camara.y)).put(q.antes).put(q.ahora).put(q.cambia() ? q.sana ? Math.max(.01F, q.frente) : -Math.max(.01F, q.frente) : 0).put(q.peso); n++; } return n; }
    /** Si ese punto esta dentro de algo corrupto. */ public static boolean corrupto(double x, double y, double z) { for (Lugar q : SON.values()) if (q.ahora == CORRUPTO && Math.abs(q.y - y) < 10 && Math.hypot(q.x - x, q.z - z) < q.radio) return true; return false; }
    static String dice() { StringBuilder b = new StringBuilder(); for (Lugar q : SON.values()) b.append(String.format(" [%d>%d r%.0f f%.1f en %.0f,%.0f]", q.antes, q.ahora, q.radio, q.frente, q.x, q.z)); return SON.size() + " lugares" + b; }
}
