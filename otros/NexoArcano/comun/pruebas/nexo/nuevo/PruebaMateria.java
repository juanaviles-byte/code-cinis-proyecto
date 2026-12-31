package nexo.nuevo;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/** De cada choque de la tabla tiene que salir lo que dice, sin que nadie toque la pantalla. */
public final class PruebaMateria {
    public static void main(String[] a) throws Exception {
        Textos t = new Textos(new Textos.Trae() { public String texto(String n) throws IOException { return new String(Files.readAllBytes(Paths.get("comun/recursos/datos", n).normalize()), StandardCharsets.UTF_8); } public Textos.Foto foto(String n) throws IOException { return Textos.Foto.leer(Files.readAllBytes(Paths.get("comun/recursos/datos", n))); } });
        Cuaderno c = new Cuaderno(new Datos(), t, new Cuaderno.Fuera() { public boolean pedir(String k, byte[] b) { return false; } public void cerrar() { } public void toque() { } }); int mal = 0;
        for (int v = 0; v < 2; v++) { c.marco.w = 10; c.marco.h = v == 0 ? 9 : 5; /* acostada y parada */ PaginaMateria p = new PaginaMateria(c); List<String[]> l = t.de("choques.txt");
            for (int i = 0; i < l.size(); i++) { String[] q = l.get(i); int n = p.prueba(i, 8); boolean bien = n >= 12; if (!bien) mal++; System.out.printf("%s %s + %s = %s: %d%n", bien ? "bien" : "MAL ", q[0], q[1], q[2], n); } }
        System.out.println(mal == 0 ? "Todos los choques salen." : mal + " no salen."); if (mal > 0) System.exit(1);
    }
}
