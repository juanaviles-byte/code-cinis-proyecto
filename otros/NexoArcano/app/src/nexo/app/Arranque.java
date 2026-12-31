package nexo.app;

import android.app.*;
import android.content.*;
import android.os.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Aprende de una apertura que se cortó. Mientras el libro se arma deja una marca con el paso en que va; la marca se borra cuando el libro ya vive o cuando la persona sale. Si al abrir la marca sigue ahí, la vez anterior se cerró: primero se abre en modo simple y, si vuelve a pasar, no se arma el libro y se cuenta por qué. */
final class Arranque implements nexo.app.tres.HiloLibro.Rastro {
    private final File marca; private final SharedPreferences notas; private final Context c; private final long version;
    private int caidas; private String grafica = "", va = ""; private boolean abriendo; private volatile boolean vivo;
    /** En qué paso se cortó la última vez. Vacío si no se cortó. */ final String corte;

    Arranque(Context c) {
        this.c = c; marca = new File(c.getFilesDir(), "abriendo.txt"); notas = c.getSharedPreferences("arranque", Context.MODE_PRIVATE); version = Instalador.codigo(c);
        if (notas.getLong("version", 0) != version) { notas.edit().clear().putLong("version", version).commit(); marca.delete(); }
        String paso = "", g = ""; if (marca.isFile()) { try (BufferedReader r = new BufferedReader(new InputStreamReader(new FileInputStream(marca), StandardCharsets.UTF_8))) { paso = nada(r.readLine()); g = nada(r.readLine()); } catch (IOException e) { paso = "sin dato"; } marca.delete(); if (!laCerraron()) notas.edit().putInt("caidas", notas.getInt("caidas", 0) + 1).commit(); else paso = ""; }
        corte = paso; grafica = g; caidas = notas.getInt("caidas", 0);
        if (!paso.isEmpty()) notas.edit().putString("pasos", (notas.getString("pasos", "") + (caidas > 1 ? "\nSimple: " : "\nNormal: ") + paso).trim()).putString("motivo", motivo()).commit(); // se guarda ahora: después Android solo recuerda el cierre más nuevo
    }
    private static String nada(String s) { return s == null ? "" : s.trim(); }
    /** Con una caída, el libro va en modo simple. */ @Override public boolean simple() { return caidas > 0; }
    /** Con dos, el libro no se arma hasta que la persona lo pida. */ boolean sinLibro() { return caidas > 1; }
    /** La persona pide intentarlo otra vez: en modo simple si «simple», o desde cero. */ synchronized void otraVez(boolean simple) { vivo = false; caidas = simple ? 1 : 0; notas.edit().putInt("caidas", caidas).remove("pasos").commit(); }

    @Override public synchronized void empieza() { if (vivo) return; abriendo = true; paso("empezar"); }
    @Override public synchronized void grafica(String g) { grafica = g; }
    @Override public synchronized void paso(String p) { if (!abriendo) return; va = p; try (FileOutputStream s = new FileOutputStream(marca)) { s.write((p + "\n" + grafica + "\n").getBytes(StandardCharsets.UTF_8)); } catch (IOException e) { /* sin marca, la app abre igual que siempre */ } }
    /** El libro lleva unos segundos moviéndose. En modo simple la cuenta queda en uno, para que la próxima vez se abra igual. */
    @Override public synchronized void vive() { if (caidas > 1) otraVez(true); vivo = true; abriendo = false; marca.delete(); }
    /** Un minuto abierto en modo simple sin cerrarse: la próxima vez parte completo. Lo que se ve ahora no cambia. */ synchronized void aguanto() { if (vivo && caidas == 1) notas.edit().putInt("caidas", 0).remove("pasos").commit(); }
    /** La persona salió o falló con aviso: lo que pase después no es una caída al abrir. */ synchronized void sale() { abriendo = false; marca.delete(); }
    synchronized boolean vivo() { return vivo; } synchronized String va() { return va; }

    private ApplicationExitInfo ultima() { try { List<ApplicationExitInfo> l = c.getSystemService(ActivityManager.class).getHistoricalProcessExitReasons(null, 0, 1); return l.isEmpty() ? null : l.get(0); } catch (RuntimeException e) { return null; } }
    private boolean laCerraron() { ApplicationExitInfo i = ultima(); return i != null && (i.getReason() == ApplicationExitInfo.REASON_USER_REQUESTED || i.getReason() == ApplicationExitInfo.REASON_USER_STOPPED); }
    /** El motivo de la última caída y en qué paso fue cada una. */ String guardado() { String m = notas.getString("motivo", ""); return m.isEmpty() ? motivo() : m + "\n" + notas.getString("pasos", ""); }
    /** Lo que se sabe del último cierre, en pocas líneas. Va en la pantalla y en «Compartir resultados». */
    String motivo() {
        StringBuilder s = new StringBuilder("Paso: ").append(corte.isEmpty() ? va() : corte).append("\nGráfica: ").append(grafica.isEmpty() ? "no alcanzó a decirlo" : grafica).append("\nAparato: ").append(Build.MANUFACTURER).append(' ').append(Build.MODEL).append(Build.VERSION.SDK_INT >= 31 ? ", " + Build.SOC_MODEL : "").append(", Android ").append(Build.VERSION.RELEASE);
        ApplicationExitInfo i = ultima(); if (i == null) return s.append("\nAndroid no dejó anotado el cierre.").toString();
        s.append("\nCierre: ").append(nombre(i.getReason())).append(", estado ").append(i.getStatus()); if (i.getDescription() != null) s.append(", ").append(i.getDescription()); return s.toString();
    }
    private static String nombre(int r) { switch (r) { case ApplicationExitInfo.REASON_CRASH: return "error de la app"; case ApplicationExitInfo.REASON_CRASH_NATIVE: return "error de la gráfica o del sistema"; case ApplicationExitInfo.REASON_ANR: return "no respondía"; case ApplicationExitInfo.REASON_LOW_MEMORY: return "faltó memoria"; case ApplicationExitInfo.REASON_SIGNALED: return "la cortó el sistema"; default: return "código " + r; } }
    /** Las líneas legibles del registro que guarda Android cuando el error no es de la app. */
    String huella() {
        ApplicationExitInfo i = ultima(); if (i == null) return ""; Set<String> ya = new LinkedHashSet<>();
        try (InputStream e = i.getTraceInputStream()) { if (e == null) return ""; StringBuilder w = new StringBuilder(); int b, leidos = 0; while ((b = e.read()) >= 0 && leidos++ < 400_000 && ya.size() < 40) { if (b >= 32 && b < 127) { w.append((char) b); continue; } if (w.length() > 5 && w.length() < 300 && sirve(w)) ya.add(w.toString()); w.setLength(0); } } catch (IOException | RuntimeException e) { return ""; }
        return String.join("\n", ya);
    }
    private static boolean sirve(CharSequence s) { String t = s.toString(); return t.contains(".so") || t.startsWith("SIG") || t.startsWith("SEGV") || t.contains("bort") || t.contains("::") || t.contains("null pointer") || t.startsWith("_Z") || t.contains("nexo"); }
}
