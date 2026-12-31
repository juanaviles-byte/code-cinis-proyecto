package com.codecinis.nexo;

import com.codecinis.core.nexo.Pedidos;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;

/**
 * La entrada para los pedidos de Nexo Arcano (la tablet), del lado del jugador. Nexo la busca por su nombre, igual que a
 * {@link EstadoParaNexo}: ninguno de los dos mods necesita al otro, y mientras nadie la llame no hace nada.
 *
 * <p>La app dice qué quiere hacer el jugador con {@link #pide} y lee qué contestó el servidor con {@link #respuesta}. Nunca
 * manda resultados: decide el servidor. Las dos se pueden llamar desde cualquier hilo.
 *
 * <p>Cada pedido lleva un número que elige la app. El servidor recuerda los últimos 32 de cada jugador mientras siga
 * conectado: repetir uno devuelve la misma respuesta y no lo hace de nuevo. Un pedido nuevo va con un número nuevo.
 *
 * <p>Claves de hoy: {@code forjar}, con los bytes de la pieza (de 10 a 34).
 */
public final class PedidosDeNexo {
    private static final Object CANDADO = new Object();
    private static final long[] ENVIOS = Pedidos.nuevas();
    /** Las últimas respuestas, por número. No crece. */
    private static final Map<Integer, String> RESPUESTAS = new LinkedHashMap<>() {
        @Override protected boolean removeEldestEntry(Map.Entry<Integer, String> e) { return size() > Pedidos.RECUERDA; }
    };

    private PedidosDeNexo() {
    }

    public static int version() {
        return 1;
    }

    /**
     * Manda un pedido al servidor.
     *
     * @return falso si no salió: no hay partida, los datos pasan de 1.100 bytes, la clave no vale o ya fueron cuatro en este
     *         segundo
     */
    public static boolean pide(int numero, String clave, byte[] datos) {
        try {
            if (clave == null || clave.isEmpty() || clave.length() > Pedidos.CLAVE || datos == null || datos.length > Pedidos.TOPE) return false;
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft == null || minecraft.player == null || minecraft.getConnection() == null) return false;
            synchronized (CANDADO) {
                if (!Pedidos.cabe(ENVIOS, RedPedidos.reloj())) return false;
                // Lo que hubiera de ese número ya no cuenta: la respuesta que valga es la que llegue ahora.
                RESPUESTAS.remove(numero);
            }
            byte[] copia = datos.clone();
            minecraft.execute(() -> {
                try {
                    if (minecraft.getConnection() != null) RedPedidos.pide(numero, clave, copia);
                } catch (RuntimeException e) {
                    // Si no salió, no llega respuesta: la app lo da por perdido.
                }
            });
            return true;
        } catch (RuntimeException e) {
            return false;
        }
    }

    /** Nulo mientras no llega; después {@code "aceptado"}, {@code "materiales"}, {@code "lugar"} o {@code "mala"}. */
    public static String respuesta(int numero) {
        synchronized (CANDADO) {
            return RESPUESTAS.get(numero);
        }
    }

    /** Llega del servidor. */
    static void llega(int numero, byte codigo) {
        String nombre = Pedidos.nombre(codigo);
        if (nombre == null) return;
        synchronized (CANDADO) {
            RESPUESTAS.put(numero, nombre);
        }
    }
}
