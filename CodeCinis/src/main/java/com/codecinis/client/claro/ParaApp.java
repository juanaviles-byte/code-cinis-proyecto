package com.codecinis.client.claro;

import com.codecinis.client.story.ClientStory;
import com.codecinis.viva.*;
import com.google.gson.*;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;

/** La ficha de la clase puesta, para la app: su titulo, sus colores, que hace cada boton y sus conjuros. Asi puede mostrar tambien una que no conoce. */
public final class ParaApp {
    private static int de = Integer.MIN_VALUE, van; private static String ficha = "", botones = "", conjuros = "";
    private ParaApp() { }
    private static String limpio(String s) { return s.replace('~', '-').replace('|', '/').replace(';', ','); }
    public static void pone(Map<String, Object> m) {
        int n = ClientStory.archetype(); if (n != de) { de = n; van = 0; } if (van < 12 && van++ % 3 == 0) arma(n); m.put("ficha", ficha); m.put("ficha-botones", botones); m.put("ficha-conjuros", conjuros);
    }
    private static void arma(int n) {
        ficha = botones = conjuros = ""; Lista l = Lista.de(n); if (n < 0 || (Lista.cerrada(n) || n == 41 || n == 42 || n == 44) && !com.codecinis.client.interfaz.ParaNexo.delAutor()) return; StringBuilder c = new StringBuilder();
        try (var r = new InputStreamReader(Minecraft.getInstance().getResourceManager().open(ResourceLocation.fromNamespaceAndPath("codecinis", String.format(Locale.ROOT, "interfaz/n%02d.json", n))), StandardCharsets.UTF_8)) { for (JsonElement e : JsonParser.parseReader(r).getAsJsonObject().getAsJsonArray("granos")) c.append(c.length() > 0 ? "," : "").append(e.getAsString()); } catch (Exception e) { c.setLength(0); }
        ficha = (l == null ? "" : limpio(l.titulo)) + "|" + c; Fichas.Clase f = Claro.suya(); if (f == null) return; StringBuilder b = new StringBuilder(); for (Fichas.Boton x : f.cerrado) if (x.hoja()) b.append(b.length() > 0 ? ";" : "").append(x.agachado() ? "agachado " : "").append(x.nombre()).append(x.mantiene() ? "+" : "").append('~').append(limpio(x.hace())); botones = b.toString();
        ClaseViva v = com.codecinis.viva.Vivas.clase(n); if (v == null) return; StringBuilder k = new StringBuilder(); for (Conjuro q : v.suyos()) k.append(k.length() > 0 ? ";" : "").append(limpio(Vivas.dice("codecinis.page." + q.nombre()))).append('~').append(limpio(Vivas.dice("codecinis.page." + q.nombre() + ".text"))); conjuros = k.toString();
    }
}
