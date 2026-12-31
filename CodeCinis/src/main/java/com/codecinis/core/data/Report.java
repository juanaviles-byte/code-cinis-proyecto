package com.codecinis.core.data;

import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;

/** Lo que salió mal al leer los JSON. Un error deja fuera un archivo; un aviso no. Ninguno cierra el juego. */
public final class Report {
    private final List<String> errors = new ArrayList<>();
    private final List<String> warnings = new ArrayList<>();

    void error(String message) {
        errors.add(message);
    }

    void warn(String message) {
        warnings.add(message);
    }

    public List<String> errors() {
        return List.copyOf(errors);
    }

    public List<String> warnings() {
        return List.copyOf(warnings);
    }

    void log(Logger logger) {
        errors.forEach(message -> logger.error("Code Cinis: {}", message));
        warnings.forEach(message -> logger.warn("Code Cinis: {}", message));
    }
}
