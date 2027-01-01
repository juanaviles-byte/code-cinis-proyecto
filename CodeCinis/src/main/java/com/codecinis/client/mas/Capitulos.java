package com.codecinis.client.mas;

import static com.codecinis.client.mas.Cuaderno.*;

import com.codecinis.client.*;
import com.codecinis.client.interfaz.ParaNexo;
import com.codecinis.core.duelo.Naipes;
import com.codecinis.core.partes.Partes;
import com.codecinis.hilo.Hilo;
import com.codecinis.mas.*;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;

/** Los capitulos del Cuaderno. Cada uno solo arma sus renglones; lo que el servidor conto llega por el Hilo. */
final class Capitulos {
    private static CompoundTag clases = new CompoundTag(), partes = new CompoundTag(), cartas = new CompoundTag(), arcano = new CompoundTag(), viajes = new CompoundTag();
    private static int nivel = 1, rival, elegido; private static final int[] ve = new int[6]; private static final List<String> RIVALES = new ArrayList<>(Naipes.MAZOS.keySet());
    private static final List<String[]> NUEVO = Naipes.lee("novedades.txt", 3), NUEVO_SUYO = Naipes.lee("autor/novedades.txt", 3), ARCANOS = Naipes.lee("arcanos.txt", 5), MATERIAS = Naipes.lee("materia.txt", 5), CHOQUES = Naipes.lee("choques.txt", 4), CUERPOS = Naipes.lee("autor/cuerpos.txt", 6), BASES = Naipes.lee("bases.txt", 3);
    private Capitulos() { }
    static CompoundTag cartasDe() { return cartas.getCompound("hay"); }
    static void olvida() { clases = new CompoundTag(); partes = new CompoundTag(); cartas = new CompoundTag(); arcano = new CompoundTag(); viajes = new CompoundTag(); PaginaCaminos.olvida(); PaginaMascara.olvida(); com.codecinis.client.logros.PaginaLogros.olvida(); }
    private static void pide(String que, String hace, Object... con) { CompoundTag t = new CompoundTag(); t.putString("hace", hace); for (int i = 0; i < con.length; i += 2) if (con[i + 1] instanceof Integer n) t.putInt((String) con[i], n); else t.putString((String) con[i], (String) con[i + 1]); Hilo.pide(que, t); }
    private static ItemStack cosa(String id) { return new ItemStack(BuiltInRegistries.ITEM.get(new ResourceLocation(id))); }
    private static int mia() { return clases.contains("mia") ? clases.getInt("mia") : viajes.contains("clase") ? viajes.getInt("clase") : -1; }

    static void suma() {
        Hilo.escucha("clases", t -> clases = t); Hilo.escucha("partes", t -> partes = t); Hilo.escucha("cartas", t -> cartas = t); Hilo.escucha("arcano", t -> arcano = t); Hilo.escucha("viajes", t -> viajes = t);
        PaginaAhora.suma(); PaginaCaminos.suma(); PaginaTraje.suma(); PaginaMascara.suma();
        Cuaderno.suma("novedades", () -> true, () -> java.util.stream.Stream.concat(NUEVO.stream().filter(p -> com.codecinis.core.Edicion.nota(p[0])).filter(p -> !p[0].equals("hongos") || com.codecinis.client.story.ClientStory.archetype() == 41), com.codecinis.client.story.ClientStory.archetype() == 42 ? NUEVO_SUYO.stream() : java.util.stream.Stream.empty()).map(p -> tal(p[1]).dice(Component.literal(p[2]))).toList(), null);
        Cuaderno.suma("clases", () -> clases.getBoolean("hay"), Capitulos::clases, () -> Hilo.pide("clases"));
        Cuaderno.suma("cuerpos", () -> true, Capitulos::cuerpos, () -> Hilo.pide("partes"));
        Cuaderno.suma("criaturas", com.codecinis.client.soberano.ConectaSoberano::mia, Capitulos::criaturas, null);
        Oficios.suma(); Hongos.suma(); Gente.suma();
        Cuaderno.suma("cartas", () -> true, Capitulos::cartas, () -> Hilo.pide("cartas"));
        Cuaderno.suma("mazo", () -> true, Capitulos::mazo, () -> Hilo.pide("cartas"));
        Cuaderno.suma("arcano", () -> true, Capitulos::arcano, () -> Hilo.pide("arcano"));
        Cuaderno.suma("viajes", () -> true, Capitulos::viajes, () -> Hilo.pide("viajes"));
        Cuaderno.suma("mapa", () -> true, Capitulos::mapa, () -> Hilo.pide("viajes"));
        PaginaLugares.suma(); com.codecinis.client.logros.PaginaLogros.suma();
        com.codecinis.client.memoria.VistaMemoria.capitulos(); com.codecinis.client.libros.PaginaLibros.capitulos(); com.codecinis.client.grimorios.VistaGrimorios.capitulos(); com.codecinis.client.vacio.VistaVacio.capitulos(); com.codecinis.client.pulso.VistaPulso.capitulos();
        Cuaderno.suma("materia", () -> true, Capitulos::materia, null);
        ParaNexo.SUMAN.add(Capitulos::paraNexo);
    }

