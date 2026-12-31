package nexo.red;

/** Lo que viaja entre la tablet y el PC. Agregar un tipo nuevo no rompe los anteriores. */
public final class Tipos {
    private Tipos() {}
    public static final int VERSION = 1;
    public static final int PUERTO_TCP = 47811, PUERTO_UDP = 47812;

    public static final int HOLA = 1;    // versión y nombre del aparato
    public static final int TEXTO = 2;   // id + texto UTF-8
    public static final int ACUSE = 3;   // id de lo que llegó bien
    public static final int IDA = 4;     // marca de tiempo del que pregunta
    public static final int VUELTA = 5;  // la misma marca, devuelta
    public static final int SIGNO = 6;   // id + 32×32 intensidades
    public static final int ESTADO = 7;  // líneas clave=valor, solo cuando cambian
    public static final int ADIOS = 8;
    public static final int PEDIDO = 9;     // id + largo de la clave + clave + datos: lo que hice en el libro
    public static final int RESPUESTA_JUEGO = 10; // id + 1 o 0 + razón: el juego decide

    public static final int BUSCA_VERSION = 11; // número de mi edición: ¿tienes una app más nueva? Sin ese número se contesta que no hay
    public static final int VERSION_NUEVA = 12; // número, tamaño, huella, edición, nombre y novedades; número 0 si no hay. Solo se manda cuando la preguntan
    public static final int PIDE_PARTE = 13;    // número de la versión + desde qué byte + número de mi edición
    public static final int PARTE = 14;         // número de la versión + desde qué byte + datos

    public static final int LADO_SIGNO = 32;
    static final byte[] PREGUNTA = {'N', 'E', 'X', 'O', '1', '?'};
    static final byte[] RESPUESTA = {'N', 'E', 'X', 'O', '1', '!'};
}
