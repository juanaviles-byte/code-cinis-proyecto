package com.codecinis.client.logros;

import static com.codecinis.client.mas.Cuaderno.*;

import com.codecinis.client.interfaz.Tablilla;
import com.codecinis.client.mas.Cuaderno;
import com.codecinis.hilo.Hilo;
import com.codecinis.logros.Logros;
import java.lang.reflect.Field;
import java.util.*;
import net.minecraft.advancements.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.toasts.AdvancementToast;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.event.ToastAddEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/** El capitulo de los logros: un capitulo por vez, y a los lados se pasa al otro. */
public final class PaginaLogros {
    private static CompoundTag ya = new CompoundTag(), va = new CompoundTag(); private static int cap; private static final Set<String> CUBIERTOS = new HashSet<>();
    private PaginaLogros() { }
    public static void olvida() { ya = new CompoundTag(); va = new CompoundTag(); }
    public static void suma() {
        for (Logros.Logro l : Logros.TODOS) if (l.mide().equals("avance")) CUBIERTOS.add(l.de()); MinecraftForge.EVENT_BUS.register(PaginaLogros.class); MinecraftForge.EVENT_BUS.register(Aviso.class);
        Hilo.escucha(Logros.QUE, t -> { ya = t.getCompound("ya"); if (t.contains("va")) va = t.getCompound("va"); for (Tag x : t.getList("nuevo", Tag.TAG_STRING)) { Logros.Logro l = Logros.POR.get(x.getAsString()); if (l != null) ESPERAN.add(new Aviso(l)); } });
        Cuaderno.suma("logros", () -> true, PaginaLogros::hoja, () -> Hilo.pide(Logros.QUE));
    }
    /** Con el libro abierto no se tapa la hoja: el aviso espera a que se cierre. */ private static final ArrayDeque<Aviso> ESPERAN = new ArrayDeque<>();
    @SubscribeEvent public static void alPasar(net.minecraftforge.event.TickEvent.ClientTickEvent e) { if (e.phase != net.minecraftforge.event.TickEvent.Phase.END || ESPERAN.isEmpty()) return; Minecraft m = Minecraft.getInstance(); if (m.level == null) ESPERAN.clear(); else if (!(m.screen instanceof com.codecinis.client.BookScreen)) while (!ESPERAN.isEmpty()) m.getToasts().addToast(ESPERAN.poll()); }
    private static boolean hay(Logros.Logro l) { return ya.contains(l.id()); }
    private static long son() { return Logros.TODOS.stream().filter(l -> !l.callado()).count(); }
    private static long tiene() { return Logros.TODOS.stream().filter(l -> !l.callado() && hay(l)).count(); }
    /** El renglon de la primera hoja. */ public static Renglon van(Renglon r) { return r.valor(tiene() + "/" + son()); }

    private static List<String> caps() { List<String> l = new ArrayList<>(Logros.CAPS); if (Logros.TODOS.stream().noneMatch(x -> x.callado() && hay(x))) l.remove("otros"); return l; }
    private static List<Renglon> hoja() {
        List<String> caps = caps(); cap = Math.floorMod(cap, caps.size()); String c = caps.get(cap); List<Renglon> l = new ArrayList<>(); boolean otros = c.equals("otros"); List<Logros.Logro> de = Logros.TODOS.stream().filter(x -> x.cap().equals(c) && (!otros || hay(x))).toList(); long n = de.stream().filter(PaginaLogros::hay).count();
        Renglon r = pasa(Cuaderno.renglon("codecinis.logros.cap." + c)).color(EMBER).chico(Aviso.cosa(Logros.ICONOS.get(Logros.CAPS.indexOf(c)))).valor("◀ " + (otros ? "" + n : n + "/" + de.size()) + " ▶"); if (!otros) r.barra((g, x, y, w, h, t) -> barra(g, x, y, w, (int) (100 * n / Math.max(1, de.size()))));
        r.dice("codecinis.logros.van", tiene(), son()).dice("codecinis.cuaderno.logros.dice"); if (!otros && !com.codecinis.core.Edicion.hay()) r.dice("codecinis.logros.callados"); l.add(r.haz("codecinis.logros.capitulo", () -> cap++));
        // Primero lo que falta y ya va andando; despues lo que falta; al final lo que ya esta.
        List<Logros.Logro> orden = new ArrayList<>(de); orden.sort(Comparator.comparingInt(x -> hay(x) ? 2 : va.contains(x.id()) ? 0 : 1)); for (Logros.Logro x : orden) l.add(uno(x)); return l;
    }
    private static Renglon pasa(Renglon r) { return r.lado(n -> cap += n); }
    private static Renglon uno(Logros.Logro l) {
        boolean si = hay(l); int n = va.getInt(l.id()); Component nombre = Component.translatable("codecinis.logro." + l.id()); ItemStack cosa = Aviso.cosa(l.icono()); Renglon r = pasa(Cuaderno.renglon("codecinis.logro." + l.id())).chico(cosa).color(si ? INK : FADED).valor(si ? "✔" : n > 0 ? Math.max(1, (int) (100L * n / l.n())) + "%" : "");
        if (si) r.dibujo((g, x, y, w, h, t) -> muestra(g, x, y, w, nombre, cosa, l.nivel())).alto(30).dice("codecinis.logro." + l.id() + ".dice").dice("codecinis.logros.dia", ya.getInt(l.id())).haz("codecinis.logros.oye", () -> { if (Aviso.suenan() == 0) Aviso.toca(l); });
        else { if (l.n() > 1) r.barra((g, x, y, w, h, t) -> barra(g, x, y, w, (int) (100L * n / l.n()))); r.dice("codecinis.logro." + l.id() + ".dice"); if (l.n() > 1) r.dice("codecinis.logros.lleva", n, l.n()); }
        return r;
    }
    private static void barra(GuiGraphics g, int x, int y, int w, int por) { int n = 20, a = Math.max(3, (w - 4) / n); for (int i = 0; i < n; i++) g.fill(x + i * a, y + 1, x + i * a + a - 1, y + 5, i * 100 < por * n ? 0xFFB5480F : 0x509A8260); }
    /** El mismo aviso, chico, como salio. */
    private static void muestra(GuiGraphics g, int x, int y, int w, Component nombre, ItemStack cosa, int nivel) { float k = Math.min(1, w / (float) Tablilla.ANCHO); g.pose().pushPose(); g.pose().translate(x, y, 0); g.pose().scale(k, k, 1); Aviso.pinta(g, Component.translatable("codecinis.logros.nuevo"), nombre, cosa, nivel, Tablilla.ANCHO); g.pose().popPose(); }

    /** Los progresos de Minecraft y de los otros mods salen con el marco de la clase. Los que ya son un logro nuestro no se avisan dos veces. */
    @SubscribeEvent public static void alAvisar(ToastAddEvent e) {
        if (!(e.getToast() instanceof AdvancementToast t) || !com.codecinis.client.interfaz.Gustos.barra()) return; Advancement a = null; try { for (Field f : AdvancementToast.class.getDeclaredFields()) if (f.getType() == Advancement.class) { f.setAccessible(true); a = (Advancement) f.get(t); } } catch (ReflectiveOperationException | RuntimeException x) { return; }
        if (a == null || a.getDisplay() == null) return; e.setCanceled(true); if (CUBIERTOS.contains(a.getId().toString())) return; DisplayInfo d = a.getDisplay(); ESPERAN.add(new Aviso(d.getTitle(), d.getIcon(), d.getFrame() == FrameType.CHALLENGE));
        if (d.getFrame() == FrameType.CHALLENGE) Minecraft.getInstance().getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1, 1));
    }
}
