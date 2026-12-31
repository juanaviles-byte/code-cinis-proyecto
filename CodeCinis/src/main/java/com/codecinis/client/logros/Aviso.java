package com.codecinis.client.logros;

import com.codecinis.client.interfaz.Tablilla;
import com.codecinis.logros.*;
import com.codecinis.manos.Manos;
import com.codecinis.viva.Lista;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.*;
import net.minecraft.client.gui.components.toasts.*;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.*;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

/** El aviso de un logro: el marco de tu clase, la cosa del logro y su melodia, tocada con el instrumento de tu pilar. */
public final class Aviso implements Toast {
    private final Component arriba, nombre; private final ItemStack cosa; private final int nivel; @Nullable private final Logros.Logro logro; private boolean sono; private final int ancho;
    Aviso(Logros.Logro l) { this(Component.translatable("codecinis.logros.nuevo"), Component.translatable("codecinis.logro." + l.id()), cosa(l.icono()), l.nivel(), l); }
    /** Los progresos de Minecraft y de los otros mods, con el mismo marco. */ Aviso(Component nombre, ItemStack cosa, boolean grande) { this(Component.translatable("codecinis.logros.minecraft"), nombre, cosa, grande ? 3 : 1, null); }
    private Aviso(Component arriba, Component nombre, ItemStack cosa, int nivel, @Nullable Logros.Logro l) { this.arriba = arriba; this.nombre = nombre; this.cosa = cosa; this.nivel = nivel; logro = l; ancho = Math.max(Tablilla.ANCHO, Math.min(230, 54 + Minecraft.getInstance().font.width(nombre))); }

    /** {@code @clase}: lo que lleva en la mano quien juega. {@code %n}: lo de esa clase. */
    static ItemStack cosa(String icono) {
        if (icono.equals("@clase")) { ItemStack s = Tablilla.clase() < 0 ? ItemStack.EMPTY : Manos.suyo(Tablilla.clase()); return s.isEmpty() ? new ItemStack(Items.BOOK) : s; }
        if (icono.startsWith("%")) { ItemStack s = Manos.suyo(Integer.parseInt(icono.substring(1))); return s.isEmpty() ? new ItemStack(Items.BOOK) : s; }
        return new ItemStack(BuiltInRegistries.ITEM.get(new ResourceLocation(icono)));
    }
    @Override public int width() { return ancho; }
    @Override public int height() { return Tablilla.ALTO; }
    @Override public Visibility render(GuiGraphics g, ToastComponent t, long lleva) { pinta(g, arriba, nombre, cosa, nivel, ancho); if (!sono) { sono = true; if (logro != null) toca(logro); } return lleva >= 5000 * t.getNotificationDisplayTimeMultiplier() ? Visibility.HIDE : Visibility.SHOW; }
    static void pinta(GuiGraphics g, Component arriba, Component nombre, ItemStack cosa, int nivel, int w) {
        Font f = Minecraft.getInstance().font; int color = Tablilla.color(); if (!Tablilla.dibuja(g, w, nivel)) { g.fill(0, 0, w, Tablilla.ALTO, 0xF01A1210); g.renderOutline(0, 0, w, Tablilla.ALTO, 0xFFB5480F); }
        g.fill(39, 5, w - 7, Tablilla.ALTO - 5, 0x78000000); g.drawString(f, arriba, 42, 7, 0xFF000000 | color, true); int cabe = w - 50; float k = Math.max(.7F, Math.min(1, cabe / (float) Math.max(1, f.width(nombre)))); List<FormattedCharSequence> l = f.split(nombre, (int) (cabe / k)); g.pose().pushPose(); g.pose().translate(42, 19, 0); g.pose().scale(k, k, 1); g.drawString(f, l.isEmpty() ? FormattedCharSequence.EMPTY : l.get(0), 0, 0, 0xFFFFFF, true); g.pose().popPose();
        g.renderItem(cosa, 18, 9);
    }

    // ------------------------------------------------------------------ la melodia

    private record Nota(long cuando, SoundEvent que, float tono, float fuerza) { }
    private static final List<Nota> COLA = new ArrayList<>(); private static long tic, libre;
    static void toca(Logros.Logro l) {
        Lista c = Lista.de(Tablilla.clase()); SoundEvent e = Suenan.DE.get(pilar(Tablilla.clase())).get(); long desde = Math.max(tic, libre); int[] n = l.notas(); int fin = 0;
        for (int i = 0; i + 1 < n.length; i += 2) { fin = Math.max(fin, n[i]); COLA.add(new Nota(desde + n[i], e, (float) Math.pow(2, n[i + 1] / 12.0), i + 2 >= n.length || l.nivel() > 2 ? .8F : .65F)); }
        // Cierra la clase, bajito, con su propio sonido.
        SoundEvent s = c == null ? null : ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("codecinis", "clase." + c.name().toLowerCase(Locale.ROOT) + ".termina")); if (s != null && l.nivel() > 1) COLA.add(new Nota(desde + fin + 3, s, 1, .3F)); libre = desde + fin + 12;
    }
    /** El pilar que manda en la clase. Las que viven de la tierra tienen el suyo. */
    private static String pilar(int n) { Lista c = Lista.de(n); return switch (n) { case 7, 11, 41 -> "naturaleza"; case 42 -> "corrupcion"; case 43 -> "oficio"; case 44 -> "vigilia"; default -> c == null ? "ninguno" : c.primero.name().toLowerCase(Locale.ROOT); }; }
    @SubscribeEvent public static void alPasar(TickEvent.ClientTickEvent e) { if (e.phase != TickEvent.Phase.END) return; tic++; if (COLA.isEmpty()) return; for (Iterator<Nota> i = COLA.iterator(); i.hasNext(); ) { Nota n = i.next(); if (n.cuando > tic) continue; i.remove(); Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(n.que, n.tono, n.fuerza)); } }
    static int suenan() { return COLA.size(); }
}
