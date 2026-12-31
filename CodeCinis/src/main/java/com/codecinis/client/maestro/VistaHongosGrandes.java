package com.codecinis.client.maestro;

import static com.codecinis.client.mas.Cuaderno.renglon;

import com.codecinis.client.cuerpos.Grano;
import com.codecinis.client.mas.Cuaderno.Renglon;
import com.codecinis.core.micelio.Ramas;
import com.codecinis.hilo.Hilo;
import com.codecinis.maestro.*;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * Lo que se ve de los hongos grandes: los renglones para levantar uno y para elegir el tamano de un companero, la huella en el suelo
 * antes de empezar, y cuanto mas grande se dibuja cada companero. Aqui no se decide nada: todo lo revisa {@link HongosGrandes}.
 */
public final class VistaHongosGrandes {
    private static CompoundTag son = new CompoundTag(); private static int tam, cual, queda, lado; private static long pedido = -999; private static int[] huella; private static boolean cabe;
    /** Por companero: cuanto se dibuja ahora, hacia cuanto va y cuando se miro el techo. */ private static final Map<Esbirro, float[]> PORTE = new WeakHashMap<>();
    private VistaHongosGrandes() { }
    static void conecta() { Hilo.escucha("grandes", VistaHongosGrandes::llega); MinecraftForge.EVENT_BUS.register(VistaHongosGrandes.class); }
    private static void llega(CompoundTag t) { if (t.getString("que").equals("huella")) { huella = new int[] {t.getInt("x0"), t.getInt("z0"), t.getInt("x1"), t.getInt("z1"), t.getInt("y")}; cabe = t.getBoolean("cabe"); lado = t.getInt("lado"); queda = 260; } else son = t; }
    private static void pide(String hace, Object... con) { CompoundTag t = new CompoundTag(); t.putString("hace", hace); for (int i = 0; i < con.length; i += 2) t.putInt((String) con[i], (Integer) con[i + 1]); Hilo.pide("grandes", t); }
    /** Lo ultimo que conto el servidor. Para las pruebas. */ public static CompoundTag son() { return son; }

    // ------------------------------------------------------------------ los renglones del Cuaderno

    /** En «La red»: elegir cual, ver la huella y, con un segundo boton, levantarlo. Mientras crece, cuanto lleva y como detenerlo. */
    public static void levantar(List<Renglon> l) {
        Minecraft mc = Minecraft.getInstance(); if (mc.level == null || !VistaMaestro.es()) return; long t = mc.level.getGameTime(); if (Math.abs(t - pedido) > 40) { pedido = t; pide("ve"); } l.add(renglon("codecinis.grandes.titulo").titulo());
        if (son.getBoolean("activa")) { int de = son.getInt("de"), van = son.getInt("van"); l.add(renglon("codecinis.grandes.crece").valor(de > 0 ? van + "/" + de : "").barra((g, x, y, w, h, k) -> { g.fill(x, y + 2, x + w, y + 7, 0xFF2A2018); if (de > 0) g.fill(x + 1, y + 3, x + 1 + (w - 2) * van / de, y + 6, 0xFFC9A227); }).dice("codecinis.grandes.t." + Mth.clamp(son.getInt("tam"), 0, 3)).dice(son.getBoolean("espera") ? "codecinis.grandes.crece.espera" : "codecinis.grandes.crece.dice").haz("codecinis.grandes.detener", () -> pide("cancela"))); return; }
        tam = Math.floorMod(tam, 4); String[] m = HongosGrandes.MOLDE[tam]; cual = Math.floorMod(cual, m.length); String no = son.getString("no" + tam); boolean puede = no.isEmpty(), vista = son.contains("vtam") && son.getInt("vtam") == tam && son.getString("vmolde").equals(m[cual]); int c = HongosGrandes.CUESTA[tam];
        l.add(renglon("codecinis.grandes.cual").valor(Component.translatable("codecinis.grandes.t." + tam)).dice("codecinis.grandes.t." + tam + ".dice").dice("codecinis.grandes.cuesta", c, c, son.getInt("cosas")).dice(puede ? "codecinis.grandes.desde." + tam : "codecinis.grandes.no." + no).lado(s -> { tam = Math.floorMod(tam + s, 4); cual = 0; }));
        if (m.length > 1) l.add(renglon("codecinis.grandes.molde").valor(Component.translatable("codecinis.grandes.m." + m[cual])).dice("codecinis.grandes.molde.dice").lado(s -> cual = Math.floorMod(cual + s, m.length)));
        int a = tam, b = cual; l.add(renglon("codecinis.grandes.aqui").puede(puede).dice("codecinis.grandes.aqui.dice").dice(son.getBoolean("hoy") ? "codecinis.grandes.no.manana" : vista ? "codecinis.grandes.aqui.lista" : "codecinis.grandes.aqui.falta").haz("codecinis.grandes.mira", () -> { pide("mira", "tam", a, "molde", b); mc.setScreen(null); }).otra("codecinis.grandes.levanta", () -> { pide("levanta"); mc.setScreen(null); }));
    }
    /** En «Tus hongos», bajo cada Joven: normal, grande o enorme. */
    public static void tamano(List<Renglon> l, CompoundTag q) {
        if (q.getInt("etapa") < Ramas.JOVEN || !q.contains("id") || q.getBoolean("caido")) return; int n = Mth.clamp(q.getInt("porte"), 0, 2), id = q.getInt("id");
        l.add(renglon("codecinis.grandes.tamano").valor(Component.translatable("codecinis.grandes.tamano." + n)).dice("codecinis.grandes.tamano.dice").lado(s -> pide("tamano", "id", id, "n", Math.floorMod(n + s, 3))));
    }