    /** El arcano de hoy, si todavia no sale. */ static Renglon ahora() { return arcano.isEmpty() || arcano.contains("n") || arcano.getIntArray("vistos").length == 0 ? null : renglon("codecinis.arcano.saca").dice("codecinis.arcano.saca.dice").dice("codecinis.arcano.lejos"); }

    // ------------------------------------------------------------------ elegir clase

    private static Component titulo(int n) { com.codecinis.viva.Lista l = com.codecinis.viva.Lista.de(n); return l != null ? Component.literal(l.titulo) : Component.translatable(n == 43 ? "codecinis.clases.ingeniero" : n == 41 ? "codecinis.clases.cerrada1" : n == 44 ? "codecinis.clases.cerrada3" : "codecinis.clases.cerrada2"); }
    private static List<Renglon> clases() {
        List<Renglon> l = new ArrayList<>(); boolean libre = clases.getBoolean("libre"); int mia = clases.getInt("mia"), r = clases.getInt("rango");
        for (int n : clases.getIntArray("son")) { String[] v = Viajes.DE.get(n); Renglon q = new Renglon(n != 0 && n == clases.getInt("solo") || n == mia && com.codecinis.viva.Lista.de(n) == null && n != 43 ? Component.translatable("codecinis.clases.suya") : titulo(n)).puede(libre).color(n == mia ? EMBER : INK).valor(n == mia ? "◆" : ""); String base = v == null ? "" : BASES.stream().filter(b -> b[0].equals(v[1])).map(b -> b[1]).findFirst().orElse(""); if (v != null) q.dice("codecinis.clases.viaja", base); if (Partes.trabaja(n) != null) q.dice("codecinis.clases.cuerpos"); q.dice("codecinis.clases.dice"); if (n == mia) q.dice("codecinis.clases.esta"); else q.haz("codecinis.clases.ser", () -> { Hilo.pide("clases", "n", n); Minecraft.getInstance().setScreen(null); }); l.add(q); }
        l.add(renglon("codecinis.clases.rango").valor(Component.translatable("codecinis.clases.rango." + r)).puede(libre && mia >= 0).dice("codecinis.clases.rango.dice").lado(p -> Hilo.pide("clases", "rango", Math.max(0, Math.min(4, r + p)))));
        l.add(renglon("codecinis.clases.cartas").valor(com.codecinis.metal.client.VistaCartas.TODAS.size() + "/" + com.codecinis.metal.core.Especie.todas().size()).puede(libre && mia >= 0).dice("codecinis.clases.cartas.dice").haz("codecinis.clases.cartas", () -> { CompoundTag t = new CompoundTag(); t.putBoolean("cartas", true); Hilo.pide("clases", t); }));
        l.add(renglon(libre ? "codecinis.clases.apaga" : "codecinis.clases.prende").dice("codecinis.clases.apaga.dice").haz("codecinis.cuaderno.cambia", () -> { CompoundTag t = new CompoundTag(); t.putBoolean("libre", !libre); Hilo.pide("clases", t); }));
        return l;
    }

    // ------------------------------------------------------------------ cuerpos por partes

