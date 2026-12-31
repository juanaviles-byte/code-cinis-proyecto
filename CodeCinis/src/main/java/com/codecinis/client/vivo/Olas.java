package com.codecinis.client.vivo;

import com.codecinis.core.vivo.*;
import com.codecinis.senales.Senal;
import java.nio.FloatBuffer;
import java.util.*;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.phys.Vec3;

/**
 * Lo que corre por el mundo. Una ola sale de un punto, avanza y se gasta; la tarjeta hace contestar a cada cosa cuando le llega. Aqui
 * tambien va la respiracion de los hongos, que se contagia de uno a otro, y por donde pasa la gente.
 */
final class Olas {
    static final int CABEN = 8; /** Lo que oyen las motas. El orden es el de {@link Regla#MEDIOS}. */ static final int RESPIRO = 0, RAIZ = 1, PIEDRA = 2, AGUA = 3, AIRE = 4, CONJURO = 5, FUEGO = 6, GENTE = 7;
    private static final class Ola { double x, y, z; float edad, vel, alcance, fuerza; int gesto, medio, color, saltos; float semilla; float dura() { return alcance / vel + 6; } }
    private static final class Paso { double x, y, z; float valor, meta; int queda; }
    private static final List<Ola> SON = new ArrayList<>(); private static final Paso[] PASOS = new Paso[CABEN]; private static final Map<Integer, Vec3> ANTES = new HashMap<>(); private static final RandomSource R = RandomSource.create(); private static int espera; static int vistas;
    private Olas() { }
    static void suelta() { SON.clear(); Arrays.fill(PASOS, null); ANTES.clear(); }

    static void sale(double x, double y, double z, int medio, int gesto, int color, float fuerza, float vel, float alcance, float tarda, int saltos) {
        if (fuerza < .05F) return; if (SON.size() >= CABEN) { Ola peor = null; for (Ola o : SON) if (peor == null || o.fuerza * (1 - o.edad / o.dura()) < peor.fuerza * (1 - peor.edad / peor.dura())) peor = o; if (peor == null || medio == RESPIRO && peor.medio != RESPIRO) return; SON.remove(peor); }
        Ola o = new Ola(); o.x = x; o.y = y; o.z = z; o.medio = medio; o.gesto = gesto; o.color = color; o.fuerza = Math.min(1, fuerza); o.vel = vel; o.alcance = alcance; o.edad = -tarda; o.saltos = saltos; o.semilla = R.nextInt(997) + 1; SON.add(o);
    }
    /** Llega del servidor: que fue, por donde viaja y con que fuerza salio. */
    static void oye(ClientLevel l, Senal.Que que, Senal.Medio por, BlockPos b, float fuerza, String dato) {
        vistas++; double x = b.getX() + .5, y = b.getY() + .5, z = b.getZ() + .5; float vel = Mth.clamp(por.paso * 20, 5, 40), alcance = Math.max(4, por.llega * fuerza); int medio = switch (por) { case RAIZ -> RAIZ; case AGUA -> AGUA; case PIEDRA -> PIEDRA; case AIRE -> AIRE; case GENTE -> GENTE; };
        if (que == Senal.Que.CONJURO) { Libreta.Gesto g = Libreta.conjuro(dato, Libreta.familia(l, b)); if (g != null) sale(x, y, z, CONJURO, g.gesto(), g.color(), fuerza * g.fuerza(), 11, Math.min(26, 8 + alcance * .6F), 0, 9); return; }
        Libreta.Gesto g = Libreta.SENALES.get(que.name()); if (g == null) return; if (que == Senal.Que.FORJA || que == Senal.Que.FUEGO) sale(x, y, z, FUEGO, g.gesto(), g.color(), Math.max(.85F, fuerza), 8, 16, 0, 9); /* despacio, para que se vea correr */ sale(x, y, z, medio, g.gesto(), g.color(), fuerza * g.fuerza(), vel, alcance, 0, 9);
    }

