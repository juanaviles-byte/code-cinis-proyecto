package nexo.app;

import android.content.Context;
import android.graphics.*;
import android.view.*;

/**
 * Modo apoyado: la tablet descansa en las piernas y el libro no hace caso a ningún roce.
 * Solo se despierta arrastrando el broche de cobre de un lado al otro, con un dedo y partiendo desde el broche.
 */
final class Broche extends View {
    private final Paint p = new Paint(); private final Runnable alSoltar; private final Piedra.Marco riel, pieza; private float x, dx; private boolean tomado; private float visto;
    Broche(Context c, Runnable alSoltar) { super(c); this.alSoltar = alSoltar; riel = new Piedra.Marco(0xd91d140e, 0xff3a1c12, 0xff7a3b20, Piedra.dp(c, 2.5f)); pieza = new Piedra.Marco(0xffb8683f, 0xffeaa678, 0xff4a2114, Piedra.dp(c, 2.5f)); p.setTypeface(Piedra.letra); p.setTextSize(Piedra.dp(c, 22)); p.setTextAlign(Paint.Align.CENTER); }
    private float lado() { return Piedra.dp(getContext(), 64); }
    private float anchoRiel() { return Math.min(getWidth() - Piedra.dp(getContext(), 48), Piedra.dp(getContext(), 380)); }
    private float izq() { return (getWidth() - anchoRiel()) / 2; }
    private float arriba() { return getHeight() - lado() - Piedra.dp(getContext(), 26); }
    void mostrar() { x = 0; tomado = false; visto = 1; invalidate(); }

    @Override protected void onDraw(Canvas c) {
        float a = izq(), b = arriba(), l = lado(); int alfa = Math.round(255 * Math.max(.45f, visto)); int capa = c.saveLayerAlpha(a, b, a + anchoRiel(), b + l, alfa);
        riel.setBounds(Math.round(a), Math.round(b), Math.round(a + anchoRiel()), Math.round(b + l)); riel.draw(c); p.setColor(Piedra.SUAVE); c.drawText("Desliza para despertar", a + l + (anchoRiel() - l) / 2, b + l / 2 + p.getTextSize() * .32f, p);
        pieza.setBounds(Math.round(a + x), Math.round(b), Math.round(a + x + l), Math.round(b + l)); pieza.draw(c); p.setColor(Piedra.TINTA); c.drawText("»", a + x + l / 2, b + l / 2 + p.getTextSize() * .32f, p); c.restoreToCount(capa);
        if (visto > 0 && !tomado) { visto = Math.max(0, visto - .01f); postInvalidateDelayed(40); }
    }
    /** Todo toque termina aquí: el libro de abajo nunca se entera. */
    @Override public boolean onTouchEvent(MotionEvent e) {
        float max = anchoRiel() - lado();
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN: float a = e.getX() - izq() - x, b = e.getY() - arriba(); tomado = a >= 0 && a <= lado() && b >= 0 && b <= lado(); dx = e.getX() - x; if (tomado) { visto = 1; invalidate(); } break;
            case MotionEvent.ACTION_POINTER_DOWN: tomado = false; volver(); break; // una mano apoyada no es un gesto
            case MotionEvent.ACTION_MOVE: if (!tomado) break; if (Math.abs(e.getY() - arriba() - lado() / 2) > lado() * 1.6f) { tomado = false; volver(); break; } x = Math.max(0, Math.min(max, e.getX() - dx)); invalidate(); break;
            case MotionEvent.ACTION_UP: boolean listo = tomado && x > max * .92f; tomado = false; if (listo) { x = 0; performHapticFeedback(HapticFeedbackConstants.CONFIRM); alSoltar.run(); } else volver(); break;
            default: tomado = false; volver();
        }
        return true;
    }
    private void volver() { x = 0; invalidate(); }
}
