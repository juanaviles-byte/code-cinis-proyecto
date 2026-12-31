package com.codecinis.core.hogar;

import java.util.*;

/** Lo que hay que poner en una casa, en orden, y que se eligio para que se pueda revisar y contar. */
public final class Plan {
    /** Un bloque en su lugar. {@code extra}: «cofre:tabla», «item:cosa» o nada. {@code de}: a que conjunto pertenece. */
    public record Puesto(int x, int y, int z, String bloque, String extra, int de) { }
    public final List<Puesto> puestos = new ArrayList<>(); public final List<String> conjuntos = new ArrayList<>(); public String cuenta = "", estilo = ""; public String madera = "", colores = "";
    /** Cabezas de las camas, y lugares a los que se comprobo que se llega. */ public final List<int[]> camas = new ArrayList<>(), accesos = new ArrayList<>();
    public int suelo, ocupado, oscuras; public boolean seLlega = true;
    /** Lo que se suma a la cuenta de la aldea para no repetirlo en la casa de al lado. */
    public List<String> vistos() { List<String> v = new ArrayList<>(conjuntos); v.add("m:" + madera); v.add("c:" + colores); return v; }
}
