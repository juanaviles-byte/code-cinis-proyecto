package com.codecinis.camino;

import com.codecinis.CodeCinis;
import com.codecinis.core.*;
import com.codecinis.core.camino.*;
import com.codecinis.core.viva.*;
import com.codecinis.hilo.Hilo;
import com.google.gson.*;
import com.google.gson.reflect.TypeToken;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.*;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

/**
 * El camino a la primera clase. El libro mira cómo juega quien todavía no tiene ninguna, le ofrece tres caminos y lleva la cuenta
 * del que toma. Lo que pasa en el mundo lo avisa {@link Sucesos}; el gesto se hace en un Pedestal y lo lleva {@link Gesto}.
 */
public final class Caminos {
    public static final String QUE = "caminos";
    /** Quien sigue un rastro suma el doble en lo que ese camino mira. */
    private static final int RASTRO = 2;
    private static final Gson G = new GsonBuilder().registerTypeAdapter(Habito.class, (JsonDeserializer<Habito>) (j, t, c) -> Habito.valueOf(j.getAsString().toUpperCase(Locale.ROOT))).create();
    private static final class Suma { String hecho; List<String> cuando = List.of(); int puntos = 1; }
    private static final class Voz { Map<String, String> indole = Map.of(); List<String> contra = List.of(); }
    /** Los que se ofrecen, por número. Las clases que no se nombran no están aquí. */
    private static final Map<Integer, Camino> TODOS = new TreeMap<>();
    private static final Map<Habito, List<Suma>> HABITOS = new EnumMap<>(Habito.class);
    private static Voz voz = new Voz();

    static {
        try {
            JsonObject guia = lee("caminos_guia.json", JsonObject.class);
            for (String id : guia.keySet()) { Camino c = lee("caminos/" + id + ".json", Camino.class); TODOS.put(c.clase, c); }
            Map<String, List<Suma>> h = G.fromJson(texto("caminos_habitos.json"), new TypeToken<Map<String, List<Suma>>>() { }.getType());
            h.forEach((k, v) -> HABITOS.put(Habito.valueOf(k), v));
            voz = lee("caminos_voz.json", Voz.class);
            Callados.lee(lee("caminos_paginas.json", JsonObject.class), G);
        } catch (RuntimeException e) {
            org.slf4j.LoggerFactory.getLogger("Code Cinis").error("Code Cinis: los caminos no se pudieron leer", e);
        }
    }

    /** Lo de un jugador mientras juega. Se guarda con él. */
    static final class Suyo {
        Habitos habitos = new Habitos();
        final Map<Integer, Integer> noHasta = new HashMap<>();
        int[] ofrece = {};
        int rastro = -1, dia = -1, primero = -1;
        @Nullable Recorrido va;
        @Nullable Trabajo gesto;
        @Nullable BlockPos taller;
        /** Donde hizo el gesto: hay caminos que piden pelear cerca. */
        long sello;
        /** Lo de los que no se ofrecen. */
        Hallazgos hallazgos = new Hallazgos();
        int clase = -2, mascara, peleo = -1; int[] notas = {}; String primero1 = ""; long[] esporas = {}; final List<String> rotos = new ArrayList<>();
        boolean sucio;
    }
    private static final Map<UUID, Suyo> DE = new HashMap<>();

    private Caminos() { }

    private static Reader texto(String n) {
        InputStream en = Caminos.class.getResourceAsStream("/data/codecinis/" + n);
        if (en == null) throw new JsonParseException("falta " + n);
        return new InputStreamReader(en, StandardCharsets.UTF_8);
    }
    private static <T> T lee(String n, Class<T> c) { try (Reader r = texto(n)) { return G.fromJson(r, c); } catch (IOException e) { throw new JsonParseException(n, e); } }

