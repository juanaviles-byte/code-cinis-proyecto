package nexo.bloques;

import java.io.IOException;
import java.util.*;
import nexo.materia.*;
import nexo.motor.Mate;

/** Juramento: primero se lee, con tiempo; después aparece «Firmar». La firma quema el papel y, si el juego acepta, arde y se hunde en él. */
final class JuramentoBloques extends Gesto {
    static final String TEXTO = "Juro volver a encender cada brasa que apague."; private static final int LEE = 0, FIRMA = 1, ESPERA = 2, ARDE = 3, HECHO = 4, HUMO = 5, AN = 208, AL = 140, C = 3, X0 = 98, Y0 = 28; private static final float LECTURA = 4;
    private final byte ascua, quemado, pavesa, llama, jura, humo; private final Signo signo = new Signo(); private byte[] datos; private int fase; private float reloj, pasos, tiembla; private boolean dedo, llego, dijo, listo; private String razon = ""; private final Random r = new Random(12); private final Cosa pluma; private float px = X0 + 30, py = Y0 + 50;
    JuramentoBloques(Interfaz u) throws IOException { super(u); Materiales t = new Materiales(u.rec.texto("comun/materia/comun.txt"), u.rec.texto("comun/materia/papel.txt")); ventana(AN, AL, t); ascua = t.de("ascua"); quemado = t.de("quemado"); pavesa = t.de("pavesa"); llama = t.de("llama"); jura = t.de("juramento"); humo = t.de("humo"); pluma = new Cosa(Forma.relieve(u.clase.pintor.cuadro("pluma_sola", 0), u.clase.pintor.de("pluma_sola")), Cosa.INTERFAZ); }
    String titulo() { return "Juramento"; } void entrar() {} boolean ocupado() { return fase == ESPERA; } String huella() { return fase + " " + signo.puestas; } private void fase(int n) { fase = n; reloj = 0; u.cambio(); }
    void boton(int i) { if (fase == LEE && listo) { limpio(); fase(FIRMA); } else if (fase == HECHO) { limpio(); listo = false; fase(LEE); } else if (fase == FIRMA && i == 0) { todo(ascua, pavesa, .5f); todo(quemado, pavesa, .5f); signo.vaciar(); u.cambio(); } else if (fase == FIRMA && signo.puestas > 5) { datos = signo.datos(); llego = false; razon = ""; fase(ESPERA); u.pedir("juramento", datos); } }
    private void limpio() { materia.vaciar(); signo.vaciar(); } private void todo(byte a, byte b, float parte) { materia.cambiar(a, b, parte, 0, 0, AN - 1, AL - 1); materia.cambiar(a, Materiales.VACIO, 0, 0, AN - 1, AL - 1); }
    boolean abajo(float x, float y) { if (fase != FIRMA) return false; dedo = true; signo.levantar(); traza(x, y); return true; } void mueve(float x, float y) { if (dedo) traza(x, y); } void arriba() { dedo = false; signo.levantar(); } void dos(float abre, float gira) { arriba(); }
    private void traza(float x, float y) { px = x; py = y; int n = signo.puestas; signo.traza((x - X0) / C, (y - Y0) / C, (i, j) -> { materia.llenar(X0 + i * C, Y0 + j * C, X0 + i * C + C - 1, Y0 + j * C + C - 1, ascua); if (r.nextInt(3) == 0) materia.echar(X0 + i * C + 1, Y0 + j * C - 1, llama); }); if (n <= 5 && signo.puestas > 5) u.cambio(); }
    void respuesta(boolean si, String razon) { if (fase != ESPERA) return; llego = true; dijo = si; this.razon = razon == null ? "" : razon; }
    void actualizar(float dt) {
        reloj += dt; tiembla = Math.max(0, tiembla - dt); switch (fase) {
            case LEE: if (!listo) { if (reloj > LECTURA) { listo = true; u.cambio(); } else if ((int) (reloj * 10) != (int) ((reloj - dt) * 10)) u.cambio(); } break;
            case ESPERA: if (llego && reloj > .45f) { llego = false; if (dijo) fase(ARDE); else if (razon.equals("materiales")) { todo(ascua, humo, .5f); todo(quemado, humo, .5f); fase(HUMO); } else { tiembla = 1.1f; fase(FIRMA); } } break;
            case ARDE: { int b = AL - 1 - (int) (reloj / 1.3f * AL); if (b >= -8) { materia.cambiar(quemado, jura, .5f, 0, Math.max(0, b - 4), AN - 1, b + 6); materia.cambiar(ascua, jura, .5f, 0, Math.max(0, b - 4), AN - 1, b + 6); } if (reloj > 2.2f) { limpio(); fase(HECHO); } break; }
            case HUMO: if (reloj > 1.8f) { signo.vaciar(); fase(FIRMA); } break;
        }
        pasos = Math.min(3, pasos + dt * 60); while (pasos >= 1) { pasos--; materia.paso(); }
    }
    void cosas(List<Cosa> l) { pluma.visible = fase == FIRMA && (dedo || signo.puestas == 0) || tiembla > 0; if (!pluma.visible) return; float q = dedo ? 0 : 2 * Mate.vaiven(u.hora * 2.4f), t = tiembla > 0 ? (float) Math.sin(tiembla * 50) * 3 : 0; pluma.matriz = Mate.cadena(u.lugarPlano(x + px + t, y + py + q, 40), Mate.girar(0, 10), Mate.girar(1, -18), Mate.escalar(2, 2, 2), Mate.mover(-.6f, -.8f, -8)); l.add(pluma); }
    void fondo(Lienzo l, int x, int y) {
        l.teja(x, y, AN, AL, "c_tabla", .55f, 0); l.caja(x + 8, y + 8, 196, 130, 0x80000000); l.teja(x + 6, y + 6, 196, 130, "c_papel", 1, 0); l.borde(x + 6, y + 6, 196, 130, 0xfff8f0d4, 0xff9a865c); for (int k = 0; k < 2; k++) { int j = y + (k == 0 ? 2 : 131); l.caja(x + 2, j, 204, 7, 0xff24140c); l.caja(x + 3, j + 1, 202, 5, 0xff80543a); l.caja(x + 3, j + 1, 202, 1, 0xffc08c62); }
        if (fase == LEE || fase == HECHO) { int j = y + 40; for (String s : l.letra.partir(TEXTO, 130, false)) { l.centrado(x + AN / 2, j, s, 0xff3a1408, false); j += 13; } l.caja(x + 44, y + 28, 120, 1, 0xff9a865c); l.caja(x + 44, j + 4, 120, 1, 0xff9a865c); byte[] d = u.guardados.get("firma"); if (d != null) for (int b = 0; b < 32; b++) for (int a = 0; a < 32; a++) if (Signo.hay(d, a, b)) l.punto(x + 88 + a, y + 92 + b, 0xff4a2e1c); if (fase == HECHO) sello(l, x + 146, y + 108); }
        else { int j = y + 28; for (String s : l.letra.partir(TEXTO, 82, false)) { l.texto(x + 13, j, s, 0xff3a1408, false, false); j += 11; } l.borde(x + X0 - 3, y + Y0 - 3, 102, 102, 0xff9a865c, 0xff9a865c); if (fase != HUMO && fase != ARDE) l.texto(x + X0, y + 15, "Firma aquí", 0xff4a3420, false, false); }
    }
    private static void sello(Lienzo l, int cx, int cy) { for (int y = -9; y <= 9; y++) for (int x = -9; x <= 9; x++) { float q = (float) Math.hypot(x, y) + (Pintor.az(x + 9, y + 9, 51) - .5f) * 1.4f; if (q > 9) continue; boolean m = Math.abs(x) + Math.abs(y) == 4 || x == 0 && Math.abs(y) < 3; l.punto(cx + x, cy + y, m ? 0xffffa070 : q > 7.4f ? x + y < 0 ? 0xffe05040 : 0xff6a0c14 : 0xffa81c20); } }
    void panel(Lienzo l, int x, int y, int an, int al) {
        String t = fase == LEE ? listo ? "Nadie te obliga. Firma solo si quieres." : "Nadie te obliga. Lee antes de firmar." : fase == FIRMA && razon.equals("lugar") ? "Aquí no se puede jurar. Tu firma sigue ahí." : fase == FIRMA ? signo.puestas > 5 ? "Puedes borrar o volver." : "Firma con el dedo." : fase == ESPERA ? "El papel escucha…" : fase == ARDE ? "La firma se hunde." : fase == HECHO ? "Jurado." : "Falta algo para sellarlo."; int j = u.parrafo(l, x + 1, y + 1, an - 4, t, Interfaz.TINTA); if (fase == LEE || fase == HECHO) j = u.parrafo(l, x + 1, j + 5, an - 4, "Te comprometes a volver a encender cada brasa que apagues.", Interfaz.TINTA); if (fase == LEE) u.parrafo(l, x + 1, j + 5, an - 4, "Si lo rompes, la tuya se ensucia hasta que lo repares.", Interfaz.TINTA);
        int b = y + al - 21; if (fase == LEE) { if (listo) u.botonDe(l, x, b, an, "Firmar", 0); else l.barra(x, b + 8, an, reloj / LECTURA, u.clase.acento); } else if (fase == HECHO) u.botonDe(l, x, b, an, "Leer de nuevo", 0); else if (fase == FIRMA && signo.puestas > 5) { int a = (an - 4) / 2; u.botonDe(l, x, b, a, "Borrar", 0); u.botonDe(l, x + a + 4, b, a, "Jurar", 1); }
    }
}