    /** Las del libro y las que lleva encima, juntas. */ private static CompoundTag tengo() { CompoundTag h = partes.getCompound("hay").copy(), e = partes.getCompound("lleva"); for (String k : e.getAllKeys()) h.putInt(k, h.getInt(k) + e.getInt(k)); return h; }
    /** La lista de lo que hay, con cuantas y donde estan. */
    private static void lista(List<Renglon> l) {
        CompoundTag h = partes.getCompound("hay"), e = partes.getCompound("lleva"), t = tengo(); l.add(renglon("codecinis.partes.tienes").titulo()); if (!partes.contains("lleva")) { l.add(renglon("codecinis.partes.espera").color(FADED)); return; } if (t.isEmpty()) { l.add(renglon("codecinis.partes.nada").color(FADED).dice("codecinis.partes.nada.dice")); return; }
        if (!e.isEmpty()) l.add(renglon("codecinis.partes.guarda.todas").dice("codecinis.partes.guarda.dice").haz("codecinis.partes.guarda", () -> pide("partes", "guarda", "id", "")));
        for (Partes.Parte p : Partes.todas()) { String id = p.id(); int a = h.getInt(id), b = e.getInt(id); if (a + b == 0) continue; Renglon q = tal(p.nombre()).valor("" + (a + b)).icono(com.codecinis.mas.ParteItem.hace(id, 1)).dice(Component.literal(p.aporta())).dice("codecinis.partes.puntos", p.puntos()).dice("codecinis.partes.donde", a, b); if (a > 0) q.haz("codecinis.partes.saca", () -> pide("partes", "saca", "id", id)); if (b > 0) { if (a > 0) q.otra("codecinis.partes.guarda", () -> pide("partes", "guarda", "id", id)); else q.haz("codecinis.partes.guarda", () -> pide("partes", "guarda", "id", id)); } l.add(q); }
    }
    private static List<Renglon> cuerpos() { List<Renglon> l = arma(); lista(l); return l; }
    private static List<String> opciones(int lugar) {
        List<String> l = new ArrayList<>(); l.add(""); CompoundTag h = tengo(); for (Partes.Parte p : Partes.todas()) if (Partes.calza(p.id(), lugar) && h.getInt(p.id()) > 0) l.add(p.id()); if (partes.getInt("hecho") == Partes.Hecho.METAL.ordinal()) for (Partes.Parte p : Partes.todas()) if (Partes.calza(p.id(), lugar) && Partes.METAL.contains(p.criatura()) && !l.contains(p.id())) l.add(p.id()); return l;
    }
    private static final String[] LUGAR = {"torso", "cabeza", "brazo_d", "brazo_i", "patas", "espalda"};
    /** Lo cosido con latidos aguanta distinto que lo de una clase. */ private static float aguante(String[] r) { return partes.getBoolean("vraal") || partes.getCompound("viva").getBoolean("vraal") ? com.codecinis.pulso.Pulso.vida(r) : Partes.vida(r); }
    private static List<Renglon> arma() {
        List<Renglon> l = new ArrayList<>(); int hn = partes.contains("hecho") ? partes.getInt("hecho") : -1; Partes.Hecho h = hn < 0 ? Partes.Hecho.CARNE : Partes.Hecho.values()[hn]; boolean viva = partes.contains("viva"); String[] r = Partes.separa(viva ? partes.getCompound("viva").getString("receta") : partes.getString("receta")); CompoundTag hay = tengo(); String bloque = viva ? partes.getCompound("viva").getString("bloque") : partes.getString("bloque");
        Dibujo todo = (g, x, y, w, a, t) -> cuerpo(g, x, y, w, a, t, r, h, bloque);
        for (int i = 0; i < 6; i++) { final int lugar = i; List<String> o = opciones(i); int ya = Math.max(0, o.indexOf(r[i])); Partes.Parte p = Partes.de(r[i]); Renglon q = renglon("codecinis.partes." + LUGAR[i]).valor(p == null ? Component.literal("—") : Component.literal(p.nombre().substring(p.nombre().indexOf(' ') + 1))).dibujo(todo); if (p != null) q.dice(Component.literal(p.aporta())).dice("codecinis.partes.puntos", p.puntos()); else q.dice("codecinis.partes.vacio");
            if (!viva) { q.lado(s -> { List<String> op = opciones(lugar); int n = Math.floorMod(Math.max(0, op.indexOf(r[lugar])) + s, op.size()); // las de metal que faltan se saltan: se forjan aparte
                for (int k = 0; k < op.size() && !op.get(n).isEmpty() && hay.getInt(op.get(n)) == 0; k++) n = Math.floorMod(n + s, op.size()); pide("partes", "pone", "lugar", lugar, "id", op.get(n)); }); if (h == Partes.Hecho.METAL && hn >= 0) { List<String> f = Partes.METAL.stream().map(c -> c + "_" + Partes.lugar(lugar)).filter(id -> Partes.de(id) != null && hay.getInt(id) == 0).toList(); if (!f.isEmpty()) { q.otra("codecinis.partes.forja", () -> pide("partes", "forja", "id", f.get(0))); q.dice("codecinis.partes.forja.dice", Partes.de(f.get(0)).nombre(), 2 + Partes.de(f.get(0)).puntos()); } } } l.add(q); }
        int pt = Partes.puntos(r); l.add(renglon("codecinis.partes.tope").valor(pt + "/" + Partes.TOPE).color(pt > Partes.TOPE ? 0xA82818 : INK).dibujo(todo).dice("codecinis.partes.tope.dice").dice("codecinis.partes.numeros", (int) aguante(r), String.format(Locale.ROOT, "%.1f", Partes.dano(r)), Partes.corazones(r)));
        if (hn < 0) { l.add(renglon("codecinis.partes.levanta").puede(false).dibujo(todo).dice("codecinis.partes.clase")); return l; }
        if (h == Partes.Hecho.BLOQUE && !viva) l.add(renglon("codecinis.partes.copia").dibujo(todo).dice("codecinis.partes.copia.dice").haz("codecinis.partes.copia", () -> pide("partes", "copia")));
        if (!viva) { String falta = Partes.falta(r); Renglon q = renglon("codecinis.partes.levanta").dibujo(todo).puede(falta == null).haz("codecinis.partes.levanta", () -> { pide("partes", "levanta"); Minecraft.getInstance().setScreen(null); }); q.dice(falta == null ? "codecinis.partes.levanta.dice" : "codecinis.partes.no." + falta, Partes.corazones(r)); l.add(q); }
        else { l.add(renglon("codecinis.partes.vida").valor((int) partes.getFloat("vida") + "/" + (int) aguante(r)).dibujo(todo).dice("codecinis.partes.vida.dice")); boolean q = partes.getBoolean("quieto"), pe = partes.getBoolean("pelea"); l.add(renglon("codecinis.partes.orden").valor(Component.translatable(q ? "codecinis.partes.queda.nombre" : "codecinis.partes.sigue.nombre")).dibujo(todo).haz("codecinis.cuaderno.cambia", () -> pide("partes", q ? "sigue" : "queda")).dice("codecinis.partes.orden.dice")); l.add(renglon("codecinis.partes.animo").valor(Component.translatable(pe ? "codecinis.partes.pelea.nombre" : "codecinis.partes.nopelea.nombre")).dibujo(todo).haz("codecinis.cuaderno.cambia", () -> pide("partes", "pelea"))); l.add(renglon("codecinis.partes.suelta.nombre").dibujo(todo).dice("codecinis.partes.suelta.dice").haz("codecinis.partes.suelta.nombre", () -> pide("partes", "suelta"))); }
        return l;
    }
    /** El cuerpo tal como va, girando despacio sobre la hoja. */
    static void cuerpo(GuiGraphics g, int x, int y, int w, int a, float t, String[] r, Partes.Hecho h, String bloque) {
        g.fill(x, y, x + w, y + a, 0x30402818); g.flush(); PoseStack s = g.pose(); s.pushPose(); s.translate(x + w / 2F, y + a - 6, 120); float k = a / 2.5F; s.scale(k, -k, k); s.mulPose(Axis.XP.rotationDegrees(8)); s.mulPose(Axis.YP.rotationDegrees(180 + 28 + t * 1.2F)); Lighting.setupForEntityInInventory(); MultiBufferSource.BufferSource b = Minecraft.getInstance().renderBuffers().bufferSource(); Quimera.Pose p = new Quimera.Pose(); p.edad = t; Quimera.dibuja(s, b, r, h, bloque, p, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY); b.endBatch(); s.popPose(); Lighting.setupFor3DItems();
    }
    static void rueda() {
        boolean q = partes.getBoolean("quieto"), pe = partes.getBoolean("pelea"); List<RuedaDeGestos.Gesto> l = new ArrayList<>();
        l.add(new RuedaDeGestos.Gesto(q ? "codecinis.rueda.sigue" : "codecinis.rueda.queda", new ItemStack(q ? Items.LEAD : Items.OAK_FENCE), 0, () -> true, () -> pide("partes", q ? "sigue" : "queda"))); l.add(new RuedaDeGestos.Gesto(pe ? "codecinis.rueda.nopelea" : "codecinis.rueda.pelea", new ItemStack(pe ? Items.SHIELD : Items.IRON_SWORD), 0, () -> true, () -> pide("partes", "pelea"))); l.add(new RuedaDeGestos.Gesto("codecinis.rueda.ver", new ItemStack(Items.BOOK), 0, () -> true, () -> BookScreen.capitulo("cuerpos", ""))); l.add(new RuedaDeGestos.Gesto("codecinis.rueda.suelta", new ItemStack(Items.SHEARS), 0, () -> true, () -> pide("partes", "suelta"))); RuedaDeGestos.abre("codecinis.rueda.cuerpo", 0xC8A070, l);
    }
    private static List<Renglon> criaturas() { List<Renglon> l = new ArrayList<>(); for (String[] c : CUERPOS) { int n = 0; for (com.codecinis.core.cuerpos.Cuerpo q : com.codecinis.core.cuerpos.Cuerpo.values()) if (q.id().equals(c[0])) n = com.codecinis.client.cuerpos.VistaCuerpos.confianza(q); String[] r = Partes.entera(c[0]); l.add(tal(c[1]).valor("●".repeat(n) + "○".repeat(Math.max(0, 3 - n))).dibujo((g, x, y, w, a, t) -> cuerpo(g, x, y, w, a, t, r, Partes.Hecho.BLOQUE, "")).dice("codecinis.criaturas.r2", c[2]).dice("codecinis.criaturas.l2", c[3]).dice("codecinis.criaturas.duele", c[4])); } return l; }

