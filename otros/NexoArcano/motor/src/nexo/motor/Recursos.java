package nexo.motor;

import java.io.*;
import java.nio.charset.StandardCharsets;

/** De dónde salen los archivos: dentro del APK en la tablet, de una carpeta en el PC. */
public interface Recursos {
    InputStream abrir(String nombre) throws IOException;
    /** El orden de los libros, el mismo en las dos vistas. */ String LISTA = "aspectos/lista.txt";
    /** En el PC, cada vista mira su carpeta; lo común está en «comun/recursos» y el orden de los libros, en el libro. */
    static Recursos carpeta(String propia) { return conPrestada(n -> new FileInputStream(n.startsWith("comun/") ? "comun/recursos/" + n.substring(6) : n.startsWith("aspectos/lista") ? "motor/recursos/" + n : propia + "/" + n)); }
    /** Los mismos archivos, y además los de un libro prestado. */ static Recursos conPrestada(Recursos r) { return Prestada.sobre(r); }
    /** Los libros que se pueden elegir. Los de «lista-autor.txt» solo están en la tablet del autor: sin ese archivo, nadie sabe de ellos. */
    default java.util.List<String> libros() throws IOException { java.util.List<String> l = new java.util.ArrayList<>(nexo.ficha.Ficha.lista(texto(LISTA))); try { l.addAll(nexo.ficha.Ficha.lista(texto("aspectos/lista-autor.txt"))); } catch (IOException sinAutor) { } return l; }
    /** La ficha común de una clase. */ default nexo.ficha.Ficha ficha(String id) throws IOException { return nexo.ficha.Ficha.leer(texto("comun/fichas/" + id + ".txt")); }
    default byte[] leer(String nombre) throws IOException { try (InputStream e = abrir(nombre)) { ByteArrayOutputStream s = new ByteArrayOutputStream(); byte[] b = new byte[8192]; for (int n; (n = e.read(b)) > 0; ) s.write(b, 0, n); return s.toByteArray(); } }
    default String texto(String nombre) throws IOException { return new String(leer(nombre), StandardCharsets.UTF_8); }
}
