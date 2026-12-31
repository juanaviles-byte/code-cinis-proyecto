package nexo.enlace;

/** Lo que el juego acepta que le pidan. Nexo solo dice qué quiere hacer el jugador: decide el servidor. */
public interface Pedidos {
    /** Falso si no salió. El número es distinto para cada pedido nuevo. */ boolean pide(int numero, String clave, byte[] datos);
    /** Nada mientras no llega; después «aceptado», «materiales», «lugar» o «mala». */ String respuesta(int numero);
}
