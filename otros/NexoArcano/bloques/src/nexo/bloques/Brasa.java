package nexo.bloques;

import nexo.ficha.Ficha;
import nexo.motor.Mate;

/** La Brasa del lugar: un libro abierto de pie, cosido con cubitos. Seis puntadas se encienden de abajo hacia arriba; cada mitad lleva el color de un pilar. Es la «Costura» del libro, hecha con cubos. */
final class Brasa {
    private static final int N = 6; final Cosa cosa = new Cosa(new Forma(), Cosa.MUNDO); private final Pintor.Tela lisa; private final Ficha ficha; private final int papel, tapa; private String estado = "viva"; private float golpe; private int visto = -1; private final float[] suelta = new float[N]; private final boolean[] fuera = new boolean[N];
    Brasa(Pintor p, float[] donde, Ficha ficha, int panel, int piedra) { lisa = p.de("blanco"); this.ficha = ficha; papel = Pintor.mezcla(panel | 0xff000000, 0xfff2e6c8, .55f); tapa = piedra | 0xff000000; cosa.matriz = Mate.cadena(Mate.mover(donde[0] - .15f, donde[1] - .1f, donde[2] + .2f), Mate.escalar(1.3f / 16, 1.3f / 16, 1.3f / 16), Mate.girar(0, -14)); }
    void estado(String e) { if (!e.equals(estado)) { estado = e; visto = -1; } } void golpe() { golpe = 1; }
    /** Las dos puntadas de una hoja se sueltan, o vuelven a unirla. */ void saca(int hoja) { hoja(hoja, true); } void pon(int hoja) { hoja(hoja, false); } private void hoja(int h, boolean si) { int a = Math.floorMod(h, N / 2) * 2; fuera[a] = fuera[a + 1] = si; visto = -1; }
    void paso(int paso, float brasa) {
        golpe *= .82f; if (golpe < .05f) golpe = 0; boolean viva = estado.equals("viva"), mala = estado.equals("mala"), anda = false; for (int i = 0; i < N; i++) { float va = fuera[i] || mala && (i == 1 || i == 4) ? 1 : 0; if (suelta[i] != va) { suelta[i] = suelta[i] < va ? Math.min(va, suelta[i] + .2f) : Math.max(va, suelta[i] - .2f); anda = true; } }
        int ahora = viva || golpe > 0 || anda ? paso : 0; if (ahora == visto) return; visto = ahora; int[] c = ficha.brasa[viva ? 0 : mala ? 2 : 1]; Forma f = cosa.forma; f.vaciar(); f.viva = true; int primero = 0xff000000 | c[3], segundo = 0xff000000 | (ficha.pilares.length > 1 ? claro(c[2]) : c[3]), vivo = 0xff000000 | c[4];
        for (int s = 0; s < 2; s++) { float a = s == 0 ? 0 : 8.5f; f.caja(a - .5f, -.5f, 3, a + 8, 16.5f, 5, lisa, tapa, false); for (int k = 0; k < 3; k++) { float in = k * .7f, x0 = s == 0 ? .5f + in : 8.8f, x1 = s == 0 ? 7.2f : 15.5f - in; f.caja(x0, .5f, 5 + k * .7f, x1, 15.5f, 5.7f + k * .7f, lisa, k == 2 ? papel : Pintor.mezcla(papel, 0xff6a5a48, .35f + .15f * k), false); } }
        f.caja(7, .2f, 4.6f, 9, 15.8f, 5.2f, lisa, 0xff1a100c, false);
        for (int i = 0; i < N; i++) {
            float llena = viva ? Mate.topar(brasa * N - i, i == 0 ? .3f : 0, 1) * (.86f + .14f * (float) Math.sin(paso * .09 + i * 1.7)) : 0, y = 1.4f + i * 2.4f, z = 6.7f + golpe * (float) Math.sin(paso * 1.9 + i) * .5f, s = suelta[i]; boolean luz = llena > .45f; int a = tinta(primero, llena), b = tinta(segundo, llena), n = tinta(vivo, llena);
            f.caja(3, y, z, 5.2f, y + 1.1f, z + 1, lisa, Pintor.mezcla(a, 0xff100a0c, .25f), false); f.caja(5.2f, y - .3f, z + .3f, 7.4f, y + .9f, z + 1.4f, lisa, a, luz);
            if (s < .5f) { f.caja(7.4f, y - .55f, z + .5f, 8.6f, y + .85f, z + 1.8f, lisa, n, luz); f.caja(8.6f, y - .3f, z + .3f, 10.8f, y + .9f, z + 1.4f, lisa, b, luz); f.caja(10.8f, y, z, 13, y + 1.1f, z + 1, lisa, Pintor.mezcla(b, 0xff100a0c, .25f), false); }
            else { f.caja(7, y - 1.3f, z + 1, 8, y + .3f, z + 2, lisa, b, false); f.caja(7.6f, y - 2.4f, z + 1.4f, 8.4f, y - 1.1f, z + 2.2f, lisa, b, false); f.caja(12, y, z - .5f, 13, y + 1, z + .1f, lisa, 0xff2a1c14, false); }
        }
        f.listo();
    }
    private static int tinta(int c, float llena) { return Pintor.mezcla(0xff2b211c, c, .22f + .78f * llena); } /** El color del segundo pilar viene hondo en la ficha: aquí se aclara, igual que en el libro. */ private static int claro(int c) { int m = Math.max(1, Math.max(c >> 16 & 255, Math.max(c >> 8 & 255, c & 255))); float k = Math.max(1, 190f / m); int r = 0; for (int s = 16; s >= 0; s -= 8) r |= Math.min(255, Math.round((c >> s & 255) * k)) << s; return r; }
}
