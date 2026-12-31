package com.codecinis.client.libro;

/** Lo que el libro está haciendo en este cuadro. Lo llena quien lo dibuja; el modelo solo lo lee. */
public final class Pose {
    /** De 0, cerrado, a 1, abierto. Avanza a ritmo parejo: cada pieza decide su tramo. */
    public float open;
    /** Hasta dónde se abre este libro: 1 del todo; menos mientras está Cerrado, que se abre a medias. */
    public float openLimit = 1;
    /** Se está cerrando. Lo que se aparta de la tapa vuelve entonces junto con ella, no después. */
    public boolean closing;
    /** Segundos, sin fin: mueve el reposo. */
    public float time;
    /** De 0 a 1 mientras lanza; negativo si no está lanzando. */
    public float cast = -1;
    /** Cómo lanza: 0 golpe (seco, las brasas saltan), 1 aliento (suave, unas motas suben de la página). */
    public int castKind;
    /** De 0 a 1 mientras pasa una hoja; negativo si ninguna. Con {@link #flipBack} vuelve hacia atrás. */
    public float flip = -1;
    public boolean flipBack;
    /** De 0 a 1 mientras se arranca una página; negativo si no. */
    public float tear = -1;
    /** De 0 a 1 mientras se cose una página; negativo si no. */
    public float sew = -1;
    /** De 0, con Brasa, a 1, apagado. */
    public float dull;
    /** De 0 a 1: cuánto se arrima a quien lo lleva. Es solo lugar: no cambia su color ni su brillo. */
    public float near;
    /** De 0 a 1 mientras sacude la ceniza; negativo si no. */
    public float shake = -1;
    /** De 0 a 1: cuánto levanta el viento de una caída larga lo que cuelga. Solo lo pone el libro que flota. */
    public float lift;
    /** Brillo de las puntadas, vetas y brasas, de 0 a 1, antes de sumar el lanzamiento. */
    public float ember;
    /** Dibujo de cada página abierta: un índice de {@link Library#glyph}, o negativo si va en blanco. */
    public int leftGlyph = -1;
    public int rightGlyph = -1;
    public boolean leftTorn;
    public boolean rightTorn;
    /** Aspecto del dibujo de cada página: 0 recién escrito, 1 usado, 2 dominado. */
    public int leftAspect;
    public int rightAspect;
    /** De 0 a 1 mientras la tinta se escribe sola en esa página; negativo si ya está completa. */
    public float leftWrite = -1;
    public float rightWrite = -1;
    /** Cuánta Brasa queda, de 0 a 1: hasta ahí llega encendida la veta del lomo. */
    public float brasa = 1;
    /** Color de la veta: un pilar de {@link Library#pillars}, o negativo para el propio del libro. */
    /** La barra de Brasa que muestra el lomo, por su nombre interno; nulo es la del propio libro. Solo el muestrario la cambia. */
    public String bar;
    /** De 0 a 1: el latido de un libro que late. Quieto, cero. */
    public float pulso;
    /** Mala senda: la veta se ve estropeada. */
    public boolean veinBad;
    /** Fuerza del efecto al lanzar: 0 contenida, 1 intensa, 2 espectacular. */
    public int style = 1;
    /** De 0 a 1 mientras se niega: se cierra un poco y vuelve; negativo si no. */
    public float refuse = -1;

    /**
     * Si la hoja que pasa se dibuja: mientras pasa, y con el libro abierto casi hasta donde llega a abrirse. Un libro
     * Cerrado se abre a medias, y ahí también se tiene que ver.
     */
    public static boolean leafShows(float flip, float open, float openLimit) {
        return flip >= 0 && open > 0.9F * openLimit;
    }

    /** Cuánto dura cerrado mientras se niega: entra de golpe, se queda y vuelve despacio. */
    public static float refusal(float refuse) {
        return refuse < 0 ? 0 : Ease.window(refuse, 0, 0.12F) * (1 - Ease.SUAVE.apply(Ease.window(refuse, 0.72F, 1)));
    }
    /** Hacia dónde cae lo que cuelga, en el espacio del libro. */
    public float gravityX;
    public float gravityY;
    public float gravityZ = -1;
    /** Hacia dónde mira quien lanza, en el espacio del libro: hacia allá salen las brasas. */
    public float aimX;
    public float aimY = -0.8F;
    public float aimZ = 0.6F;

    public Pose reset() {
        open = 0;
        time = 0;
        cast = flip = tear = sew = shake = refuse = leftWrite = rightWrite = -1;
        leftAspect = rightAspect = castKind = 0;
        brasa = 1;
        bar = null;
        veinBad = false;
        style = 1;
        flipBack = leftTorn = rightTorn = false;
        dull = near = ember = lift = pulso = 0;
        leftGlyph = rightGlyph = -1;
        gravityX = gravityY = 0;
        gravityZ = -1;
        aimX = 0;
        aimY = -0.8F;
        aimZ = 0.6F;
        return this;
    }
}
