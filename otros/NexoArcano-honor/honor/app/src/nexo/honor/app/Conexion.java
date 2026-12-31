package nexo.honor.app;

/** Lo que la hoja de conexión sabe del vínculo. Un solo vínculo, tres caminos. */
interface Conexion {
    /** Dirección del teléfono en cada camino, o nulo si no está. */ String[] direccion();
    /** Por cuál va ahora, o -1. */ int por();
    /** Un renglón: qué pasa. */ String estado();
    /** Las cifras escritas, o nulo si el PC no está pidiendo código. */ String cifras(); void cifra(int d); void corrige();
    void vincula(); void ajustes(int camino); void elige(int camino); int elegido(); /** Si hay algún PC guardado. */ boolean vinculado();
    /** El nombre de la versión nueva que ofrece su PC, o nulo. */ String nueva(); void actualiza();
}
