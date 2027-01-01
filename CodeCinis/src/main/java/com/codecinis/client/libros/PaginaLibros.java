package com.codecinis.client.libros;

import static com.codecinis.client.mas.Cuaderno.*;

import com.codecinis.client.mas.Cuaderno;
import com.codecinis.core.libros.Libros;
import com.codecinis.core.libros.Libros.*;
import com.codecinis.hilo.Hilo;
import com.codecinis.libros.LibroItem;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** El capitulo «Libros leidos»: lo encontrado, por clase. Dice con cuales se junta y con cuales no calza, y solo nombra los ya leidos. */
public final class PaginaLibros {
    private static final String C = "codecinis.cuaderno.libros."; static Leidos leidos = new Leidos(new byte[0]);
    private PaginaLibros() { }
    public static void conecta(IEventBus bus) {
        bus.addListener((FMLClientSetupEvent e) -> e.enqueueWork(() -> ItemProperties.register(com.codecinis.libros.ConectaLibros.LIBRO.get(), ResourceLocation.fromNamespaceAndPath("codecinis", "clase"), (s, l, q, n) -> LibroItem.clase(s) / 4F)));
        Hilo.escucha("libros", t -> { leidos = new Leidos(t.getByteArray("l")); if (t.contains("abre")) { Libro l = Libros.de(t.getInt("abre")); if (l != null) Minecraft.getInstance().setScreen(new PantallaLibro(l, List.of(t.getInt("parte")), false)); } });
    }
    public static void capitulos() { Cuaderno.suma("libros", () -> true, PaginaLibros::hojas, () -> Hilo.pide("libros")); }
    static Component titulo(Libro l) { return Component.translatable(l.clave() + ".titulo"); }

    private static List<Renglon> hojas() {
        List<Renglon> r = new ArrayList<>(); for (String c : Libros.CLASES) {
            List<Libro> l = Libros.todos().stream().filter(x -> x.clase().equals(c) && leidos.algo(x)).toList(); if (l.isEmpty()) continue; r.add(renglon(C + c).titulo().valor(String.valueOf(l.size()))); for (Libro x : l) r.add(hoja(x));
        } return r;
    }
    private static Renglon hoja(Libro x) {
        Renglon r = new Renglon(titulo(x)).chico(LibroItem.de(new Ejemplar(x, 0))).dice(Component.translatable(x.clave() + ".autor")); boolean entero = leidos.entero(x); if (!entero) r.dice(C + "partes"); else if (x.saber()) r.dice(x.clave() + ".saber");
        List<Libro> con = new ArrayList<>(), no = new ArrayList<>(); boolean falta = false; for (int n : x.junta()) { Libro y = Libros.de(n); if (leidos.algo(y)) { if (!x.choca().contains(n)) con.add(y); } else falta = true; } for (int n : x.choca()) { Libro y = Libros.de(n); if (leidos.algo(y)) no.add(y); else falta = true; }
        for (Libro y : no) r.dice(C + "choca", titulo(y)); for (Libro y : con) r.dice(C + "junta", titulo(y)); if (falta) r.dice(C + "falta");
        List<Integer> p = new ArrayList<>(); for (int i = 0; i < x.partes(); i++) if (leidos.parte(x, i)) p.add(i); return r.haz(C + "lee", () -> Minecraft.getInstance().setScreen(new PantallaLibro(x, p, true)));
    }
}