    // ------------------------------------------------------------------ la huella

    /** Pixeles sobre el suelo: el borde entero y puntos adentro. Verde si cabe, rojo si no; el lado de la puerta, mas claro. */
    @SubscribeEvent public static void pasa(TickEvent.ClientTickEvent e) {
        Minecraft m = Minecraft.getInstance(); if (e.phase != TickEvent.Phase.END || huella == null || m.level == null || m.isPaused()) return; if (--queda <= 0) { huella = null; return; } if (queda % 3 != 0) return; ClientLevel l = m.level; int c = cabe ? 0x7CE070 : 0xE8503C, claro = cabe ? 0xD8F8B8 : 0xF8B8A0;
        for (int x = huella[0]; x <= huella[2]; x++) for (int z = huella[1]; z <= huella[3]; z++) {
            boolean borde = x == huella[0] || x == huella[2] || z == huella[1] || z == huella[3]; if (!borde && (Math.floorMod(x + z + queda / 3, 4) != 0 || Math.floorMod(x - z, 2) != 0)) continue; boolean puerta = lado == 0 ? z == huella[3] : lado == 1 ? x == huella[0] : lado == 2 ? z == huella[1] : x == huella[2];
            Grano.suelta(l, x + .5, piso(l, x, z, huella[4] + 3) + .06, z + .5, 0, borde ? .012 : .004, 0, borde && puerta ? 0xFFF0A0 : borde ? c : claro, borde ? .10F : .06F, 0, borde ? 9 : 7, borde);
        }
    }
    private static double piso(ClientLevel l, int x, int z, int desde) { BlockPos.MutableBlockPos b = new BlockPos.MutableBlockPos(x, desde, z); for (int i = 0; i < 10; i++) { var f = l.getBlockState(b).getCollisionShape(l, b); if (!f.isEmpty()) return b.getY() + f.max(net.minecraft.core.Direction.Axis.Y); b.move(0, -1, 0); } return desde - 3; }

    // ------------------------------------------------------------------ companeros mas grandes

    /** Cuanto mas grande se dibuja. Bajo techo, del tamano que cabe, y nunca menos que el cuerpo que choca. Cambia de a poco. */
    static float porte(Esbirro e) {
        int n = Mth.clamp(e.porte(), 0, 2); if (n == 0) { PORTE.remove(e); return 1; } float alto = Ramas.ALTO[Mth.clamp(e.etapa(), 0, Ramas.ADULTO)], k = HongosGrandes.CRECE[n]; float[] v = PORTE.computeIfAbsent(e, x -> new float[] {1, k, -99});
        if (Math.abs(e.tickCount - v[2]) >= 5) {
            v[2] = e.tickCount; float cuerpo = HongosGrandes.cuerpo(e.etapa(), n).height, libre = alto * k; BlockPos.MutableBlockPos b = new BlockPos.MutableBlockPos();
            for (int y = Mth.floor(e.getY() + cuerpo + .01); y <= Mth.floor(e.getY() + alto * k); y++) if (!e.level().getBlockState(b.set(e.getX(), y, e.getZ())).getCollisionShape(e.level(), b).isEmpty()) { libre = (float) (y - e.getY()); break; }
            v[1] = Mth.clamp(libre / alto, cuerpo / alto, k);
        }
        v[0] += (v[1] - v[0]) * .12F; return v[0];
    }
    @SubscribeEvent public static void sale(ClientPlayerNetworkEvent.LoggingOut e) { son = new CompoundTag(); huella = null; PORTE.clear(); }
}
