package nexo.bloques;

import java.io.IOException;

/** Grupo 4: cuatro clases híbridas. */
final class Grupo4 implements Grupo {
    public String[][] dinamicas() { return new String[][] {
        {"urna", "", "Tira de un objeto gastado."}, {"tiro", "", "Cápsula, presión y golpe."}, {"incienso", "", "Un humo para cada mal."}, {"niebla", "", "Niebla con la forma que le des."}}; }
    public String[][] guia() { return new String[][] {
        {"=nigromante_de_escoria", "Elige un objeto gastado y tira de sus piezas hasta que cedan. Cada una cae a la urna hecha escoria. Si dudas, recomponlo."},
        {"=artillero_de_forja", "Encaja una cápsula, gira la llave para subir la presión y corre el resorte para fijar el golpe. Después cierra el tubo."},
        {"=boticario_del_alba", "Elige el mal, toca dos cajones y las hierbas caen al incensario. Sostén el dedo sobre él hasta que prenda."},
        {"=destilador_sombrio", "Empuja la niebla con el dedo y dale forma: no se pierde nada. Después abre la llave y saldrá por el pico."}}; }
    public Gesto crear(Interfaz u, String gesto) throws IOException { switch (gesto) { case "urna": return new UrnaBloques(u); case "tiro": return new TiroBloques(u); case "incienso": return new InciensoBloques(u); case "niebla": return new NieblaBloques(u); default: return null; } }
}
