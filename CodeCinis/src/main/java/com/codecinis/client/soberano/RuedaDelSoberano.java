package com.codecinis.client.soberano;

import com.codecinis.client.RuedaDeCuerpos;
import com.codecinis.client.cuerpos.DibujoCuerpo;
import com.codecinis.client.cuerpos.HudCuerpos;
import com.codecinis.core.soberano.Corte;
import com.codecinis.core.soberano.Especie;
import com.codecinis.core.soberano.Vista;
import com.codecinis.soberano.RedSoberano;
import com.codecinis.soberano.Soberano.Accion;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.chat.Component;

/** Lo que la clase le presta a la rueda, al anillo y al dibujo de los cuerpos, que no la nombran. */
final class RuedaDelSoberano implements RuedaDeCuerpos.Corte {
    private static final Accion[] LLAMA = {Accion.LLAMA_ZOMBI, Accion.LLAMA_ESQUELETO, Accion.LLAMA_ARANA};

    private RuedaDelSoberano() { }

    static void conecta() {
        RuedaDeCuerpos.corte = new RuedaDelSoberano();
        HudCuerpos.libres = () -> {
            Vista v = VistaSoberano.mia();
            return v.es() ? Corte.PUNADOS - v.prestados() : -1;
        };
        DibujoCuerpo.cabeza = (p, pila, b, luz, parcial, edad) -> { if (VistaSoberano.de(p).es()) MascaraViva.dibuja(p, pila, b, luz, parcial, edad); };
    }

    @Override public int cuantos() { return LLAMA.length; }
    @Override public Component nombre(int i) { return Component.translatable("codecinis.soberano.especie." + Especie.de(i).id()); }
    @Override public int punados(int i) { return Especie.de(i).punados(); }
    @Override public void llama(int i) { RedSoberano.pide(LLAMA[i]); }
    @Override public float alto(int i) { return Especie.de(i) == Especie.ARANA ? 1.9F : 2.3F; }

    @Override public void dibuja(int i, PoseStack pila, MultiBufferSource b, int luz, float t) {
        Cajas c = Cajas.de(Especie.de(i).id());
        c.todo.render(pila, b.getBuffer(c.tipo), luz, OverlayTexture.NO_OVERLAY);
        c.brillo.render(pila, b.getBuffer(c.luz), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
    }
}
