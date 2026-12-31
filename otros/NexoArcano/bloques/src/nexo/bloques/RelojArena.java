package nexo.bloques;

import java.io.IOException;
import java.util.List;
import nexo.materia.*;
import nexo.motor.Mate;

/** Segador del Pacto: elijo un plazo contra una presa (corto, medio o largo; cuánto dura lo decide el juego), firmo con la pluma y doy vuelta el reloj. La arena es materia de verdad: cae por donde la dejo caer. «plazo» es un pedido propuesto: el juego todavía no lo tiene. */
final class RelojArena extends Gesto {
    private static final int QUIETO = 0, FIRMADO = 1, GIRADO = 2, ESPERA = 3, CORRE = 4, NIEGA = 5, AN = 208, AL = 140, RX = 144, RY = 70, PX = 8, PY = 12, PAN = 68, PAL = 116; private static final String[] PLAZOS = {"Corto", "Medio", "Largo"}; private static final int[] GRANOS = {330, 620, 900};
    private final byte arena, viva, muerta, negra, sube, tinta, corre, cera; private final Cuerpo vidrio = vidrio(); private final Cosa marco, pluma; private int fase, bolsa = -1, tintas, minX, maxX; private float reloj, ang, meta, antes, gira0, pasos, px = 14, py = 86, ux, uy, tiembla; private boolean conPluma, conReloj, llego, dijo; private String razon = "";

    RelojArena(Interfaz u) throws IOException {
        super(u); Materiales t = new Materiales(u.rec.texto("comun/materia/comun.txt"), u.rec.texto("comun/materia/segador_del_pacto.txt")); ventana(AN, AL, t); arena = t.de("arena"); viva = t.de("arena_viva"); muerta = t.de("arena_muerta"); negra = t.de("arena_negra"); sube = t.de("arena_sube"); tinta = t.de("tinta"); corre = t.de("tinta_cae"); cera = t.de("cera");
        Pintor p = u.clase.pintor; Forma f = new Forma(); for (int s = -1; s <= 1; s += 2) { mueble(f, -28, s < 0 ? -56 : 49, -14, 56, 7, 28, p.de("madera")); mueble(f, -24, s < 0 ? -49 : 46, -11, 48, 3, 22, p.de("madera_clara")); for (int z = -1; z <= 1; z += 2) { mueble(f, s * 23 - 2, -46, z * 9 - 2, 4, 92, 4, p.de("madera")); mueble(f, s * 23 - 3, -3, z * 9 - 3, 6, 6, 6, p.de("madera_clara")); } } f.listo(); marco = new Cosa(f, Cosa.INTERFAZ); pluma = new Cosa(Forma.relieve(p.cuadro("pluma", 0), p.de("pluma")), Cosa.INTERFAZ);
        for (int y = 134; y < AL; y++) for (int x = 0; x < AN; x++) materia.pintar(x, y, Materiales.PARED, Lienzo.tono(p.cuadro("madera", 0)[(y - 134 & 15) * 16 + (x & 15)], y == 134 ? 1.25f : .8f)); materia.mover(vidrio, RX, RY, 0);
    }
    /** Caja grande hecha de cajas de hasta 16, para que la textura no se estire. */
    private static void mueble(Forma f, float x, float y, float z, float an, float al, float fo, Pintor.Tela t) { for (float j = 0; j < al; j += 16) for (float k = 0; k < fo; k += 16) for (float i = 0; i < an; i += 16) { int a = f.nv; f.caja(0, 0, 0, Math.min(16, an - i), Math.min(16, al - j), Math.min(16, fo - k), t, -1, false); for (int n = a; n < f.nv; n++) { f.v[n * 9] += x + i; f.v[n * 9 + 1] += y + j; f.v[n * 9 + 2] += z + k; } } }
    private static Cuerpo vidrio() {
        Cuerpo c = new Cuerpo(40, 94); for (int y = 0; y < 94; y++) { float t = Math.abs(y + .5f - 47), d = t < 2 ? 1 : t < 14 ? 1 + (t - 2) * 1.33f : t < 42 ? 17 : 17 - (t - 42) * 1.2f; for (int x = 0; x < 40; x++) { float q = Math.abs(x + .5f - 20); int i = y * 40 + x; if (t < 45 && q < d) { c.forma[i] = Cuerpo.DENTRO; c.imagen[i] = t > 15 && t < 38 && x == 5 ? 0xa0ffffff : t > 20 && t < 32 && x == 6 ? 0x60ffffff : 0x1cd8d0f0; } else if (q < d + (t < 15 && t > 2 || t > 41 ? 4 : 2)) { c.forma[i] = Cuerpo.PARED; c.imagen[i] = q >= d + (t < 15 && t > 2 || t > 41 ? 3 : 1) || t >= 46 ? 0xff3a3450 : x < 20 ? 0xffe0dcf0 : 0xff9a94b4; } } } return c;
    }

