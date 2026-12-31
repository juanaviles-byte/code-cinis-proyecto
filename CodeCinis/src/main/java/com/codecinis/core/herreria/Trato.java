package com.codecinis.core.herreria;

/**
 * Lo que le pasó a un mineral: cuándo actúa y a qué precio. No sabe de qué mineral se trata. Todos caben con todos, porque un
 * trato que se cumple en otro momento deja la acción lista, y el mineral la gasta cuando llega el suyo.
 */
public final class Trato {
    public static final int NINGUNO = 0, ENRAIZADO = 1, LAVADO = 2, AHUMADO = 3, SERENADO = 4, TRONADO = 5, MOHOSO = 6, IMBUIDO = 7, JURADO = 8, ENCANTADO = 9, DEL_PULSO = 10, ENNEGRECIDO = 11,
            CONSAGRADO = 12, AVASALLADO = 13, FERMENTADO = 14, DELINEADO = 15, ENCAUZADO = 16, ESTUDIADO = 17, DIVISADO = 18, LABRADO = 19, OLVIDADO = 20, DORADO = 21, PESADO = 22, INJERTADO = 23,
            CALCADO = 24, CARGADO = 25, ACECHADO = 26, PRESTADO = 27, FIADO = 28, RECOGIDO = 29, RONDADO = 30, A_PUNTO = 31, APANADO = 32, CEBADO = 33, SAHUMADO = 34, APLAZADO = 35, VELADO = 36,
            REGLADO = 37, MICELIADO = 38, MATERIA_VIVA = 39, ENJAMBRADO = 40;
    public static final String[] CLAVE = {"ninguno", "enraizado", "lavado", "ahumado", "serenado", "tronado", "mohoso", "imbuido", "jurado", "encantado", "del_pulso", "ennegrecido",
        "consagrado", "avasallado", "fermentado", "delineado", "encauzado", "estudiado", "divisado", "labrado", "olvidado", "dorado", "pesado", "injertado",
        "calcado", "cargado", "acechado", "prestado", "fiado", "recogido", "rondado", "a_punto", "apanado", "cebado", "sahumado", "aplazado", "velado", "reglado", "miceliado", "materia_viva", "enjambrado"};
    public static final int CUANTOS = CLAVE.length;
    /** De quién es cada trato, por número de clase; -1 si lo da el lugar o la magia. */
    private static final int[] CLASE = {-1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, 0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16, 17, 18, 19, 20, 21, 22, 23, 24, 43, 41, 42, 44};
    /** Lo que queda lista una acción que se cumplió antes de tiempo: diez segundos. */
    static final int LISTA = 200;
    /** Deuda que un ennegrecido puede pedir en una pelea. Es el tope que ya existe. */
    static final int TOPE_DEUDA = 20;
    /** Lo que se suma según el cuerpo del vencido, el suelo que se pisa y el clima que se trajo. */
    static final Verbo[] RASGO = {Verbo.AFIRMA, Verbo.EMBARRA, Verbo.IMPULSA, Verbo.QUEMA, Verbo.VUELTA},
            SUELO = {Verbo.AFIRMA, Verbo.FRENA, Verbo.QUEMA, Verbo.LEVANTA}, CLIMA = {Verbo.REVELA, Verbo.SUELTA, Verbo.FRENA, Verbo.SALTA, Verbo.QUEMA};
    /** Cuánto pesa cada trato. Lo único que se movió con la simulación. */
    static final float[] PESA = {1.32F, 0.93F, 0.91F, 1.00F, 1.29F, 0.87F, 1.04F, 1.69F, 0.88F, 0.90F, 1.90F, 0.57F, 1.59F, 0.98F, 1.60F, 0.89F, 0.66F, 1.01F, 1.90F, 1.03F, 1.16F, 0.63F, 0.62F, 1.16F, 1.32F, 1.48F, 1.04F, 1.23F, 0.95F, 1.25F, 1.33F, 1.32F, 1.13F, 1.23F, 0.49F, 1.14F, 0.60F, 1.76F, 1.38F, 1.21F, 1.24F};

    private Trato() { }

    public static int clase(int trato) { return CLASE[trato]; }

    /** El trato propio de una clase, o {@link #NINGUNO}. */
    public static int de(int clase) {
        clase = com.codecinis.viva.Lista.hermana(clase);
        for (int t = 12; t < CUANTOS; t++) if (CLASE[t] == clase) return t;
        return NINGUNO;
    }

    /** Escucha lo que pasa, aunque no sea el momento del mineral: junta, aprende o deja lista la acción. */
    static void oye(int trato, Contexto c, Motor.Ranura r) {
        switch (trato) {
            case IMBUIDO: if (c.suceso == Contexto.CONJURO) r.lista = c.ahora + LISTA; break;
            case JURADO: if (c.rompe) r.lista = c.ahora + 600; break;
            case AVASALLADO: if (c.suceso == Mineral.VENCE) { r.tipo = c.forma; r.lista = c.ahora + 600; } break;
            case FERMENTADO: r.carga = Math.min(2.4F, r.carga + c.anduvo / 8); break;
            case ESTUDIADO:
                if (c.suceso != Mineral.GOLPE) break;
                if (c.tipo == r.tipo) r.cuenta = Math.min(8, r.cuenta + 1);
                else if (--r.cuenta < 0) { r.cuenta = 1; r.tipo = c.tipo; }
                break;
            case LABRADO: if (c.suceso == Contexto.PLANTA) r.lista = c.ahora + 160; break;
            case OLVIDADO: if (!c.notado) r.lista = c.ahora + 100; break;
            case DORADO: if (c.suceso == Contexto.REPARADA) r.cuenta = Math.min(8, r.cuenta + 1); break;
            case INJERTADO: if (c.suceso == Contexto.FUEGO) { r.lista = c.ahora + 400; r.vez ^= 1; } break;
            case CALCADO: if (c.suceso == Mineral.RECIBE && c.efecto >= 0) { r.tipo = c.efecto; r.lista = c.ahora + 300; } break;
            case CARGADO: r.carga = Math.min(3, r.carga + c.corrio / 6); break;
            case ACECHADO: if (c.suceso == Contexto.AGACHA && c.sinPelea >= 100) r.lista = c.ahora + LISTA; break;
            case RECOGIDO: if (c.clima != r.cuenta) { r.tipo = r.cuenta; r.cuenta = c.clima; } break;
            case RONDADO: r.carga = Math.min(3, r.carga + c.anduvo / 4); break;
            default: break;
        }
    }

