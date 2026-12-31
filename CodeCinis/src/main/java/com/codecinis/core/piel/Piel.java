package com.codecinis.core.piel;

/**
 * Una sola cantidad de piel: 100 partes que cubren o pegan. El arma toma primero de la reserva y después descubre.
 * Los golpes la abren y vuelve sola si pasan unos segundos sin recibir otro. Se calcula al consultarla, nunca por tick.
 * No se guarda en la partida: al entrar o al morir parte guardada.
 */
public final class Piel {
    public static final int TOTAL = 100;
    public static final float PROTECCION_MAXIMA = .6f;
    /** Partes que vuelven por cada punto de Brasa. */
    public static final int POR_BRASA = 10;

    private Armadura armadura = Armadura.CENIDA;
    private Arma arma;
    private boolean cubre;
    private float abierta, porCobrar;
    private int prestada;
    private long hora, ultimoGolpe = Long.MIN_VALUE / 2;
    public final Calor calor = new Calor();

    public boolean cubre() {
        return cubre;
    }

    public Armadura armadura() {
        return armadura;
    }

    public Arma arma() {
        return arma;
    }

    /** Mantener cruceta abajo. */
    public void cambia(long ahora) {
        cubre = !cubre;
        arma = null;
        abierta = 0;
        hora = ahora;
    }

    /** Cambiar de armadura no descubre al jugador: conserva lo que estaba abierto. */
    public void viste(long ahora, Armadura nueva, int brasa) {
        pone(ahora, brasa);
        armadura = nueva;
        abierta = Math.min(abierta, tope());
    }

    public boolean saca(long ahora, Arma nueva, int brasa) {
        if (!cubre || !nueva.lista() || calor.recogida(ahora)) return false;
        pone(ahora, brasa);
        arma = nueva;
        abierta = Math.min(abierta, tope());
        return true;
    }

    /** L2 mantenido: el arma se recoge, el calor sale en vapor y la piel vuelve en parte. */
    public Calor.Vapor cierra(long ahora, int brasa) {
        pone(ahora, brasa);
        Calor.Vapor v = calor.cierra(ahora);
        arma = null;
        abierta = Math.max(0, abierta - v.piel());
        return v;
    }

    /** Piel puesta fuera del cuerpo: un arma plantada, virotes o lo prestado a un animal. Falta hasta recogerla. */
    public boolean presta(int partes) {
        if (partes < 0 || prestada + partes > TOTAL) return false;
        prestada += partes;
        return true;
    }

    /** Anillo Imán, o recogerla a mano. */
    public void recoge() {
        prestada = 0;
    }

    private float tope() {
        return cubre ? Math.max(0, Math.min(armadura.completa, TOTAL - prestada - (arma == null ? 0 : arma.piel))) : 0;
    }

    /** Partes que cubren ahora, de 0 a 100. */
    public float puesta(long ahora, int brasa) {
        pone(ahora, brasa);
        return Math.max(0, tope() - abierta);
    }

    /** De 0 a 0,6. */
    public float proteccion(long ahora, int brasa) {
        return PROTECCION_MAXIMA * puesta(ahora, brasa) / TOTAL;
    }

    /** Recibe un golpe. Devuelve el daño que pasa al jugador. */
    public float recibe(long ahora, float dano, int brasa) {
        float pasa = dano * (1 - proteccion(ahora, brasa));
        abierta = Math.min(tope(), abierta + dano * armadura.cede * (calor.alRojo(ahora) ? Calor.CEDE_AL_ROJO : 1));
        ultimoGolpe = ahora;
        return pasa;
    }

    /** Un golpe propio que acertó. Devuelve su daño, o 0 si no había arma. */
    public float golpea(long ahora, int brasa) {
        if (arma == null || calor.recogida(ahora)) return 0;
        float dano = arma.dano * calor.fuerza(ahora);
        acierta(ahora, brasa, arma.cada, arma.calienta);
        return dano;
    }

    /** Lo mismo con el especial: un solo calor aunque alcance a varios. Devuelve el daño de cada golpe. */
    public float golpea(long ahora, int brasa, Especial e) {
        if (arma != e.arma || calor.recogida(ahora)) return 0;
        float dano = arma.dano * calor.fuerza(ahora) * e.fuerza;
        acierta(ahora, brasa, e.cada, e.calienta);
        abre(ahora, brasa, e.abre);
        return dano;
    }

    /** Solo el calor de un acierto: lo usa lo que sale del brazo y llega después. Verdadero si se pasó y el arma se recogió. */
    public boolean acierta(long ahora, int brasa, int cada, float calienta) {
        pone(ahora, brasa);
        if (!calor.golpea(ahora, cada, calienta)) return false;
        arma = null;
        abierta = Math.min(tope(), abierta + Calor.PIEL_QUE_PIERDE);
        return true;
    }

    /** Partes que un especial saca del cuerpo. Vuelven solas, como las que abre un golpe. */
    public void abre(long ahora, int brasa, int partes) {
        pone(ahora, brasa);
        abierta = Math.min(tope(), abierta + partes);
    }

    private void pone(long ahora, int brasa) {
        long desde = Math.max(hora, ultimoGolpe + armadura.espera);
        if (cubre && abierta > 0 && ahora > desde) {
            if (calor.alRojo(ahora)) hora = ahora;
            else {
                float vuelve = Math.min(Math.min(abierta, (ahora - desde) * armadura.vuelve / 20), Math.max(0, brasa * POR_BRASA - porCobrar));
                abierta -= vuelve;
                porCobrar += vuelve;
            }
        }
        if (ahora > hora) hora = ahora;
    }

    /** Puntos de Brasa que ya gastó y falta descontar. Llamarlo después de cualquier consulta. */
    public int cobra() {
        int puntos = (int) (porCobrar / POR_BRASA);
        porCobrar -= puntos * POR_BRASA;
        return puntos;
    }
}