    void entrar() {} boolean ocupado() { return fase == ESPERA; } String huella() { return fase + " " + bolsa; }
    private void fase(int n) { fase = n; reloj = 0; u.cambio(); }
    void casilla(int i) { if (fase > FIRMADO) return; bolsa = bolsa == i ? -1 : i; u.cambio(); }
    void boton(int i) { if (fase == CORRE) { materia.cambiar(viva, arena, 0, 0, AN - 1, AL - 1); materia.cambiar(cera, Materiales.VACIO, 0, 0, AN - 1, AL - 1); meta = 0; } if (fase == FIRMADO || fase == CORRE) borrar(); }
    private void borrar() { materia.cambiar(tinta, Materiales.VACIO, 0, 0, AN - 1, AL - 1); tintas = 0; px = 14; py = 86; fase(QUIETO); }
    boolean abajo(float x, float y) {
        if (x < PX + PAN + 4) { if (fase != QUIETO) return false; conPluma = true; if (tintas == 0) { minX = 999; maxX = -1; } ux = x; uy = y; px = x; py = y; raya(x, y); return true; } if (fase != FIRMADO && fase != GIRADO || bolsa < 0) return false; conReloj = true; antes = rumbo(x, y); gira0 = ang; return true;
    }
    private static float rumbo(float x, float y) { return (float) Math.toDegrees(Math.atan2(y - RY, x - RX)); }
    void mueve(float x, float y) { if (conPluma) { int n = (int) Math.ceil(Math.max(Math.abs(x - ux), Math.abs(y - uy))); for (int i = 1; i <= n; i++) raya(ux + (x - ux) * i / n, uy + (y - uy) * i / n); ux = px = x; uy = py = y; } if (conReloj && Math.hypot(x - RX, y - RY) > 8) { float r = rumbo(x, y), g = r - antes; antes = r; if (g > 180) g -= 360; if (g < -180) g += 360; ang = Mate.topar(ang + g, -190, 190); } }
    /** La tinta queda donde pasa la punta, solo en el lugar de la firma. */
    private void raya(float x, float y) { int a = Math.round(x), b = Math.round(y); if (a < PX + 5 || a > PX + PAN - 6 || b < 74 || b > 104) return; for (int j = 0; j < 2; j++) if (materia.que(a, b + j) == 0) { materia.pintar(a, b + j, tinta, j == 0 ? 0xff3a0e4a : 0xff5a1a70); tintas++; } minX = Math.min(minX, a); maxX = Math.max(maxX, a); }
    void arriba() {
        if (conPluma) { conPluma = false; if (tintas >= 40 && maxX - minX >= 28) fase(FIRMADO); px = 14; py = 86; }
        if (conReloj) { conReloj = false; boolean vuelta = Math.abs(ang) > 120; if (vuelta) { meta = ang > 0 ? 180 : -180; if (fase != GIRADO) fase(GIRADO); } else { meta = 0; if (fase == GIRADO) fase(FIRMADO); } }
    }
    void dos(float abre, float gira) { if (conPluma || conReloj) arriba(); }
    void respuesta(boolean si, String razon) { if (fase != ESPERA) return; llego = true; dijo = si; this.razon = razon == null ? "" : razon; }