    public static void conecta() {
        MinecraftForge.EVENT_BUS.register(Sucesos.class);
        Hilo.atiende(QUE, (p, t) -> {
            Suyo s = de(p);
            switch (t.getString("hace")) {
                case "toma" -> toma(p, s, t.getInt("n"));
                case "no" -> { s.noHasta.put(t.getInt("n"), dia(p) + Oferta.OLVIDA_EL_NO); s.ofrece = Arrays.stream(s.ofrece).filter(n -> n != t.getInt("n")).toArray(); s.sucio = true; }
                case "rastro" -> { int n = t.getInt("n"); s.rastro = TODOS.containsKey(n) && s.rastro != n ? n : -1; s.sucio = true; }
                case "sigue" -> Callados.sigue(p, s, t.getInt("n"));
                case "deja" -> { if (s.va != null) { di(p, "deja"); if (Callados.es(s.va.camino.clase)) Callados.deja(p, s.va.camino); s.va = null; s.gesto = null; s.taller = null; s.sucio = true; } }
                default -> { }
            }
            guarda(p, s); cuenta(p);
        });
    }

    // ------------------------------------------------------------------ guardar

    static int clase(Player p) { return p.getCapability(PlayerDataEvents.DATA).map(CodeCinisPlayerData::archetype).orElse(-1); }
    static int dia(ServerPlayer p) { return com.codecinis.memoria.Memoria.dia(p.server); }
    static Suyo de(ServerPlayer p) {
        return DE.computeIfAbsent(p.getUUID(), u -> {
            Suyo s = new Suyo(); CompoundTag t = Hilo.lee(p, QUE);
            if (t.contains("h")) s.habitos = Habitos.lee(t.getByteArray("h"));
            CompoundTag no = t.getCompound("no"); for (String k : no.getAllKeys()) s.noHasta.put(Integer.parseInt(k), no.getInt(k));
            s.ofrece = t.getIntArray("ofrece"); s.rastro = t.contains("rastro") ? t.getInt("rastro") : -1; s.dia = t.contains("dia") ? t.getInt("dia") : -1; s.primero = t.contains("primero") ? t.getInt("primero") : -1; s.sello = t.getLong("sello");
            if (t.contains("va")) s.va = Recorrido.lee(t.getIntArray("va"), Caminos::busca);
            s.hallazgos = Hallazgos.lee(t.getIntArray("c"), Callados.TODOS::get); s.clase = t.contains("cl") ? t.getInt("cl") : -2; s.mascara = t.getInt("m"); s.peleo = t.contains("p") ? t.getInt("p") : -1; s.notas = t.getIntArray("n"); s.primero1 = t.getString("n1"); s.esporas = t.getLongArray("e"); for (String x : t.getString("r").split(" ")) if (!x.isEmpty()) s.rotos.add(x);
            return s;
        });
    }
    static void guarda(ServerPlayer p, Suyo s) {
        if (!s.sucio) return; s.sucio = false;
        CompoundTag t = Hilo.lee(p, QUE), no = new CompoundTag(); t.putByteArray("h", s.habitos.guarda()); int hoy = dia(p); s.noHasta.forEach((k, v) -> { if (v > hoy) no.putInt(String.valueOf(k), v); }); t.put("no", no);
        t.putIntArray("ofrece", s.ofrece); t.putInt("rastro", s.rastro); t.putInt("dia", s.dia); t.putInt("primero", s.primero); t.putLong("sello", s.sello);
        if (s.va == null) t.remove("va"); else t.putIntArray("va", s.va.guarda());
        t.putIntArray("c", s.hallazgos.guarda()); t.putInt("cl", s.clase); t.putInt("m", s.mascara); t.putInt("p", s.peleo); t.putIntArray("n", s.notas); t.putString("n1", s.primero1); t.putLongArray("e", s.esporas); t.putString("r", String.join(" ", s.rotos));
        Hilo.guarda(p, QUE, t);
    }
    static void cierra() { DE.clear(); Callados.cierra(); }
    static void olvida(ServerPlayer p) { Callados.olvida(p); Suyo s = DE.remove(p.getUUID()); if (s != null) { s.sucio = true; guarda(p, s); } }

    // ------------------------------------------------------------------ lo que pasa

    /** Si hay que mirar a ese jugador: no tiene clase todavía. */
    /** También se mira a quien ya tiene clase, mientras su carga espera algo. */
    static boolean atento(@Nullable Object o) { return mira(o) || o instanceof ServerPlayer p && !(p instanceof net.minecraftforge.common.util.FakePlayer) && !p.isSpectator() && (com.codecinis.carga.Cargas.espera(p) || Callados.espera(p)); }
    static boolean mira(@Nullable Object o) { return o instanceof ServerPlayer p && !(p instanceof net.minecraftforge.common.util.FakePlayer) && !p.isSpectator() && clase(p) < 0; }

