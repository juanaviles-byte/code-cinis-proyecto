package nexo.motor;

import java.io.IOException;
import nexo.materia.*;

/** El reloj de arena en su versión base, la del libro: elijo un plazo, firmo con la pluma y lo doy vuelta. Misma ficha, mismos estados y misma arena que «RelojArena» de Bloques: cambia la forma, no lo que hace. */
public final class RelojBase extends ArtefactoBase {
    static final int AN = 54, AL = 50, RX = 38, RY = 27; private static final float G = .32f, CX = RX * G, CY = 1 + (AL - RY) * G, CZ = 3.2f; private static final int[] GRANOS = {80, 150, 215}; private static final int FA = 2, FB = 20, FC = 25, FD = 38, BASTA = 24; private static final float BX = 2.8f, BP = 5.2f;
    private final Cuerpo vidrio = vidrio(); private final byte arena, viva, muerta, negra, sube, tinta, corre; private final Parte armazon = parte("reloj"), bolsas = parte("bolsas"), sello = parte("sello"), pluma = parte("pluma");
    private int bolsa = -1, tintas, minX = 99, maxX = -1, encendido = -1; private float ang, meta, antes, ux, uy, px = 4, py = 32, ofrece; private boolean escribe, gira;

    public RelojBase(Escena e, Recursos rec) throws IOException {
        super(e, rec, "segador_del_pacto", "atril", atril(), AN, AL, G, 0, 1, CZ); alto = 16.4f; arena = de("arena"); viva = de("arena_viva"); muerta = de("arena_muerta"); negra = de("arena_negra"); sube = de("arena_sube"); tinta = de("tinta"); corre = de("tinta_cae"); materia.mover(vidrio, RX, RY, 0);
        Malla m = sello.m; m.torno(new float[] {1.05f, 0, 1.15f, .12f, .95f, .26f, .8f, .2f, 0, .2f}, 14, .1f, Malla.rgb(0x8a1450)); for (int s = -1; s <= 1; s += 2) m.caja(0, .24f, s * .42f, .9f, .1f, .16f, .03f, .1f, Malla.rgb(0xe07ab0, .2f)); m.caja(0, .24f, 0, .2f, .1f, .5f, .03f, .1f, Malla.rgb(0xe07ab0, .2f)); m.listo();
        m = pluma.m; int caña = Malla.rgb(0xe8dcc0), barba = Malla.rgb(0x5a2a78), filo = Malla.rgb(0x8a4ab0); m.caja(0, .35f, 0, .16f, .7f, .16f, .05f, .1f, Malla.rgb(0x1c0e22)).caja(0, 2.4f, 0, .2f, 3.6f, .2f, .06f, .1f, caña); for (int i = 0; i < 6; i++) { float w = .7f + .5f * (float) Math.sin((i + 1) * .5f); m.caja(-w / 2, 1.9f + i * .58f, 0, w, .5f, .12f, .05f, .1f, i % 2 == 0 ? barba : filo).caja(w * .4f, 2.0f + i * .58f, 0, w * .8f, .5f, .12f, .05f, .1f, barba); } m.listo();
    }
    /** La mesa de tablas y el pergamino de pie, sostenido por dos varas. */
    private static Maqueta atril() {
        Maqueta m = new Maqueta(17, 16, 10); for (int z = 0; z < 10; z++) for (int x = 0; x < 17; x++) m.pon(x, 0, z, z % 3 == 2 ? 0x24140c : Mate.azar(x / 4, z, 71) > .5f ? 0x4e2e1c : 0x5a3824); for (int y = 2; y < 14; y++) for (int x = 0; x < 7; x++) m.pon(x, y, 2, Mate.azar(x, y, 72) > .7f ? 0xd8cba8 : 0xe6dabb);
        for (int x = 0; x < 7; x++) m.pon(x, 14, 2, 0x80543a).pon(x, 1, 2, 0x80543a).pon(x, 14, 3, 0x9a6a4a).pon(x, 1, 3, 0x9a6a4a); return m.ordenar();
    }
    /** Medio ancho del vidrio a cierta distancia de la cintura. */
    private static float hueco(float q) { return q < 1 ? 1 : q < 7 ? 1 + (q - 1) * 1.33f : 9; }
    private static Cuerpo vidrio() { Cuerpo c = new Cuerpo(24, 44); for (int y = 0; y < 44; y++) for (int x = 0; x < 24; x++) { float q = Math.abs(y + .5f - 22), d = hueco(q), a = Math.abs(x + .5f - 12); int i = y * 24 + x; if (q < 20 && a < d) c.forma[i] = Cuerpo.DENTRO; else if (a < d + (q < 8 ? 3 : 2)) c.forma[i] = Cuerpo.PARED; } return c; }
    /** Madera redondeada, herrajes de cobre oscuro y vidrio de borde azul: los mismos materiales de los demás objetos del libro. */
    private void tallar(int brillo) {
        encendido = brillo; float g = brillo / 8f; int madera = Malla.rgb(0x66402a), canto = Malla.rgb(0x80543a), metal = Malla.rgb(0x6a6878), azul = Malla.rgb(0x2b3c58), claro = Malla.rgb(0xcfdfe8, .12f), runa = Malla.rgb(g > .1f ? 0xc878f0 : 0x2e2a38, .9f * g); Malla m = armazon.m; m.vaciar();
        for (int s = -1; s <= 1; s += 2) { m.caja(0, s * 7.35f, 0, 9.6f, .9f, 6.4f, .16f, .1f, madera).caja(0, s * 6.75f, 0, 8.6f, .5f, 5.6f, .1f, .1f, canto); for (int z = -1; z <= 1; z += 2) { m.caja(s * 4.2f, 0, z * 2.3f, .62f, 13.4f, .62f, .1f, .1f, madera).caja(s * 4.2f, 0, z * 2.3f, .95f, .95f, .95f, .14f, .1f, metal); } for (int k = -1; k <= 1; k++) m.caja(k * 2.8f, s * 7.35f, 3.22f, .7f, .42f, .12f, .03f, .1f, runa); }
        for (int s = -1; s <= 1; s += 2) for (int v = -1; v <= 1; v += 2) { m.caja(s * 3.05f, v * 4.3f, 0, .26f, 4.2f, .5f, .05f, .1f, s < 0 ? claro : azul); for (int k = 0; k < 6; k++) m.caja(s * (hueco(k + 1.5f) + .6f) * G, v * (k + 1.5f) * G, 0, .5f, .36f, .5f, .05f, .1f, s < 0 ? claro : azul); } m.caja(0, 0, 0, 1.3f, .3f, 1.3f, .06f, .1f, metal); m.listo();
    }
    private void coser() { Malla m = bolsas.m; m.vaciar(); for (int k = 0; k < 4; k++) for (int j = 0; j < 3; j++) if (Mate.azar(j, k, 74) > .15f) m.caja(1.5f + j * 2 , 12.6f - k * .95f, 3.05f, 1.3f + .5f * Mate.azar(j, k, 75), .2f, .08f, .02f, .1f, Malla.rgb(0x5a4a3a)); m.caja(3.5f, 5.0f, 3.05f, 5.6f, .12f, .08f, .02f, .1f, Malla.rgb(0x5a4a3a)); for (int i = 0; i < 3; i++) { float k = .75f + i * .3f, x = BX + i * BP, y = 1 + (bolsa == i ? .35f : 0), z = 7.7f; int c = Malla.rgb(bolsa == i ? 0xb0785a : 0x80543a, bolsa == i ? .22f : 0); m.caja(x, y + .7f * k, z, 1.7f * k, 1.4f * k, 1.5f * k, .3f * k, .1f, c).caja(x, y + 1.6f * k, z, .8f * k, .5f * k, .8f * k, .12f * k, .1f, c).caja(x, y + 1.42f * k, z, 1.0f * k, .16f * k, 1.0f * k, .04f, .1f, Malla.rgb(0xd2ae74)).caja(x, y + 1.9f * k, z, .6f * k, .14f * k, .6f * k, .04f, .1f, Malla.rgb(0xe0c088, .1f)); } m.listo(); }

