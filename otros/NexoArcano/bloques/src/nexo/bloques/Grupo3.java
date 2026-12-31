package nexo.bloques;

import java.io.IOException;

/** Grupo 3: cinco clases híbridas. */
final class Grupo3 implements Grupo {
    public String[][] dinamicas() { return new String[][] {
        {"pruebas", "", "Derrite la sombra y únelas."}, {"pulso", "", "Toca un ritmo y déjalo en el metal."}, {"rastro", "", "Aparta el pasto y sigue las huellas."}, {"pendon", "", "Píntalo y di a quién protege."}, {"frontera", "", "Tira de un lado: los otros se acercan."}}; }
    public String[][] guia() { return new String[][] {
        {"=inquisidor_del_umbral", "Lleva el farol por el tablero: la sombra se derrite y aparecen tres pruebas. Únelas contra el acusado del cartel."},
        {"=filo_tempestuoso", "Toca un ritmo en la hoja, de cuatro a siete toques. Cada uno mete una chispa en las vetas. Cuando calles, la hoja lo repite sola."},
        {"=cazador_de_sombras", "Aparta el pasto con el dedo y sigue las huellas. Al final está la presa: arrastra hacia el lado por donde irá tu bestia."},
        {"=caballero_del_alba", "Pinta la tela con el dedo; la pintura escurre y se seca. Después elige un broche: para ti, para quien va a tu lado o para todos."},
        {"=guardia_del_sello_vivo", "Tira de los nudos del marco. Si alejas uno, los otros se acercan, porque siempre encierra lo mismo. Toca «Caminar» y va contigo."}}; }
    public Gesto crear(Interfaz u, String gesto) throws IOException { switch (gesto) { case "pruebas": return new PruebasBloques(u); case "pulso": return new HojaBloques(u); case "rastro": return new RastroBloques(u); case "pendon": return new PendonBloques(u); case "frontera": return new FronteraBloques(u); default: return null; } }
}
