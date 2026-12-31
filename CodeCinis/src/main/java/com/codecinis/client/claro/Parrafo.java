package com.codecinis.client.claro;

import java.util.*;
import net.minecraft.client.gui.*;

/** Un texto con botones adentro, en varias lineas. Los botones van entre llaves, igual que en las pistas. */
public final class Parrafo {
    public static final int ALTO = 12;
    /** Un pedazo que no se parte: una palabra, o un boton con lo que lleve pegado. */
    private record Pedazo(List<String> partes, int ancho) { }
    private final List<List<Pedazo>> lineas = new ArrayList<>(); private final Font f; public final int ancho;

    public Parrafo(Font f, String texto, int cabe) {
        this.f = f; int esp = f.width(" "), x = 0, mas = 0; List<Pedazo> l = new ArrayList<>();
        for (String s : texto.split(" ")) { if (s.isEmpty()) continue; List<String> p = Botones.parte(s); int a = Botones.ancho(f, p); if (x > 0 && x + esp + a > cabe) { mas = Math.max(mas, x); lineas.add(l); l = new ArrayList<>(); x = 0; } x += (x > 0 ? esp : 0) + a; l.add(new Pedazo(p, a)); }
        if (!l.isEmpty()) { lineas.add(l); mas = Math.max(mas, x); } ancho = mas;
    }
    public int alto() { return lineas.size() * ALTO; }
    public void dibuja(GuiGraphics g, int x, int y, int color) { int esp = f.width(" "); for (List<Pedazo> l : lineas) { int q = x; for (Pedazo p : l) { Botones.dibuja(g, f, p.partes, q, y, color); q += p.ancho + esp; } y += ALTO; } }
}
