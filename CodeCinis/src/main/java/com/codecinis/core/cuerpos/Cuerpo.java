package com.codecinis.core.cuerpos;

import java.util.Locale;

/**
 * Los cuerpos que se pueden tomar. Aquí vive todo lo que es número, sin Minecraft. No sabe de clases: quién puede y de dónde
 * sale la arena lo dice {@link com.codecinis.cuerpos.Fuente}. La posición viaja por la red; lo guardado usa el nombre.
 */
public enum Cuerpo {
    HORNO(.75F, 1.95F, 1.68F, .84F, 12, 6, 16, -.05F, 0, 5, 160, 20, 80, 0xE2541C, 0xFFB14A),
    YUNQUE(1.35F, 2.5F, 2.10F, .98F, 18, 8, 26, -.25F, .5F, 7, 140, 28, 80, 0x7A3C30, 0xFF7828),
    ESCRIBA(.45F, .50F, .38F, .46F, 2, 1, 12, 0, 0, 2, 400, 8, 60, 0xDECEA8, 0xFFE896),
    GEODA(.80F, 1.95F, 1.68F, .86F, 16, 6, 18, -.15F, 0, 6, 150, 20, 90, 0xECB85C, 0xFFF4D2),
    COBRE(.70F, 2.1F, 1.80F, .88F, 9, 5, 13, 0, .5F, 5, 160, 24, 90, 0xBA6844, 0xFF3428),
    RODADOR(1.10F, 1.7F, 1.20F, .95F, 18, 6, 22, -.20F, 0, 6, 140, 24, 80, 0x4A4C54, 0xFF963C),
    ENJAMBRE(.90F, 1.2F, .95F, .80F, 7, 4, 13, 0, 0, 4, 180, 20, 100, 0x404E46, 0xFFD65A),
    VAINA(.80F, 1.95F, 1.68F, .86F, 10, 5, 17, -.10F, 0, 5, 160, 24, 80, 0x5C8C44, 0xE2FF8C),
    MAREA(.80F, 1.95F, 1.68F, .88F, 13, 5, 15, -.05F, 0, 5, 160, 20, 70, 0x5C968A, 0x4EC4E8),
    VELO(.60F, 2.3F, 2.00F, .90F, 6, 5, 15, 0, 0, 4, 180, 24, 110, 0x1E1A26, 0xD682FF),
    RASTRO(1.10F, 1.3F, 1.05F, .95F, 11, 6, 13, 0, .5F, 5, 170, 8, 80, 0x223C48, 0x46E8E2),
    TORRE(1.90F, 3.8F, 3.20F, 1.45F, 28, 10, 34, -.35F, 1, 9, 110, 36, 120, 0x707278, 0xFFBC5C);

    public final float ancho, alto, ojos, escala, dano, velocidad, paso;
    /** Medios corazones de costra, ticks entre golpes, puñados al entrar, ticks que dura cada puñado que come después, Brasa y descanso de L2. */
    public final int costra, cada, punados, come, brasa, descansa, color, brillo;

    Cuerpo(float ancho, float alto, float ojos, float escala, int costra, float dano, int cada, float velocidad, float paso, int punados, int come, int brasa, int descansa, int color, int brillo) {
        this.ancho = ancho;
        this.alto = alto;
        this.ojos = ojos;
        this.escala = escala;
        this.costra = costra;
        this.dano = dano;
        this.cada = cada;
        this.velocidad = velocidad;
        this.paso = paso;
        this.punados = punados;
        this.come = come;
        this.brasa = brasa;
        this.descansa = descansa;
        this.color = color;
        this.brillo = brillo;
    }

    private static final Cuerpo[] TODOS = values();

    public boolean grande() { return alto > 2.4F; }
    public boolean chico() { return alto < 1; }
    public String id() { return name().toLowerCase(Locale.ROOT); }
    public static int cuantos() { return TODOS.length; }
    /** Nulo si no hay. */
    public static Cuerpo de(int i) { return i < 0 || i >= TODOS.length ? null : TODOS[i]; }
}
