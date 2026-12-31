package com.codecinis.mas;

import com.codecinis.core.*;
import com.codecinis.core.duelo.Naipes;
import com.codecinis.hilo.Hilo;
import java.util.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.*;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/** Las cartas que cada jugador atrapo, su mazo y sus duelos. */
public final class Cartas {
    private static final String QUE = "cartas"; static final int CAMBIOS = 6;
    private Cartas() { }
    static void conecta() { Hilo.atiende(QUE, (p, t) -> { haz(p, t); cuenta(p); }); }
    private static int clase(ServerPlayer p) { return p.getCapability(PlayerDataEvents.DATA).map(CodeCinisPlayerData::archetype).orElse(-1); }
    static void cuenta(ServerPlayer p) { CompoundTag t = Hilo.lee(p, QUE); t.putString("propio", Naipes.deClase(clase(p))); Hilo.a(p, QUE, t); }
    private static void di(ServerPlayer p, String clave, Object... con) { p.displayClientMessage(Component.translatable("codecinis.cartas." + clave, con), true); }

    /** Lo que se puede atrapar: que haya carta de ella. Ni jefes, ni gente, ni criaturas con nombre o con dueño. */
    private static String de(LivingEntity q) { ResourceLocation k = BuiltInRegistries.ENTITY_TYPE.getKey(q.getType()); String id = "m_" + k.getPath(); return k.getNamespace().equals("minecraft") && Naipes.TODAS.containsKey(id) && !q.hasCustomName() && !(q instanceof OwnableEntity o && o.getOwnerUUID() != null) ? id : null; }

    /** Si con la carta de la mano se atrapa ahora. Lo pregunta tambien el puntero. */
    public static boolean alAlcance(net.minecraft.world.entity.player.Player p, LivingEntity q) { return (p.getMainHandItem().is(Registro.CARTA.get()) || p.getOffhandItem().is(Registro.CARTA.get())) && q.isAlive() && de(q) != null && (q instanceof Enemy ? q.getHealth() <= q.getMaxHealth() / 3 : q.getLastHurtByMob() == null) && !RETRATADOS.contains(q.getUUID()) && !tiene(p, q); }
    /** De cada animal, un retrato por persona: queda anotado en el, y no pesa mas que un numero. */ private static final String DE = "codecinis_retrato";
    private static boolean tiene(net.minecraft.world.entity.player.Player p, LivingEntity q) { return q.getPersistentData().getList(DE, Tag.TAG_STRING).contains(StringTag.valueOf(p.getStringUUID())); }
    /** En el juego de cada uno, los que ya retrato: lo del animal lo sabe solo el servidor. */ public static final Set<UUID> RETRATADOS = new HashSet<>();
    /** Por que no se puede, para decirlo antes de probar; vacio si se puede. */
    public static String falta(net.minecraft.world.entity.player.Player p, LivingEntity q) { if (de(q) == null) return "no"; if (q instanceof Enemy) return q.getHealth() > q.getMaxHealth() / 3 ? "fuerte" : ""; return RETRATADOS.contains(q.getUUID()) || tiene(p, q) ? "ya" : q.getLastHurtByMob() != null ? "asustada" : ""; }

    static void captura(ServerPlayer p, LivingEntity q, ItemStack s) {
        String id = de(q); if (id == null) { di(p, "no"); return; } boolean fiera = q instanceof Enemy;
        if (fiera && q.getHealth() > q.getMaxHealth() / 3) { di(p, "fuerte", (int) Math.ceil(q.getMaxHealth() / 3)); p.level().playSound(null, q.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1, .6F); return; }
        if (!fiera && (q.getLastHurtByMob() != null || q instanceof Mob m && m.getTarget() != null)) { di(p, "asustada"); return; }
        if (!fiera) { if (tiene(p, q)) { di(p, "ya"); return; } ListTag l = q.getPersistentData().getList(DE, Tag.TAG_STRING); l.add(StringTag.valueOf(p.getStringUUID())); q.getPersistentData().put(DE, l); }
        if (!p.getAbilities().instabuild) s.shrink(1); ServerLevel l = p.serverLevel();
        // Cada clase atrapa a su manera: el gesto se dibuja en cada pantalla, con la criatura que todavia esta ahi.
        CompoundTag g = new CompoundTag(); g.putInt("ser", q.getId()); g.putInt("de", p.getId()); g.putInt("clase", clase(p)); g.putBoolean("queda", !fiera); Hilo.aTodos(q, "atrapa", g);
        // La fiera entra en la carta. El animal se queda: solo deja su retrato.
        com.codecinis.aprende.Aprende.hizo(p, "captura"); if (fiera) q.discard(); suma(p, id); guarda(p, id);
    }
    /** La misma carta entra al almacen de las clases que llaman o se transforman. */
    private static void guarda(ServerPlayer p, String id) { String e = "minecraft:" + id.substring(2); if (!com.codecinis.metal.core.Especie.abre(e).isEmpty()) com.codecinis.metal.cartas.Mazo.guarda(p, e, com.codecinis.metal.cartas.Mazo.Via.LEIDA); }
    /** Y lo que llega por el otro lado tambien sirve para el duelo. */
    public static void retrata(ServerPlayer p, String especie) { String id = "m_" + especie.substring(especie.indexOf(':') + 1); if (Naipes.TODAS.containsKey(id)) { CompoundTag t = Hilo.lee(p, QUE), h = t.getCompound("hay"); h.putInt(id, Math.min(99, h.getInt(id) + 1)); t.put("hay", h); Hilo.guarda(p, QUE, t); cuenta(p); } }
    /** El escenario elegido entra en lugar del primero del mazo. Vacio: los de siempre. */
    public static List<String> conSuelo(List<String> mazo, String suelo) { if (suelo.isEmpty() || !Naipes.TODAS.containsKey(suelo) || mazo.contains(suelo)) return mazo; List<String> b = new ArrayList<>(mazo); for (int i = 0; i < b.size(); i++) { Naipes.Naipe n = Naipes.TODAS.get(b.get(i).split(":")[0]); if (n != null && n.tipo() == Naipes.Tipo.SUELO) { b.set(i, suelo); return b; } } return b; }
    /** Escucho un lugar: ese escenario queda aprendido. Verdadero si es nuevo. */
    public static boolean aprende(ServerPlayer p, String suelo) { CompoundTag t = Hilo.lee(p, QUE); ListTag l = t.getList("suelos", Tag.TAG_STRING); for (Tag x : l) if (x.getAsString().equals(suelo)) return false; l.add(StringTag.valueOf(suelo)); t.put("suelos", l); Hilo.guarda(p, QUE, t); cuenta(p); return true; }
    /** Pone esas en lugar de las ultimas criaturas del mazo. */
    public static List<String> con(List<String> mazo, List<String> suyas) { List<String> b = new ArrayList<>(mazo); int i = b.size() - 1; for (String s : suyas) { while (i >= 0 && (Naipes.TODAS.get(b.get(i).split(":")[0]) == null || Naipes.TODAS.get(b.get(i).split(":")[0]).tipo() != Naipes.Tipo.CRIATURA)) i--; if (i < 0) break; b.set(i--, s + ":"); } return b; }
    /** El mazo de su clase, con las atrapadas que eligio en lugar de sus ultimas criaturas. Lo arma el servidor: nadie puede pedir otro. */
    static List<String> baraja(ServerPlayer p) { CompoundTag t = Hilo.lee(p, QUE); return conSuelo(con(Naipes.MAZOS.get(Naipes.deClase(clase(p))).cartas(), t.getList("saco", Tag.TAG_STRING).stream().map(Tag::getAsString).toList()), t.getString("suelo")); }
    static void suma(ServerPlayer p, String id) { CompoundTag t = Hilo.lee(p, QUE), h = t.getCompound("hay"); boolean nueva = !h.contains(id); h.putInt(id, Math.min(99, h.getInt(id) + 1)); t.put("hay", h); Hilo.guarda(p, QUE, t); di(p, nueva ? "nueva" : "otra", Naipes.TODAS.get(id).nombre()); cuenta(p); }

