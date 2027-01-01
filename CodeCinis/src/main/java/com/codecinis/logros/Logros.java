package com.codecinis.logros;

import com.codecinis.CodeCinis;
import com.codecinis.core.*;
import com.codecinis.hilo.Hilo;
import com.codecinis.memoria.Memoria;
import com.google.gson.*;
import com.mojang.logging.LogUtils;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import net.minecraft.advancements.Advancement;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.*;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameRules;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.event.entity.player.*;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.*;
import org.jetbrains.annotations.Nullable;

/**
 * Los logros. Casi todos se dan mirando lo que Minecraft y los otros sistemas ya guardan, cada tres segundos y solo los que faltan;
 * lo que nadie guardaba se cuenta aqui. La lista esta en {@code data/codecinis/logros.json}. No dan fuerza ni objetos.
 */
public final class Logros {
    public static final String QUE = "logros";
    /** {@code notas}: de a dos, cuando suena (en ticks) y cuantos semitonos. */
    public record Logro(String id, String cap, String icono, int nivel, String mide, String de, int n, int[] notas) { public boolean callado() { return cap.equals("otros"); } }
    public static final List<Logro> TODOS = new ArrayList<>(); public static final Map<String, Logro> POR = new HashMap<>(); public static final List<String> CAPS = new ArrayList<>(), ICONOS = new ArrayList<>();
    private static final Set<String> CONJUNTOS = new HashSet<>(); private static final int TOPE = 64, CADA = 5, TROZOS = 12; private static List<Advancement> ruinas; private static Object deQuien;
    static {
        try (Reader r = new InputStreamReader(Objects.requireNonNull(Logros.class.getResourceAsStream("/data/codecinis/logros.json")), StandardCharsets.UTF_8)) {
            JsonObject j = JsonParser.parseReader(r).getAsJsonObject(); j.getAsJsonArray("caps").forEach(x -> CAPS.add(x.getAsString())); j.getAsJsonArray("iconos").forEach(x -> ICONOS.add(x.getAsString()));
            for (JsonElement x : j.getAsJsonArray("logros")) { Logro l = new Gson().fromJson(x, Logro.class); if (com.codecinis.core.Edicion.hay() && (l.callado() || l.mide.equals("cuerpo") || l.mide.equals("clases") || l.mide.equals("rango") && !l.de.equals("" + com.codecinis.core.Edicion.clase()))) continue; TODOS.add(l); POR.put(l.id, l); if (l.mide.equals("set")) CONJUNTOS.add(l.de); }
        } catch (Exception e) { LogUtils.getLogger().error("Code Cinis: no se pudo leer la lista de logros; se juega sin ellos.", e); }
    }
    private Logros() { }

    // ------------------------------------------------------------------ lo de cada uno

    private static final class Suyo {
        final CompoundTag ya, n, s; boolean sucio, primera; long dolio = -9999, luz = -1, quieto; double x, z; int noche, trozo; final ArrayDeque<Long> caidos = new ArrayDeque<>(); final Map<Integer, Boolean> enteros = new HashMap<>(); boolean debia;
        Suyo(CompoundTag t) { primera = !t.contains("ya"); ya = t.getCompound("ya"); n = t.getCompound("n"); s = t.getCompound("s"); }
    }
    private static final Map<UUID, Suyo> DE = new HashMap<>();
    private static boolean vale(@Nullable Object o) { return o instanceof ServerPlayer p && !(p instanceof FakePlayer) && !p.isSpectator() && p.connection != null; }
    private static Suyo de(ServerPlayer p) { return DE.computeIfAbsent(p.getUUID(), u -> new Suyo(Hilo.lee(p, QUE))); }
    private static void guarda(ServerPlayer p, Suyo y) { if (!y.sucio) return; y.sucio = false; CompoundTag t = new CompoundTag(); t.put("ya", y.ya.copy()); t.put("n", y.n.copy()); t.put("s", y.s.copy()); Hilo.guarda(p, QUE, t); }

