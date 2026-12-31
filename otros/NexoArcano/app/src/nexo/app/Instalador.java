package nexo.app;

import android.app.PendingIntent;
import android.content.*;
import android.content.pm.*;
import android.os.Build;
import java.io.*;
import java.util.*;
import nexo.red.Version;

/**
 * Entrega la app nueva a Android, que siempre pregunta antes de instalar. Android exige la misma firma: así se
 * conservan vínculos y dibujos, y ninguna app ajena puede ponerse encima. No es público: solo Android le contesta.
 */
public final class Instalador extends BroadcastReceiver {
    interface Oyente { void instalador(String mensaje); }
    static volatile Oyente oyente;

    static long codigo(Context c) { try { return c.getPackageManager().getPackageInfo(c.getPackageName(), 0).getLongVersionCode(); } catch (PackageManager.NameNotFoundException e) { return Long.MAX_VALUE; } }

    /** El número de esta edición; 0 si no lo dice. Viene en el manifiesto, así se puede leer también en un archivo que todavía no se instala. */
    static int edicion(Context c) { try { return edicion(c.getPackageManager().getPackageInfo(c.getPackageName(), PackageManager.GET_META_DATA)); } catch (PackageManager.NameNotFoundException e) { return 0; } }
    private static int edicion(PackageInfo n) { return n.applicationInfo == null || n.applicationInfo.metaData == null ? 0 : n.applicationInfo.metaData.getInt("edicion", 0); }

    /** Revisa que sea esta misma app, de la misma edición, más nueva y con la misma firma. Devuelve el problema, o nulo. */
    static String revisar(Context c, File apk, Version v) {
        PackageManager p = c.getPackageManager(); PackageInfo n = p.getPackageArchiveInfo(apk.getPath(), PackageManager.GET_SIGNING_CERTIFICATES | PackageManager.GET_META_DATA); int mia = edicion(c);
        if (n == null || !c.getPackageName().equals(n.packageName) || n.getLongVersionCode() != v.codigo || v.codigo <= codigo(c) || mia == 0 || edicion(n) != mia) return "Ese archivo no es una versión nueva de Nexo Arcano.";
        try { SigningInfo a = p.getPackageInfo(c.getPackageName(), PackageManager.GET_SIGNING_CERTIFICATES).signingInfo, b = n.signingInfo; // si Android no la lee aquí, la exige igual al instalar
            if (a != null && b != null && b.getApkContentsSigners() != null && !new HashSet<>(Arrays.asList(a.getApkContentsSigners())).equals(new HashSet<>(Arrays.asList(b.getApkContentsSigners())))) return "La firma no es la nuestra. No la instalé."; } catch (PackageManager.NameNotFoundException e) { return "No pude revisar la firma."; }
        return null;
    }
    /** No llamar desde la pantalla: copia el archivo. */
    static void instalar(Context c, File apk) throws IOException {
        PackageInstaller i = c.getPackageManager().getPackageInstaller(); PackageInstaller.SessionParams q = new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL); q.setAppPackageName(c.getPackageName()); q.setSize(apk.length());
        if (Build.VERSION.SDK_INT >= 31) q.setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_REQUIRED); for (PackageInstaller.SessionInfo s : i.getMySessions()) try { i.abandonSession(s.getSessionId()); } catch (SecurityException e) { /* ya no estaba */ }
        int id = i.createSession(q); boolean listo = false;
        try (PackageInstaller.Session s = i.openSession(id)) {
            try (InputStream en = new FileInputStream(apk); OutputStream sale = s.openWrite("app", 0, apk.length())) { byte[] b = new byte[1 << 16]; int n; while ((n = en.read(b)) > 0) sale.write(b, 0, n); s.fsync(sale); }
            s.commit(PendingIntent.getBroadcast(c, id, new Intent(c, Instalador.class), PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 31 ? PendingIntent.FLAG_MUTABLE : 0)).getIntentSender()); listo = true;
        } finally { if (!listo) try { i.abandonSession(id); } catch (SecurityException e) { /* ya no estaba */ } }
    }
    @SuppressWarnings("deprecation") @Override public void onReceive(Context c, Intent i) {
        int e = i.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE);
        if (e == PackageInstaller.STATUS_PENDING_USER_ACTION) { Intent k = i.getParcelableExtra(Intent.EXTRA_INTENT); if (k != null) try { c.startActivity(k.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); return; } catch (ActivityNotFoundException x) { /* se avisa abajo */ } }
        if (e == PackageInstaller.STATUS_SUCCESS) return;
        String t = e == PackageInstaller.STATUS_FAILURE_ABORTED ? "No se instaló. Quedó guardada para cuando quieras." : e == PackageInstaller.STATUS_FAILURE_STORAGE ? "Falta espacio en la tablet." : e == PackageInstaller.STATUS_FAILURE_CONFLICT ? "La firma no calza con la app que tienes." : e == PackageInstaller.STATUS_FAILURE_BLOCKED ? "La tablet bloqueó la instalación." : "Android no pudo instalarla.";
        Oyente o = oyente; if (o != null) o.instalador(t);
    }
}
