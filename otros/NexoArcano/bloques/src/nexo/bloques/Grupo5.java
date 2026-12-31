package nexo.bloques;

import java.io.IOException;

/** Grupo 5: la Mesa de forja. */
final class Grupo5 implements Grupo {
    public String[][] dinamicas() { return new String[][] {{"forjar", "", "Forja una pieza de metal."}}; }
    public String[][] guia() { return new String[][] {{"=ingeniero_de_lo_arcano", "Desliza sobre una parte para cambiar su molde y arrastra un lingote a cada una. Inclina el crisol. Un arma se martilla: un toque ensancha, hacia la punta alarga y de lado curva. Al final, baja la pieza al agua."}}; }
    public Gesto crear(Interfaz u, String gesto) throws IOException { return gesto.equals("forjar") ? new HerreriaBloques(u) : null; }
}