    /** Cuenta algo que nadie mas guarda. */
    public static void suma(ServerPlayer p, String que, int cuanto) { if (!vale(p)) return; Suyo y = de(p); y.n.putInt(que, (int) Math.min(Integer.MAX_VALUE, (long) y.n.getInt(que) + cuanto)); y.sucio = true; }
    /** Suma uno distinto a un conjunto: un conjuro, una mezcla, una especie. */
    public static void junta(ServerPlayer p, String que, String cual) {
        if (!vale(p) || !CONJUNTOS.contains(que)) return; Suyo y = de(p); ListTag l = y.s.getList(que, Tag.TAG_STRING); if (l.size() >= TOPE) return; String c = cual.startsWith("minecraft:") || cual.startsWith("codecinis:") ? cual.substring(10) : cual; for (Tag x : l) if (x.getAsString().equals(c)) return; l.add(StringTag.valueOf(c)); y.s.put(que, l); y.sucio = true;
    }
    /** Lo que la memoria del mundo confirma de alguien. */ public static void hecho(ServerPlayer p, String tipo) { for (Logro l : TODOS) if (l.mide.equals("hecho") && l.de.equals(tipo)) { suma(p, "h." + tipo, 1); return; } }

    // ------------------------------------------------------------------ medir

    /** Lo que se lee una sola vez por pasada. */
    private static final class Vista {
        final ServerPlayer p; final Suyo y; final Map<String, CompoundTag> hilo = new HashMap<>(); final int clase, rango; int logros;
        Vista(ServerPlayer p, Suyo y) { this.p = p; this.y = y; clase = p.getCapability(PlayerDataEvents.DATA).map(CodeCinisPlayerData::archetype).orElse(-1); rango = p.getCapability(PlayerDataEvents.DATA).map(CodeCinisPlayerData::tier).orElse(0); logros = y.ya.size(); }
        CompoundTag lee(String q) { return hilo.computeIfAbsent(q, k -> Hilo.lee(p, k)); }
        /** Cero si nunca fue esa clase; si no, su rango mas uno. */ int rango(int n) { int r = CodeCinisColecciones.get(p.server).of(p.getUUID()).rank(n); return Math.max(r, clase == n ? rango : -1) + 1; }
    }
    private static int stat(ServerPlayer p, String id) { ResourceLocation r = BuiltInRegistries.CUSTOM_STAT.get(new ResourceLocation(id)); return r == null ? 0 : p.getStats().getValue(Stats.CUSTOM.get(r)); }
    private static int hizo(ServerPlayer p, String id) { Item i = BuiltInRegistries.ITEM.get(new ResourceLocation(id)); return i != Items.AIR && (p.getStats().getValue(Stats.ITEM_CRAFTED.get(i)) > 0 || p.getStats().getValue(Stats.ITEM_USED.get(i)) > 0 || p.getInventory().countItem(i) > 0) ? 1 : 0; }
    private static boolean avance(ServerPlayer p, ResourceLocation id) { Advancement a = p.server.getAdvancements().getAdvancement(id); return a != null && p.getAdvancements().getOrStartProgress(a).isDone(); }
    private static int hilo(Vista v, String de) {
        boolean cuantos = de.endsWith("#"); String[] s = (cuantos ? de.substring(0, de.length() - 1) : de).split("\\.", 2); Tag t = v.lee(s[0]).get(s[1]); if (t == null) return 0;
        return !cuantos ? t instanceof NumericTag n ? n.getAsInt() : 0 : t instanceof CompoundTag c ? c.size() : t instanceof CollectionTag<?> c ? c.size() : 0;
    }
    private static int mide(Vista v, Logro l) {
        ServerPlayer p = v.p; String d = l.de;
        return switch (l.mide) {
            case "cta" -> v.y.n.getInt(d); case "hecho" -> v.y.n.getInt("h." + d); case "set" -> v.y.s.getList(d, Tag.TAG_STRING).size(); case "logros" -> v.logros;
            case "stat" -> stat(p, d); case "km" -> stat(p, d) / 100000; case "metros" -> stat(p, d) / 100; case "andar" -> (stat(p, "minecraft:walk_one_cm") + stat(p, "minecraft:sprint_one_cm")) / 100000;
            case "mata" -> p.getStats().getValue(Stats.ENTITY_KILLED.get(BuiltInRegistries.ENTITY_TYPE.get(new ResourceLocation(d))));
            case "hizo" -> { int n = 0; for (String s : d.split(",")) n += hizo(p, s); yield n; }
            case "avance" -> avance(p, new ResourceLocation(d)) ? 1 : 0;
            case "criterios" -> { Advancement a = p.server.getAdvancements().getAdvancement(new ResourceLocation(d)); int n = 0; if (a != null) for (String x : p.getAdvancements().getOrStartProgress(a).getCompletedCriteria()) n++; yield n; }
            case "hallazgos" -> { int n = 0; for (Advancement a : ruinas(p.server)) if (p.getAdvancements().getOrStartProgress(a).isDone()) n++; yield n; }
            case "mundo" -> { ListTag s = v.y.s.getList("mundos", Tag.TAG_STRING); String c = d.startsWith("minecraft:") ? d.substring(10) : d; int n = 0; for (Tag x : s) if (x.getAsString().equals(c)) n = 1; yield n; }
            case "hilo" -> hilo(v, d); case "bits" -> Integer.bitCount(hilo(v, d));
            case "encargos" -> { CompoundTag x = v.lee("pueblos").getCompound("vistos"); int n = 0; for (String k : x.getAllKeys()) n += x.getCompound(k).getInt("hechos"); yield n; }
            case "partes" -> { Set<String> s = new HashSet<>(v.lee("partes").getCompound("hay").getAllKeys()); s.addAll(com.codecinis.mas.ParteItem.lleva(p).keySet()); Set<String> e = new HashSet<>(); for (String x : s) { var q = com.codecinis.core.partes.Partes.de(x); if (q != null) e.add(q.criatura()); } yield e.size(); }
            case "cuerpo" -> com.codecinis.mas.Costura.tiene(p) ? 1 : 0; case "vacio" -> com.codecinis.vacio.Queda.etapa(p); case "pag" -> Memoria.paginas(p); case "dia" -> Memoria.dia(p.server);
            case "traje" -> { Map<String, Integer> m = new HashMap<>(); int n = 0; for (ItemStack k : p.getArmorSlots()) { ResourceLocation i = BuiltInRegistries.ITEM.getKey(k.getItem()); if (i.getNamespace().equals(CodeCinis.ID) && i.getPath().contains("_de_")) n = Math.max(n, m.merge(i.getPath().substring(i.getPath().indexOf("_de_")), 1, Integer::sum)); } yield n; }
            case "clase" -> v.clase >= 0 ? 1 : 0; case "yo" -> v.clase < 0 ? 0 : v.rango; case "rango" -> v.rango(Integer.parseInt(d)); case "clases" -> { int n = 0; for (int i = 0; i < 45; i++) if (v.rango(i) > 0) n++; yield n; }
            case "cerrada" -> { int n = 0; for (int i = 25; i < 45; i++) if (i != 43) n = Math.max(n, v.rango(i)); yield n; }
            case "guia" -> { CompoundTag g = v.lee(com.codecinis.mas.Guia.QUE).getCompound("ya"); int e = Integer.parseInt(d); yield com.codecinis.mas.Guia.TODAS.stream().filter(x -> e == 4 || x.etapa() == e).allMatch(x -> g.contains(x.id())) ? 1 : 0; }
            default -> 0;
        };
    }

