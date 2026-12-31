package nexo.bloques;

import java.io.IOException;

/** Grupo 6: solo para la tablet del autor. Sin «lista-autor.txt», la Guía y el estante no lo muestran. */
final class Grupo6 implements Grupo {
    public String[][] dinamicas() { return new String[][] {{"incrustar", "", "Lleva un trozo a la frente."}}; }
    public String[][] guia() { return new String[][] {{"=soberano_de_la_sima", "Arrastra un trozo de costra hasta la frente de la máscara. El próximo corrupto saldrá de esa especie. Si dudas, sácalo."}}; }
    public Gesto crear(Interfaz u, String gesto) throws IOException { return gesto.equals("incrustar") ? new MascaraBloques(u) : null; }
}
