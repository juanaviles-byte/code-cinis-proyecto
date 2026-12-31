package com.codecinis.client.canciller;

import static com.codecinis.client.mas.Cuaderno.*;

import com.codecinis.client.story.ClientStory;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;

/** El puente y la posta para quien no lleva la clase 3: lo que rige, lo que falta y lo resuelto. Solo desde que supo algo. */
final class PaginaPosta {
    private static final String T = "codecinis.canciller."; private static final int REMEDIOS = 3; private PaginaPosta() { }
    static boolean hay() { return ClientStory.archetype() != 3 && VistaCanciller.son.getBoolean("supo"); }
    private static Component tr(String k, Object... o) { return Component.translatable(T + k, o); }
    private static Component de(CompoundTag z, String k) { return Component.translatable(z.getString(k)); }

    static List<Renglon> hoja() {
        CompoundTag s = VistaCanciller.son, z = s.getCompound("puente"); List<Renglon> l = new ArrayList<>(); int g = s.getInt("grado"); String fase = z.getString("fase"); boolean viva = !z.isEmpty() && !fase.equals("cerrado") && z.getBoolean("supo");
        List<Renglon> rige = new ArrayList<>(), falta = new ArrayList<>(); for (Tag x : s.getList("acuerdos", Tag.TAG_COMPOUND)) if (PaginaCanciller.episodio((CompoundTag) x)) rige.add(PaginaCanciller.acuerdo((CompoundTag) x)); if (viva) falta(falta, s, z, fase);
        if (!rige.isEmpty()) { l.add(renglon(T + "p.rige").titulo()); l.addAll(rige); } if (!falta.isEmpty()) { l.add(renglon(T + "p.falta").titulo()); l.addAll(falta); } if (viva) PaginaCanciller.puente(l, z, fase.equals("espera") || fase.equals("camino") ? "h.va" : "h.quedo"); PaginaCanciller.resuelto(l, s, true);
        if (s.getBoolean("aqui")) { l.add(renglon(T + "h.aqui").titulo()); l.add(renglon(T + "h.respaldo").valor(tr("grado." + g)).alto(30).dibujo((q, x, y, w, h, t) -> PaginaCanciller.torres(q, x, y, w, g)).dice(T + "grado." + g + ".dice").dice(T + "p.respaldo.dice")); } return l;
    }
    /** Lo que puede hacer ahora mismo, y donde. */
    private static void falta(List<Renglon> l, CompoundTag s, CompoundTag z, String fase) {
        for (Tag x : s.getList("acuerdos", Tag.TAG_COMPOUND)) if (PaginaCanciller.episodio((CompoundTag) x) && ((CompoundTag) x).getString("estado").equals("incumplido")) l.add(renglon(T + "p.repara").color(EMBER).chico(new ItemStack(Items.BREAD)).dice(T + "p.repara.dice"));
        int sabe = z.getInt("sabe"); Component paso = tr(z.getBoolean("agua") ? "puente" : "paso"); boolean retira = z.getString("salida").equals("retira");
        switch (fase) {
            case "espera" -> { if ((sabe & 7) != 7) l.add(renglon(T + "p.pregunta").chico(new ItemStack(Items.WRITABLE_BOOK)).dice(T + "p.pregunta.dice")); if ((sabe & 24) != 24) l.add(renglon(T + "p.huellas").chico(new ItemStack(Items.LEATHER_BOOTS)).dice(tr("p.huellas.dice", de(z, "alpuente"), de(z, "alsendero")))); if (!z.getBoolean("reserva")) l.add(renglon(T + "p.reten").chico(new ItemStack(Items.BELL)).dice(tr("p.reten.dice", de(z, "alsendero")))); l.add(renglon(T + "p.decide").color(EMBER).chico(new ItemStack(Items.CHEST)).dice(T + "p.decide.dice")); }
            case "camino" -> { if (z.getBoolean("suma")) l.add(renglon(T + "p.suma").color(EMBER).chico(new ItemStack(Items.IRON_HELMET)).dice(T + "p.suma.dice")); else if (z.getBoolean("mano") && !retira && z.getString("promesa").equals("ninguna")) l.add(renglon(T + "p.camino").color(EMBER).chico(new ItemStack(Items.SHIELD)).dice(tr("h.camino." + z.getString("salida"), paso)).dice(T + "p.camino.dice")); }
            case "resuelto" -> { if (z.getString("entrega").equals("perdida")) { var p = Minecraft.getInstance().player; l.add(renglon(T + "p.bulto").valor(Component.literal((p == null ? 0 : Math.min(REMEDIOS, p.getInventory().countItem(Items.HONEY_BOTTLE))) + "/" + REMEDIOS)).color(EMBER).chico(new ItemStack(Items.HONEY_BOTTLE)).dice(tr("p.bulto.dice", de(z, "albulto")))); } else if (z.getBoolean("vuelve")) l.add(renglon(T + "p.vuelve").chico(new ItemStack(Items.CLOCK)).dice(T + "p.vuelve.dice")); }
            default -> { }
        }
    }
}