    /** Las grandes ruinas. Se buscan una vez, y de nuevo si se recargan los datos. */
    private static List<Advancement> ruinas(net.minecraft.server.MinecraftServer s) {
        Object r = s.getAdvancements().getAdvancement(new ResourceLocation("minecraft:story/root")); if (ruinas != null && deQuien == r) return ruinas; deQuien = r; ruinas = new ArrayList<>();
        for (Advancement a : s.getAdvancements().getAllAdvancements()) if (a.getId().getNamespace().equals("dungeons_arise") && a.getId().getPath().startsWith("find_") && !a.getId().getPath().endsWith("_map")) ruinas.add(a); return ruinas;
    }

    // ------------------------------------------------------------------ dar

    /** Un doceavo de la lista cada cinco ticks: en tres segundos se miran todos y ningun tick carga con la pasada entera. La primera vez, completa. */
    private static void mira(ServerPlayer p) {
        Suyo y = de(p); long t = p.level().getGameTime(); if (!y.primera) y.trozo = (y.trozo + 1) % TROZOS; int trozo = y.primera ? -1 : y.trozo; if (trozo <= 0) vive(p, y, t); Vista v = new Vista(p, y); List<Logro> nuevos = new ArrayList<>();
        for (int i = Math.max(0, trozo); i < TODOS.size(); i += trozo < 0 ? 1 : TROZOS) { Logro l = TODOS.get(i); if (!y.ya.contains(l.id) && mide(v, l) >= l.n) { nuevos.add(l); y.ya.putInt(l.id, Memoria.dia(p.server)); y.sucio = true; v.logros++; } }
        // Quien ya jugaba no recibe veinte avisos juntos: se anotan callados y se dice una vez cuantos fueron.
        boolean callado = y.primera && nuevos.size() > 3; if (y.primera) { y.primera = false; y.sucio = true; } if (trozo <= 0 || !nuevos.isEmpty()) guarda(p, y); if (nuevos.isEmpty()) return;
        if (callado) { cuenta(p, List.of()); p.displayClientMessage(Component.translatable("codecinis.logros.ya", nuevos.size()), false); return; }
        cuenta(p, nuevos); for (Logro l : nuevos) if (l.nivel > 1 && !l.callado() && p.serverLevel().getGameRules().getBoolean(GameRules.RULE_ANNOUNCE_ADVANCEMENTS)) for (ServerPlayer o : p.server.getPlayerList().getPlayers()) if (o != p) o.sendSystemMessage(Component.translatable("codecinis.logros.otro", p.getDisplayName(), Component.translatable("codecinis.logro." + l.id)));
    }
    /** Al libro de ese jugador. Los callados que no tiene no viajan nunca. */
    private static void cuenta(ServerPlayer p, List<Logro> nuevos) {
        Suyo y = de(p); CompoundTag t = new CompoundTag(), va = new CompoundTag(); t.put("ya", y.ya.copy()); if (nuevos.isEmpty()) { Vista v = new Vista(p, y); for (Logro l : TODOS) if (!l.callado() && l.n > 1 && !y.ya.contains(l.id)) { int n = mide(v, l); if (n > 0) va.putInt(l.id, Math.min(n, l.n)); } t.put("va", va); }
        ListTag l = new ListTag(); for (Logro x : nuevos) l.add(StringTag.valueOf(x.id)); t.put("nuevo", l); Hilo.a(p, QUE, t);
    }