    static void pasa(ClientLevel l, LocalPlayer p, Regla.Momento m, boolean calma) {
        for (Iterator<Ola> i = SON.iterator(); i.hasNext(); ) { Ola o = i.next(); boolean antes = o.edad < 0; o.edad += .05F; if (o.edad > o.dura()) i.remove(); }
        respiran(p, m); pasos(l, p, calma);
    }
    /** De vez en cuando uno suelta, y el de al lado contesta. No siempre, no todos y nunca igual. */
    private static void respiran(LocalPlayer p, Regla.Momento m) {
        if (--espera > 0) return; int n = 0; int[] q = null; BlockPos b = p.blockPosition(); for (Ojo.Cubo c : Ojo.CUBOS.values()) for (int[] s : c.setas) { int dx = s[0] - b.getX(), dy = s[1] - b.getY(), dz = s[2] - b.getZ(); if (dx * dx + dy * dy + dz * dz < 26 * 26 && R.nextInt(++n) == 0) q = s; }
        float ganas = Math.min(1, n / 14F) * (.25F + .75F * m.noche) * (1 - .9F * m.lluvia) * (1 + .4F * m.humedo); espera = 20 + R.nextInt(40); if (q == null || R.nextFloat() > ganas) return; espera = Math.round((50 + R.nextInt(120)) / Math.max(.3F, ganas)); contagia(q, .75F + .25F * R.nextFloat(), 0, 0);
    }
    private static void contagia(int[] s, float fuerza, float tarda, int saltos) {
        float al = 6 + 6 * R.nextFloat(); sale(s[0] + .5, s[1] + .4, s[2] + .5, RESPIRO, 0, Seta.grano(Seta.luz(s[3], s[0], s[2]), 1), fuerza, 2.4F, al, tarda, saltos); if (saltos >= 3 || R.nextFloat() > .62F) return;
        int n = 0; int[] q = null; for (Ojo.Cubo c : Ojo.CUBOS.values()) for (int[] o : c.setas) { double d = Math.sqrt((o[0] - s[0]) * (o[0] - s[0]) + (o[1] - s[1]) * (o[1] - s[1]) + (o[2] - s[2]) * (o[2] - s[2])); if (d > al * .6 && d < al * 1.7 && R.nextInt(++n) == 0) q = o; } if (q != null) contagia(q, fuerza * .84F, tarda + al / 2.4F * (.7F + .3F * R.nextFloat()), saltos + 1);
    }

    /** Quien pasa despacio, abre; quien corre, cierra; agachado y quieto, se le acercan. La huella dura un rato despues de irse. */
    private static void pasos(ClientLevel l, LocalPlayer p, boolean calma) {
        for (int i = 0; i < CABEN; i++) { Paso q = PASOS[i]; if (q == null) continue; if (q.queda-- <= 0) q.meta = 0; q.valor += (q.meta - q.valor) * (Math.abs(q.meta) > Math.abs(q.valor) ? .10F : .018F); if (q.meta == 0 && Math.abs(q.valor) < .02F) PASOS[i] = null; }
        if (p.tickCount % 4 != 0) return; int n = 0; for (Entity e : l.entitiesForRendering()) { if (!(e instanceof LivingEntity v) || e.isSpectator() || e.distanceToSqr(p) > 24 * 24 || e.getBbWidth() < .3F || n++ > 24) continue; Vec3 a = ANTES.put(e.getId(), e.position()); if (a == null) continue; double d = Math.hypot(e.getX() - a.x, e.getZ() - a.z) / .2; boolean yo = e == p, cae = v.hurtTime > 0; if (d < .2 && !yo) continue; anota(e.getX(), e.getY(), e.getZ(), d > 4.8 || cae ? -1 : e.isShiftKeyDown() ? .85F : d > .2 ? .5F : .32F, yo); }
        if (p.tickCount % 200 == 0) ANTES.keySet().removeIf(k -> l.getEntity(k) == null);
    }
    private static void anota(double x, double y, double z, float v, boolean yo) {
        int libre = -1; float menos = 9; for (int i = 0; i < CABEN; i++) { Paso q = PASOS[i]; if (q == null) { if (menos > 0) { libre = i; menos = 0; } continue; } double dx = q.x - x, dy = q.y - y, dz = q.z - z; if (dx * dx + dy * dy + dz * dz < 5 && Math.signum(q.meta == 0 ? q.valor : q.meta) == Math.signum(v)) { if (v > 0) { q.x += (x - q.x) * .3; q.y = y; q.z += (z - q.z) * .3; } q.meta = v; q.queda = v < 0 ? 150 : 40; return; } if (Math.abs(q.valor) < menos) { menos = Math.abs(q.valor); libre = i; } }
        if (libre < 0 || PASOS[libre] != null && !yo) return; Paso q = new Paso(); q.x = x; q.y = y; q.z = z; q.meta = v; q.queda = v < 0 ? 150 : 40; PASOS[libre] = q;
    }

    /** Deja los numeros para la tarjeta, desde la base. */
    static void escribe(FloatBuffer V, float pa) {
        int n = 0; for (Ola o : SON) { float e = o.edad + pa * .05F; if (e <= 0) continue; int k = (10 + n * 3) * 4; V.put(k, (float) (o.x - Ojo.bx)).put(k + 1, (float) (o.y - Ojo.by)).put(k + 2, (float) (o.z - Ojo.bz)).put(k + 3, e).put(k + 4, o.vel).put(k + 5, o.alcance).put(k + 6, o.fuerza).put(k + 7, o.gesto + 16 * o.medio).put(k + 8, (o.color >> 16 & 255) / 255F).put(k + 9, (o.color >> 8 & 255) / 255F).put(k + 10, (o.color & 255) / 255F).put(k + 11, o.semilla); n++; }
        V.put(36, n); n = 0; for (Paso q : PASOS) { if (q == null) continue; int k = (50 + n) * 4; V.put(k, (float) (q.x - Ojo.bx)).put(k + 1, (float) (q.y - Ojo.by)).put(k + 2, (float) (q.z - Ojo.bz)).put(k + 3, q.valor); n++; } V.put(38, n);
    }
    static String dice() { return SON.size() + " olas, " + vistas + " señales oidas"; }
}