    // ------------------------------------------------------------------ cartas, mazo y arcano

    private static Naipes.Mazo delJugador() { return Naipes.MAZOS.getOrDefault(cartas.getString("propio"), Naipes.MAZOS.get("raiz")); }
    private static List<Renglon> cartas() {
        List<Renglon> l = new ArrayList<>(); CompoundTag h = cartas.getCompound("hay"); ListTag saco = cartas.getList("saco", Tag.TAG_STRING); int van = 0, son = 0; for (Naipes.Naipe n : Naipes.TODAS.values()) if (n.mundo()) { son++; if (h.contains(n.id())) van++; } l.add(renglon("codecinis.cartas.cuantas", van, son).titulo());
        for (Naipes.Naipe n : Naipes.TODAS.values()) if (n.mundo()) { int k = h.getInt(n.id()), puestas = 0; for (Tag t : saco) if (t.getAsString().equals(n.id())) puestas++; Renglon q = tal(k > 0 ? n.nombre() : "· · ·").valor(k > 1 ? "×" + k : puestas > 0 ? "◆" : "").puede(k > 0).icono(k > 0 ? PantallaDuelo.icono(n) : ItemStack.EMPTY); if (k > 0) { q.dice("codecinis.cartas.numeros", n.cuesta(), n.golpe(), n.aguante()); if (!n.tinta().isEmpty()) { Naipes.Tinta t = Naipes.TINTAS.get(n.tinta()); q.dice(Component.literal(t.nombre() + ": " + reglas("~" + n.tinta()))); } if (puestas > 0) q.dice("codecinis.cartas.puestas", puestas).otra("codecinis.cartas.saca", () -> pide("cartas", "saca", "id", n.id())); q.haz("codecinis.cartas.mete", () -> pide("cartas", "mete", "id", n.id())); } else q.dice("codecinis.cartas.falta"); l.add(q); }
        return l;
    }
    /** El mazo de la clase, con las atrapadas en lugar de sus ultimas criaturas. */
    private static List<String> baraja() { return Cartas.conSuelo(Cartas.con(delJugador().cartas(), cartas.getList("saco", Tag.TAG_STRING).stream().map(Tag::getAsString).toList()), cartas.getString("suelo")); }
    /** Lo que hace en el duelo de invocadores. */
    private static String reglas(String id) { String[] d = com.codecinis.core.duelo.Contienda.DICE.get(id); return d == null ? "" : d[1] + (id.startsWith("~") || id.startsWith("@") || d[2].isEmpty() ? "" : " Al rival: " + d[2]); }
    private static List<Renglon> mazo() {
        List<Renglon> l = new ArrayList<>(); Naipes.Mazo m = delJugador(); String dorso = cartas.getString("dorso").isEmpty() ? m.id() : cartas.getString("dorso"), contra = RIVALES.get(Math.floorMod(rival, RIVALES.size())); int g = cartas.getInt("ganados"), p = cartas.getInt("perdidos"); ItemStack i = new ItemStack(Registro.MAZO.get()); boolean lleva = Minecraft.getInstance().player != null && (Minecraft.getInstance().player.getInventory().countItem(Registro.MAZO.get()) > 0 || cartas.getBoolean("puesto"));
        l.add(renglon("codecinis.mazo.duelo").icono(i).dice("codecinis.mazo.duelo.dice").dice("codecinis.mazo.cuenta", g, p).haz("codecinis.mazo.juega", () -> com.codecinis.client.duelo.PantallaContienda.contraElLibro(baraja(), contra, nivel)));
        l.add(renglon("codecinis.mazo.contra").valor(Naipes.MAZOS.get(contra).nombre()).dice("codecinis.mazo.contra.dice").lado(s -> rival += s)); l.add(renglon("codecinis.mazo.nivel").valor(Component.translatable("codecinis.mazo.nivel." + nivel)).lado(s -> nivel = Math.floorMod(nivel + s, 3)));
        l.add(renglon("codecinis.mazo.persona").dice("codecinis.mazo.persona.dice")); Renglon como = renglon("codecinis.mazo.como"); for (int k = 1; k < 4; k++) como.dice("codecinis.mazo.como." + k); l.add(como); Renglon pega = renglon("codecinis.mazo.pega"); for (int k = 4; k < 7; k++) pega.dice("codecinis.mazo.como." + k); l.add(pega);
        List<String> su = new ArrayList<>(List.of("")); for (Tag x : cartas.getList("suelos", Tag.TAG_STRING)) su.add(x.getAsString()); String ele = cartas.getString("suelo"); l.add(renglon("codecinis.mazo.suelo").valor(ele.isEmpty() ? Component.translatable("codecinis.mazo.suelo.suyo") : Component.literal(Naipes.TODAS.get(ele).nombre())).dice("codecinis.mazo.suelo.dice").dice("codecinis.mazo.suelo.van", su.size() - 1).lado(s -> pide("cartas", "suelo", "id", su.get(Math.floorMod(Math.max(0, su.indexOf(ele)) + s, su.size())))));
        l.add(com.codecinis.client.canciller.Dorso.en(dorso, renglon("codecinis.mazo.dorso").valor(Naipes.MAZOS.get(dorso).nombre()).dice("codecinis.mazo.dorso.dice").lado(s -> { List<String> d = new ArrayList<>(List.of(m.id())); for (int k = 0; k < Math.min(RIVALES.size(), g / 2); k++) if (!d.contains(RIVALES.get(k))) d.add(RIVALES.get(k)); pide("cartas", "dorso", "id", d.get(Math.floorMod(Math.max(0, d.indexOf(dorso)) + s, d.size()))); })));
        l.add(renglon("codecinis.mazo.cartas").titulo()); Map<String, Integer> n = new LinkedHashMap<>(); for (String c : baraja()) n.merge(c, 1, Integer::sum); n.forEach((c, k) -> { Naipes.Naipe q = Naipes.TODAS.get(c.split(":")[0]); if (q == null) return; Renglon r = tal(q.nombre()).valor(k > 1 ? "×" + k : "").icono(PantallaDuelo.icono(q)); if (q.tipo() == Naipes.Tipo.CRIATURA) r.dice("codecinis.cartas.numeros", q.cuesta(), q.golpe(), q.aguante()); else r.dice("codecinis.cartas.cuesta", q.cuesta()); for (String x : c.contains(":") ? c.substring(c.indexOf(':') + 1).split("\\+") : new String[0]) if (Naipes.TINTAS.containsKey(x)) r.dice(Component.literal(Naipes.TINTAS.get(x).nombre() + ": " + reglas("~" + x))); String e = reglas(q.tipo() == Naipes.Tipo.SUELO ? "@" + q.id() : q.id()); if (!e.isEmpty()) r.dice(Component.literal(e)); l.add(r); }); return l;
    }
    private static List<Renglon> arcano() {
        List<Renglon> l = new ArrayList<>(); int n = arcano.contains("n") ? arcano.getInt("n") : -1; boolean d = arcano.getBoolean("derecho"), altar = mueble().equals("arcano"); Set<Integer> v = new HashSet<>(); for (int x : arcano.getIntArray("vistos")) v.add(x);
        if (n >= 0) { String[] a = ARCANOS.get(n); int m = arcano.getInt("falta") / 1200; l.add(tal(a[2]).color(EMBER).valor(Component.translatable(d ? "codecinis.arcano.al.derecho" : "codecinis.arcano.al.reves")).dibujo((g, x, y, w, h, t) -> naipe(g, x, y, w, h, t, a, d)).dice(Component.literal("+ " + a[3] + (d ? "" : " (½)"))).dice(Component.literal("− " + a[4] + (d ? " (½)" : ""))).dice("codecinis.arcano.falta", m)); }
        else l.add(renglon("codecinis.arcano.saca").puede(altar).dice(altar ? "codecinis.arcano.saca.dice" : "codecinis.arcano.lejos").dibujo((g, x, y, w, h, t) -> naipe(g, x, y, w, h, t, null, true)).haz("codecinis.arcano.saca", () -> { CompoundTag t = new CompoundTag(); t.putBoolean("saca", true); Hilo.pide("arcano", t); }));
        l.add(renglon("codecinis.arcano.vistos", v.size(), ARCANOS.size()).titulo()); for (String[] a : ARCANOS) { boolean ya = v.contains(Integer.parseInt(a[0])); Renglon r = tal(ya ? a[2] : "· · ·").puede(ya); if (ya) r.dibujo((g, x, y, w, h, t) -> naipe(g, x, y, w, h, t, a, true)).dice(Component.literal("+ " + a[3])).dice(Component.literal("− " + a[4])); else r.dice("codecinis.arcano.nuevo"); l.add(r); } return l;
    }
    /** La carta del arcano, en pixeles: el dibujo sale de su numero y es siempre el mismo. */
    private static void naipe(GuiGraphics g, int x, int y, int w, int h, float t, String[] a, boolean derecho) { g.drawManaged(() -> naipeDeUna(g, x, y, w, h, t, a, derecho)); }
    private static void naipeDeUna(GuiGraphics g, int x, int y, int w, int h, float t, String[] a, boolean derecho) {
        int cw = h * 5 / 8, cx = x + w / 2 - cw / 2, p = Math.max(1, cw / 16); g.fill(cx - 2, y - 1, cx + cw + 2, y + h + 1, 0xFF2A1C14); g.fill(cx, y + 1, cx + cw, y + h - 1, 0xFF3A2A48); Random r = new Random(a == null ? 99 : Integer.parseInt(a[0]) * 7919L + 3); int[] c = {0xFFFFB040, 0xFFE8D8B0, 0xFFB5480F, 0xFF8AA0C8}; int c1 = c[r.nextInt(4)], c2 = c[r.nextInt(4)]; int n = h / p / 2 - 2;
        for (int j = 0; j < n * 2; j++) for (int i = 0; i < 7; i++) { boolean si = r.nextInt(100) < 58 - i * 7 - Math.abs(j - n) * 34 / Math.max(1, n); if (!si) continue; int yy = derecho ? y + 2 * p + j * p : y + h - 3 * p - j * p, col = r.nextInt(4) == 0 ? c2 : c1; if (a == null && (i + j + (int) (t / 6)) % 5 == 0) col = 0xFFFFF0C0; g.fill(cx + cw / 2 + i * p, yy, cx + cw / 2 + i * p + p, yy + p, col); g.fill(cx + cw / 2 - i * p - p, yy, cx + cw / 2 - i * p, yy + p, col); }
    }