    // ------------------------------------------------------------------ lo que se cuenta aqui

    private static void vive(ServerPlayer p, Suyo y, long t) {
        junta(p, "mundos", p.level().dimension().location().toString()); long h = p.level().getDayTime() % 24000; boolean noche = h > 13000 && h < 23000;
        if (!noche) y.noche = 0; else if (y.noche >= 25) una(p, "turno");
        int m = com.codecinis.mas.Herreria.lee(p.getMainHandItem()); if (m >= 0) junta(p, "minerales", "" + m);
        p.getCapability(PlayerDataEvents.DATA).ifPresent(d -> { int k = d.debt(); if (k > 0) una(p, "debe"); if (k >= CodeCinisPlayerData.MAX_DEBT) una(p, "toco"); if (k >= 20) y.debia = true; if (k == 0) { if (y.debia) una(p, "pago"); if (y.n.getInt("toco") > 0) una(p, "tope"); y.debia = false; } });
        if (Math.abs(p.getX() - y.x) + Math.abs(p.getZ() - y.z) > .5) { y.x = p.getX(); y.z = p.getZ(); y.quieto = t; } else if (y.quieto > 0 && t - y.quieto >= 12000 && p.containerMenu == p.inventoryMenu) una(p, "quieto");
        if (p.getY() >= 319 && p.onGround()) una(p, "cima"); if (p.getY() <= -59 && p.onGround() && p.level().dimension() == net.minecraft.world.level.Level.OVERWORLD && p.level().getMaxLocalRawBrightness(p.blockPosition()) == 0) una(p, "fondo");
        java.time.LocalDateTime d = java.time.LocalDateTime.now(); if (d.getHour() == 3 || d.getHour() == 4) una(p, "madrugada"); if (d.getDayOfYear() == 1 && stat(p, "minecraft:play_time") > 1200) una(p, "anio");
        if (p.getItemBySlot(EquipmentSlot.HEAD).is(Items.CARVED_PUMPKIN)) for (net.minecraft.world.entity.monster.EnderMan q : p.level().getEntitiesOfClass(net.minecraft.world.entity.monster.EnderMan.class, p.getBoundingBox().inflate(24))) if (p.hasLineOfSight(q) && p.getLookAngle().dot(q.getEyePosition().subtract(p.getEyePosition()).normalize()) > .99) una(p, "calabaza");
    }
    private static void una(ServerPlayer p, String que) { if (de(p).n.getInt(que) == 0) suma(p, que, 1); }

