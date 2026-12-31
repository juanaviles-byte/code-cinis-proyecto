package com.codecinis.viva;

import com.codecinis.core.Pillar;
import org.jetbrains.annotations.Nullable;

/**
 * Las clases visibles que usan esta base, por su número. No hay que inscribirse: si existe
 * {@code com.codecinis.viva.clases.<NombreJunto>}, se carga sola; si no existe, no pasa nada.
 */
public enum Lista {
    HERALDO_DE_LOS_DIOSES(0, "Heraldo de los Dioses", Pillar.VIRTUD),
    MONARCA_DEL_ABISMO(1, "Monarca del Abismo", Pillar.CORRUPCION),
    GRAN_ALQUIMISTA(2, "Gran Alquimista", Pillar.ALQUIMIA),
    ARQUITECTO_DEL_SELLO(3, "Canciller del Velo", Pillar.VIGILIA),
    SENOR_DE_LOS_ELEMENTOS(4, "Señor de los Elementos", Pillar.ALQUIMIA),
    CAMPEON_DEL_CODICE(5, "Campeón del Códice", Pillar.TEMPLE),
    VIGIA_DEL_HORIZONTE(6, "Vigía del Horizonte", Pillar.VIGILIA),
    INVOCADOR_DE_MATERIA(7, "Invocador de Materia", Pillar.OFICIO),
    SOMBRA_DEL_UMBRAL(8, "Sombra del Umbral", Pillar.SOMBRAS),
    BALUARTE_DEL_TEMPLE(9, "Baluarte del Temple", Pillar.TEMPLE),
    JUEZ_CREPUSCULAR(10, "Juez Crepuscular", Pillar.VIGILIA, Pillar.SOMBRAS),
    BOTANICO_DE_CENIZA(11, "Botánico de Ceniza", Pillar.OFICIO, Pillar.ALQUIMIA),
    INQUISIDOR_DEL_UMBRAL(12, "Inquisidor del Umbral", Pillar.VIGILIA, Pillar.SOMBRAS),
    FILO_TEMPESTUOSO(13, "Filo Tempestuoso", Pillar.TEMPLE, Pillar.ALQUIMIA),
    CAZADOR_DE_SOMBRAS(14, "Cazador de Sombras", Pillar.OFICIO, Pillar.SOMBRAS),
    CABALLERO_DEL_ALBA(15, "Caballero del Alba", Pillar.TEMPLE, Pillar.VIRTUD),
    CABALLERO_DE_LA_DEUDA(16, "Caballero de la Deuda", Pillar.TEMPLE, Pillar.CORRUPCION),
    ALQUIMISTA_ERRANTE(17, "Alquimista Errante", Pillar.ALQUIMIA, Pillar.OFICIO),
    GUARDIA_DEL_SELLO_VIVO(18, "Guardia del Sello Vivo", Pillar.TEMPLE, Pillar.VIGILIA),
    MAESTRO_DEL_CRISOL(19, "Maestro del Crisol", Pillar.ALQUIMIA, Pillar.OFICIO),
    NIGROMANTE_DE_ESCORIA(20, "Nigromante de Escoria", Pillar.CORRUPCION, Pillar.OFICIO),
    ARTILLERO_DE_FORJA(21, "Artillero de Forja", Pillar.OFICIO, Pillar.ALQUIMIA),
    BOTICARIO_DEL_ALBA(22, "Boticario del Alba", Pillar.VIRTUD, Pillar.ALQUIMIA),
    SEGADOR_DEL_PACTO(23, "Segador del Pacto", Pillar.SOMBRAS, Pillar.CORRUPCION),
    DESTILADOR_SOMBRIO(24, "Destilador Sombrío", Pillar.SOMBRAS, Pillar.ALQUIMIA),
    PAGINA_25(25, "Página cerrada IV", Pillar.VIRTUD, Pillar.CORRUPCION),
    PAGINA_26(26, "Página cerrada V", Pillar.VIRTUD, Pillar.SOMBRAS),
    PAGINA_27(27, "Página cerrada VI", Pillar.TEMPLE, Pillar.VIRTUD),
    PAGINA_28(28, "Página cerrada VII", Pillar.CORRUPCION, Pillar.OFICIO),
    PAGINA_29(29, "Página cerrada VIII", Pillar.VIGILIA, Pillar.ALQUIMIA),
    PAGINA_30(30, "Página cerrada IX", Pillar.SOMBRAS, Pillar.ALQUIMIA),
    PAGINA_31(31, "Página cerrada X", Pillar.TEMPLE, Pillar.ALQUIMIA),
    PAGINA_32(32, "Página cerrada XI", Pillar.OFICIO, Pillar.SOMBRAS),
    PAGINA_33(33, "Página cerrada XII", Pillar.VIRTUD, Pillar.TEMPLE),
    PAGINA_34(34, "Página cerrada XIII", Pillar.SOMBRAS, Pillar.VIRTUD),
    PAGINA_35(35, "Página cerrada XIV", Pillar.VIRTUD, Pillar.OFICIO),
    PAGINA_36(36, "Página cerrada XV", Pillar.VIRTUD, Pillar.OFICIO),
    PAGINA_37(37, "Página cerrada XVI", Pillar.CORRUPCION, Pillar.OFICIO),
    PAGINA_38(38, "Página cerrada XVII", Pillar.OFICIO, Pillar.TEMPLE),
    PAGINA_39(39, "Página cerrada XVIII", Pillar.CORRUPCION, Pillar.TEMPLE),
    /** Su numero no es su lugar en la lista: del 40 al 44 son de otras bases. Por eso siempre se busca con {@link #de}. */
    TAROTISTA(45, "Tarotista", Pillar.SOMBRAS, Pillar.ALQUIMIA);

    /** Las que no se nombran: comparten trato, brebaje y gusto de metales con una visible de su pilar. */
    private static final int[] HERMANA = {16, 0, 15, 16, 3, 8, 4, 14, 9, 6, 18, 3, 20, 7, 19};
    public static int hermana(int clase) { return clase == 45 ? 24 : clase >= 25 && clase < 40 ? HERMANA[clase - 25] : clase; }
    public static boolean cerrada(int clase) { return clase >= 25 && clase < 40; }

    public final int numero;
    public final String titulo;
    public final int pilares;
    /** El que manda en ella. */ public final Pillar primero;

    Lista(int numero, String titulo, Pillar... pilares) {
        this.numero = numero;
        this.titulo = titulo;
        int m = 0;
        for (Pillar p : pilares) m |= p.bit();
        this.pilares = m; primero = pilares[0];
    }

    @Nullable
    public static Lista de(int numero) { return numero >= 0 && numero < 40 ? values()[numero] : numero == 45 ? TAROTISTA : null; }

    /** {@code MONARCA_DEL_ABISMO} es {@code MonarcaDelAbismo}. */
    String junto() {
        StringBuilder b = new StringBuilder();
        for (String s : name().split("_")) b.append(s.charAt(0)).append(s.substring(1).toLowerCase(java.util.Locale.ROOT));
        return b.toString();
    }
}