    /**
     * La fuerza con que actúa ahora, o 0 si no se cumple. Lo demás queda escrito en {@code o}: cuánto dura, cuándo llega, a
     * quién va y qué se le suma.
     */
    static float fuerza(int trato, int parte, int elegida, Contexto c, Motor.Ranura r, Obra o) {
        boolean lista = c.ahora < r.lista;
        switch (trato) {
            case ENRAIZADO:
                if (c.suelo == Contexto.TIERRA) o.suma(Verbo.REPARA, 1);
                return .6F + .12F * Math.min(8, r.usos / 30);
            case LAVADO: o.mana = 0; o.suma(Verbo.SUELTA, .6F); return .9F;
            case AHUMADO: o.dura = 2; o.veces = 2; o.cada = 40; o.baja = .45F; return .85F;
            case SERENADO: o.descanso = c.noche ? .5F : 1.3F; return 1;
            case TRONADO: { float f = Math.min(3, .6F + (c.ahora - r.ultima) / 100F); o.descanso = 2; return f; }
            case MOHOSO: o.descanso = .7F; o.espera = 40; o.veces = 4; o.cada = 50; o.baja = 1; return .3F;
            case IMBUIDO: if (!lista) return 0; r.lista = 0; o.descanso = 0; return 2;
            case JURADO: return lista ? 0 : 1.3F;
            case ENCANTADO:
                o.suma(Verbo.REPITE, .45F);
                if (c.afin < 0) { o.reves = true; o.mana = 1.5F; }
                return .85F + .12F * c.nivel;
            case DEL_PULSO: return c.enPelea < 60 ? 0 : Math.min(1.9F, c.enPelea / 300F);
            case ENNEGRECIDO:
                o.mana = 1.5F;
                if (c.deuda < TOPE_DEUDA) { o.descanso = .3F; o.deuda = 1; o.sinFin = true; }
                return .8F;
            case CONSAGRADO: return c.amigoASalvo ? 1.5F : .7F;
            case AVASALLADO: if (!lista) return .85F; o.suma(RASGO[r.tipo], .6F); return 1.1F;
            case FERMENTADO: { if (r.carga < .5F) return 0; float f = r.carga; r.carga = 0; o.descanso = .5F; return f; }
            case DELINEADO: return c.enTrazo ? 1.6F : .7F;
            case ENCAUZADO: o.suma(SUELO[c.suelo], .5F); return .8F;
            case ESTUDIADO: return c.tipo == r.tipo ? .7F + .12F * r.cuenta : .7F;
            case DIVISADO: return .4F + Math.min(1.8F, c.tramo / 6);
            case LABRADO: if (!lista) return .6F; o.quien = Obra.ZONA; o.descanso = .3F; return .7F;
            case OLVIDADO: return lista ? 1.9F : .4F;
            case DORADO: o.suma(Verbo.AFIRMA, .1F * r.cuenta); return .9F;
            case PESADO: o.reves = c.noche; return 1.25F;
            case INJERTADO: return lista ? 1.7F : .95F;
            case CALCADO: if (lista) o.suma(Verbo.TODOS[r.tipo], 1); return .85F;
            case CARGADO: if (r.carga < 1) return .4F; r.carga -= 1; o.descanso = 0; return 1.35F;
            case ACECHADO: if (!lista && !(c.agachado && c.sinPelea >= 100)) return .5F; r.lista = 0; return 2.4F;
            case PRESTADO: o.quien = c.amigo ? Obra.AMIGO : Obra.YO; return c.amigo ? 1.3F : .9F;
            case FIADO: r.vez ^= 1; return r.vez == 1 ? 2 : .5F;
            case RECOGIDO: o.suma(CLIMA[r.tipo], .5F); return .8F;
            case RONDADO: if (r.carga < 1) return 0; r.carga -= 1; o.descanso = 0; return .75F;
            case A_PUNTO: return 1.1F;
            case APANADO: return .6F + 1.2F * c.desgaste;
            case CEBADO: if (lista) return 0; r.lista = c.ahora + 1200; return 4;
            case SAHUMADO: o.suma(Verbo.CURA, .4F); return .8F;
            case APLAZADO: o.espera = 100; return 1.6F;
            case VELADO: o.quien = Obra.ZONA; o.veces = 3; o.cada = 20; o.baja = 1; return .45F;
            case REGLADO: return parte == elegida ? 1.45F : 0;
            case MICELIADO: o.pasa = .5F; return .8F;
            case MATERIA_VIVA: o.lejos = 3; return .85F;
            // Espada, hacha y escudo por turno: corta, frena o afirma.
            case ENJAMBRADO: r.vez = (r.vez + 1) % 3; o.suma(r.vez == 0 ? Verbo.QUEMA : r.vez == 1 ? Verbo.FRENA : Verbo.AFIRMA, .5F); return .85F;
            default: return 1;
        }
    }
}