    public static void conecta() { if (TODOS.isEmpty()) return; MinecraftForge.EVENT_BUS.register(Logros.class); Hilo.atiende(QUE, (p, t) -> cuenta(p, List.of())); com.codecinis.canciller.Posta.AL_TERMINAR.add((p, manera, entrega, paso) -> { if (Set.of("escolta", "releva", "retira").contains(manera)) junta(p, "puente", manera); }); }
    @SubscribeEvent public static void alPasar(TickEvent.PlayerTickEvent e) { if (e.phase == TickEvent.Phase.END && vale(e.player) && e.player.isAlive() && (e.player.tickCount + (e.player.getId() & 31)) % CADA == CADA - 1) mira((ServerPlayer) e.player); }
    @SubscribeEvent public static void alEntrar(PlayerEvent.PlayerLoggedInEvent e) { DE.remove(e.getEntity().getUUID()); if (vale(e.getEntity())) cuenta((ServerPlayer) e.getEntity(), List.of()); }
    @SubscribeEvent(priority = EventPriority.HIGH) public static void alSalir(PlayerEvent.PlayerLoggedOutEvent e) { if (e.getEntity() instanceof ServerPlayer p && DE.containsKey(p.getUUID())) { guarda(p, DE.get(p.getUUID())); DE.remove(p.getUUID()); } }
    @SubscribeEvent public static void alParar(ServerStoppedEvent e) { DE.clear(); }
    @SubscribeEvent(priority = EventPriority.LOWEST) public static void alRomper(BlockEvent.BreakEvent e) { if (!e.isCanceled() && vale(e.getPlayer()) && !e.getPlayer().isCreative()) suma((ServerPlayer) e.getPlayer(), "rompe", 1); }
    @SubscribeEvent(priority = EventPriority.LOWEST) public static void alPoner(BlockEvent.EntityPlaceEvent e) { if (!e.isCanceled() && vale(e.getEntity()) && !((Player) e.getEntity()).isCreative()) suma((ServerPlayer) e.getEntity(), "pone", 1); }
    @SubscribeEvent public static void alQuebrar(PlayerDestroyItemEvent e) { if (vale(e.getEntity()) && e.getOriginal().isDamageableItem()) suma((ServerPlayer) e.getEntity(), "quiebra", 1); }
    @SubscribeEvent(priority = EventPriority.LOWEST) public static void alParar(ShieldBlockEvent e) { if (!e.isCanceled() && vale(e.getEntity()) && e.getOriginalBlockedDamage() >= e.getEntity().getHealth() + e.getEntity().getAbsorptionAmount()) una((ServerPlayer) e.getEntity(), "escudo"); }
    @SubscribeEvent(priority = EventPriority.LOWEST) public static void alDoler(LivingDamageEvent e) {
        LivingEntity q = e.getEntity(); if (e.isCanceled() || q.level().isClientSide || e.getAmount() <= 0) return;
        if (vale(q)) { ServerPlayer p = (ServerPlayer) q; Suyo y = de(p); y.dolio = p.level().getGameTime(); float queda = p.getHealth() - e.getAmount(); if (queda > 0 && queda <= 1) una(p, "medio"); if (queda > 0 && e.getSource().is(net.minecraft.tags.DamageTypeTags.IS_LIGHTNING)) una(p, "rayo"); if (queda < 6 && gallina(e.getSource().getEntity())) una(p, "gallina"); }
        else if (q instanceof Enemy && vale(e.getSource().getEntity())) { Suyo y = de((ServerPlayer) e.getSource().getEntity()); if (y.enteros.size() > 32) y.enteros.clear(); y.enteros.put(q.getId(), !y.enteros.containsKey(q.getId()) && q.getHealth() >= q.getMaxHealth()); }
    }
    private static boolean gallina(@Nullable Entity q) { return q != null && (q.getType() == EntityType.CHICKEN || q.getVehicle() != null && q.getVehicle().getType() == EntityType.CHICKEN); }
    @SubscribeEvent(priority = EventPriority.LOWEST) public static void alMorir(LivingDeathEvent e) {
        if (e.isCanceled() || e.getEntity().level().isClientSide) return; if (vale(e.getEntity())) { if (((ServerPlayer) e.getEntity()).experienceLevel >= 30) una((ServerPlayer) e.getEntity(), "pena"); return; }
        LivingEntity q = e.getEntity(); if (!(q instanceof Enemy) || !vale(e.getSource().getEntity())) return; ServerPlayer p = (ServerPlayer) e.getSource().getEntity(); Suyo y = de(p); long t = p.level().getGameTime(); ItemStack k = p.getMainHandItem(); boolean directo = e.getSource().getDirectEntity() == p;
        junta(p, "especies", BuiltInRegistries.ENTITY_TYPE.getKey(q.getType()).toString()); y.noche++;
        if (q.getMaxHealth() >= 40 && t - y.dolio >= 600) una(p, "limpio"); if (p.distanceToSqr(q) >= 1600) una(p, "lejos"); if (directo && q.getMaxHealth() >= 20 && Boolean.TRUE.equals(y.enteros.get(q.getId()))) una(p, "unico"); y.enteros.remove(q.getId());
        if (directo && com.codecinis.manos.Manos.libre(k)) una(p, "mano"); if (k.is(Items.FISHING_ROD)) una(p, "cana");
        y.caidos.addLast(t); while (y.caidos.size() > 5) y.caidos.removeFirst(); if (y.caidos.size() == 5 && t - y.caidos.peekFirst() <= 60) una(p, "barrida"); if (y.caidos.size() > 1) { Iterator<Long> i = y.caidos.descendingIterator(); i.next(); if (t - i.next() <= 20) una(p, "doble"); }
    }
    @SubscribeEvent public static void alDormir(PlayerSleepInBedEvent e) { if (vale(e.getEntity()) && !e.getEntity().level().dimensionType().bedWorks()) una((ServerPlayer) e.getEntity(), "camaluz"); }

