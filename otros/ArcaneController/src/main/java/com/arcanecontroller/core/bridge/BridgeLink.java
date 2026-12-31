package com.arcanecontroller.core.bridge;

import java.util.HashMap;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;

/**
 * Un mod enlazado (TD-013). Los dos se hablan con funciones y tipos de Java corrientes, así ninguno necesita al otro
 * para compilar. Un fallo suyo se atrapa aquí: nunca llega al mando. A la tercera vez seguida, el enlace se apaga.
 */
public final class BridgeLink {
    public static final int PROTOCOL = 1;
    static final int MAX_FAILURES = 3;

    private final String mod;
    private final BiFunction<String, Object, Object> port;
    private final BiConsumer<String, Throwable> log;
    private int failures;
    private boolean off;

    private BridgeLink(String mod, BiFunction<String, Object, Object> port, BiConsumer<String, Throwable> log) {
        this.mod = mod;
        this.port = port;
        this.log = log;
    }

    /**
     * Lee el saludo de otro mod: {@code nombre}, {@code protocolo} (el que prefiere), {@code minimo} (el que acepta) y
     * {@code puerto}. Contesta {@code enlace} o {@code rechazo}. Devuelve {@code null} si no hay acuerdo.
     */
    @SuppressWarnings("unchecked")
    public static BridgeLink greet(Object greeting, BiFunction<String, Object, Object> ours, BiConsumer<String, Throwable> log) {
        if (!(greeting instanceof Map<?, ?> data) || !(data.get("puerto") instanceof BiFunction<?, ?, ?> theirs)
                || !(data.get("protocolo") instanceof Integer wanted) || !(data.get("minimo") instanceof Integer least)) {
            log.accept("saludo no válido; se ignora", null);
            return null;
        }
        BridgeLink link = new BridgeLink(String.valueOf(data.get("nombre")), (BiFunction<String, Object, Object>) theirs, log);
        if (least > PROTOCOL || wanted < 1) {
            link.send("rechazo", "Arcane Controller entiende el acuerdo " + PROTOCOL + " y se pide el " + least);
            log.accept(link.mod + " pide un acuerdo más nuevo (" + least + "): hay que actualizar Arcane Controller", null);
            return null;
        }
        Map<String, Object> answer = new HashMap<>();
        answer.put("protocolo", Math.min(wanted, PROTOCOL));
        answer.put("puerto", ours);
        link.send("enlace", answer);
        return link.off ? null : link;
    }

    public String mod() {
        return mod;
    }

    public boolean isOff() {
        return off;
    }

    /** Nunca lanza nada. */
    public void send(String message, Object data) {
        if (off) {
            return;
        }
        try {
            port.apply(message, data);
            failures = 0;
        } catch (Exception | LinkageError e) {
            failures++;
            off = failures >= MAX_FAILURES;
            log.accept(mod + " falló al recibir «" + message + "»"
                    + (off ? "; el puente se apaga y el mando sigue como siempre" : ""), e);
        }
    }
}