    private void todo(byte a, byte b) { materia.cambiar(a, b, 0, 0, AN - 1, AL - 1); }
    void actualizar(float dt) {
        reloj += dt; float c = dt * 60; if (!conReloj) { float d = meta - ang; ang = Math.abs(d) < .7f ? meta : ang + d * (1 - (float) Math.exp(-dt * 8)); }
        if (fase <= FIRMADO && Math.abs(ang) < 2) { int quiere = bolsa < 0 ? 0 : GRANOS[bolsa], hay = materia.contar(arena); if (hay < quiere) materia.llenar(vidrio, arena, Math.min(14, quiere - hay)); else if (hay > quiere) materia.sacar(arena, Math.min(14, hay - quiere), 0, 0, AN - 1, AL - 1); }
        switch (fase) {
            case GIRADO: if (!conReloj && Math.abs(ang) == 180 && reloj > 1.2f) { fase(ESPERA); llego = false; u.pedir("plazo", new byte[] {(byte) (bolsa + 1)}); } break;
            case ESPERA: if (llego && reloj > .5f) { llego = false; if (dijo) { fase(CORRE); sello(); } else { if (razon.equals("materiales")) todo(arena, muerta); else if (razon.equals("mala")) { todo(arena, negra); todo(tinta, corre); } else todo(arena, sube); fase(NIEGA); } } break;
            case CORRE: materia.cambiar(arena, viva, RX - 20, RY + 1, RX + 20, AL - 1); break;
            case NIEGA: if (razon.equals("mala")) tiembla = reloj < 1.6f ? 1 : 0; if (reloj > 2) { meta = 0; if (razon.equals("mala")) materia.sacar(corre, 6, 0, 0, 90, AL - 1); if (Math.abs(ang) < 1 && reloj > 2.8f) { todo(muerta, arena); todo(negra, arena); todo(sube, arena); boolean mala = razon.equals("mala"); if (mala) { todo(corre, Materiales.VACIO); borrar(); } else fase(FIRMADO); } } break;
        }
        float t = tiembla > 0 ? (float) Math.sin(reloj * 55) * 3 : 0; materia.mover(vidrio, RX, RY, Math.round(ang + t)); pasos = Math.min(3, pasos + c); while (pasos >= 1) { pasos--; materia.paso(); } recoge();
    }
    /** Un grano que se escape al girar muy rápido vuelve al vidrio: el plazo nunca se acorta. */
    private void recoge() { for (byte m : new byte[] {arena, viva, muerta, negra}) { int n = materia.sacar(m, 40, 0, 122, AN - 1, 133); if (n > 0) materia.llenar(vidrio, m, n); } }
    /** Un sello de lacre sobre la firma: el juego dijo que sí. */
    private void sello() { int cx = PX + PAN - 15, cy = 112; for (int y = -7; y <= 7; y++) for (int x = -7; x <= 7; x++) { float r = (float) Math.hypot(x, y) + (Pintor.az(x + 9, y + 9, 51) - .5f) * 1.4f; if (r > 7) continue; boolean marca = Math.abs(x) == Math.abs(y) && Math.abs(x) < 4 || Math.abs(y) == 3 && Math.abs(x) < 4; materia.pintar(cx + x, cy + y, cera, marca ? 0xffe07ab0 : r > 5.6f ? x + y < 0 ? 0xffc83a7a : 0xff5a0c34 : 0xff8a1450); } u.ambiente.trozos(u.clase.brasa[0] + .5f, u.clase.brasa[1] + 1, u.clase.brasa[2] + 1, u.clase.pintor.cuadro("brasa_viva", 0), 12); }

