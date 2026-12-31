package nexo.bloques;

import java.io.IOException;

/** Lo que un grupo de artefactos aporta a Bloques. Cada grupo tiene su archivo, así agregar uno no toca los demás. Sus dibujos van en «dibujos-N.txt». */
interface Grupo {
    /** Gesto y una frase corta para Páginas; el nombre visible sale de la ficha. */ String[][] dinamicas();
    /** Clase («=nombre_interno») y párrafos para la Guía. */ String[][] guia();
    /** El artefacto de ese gesto, o nada si no es de este grupo. */ Gesto crear(Interfaz u, String gesto) throws IOException;
    Grupo[] TODOS = {new Grupo2(), new Grupo3(), new Grupo4(), new Grupo5(), new Grupo6()};
    static String[][] junta(String[][] base, java.util.function.Function<Grupo, String[][]> que) { java.util.List<String[]> l = new java.util.ArrayList<>(java.util.Arrays.asList(base)); for (Grupo g : TODOS) l.addAll(java.util.Arrays.asList(que.apply(g))); return l.toArray(new String[0][]); }
}
