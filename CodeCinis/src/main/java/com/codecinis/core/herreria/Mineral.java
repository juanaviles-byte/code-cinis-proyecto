package com.codecinis.core.herreria;

import static com.codecinis.core.herreria.Verbo.*;

/**
 * Los cincuenta minerales, en el mismo orden que {@link Aleacion#MATERIAL}. Un mineral dice qué hace, en qué momento cabe y
 * cuánto; nunca con qué condición: eso es del {@link Trato}.
 */
public final class Mineral {
    /** Momentos en que una acción cabe. Los primeros valen también como {@link Contexto#suceso}. */
    public static final int GOLPE = 0, RECIBE = 1, VENCE = 2, PASO = 3, SALTO = 4;
    /** Gustos. */
    public static final int MAGIA = 0, FORJA = 1, VIDA = 2, CUERPO = 3;
    /** Lados. El mundo es gris: ninguno rinde más. */
    public static final int HONDO = -1, GRIS = 0, CLARO = 1;
    /** De qué depende cuánto rinde. */
    public static final int SIEMPRE = 0, RITMO = 1, ESPALDA = 2, MOJADA = 3, LUNA = 4, DIAS = 5, GOTAS = 6, VOTO = 7, RACHA = 8, CREPUSCULO = 9, SOL_AGUA = 10, OSCURO = 11, PRIMERO = 12,
            APRETADOS = 13, CARGADO = 14, PROYECTIL = 15;
    /** El costado incómodo: qué hace cuando se nota. En sintonía hace lo contrario. */
    public static final int RUIDO = 0, DESGASTE = 1, PEREZA = 2, TIRON = 3, PESADO = 4, BRILLO = 5, HAMBRE = 6, RESBALA = 7;
    /** Cuándo se nota la maña. */
    public static final int AL_SOL = 0, EN_LLUVIA = 1, EN_AGUA = 2, EN_FRIO = 3, EN_FUEGO = 4, DE_NOCHE = 5, AL_ACTUAR = 6, SI_FALLA = 7, SOLO = 8, EN_GRUPO = 9, BAJO_TIERRA = 10, POCA_VIDA = 11;

    /**
     * @param verbo    qué hace
     * @param momento  cuándo cabe esa acción
     * @param medida   de qué depende cuánto rinde
     * @param vale     cuánto, en la unidad de su verbo: vida, segundos o bloques
     * @param descansa ticks entre una vez y otra, sin trato
     */
    public record Dato(Verbo verbo, int momento, int medida, float vale, int descansa, int gusto, int lado, int mana, int cuando) { }

