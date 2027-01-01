package com.codecinis.aldeas;

import com.codecinis.core.aldeas.*;
import com.codecinis.core.memoria.Hecho;
import com.codecinis.hilo.Hilo;
import com.codecinis.memoria.Memoria;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.*;

/**
 * Lo que se puede hacer con cada persona, desde la misma rueda de conversar: su trabajo, su vida, un gesto. Todo cambia algo de verdad: en
 * ella, en su aldea o en lo que uno lleva. Las frases salen de los datos de cada quien.
 */
public final class Tratos {
    /** Con quien se quedo hablando cada jugador, y quien le pidio algo. */ private record Habla(UUID con, long hasta) { } private static final Map<UUID, Habla> HABLA = new HashMap<>(), PIDE = new HashMap<>(); private static final Map<String, Integer> HOY = new HashMap<>(), CUENTA = new HashMap<>();
    /** Para probar sin pantalla. */ static java.util.function.Consumer<String> ECO;
    private Tratos() { }
    static void olvida() { HABLA.clear(); PIDE.clear(); HOY.clear(); CUENTA.clear(); }

    // ------------------------------------------------------------------ decir

    static void dice(ServerPlayer p, Villager v, String clave, Object... con) { dicen(p, v, List.of(linea(clave, con))); }
    static CompoundTag linea(String clave, Object... con) { CompoundTag t = new CompoundTag(); t.putString("c", "codecinis.aldea." + clave); if (con.length > 0) { ListTag l = new ListTag(); for (Object o : con) l.add(StringTag.valueOf(String.valueOf(o))); t.put("a", l); } return t; }
    /** Una o dos frases seguidas, con el nombre y el oficio de quien habla. */
    public static void dicen(ServerPlayer p, Villager v, List<CompoundTag> son) { if (son.isEmpty()) return; if (ECO != null) ECO.accept((v == null ? "" : nombre(v) + ": ") + son.stream().map(x -> x.getString("c") + (x.contains("a") ? x.getList("a", Tag.TAG_STRING) : "")).toList()); CompoundTag t = son.get(0).copy(); t.putString("que", "dice"); if (son.size() > 1) { ListTag l = new ListTag(); l.addAll(son.subList(1, son.size())); t.put("mas", l); } if (v != null) { t.putInt("ser", v.getId()); t.putString("de", nombre(v)); t.putString("rol", rol(v)); } Hilo.a(p, "memoria", t); }
    static String nombre(Villager v) { Component n = v.getName(); return n.getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents t ? "@" + t.getKey() : n.getString(); }
    /** La clave de su rol para los textos de la rueda. */ public static String rol(Villager v) { String r = Persona.de(v).rol(); return r.isEmpty() ? "" : "a_" + r; }
    static void suena(Villager v, SoundEvent s) { v.level().playSound(null, v.blockPosition(), s, SoundSource.NEUTRAL, .9F, v.getVoicePitch()); }
    private static boolean unaHoy(String k, int hoy) { if (HOY.size() > 512) HOY.values().removeIf(x -> x != hoy); return !Objects.equals(HOY.put(k, hoy), hoy); } private static boolean yaHoy(String k, int hoy) { return Objects.equals(HOY.get(k), hoy); }

    // ------------------------------------------------------------------ que se puede hacer con el

    private record Quien(Pueblo p, Alguien a) { }
    private static Quien de(Villager v) { Pueblo p = v.getServer() == null ? null : Aldeas.vive(v.getServer(), v.getUUID()); Alguien a = p == null ? null : p.de(v); return a == null || a.rol == null || p.sitios == null || !p.viva ? null : new Quien(p, a); }
    private static final Map<Rol, String> PROPIA = new EnumMap<>(Map.ofEntries(Map.entry(Rol.ALCALDE, "aldea"), Map.entry(Rol.AGUADOR, "agua"), Map.entry(Rol.COCINA, "cocina"), Map.entry(Rol.SIEMBRA, "siembra"), Map.entry(Rol.CRIA, "cria"), Map.entry(Rol.PESCA, "pesca"), Map.entry(Rol.TALLER, "taller"), Map.entry(Rol.CONSTRUYE, "obra"), Map.entry(Rol.GUARDIA, "ronda"), Map.entry(Rol.CURA, "cura"), Map.entry(Rol.ESCRIBE, "copia"), Map.entry(Rol.TABERNA, "brinda"), Map.entry(Rol.VIAJA, "camino"), Map.entry(Rol.MUSICA, "musica"), Map.entry(Rol.ABUELO, "relato"), Map.entry(Rol.NINO, "juega")));
    /** Lo que esta persona suma a la rueda, lo suyo primero. Quien esta dolido solo escucha una disculpa. */
    public static List<String> suma(ServerPlayer j, Villager v) {
        Quien q = de(v); if (q == null) return List.of(); List<String> l = new ArrayList<>(); UUID yo = j.getUUID(); Trato t = q.a.trato(yo); if (q.a.aparta(yo)) { l.add("disculpa"); if (sirve(j.getMainHandItem())) l.add("regala"); return l; } Habla h = PIDE.get(yo); if (h != null && h.con.equals(q.a.id)) { l.add("da"); l.add("ahora_no"); } if (Faenas.de(j) != null && Faenas.de(j).con.equals(q.a.id)) l.add("basta"); else l.add(PROPIA.get(q.a.rol)); if (q.a.rol == Rol.ALCALDE) l.add("ayuda"); l.add("yo"); Vida.Plan x = Vida.plan(q.a.id); if (x != null && x.llego && (x.hace == Hace.MESA || x.hace == Hace.DESAYUNA)) l.add("mesa"); if (t != null && t.agravio > 0) l.add("disculpa"); if (sirve(j.getMainHandItem())) l.add("regala"); return l;
    }
    /** Lo dolido se nota antes de hablar. */ public static int siente(ServerPlayer j, Villager v) { return Persona.de(v).hacia(j); }
    public static boolean aparta(ServerPlayer j, Villager v) { Quien q = de(v); return q != null && q.a.aparta(j.getUUID()); }
    public static void supo(Villager quien, Hecho h) { Contesta.supo(quien, h); }
    /** Solo para los ninos: con ellos no se habla de lo que habla la gente grande. */ public static boolean chico(Villager v) { return v.isBaby(); }

