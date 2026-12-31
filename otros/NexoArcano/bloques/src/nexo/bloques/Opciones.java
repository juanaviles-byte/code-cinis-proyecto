package nexo.bloques;

/** Ajustes: los botones de piedra de un menú del juego. Aquí solo se elige; quien lo aplica es la app. */
final class Opciones extends Gesto {
    private static final String[] NIVEL = {"Ligero", "Medio"}, LUZ = {"Automático", "Encendido", "Apagado"}, SI = {"No", "Sí"}; private String dicho = "Cambiar de libro no borra tus dibujos.";
    Opciones(Interfaz u) { super(u); } String titulo() { return "Ajustes"; } void entrar() {} void fondo(Lienzo l, int x, int y) {} void actualizar(float dt) {}
    private void gira(String n, int si, int de) { u.ajustar(n, (u.ajuste(n, si) + 1) % de); }
    void boton(int i) {
        switch (i) { case 0: u.abrirGesto("estante"); return; case 1: u.app.enlace("interfaz", "libro"); dicho = "La app abrirá el libro en 3D."; break; case 2: gira("detalle", 1, 2); break; case 3: gira("luz", 0, 3); break; case 4: gira("cuadros", 0, 2); break; case 5: u.app.enlace("version", ""); dicho = "La app busca una versión nueva."; break; case 6: u.app.enlace("prueba", ""); dicho = "Dura unos cinco minutos. Deja la tablet quieta."; break; case 7: u.app.enlace("compartir", ""); dicho = "La app los comparte."; break; default: } u.cambio();
    }
    void panel(Lienzo l, int x, int y, int an, int al) {
        int por = u.parado ? 1 : 2; String[] t = {"Libro: " + u.nombreDe(u.clase.id), "Vista: Bloques", "Detalle: " + NIVEL[u.ajuste("detalle", 1)], "Brillo de noche: " + LUZ[u.ajuste("luz", 0)], "Contador de cuadros: " + SI[u.ajuste("cuadros", 0)], "Buscar versión nueva", "Probar todos los libros", "Compartir resultados"};
        int a = (an - 6 * (por - 1)) / por; for (int i = 0; i < t.length; i++) { int bx = x + i % por * (a + 6), by = y + 1 + i / por * 24; l.boton(bx, by, a, t[i], u.clase.piedra, u.hundida("boton" + i), false); u.zona("boton", i, bx, by, a, 20); } u.parrafo(l, x + 1 + (por == 2 ? a + 6 : 0), y + 1 + t.length / por * 24 + (por == 1 ? 4 : 1), a - 2, dicho, Interfaz.TINTA);
    }
}
