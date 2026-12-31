package nexo.enlace;

import java.util.Map;

/** Lo que el juego deja leer. Por aquí Nexo no escribe nada: lo que el jugador quiere hacer va por «Pedidos». */
public interface Lector {
    /** Sube cuando algo cambia: mientras sea el mismo número, no se lee nada más. */ int cambio();
    /** Los datos de ahora, con los nombres de «datos-que-necesito-de-code-cinis.md». Lo que no exista, no viene. */ Map<String, String> datos();
}