    /** @param cuales con quién o qué fue; si se pide que sean distintos, se prueba cada uno hasta que uno sirva */
    static void pasa(ServerPlayer p, String hecho, Set<String> marcas, String... cuales) {
        com.codecinis.carga.Cargas.pasa(p, hecho, marcas, cuales); Suyo s = de(p); Callados.pasa(p, s, hecho, marcas, cuales); if (!mira(p) && !anda(p, s)) { guarda(p, s); return; }
        Camino r = TODOS.get(s.rastro);
        if (mira(p)) HABITOS.forEach((h, l) -> { for (Suma u : l) if (u.hecho.equals(hecho) && marcas.containsAll(u.cuando)) { s.habitos.suma(h, u.puntos * (r != null && r.habitos.contains(h) ? RASTRO : 1)); s.sucio = true; } });
        if (s.va == null) return;
        avanza(p, s, hecho, marcas, cuales);
    }
    /** Lo mismo, para lo que solo le importa a un camino que no se ofrece: no suma hábitos ni carga. */
    static void calla(ServerPlayer p, String hecho, Set<String> marcas, String... cuales) { Suyo s = de(p); Callados.pasa(p, s, hecho, marcas, cuales); if (s.va != null && Callados.es(s.va.camino.clase)) avanza(p, s, hecho, marcas, cuales); guarda(p, s); }

    private static void avanza(ServerPlayer p, Suyo s, String hecho, Set<String> marcas, String... cuales) {
        Recorrido.Pasa q = Recorrido.Pasa.NADA; Camino c = s.va.camino; int van = s.va.otraVeces();
        if (cuales.length == 0) q = s.va.pasa(hecho, marcas, null, dia(p));
        for (String x : cuales) { int antes = s.va.veces(); q = s.va.pasa(hecho, marcas, x, dia(p)); if (q != Recorrido.Pasa.NADA && (q != Recorrido.Pasa.SUMA || s.va.veces() > antes)) break; }
        switch (q) {
            case SUMA -> { Condicion d = s.va.paso() == Recorrido.Paso.VIVENCIA ? c.vivencia : c.primerActo; di(p, "va", s.va.veces(), d.veces); suena(p, SoundEvents.AMETHYST_BLOCK_CHIME, .5F, .9F + .1F * Math.min(8, s.va.veces())); }
            case VIVENCIA_LISTA -> { di(p, "vivencia"); suena(p, SoundEvents.AMETHYST_BLOCK_RESONATE, 1, 1); }
            case CUMPLE, OTRA -> { if (Callados.es(c.clase)) Callados.entrega(p, s, c, q == Recorrido.Pasa.OTRA); else entrega(p, s, c); return; }
            default -> { if (s.va.otraVeces() == van) return; }
        }
        s.sucio = true; guarda(p, s); cuenta(p);
    }

    static boolean pideElemento(ServerPlayer p) { Suyo s = de(p); return s.va != null && s.va.paso() == Recorrido.Paso.PRIMER_ACTO && "elemento".equals(s.va.camino.primerActo.distinto); }
    static Camino busca(int n) { Camino c = TODOS.get(n); return c == null ? Callados.TODOS.get(n) : c; }
    /** Si lleva un camino que cuenta ahora. Con clase, solo vale uno de los que se encuentran. */
    static boolean anda(ServerPlayer p, Suyo s) { return s.va != null && (clase(p) < 0 || Callados.es(s.va.camino.clase)); }

    /** Una vez por segundo. */
    static void segundo(ServerPlayer p) {
        Suyo s = de(p); int hoy = dia(p);
        if (s.primero < 0) { s.primero = s.dia = hoy; s.sucio = true; guarda(p, s); }
        if (hoy != s.dia) {
            // Dormir o adelantar la hora cuenta un amanecer, no veinte.
            s.dia = hoy; s.habitos.amanece(); s.sucio = true;
            if (s.va == null && s.ofrece.length == 0) ofrece(p, s, hoy);
            guarda(p, s); cuenta(p);
        }
    }

    private static int[] ejes(ServerPlayer p) { CodeCinisColecciones.Entry e = CodeCinisColecciones.get(p.server).of(p.getUUID()); int[] a = new int[Axis.values().length]; for (Axis x : Axis.values()) a[x.ordinal()] = e.axis(x); return a; }

