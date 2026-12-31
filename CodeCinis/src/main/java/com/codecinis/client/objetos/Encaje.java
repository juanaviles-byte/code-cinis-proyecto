package com.codecinis.client.objetos;

import com.codecinis.core.viva.Forma.Lugar;
import com.codecinis.core.viva.Forma.Parte;
import com.codecinis.objetos.Cosas;
import com.codecinis.objetos.InstrumentoItem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.world.item.ItemStack;

/**
 * Para que un instrumento no se dibuje dos veces. El dibujo vivo de cada clase trae el suyo en cubos lisos, pensado para la mano
 * vacía; con el objeto puesto, de ahí se ve solo lo que está vivo, y calzado sobre el modelo. Lo llama la base, antes de cada parte.
 */
public final class Encaje {
    private Encaje() { }

    /** Verdadero si esa parte se dibuja. Si hace falta, corre la pila. Con la mano vacía o con otra cosa, no cambia nada. */
    public static boolean va(PoseStack pila, Parte q, int clase, String nombre, ItemStack mano, boolean primeraPersona) {
        if (q.lugar != Lugar.MANO && q.lugar != Lugar.ARMA || q.gesto != 0 || !(mano.getItem() instanceof InstrumentoItem i) || i.clase != clase) return true;
        // Lo que no cambia con el ánimo ni con el modo es el cuerpo del instrumento.
        if (!primeraPersona || q.animos == -1 && q.modos == -1) return false;
        float[] e = Cosas.encaje(nombre);
        if (e == null) return true;
        if (e[3] <= 0) return false;
        pila.translate(e[0] / 16, e[1] / 16, e[2] / 16);
        pila.scale(e[3], e[3], e[3]);
        return true;
    }
}