    // ------------------------------------------------------------------ viajes, mapa y materia

    private static List<Renglon> viajes() {
        List<Renglon> l = new ArrayList<>(); ListTag son = viajes.getList("son", Tag.TAG_COMPOUND); int c = viajes.contains("clase") ? viajes.getInt("clase") : -1; String[] v = Viajes.DE.get(c); int caben = viajes.getInt("caben"); if (v == null) { l.add(renglon("codecinis.viajes.sinclase").dice("codecinis.viajes.sinclase")); return l; }
        l.add(renglon("codecinis.viajes.deja").valor(son.size() + "/" + caben).puede(son.size() < caben).dice(Component.literal(v[2] + ". " + v[3] + ".")).dice("codecinis.viajes.deja.dice").haz("codecinis.viajes.deja", () -> pide("viajes", "marca", "nombre", ""))); for (Tag x : son) l.add(marca((CompoundTag) x, son)); for (String[] b : BASES) if (b[0].equals(v[1])) l.add(tal(b[1]).color(FADED).dice(Component.literal(b[2])).dice("codecinis.viajes.regla")); return l;
    }
    private static Renglon marca(CompoundTag m, ListTag son) {
        Minecraft mc = Minecraft.getInstance(); boolean aqui = mc.level != null && m.getString("mundo").equals(mc.level.dimension().location().toString()); int dx = m.getInt("x") - mc.player.getBlockX(), dz = m.getInt("z") - mc.player.getBlockZ(), d = (int) Math.sqrt((double) dx * dx + (double) dz * dz), n = m.getInt("n"); String e = m.getString("estado"); return tal(m.getString("nombre")).valor(aqui ? d + " m" : "…").puede(e.equals("lista")).dibujo((g, x, y, w, a, t) -> { int lado = Math.min(w, a); Mapa.dibuja(g, x + (w - lado) / 2, y + 2, lado - 4, viajes.getInt("base"), son, n, t); }).dice(e.equals("lista") ? "codecinis.viajes.cuesta" : "codecinis.viajes." + e, 20).haz("codecinis.viajes.viaja", () -> { pide("viajes", "viaja", "n", n); Minecraft.getInstance().setScreen(null); }).otra("codecinis.viajes.olvida", () -> pide("viajes", "olvida", "n", n));
    }
    private static List<Renglon> mapa() { List<Renglon> l = new ArrayList<>(); ListTag son = viajes.getList("son", Tag.TAG_COMPOUND); int c = viajes.contains("clase") ? viajes.getInt("clase") : -1; String[] v = Viajes.DE.get(c); Minecraft m = Minecraft.getInstance(); l.add(renglon("codecinis.mapa.aqui").valor(m.player.getBlockX() + ", " + m.player.getBlockZ()).dibujo((g, x, y, w, a, t) -> { int lado = Math.min(w, a); Mapa.dibuja(g, x + (w - lado) / 2, y + 2, lado - 4, viajes.getInt("base"), son, -1, t); }).dice(v == null ? Component.translatable("codecinis.mapa.dice") : Component.literal(v[4] + "."))); for (Tag x : son) l.add(marca((CompoundTag) x, son)); return l; }
    private static List<Renglon> materia() { List<Renglon> l = new ArrayList<>(); Map<String, String> no = new HashMap<>(); for (String[] q : MATERIAS) no.put(q[0], q[1]); int i = 0; for (String[] q : MATERIAS) { ItemStack s = i < Registro.MATERIA.size() ? new ItemStack(Registro.MATERIA.get(i).get()) : ItemStack.EMPTY; i++; l.add(tal(q[1]).valor(q[2]).icono(s).dice(Component.literal(q[3] + ". " + q[4] + "."))); } l.add(renglon("codecinis.materia.choques").titulo()); for (String[] c : CHOQUES) l.add(tal(nom(no, c[0]) + " + " + nom(no, c[1])).dice(Component.literal(nom(no, c[2]) + ". " + c[3] + "."))); return l; }
    private static String nom(Map<String, String> n, String s) { return n.getOrDefault(s, Character.toUpperCase(s.charAt(0)) + s.substring(1)); }

