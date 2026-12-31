package nexo.honor.app;

import android.app.*;
import android.content.*;
import java.time.*;
import java.util.*;

/** Un aviso al día como máximo, a las seis de la tarde, y solo si él lo encendió. Dice qué falta, nada más. */
public final class Recuerda extends BroadcastReceiver {
    private static final String CANAL = "colonia"; static final int HORA = 18;
    private static PendingIntent toque(Context c) { return PendingIntent.getBroadcast(c, 1, new Intent(c, Recuerda.class), PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE); }
    /** Lo deja listo para la próxima tarde, o lo quita. */
    static void programa(Context c, boolean si) { AlarmManager a = c.getSystemService(AlarmManager.class); a.cancel(toque(c)); if (!si) { c.getSystemService(NotificationManager.class).cancel(1); return; } ZonedDateTime t = ZonedDateTime.now().withHour(HORA).withMinute(0).withSecond(0); if (!t.isAfter(ZonedDateTime.now())) t = t.plusDays(1); a.setWindow(AlarmManager.RTC, t.toInstant().toEpochMilli(), 3600000L, toque(c)); }
    @Override public void onReceive(Context c, Intent i) {
        SharedPreferences g = c.getSharedPreferences("micelio", Context.MODE_PRIVATE); if (!"si".equals(g.getString("aviso", "no"))) return; long ya = System.currentTimeMillis(), hoy = LocalDate.now().toEpochDay(); int h = LocalTime.now().getHour();
        if (h >= 9 && h < 21 && g.getLong("avisado", -1) != hoy) { String t = Cuidado.falta(Datos.de(g.getString("colonia", "")), Cuidado.lee(g.getString("cuidado", "")), ya, TimeZone.getDefault().getOffset(ya)); NotificationManager n = c.getSystemService(NotificationManager.class); if (t != null && n.areNotificationsEnabled()) { n.createNotificationChannel(new NotificationChannel(CANAL, "Colonia", NotificationManager.IMPORTANCE_LOW)); n.notify(1, new Notification.Builder(c, CANAL).setSmallIcon(c.getResources().getIdentifier("aviso", "drawable", c.getPackageName())).setContentTitle("Colonia").setContentText(t).setAutoCancel(true).setContentIntent(PendingIntent.getActivity(c, 0, new Intent(c, Micelio.class), PendingIntent.FLAG_IMMUTABLE)).build()); g.edit().putLong("avisado", hoy).apply(); } }
        programa(c, true);
    }
}