    @Override float[] ocupa() { return new float[] {-.2f, 17.4f, 0, 10, 16.4f}; } @Override boolean plano(byte q) { return q == tinta || q == corre; } @Override float frente() { return 2.96f; }
    String clave() { return "plazo"; } byte[] datos() { return new byte[] {(byte) (bolsa + 1)}; } String[] letreros() { return new String[] {es("listo") ? "Devolver" : "Borrar firma", "Otro pacto"}; } @Override void empezar() { bolsa = -1; meta = ang = 0; }
    private boolean firmado() { return tintas >= BASTA && maxX - minX >= 8; }
    /** Una bolsa pone la arena; la pluma sigue al dedo sobre el pergamino; el reloj gira con el dedo y, si pasa de la mitad, cae al otro lado. */
    @Override void toma(float x, float y, float asp) {
        if (!es("listo") && meta != 0) return; // está cayendo al otro lado: nada se cambia a mitad de camino
        if (!es("listo")) { int i = cual(x, y, asp, BX, BP, 3, 2, 7.7f, 1.8f); if (i >= 0) { bolsa = bolsa == i ? -1 : i; coser(); return; }
            float[] q = pared(x, y, asp, 3); if (q[0] < 7.4f) { if (firmado()) return; if (es("quieto")) poner("tomado"); escribe = true; ux = columna(q[0]); uy = fila(q[1]); if (uy < FC || uy > FD) uy = Mate.topar(uy, FC, FD); px = ux; py = uy; raya(ux, uy); return; } }
        if (bolsa < 0 || !firmado()) return; gira = true; antes = rumbo(x, y, asp);
    }
    private float rumbo(float x, float y, float asp) { float[] q = pared(x, y, asp, CZ); return (float) Math.toDegrees(Math.atan2(q[1] - CY, q[0] - CX)); }
    @Override void sigue(float x, float y, float asp) {
        if (escribe) { float[] q = pared(x, y, asp, 3); float a = Mate.topar(columna(q[0]), FA, FB), b = Mate.topar(fila(q[1]), FC, FD); int n = (int) Math.ceil(Math.max(Math.abs(a - ux), Math.abs(b - uy))); for (int i = 1; i <= n; i++) raya(ux + (a - ux) * i / n, uy + (b - uy) * i / n); ux = px = a; uy = py = b; }
        if (gira) { float[] q = pared(x, y, asp, CZ); if (Math.hypot(q[0] - CX, q[1] - CY) < 1) return; float r = rumbo(x, y, asp), g = antes - r; antes = r; if (g > 180) g -= 360; if (g < -180) g += 360; ang = Mate.topar(ang + g, -195, 195); }
    }
    private void raya(float x, float y) { int a = Math.round(x), b = Math.round(y); if (a < FA || a > FB || b < FC || b > FD || materia.que(a, b) != NADA) return; materia.poner(a, b, tinta); tintas++; minX = Math.min(minX, a); maxX = Math.max(maxX, a); }
    @Override boolean encima(float x, float y, float asp) { if (firmado()) return false; float[] q = pared(x, y, asp, 3); float f = fila(q[1]); return q[0] > -.5f && q[0] < 7.4f && f > FC - 6 && f < FD + 4; } // en el renglón de la firma se escribe; más arriba y más abajo, la hoja
    @Override void suelta() { escribe = false; if (gira) { gira = false; meta = Math.abs(ang) > 110 ? ang > 0 ? 180 : -180 : 0; if (meta == 0 && es("listo")) poner("tomado"); } }
    @Override boolean agarra() { return gira || escribe; }
    @Override void corta() { boolean g = gira, l = es("listo"); super.corta(); if (!g) return; meta = l ? ang > 0 ? 180 : -180 : 0; if (l && !es("listo")) poner("listo"); }
    @Override float[] guia(int i) { return i < 3 ? punto(BX + i * BP, 2, 7.7f) : i == 3 ? punto(3.5f, Y(32), 3) : punto(CX, CY, CZ); }

