package com.arcanecontroller.core.binding;

import java.util.Locale;
import java.util.Optional;

/**
 * Acción asignable a un botón del mando (TD-009). Inmutable.
 *
 * <ul>
 *   <li>{@link Kind#KEY}: pulsar una {@code KeyMapping} por su nombre ({@code key.jump}, teclas de otros mods).</li>
 *   <li>{@link Kind#HOTBAR_NEXT} / {@link Kind#HOTBAR_PREVIOUS}: rueda del ratón, una ranura por pulsación.</li>
 *   <li>{@link Kind#PAUSE}: menú de pausa, como Esc en el juego.</li>
 *   <li>{@link Kind#PROFILE_NEXT} / {@link Kind#CONFIG_OPEN}: siguiente perfil y abrir la configuración del mando
 *       (etapa 7, TD-011).</li>
 *   <li>{@link Kind#CLOSE}: cerrar la pantalla, como Esc en una pantalla.</li>
 *   <li>Capa de pantalla (etapa 6, TD-010): clics del ratón emulado ({@link Kind#MOUSE_LEFT},
 *       {@link Kind#MOUSE_RIGHT}), mover pila ({@link Kind#QUICK_MOVE}), rueda ({@link Kind#SCROLL_UP},
 *       {@link Kind#SCROLL_DOWN}) y salto entre ranuras o botones ({@code NAVIGATE_*}).</li>
 * </ul>
 *
 * @param kind    tipo
 * @param keyName nombre de la {@code KeyMapping} si {@code kind == KEY}; si no, {@code null}
 */
public record GameAction(Kind kind, String keyName) {
    public enum Kind {
        KEY(null, Layer.GAME),
        HOTBAR_NEXT("hotbar.next", Layer.GAME),
        HOTBAR_PREVIOUS("hotbar.previous", Layer.GAME),
        PAUSE("pause", Layer.GAME),
        PROFILE_NEXT("profile.next", Layer.GAME),
        CONFIG_OPEN("config.open", Layer.GAME),
        CLOSE("close", Layer.SCREEN),
        MOUSE_LEFT("mouse.left", Layer.SCREEN),
        MOUSE_RIGHT("mouse.right", Layer.SCREEN),
        QUICK_MOVE("quick_move", Layer.SCREEN),
        SCROLL_UP("scroll.up", Layer.SCREEN),
        SCROLL_DOWN("scroll.down", Layer.SCREEN),
        NAVIGATE_UP("navigate.up", Layer.SCREEN),
        NAVIGATE_DOWN("navigate.down", Layer.SCREEN),
        NAVIGATE_LEFT("navigate.left", Layer.SCREEN),
        NAVIGATE_RIGHT("navigate.right", Layer.SCREEN);

        private final String keyword;
        private final Layer layer;

        Kind(String keyword, Layer layer) {
            this.keyword = keyword;
            this.layer = layer;
        }

        /** Palabra reservada en el texto de las asignaciones; {@code null} para {@link #KEY}. */
        public String keyword() {
            return keyword;
        }

        /**
         * Acción del propio mando, no del juego: va en el mismo botón de todos los perfiles. Si no, al pasar a un
         * perfil que no la tuviera no se podría volver con el mando (TD-011).
         */
        public boolean sharedByProfiles() {
            return this == PROFILE_NEXT || this == CONFIG_OPEN;
        }

        /** Única capa en la que vale esta acción. */
        public Layer layer() {
            return layer;
        }
    }

    public static final GameAction HOTBAR_NEXT = new GameAction(Kind.HOTBAR_NEXT, null);
    public static final GameAction HOTBAR_PREVIOUS = new GameAction(Kind.HOTBAR_PREVIOUS, null);
    public static final GameAction PAUSE = new GameAction(Kind.PAUSE, null);
    public static final GameAction CLOSE = new GameAction(Kind.CLOSE, null);
    public static final GameAction MOUSE_LEFT = new GameAction(Kind.MOUSE_LEFT, null);
    public static final GameAction MOUSE_RIGHT = new GameAction(Kind.MOUSE_RIGHT, null);
    public static final GameAction QUICK_MOVE = new GameAction(Kind.QUICK_MOVE, null);

    public GameAction {
        if (kind == null) {
            throw new IllegalArgumentException("tipo nulo");
        }
        if (kind == Kind.KEY) {
            if (!isValidKeyName(keyName)) {
                throw new IllegalArgumentException("nombre de tecla no válido: " + keyName);
            }
        } else {
            keyName = null;
        }
    }

    public static GameAction key(String name) {
        return new GameAction(Kind.KEY, name);
    }

    /**
     * Interpreta el texto de una acción: una palabra reservada (sin distinguir mayúsculas) o el nombre exacto de una
     * {@code KeyMapping}. Vacío si no es válido. Que la {@code KeyMapping} exista se comprueba en el juego.
     */
    public static Optional<GameAction> parse(String text) {
        if (text == null) {
            return Optional.empty();
        }
        String trimmed = text.trim();
        String lower = trimmed.toLowerCase(Locale.ROOT);
        for (Kind kind : Kind.values()) {
            if (kind.keyword != null && kind.keyword.equals(lower)) {
                return Optional.of(new GameAction(kind, null));
            }
        }
        return isValidKeyName(trimmed) ? Optional.of(key(trimmed)) : Optional.empty();
    }

    /** Nombre de {@code KeyMapping} plausible: no vacío, sin espacios, sin {@code =} ni {@code #}. */
    static boolean isValidKeyName(String name) {
        if (name == null || name.isEmpty()) {
            return false;
        }
        for (int i = 0; i < name.length(); i++) {
            char c = name.charAt(i);
            if (Character.isWhitespace(c) || c == '=' || c == '#') {
                return false;
            }
        }
        return true;
    }

    /** Texto equivalente, el mismo que acepta {@link #parse}. */
    public String text() {
        return kind == Kind.KEY ? keyName : kind.keyword;
    }

    @Override
    public String toString() {
        return text();
    }
}
