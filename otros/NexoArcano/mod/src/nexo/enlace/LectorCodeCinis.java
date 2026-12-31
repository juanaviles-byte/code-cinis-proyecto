package nexo.enlace;

import java.lang.reflect.*;
import java.util.*;

/** Lee la clase de solo lectura de Code Cinis por su nombre. Así ninguno de los dos mods necesita al otro para abrir, y Code Cinis no nota nada. */
public final class LectorCodeCinis implements Lector {
    /** Acordado en el tablero con Code. */ public static final String CLASE = "com.codecinis.nexo.EstadoParaNexo";
    private final Method cambio, lee;
    private LectorCodeCinis(Class<?> c) throws NoSuchMethodException { cambio = c.getMethod("cambio"); lee = c.getMethod("lee"); }
    /** Nada, si Code Cinis no está o todavía no trae su clase. */
    public static LectorCodeCinis busca(ClassLoader de, String clase) { try { return new LectorCodeCinis(Class.forName(clase, true, de)); } catch (ReflectiveOperationException | LinkageError e) { return null; } }
    private static Object llama(Method m) { try { return m.invoke(null); } catch (IllegalAccessException e) { throw new IllegalStateException(e); } catch (InvocationTargetException e) { throw new IllegalStateException(e.getCause()); } }
    @Override public int cambio() { return ((Number) llama(cambio)).intValue(); }
    /** Acepta una lista de nombre y valor, o renglones «nombre=valor». */
    @Override public Map<String, String> datos() {
        Object o = llama(lee); Map<String, String> r = new HashMap<>(); if (o instanceof Map) for (Map.Entry<?, ?> e : ((Map<?, ?>) o).entrySet()) { if (e.getValue() != null) r.put(String.valueOf(e.getKey()), dice(e.getValue())); }
        else if (o != null) for (String l : o.toString().split("\n")) { int i = l.indexOf('='); if (i > 0) r.put(l.substring(0, i).trim(), l.substring(i + 1).trim()); } return r;
    }
    private static String dice(Object v) { return v instanceof Boolean ? (Boolean) v ? "si" : "no" : v.toString(); }
}
