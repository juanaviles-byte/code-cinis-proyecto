package nexo.materia;

/**
 * El brillo que dice qué hace un objeto cuando el juego acepta. El color confirma; la forma del movimiento lo dice también en gris. Es igual en las dos vistas: cada una dibuja los granos a su manera.
 * Un grano de cada tres lleva luz; los demás conservan el color del libro. La luz entra en un décimo de segundo y se va en medio, desde las puntas hacia el origen.
 */
public enum Accion {
    /** En puntas, hacia adelante, y se corta de golpe. */ ATACA(0xe8323c), /** Sube en gotas y se posa. */ CURA(0x46e16e), /** Rodea en placas que encajan. */ PROTEGE(0xffc850), /** Se cierra en anillos que aprietan. */ SUJETA(0x78d2ff);
    public static final int GRANOS = 60; public static final float DURA = 1.7f; public final int brillo; Accion(int c) { brillo = c; }

    /** Solo los libros cuyo objeto ataca, cura, protege o sujeta. Los demás no tienen brillo de acción. */
    public static Accion de(String clase) {
        switch (clase) {
            case "artillero_de_forja": case "maestro_del_crisol": case "filo_tempestuoso": return ATACA; case "boticario_del_alba": return CURA;
            case "baluarte_del_temple": case "caballero_del_alba": case "campeon_del_codice": case "guardia_del_sello_vivo": return PROTEGE; case "caballero_de_la_deuda": case "cazador_de_sombras": case "inquisidor_del_umbral": return SUJETA; default: return null;
        }
    }
    /**
     * Dónde va el grano «i» a los «t» segundos. Deja en «o»: x a la derecha, y hacia arriba, z hacia quien mira, el lado del grano y cuánta luz lleva; con luz 0 es del color del libro. El objeto ocupa de -1 a 1.
     * Falso si ese grano no se ve.
     */
    public boolean grano(int i, float t, float[] o) {
        if (t < 0 || t >= DURA || i < 0 || i >= GRANOS) return false; float punta, lado, fin;
        switch (this) {
            case ATACA: { // cinco puntas de doce granos: salen casi de golpe, quedan clavadas y se cortan
                int p = i / 12, k = i % 12; float ang = (p - 2) * .30f, largo = p == 2 ? 1.75f : p % 2 == 1 ? 1.45f : 1.1f, sale = Math.min(1, t / .16f), d = (.15f + k / 11f * largo) * sale; punta = k / 11f; fin = .75f; if (t > fin + .5f) return false;
                o[0] = -.75f + d * (float) Math.cos(ang); o[1] = d * (float) Math.sin(ang) * 1.15f; o[2] = .55f + .5f * d; lado = .15f * (1.15f - .8f * punta); if (t > fin && punta > 1 - (t - fin) / .5f) return false; break; }
            case CURA: { // doce gotas de cinco granos: suben despacio y se posan arriba del objeto
                int g = i / 12, q = i % 12; float espera = q * 7 % 12 * .045f, u = suave((t - espera) / .85f), cae = suave((t - espera - .85f) / .25f); if (t < espera) return false; punta = 1 - g / 4f; fin = 1.2f; float a = q * 2.4f, r = .3f + .62f * (q % 4) / 3f;
                o[0] = r * (float) Math.cos(a) + (g == 0 ? 0 : .05f * (g % 2 == 0 ? 1 : -1)) * (1 - cae); o[1] = -1 + 1.75f * u - .13f * g * (1 - cae) - .14f * cae; o[2] = .6f + .35f * (float) Math.sin(a); lado = .13f * (g == 0 ? 1.15f : 1 - .16f * g); break; }
            case PROTEGE: { // seis placas de diez granos: llegan una por una y encajan en un cerco de seis lados
                int p = i / 10, k = i % 10; float espera = p * .09f, u = Math.max(0, Math.min(1, (t - espera) / .22f)); if (t < espera) return false; float a = p * (float) Math.PI / 3 + (float) Math.PI / 6, r = 1.04f + .42f * (1 - u * u) + k / 5 * .2f, x = (k % 5 - 2) * (.23f + .03f * (k / 5)); punta = Math.abs(k % 5 - 2) / 2f; fin = 1.2f;
                o[0] = r * (float) Math.cos(a) - x * (float) Math.sin(a); o[1] = r * (float) Math.sin(a) + x * (float) Math.cos(a); o[2] = .5f; lado = .2f; break; }
            default: { // tres anillos de veinte granos: se cierran, ceden un poco y aprietan otra vez
                int q = i / 20, k = i % 20; float espera = q * .1f, s = t - espera; if (s < 0) return false; float u = suave(s / .4f), otra = suave((s - .55f) / .15f), r = 1.75f - .72f * u + (s > .4f && s < .55f ? .08f * (float) Math.sin((s - .4f) / .15f * Math.PI) : 0) - .15f * otra, a = k * (float) Math.PI / 10 + .7f * u; punta = Math.abs(k - 9.5f) / 9.5f; fin = 1.2f;
                o[0] = r * (float) Math.cos(a); o[1] = (q - 1) * .55f; o[2] = r * (float) Math.sin(a) * .62f + .2f; lado = .12f; }
        }
        float entra = Math.min(1, t / .12f), queda = t < fin ? 1 : Math.max(0, Math.min(1, 2 * (1 - (t - fin) / .5f) - punta)); if (queda <= 0) return false; o[3] = lado * (.5f + .5f * entra) * (.35f + .65f * queda); o[4] = i % 3 == 0 ? entra * queda : 0; return true;
    }
    private static float suave(float u) { u = Math.max(0, Math.min(1, u)); return u * u * (3 - 2 * u); }
}