    public static void di(ServerPlayer j, Villager v, String cual) {
        Quien q = de(v); if (q == null || !suma(j, v).contains(cual)) return; Pueblo p = q.p; Alguien a = q.a; ServerLevel l = j.serverLevel(); int hoy = Memoria.dia(j.server); UUID yo = j.getUUID(); p.c.conoce(a.id, yo); v.getLookControl().setLookAt(j); Vida.manda(v, Vida.ir(v.blockPosition(), j.getEyePosition(), .5, null, l.getGameTime() + 70, "habla")); boolean noche = l.getDayTime() % 24000 > 11200 && l.getDayTime() % 24000 < 23500;
        switch (cual) {
            case "yo" -> { dicen(j, v, quienSoy(p, a, j, hoy)); suena(v, SoundEvents.VILLAGER_AMBIENT); HABLA.put(yo, new Habla(a.id, l.getGameTime() + 45)); if (p.c.gesto(a.id, yo, 1, "palabra", hoy) && a.animo < -30) corazon(l, v); }
            case "aldea" -> { dicen(j, v, comoEstamos(p, hoy)); suena(v, SoundEvents.VILLAGER_AMBIENT); HABLA.put(yo, new Habla(a.id, l.getGameTime() + 45)); }
            case "ayuda" -> { int f = p.c.falta(); Rol r = f < 0 ? Rol.MUSICA : new Rol[] {Rol.AGUADOR, p.c.conRol(Rol.SIEMBRA).isEmpty() ? Rol.COCINA : Rol.SIEMBRA, Rol.CONSTRUYE, Rol.GUARDIA, Rol.MUSICA}[f]; List<Alguien> x = p.c.conRol(r); dicen(j, v, x.isEmpty() ? List.of(linea("ayuda." + (f < 0 ? "nada" : f))) : List.of(linea("ayuda." + (f < 0 ? "nada" : f)), linea("ayuda.con", x.get(0).nombre))); suena(v, SoundEvents.VILLAGER_YES); }
            case "disculpa" -> { Trato t = a.trato(yo); if (t == null) return; boolean si = p.c.gesto(a.id, yo, 1, "palabra", hoy); dice(j, v, !si ? "disculpa.ya" : t.agravio == 0 ? "disculpa.si" : t.agravio > 500 ? "disculpa.lejos" : "disculpa.falta"); suena(v, t.agravio == 0 ? SoundEvents.VILLAGER_YES : SoundEvents.VILLAGER_NO); if (si && t.agravio == 0) p.avisa(l, List.of(new Comunidad.Cambio(a.id, "ayuda"))); }
            case "regala" -> regala(l, p, a, v, j, hoy, false);
            case "da" -> { if (a.pide.equals("compania")) { PIDE.remove(yo); a.pide = ""; Faenas.empieza(j, p, a, v, "compania"); } else regala(l, p, a, v, j, hoy, true); }
            case "ahora_no" -> { PIDE.remove(yo); a.pide = ""; p.c.rechazo(a.id, yo, 2, hoy); dice(j, v, a.es(Rasgo.ORGULLOSA) ? "no.orgullo" : "no.bueno"); suena(v, SoundEvents.VILLAGER_NO); }
            case "basta" -> { Faenas.corta(j, "basta"); dice(j, v, "basta"); }
            case "mesa" -> { if (!unaHoy("mesa" + yo + a.id.getLeastSignificantBits(), hoy)) { dice(j, v, "mesa.ya"); return; } if (p.c.nivel[1] == 0) { dice(j, v, "mesa.nohay"); return; } Item c = Tareas.come(p.t(), a.suyo(10, 30) + hoy); j.getFoodData().eat(c, new ItemStack(c)); j.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 0)); j.playNotifySound(SoundEvents.GENERIC_EAT, SoundSource.PLAYERS, .8F, 1); p.c.gesto(a.id, yo, 1, "mesa", hoy); dice(j, v, "mesa.si", "@" + c.getDescriptionId()); p.c.aporta(null, 4, 1, hoy); }
            case "agua", "siembra", "pesca", "musica", "juega" -> Faenas.empieza(j, p, a, v, cual);
            case "ronda" -> { if (noche) Faenas.empieza(j, p, a, v, cual); else { dice(j, v, p.c.ataques > 0 ? "ronda.visto" : "ronda.noche"); suena(v, SoundEvents.VILLAGER_AMBIENT); } }
            case "cocina" -> cocina(l, p, a, v, j, hoy); case "cria" -> cria(l, p, a, v, j, hoy); case "taller" -> taller(l, p, a, v, j, hoy); case "cura" -> cura(l, p, a, v, j, hoy); case "copia" -> copia(p, a, v, j, hoy); case "obra" -> Obras.habla(l, p, a, v, j, hoy); case "brinda" -> brinda(l, p, a, v, j, hoy); case "camino" -> camino(l, p, a, v, j, hoy); case "relato" -> relato(l, p, a, v, j, hoy);
            default -> { }
        }
    }
    static void corazon(ServerLevel l, Villager v) { l.sendParticles(ParticleTypes.HEART, v.getX(), v.getY() + 2.1, v.getZ(), 2, .3, .2, .3, .02); }
    static void da(ServerPlayer j, ItemStack s) { if (!j.getInventory().add(s)) j.drop(s, false); }
    private static boolean quita(ServerPlayer j, Item i, int n) { if (j.getAbilities().instabuild) return true; if (j.getInventory().countItem(i) < n) return false; j.getInventory().clearOrCountMatchingItems(s -> s.is(i), n, j.inventoryMenu.getCraftSlots()); return true; }
    private static Item cosa(String id) { return BuiltInRegistries.ITEM.get(new ResourceLocation(id)); }

    // ------------------------------------------------------------------ hablar de uno, y de todos

    /** Como esta y por que; y si ya hay confianza, algo de su vida. Cada dia cuenta otra cosa. */
    private static List<CompoundTag> quienSoy(Pueblo p, Alguien a, ServerPlayer j, int hoy) {
        List<CompoundTag> l = new ArrayList<>(); int n = a.animo < -60 ? 0 : a.animo < -20 ? 1 : a.animo < 25 ? 2 : a.animo < 60 ? 3 : 4; UUID am = p.c.amigo(a), ev = p.c.evita(a); int vez = CUENTA.merge(j.getUUID() + "|" + a.id, 1, Integer::sum) + hoy; if (CUENTA.size() > 512) CUENTA.clear(); if (a.enferma > 0) l.add(linea("yo.enferma")); else if (a.pena > 40) { Suceso s = a.porPeso().get(0); l.add(linea("yo.pena")); l.add(vida(s)); return l; } else l.add(linea("yo." + n + "." + a.uno.clave));
        List<CompoundTag> mas = new ArrayList<>(); if (p.c.nivel[0] == 0) mas.add(linea("yo.sed")); if (p.c.nivel[1] == 0) mas.add(linea("yo.hambre")); if (p.c.nivel[3] == 0) mas.add(linea("yo.miedo")); if (am != null) mas.add(linea("yo.amigo", p.c.nombre(am))); if (ev != null) mas.add(linea("yo.evita", p.c.nombre(ev))); if (a.pareja != null) mas.add(linea("yo.pareja", p.c.nombre(a.pareja))); if (a.maestro != null) mas.add(linea("yo.aprende", p.c.nombre(a.maestro))); int siente = Persona.de(j.server, a.id).hacia(j); for (Suceso s : a.porPeso()) if (s.peso() <= (siente >= 30 ? 10 : siente >= 8 ? 6 : 4) && !s.clave().equals("amigo_de") && !s.clave().equals("peleo_con") && !s.clave().equals("aprendiz_de")) mas.add(vida(s)); if (!mas.isEmpty()) l.add(mas.get(vez % mas.size())); return l;
    }
    private static CompoundTag vida(Suceso s) { return linea("vida." + s.clave() + (s.dato().isEmpty() || s.clave().equals("vino_de") ? "" : ".con"), dato(s)); }
    /** Lo que se guarda como clave se dice con su texto; lo que es un nombre, tal cual. */
    private static String dato(Suceso s) { return switch (s.clave()) { case "vino_de" -> "@codecinis.aldea.tipo." + s.dato(); case "teme", "sabe", "quiere", "guarda" -> "@codecinis.aldea." + s.clave() + "." + s.dato(); default -> s.dato(); }; }
    private static List<CompoundTag> comoEstamos(Pueblo p, int hoy) {
        int[] n = p.c.nivel; int f = p.c.falta(), s = -1; for (int i = 0; i < 5; i++) if (n[i] == 3 && (s < 0 || p.c.val[i] > p.c.val[s])) s = i; List<CompoundTag> l = new ArrayList<>(); l.add(f >= 0 ? linea("falta." + f + "." + n[f]) : linea("bien")); if (s >= 0) l.add(linea("sobra." + s)); else if (f >= 0) l.add(linea("preocupa." + p.tipo)); Suceso u = null; for (Suceso x : p.c.noticias) if (hoy - x.dia() <= 3 && Set.of("muere", "nace", "boda", "llega", "obra", "enferma").contains(x.clave()) && (u == null || x.peso() > u.peso())) u = x; if (u != null && l.size() < 3) l.add(nuestra(u)); return l;
    }
    /** Lo que paso en su propia aldea, dicho por alguien de ahi. */ private static CompoundTag nuestra(Suceso s) { CompoundTag t = noticia(s); t.putString("c", t.getString("c").replace("codecinis.aldea.se.", "codecinis.voz.se.")); return t; }
    static CompoundTag noticia(Suceso s) { String[] d = s.dato().split("\\|", -1); return switch (s.clave()) { case "falta", "sobra" -> linea("se." + s.clave(), "@codecinis.aldea.cosa." + d[0]); case "obra" -> linea("se.obra", "@codecinis.aldea.obra." + d[0]); case "deotra" -> linea("se.deotra", "@codecinis.aldea.tipo." + d[0]); default -> d.length > 1 ? linea("se." + s.clave(), d[0], d[1]) : linea("se." + s.clave(), d[0]); }; }

    // ------------------------------------------------------------------ gestos

    private static boolean sirve(ItemStack s) { return !s.isEmpty() && (s.isEdible() || s.is(ItemTags.FLOWERS) || s.is(ItemTags.WOOL) || s.is(ItemTags.LOGS) || s.is(ItemTags.COALS) || s.is(Items.TORCH) || s.is(Items.LANTERN) || s.is(Items.BOOK) || s.is(Items.PAPER) || s.is(Items.AMETHYST_SHARD) || s.is(Items.STRING) || s.is(Items.HONEYCOMB) || s.is(Items.CANDLE) || s.is(ItemTags.CANDLES)); }
    private static boolean calza(String pide, ItemStack s) { return switch (pide) { case "dulce" -> s.is(Items.COOKIE) || s.is(Items.CAKE) || s.is(Items.PUMPKIN_PIE) || s.is(Items.HONEY_BOTTLE) || s.is(Items.SWEET_BERRIES) || s.is(Items.APPLE) || s.is(Items.MELON_SLICE); case "flor" -> s.is(ItemTags.FLOWERS); case "comida" -> s.isEdible() && !malo(s); case "lena" -> s.is(ItemTags.LOGS) || s.is(ItemTags.COALS); case "libro" -> s.is(Items.BOOK) || s.is(Items.PAPER); case "luz" -> s.is(Items.TORCH) || s.is(Items.LANTERN) || s.is(ItemTags.CANDLES); default -> false; }; }
    private static boolean malo(ItemStack s) { return s.is(Items.ROTTEN_FLESH) || s.is(Items.SPIDER_EYE) || s.is(Items.POISONOUS_POTATO) || s.is(Items.PUFFERFISH); }
    private static boolean gusta(Alguien a, ItemStack s) { return s.is(ItemTags.FLOWERS) && (a.es(Rasgo.SONADORA) || a.es(Rasgo.TIERNA)) || s.isEdible() && a.es(Rasgo.GOLOSA) || (s.is(Items.BOOK) || s.is(Items.PAPER)) && (a.es(Rasgo.CURIOSA) || a.rol == Rol.ESCRIBE) || s.is(Items.AMETHYST_SHARD) && a.es(Rasgo.COLECCIONISTA) || s.is(ItemTags.COALS) && a.rol == Rol.TALLER || (s.is(Items.TORCH) || s.is(ItemTags.CANDLES)) && a.es(Rasgo.MIEDOSA) || s.is(ItemTags.WOOL) && a.chico(); }
    private static void regala(ServerLevel l, Pueblo p, Alguien a, Villager v, ServerPlayer j, int hoy, boolean pedido) {
        ItemStack s = j.getMainHandItem(); UUID yo = j.getUUID(); if (pedido && !calza(a.pide, s)) { int i = -1; for (int k = 0; k < 36 && i < 0; k++) if (calza(a.pide, j.getInventory().getItem(k))) i = k; if (i < 0) { dice(j, v, "pide." + a.pide); return; } s = j.getInventory().getItem(i); } if (!sirve(s) || malo(s)) { dice(j, v, "regala.no"); suena(v, SoundEvents.VILLAGER_NO); return; }
        boolean remedio = a.enferma > 0 && (s.is(Items.HONEY_BOTTLE) || s.is(Items.MUSHROOM_STEW) || s.is(Items.RABBIT_STEW) || s.is(Items.BEETROOT_SOUP) || s.is(Items.GOLDEN_APPLE)), fue = calza(a.pide, s) && (pedido || !a.pide.isEmpty()); int vale = remedio || fue ? 3 : gusta(a, s) ? 2 : 1; if (yaHoy("regala" + yo + a.id.getLeastSignificantBits(), hoy) && !fue && !remedio) { dice(j, v, "regala.ya"); return; } HOY.put("regala" + yo + a.id.getLeastSignificantBits(), hoy);
        Item i = s.getItem(); if (!j.getAbilities().instabuild) { s.shrink(1); if (i.getCraftingRemainingItem() != null && i == Items.HONEY_BOTTLE) da(j, new ItemStack(Items.GLASS_BOTTLE)); } boolean dolida = a.trato(yo) != null && a.trato(yo).agravio > 0; p.c.gesto(a.id, yo, vale, vale == 3 ? "ayuda" : "regalo", hoy); if (remedio) { com.codecinis.magic.Pago.acto(j, com.codecinis.magic.Pago.AYUDA); a.enferma = 0; a.vive("lo_ayudo_jugador", "", hoy, 7); p.c.anota("sana", a.nombre, hoy, 3); } if (fue) { a.pide = ""; PIDE.remove(yo); } if (s.isEdible() || i.isEdible()) p.aporta(j, Cosa.COMIDA, 1); else if (new ItemStack(i).is(ItemTags.LOGS) || new ItemStack(i).is(ItemTags.COALS)) p.aporta(j, Cosa.ABRIGO, 1); Vida.lleva(v, i); corazon(l, v); suena(v, SoundEvents.VILLAGER_YES);
        boolean suelta = dolida && a.trato(yo).agravio == 0; dice(j, v, remedio ? "regala.remedio" : suelta ? "disculpa.si" : dolida ? "regala.dolida" : vale == 3 ? "regala.justo" : vale == 2 ? "regala.gusta" : "regala.si"); if (vale == 3 || suelta) p.avisa(l, List.of(new Comunidad.Cambio(a.id, "ayuda")));
    }
    private static final Map<UUID, Long> VEZ = new HashMap<>();
    /** Un jugador pasa cerca de alguien: lo saluda, le guarda algo, o le pide algo. Y si lo dejaron hablando solo, se nota. */
    static void cerca(ServerLevel l, Pueblo p, Villager v, Alguien a, ServerPlayer j, double d, int hoy) {
        UUID yo = j.getUUID(); long ya = l.getGameTime(); if (com.codecinis.magic.Fights.recent(j) || j.isSleeping()) return; String par = yo + "|" + a.id; Trato t = a.trato(yo); int s = a.siente(yo) + Memoria.lazo(a.id, j, Memoria.Faceta.CONFIANZA) / 2;
        if (d < 30 && s >= 8 && !yaHoy("hola" + par, hoy) && v.hasLineOfSight(j)) { HOY.put("hola" + par, hoy); v.getLookControl().setLookAt(j); if (v.onGround() && !a.mayor() && a.animo > 0) v.getJumpControl().jump(); v.playSound(a.animo > -30 ? SoundEvents.VILLAGER_YES : SoundEvents.VILLAGER_AMBIENT, .7F, v.getVoicePitch()); if (s >= 40 && t != null && hoy - t.diaRegalo >= 4 && !a.chico()) { t.diaRegalo = hoy; p.c.cambio(); List<String> q = Tipo.de(p.tipo).sobra; ItemStack x = new ItemStack(a.rol == Rol.COCINA || a.rol == Rol.SIEMBRA || a.rol == Rol.PESCA ? Tareas.come(p.t(), a.suyo(10, 30) + hoy) : cosa(q.get(a.suyo(21, q.size()))), 2 + a.suyo(22, 3)); if (x.getMaxStackSize() == 1) x.setCount(1); dice(j, v, "guarde", x.getCount(), "@" + x.getDescriptionId()); da(j, x); v.swing(InteractionHand.MAIN_HAND, true); l.playSound(null, v.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.NEUTRAL, .6F, 1.2F); } return; }
        // Pide a lo mas uno a la vez, y solo si nadie lo esta esperando.
        if (!a.pide.isEmpty() && !PIDE.containsKey(yo) && Faenas.de(j) == null && !yaHoy("pide" + yo, hoy) && !yaHoy("pide" + par, hoy) && v.hasLineOfSight(j) && l.random.nextInt(3) == 0) { HOY.put("pide" + par, hoy); HOY.put("pide" + yo, hoy); PIDE.put(yo, new Habla(a.id, ya + 700)); BlockPos b = Sitios.pisa(l, BlockPos.containing(j.position().add(v.position().subtract(j.position()).multiply(1, 0, 1).normalize().scale(2)))); if (b != null) Vida.manda(v, Vida.ir(b, j.getEyePosition(), .62, Items.AIR, ya + 200, "pide")); dice(j, v, "pide." + a.pide); suena(v, SoundEvents.VILLAGER_AMBIENT); }
    }
    /** Una vez por segundo: quien se quedo esperando. */
    static void espera(ServerPlayer j, int hoy) {
        UUID yo = j.getUUID(); long ya = j.level().getGameTime(); for (Map<UUID, Habla> m : List.of(HABLA, PIDE)) { Habla h = m.get(yo); if (h == null) continue; Pueblo p = Aldeas.vive(j.server, h.con); boolean lejos = !(j.serverLevel().getEntity(h.con) instanceof Villager v) || v.distanceToSqr(j) > (m == PIDE ? 300 : 70); if (p == null || ya > h.hasta && !(m == PIDE && lejos)) { m.remove(yo); continue; } if (!lejos || com.codecinis.magic.Fights.recent(j)) continue; m.remove(yo); p.c.rechazo(h.con, yo, 1, hoy); if (j.serverLevel().getEntity(h.con) instanceof Villager v) v.playSound(SoundEvents.VILLAGER_NO, .4F, v.getVoicePitch()); }
    }

    // ------------------------------------------------------------------ oficios que se hacen en el momento

    private static final Map<Item, Item> COCIDO = Map.ofEntries(Map.entry(Items.BEEF, Items.COOKED_BEEF), Map.entry(Items.PORKCHOP, Items.COOKED_PORKCHOP), Map.entry(Items.CHICKEN, Items.COOKED_CHICKEN), Map.entry(Items.MUTTON, Items.COOKED_MUTTON), Map.entry(Items.RABBIT, Items.COOKED_RABBIT), Map.entry(Items.COD, Items.COOKED_COD), Map.entry(Items.SALMON, Items.COOKED_SALMON), Map.entry(Items.POTATO, Items.BAKED_POTATO), Map.entry(Items.KELP, Items.DRIED_KELP));
    /** Cocina lo crudo que uno lleva, hasta ocho, y deja uno para la olla de todos. */
    private static void cocina(ServerLevel l, Pueblo p, Alguien a, Villager v, ServerPlayer j, int hoy) {
        if (yaHoy("cocina" + p.clave + j.getUUID(), hoy)) { dice(j, v, "manana"); return; } for (var e : COCIDO.entrySet()) { int n = Math.min(8, j.getInventory().countItem(e.getKey())); if (n < 2) continue; HOY.put("cocina" + p.clave + j.getUUID(), hoy); quita(j, e.getKey(), n); da(j, new ItemStack(e.getValue(), n - 1)); l.playSound(null, v.blockPosition(), SoundEvents.CAMPFIRE_CRACKLE, SoundSource.NEUTRAL, 1.4F, 1); l.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, v.getX(), v.getY() + 1.4, v.getZ(), 5, .2, .1, .2, .01); p.aporta(j, Cosa.COMIDA, 3); p.c.gesto(a.id, j.getUUID(), 2, "ayuda", hoy); dice(j, v, "cocina.si", n - 1, "@" + e.getValue().getDescriptionId()); suena(v, SoundEvents.VILLAGER_YES); return; } dice(j, v, p.t().delAgua() ? "cocina.trae.pesca" : "cocina.trae");
    }
    /** Da de comer junto a quien cria: los animales de verdad se juntan. */
    private static void cria(ServerLevel l, Pueblo p, Alguien a, Villager v, ServerPlayer j, int hoy) {
        List<Animal> son = l.getEntitiesOfClass(Animal.class, v.getBoundingBox().inflate(24, 8, 24), q -> q.isAlive() && !q.isBaby()); son.sort(Comparator.comparingDouble(q -> q.distanceToSqr(v))); if (son.isEmpty()) { dice(j, v, "cria.sin"); return; } if (yaHoy("cria" + p.clave + j.getUUID(), hoy)) { dice(j, v, "manana"); return; }
        for (Animal x : son) for (Animal y : son) if (x != y && x.getClass() == y.getClass() && x.canFallInLove() && y.canFallInLove() && x.getAge() == 0 && y.getAge() == 0) for (int k = 0; k < 36; k++) { ItemStack s = j.getInventory().getItem(k); if (s.isEmpty() || !x.isFood(s) || s.getCount() < 2 && !j.getAbilities().instabuild) continue; if (!j.getAbilities().instabuild) s.shrink(2); x.setInLove(j); y.setInLove(j); HOY.put("cria" + p.clave + j.getUUID(), hoy); p.aporta(j, Cosa.COMIDA, 4); p.c.gesto(a.id, j.getUUID(), 3, "ayuda", hoy); dice(j, v, "cria.si", "@" + x.getType().getDescriptionId()); suena(v, SoundEvents.VILLAGER_YES); return; } dice(j, v, "cria.trae", "@" + son.get(0).getType().getDescriptionId());
    }
    /** Lo que cada taller hace mejor que uno: su materia y lo que sale. */
    private record Hace_(Item de, int n, Item a, int m) { }
    private static Hace_ obra(Tipo t) { return switch (t) { case LLANURA -> new Hace_(Items.WHEAT, 6, Items.BREAD, 3); case DESIERTO -> new Hace_(Items.SAND, 8, Items.GLASS, 8); case SABANA -> new Hace_(Items.CLAY_BALL, 6, Items.BRICK, 8); case NIEVE -> new Hace_(Items.SNOWBALL, 16, Items.PACKED_ICE, 3); case TAIGA -> new Hace_(Items.SPRUCE_LOG, 4, Items.SPRUCE_PLANKS, 22); case COPAS -> new Hace_(Items.STRING, 4, Items.LEAD, 2); case ISLAS -> new Hace_(Items.STRING, 8, Items.WHITE_WOOL, 4); case HONGAL -> new Hace_(Items.GLOW_LICHEN, 3, Items.GLOWSTONE_DUST, 3); case HERREROS -> new Hace_(Items.RAW_IRON, 4, Items.IRON_INGOT, 5); case PALAFITOS -> new Hace_(Items.BAMBOO, 8, Items.SCAFFOLDING, 8); case CALETA -> new Hace_(Items.KELP, 8, Items.DRIED_KELP, 10); case CERRO -> new Hace_(Items.COBBLESTONE, 16, Items.STONE_BRICKS, 16); case SOCAVON -> new Hace_(Items.COAL, 4, Items.TORCH, 24); case CASCADA -> new Hace_(Items.CLAY_BALL, 6, Items.FLOWER_POT, 3); }; }
    private static void taller(ServerLevel l, Pueblo p, Alguien a, Villager v, ServerPlayer j, int hoy) {
        Hace_ h = obra(p.t()); if (yaHoy("taller" + p.clave + j.getUUID(), hoy)) { dice(j, v, "manana"); return; } if (j.getInventory().countItem(h.de) < h.n && !j.getAbilities().instabuild) { dice(j, v, "taller.trae", h.n, "@" + h.de.getDescriptionId(), h.m, "@" + h.a.getDescriptionId()); return; } quita(j, h.de, h.n); HOY.put("taller" + p.clave + j.getUUID(), hoy); da(j, new ItemStack(h.a, h.m)); v.swing(InteractionHand.MAIN_HAND, true); var t = Tareas.de(p.t(), Rol.TALLER); if (!t.isEmpty()) l.playSound(null, v.blockPosition(), t.get(0).suena(), SoundSource.NEUTRAL, .8F, 1); p.aporta(j, Cosa.ABRIGO, 2); p.c.gesto(a.id, j.getUUID(), 1, "palabra", hoy); dice(j, v, "taller.si", h.m, "@" + h.a.getDescriptionId());
    }
    private static void cura(ServerLevel l, Pueblo p, Alguien a, Villager v, ServerPlayer j, int hoy) {
        boolean mal = j.getHealth() < j.getMaxHealth() - 1 || j.getActiveEffects().stream().anyMatch(e -> e.getEffect().getCategory() == MobEffectCategory.HARMFUL); if (mal) { if (!unaHoy("cura" + p.clave + j.getUUID(), hoy)) { dice(j, v, "manana"); return; } for (MobEffectInstance e : List.copyOf(j.getActiveEffects())) if (e.getEffect().getCategory() == MobEffectCategory.HARMFUL && !e.getCurativeItems().isEmpty()) j.removeEffect(e.getEffect()); j.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 160, 1)); l.sendParticles(ParticleTypes.HAPPY_VILLAGER, j.getX(), j.getY() + 1, j.getZ(), 8, .4, .5, .4, .02); suena(v, SoundEvents.BREWING_STAND_BREW); dice(j, v, "cura.si"); return; }
        Alguien e = null; for (Alguien x : p.c.gente.values()) if (x.enferma > 0 && x != a) e = x; if (e != null) { dice(j, v, "cura.otro", e.nombre); return; } if (j.getInventory().countItem(Items.GLASS_BOTTLE) > 0 && unaHoy("miel" + p.clave + j.getUUID(), hoy)) { quita(j, Items.GLASS_BOTTLE, 1); da(j, new ItemStack(Items.HONEY_BOTTLE)); dice(j, v, "cura.frasco"); suena(v, SoundEvents.VILLAGER_YES); } else dice(j, v, "cura.bien");
    }
    /** Un libro de verdad con lo que se sabe hoy de la aldea. */
    private static void copia(Pueblo p, Alguien a, Villager v, ServerPlayer j, int hoy) {
        boolean libro = j.getInventory().countItem(Items.BOOK) > 0; if (!libro && j.getInventory().countItem(Items.PAPER) < 3 && !j.getAbilities().instabuild) { dice(j, v, "copia.trae"); return; } if (!unaHoy("copia" + p.clave + j.getUUID(), hoy)) { dice(j, v, "manana"); return; } quita(j, libro ? Items.BOOK : Items.PAPER, libro ? 1 : 3); ListTag h = new ListTag(); MutableComponent c = Component.translatable("codecinis.aldea.libro.titulo", Component.translatable("codecinis.aldea.tipo." + p.tipo)).append("\n\n"); for (int i = 0; i < 5; i++) c.append(Component.translatable("codecinis.aldea.cosa." + i)).append(": ").append(Component.translatable("codecinis.aldea.nivel." + p.c.nivel[i])).append("\n"); h.add(StringTag.valueOf(Component.Serializer.toJson(c)));
        List<Alguien> g = new ArrayList<>(p.c.gente.values()); for (int i = 0; i < g.size(); i += 7) { MutableComponent x = Component.empty(); for (Alguien q : g.subList(i, Math.min(g.size(), i + 7))) x.append(q.nombre + ", ").append(Component.translatable("codecinis.vecino.rol.a_" + q.rol.clave)).append("\n"); h.add(StringTag.valueOf(Component.Serializer.toJson(x))); } MutableComponent y = Component.empty(); int n = 0; for (int i = p.c.noticias.size() - 1; i >= 0 && n < 5; i--, n++) { Suceso s = p.c.noticias.get(i); CompoundTag q = noticia(s); y.append(Component.translatable("codecinis.cronica.dia", s.dia() + 1)).append(" ").append(arma(q)).append("\n"); } if (n > 0) h.add(StringTag.valueOf(Component.Serializer.toJson(y)));
        ItemStack s = new ItemStack(Items.WRITTEN_BOOK); CompoundTag t = s.getOrCreateTag(); t.putString("title", Component.translatable("codecinis.aldea.libro").getString()); t.putString("author", a.nombre); t.put("pages", h); t.putBoolean("resolved", true); s.setHoverName(Component.translatable("codecinis.aldea.libro.titulo", Component.translatable("codecinis.aldea.tipo." + p.tipo)).withStyle(x -> x.withItalic(false))); da(j, s); suena(v, SoundEvents.BOOK_PAGE_TURN); p.c.gesto(a.id, j.getUUID(), 1, "palabra", hoy); dice(j, v, "copia.si");
    }
    private static Component arma(CompoundTag q) { ListTag l = q.getList("a", Tag.TAG_STRING); Object[] o = new Object[l.size()]; for (int i = 0; i < o.length; i++) { String s = l.getString(i); o[i] = s.startsWith("@") ? Component.translatable(s.substring(1)) : s; } return Component.translatable(q.getString("c"), o); }
    /** Una vuelta para todos los que estan: alegra a la gente, y se cuenta lo que se oyo de otras partes. */
    private static void brinda(ServerLevel l, Pueblo p, Alguien a, Villager v, ServerPlayer j, int hoy) {
        List<Villager> son = p.estan.stream().filter(x -> x.isAlive() && !x.isBaby() && !x.isSleeping() && x.distanceToSqr(v) < 144).toList(); if (son.size() < 2) { dice(j, v, "brinda.vacia"); return; } if (yaHoy("brinda" + p.clave + j.getUUID(), hoy)) { rumor(p, v, j, "brinda.ya"); return; } if (!quita(j, Items.EMERALD, 2)) { rumor(p, v, j, "brinda.cuesta"); return; } HOY.put("brinda" + p.clave + j.getUUID(), hoy); for (Villager x : son) { Alguien b = p.de(x); if (b == null) continue; b.siente(8); p.c.gesto(b.id, j.getUUID(), 1, "mesa", hoy); if (x.onGround()) x.getJumpControl().jump(); l.sendParticles(ParticleTypes.NOTE, x.getX(), x.getY() + 2.2, x.getZ(), 1, .1, .1, .1, 1); Vida.lleva(x, Items.HONEY_BOTTLE); } l.playSound(null, v.blockPosition(), SoundEvents.VILLAGER_CELEBRATE, SoundSource.NEUTRAL, 1, 1); p.aporta(j, Cosa.ANIMO, 4); com.codecinis.senales.Senales.emite(l, com.codecinis.senales.Senal.Que.ALEGRIA, com.codecinis.senales.Senal.Medio.GENTE, v.blockPosition(), .6F, "brinda", v); rumor(p, v, j, "brinda.si");
    }
    private static void rumor(Pueblo p, Villager v, ServerPlayer j, String antes) { List<CompoundTag> l = new ArrayList<>(List.of(linea(antes))); String[] s = p.c.deOtra.split("~", -1); if (s.length >= 3 && !s[1].equals("nada") && !s[1].equals("deotra") && j.getRandom().nextBoolean()) { l.add(linea("oi", "@codecinis.aldea.tipo." + s[0])); l.add(noticia(new Suceso(s[1], s[2], 0, 1))); } else if (!p.c.noticias.isEmpty()) l.add(nuestra(p.c.noticias.get(j.getRandom().nextInt(p.c.noticias.size())))); dicen(j, v, l); }
    /** Hacia donde queda la otra aldea que se conoce, y lo que paso alla. Con el dato, un rato de paso ligero. */
    private static void camino(ServerLevel l, Pueblo p, Alguien a, Villager v, ServerPlayer j, int hoy) {
        Pueblo q = Viajes.otra(l, p); if (unaHoy("camino" + p.clave + j.getUUID(), hoy)) j.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 2400, 0, false, false)); p.c.gesto(a.id, j.getUUID(), 1, "palabra", hoy); suena(v, SoundEvents.VILLAGER_AMBIENT); if (q == null) { dicen(j, v, List.of(linea("camino.ninguna"), linea("camino.vengo", "@codecinis.aldea.tipo." + (a.dato("vino_de").isEmpty() ? p.tipo : a.dato("vino_de"))))); return; } String[] s = p.c.deOtra.split("~", -1); List<CompoundTag> x = new ArrayList<>(List.of(linea("camino.queda", "@codecinis.aldea.tipo." + q.tipo, (int) Math.sqrt(Aldeas.lejos(q.campana, p.campana)), "@" + Viajes.rumbo(p, q)))); if (s.length >= 3 && s[0].equals(q.tipo) && !s[1].equals("nada") && !s[1].equals("deotra")) x.add(noticia(new Suceso(s[1], s[2], 0, 1))); dicen(j, v, x);
    }
    /** Lo que el mundo recuerda de este lugar, por boca de quien mas vivio. */
    private static void relato(ServerLevel l, Pueblo p, Alguien a, Villager v, ServerPlayer j, int hoy) {
        suena(v, SoundEvents.VILLAGER_AMBIENT); HABLA.put(j.getUUID(), new Habla(a.id, l.getGameTime() + 45)); p.c.gesto(a.id, j.getUUID(), 1, "palabra", hoy); for (Villager x : p.estan) if (x.isBaby() && x.distanceToSqr(v) < 200 && Faenas.de(x) == null) { BlockPos b = Sitios.pisa(l, v.blockPosition().offset(l.random.nextInt(5) - 2, 0, l.random.nextInt(5) - 2)); if (b != null) Vida.manda(x, Vida.ir(b, v.getEyePosition(), .6, Items.AIR, l.getGameTime() + 260, "relato")); }
        if (Memoria.relata(j, v)) return; List<CompoundTag> son = new ArrayList<>(); String z = com.codecinis.lugares.Lugares.etapa(l, p.campana); if (!z.isEmpty() && !z.equals("nada") && l.random.nextBoolean()) son.add(linea("relato.lugar." + z)); Suceso s = p.c.noticias.isEmpty() ? null : p.c.noticias.get(l.random.nextInt(Math.max(1, p.c.noticias.size() / 2))); if (s != null && son.isEmpty()) { son.add(linea("relato.hace", Math.max(1, hoy - s.dia()))); son.add(nuestra(s)); } if (son.isEmpty()) { son.add(linea("relato.antes")); son.add(linea("relato." + p.tipo)); } dicen(j, v, son);
    }
}
