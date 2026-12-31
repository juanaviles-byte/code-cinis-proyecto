package nexo.bloques;

import java.io.IOException;
import java.util.*;
import nexo.materia.*;
import nexo.motor.Mate;

/** Mi trazo y Mi marca: el dedo quema el papel; al levantarlo, el signo sube en cubos encendidos. Se graba o se vuelve ceniza. Pide lo mismo que en el libro. */
final class TrazoBloques extends Gesto {
    private static final int ELIGE = 0, DIBUJA = 1, SUBE = 2, AIRE = 3, ESPERA = 4, VUELA = 5, CAE = 6, AN = 208, AL = 140, C = 4, X0 = 40, Y0 = 6; private final boolean marca; private final String[] claves, nombres; private final byte ascua, quemado, pavesa, llama; private final Signo signo = new Signo(); private byte[] datos; private int fase, cual = -1; private float reloj, pasos, giro, vx, cerca = 1, x0, tiembla; private boolean dedo, llego, dijo, hecho; private String razon = ""; private Cosa aire; private final Random r = new Random(11);
    TrazoBloques(Interfaz u, boolean marca) throws IOException { super(u); this.marca = marca; claves = marca ? new String[] {"marca"} : new String[] {"trazo-chispa", "trazo-candil"}; nombres = marca ? new String[] {"Emblema"} : new String[] {"Chispa", "Candil"}; Materiales t = new Materiales(u.rec.texto("comun/materia/comun.txt"), u.rec.texto("comun/materia/papel.txt")); ventana(AN, AL, t); ascua = t.de("ascua"); quemado = t.de("quemado"); pavesa = t.de("pavesa"); llama = t.de("llama"); }
    String titulo() { return marca ? "Mi marca" : "Mi trazo"; } void entrar() {} boolean ocupado() { return fase == ESPERA; } String huella() { return fase + " " + cual + " " + signo.puestas; }
    private void fase(int n) { fase = n; reloj = 0; u.cambio(); }
    void casilla(int i) { if (fase > DIBUJA) return; cual = i; hecho = false; if (fase != DIBUJA) limpio(); fase(DIBUJA); }
    void boton(int i) {
        if (marca && fase == ELIGE) { casilla(0); return; } if (fase == DIBUJA) { borra(); u.cambio(); return; } if (fase != AIRE) return;
        if (i == 0) { fase(ESPERA); llego = false; razon = ""; u.pedir(claves[cual].replace('-', ':'), datos); } else ceniza();
    }
    /** El signo que se está dibujando o que espera en el aire: pasa a la otra vista tal como está. */
    void dejar(nexo.ficha.Estado s) { if (cual < 0) return; if (fase == ESPERA && llego && dijo) return; if (fase == DIBUJA && signo.puestas > 5) s.conSigno(claves[cual], signo.datos()); else if (fase >= SUBE && fase <= ESPERA) s.conSigno(claves[cual], datos); }
    void tomar(nexo.ficha.Estado s) { for (int i = 0; i < claves.length; i++) if (claves[i].equals(s.clave)) { cual = i; datos = s.signo.clone(); aire = new Cosa(Signo.cubos(datos, u.clase.pintor), Cosa.INTERFAZ); cerca = 1; fase(AIRE); } }
    private void limpio() { materia.vaciar(); signo.vaciar(); } private void borra() { todo(ascua, pavesa, .5f); todo(quemado, pavesa, .5f); signo.vaciar(); razon = ""; reloj = 0; }
    private void todo(byte a, byte b, float parte) { materia.cambiar(a, b, parte, 0, 0, AN - 1, AL - 1); materia.cambiar(a, Materiales.VACIO, 0, 0, AN - 1, AL - 1); }
    /** Los cubos dejan de sostenerse: cada uno cae hecho ceniza desde donde estaba. */
    private void ceniza() { for (int j = 0; j < 32; j++) for (int i = 0; i < 32; i++) if (Signo.hay(datos, i, j)) { int a = Math.round(AN / 2f + (i - 16) * C * cerca), b = Math.round(AL / 2f - 8 + (j - 16) * C * cerca); for (int k = 0; k < 6; k++) materia.echar(a + r.nextInt(C), b + r.nextInt(C), k == 0 ? llama : pavesa); } aire = null; fase(CAE); }
    boolean abajo(float x, float y) { if (marca && fase == ELIGE && u.guardados.get("marca") == null) casilla(0); if (fase == DIBUJA) { dedo = true; signo.levantar(); traza(x, y); return true; } if (fase == AIRE) { dedo = true; x0 = x; vx = 0; return true; } return false; }
    void mueve(float x, float y) { if (!dedo) return; if (fase == DIBUJA) traza(x, y); else if (fase == AIRE) { vx = (x - x0) * 1.2f; giro += vx; x0 = x; } } void arriba() { dedo = false; signo.levantar(); reloj = 0; }
    private void traza(float x, float y) { int n = signo.puestas; reloj = 0; signo.traza((x - X0) / C, (y - Y0) / C, (i, j) -> { for (int b = 0; b < C; b++) for (int a = 0; a < C; a++) if (Pintor.az(i * 4 + a, j * 4 + b, 71) > .06f) materia.poner(X0 + i * C + a, Y0 + j * C + b, ascua); if (r.nextInt(2) == 0) materia.echar(X0 + i * C + r.nextInt(C), Y0 + j * C - 1, llama); }); if (n == 0 && signo.puestas > 0) u.cambio(); }
    void dos(float abre, float gira) { if (fase == AIRE) { cerca = Mate.topar(cerca * abre, .7f, 1.4f); giro += gira; } else if (dedo) { dedo = false; signo.levantar(); } }
    void respuesta(boolean si, String razon) { if (fase != ESPERA) return; llego = true; dijo = si; this.razon = razon == null ? "" : razon; }
    void actualizar(float dt) {
        reloj += dt; tiembla = Math.max(0, tiembla - dt); if (aire != null && !dedo) { vx *= (float) Math.exp(-dt * 3); giro += vx + (fase == AIRE ? 9 * dt : 0); }
        switch (fase) {
            case DIBUJA: if (!dedo && signo.puestas > 5 && reloj > 1.15f) { datos = signo.datos(); aire = new Cosa(Signo.cubos(datos, u.clase.pintor), Cosa.INTERFAZ); giro = 0; vx = 0; cerca = 1; todo(ascua, llama, .3f); todo(quemado, pavesa, .12f); fase(SUBE); } break;
            case SUBE: if (reloj > .7f) fase(AIRE); break;
            case ESPERA: if (llego && reloj > .45f) { llego = false; if (dijo) { hecho = true; fase(VUELA); } else if (razon.equals("materiales")) ceniza(); else { tiembla = 1.1f; fase(AIRE); } } break;
            case VUELA: if (reloj < .8f) for (int k = 0; k < 4; k++) materia.echar(Math.round(AN / 2f + reloj * 40) - 12 + r.nextInt(24), Math.round(AL / 2f - reloj * 70) - 6 + r.nextInt(12), llama); if (reloj > 1) { aire = null; limpio(); fase(ELIGE); } break;
            case CAE: if (reloj > 1.6f) { signo.vaciar(); fase(DIBUJA); } break;
        }
        pasos = Math.min(3, pasos + dt * 60); while (pasos >= 1) { pasos--; materia.paso(); }
    }
    void cosas(List<Cosa> l) {
        if (aire == null) return; float s = fase == SUBE ? Mate.paso(0, .7f, reloj) : 1, v = fase == VUELA ? Mate.paso(0, 1, reloj) : 0, e = C * Mate.mezcla(1, cerca * .92f, s) * (1 - v), t = tiembla > 0 ? (float) Math.sin(tiembla * 50) * 3 * Math.min(1, tiembla) : 0, q = fase >= AIRE ? 2 * Mate.vaiven(u.hora * 1.8f) : 0;
        aire.matriz = Mate.cadena(u.lugarPlano(x + X0 + 64 + t + v * 60, y + Y0 + 64 - 2 * s + q - v * 90, 20 + 30 * s), Mate.girar(0, 8 * s), Mate.girar(1, giro + v * 200), Mate.escalar(Math.max(.01f, e), Math.max(.01f, e), Math.max(.01f, e * s * 1.5f + .01f))); l.add(aire);
    }
    void fondo(Lienzo l, int x, int y) {
        l.teja(x, y, AN, AL, "c_tabla", .55f, 0); l.caja(x + X0 - 8, y + 3, 146, AL - 3, 0x80000000); l.teja(x + X0 - 10, y + 1, 146, AL - 2, "c_papel", 1, 0); l.borde(x + X0 - 10, y + 1, 146, AL - 2, 0xfff8f0d4, 0xff9a865c);
        for (int k = 0; k < 4; k++) { int a = x + X0 + (k % 2 == 0 ? -3 : 130), b = y + Y0 + (k < 2 ? -2 : 129), sx = k % 2 == 0 ? 1 : -1, sy = k < 2 ? 1 : -1; for (int i = 0; i < 12; i++) { l.punto(a + sx * i, b, 0xff8a7248); l.punto(a, b + sy * i, 0xff8a7248); } }
        if (fase == ELIGE && cual >= 0 && u.guardados.get(claves[cual]) != null || fase == ELIGE && marca && u.guardados.get("marca") != null) { byte[] d = u.guardados.get(claves[Math.max(0, cual)]); for (int j = 0; j < 32; j++) for (int i = 0; i < 32; i++) if (Signo.hay(d, i, j)) l.caja(x + X0 + i * C, y + Y0 + j * C, C, C, Lienzo.tono(0xff4a2e1c, .8f + .4f * Pintor.az(i, j, 72))); }
    }
    void panel(Lienzo l, int x, int y, int an, int al) {
        String t = fase == ELIGE ? hecho ? marca ? "Quedó en la tapa de tu libro." : "Grabado. Es tu signo." : marca ? "Dibuja un emblema que sea solo tuyo." : "Elige un conjuro y quema tu signo en el papel." : fase == DIBUJA ? signo.puestas == 0 ? "Dibuja con el dedo." : "Levanta el dedo y subirá." : fase == AIRE && razon.equals("lugar") ? "Aquí no se puede grabar. Tu signo sigue contigo." : fase == SUBE || fase == AIRE ? "Si te gusta, grábalo. Si no, vuélvelo ceniza." : fase == ESPERA ? "El fuego lo piensa…" : fase == VUELA ? "¡Grabado!" : razon.equals("materiales") ? "Faltan materiales: se hizo ceniza." : "Se hizo ceniza."; int j = u.parrafo(l, x + 1, y + 1, an - 4, t, Interfaz.TINTA);
        int n = claves.length, paso = Math.min(56, an / 2), cy = u.parado ? y + 30 : y + 48; for (int i = 0; i < n; i++) { int cx = x + an / 2 - paso * n / 2 + i * paso + (paso - 34) / 2; l.casilla(cx, cy, 34, 34, u.clase.panel); byte[] d = u.guardados.get(claves[i]); if (d != null) { l.caja(cx + 2, cy + 2, 30, 30, 0xff2a1a12); Signo.chico(l, cx + 9, cy + 9, d); } else l.sprite(cx + 9, cy + 9, marca ? "i_marca" : i == 0 ? "chispa" : "candil", 0); if (i == cual) l.borde(cx - 1, cy - 1, 36, 36, -1, -1); l.centrado(cx + 17, cy + 39, nombres[i], Interfaz.TINTA, false); if (!marca) u.zona("casilla", i, cx - 4, cy, 42, 48); }
        if (fase == AIRE) { int a = (an - 4) / 2; u.botonDe(l, x, y + al - 21, a, "Grabar", 0); u.botonDe(l, x + a + 4, y + al - 21, a, "Ceniza", 1); } else if (fase == DIBUJA && signo.puestas > 0) u.botonDe(l, x, y + al - 21, an, "Borrar", 0); else if (marca && fase == ELIGE) u.botonDe(l, x, y + al - 21, an, "Dibujar", 0);
    }
}