    private static final Dato[] D = {
        d(AFIRMA, RECIBE, SIEMPRE, 0.7F, 80, FORJA, GRIS, DESGASTE, EN_LLUVIA),            // hierro
        d(TRASPASA, GOLPE, SIEMPRE, 4.03F, 100, FORJA, GRIS, BRILLO, EN_LLUVIA),            // cobre
        d(SABIDURIA, VENCE, SIEMPRE, 4.8F, 0, MAGIA, CLARO, DESGASTE, AL_ACTUAR),          // oro
        d(EMPUJA, GOLPE, SIEMPRE, 0.89F, 80, CUERPO, HONDO, PESADO, EN_AGUA),               // netherita
        d(PERFORA, GOLPE, SIEMPRE, 1.4F, 60, FORJA, CLARO, RESBALA, EN_FRIO),              // diamante
        d(HIERE, GOLPE, RITMO, 0.7F, 20, FORJA, GRIS, PEREZA, SI_FALLA),                   // cuarzo
        d(INTERRUMPE, GOLPE, SIEMPRE, 1.04F, 120, MAGIA, CLARO, RUIDO, AL_ACTUAR),          // amatista
        d(ASTILLA, GOLPE, SIEMPRE, 3.51F, 100, VIDA, HONDO, DESGASTE, EN_FUEGO),            // hueso
        d(IMPULSA, GOLPE, SIEMPRE, 3.2F, 100, VIDA, GRIS, DESGASTE, EN_FUEGO),             // madera
        d(SUELTA, RECIBE, SIEMPRE, 3.2F, 80, CUERPO, GRIS, PESADO, EN_LLUVIA),             // cuero
        d(QUEMA, GOLPE, SIEMPRE, 2.81F, 100, FORJA, GRIS, PEREZA, EN_AGUA),                 // cinisita
        d(REVELA, GOLPE, SIEMPRE, 7.12F, 120, MAGIA, CLARO, BRILLO, DE_NOCHE),              // vigilita
        d(HIERE, GOLPE, ESPALDA, 3.74F, 40, CUERPO, HONDO, PEREZA, AL_SOL),                 // umbrío
        d(ANIMA, GOLPE, SIEMPRE, 1.45F, 100, VIDA, CLARO, HAMBRE, SOLO),                    // ámbar de raíz
        d(SALTA, GOLPE, SIEMPRE, 2.91F, 80, MAGIA, GRIS, TIRON, EN_AGUA),                   // fulgurio
        d(AVISA, RECIBE, SIEMPRE, 12.8F, 160, MAGIA, CLARO, PEREZA, EN_GRUPO),              // resonita
        d(ATRAE, GOLPE, SIEMPRE, 2.64F, 60, CUERPO, GRIS, PESADO, EN_AGUA),                 // gravita
        d(MUDA, GOLPE, SIEMPRE, 2.89F, 60, FORJA, GRIS, PEREZA, EN_FRIO),                   // azogue
        d(REPARA, GOLPE, SOL_AGUA, 6.4F, 100, VIDA, CLARO, DESGASTE, EN_FUEGO),            // verdacero
        d(FLOTA, SALTO, SIEMPRE, 3.09F, 40, CUERPO, CLARO, TIRON, AL_ACTUAR),               // nubarita
        d(ESQUIVA, RECIBE, PROYECTIL, 1.6F, 160, MAGIA, HONDO, RESBALA, AL_SOL),           // vacuita
        d(GUARDA, RECIBE, SIEMPRE, 1.56F, 100, CUERPO, HONDO, HAMBRE, SI_FALLA),            // rencorio
        d(DEVUELVE, RECIBE, PROYECTIL, 1.05F, 40, MAGIA, CLARO, BRILLO, AL_SOL),            // espejuela
        d(FRENA, GOLPE, PRIMERO, 2.81F, 0, MAGIA, GRIS, PESADO, EN_FRIO),                   // escarchina
        d(HIERE, GOLPE, MOJADA, 1.69F, 40, VIDA, GRIS, DESGASTE, AL_SOL),                   // salobrina
        d(ALARGA, GOLPE, SIEMPRE, 3.2F, 100, VIDA, CLARO, TIRON, EN_FUEGO),                // ceralita
        d(REPARA, GOLPE, OSCURO, 6.4F, 100, VIDA, HONDO, PEREZA, AL_SOL),                  // moholita
        d(EMBARRA, RECIBE, SIEMPRE, 4.67F, 80, CUERPO, HONDO, PESADO, AL_ACTUAR),           // turbalita
        d(HIERE, GOLPE, LUNA, 1.06F, 40, MAGIA, CLARO, BRILLO, DE_NOCHE),                   // lunaria
        d(PROTEGE, GOLPE, SIEMPRE, 1.86F, 120, MAGIA, CLARO, RUIDO, AL_ACTUAR),             // campanil
        d(HIERE, GOLPE, DIAS, 0.94F, 40, FORJA, GRIS, RESBALA, SI_FALLA),                   // solera
        d(HIERE, GOLPE, GOTAS, 0.7F, 0, FORJA, GRIS, RUIDO, BAJO_TIERRA),                  // goterita
        d(SILENCIA, PASO, SIEMPRE, 4.8F, 40, CUERPO, HONDO, PEREZA, EN_GRUPO),             // sordina
        d(REPITE, GOLPE, SIEMPRE, 1.56F, 60, MAGIA, GRIS, HAMBRE, AL_ACTUAR),               // glosita
        d(HIERE, GOLPE, VOTO, 1.07F, 40, MAGIA, CLARO, PEREZA, SI_FALLA),                   // votivita
        d(HIERE, GOLPE, RACHA, 1.17F, 20, CUERPO, HONDO, HAMBRE, AL_ACTUAR),                // grana
        d(COMPARTE, GOLPE, SIEMPRE, 2.37F, 100, MAGIA, HONDO, TIRON, EN_GRUPO),             // hilvana
        d(TIZNA, GOLPE, SIEMPRE, 6.08F, 100, FORJA, HONDO, RUIDO, EN_FUEGO),                // tizna
        d(VUELVE, RECIBE, SIEMPRE, 1.5F, 200, VIDA, HONDO, DESGASTE, POCA_VIDA),           // retorna
        d(AFIRMA, RECIBE, APRETADOS, 0.7F, 60, CUERPO, GRIS, PESADO, SOLO),                // apretina
        d(CURA, VENCE, SIEMPRE, 0.7F, 0, VIDA, HONDO, HAMBRE, SOLO),                       // carmina
        d(CORRE, GOLPE, SIEMPRE, 1.34F, 60, MAGIA, HONDO, TIRON, AL_ACTUAR),                // deslada
        d(AFINA, GOLPE, SIEMPRE, 0.5F, 60, FORJA, HONDO, DESGASTE, EN_AGUA),               // lavaria
        d(BOTIN, VENCE, SIEMPRE, 1.6F, 0, FORJA, HONDO, DESGASTE, AL_ACTUAR),              // codicia
        d(ABSORBE, RECIBE, PRIMERO, 1.84F, 0, CUERPO, GRIS, PESADO, AL_ACTUAR),             // ladrilla
        d(ALCANZA, GOLPE, CARGADO, 2.41F, 0, MAGIA, GRIS, TIRON, SI_FALLA),                // corolina
        d(VUELTA, GOLPE, SIEMPRE, 2.47F, 100, MAGIA, HONDO, RESBALA, EN_AGUA),              // perlada
        d(HIERE, GOLPE, CREPUSCULO, 0.9F, 40, MAGIA, GRIS, PEREZA, BAJO_TIERRA),           // crepuscina
        d(PINCHA, RECIBE, SIEMPRE, 1.35F, 40, VIDA, GRIS, TIRON, EN_GRUPO),                 // espinela
        d(LEVANTA, GOLPE, CARGADO, 0.73F, 0, CUERPO, CLARO, TIRON, EN_LLUVIA),              // ventolina
    };
    public static final int CUANTOS = D.length;

