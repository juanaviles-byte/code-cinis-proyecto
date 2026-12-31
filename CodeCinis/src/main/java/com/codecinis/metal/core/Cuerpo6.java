package com.codecinis.metal.core;

import java.util.*;

/** Un cuerpo de seis partes: torso, cabeza, brazo derecho, brazo izquierdo, patas y espalda. Cada parte da una sola cosa y cuesta puntos. */
public record Cuerpo6(String torso, String cabeza, String bd, String bi, String patas, String espalda) {
    public static final int TOPE = 14;
    /** vida, daño, paso (en centesimas), puntos y si pega lento. */
    private record P(int torso, int cabeza, int brazo, int patas, int puntos) { }
    private static final Map<String, P> T = new LinkedHashMap<>();
    static {
        T.put("cobre", new P(8, 1, 1, 8, 2)); T.put("enjambre", new P(4, 1, 1, 0, 1)); T.put("escriba", new P(2, 0, 0, 12, 1)); T.put("geoda", new P(16, 1, 2, 0, 3)); T.put("horno", new P(12, 2, 2, 2, 3)); T.put("marea", new P(10, 1, 1, 4, 2)); T.put("rastro", new P(8, 2, 0, 12, 3));
        T.put("rodador", new P(18, 1, 2, -4, 3)); T.put("torre", new P(24, 1, 4, -8, 4)); T.put("vaina", new P(10, 1, 1, 4, 2)); T.put("velo", new P(4, 1, 1, 8, 2)); T.put("yunque", new P(18, 1, 4, -6, 4));
        T.put("creeper", new P(6, 2, 0, 4, 2)); T.put("golem", new P(22, 1, 4, -6, 4)); T.put("arana", new P(6, 2, 0, 10, 3)); T.put("enderman", new P(6, 1, 2, 8, 3)); T.put("fantasma", new P(4, 0, 0, 0, 2)); T.put("devastador", new P(20, 3, 0, 0, 4)); T.put("zombi", new P(8, 1, 1, 0, 1));
    }
    private static final Set<String> SIN_BRAZOS = Set.of("escriba", "rastro", "creeper", "arana", "fantasma", "devastador"), SIN_PATAS = Set.of("enjambre", "fantasma", "devastador"), ESPALDA = Set.of("enjambre", "fantasma", "rastro", "escriba", "arana");
    public static List<String> para(int zona) { List<String> l = new ArrayList<>(); if (zona > 0) l.add("-"); for (String s : T.keySet()) if (zona == 0 && !s.equals("fantasma") || zona == 1 && !s.equals("fantasma") || (zona == 2 || zona == 3) && !SIN_BRAZOS.contains(s) || zona == 4 && !SIN_PATAS.contains(s) || zona == 5 && ESPALDA.contains(s)) l.add(s); return l; }
    public String parte(int z) { return switch (z) { case 0 -> torso; case 1 -> cabeza; case 2 -> bd; case 3 -> bi; case 4 -> patas; default -> espalda; }; }
    public Cuerpo6 con(int z, String s) { String[] p = {torso, cabeza, bd, bi, patas, espalda}; p[z] = s; return new Cuerpo6(p[0], p[1], p[2], p[3], p[4], p[5]); }
    public static Cuerpo6 de(String s) { String[] p = s.split(","); return p.length != 6 ? null : new Cuerpo6(p[0], p[1], p[2], p[3], p[4], p[5]); }
    @Override public String toString() { return String.join(",", torso, cabeza, bd, bi, patas, espalda); }
    /** Las partes chicas cuestan la mitad: cabeza, patas y espalda. */
    public int puntos() { float n = 0; for (int z = 0; z < 6; z++) { P p = T.get(parte(z)); if (p != null) n += z == 0 || z == 2 || z == 3 ? p.puntos : p.puntos / 2F; } return (int) Math.ceil(n); }
    /** Lo que se arma en la terminal: partes que existen y no pasan del tope. */
    public boolean vale() { return existe() && puntos() <= TOPE; }
    /** Una criatura entera, sacada de su carta, no se mide por puntos: la limita su carta. */
    public boolean existe() { if (torso.equals("-")) return false; for (int z = 0; z < 6; z++) if (!para(z).contains(parte(z))) return false; return true; }
    public int vida() { P p = T.get(torso); return 14 + (p == null ? 0 : p.torso); }
    public int dano() { int n = 3; P c = T.get(cabeza), d = T.get(bd), i = T.get(bi); if (c != null) n += c.cabeza; if (d != null) n += d.brazo; if (i != null) n += i.brazo / 2; return n; }
    public float paso() { P p = T.get(patas); return .27F + (p == null ? 0 : p.patas / 100F * .5F); }
    public boolean trepa() { return patas.equals("arana"); }
    public boolean vuela() { return espalda.equals("fantasma") || espalda.equals("enjambre"); }
}
