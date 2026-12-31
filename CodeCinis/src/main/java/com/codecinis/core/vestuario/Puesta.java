package com.codecinis.core.vestuario;

/** Una pieza puesta en alguien: de qué está hecha, su medida y su ladeo (de −1 a 1), y si va del otro lado. */
public record Puesta(String pieza, String a, String b, int medida, int ladeo, boolean espejo) {
    public Puesta(String pieza, String a, String b) { this(pieza, a, b, 0, 0, false); }
}
