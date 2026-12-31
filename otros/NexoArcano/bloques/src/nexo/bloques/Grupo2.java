package nexo.bloques;

import java.io.IOException;

/** Grupo 2: las seis clases puras que faltaban. */
final class Grupo2 implements Grupo {
    public String[][] dinamicas() { return new String[][] {
        {"corte", "", "Dale a cada sombra su fila."}, {"sello", "", "Elige una ley y dibuja su límite."}, {"par", "", "Junta dos y mira qué hacen."}, {"guardias", "", "Elige el orden de tu espada."}, {"estrellas", "", "Une estrellas y di qué significan."}, {"constructo", "", "Llena cinco huecos con bloques."}}; }
    public String[][] guia() { return new String[][] {
        {"=monarca_del_abismo", "Arrastra cada sombra a su fila y da la orden. Las que descansan no pelean."},
        {"=arquitecto_del_sello", "Elige una sola ley: el fuego no hiere, los golpes pesan menos o quien ataca queda marcado. Después dibuja una línea en el plano y ciérrala donde empezó."},
        {"=senor_de_los_elementos", "Fuego, hielo, rayo y piedra. Lleva dos bloques al centro y mira qué nace donde se tocan. Únelos cuando te guste el par."},
        {"=campeon_del_codice", "El estandarte dice contra qué especie te preparas. Lleva las marcas Alta, Media y Baja a sus espacios: la espada las repite en ese orden."},
        {"=vigia_del_horizonte", "Une de dos a siete estrellas con el dedo y elige un banderín: Camino, Peligro, Refugio o Mira esto. Después envía la señal."},
        {"=invocador_de_materia", "Toma bloques de hierro, cobre o piedra y encájalos en los cinco huecos del armazón. El bloque morado baja y da el golpe final."}}; }
    public Gesto crear(Interfaz u, String gesto) throws IOException { switch (gesto) { case "corte": return new CorteBloques(u); case "sello": return new PlanoBloques(u); case "par": return new RuedaBloques(u); case "guardias": return new GuardiasBloques(u); case "estrellas": return new CartaBloques(u); case "constructo": return new ArmazonBloques(u); default: return null; } }
}