    void llega(String n) {
        if (n.equals("quieto")) { meta = 0; for (byte b : new byte[] {tinta, corre, sube, muerta, negra, viva, arena}) todo(b, NADA); if (bolsa >= 0 && (Math.abs(ang) > 1)) ang = 0; tintas = 0; minX = 99; maxX = -1; coser(); }
        else if (n.equals("materiales")) todo(arena, muerta); else if (n.equals("lugar")) todo(arena, sube); else if (n.equals("mala")) { todo(arena, negra); todo(tinta, corre); }
    }
    /** Después de un «no», el reloj vuelve a su lugar con su arena; la firma queda, salvo en mala senda. */
    @Override void volver() { boolean mala = es("mala"); meta = 0; for (byte b : new byte[] {muerta, negra, sube}) todo(b, NADA); if (mala) poner("quieto"); else { ang = 0; poner("tomado"); } }
    @Override void deshacer() { if (es("aceptado")) bolsa = -1; if (es("listo")) { meta = 0; poner("tomado"); } else poner("quieto"); } @Override boolean medias() { return es("tomado") && tintas > 0; }

    void vive(float dt) {
        if (!gira) { ang += Math.abs(meta - ang) < .7f ? meta - ang : (meta - ang) * (1 - (float) Math.exp(-dt * 7)); if (es("tomado") && Math.abs(ang) == 180 && bolsa >= 0 && firmado()) { poner("listo"); ofrecer(); } }
        if (es("quieto") || es("tomado")) if (Math.abs(ang) < 2) { int hay = materia.contar(arena), quiere = bolsa < 0 ? 0 : GRANOS[bolsa]; if (hay < quiere) materia.llenar(vidrio, arena, Math.min(4, quiere - hay)); else if (hay > quiere) materia.sacar(arena, Math.min(4, hay - quiere), 0, 0, AN - 1, AL - 1); }
        if (es("aceptado")) materia.cambiar(arena, viva, RX - 11, RY + 1, RX + 11, AL - 1); float tiembla = es("mala") && reloj < 1.6f ? 3 * (float) Math.sin(reloj * 55) : 0, a = Math.round(ang + tiembla); materia.mover(vidrio, RX, RY, a);
        int b = es("aceptado") ? Math.round(5 + 3 * Mate.vaiven(e.hora * 2)) : 0; if (b != encendido) tallar(b); armazon.en(Mate.mover(CX, CY, CZ), Mate.girar(2, -a)); float s = es("aceptado") ? Mate.paso(0, .35f, reloj) : 0; sello.ver = s > 0; sello.en(Mate.mover(5.3f, 3.2f, 3.05f + 3 * (1 - s)), Mate.girar(0, 90), Mate.escalar(s, s, s));
        boolean firma = !firmado() && (es("quieto") || es("tomado")); pluma.ver = firma; float t = e.hora; if (firma && !escribe) { float u = (t * .4f) % 1; px += (4 + 13 * u - px) * Math.min(1, dt * 9); py += (31 - 2 * (float) Math.sin(u * 12) - py) * Math.min(1, dt * 9); } pluma.en(Mate.mover(X(px), Y(py), 3.1f + (escribe ? 0 : .6f)), Mate.girar(2, -24), Mate.girar(0, 22));
        if (bolsa < 0 && firmado() || es("quieto") && bolsa < 0) for (int i = 0; i < 3; i++) { float v = .5f + .5f * Mate.vaiven(t * 2.4f - i * .7f); seña(BX + i * BP, 3.6f + i * .55f + .2f * v, 7.7f, .32f, 0xe0b0ff, .25f + .75f * v); }
        if (es("tomado") && bolsa >= 0 && firmado() && !gira && Math.abs(ang) < 2) for (int i = 0; i < 16; i++) { double q = 2.4 - i * .12 - (t * 1.2) % 1 * .12; float f = i / 16f; seña(CX + 8.6f * (float) Math.cos(q), CY + 8.6f * (float) Math.sin(q), CZ + 1, .42f, 0xd49aff, f); } // un arco muestra hacia dónde darlo vuelta
    }
    float luz(byte q) { return q == viva ? .75f : plano(q) ? 0 : .16f; } @Override float[] foco() { return new float[] {CX, CY + 3, CZ + 3, es("aceptado") ? 80 : 40}; }
}