    private Mineral() { }

    private static Dato d(Verbo v, int momento, int medida, float vale, int descansa, int gusto, int lado, int mana, int cuando) {
        return new Dato(v, momento, medida, vale, descansa, gusto, lado, mana, cuando);
    }

    public static Dato de(int mineral) { return D[mineral]; }

    public static String clave(int mineral) { return Aleacion.MATERIAL[mineral]; }

    /** ¿Se nota ahora la maña? */
    public static boolean seNota(int cuando, Contexto c, Motor.Ranura r) {
        return switch (cuando) {
            case AL_SOL -> c.sol && !c.noche;
            case EN_LLUVIA -> c.clima == Contexto.LLUVIA || c.clima == Contexto.TORMENTA;
            case EN_AGUA -> c.suelo == Contexto.AGUA;
            case EN_FRIO -> c.clima == Contexto.NIEVE;
            case EN_FUEGO -> c.suelo == Contexto.BRASA;
            case DE_NOCHE -> c.noche;
            // Una de cada tres veces: que se note sin cansar.
            case AL_ACTUAR -> r.usos % 3 == 0;
            case SI_FALLA -> c.sinPelea >= 60;
            case SOLO -> c.cerca <= 1;
            case EN_GRUPO -> c.cerca >= 3;
            case BAJO_TIERRA -> c.oscuro;
            default -> c.vida < .35F;
        };
    }

    /**
     * Cuánto rinde aquí y ahora; 0 si ahora no cabe. {@code sinFin}: tratos que no se acaban, y por eso dejan repetir a los
     * que solo valen una vez por pelea.
     */
    static float medida(int medida, Contexto c, Motor.Ranura r, boolean sinFin) {
        switch (medida) {
            case RITMO: return c.ritmo ? 1.5F : .5F;
            case ESPALDA: return c.espalda ? 1.6F : .3F;
            case MOJADA: return c.mojado ? 1.7F : .7F;
            case LUNA: { int lejos = c.luna > 4 ? 8 - c.luna : c.luna; return (c.noche ? 1.7F : 1.2F) - .25F * lejos; }
            case DIAS: return .6F + .08F * Math.min(10, c.dias);
            case GOTAS: return ++r.gotas % 5 == 0 ? 5 : 0;
            case VOTO: return c.voto ? 1.3F : .5F;
            case RACHA: return .3F + .2F * Math.min(7, c.racha);
            case CREPUSCULO: return c.hora >= 11000 && c.hora < 14000 || c.hora >= 22500 || c.hora < 1500 ? 1.9F : .8F;
            case SOL_AGUA: return c.mojado || !c.noche && c.sol ? 1.4F : .4F;
            case OSCURO: return c.oscuro ? 1.4F : .4F;
            case PRIMERO: return r.pelea != c.pelea ? 1 : sinFin ? .4F : 0;
            case APRETADOS: return .5F + .35F * Math.min(4, c.cerca);
            case CARGADO: return c.cargado ? 1 : 0;
            case PROYECTIL: return c.proyectil ? 1 : 0;
            default: return 1;
        }
    }
}