    /** Vencer con una carta en blanco a mano a veces deja el retrato. */
    @SubscribeEvent public static void alMorir(LivingDeathEvent e) {
        if (!(e.getSource().getEntity() instanceof ServerPlayer p) || de(e.getEntity()) == null || e.getEntity().getRandom().nextInt(4) != 0) return;
        for (int i = 0; i < 9; i++) { ItemStack s = p.getInventory().getItem(i); if (s.is(Registro.CARTA.get())) { s.shrink(1); suma(p, de(e.getEntity())); guarda(p, de(e.getEntity())); p.level().playSound(null, p.blockPosition(), SoundEvents.BOOK_PUT, SoundSource.PLAYERS, 1, 1.3F); return; } }
    }
    @SubscribeEvent public static void alEntrar(PlayerEvent.PlayerLoggedInEvent e) { if (e.getEntity() instanceof ServerPlayer p) cuenta(p); }

    private static void haz(ServerPlayer p, CompoundTag q) {
        CompoundTag t = Hilo.lee(p, QUE);
        switch (q.getString("hace")) {
            case "dorso" -> { String id = q.getString("id"); if (id.isEmpty() || Naipes.MAZOS.containsKey(id)) { t.putString("dorso", id); Hilo.guarda(p, QUE, t); } }
            case "suelo" -> { String id = q.getString("id"); if (id.isEmpty() || t.getList("suelos", Tag.TAG_STRING).stream().anyMatch(x -> x.getAsString().equals(id))) { t.putString("suelo", id); Hilo.guarda(p, QUE, t); } }
            case "mete" -> { String id = q.getString("id"); ListTag l = t.getList("saco", Tag.TAG_STRING); int ya = 0; for (Tag x : l) if (x.getAsString().equals(id)) ya++; if (l.size() >= CAMBIOS) { di(p, "lleno", CAMBIOS); return; } if (t.getCompound("hay").getInt(id) <= ya || ya >= 2) { di(p, "nohay"); return; } l.add(StringTag.valueOf(id)); t.put("saco", l); Hilo.guarda(p, QUE, t); }
            case "saca" -> { ListTag l = t.getList("saco", Tag.TAG_STRING); for (int i = 0; i < l.size(); i++) if (l.getString(i).equals(q.getString("id"))) { l.remove(i); break; } t.put("saco", l); Hilo.guarda(p, QUE, t); }
            case "fin" -> {
                boolean gana = q.getBoolean("gana"); String c = gana ? "ganados" : "perdidos"; long ahora = p.level().getGameTime(); if (ahora - t.getLong("duelo") < 400) return; t.putLong("duelo", ahora); t.putInt(c, t.getInt(c) + 1); long dia = com.codecinis.memoria.Memoria.dia(p.server); boolean premio = gana && t.getLong("premio") != dia + 1; if (premio) t.putLong("premio", dia + 1); Hilo.guarda(p, QUE, t);
                if (gana) p.giveExperiencePoints(12); if (premio) { List<String> l = Naipes.TODAS.values().stream().filter(Naipes.Naipe::mundo).map(Naipes.Naipe::id).toList(); String id = l.get(p.getRandom().nextInt(l.size())); suma(p, id); guarda(p, id); }
            }
            default -> { }
        }
    }
}
