package com.codecinis.client.vivo;

import com.codecinis.core.vivo.*;
import it.unimi.dsi.fastutil.longs.*;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.*;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.*;

/**
 * Reconoce lo que hay alrededor, de a un cubo de 16 y con un tope de tiempo por tick. Un cubo se vuelve a sembrar solo si algo cambio en
 * el; los demas se quedan como estan en la tarjeta. Primero pregunta a la paleta del cubo: si no tiene nada que importe, no se recorre.
 */
final class Ojo {
    /** Un cubo ya mirado. */ static final class Cubo { final int x, y, z; final long clave; final Tarjeta.Trozo t = new Tarjeta.Trozo(); int huella; boolean estados, lleno; long visto; List<int[]> setas = List.of(); /** Lo corrupto que tiene: x, y, z, radio. */ float[] malo; /** Los yunques. */ BlockPos[] yunques = {}; Cubo(int x, int y, int z) { this.x = x; this.y = y; this.z = z; clave = SectionPos.asLong(x, y, z); } }
    static final Long2ObjectOpenHashMap<Cubo> CUBOS = new Long2ObjectOpenHashMap<>(); /** Los que la tarjeta pinta: solo los que tienen algo. */ static final List<Tarjeta.Trozo> PINTA = new ArrayList<>();
    private static final Siembra S = new Siembra(); private static final List<int[]> ORDEN = new ArrayList<>(); private static int radio = -1, turno, cerca; static int bx, by, bz; private static boolean hayBase; private static Cubo haciendo; private static int hashDe; static int resiembras; /** Cuantos seguidos estaban igual. Con la vuelta entera hecha, se repasa de a pocos: nada cuesta si nada cambia. */ private static int iguales; static float ancho = 1;
    private static final LevelChunk[] TR = new LevelChunk[9]; private static int tx, tz; private static LevelChunkSection sec; private static int cx, cy, cz; private static ClientLevel l; private static final BlockPos.MutableBlockPos P = new BlockPos.MutableBlockPos();
    private Ojo() { }

    static void suelta(Tarjeta t) { for (Cubo c : CUBOS.values()) quita(t, c); CUBOS.clear(); PINTA.clear(); SetaViva.nada(); haciendo = null; hayBase = false; radio = -1; l = null; TR[0] = null; Arrays.fill(TR, null); sec = null; }
    private static void quita(Tarjeta t, Cubo c) { if (t != null) for (int i = 0; i < 4; i++) t.manda(c.t, i, null); PINTA.remove(c.t); SetaViva.toma(c, false); }
    /** Todo se vuelve a sembrar, sin que nada desaparezca mientras tanto. */ static void otraVez() { iguales = 0; for (Cubo c : CUBOS.values()) c.huella = 0; }
    static void otraVez(float x, float z, float r) { iguales = 0; for (Cubo c : CUBOS.values()) if (Math.hypot(c.x * 16 + 8 - x, c.z * 16 + 8 - z) < r + 14) c.huella = 0; }

