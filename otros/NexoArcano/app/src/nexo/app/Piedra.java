package nexo.app;

import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.view.*;
import android.widget.*;

/** Piezas de interfaz con el aspecto de la guía: piedra oscura, cobre en relieve y letra pixelada. */
final class Piedra {
    private Piedra() {}
    static final int TINTA = 0xfff6e8cc, SUAVE = 0xffd0ba99, COBRE = 0xfff5a866, PANEL = 0xf236291f, BIEN = 0xffaddf96, MAL = 0xffff9a7a;
    static Typeface letra;

    /** Marco en relieve hecho de escalones, sin curvas. */
    static final class Marco extends Drawable {
        private final Paint p = new Paint(); private final int fondo, luz, sombra; private final float u; private boolean hundido;
        Marco(int fondo, int luz, int sombra, float unidad) { this.fondo = fondo; this.luz = luz; this.sombra = sombra; u = Math.max(2, Math.round(unidad)); }
        @Override public void draw(Canvas c) {
            Rect r = getBounds(); float a = r.left, b = r.top, d = r.right, e = r.bottom; r(c, 0xff1c110b, a + u, b, d - u, e); r(c, 0xff1c110b, a, b + u, d, e - u); r(c, fondo, a + u, b + u, d - u, e - u);
            int arr = hundido ? sombra : luz, aba = hundido ? luz : sombra; r(c, arr, a + u, b + u, d - u, b + 2 * u); r(c, arr, a + u, b + u, a + 2 * u, e - u); r(c, aba, a + u, e - 2 * u, d - u, e - u); r(c, aba, d - 2 * u, b + u, d - u, e - u);
        }
        private void r(Canvas c, int color, float a, float b, float d, float e) { p.setColor(color); c.drawRect(a, b, d, e, p); }
        @Override protected boolean onStateChange(int[] s) { boolean h = false; for (int x : s) if (x == android.R.attr.state_pressed || x == android.R.attr.state_selected) h = true; if (h == hundido) return false; hundido = h; invalidateSelf(); return true; }
        @Override public boolean isStateful() { return true; }
        @Override public void setAlpha(int a) {} @Override public void setColorFilter(ColorFilter f) {} @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }
    static int dp(Context c, float v) { return Math.round(v * c.getResources().getDisplayMetrics().density); }
    static TextView texto(Context c, String t, float sp, int color) { TextView v = new TextView(c); v.setText(t); v.setTextSize(sp); v.setTextColor(color); v.setTypeface(letra); v.setIncludeFontPadding(false); v.setLineSpacing(0, 1.05f); return v; }
    static TextView boton(Context c, String t, Runnable r) {
        TextView v = texto(c, t, 24, TINTA); v.setGravity(Gravity.CENTER); v.setMinHeight(dp(c, 60)); v.setMinWidth(dp(c, 60)); v.setPadding(dp(c, 16), dp(c, 8), dp(c, 16), dp(c, 10)); v.setBackground(new Marco(0xff8a4a2c, 0xffd98a5c, 0xff4a2114, dp(c, 2.5f))); v.setShadowLayer(.01f, 0, dp(c, 1.5f), 0xff2a120b);
        v.setClickable(true); v.setFocusable(true); v.setOnClickListener(x -> { x.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY); r.run(); }); return v;
    }
    static LinearLayout columna(Context c) { LinearLayout l = new LinearLayout(c); l.setOrientation(LinearLayout.VERTICAL); return l; }
    static LinearLayout fila(Context c, View... vs) { LinearLayout l = new LinearLayout(c); for (View v : vs) { LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, 1); p.setMargins(dp(c, 3), dp(c, 3), dp(c, 3), dp(c, 3)); l.addView(v, p); } return l; }
    static void pon(LinearLayout l, View v, int arriba) { LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2); p.topMargin = dp(l.getContext(), arriba); l.addView(v, p); }
}