    /** Los que el libro puede ofrecer hoy: los de las clases en juego. */
    private static List<Camino> enJuego() { return TODOS.values().stream().filter(c -> Activas.es(c.clase) && Edicion.ofrece(c.clase)).toList(); }

    private static void ofrece(ServerPlayer p, Suyo s, int hoy) {
        List<Camino> l = new ArrayList<>(Oferta.elige(enJuego(), s.habitos, ejes(p), s.noHasta, -1, hoy - s.primero + 1, p.getUUID().getLeastSignificantBits() ^ hoy * 31L));
        // El rastro que sigues sale en cuanto se te parece la mitad de lo que pide.
        Camino r = TODOS.get(s.rastro);
        if (r != null && Activas.es(r.clase) && !l.contains(r) && s.noHasta.getOrDefault(r.clase, 0) <= hoy && r.puntaje(s.habitos, ejes(p)) * 2 >= r.pide()) { l.add(0, r); if (l.size() > 3) l.remove(2); }
        if (l.isEmpty()) return;
        // Siempre son tres para elegir: si faltan, entran los que mas se le parecen.
        enJuego().stream().filter(c -> c.seOfrece() && !l.contains(c) && s.noHasta.getOrDefault(c.clase, 0) <= hoy).sorted(Comparator.<Camino>comparingInt(c -> -c.puntaje(s.habitos, ejes(p))).thenComparingInt(c -> c.clase)).limit(3 - l.size()).toList().forEach(l::add);
        s.ofrece = l.stream().mapToInt(c -> c.clase).toArray(); s.sucio = true;
        p.displayClientMessage(Component.translatable("codecinis.caminos.ofrece").withStyle(net.minecraft.ChatFormatting.GOLD), false);
        suena(p, SoundEvents.BOOK_PAGE_TURN, 1, .7F); suena(p, SoundEvents.AMETHYST_BLOCK_CHIME, 1, 1.2F);
    }

    private static void toma(ServerPlayer p, Suyo s, int n) {
        Camino c = TODOS.get(n);
        if (c == null || clase(p) >= 0 || s.va != null || Arrays.stream(s.ofrece).noneMatch(x -> x == n)) return;
        s.va = new Recorrido(c); s.ofrece = new int[0]; s.gesto = null; s.taller = null; s.sucio = true;
        di(p, "toma"); suena(p, SoundEvents.BOOK_PAGE_TURN, 1, .8F);
    }

    /** El gesto salió completo. */
    static void gestoListo(ServerPlayer p, Suyo s) {
        if (s.va == null || s.va.gestoListo() == Recorrido.Pasa.NADA) return; if (Callados.es(s.va.camino.clase)) Callados.gesto(p, s);
        s.sello = s.taller == null ? 0 : s.taller.asLong(); s.gesto = null; s.taller = null; s.sucio = true;
        di(p, "gesto"); suena(p, SoundEvents.PLAYER_LEVELUP, .7F, 1.3F); guarda(p, s); cuenta(p);
    }

    private static void entrega(ServerPlayer p, Suyo s, Camino c) {
        s.va = null; s.rastro = -1; s.ofrece = new int[0]; s.sucio = true; guarda(p, s);
        if (!com.codecinis.soberano.ClaseDePrueba.primera(p, c.clase)) { org.slf4j.LoggerFactory.getLogger("Code Cinis").error("Code Cinis: no se pudo entregar la clase {}", c.clase); return; }
        p.displayClientMessage(Component.translatable("codecinis.caminos.cumple", Vista.nombre(c.clase)).withStyle(net.minecraft.ChatFormatting.GOLD), false);
        if (c.recibe != null) p.displayClientMessage(Component.literal("«" + c.recibe + "»").withStyle(net.minecraft.ChatFormatting.ITALIC), false);
        suena(p, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, .7F, 1); com.codecinis.manos.Manos.da(p); com.codecinis.memoria.Memoria.confirma(p, "camino_recorrido", null, String.valueOf(c.clase)); cuenta(p);
    }

    // ------------------------------------------------------------------ contarle a su juego

