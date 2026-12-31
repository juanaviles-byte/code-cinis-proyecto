package nexo.bloques;

import java.util.*;
import nexo.motor.*;

/** La prueba de todos los libros, sin pantalla: cada gesto debe llegar al final y el recorrido entero caber en cinco minutos, acostada y parada. */
public final class PruebaRecorrido {
    public static void main(String[] a) throws Exception {
        int mal = 0; for (float asp : a.length > 0 ? new float[] {Float.parseFloat(a[0])} : new float[] {5 / 3f, .6f}) {
            Recursos r = Recursos.carpeta("motor/recursos"); Escena e = new Escena(new Fuente(r.abrir("letra.txt")), 2600, r); e.proyeccion(asp); e.abrirEn(1.3f); for (int i = 0; i < 300; i++) { e.proyeccion(asp); e.actualizar(1 / 60f); }
            nexo.motor.Recorrido p = new nexo.motor.Recorrido(e.clases()); float[] contesta = {-1}; e.avisos = new Escena.Avisos() { public void pedir(String k, byte[] d) { p.pidio(); contesta[0] = .45f; } public void guardar(String n, byte[] d) {} };
            float t = 0, de = 0; int antes = 0; String va = p.libro(); StringBuilder s = new StringBuilder(); while (t < 900) { boolean sigue = p.paso(e, 1 / 60f, asp); if (!sigue || !p.libro().equals(va)) { s.append(String.format(Locale.ROOT, " %.1f", t - de)); if (p.pedidos == antes) { mal++; System.out.printf(Locale.ROOT, "MAL %s no llega al final (%.1f s)%n", va, t - de); } antes = p.pedidos; de = t; va = p.libro(); } if (!sigue) break; e.proyeccion(asp); e.actualizar(1 / 60f); t += 1 / 60f; if (contesta[0] > 0 && (contesta[0] -= 1 / 60f) <= 0) e.respuesta(true, ""); }
            if (t > 295) { mal++; System.out.println("MAL dura demasiado"); } System.out.printf(Locale.ROOT, "Recorrido, %s: %d de %d en %.0f segundos.%s%n", asp > 1 ? "acostada" : "parada", p.pedidos, p.cuantos(), t, s);
        } System.exit(mal == 0 ? 0 : 1);
    }
}