    /** Para probar: que condiciones no encuentran lo que nombran. */
    public static String revisa(ServerPlayer p) {
        List<String> mal = new ArrayList<>(); Vista v = new Vista(p, de(p)); for (Logro l : TODOS) try { mide(v, l); if (!l.icono.startsWith("@") && !l.icono.startsWith("%") && !BuiltInRegistries.ITEM.containsKey(new ResourceLocation(l.icono))) mal.add(l.id + " icono"); switch (l.mide) {
            case "stat", "km", "metros" -> { if (BuiltInRegistries.CUSTOM_STAT.get(new ResourceLocation(l.de)) == null) mal.add(l.id); } case "avance", "criterios" -> { if (p.server.getAdvancements().getAdvancement(new ResourceLocation(l.de)) == null) mal.add(l.id); } case "mata" -> { if (!BuiltInRegistries.ENTITY_TYPE.containsKey(new ResourceLocation(l.de))) mal.add(l.id); }
            case "hizo" -> { for (String s : l.de.split(",")) if (!BuiltInRegistries.ITEM.containsKey(new ResourceLocation(s))) mal.add(l.id + " " + s); } default -> { } } } catch (Exception e) { mal.add(l.id + " " + e); }
        return TODOS.size() + " logros, tiene " + de(p).ya.size() + ", mal " + mal;
    }
    /** Para probar. */ public static void da(ServerPlayer p, String id) { Logro l = POR.get(id); if (l == null) return; Suyo y = de(p); y.ya.putInt(id, Memoria.dia(p.server)); y.sucio = true; guarda(p, y); cuenta(p, List.of(l)); }
    /** Para probar: lo que tarda un trozo y lo que mas pesa, en milesimas de ms. */ public static String tarda(ServerPlayer p) {
        for (int i = 0; i < 480; i++) mira(p); long a = System.nanoTime(), peor = 0; for (int i = 0; i < 240; i++) { long b = System.nanoTime(); mira(p); peor = Math.max(peor, System.nanoTime() - b); } long media = (System.nanoTime() - a) / 240000; Map<String, Long> m = new TreeMap<>(); a = System.nanoTime(); for (int i = 0; i < 50; i++) vive(p, de(p), p.level().getGameTime()); m.put("vive", (System.nanoTime() - a) / 50000);
        for (int k = 0; k < 20; k++) { Vista v = new Vista(p, de(p)); for (Logro l : TODOS) { long b = System.nanoTime(); mide(v, l); m.merge(l.mide, System.nanoTime() - b, Long::sum); } } m.replaceAll((k, n) -> k.equals("vive") ? n : n / 20000); return "media " + media + " peor " + peor / 1000 + " por tipo, la lista entera " + m;
    }
}
