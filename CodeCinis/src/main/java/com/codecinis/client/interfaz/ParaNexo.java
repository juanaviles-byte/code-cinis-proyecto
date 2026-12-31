package com.codecinis.client.interfaz;

import com.codecinis.client.cuerpos.VistaCuerpos;
import com.codecinis.client.granos.Granos;
import com.codecinis.core.cuerpos.Cuerpo;
import com.codecinis.soberano.Rostros;
import java.nio.file.*;
import java.util.*;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

/**
 * Lo nuevo que la app dibuja. Los nombres son los de DATOS-COMPARTIDOS: no cambiarlos aqui solo. Lo de la clase del autor viaja unicamente
 * en su PC, donde existe el archivo privado de su edicion.
 */
public final class ParaNexo {
    /** Cada sistema agrega lo suyo. */
    public static final List<Consumer<Map<String, Object>>> SUMAN = new ArrayList<>();
    private static Boolean autor;

    private ParaNexo() { }

    public static boolean delAutor() {
        if (autor == null) autor = Files.exists(Path.of(System.getProperty("user.home", "."), ".nexoarcano", "edicion-del-autor"));
        return autor;
    }

    /** Un nombre escrito por alguien, sin los signos que separan. */
    public static String limpio(String s) { return s.replaceAll("[|;=\\n\\r]", " ").trim(); }

    public static void pone(Map<String, Object> m) {
        LocalPlayer p = Minecraft.getInstance().player;
        if (p == null) return;
        m.put("rango", Estado.rango(Estado.ahora()));
        m.put("granos", Granos.cuantos().name().toLowerCase(Locale.ROOT));
        com.codecinis.client.ingeniero.VistaTraje.paraNexo(p, m);
        boolean suya = delAutor() && com.codecinis.client.soberano.ConectaSoberano.mia();
        if (suya) {
            String r = Rostros.TODOS[Rostros.EN.getOrDefault(p.getId(), 0)];
            m.put("rostro", r + "|" + com.codecinis.client.soberano.MascaraViva.nombre(p) + "|" + (1 + Estado.rango(Estado.ahora())) + "|100");
            m.put("rostros", String.join(";", Rostros.TODOS));
            VistaCuerpos.V v = VistaCuerpos.mia();
            m.put("cuerpo", v == null || v.cuerpo() == null ? "" : v.cuerpo().id());
            StringBuilder s = new StringBuilder();
            for (Cuerpo c : Cuerpo.values()) s.append(s.length() == 0 ? "" : ";").append(c.id()).append('|').append(VistaCuerpos.confianza(c));
            m.put("cuerpos", s.toString());
        } else if (delAutor()) for (String n : new String[] {"rostro", "rostros", "cuerpo", "cuerpos"}) m.put(n, "");
        for (Consumer<Map<String, Object>> f : SUMAN) f.accept(m);
    }
}
