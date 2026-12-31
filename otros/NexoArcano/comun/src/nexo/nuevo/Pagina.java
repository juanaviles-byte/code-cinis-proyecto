package nexo.nuevo;

/** Una página del cuaderno: un cuerpo de bloquecillos y lo que se lee a su lado. */
abstract class Pagina {
    final Cuaderno c; final String nombre; Pagina(Cuaderno c, String nombre) { this.c = c; this.nombre = nombre; }
    /** Si hay algo que mostrar. */ abstract boolean hay();
    /** Cambia cuando el cuerpo debe armarse de nuevo. */ abstract String huella();
    abstract void molde(Granos.Molde m); /** Lo que se lee. */ abstract void escribe(Hoja h);
    /** Encima del cuerpo: nombres y marcas. */ void encima(Hoja h, Cuaderno.Marco m) { } /** Tocar el cuerpo. */ void toca(float x, float y, Cuaderno.Marco m) { } /** Cuántos centímetros deja libres abajo del cuerpo. */ float pie() { return 0; }
    /** Cuánto se inclina el cuerpo, en radianes, y cuánto mide un bloquecillo. */ float alza() { return .12f; } float lado() { return .62f; } /** Hacia dónde queda mirando. */ float giro() { return 0; }
    /** El dedo dentro del cuadro: 0 baja, 1 mueve, 2 sube. Verdadero si es para la página y no para girar. */ boolean dedo(int fase, float x, float y) { return false; } /** Un cuadro de bloquecillos sueltos en vez de un cuerpo. */ boolean rejilla() { return false; } /** Lo que se dice cuando el juego contesta que le falta algo. */ String falta() { return "Falta Brasa"; } void entra() { } void vive(float dt) { }
}