    public static void cuenta(ServerPlayer p) {
        CompoundTag t = new CompoundTag(); int clase = clase(p); t.putInt("clase", clase);
        Suyo s = de(p); Callados.cuenta(p, s, t); if (clase >= 0) { Avance.cuenta(p, clase, t); if (anda(p, s)) va(s, t); Hilo.a(p, QUE, t); return; }
        int[] e = ejes(p); t.putInt("dia", dia(p) - Math.max(0, s.primero) + 1); t.putIntArray("ofrece", s.ofrece); t.putInt("rastro", s.rastro);
        CompoundTag v = new CompoundTag(), dice = new CompoundTag(); TODOS.values().forEach(c -> v.putInt(String.valueOf(c.clase), Math.max(0, Math.min(100, 100 * c.puntaje(s.habitos, e) / c.pide())))); t.put("vale", v);
        for (int n : s.ofrece) if (TODOS.containsKey(n)) dice.putString(String.valueOf(n), TODOS.get(n).dice(s.habitos)); t.put("dice", dice);
        String k = com.codecinis.core.data.LinesDef.Nature.values()[Math.floorMod(CodeCinisColecciones.get(p.server).of(p.getUUID()).confianza().indole(), 8)].getSerializedName(); t.putString("voz", voz.indole.getOrDefault(k, voz.indole.getOrDefault("guia", "")));
        if (!voz.contra.isEmpty()) t.putString("contra", voz.contra.get(Math.floorMod(dia(p), voz.contra.size())));
        if (s.va != null) va(s, t);
        Hilo.a(p, QUE, t);
    }
    private static void va(Suyo s, CompoundTag t) {
            Camino c = s.va.camino; t.putInt("va", c.clase); t.putInt("paso", s.va.paso().ordinal()); t.putInt("veces", s.va.veces());
            Condicion d = s.va.paso() == Recorrido.Paso.VIVENCIA ? c.vivencia : c.primerActo; t.putInt("pide", d.veces); t.putInt("dias", d.dias);
            ListTag g = new ListTag(); for (Receta.Paso x : c.gesto.pasos) { CompoundTag y = new CompoundTag(); y.putString("g", x.gesto.name()); y.putString("dice", x.dice); y.putString("que", x.que == null ? "" : x.que); y.putInt("n", x.veces); if (x.hecho != null) y.putString("h", x.hecho.name()); g.add(y); } t.put("gesto", g); t.putInt("en", s.gesto == null ? -1 : s.gesto.paso());
    }
    static void di(ServerPlayer p, String c, Object... con) { p.displayClientMessage(Component.translatable("codecinis.caminos.di." + c, con), true); }
    static void suena(ServerPlayer p, SoundEvent s, float v, float t) { p.level().playSound(null, p.blockPosition(), s, SoundSource.PLAYERS, v, t); }

    static boolean es(ItemStack s, String que) {
        if (s.isEmpty()) return false;
        // Lo roto no es una cosa: es cualquiera que ya casi no aguante.
        if (que.equals("#codecinis:roto")) return s.isDamageableItem() && s.getDamageValue() * 10 >= s.getMaxDamage() * 9;
        if (que.equals("#codecinis:pieza_propia")) return s.hasTag() && s.getTag().contains("codecinis_manos") || com.codecinis.manos.Manos.es(s);
        return que.startsWith("#") ? s.is(TagKey.create(Registries.ITEM, new ResourceLocation(que.substring(1)))) : new ResourceLocation(que).equals(ForgeRegistries.ITEMS.getKey(s.getItem()));
    }
    static boolean es(BlockState s, @Nullable String que) {
        if (que == null || que.isEmpty()) return !s.isAir();
        return que.startsWith("#") ? s.is(TagKey.create(Registries.BLOCK, new ResourceLocation(que.substring(1)))) : new ResourceLocation(que).equals(ForgeRegistries.BLOCKS.getKey(s.getBlock()));
    }

    /** El nombre de una clase que se puede decir. */
    public static final class Vista {
        private Vista() { }
        public static Component nombre(int n) { com.codecinis.viva.Lista l = com.codecinis.viva.Lista.de(n); return n == 43 ? Component.translatable("codecinis.clases.ingeniero") : l != null && !com.codecinis.viva.Lista.cerrada(n) ? Component.literal(l.titulo) : Component.translatable("codecinis.caminos.cerrada"); }
    }
}