    private static void ordena(int r, int alto) { iguales = 0; MIRADO[0] = MIRADO[1] = null; ORDEN.clear(); for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) for (int y = -alto; y <= alto; y++) if (x * x + z * z <= (r + .5) * (r + .5)) ORDEN.add(new int[] {x, y, z}); ORDEN.sort(Comparator.comparingInt(a -> a[0] * a[0] + a[1] * a[1] * 2 + a[2] * a[2])); cerca = 0; while (cerca < ORDEN.size() && ORDEN.get(cerca)[0] * ORDEN.get(cerca)[0] + ORDEN.get(cerca)[2] * ORDEN.get(cerca)[2] <= 2 && Math.abs(ORDEN.get(cerca)[1]) <= 1) cerca++; turno = 0; }

    static void pasa(ClientLevel m, BlockPos b, Tarjeta t, int nivel, int r, long tope) {
        l = m; int px = b.getX() >> 4, py = b.getY() >> 4, pz = b.getZ() >> 4; if (r != radio) { radio = r; ordena(r, r > 2 ? 2 : 1); }
        // La base se queda quieta: las posiciones viajan desde ahi. Si uno se aleja mucho, se siembra todo de nuevo.
        if (!hayBase || Math.abs(b.getX() - bx) > 1024 || Math.abs(b.getZ() - bz) > 1024) { suelta(t); l = m; radio = r; hayBase = true; bx = px << 4; by = py << 4; bz = pz << 4; ordena(r, r > 2 ? 2 : 1); }
        S.motas.tope = Vivo.de(120, 380, 800); S.cuerpos.tope = Vivo.de(700, 2000, 4000); S.suelos.tope = Vivo.de(300, 1000, 1900); S.plantas.tope = Vivo.de(0, 700, 1100);
        long t0 = System.nanoTime(); toca(m, px, py, pz, nivel, t); int n = 0, pasos = 0, max = ORDEN.size(); if (px != ax || py != ay || pz != az) { ax = px; ay = py; az = pz; iguales = 0; } /* lugar nuevo: se mira todo cuanto antes */
        do {
            if (haciendo != null) { cubo(haciendo.x, haciendo.y, haciendo.z); if (sec == null) { haciendo = null; continue; } if (!S.sigue(DONDE, 2)) continue; termina(t, haciendo); haciendo = null; continue; }
            // Uno de cada dos turnos es para los de al lado.
            int[] o = ORDEN.get((turno & 1) == 0 && cerca > 0 ? turno / 2 % cerca : turno / 2 % max); turno++; pasos++; if (mira(m, px + o[0], py + o[1], pz + o[2], nivel, t)) n++; // lo que esta vacio no cuesta y no cuenta
        } while (pasos < max && n < (iguales > max * 2 ? Vivo.de(1, 2, 3) : max) && System.nanoTime() - t0 < tope);
        if (turno % 7 == 0 || pasos > 8) for (var i = CUBOS.values().iterator(); i.hasNext(); ) { Cubo c = i.next(); if (Math.abs(c.x - px) > r + 1 || Math.abs(c.z - pz) > r + 1 || Math.abs(c.y - py) > (r > 2 ? 3 : 2)) { quita(t, c); if (haciendo == c) haciendo = null; i.remove(); } }
    }
    /** Lo que quien juega tiene delante se nota al tiro: si cambio, su cubo se siembra entero ahora. Una luz nueva se nota tambien al lado. */
    private static final BlockPos[] MIRADO = new BlockPos[2]; private static final BlockState[] ERA = new BlockState[2]; private static int luego;
    private static void toca(ClientLevel m, int px, int py, int pz, int nivel, Tarjeta t) {
        if (luego > 0 && --luego == 0) for (Cubo c : CUBOS.values()) if (Math.abs(c.x - px) <= 1 && Math.abs(c.y - py) <= 1 && Math.abs(c.z - pz) <= 1) { c.huella = 0; iguales = 0; }
        for (int i = 0; i < 2; i++) { BlockPos b = MIRADO[i]; if (b == null) continue; BlockState s = m.getBlockState(b); if (s == ERA[i]) continue; if (s.getLightEmission() != ERA[i].getLightEmission()) luego = 4; ERA[i] = s; if (haciendo == null) { ya(m, b, nivel, t); if ((b.getY() & 15) == 15) ya(m, b.above(), nivel, t); } }
        // El bloque que se mira, y el lugar de al lado, donde caeria uno nuevo.
        if (Minecraft.getInstance().hitResult instanceof net.minecraft.world.phys.BlockHitResult h && h.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK) { BlockPos b = h.getBlockPos(); if (!b.equals(MIRADO[0])) { MIRADO[0] = b.immutable(); MIRADO[1] = b.relative(h.getDirection()); for (int i = 0; i < 2; i++) ERA[i] = m.getBlockState(MIRADO[i]); } }
    }
    private static void ya(ClientLevel m, BlockPos b, int nivel, Tarjeta t) { mira(m, b.getX() >> 4, b.getY() >> 4, b.getZ() >> 4, nivel, t); if (haciendo != null) { S.sigue(DONDE, 16); termina(t, haciendo); haciendo = null; } }
    private static void cubo(int x, int y, int z) {
        if (TR[4] == null || tx != x || tz != z) { tx = x; tz = z; for (int i = 0; i < 9; i++) TR[i] = l.getChunkSource().getChunk(x + i % 3 - 1, z + i / 3 - 1, ChunkStatus.FULL, false); } cx = x; cy = y; cz = z; int i = l.getSectionIndexFromSectionY(y); sec = TR[4] == null || i < 0 || i >= l.getSectionsCount() ? null : TR[4].getSection(i);
    }
    private static int ax, ay, az;
    /** Verdadero si tenia algo que mirar. */ private static boolean mira(ClientLevel m, int x, int y, int z, int nivel, Tarjeta t) {
        TR[4] = null; cubo(x, y, z); long k = SectionPos.asLong(x, y, z); Cubo c = CUBOS.get(k); if (sec == null || sec.hasOnlyAir() || !sec.maybeHas(q -> Libreta.de(q).interesa() || Libreta.malo(q) > 0) && !Estados.toca(x, z)) { if (c != null && sec != null) { quita(t, c); CUBOS.remove(k); } iguales++; return false; }
        if (c == null) CUBOS.put(k, c = new Cubo(x, y, z)); boolean e = Estados.toca(x, z); int h = 17; float mx = 0, my = 0, mz = 0, mr = 0; int mn = 0, w = 0, hs = 0; boolean yu = false; List<BlockPos> yus = null; BlockState era = null; for (int a = 0; a < 4096; a++) { BlockState s = sec.getBlockState(a & 15, a >> 8, a >> 4 & 15); if (s != era) { era = s; hs = System.identityHashCode(s); w = s.isAir() ? 0 : Libreta.malo(s); yu = !s.isAir() && Libreta.de(s).yunque; } if (yu) { if (yus == null) yus = new ArrayList<>(); if (yus.size() < 8) yus.add(new BlockPos((x << 4) + (a & 15), (y << 4) + (a >> 8), (z << 4) + (a >> 4 & 15))); } h = h * 31 + hs; if (w > 0) { mx += (x << 4) + (a & 15) + .5F; my += (y << 4) + (a >> 8); mz += (z << 4) + (a >> 4 & 15) + .5F; mr = Math.max(mr, w); mn++; } }
        for (int a = 0; a < 27; a++) { P.set((x << 4) + 2 + a % 3 * 6, (y << 4) + 2 + a / 3 % 3 * 6, (z << 4) + 2 + a / 9 * 6); h = h * 31 + l.getBrightness(LightLayer.BLOCK, P); } BlockPos[] ys = yus == null ? new BlockPos[0] : yus.toArray(new BlockPos[0]); if (!Arrays.equals(ys, c.yunques)) { c.yunques = ys; for (Cubo o : CUBOS.values()) if (o != c && Math.abs(o.x - x) <= 1 && Math.abs(o.y - y) <= 1 && Math.abs(o.z - z) <= 1) { o.huella = 0; iguales = 0; } } c.malo = mn == 0 ? null : new float[] {mx / mn, my / mn, mz / mn, mr + (float) Math.sqrt(mn) - 1}; if (h == 0) h = 1; long ya = m.getGameTime(); if (h == c.huella && e == c.estados && ya - c.visto < 1800 && ya >= c.visto) { iguales++; return true; } iguales = 0; c.visto = ya; c.estados = e; hashDe = h; S.empieza(x << 4, y << 4, z << 4, nivel, e, bx, by, bz); haciendo = c; return true;
    }
    private static void termina(Tarjeta t, Cubo c) {
        c.huella = hashDe; resiembras++; t.manda(c.t, Tarjeta.MOTAS, S.motas); t.manda(c.t, Tarjeta.CUERPOS, S.cuerpos); t.manda(c.t, Tarjeta.SUELOS, S.suelos); t.manda(c.t, Tarjeta.PLANTAS, S.plantas); c.t.x = (c.x << 4) + 8 - bx; c.t.y = (c.y << 4) + 8 - by; c.t.z = (c.z << 4) + 8 - bz; c.setas = S.setas.isEmpty() ? List.of() : new ArrayList<>(S.setas); boolean hay = c.t.cuadros(0) + c.t.cuadros(1) + c.t.cuadros(2) + c.t.cuadros(3) > 0; if (hay && !PINTA.contains(c.t)) PINTA.add(c.t); else if (!hay) PINTA.remove(c.t);
        // Si el cuerpo no cupo entero, el hongo de siempre se queda en su lugar.
        SetaViva.toma(c, (!c.setas.isEmpty() || c.t.cuadros(3) > 0) && c.t.cuadros(1) >= S.cuerpos.cuadros() && !S.cuerpos.llena() && c.t.cuadros(3) >= S.plantas.cuadros() && !S.plantas.llena()); if (!c.lleno && c.t.cuadros(3) > 0) t.manda(c.t, Tarjeta.PLANTAS, null);
    }
    private static final Siembra.Donde DONDE = new Siembra.Donde() {
        private BlockState s(int x, int y, int z) { if (x >> 4 == cx && y >> 4 == cy && z >> 4 == cz) return sec.getBlockState(x & 15, y & 15, z & 15); int a = (x >> 4) - tx + 1, b = (z >> 4) - tz + 1; LevelChunk c = a < 0 || a > 2 || b < 0 || b > 2 ? null : TR[b * 3 + a]; return c == null ? net.minecraft.world.level.block.Blocks.STONE.defaultBlockState() : c.getBlockState(P.set(x, y, z)); }
        @Override public Clase en(int x, int y, int z) { return Libreta.de(s(x, y, z)); }
        @Override public int luz(int x, int y, int z) { P.set(x, y, z); return l.getBrightness(LightLayer.SKY, P) << 4 | l.getBrightness(LightLayer.BLOCK, P); }
        @Override public int bioma(int x, int y, int z) { return Libreta.familia(l, P.set(x, y, z)); }
        @Override public int color(Clase c, int x, int y, int z, int s) { return Libreta.color(l, c, P.set(x, y, z), s); }
        @Override public boolean yunque(int x, int y, int z) { for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) for (int k = -1; k <= 1; k++) { Cubo c = CUBOS.get(SectionPos.asLong(cx + i, cy + j, cz + k)); if (c != null) for (BlockPos b : c.yunques) if (Math.abs(b.getX() - x) < 13 && Math.abs(b.getY() - y) < 8 && Math.abs(b.getZ() - z) < 13) return true; } return false; }
        @Override public void mata(Clase c, int x, int y, int z, float sx, float sy, float sz, int luz, Hojas h) { Libreta.mata(l, c, P.set(x, y, z), sx, sy, sz, luz, h); }
    };
    static String dice() { int m = 0, c = 0, s = 0, h = 0, k = 0; for (Tarjeta.Trozo t : PINTA) { m += t.cuadros(0); c += t.cuadros(1); s += t.cuadros(2); k += t.cuadros(3); } for (Cubo q : CUBOS.values()) h += q.setas.size(); return CUBOS.size() + " cubos, " + PINTA.size() + " con algo, motas " + m + ", cuerpos " + c + ", suelos " + s + ", matas " + k + ", hongos " + h + ", resiembras " + resiembras; }
}