    // ------------------------------------------------------------------ para la app

    private static void paraNexo(Map<String, Object> m) {
        StringBuilder s = new StringBuilder(); CompoundTag h = cartas.getCompound("hay"); for (String k : h.getAllKeys()) s.append(s.length() == 0 ? "" : ";").append(k.replace("m_", "")).append('|').append(h.getInt(k)); m.put("cartas", s.toString()); s = new StringBuilder(); h = tengo(); for (String k : h.getAllKeys()) s.append(s.length() == 0 ? "" : ";").append(k).append('|').append(h.getInt(k)); m.put("partes", s.toString());
        m.put("arcano", arcano.contains("n") && arcano.getInt("n") >= 0 ? arcano.getInt("n") + "|" + (arcano.getBoolean("derecho") ? "derecho" : "reves") + "|24000" : ""); String d = cartas.getString("dorso").isEmpty() ? delJugador().id() : cartas.getString("dorso"); m.put("mazo", d + "|" + cartas.getInt("ganados") + "|" + cartas.getInt("perdidos"));
        if (partes.contains("viva")) { String[] r = Partes.separa(partes.getCompound("viva").getString("receta")); Partes.Parte t = Partes.de(r[0]); s = new StringBuilder(t == null ? "" : t.nombre().substring(t.nombre().indexOf(' ') + 1)).append('|').append((int) partes.getFloat("vida")).append('|').append((int) aguante(r)); for (int i : new int[] {1, 0, 2, 3, 4, 5}) s.append('|').append(r[i].isEmpty() ? "-" : r[i].substring(0, r[i].lastIndexOf('_'))); s.append('|').append(Partes.Hecho.values()[partes.getCompound("viva").getInt("hecho")].name().toLowerCase(Locale.ROOT)); m.put("levantado", s.toString()); m.put("tope", Partes.puntos(r) + "|" + Partes.TOPE); } else { m.put("levantado", ""); m.put("tope", ""); }
        ItemStack mano = Minecraft.getInstance().player.getMainHandItem(); int tr = Herreria.lee(mano); m.put("trato", tr < 0 ? "" : com.codecinis.core.herreria.Mineral.clave(tr / 100) + "|" + com.codecinis.core.herreria.Trato.CLAVE[tr % 100]); m.put("brebaje", Oficios.paraNexo()); s = new StringBuilder(); Minecraft mc = Minecraft.getInstance(); String dim = mc.level == null ? "" : mc.level.dimension().location().toString(); for (Tag x : viajes.getList("son", Tag.TAG_COMPOUND)) { CompoundTag q = (CompoundTag) x; int dx = q.getInt("x") - mc.player.getBlockX(), dz = q.getInt("z") - mc.player.getBlockZ(); String w = q.getString("mundo"); s.append(s.length() == 0 ? "" : ";").append(q.getInt("n")).append('|').append(ParaNexo.limpio(q.getString("nombre"))).append('|').append(q.getInt("x")).append('|').append(q.getInt("z")).append('|').append(w.endsWith("overworld") ? 0 : w.endsWith("nether") ? 1 : w.endsWith("end") ? 2 : 3).append("|20|").append(w.equals(dim) ? (int) Math.sqrt((double) dx * dx + (double) dz * dz) / 16 * 16 : -1).append('|').append(q.getString("estado")); }
        m.put("marcas", s.toString()); m.put("viaje", ConectaMas.haciendo()); m.put("novedades", NUEVO.size()); PaginaTraje.paraNexo(m); Mapa.paraNexo(m);
    }
}
