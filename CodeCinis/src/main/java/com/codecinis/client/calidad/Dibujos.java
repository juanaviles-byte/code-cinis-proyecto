package com.codecinis.client.calidad;

import com.codecinis.CodeCinis;
import java.util.ArrayList;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Los dibujos HD, desde el libro. Al subir la calidad se ofrecen y al bajarla se avisa que siguen puestos; nunca se cambian solos.
 * Cambiar de paquete recarga todo, asi que se hace una vez, al cerrar el libro, y no con cada flecha.
 */
@Mod.EventBusSubscriber(modid = CodeCinis.ID, value = Dist.CLIENT)
public final class Dibujos {
    private static final String HD = "codecinis_hd";
    private static Boolean quiere; private static final java.util.Set<String> DICHO = new java.util.HashSet<>(); private static String avisa;
    static { Calidad.alCambiar(Dibujos::alCambiarCalidad); }
    private Dibujos() { }

    public static boolean puestos() { return Minecraft.getInstance().getResourcePackRepository().getSelectedIds().contains(HD); }
    public static String estado() { return (quiere != null ? quiere : puestos()) ? "hd" : "normal"; }
    public static void cambia() { quiere = !(quiere != null ? quiere : puestos()); }

    /** Cada aviso, una vez por sesion y solo si hace falta. */
    private static void alCambiarCalidad() { boolean alta = Calidad.desde(Calidad.ALTO); String q = alta ? "ofrece" : "pesan"; avisa = alta == puestos() || DICHO.contains(q) ? null : q; }

    @SubscribeEvent public static void alPasar(TickEvent.ClientTickEvent e) {
        Minecraft m = Minecraft.getInstance(); if (e.phase != TickEvent.Phase.END || m.screen != null || m.getOverlay() != null || quiere == null && avisa == null) return;
        if (quiere != null) { boolean si = quiere; quiere = null; avisa = null; if (si != puestos()) pon(m, si); return; }
        String q = avisa; avisa = null; if (m.level == null) return; DICHO.add(q); m.getToasts().addToast(SystemToast.multiline(m, SystemToast.SystemToastIds.PERIODIC_NOTIFICATION, Component.translatable("codecinis.back.dibujos"), Component.translatable("codecinis.back.dibujos." + q)));
    }
    private static void pon(Minecraft m, boolean si) {
        var r = m.getResourcePackRepository(); r.reload(); var l = new ArrayList<>(r.getSelectedIds()); l.remove(HD); if (si) { int i = l.indexOf("codecinis_normal"); l.add(i < 0 ? l.size() : i + 1, HD); } // justo encima del Normal: lo que el jugador puso mas arriba sigue mandando
        r.setSelected(l); m.options.updateResourcePacks(r);
    }
}