    void cosas(List<Cosa> l) {
        float cx = x + RX, cy = y + RY, t = tiembla > 0 ? (float) Math.sin(reloj * 55) * 3 : 0; marco.matriz = Mate.cadena(u.lugarPlano(cx, cy, 0), Mate.girar(0, 9), Mate.girar(1, -13), Mate.girar(2, -Math.round(ang + t))); marco.encanto = fase == CORRE ? 1 : 0; marco.luz = 15; l.add(marco);
        float flota = conPluma ? 0 : 2 * Mate.vaiven(u.hora * 2.4f), guia = fase == QUIETO && !conPluma ? (u.hora * .5f) % 1 * 44 : 0; pluma.visible = fase == QUIETO; pluma.matriz = Mate.cadena(u.lugarPlano(x + px + guia, y + py + flota, 40), Mate.girar(0, 10), Mate.girar(1, -18), Mate.escalar(2, 2, 2), Mate.mover(-.6f, -.8f, -8)); l.add(pluma);
    }
    void fondo(Lienzo l, int x, int y) {
        l.teja(x, y, AN, AL, "pizarra", .6f, 0); int a = x + PX, b = y + PY; l.caja(a + 2, b + 2, PAN, PAL, 0x90000000); l.teja(a, b, PAN, PAL, "papel", 1, 0); l.borde(a, b, PAN, PAL, 0xfff4ecd4, 0xff8a7a58); for (int k = 0; k < 2; k++) { int j = k == 0 ? b - 4 : b + PAL - 2; l.caja(a - 3, j, PAN + 6, 6, 0xff24140c); l.caja(a - 2, j + 1, PAN + 4, 4, 0xff80543a); l.caja(a - 2, j + 1, PAN + 4, 1, 0xffc08c62); }
        l.centrado(a + PAN / 2, b + 10, "Pacto", Interfaz.TINTA, false); for (int k = 0; k < 5; k++) for (int i = 8; i < PAN - (k == 4 ? 26 : 8); i++) if (Pintor.az(i / 3, k, 61) > .22f) l.punto(a + i, b + 26 + k * 6, 0xff5a4a3a); for (int i = 8; i < PAN - 7; i += 3) l.caja(a + i, b + 93, 2, 1, 0xff5a4a3a); l.punto(a + 6, b + 89, 0xff5a4a3a); l.punto(a + 8, b + 89, 0xff5a4a3a); l.punto(a + 7, b + 90, 0xff5a4a3a); l.punto(a + 6, b + 91, 0xff5a4a3a); l.punto(a + 8, b + 91, 0xff5a4a3a);
    }
    void panel(Lienzo l, int x, int y, int an, int al) {
        String t = fase == QUIETO ? bolsa < 0 ? "Elige un plazo contra tu presa y firma." : "Firma con la pluma." : fase == FIRMADO ? bolsa < 0 ? "Elige el plazo." : "Da vuelta el reloj." : fase == GIRADO ? "Puedes devolverlo." : fase == ESPERA ? "El pacto escucha…" : fase == CORRE ? "Aceptado. El plazo corre." : razon.equals("materiales") ? "Le falta algo al pacto." : razon.equals("mala") ? "Tu senda no puede pactar." : "Aquí el tiempo no corre."; int j = y + 1; for (String s : l.letra.partir(t, an - 4, false)) { l.texto(x + 1, j, s, Interfaz.TINTA, false, false); j += 10; }
        int cx = x + an / 2, paso = Math.min(44, an / 3), y1 = al > 130 ? y + 36 : y + 26; for (int i = 0; i < 3; i++) { int px = cx - paso * 3 / 2 + i * paso + (paso - 30) / 2; l.casilla(px, y1, 30, 30, u.clase.panel); l.sprite(px + 7, y1 + 7, "bolsa" + (i + 1), 0); if (bolsa == i) l.borde(px - 1, y1 - 1, 32, 32, -1, -1); l.centrado(px + 15, y1 + 35, PLAZOS[i], Interfaz.TINTA, false); u.zona("casilla", i, px, y1, 30, 44); }
        if (fase == CORRE) u.botonDe(l, x, y + al - 21, an, "Otro pacto", 0); else if (fase == FIRMADO) u.botonDe(l, x, y + al - 21, an, "Borrar firma", 0);
    }
}
