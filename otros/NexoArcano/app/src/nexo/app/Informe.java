package nexo.app;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Guarda en la tablet el último resultado de cada prueba, para leerlo o compartirlo. No guarda nada de lo que se escribe. */
final class Informe {
    private final File archivo; private final Map<String, String> datos = new LinkedHashMap<>();
    Informe(File carpeta) {
        archivo = new File(carpeta, "resultados.txt"); if (!archivo.exists()) return;
        try (BufferedReader r = new BufferedReader(new InputStreamReader(new FileInputStream(archivo), StandardCharsets.UTF_8))) { String clave = null, l; StringBuilder s = new StringBuilder(); while ((l = r.readLine()) != null) if (l.startsWith("# ")) { if (clave != null) datos.put(clave, s.toString().trim()); clave = l.substring(2); s.setLength(0); } else s.append(l).append('\n'); if (clave != null) datos.put(clave, s.toString().trim()); }
        catch (IOException e) { datos.clear(); }
    }
    synchronized void pon(String clave, String valor) {
        datos.put(clave, valor); android.util.Log.i("NexoArcano", clave + ": " + valor);
        try (Writer w = new OutputStreamWriter(new FileOutputStream(archivo), StandardCharsets.UTF_8)) { w.write(texto()); } catch (IOException e) { android.util.Log.w("NexoArcano", "no pude guardar los resultados", e); }
    }
    synchronized String texto() { StringBuilder s = new StringBuilder(); for (Map.Entry<String, String> e : datos.entrySet()) s.append("# ").append(e.getKey()).append('\n').append(e.getValue()).append("\n\n"); return s.toString(); }
}
