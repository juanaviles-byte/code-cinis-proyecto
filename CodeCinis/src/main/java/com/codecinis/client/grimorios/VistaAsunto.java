package com.codecinis.client.grimorios;

import com.codecinis.client.RuedaDeGestos;
import com.codecinis.client.mas.Cuaderno;
import com.codecinis.core.mundo.Causas;
import com.codecinis.core.mundo.Causas.Cosa;
import com.codecinis.grimorios.Portador;
import com.codecinis.hilo.Hilo;
import com.codecinis.mundo.Mundo;
import java.util.*;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.*;
import net.minecraft.world.item.*;

/** Lo que se ve de un asunto entre dos portadores: el globo de quien vino, y el renglon en «Ahora». */
public final class VistaAsunto {
    private static final String T = "codecinis.mundo."; /** Lo ultimo que conto el servidor. */ public static CompoundTag son = new CompoundTag();
    private VistaAsunto() { }
    static void conecta() { Hilo.escucha(Mundo.QUE, t -> { if (t.getString("que").equals("asunto")) abre(t); else if (t.getString("que").equals("estado")) son = t; }); }
    static MutableComponent tr(String k, Object... o) { return Component.translatable(T + k, o); }

    /** Lo que provoco esto, dicho sin decir quien. */
    public static MutableComponent causa(String c) { if (!c.startsWith("eco.")) return tr("causa." + c); String[] q = c.split("\\."); return tr("causa.eco", Portador.titulo(Integer.parseInt(q[1])), Portador.titulo(Integer.parseInt(q[2]))); }
    private static MutableComponent cosas(int clase, int grado) { MutableComponent r = Component.empty(); List<Cosa> l = Causas.TODAS.get(clase).pide(); for (int i = 0; i < l.size(); i++) { if (i > 0) r.append(tr("o")); r.append(Causas.cuanto(l.get(i), grado) + " ").append(Mundo.cosa(l.get(i).id(), 1).getHoverName()); } return r; }
    private static RuedaDeGestos.Gesto g(String k, ItemStack s, boolean puede, Runnable r) { return new RuedaDeGestos.Gesto(T + "r." + k, s, 0, () -> puede, r); }

    private static void abre(CompoundTag t) {
        if (Minecraft.getInstance().screen != null) return; int ser = t.getInt("ser"), yo = t.getInt("yo"), otro = t.getInt("otro"), gr = t.getInt("grado"); if (!Causas.TODAS.containsKey(yo) || !Causas.TODAS.containsKey(otro)) return; boolean oyo = t.getBoolean("oyo"), da = t.getBoolean("da"), mitad = t.getBoolean("mitad"); List<RuedaDeGestos.Gesto> l = new ArrayList<>(); Cosa c = Causas.TODAS.get(yo).pide().get(t.getInt("con"));
        l.add(g(da ? "da" : "da.falta", Mundo.cosa(c.id(), Math.min(64, Causas.cuanto(c, gr))), da, () -> VistaGrimorios.pide("a.da", ser))); l.add(g(t.getBoolean("aqui") ? "oye.aqui" : "oye", new ItemStack(Items.BELL), !t.getBoolean("aqui"), () -> VistaGrimorios.pide("a.oye", ser))); l.add(g(!oyo ? "reparte.oye" : mitad ? "reparte" : "reparte.falta", new ItemStack(Items.PAPER, 2), oyo && mitad, () -> VistaGrimorios.pide("a.reparte", ser)));
        if (gr >= Causas.CRISIS) l.add(g("lado", new ItemStack(Items.WRITABLE_BOOK), true, () -> VistaGrimorios.pide("a.lado", ser))); l.add(g("luego", new ItemStack(Items.CLOCK), true, () -> { }));
        List<Component> dice = new ArrayList<>(); dice.add(Portador.titulo(yo).copy().withStyle(ChatFormatting.GOLD)); dice.add(causa(t.getString("causa"))); dice.add(tr("quiere." + yo)); dice.add(tr("pide", cosas(yo, gr)).withStyle(ChatFormatting.YELLOW)); if (oyo) dice.add(tr("pide.otro", Portador.titulo(otro), cosas(otro, gr)).withStyle(ChatFormatting.GRAY)); RuedaDeGestos.conversa(T + "rueda", VistaGrimorios.segundo(yo), l, ser, dice);
    }
    /** Para «Ahora». Quien todavia no se conoce no se nombra. */
    public static Cuaderno.Renglon ahora() {
        if (son.contains("a")) { int a = son.getInt("a"), b = son.getInt("b"), d = son.getInt("dias"); return Cuaderno.renglon(T + "ahora." + son.getInt("grado")).dice(tr("ahora.quien", quien(a), quien(b))).dice(son.getBoolean("vino") ? causa(son.getString("causa")) : tr("ahora.espera")).dice(tr(d == 1 ? "ahora.dia" : "ahora.dias", d)); }
        int h = son.contains("huella") ? son.getInt("huella") : -1; return h < 0 ? null : Cuaderno.renglon(T + "huella", quien(h)).dice(tr("huella." + h)).dice(tr(son.getInt("queda") == 1 ? "ahora.dia" : "ahora.dias", son.getInt("queda")));
    }
    private static Component quien(int c) { return VistaGrimorios.visto.getCompound("c").contains("" + c) ? Portador.titulo(c) : tr("alguien"); }
    static void sale() { son = new CompoundTag(); }
}
