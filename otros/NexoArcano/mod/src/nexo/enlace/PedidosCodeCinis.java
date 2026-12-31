package nexo.enlace;

import java.lang.reflect.*;

/** La entrada de pedidos de Code Cinis, buscada por su nombre como su lectura: ninguno de los dos mods necesita al otro. */
public final class PedidosCodeCinis implements Pedidos {
    /** Acordado en el tablero con Code. */ public static final String CLASE = "com.codecinis.nexo.PedidosDeNexo";
    private final Method pide, respuesta;
    private PedidosCodeCinis(Class<?> c) throws NoSuchMethodException { pide = c.getMethod("pide", int.class, String.class, byte[].class); respuesta = c.getMethod("respuesta", int.class); }
    /** Nada, si ese Code Cinis todavía no recibe pedidos. */
    public static PedidosCodeCinis busca(ClassLoader de, String clase) { try { return new PedidosCodeCinis(Class.forName(clase, true, de)); } catch (ReflectiveOperationException | LinkageError e) { return null; } }
    private static Object llama(Method m, Object... con) { try { return m.invoke(null, con); } catch (IllegalAccessException e) { throw new IllegalStateException(e); } catch (InvocationTargetException e) { throw new IllegalStateException(e.getCause()); } }
    @Override public boolean pide(int numero, String clave, byte[] datos) { return Boolean.TRUE.equals(llama(pide, numero, clave, datos)); }
    @Override public String respuesta(int numero) { Object r = llama(respuesta, numero); return r == null ? null : r.toString(); }
}
