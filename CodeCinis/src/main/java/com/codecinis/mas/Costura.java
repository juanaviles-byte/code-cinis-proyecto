package com.codecinis.mas;

import com.codecinis.core.*;
import com.codecinis.core.partes.Partes;
import com.codecinis.core.partes.Partes.Hecho;
import com.codecinis.hilo.Hilo;
import java.util.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.*;
import org.jetbrains.annotations.Nullable;

/** Las partes de cada jugador, la receta que tiene sobre la mesa y el cuerpo que levanto. Aparte del inventario. */
public final class Costura {
    private static final String QUE = "partes"; private static final UUID PRESTA = UUID.fromString("5f0c1b7e-8a34-4d3e-9d3a-6b1f0a4c2d11");
    private static final Map<UUID, Levantado> DE = new HashMap<>();
    private Costura() { }

    static void conecta() {
        Hilo.atiende(QUE, (p, t) -> { haz(p, t); cuenta(p); });
    }
    private static int clase(ServerPlayer p) { return p.getCapability(PlayerDataEvents.DATA).map(CodeCinisPlayerData::archetype).orElse(-1); }
    /** Con que trabaja: lo de su clase o, si lleva el Libro del Pulso, la carne cosida. */
    @Nullable private static Hecho hecho(ServerPlayer p) { Hecho h = Partes.trabaja(clase(p)); return h == null && com.codecinis.pulso.Pulso.lleva(p) ? Hecho.CARNE : h; }
    public static boolean tiene(ServerPlayer p) { Levantado v = DE.get(p.getUUID()); return v != null && v.isAlive(); }
    /** El nombre que se eligio de los tres que ofrecio el libro. */
    public static void nombra(ServerPlayer p, int n) { CompoundTag t = lee(p); String[] s = com.codecinis.pulso.Pulso.NOMBRES; if (!t.contains("viva") || n < 0 || n >= s.length || !t.getCompound("viva").getString("nombre").isEmpty()) return; t.getCompound("viva").putString("nombre", s[n]); Hilo.guarda(p, QUE, t); Levantado v = DE.get(p.getUUID()); if (v != null) v.setCustomName(Component.literal(s[n])); di(p, "nombre", s[n]); }
    private static CompoundTag lee(ServerPlayer p) { return Hilo.lee(p, QUE); }
    public static void suma(ServerPlayer p, String id, int n) { if (n > 0) com.codecinis.aprende.Aprende.hizo(p, "parte"); CompoundTag t = lee(p), h = t.getCompound("hay"); int k = Math.max(0, Math.min(99, h.getInt(id) + n)); if (k == 0) h.remove(id); else h.putInt(id, k); t.put("hay", h); Hilo.guarda(p, QUE, t); if (n > 0) cuenta(p); }

    /** El libro guarda hasta 99 de cada una. */ static int caben(ServerPlayer p, String id, int n) { return Math.max(0, Math.min(n, 99 - lee(p).getCompound("hay").getInt(id))); }
    /** Todas las que lleva encima, o solo esas, al libro. */
    private static void guarda(ServerPlayer p, String cual) { int van = 0; boolean lleno = false; for (var e : ParteItem.lleva(p).entrySet()) { if (!cual.isEmpty() && !cual.equals(e.getKey())) continue; int n = ParteItem.quita(p, e.getKey(), caben(p, e.getKey(), e.getValue())); lleno |= n < e.getValue(); if (n > 0) { suma(p, e.getKey(), n); van += n; } } if (van > 0) { di(p, "todas", van); suena(p, SoundEvents.BOOK_PAGE_TURN, .9F); } else di(p, lleno ? "lleno" : "ninguna"); }

    static void cuenta(ServerPlayer p) {
        CompoundTag t = lee(p); Hecho h = hecho(p); t.putInt("hecho", h == null ? -1 : h.ordinal()); t.putInt("clase", clase(p)); CompoundTag encima = new CompoundTag(); ParteItem.lleva(p).forEach(encima::putInt); t.put("lleva", encima); t.putBoolean("vraal", h != null && Partes.trabaja(clase(p)) == null); Levantado v = DE.get(p.getUUID());
        if (v != null && v.isAlive()) { t.putInt("ser", v.getId()); t.putFloat("vida", v.getHealth()); t.putBoolean("quieto", v.quieto()); t.putBoolean("pelea", v.pelea); } Hilo.a(p, QUE, t);
    }
    static void di(ServerPlayer p, String clave, Object... con) { p.displayClientMessage(Component.translatable("codecinis.partes." + clave, con), true); }
    static void suena(ServerPlayer p, SoundEvent e, float t) { p.level().playSound(null, p.blockPosition(), e, SoundSource.PLAYERS, .8F, t); }

    private static void haz(ServerPlayer p, CompoundTag q) {
        CompoundTag t = lee(p); String[] r = Partes.separa(t.getString("receta"));
        switch (q.getString("hace")) {
            case "pone" -> { int i = q.getInt("lugar"); String id = q.getString("id"); if (i < 0 || i >= Partes.LUGARES || t.contains("viva")) return; if (!id.isEmpty() && (!Partes.calza(id, i) || t.getCompound("hay").getInt(id) + ParteItem.lleva(p).getOrDefault(id, 0) <= usa(r, id, i))) return; r[i] = id; t.putString("receta", Partes.junta(r)); Hilo.guarda(p, QUE, t); }
            case "levanta" -> levanta(p, t, r);
            case "guarda" -> guarda(p, q.getString("id"));
            case "saca" -> { String id = q.getString("id"); if (Partes.de(id) == null || t.getCompound("hay").getInt(id) < 1) return; suma(p, id, -1); ItemStack s = ParteItem.hace(id, 1); if (!p.getInventory().add(s)) p.drop(s, false); suena(p, SoundEvents.ITEM_PICKUP, .8F); }
            case "suelta" -> suelta(p, "suelta");
            case "sigue", "queda" -> { Levantado v = DE.get(p.getUUID()); if (v != null) { v.quieto(q.getString("hace").equals("queda")); di(p, q.getString("hace")); } }
            case "pelea" -> { Levantado v = DE.get(p.getUUID()); if (v != null) { v.pelea = !v.pelea; if (!v.pelea) v.setTarget(null); di(p, v.pelea ? "pelea" : "nopelea"); } }
            case "llama" -> { Levantado v = DE.get(p.getUUID()); if (v != null) { v.quieto(false); v.teleportTo(p.getX(), p.getY(), p.getZ()); v.pixeles(30); } }
            case "forja" -> { String id = q.getString("id"); Partes.Parte x = Partes.de(id); if (x == null || !Partes.METAL.contains(x.criatura()) || Partes.trabaja(clase(p)) != Hecho.METAL || !taller(p)) { di(p, "taller"); return; } int c = 2 + x.puntos(); if (!paga(p, x.criatura().equals("cobre") ? Items.COPPER_INGOT : Items.IRON_INGOT, c)) { di(p, "falta", c); return; } suena(p, SoundEvents.ANVIL_USE, 1.2F); suma(p, id, 1); di(p, "forjada", x.nombre()); }
            case "copia" -> {
                ItemStack s = p.getMainHandItem(); if (Partes.trabaja(clase(p)) != Hecho.BLOQUE || !(s.getItem() instanceof BlockItem b) || !b.getBlock().defaultBlockState().isSolidRender(p.level(), p.blockPosition())) { di(p, "bloque"); return; }
                if (s.getCount() < 6 && !p.getAbilities().instabuild) { di(p, "bloques", 6); return; } if (!p.getAbilities().instabuild) s.shrink(6); t.putString("bloque", BuiltInRegistries.BLOCK.getKey(b.getBlock()).toString()); CompoundTag h = t.getCompound("hay"); for (String id : Partes.entera("bloque")) if (!id.isEmpty()) h.putInt(id, Math.min(99, h.getInt(id) + (id.endsWith("brazo") ? 1 : 1))); t.put("hay", h); Hilo.guarda(p, QUE, t); suena(p, SoundEvents.STONE_PLACE, .7F); di(p, "copiado", b.getBlock().getName());
            }
            default -> { }
        }
    }
    /** Cuantas veces esta puesta en otros lugares: un brazo no se usa dos veces. */
    private static int usa(String[] r, String id, int menos) { int n = 0; for (int i = 0; i < r.length; i++) if (i != menos && r[i].equals(id)) n++; return n; }
    private static boolean taller(ServerPlayer p) { return Mueble.cerca(p, Registro.MESA.get()) || Mueble.cerca(p, Registro.ALTAR.get()) || Mueble.cerca(p, Blocks.ANVIL) || Mueble.cerca(p, Blocks.SMITHING_TABLE); }
    private static boolean paga(ServerPlayer p, Item i, int n) { if (p.getAbilities().instabuild) return true; if (p.getInventory().countItem(i) < n) return false; p.getInventory().clearOrCountMatchingItems(s -> s.is(i), n, p.inventoryMenu.getCraftSlots()); return true; }

    private static void levanta(ServerPlayer p, CompoundTag t, String[] r) {
        Hecho h = hecho(p); if (h == null) { di(p, "clase"); return; } boolean vraal = Partes.trabaja(clase(p)) == null; if (t.contains("viva")) { di(p, "uno"); return; } if (!taller(p)) { di(p, "mesa"); return; }
        String falta = Partes.falta(r); if (falta != null) { di(p, "no." + falta); return; } CompoundTag hay = t.getCompound("hay"); Map<String, Integer> usa = new HashMap<>(); for (String s : r) if (!s.isEmpty()) usa.merge(s, 1, Integer::sum); Map<String, Integer> lleva = ParteItem.lleva(p); for (var e : usa.entrySet()) if (hay.getInt(e.getKey()) + lleva.getOrDefault(e.getKey(), 0) < e.getValue()) { di(p, "no.parte"); return; }
        int c = Partes.corazones(r); if (p.getMaxHealth() - c * 2 < 12 && !p.getAbilities().instabuild) { di(p, "no.corazones", c); return; }
        for (var e : usa.entrySet()) { int k = hay.getInt(e.getKey()) - e.getValue(); /* Primero las del libro; lo que falta, de encima. */ if (k < 0) ParteItem.quita(p, e.getKey(), -k); if (k <= 0) hay.remove(e.getKey()); else hay.putInt(e.getKey(), k); }
        CompoundTag v = new CompoundTag(); v.putString("receta", Partes.junta(r)); v.putInt("hecho", h.ordinal()); v.putString("bloque", t.getString("bloque")); v.putFloat("vida", vraal ? com.codecinis.pulso.Pulso.vida(r) : Partes.vida(r)); v.putBoolean("vraal", vraal); t.put("viva", v); t.put("hay", hay); Hilo.guarda(p, QUE, t);
        presta(p, c); pone(p, v); suena(p, switch (h) { case METAL -> SoundEvents.ANVIL_LAND; case SOMBRA -> SoundEvents.SOUL_ESCAPE; case LUZ -> SoundEvents.BEACON_ACTIVATE; case BLOQUE -> SoundEvents.STONE_PLACE; default -> SoundEvents.ZOMBIE_VILLAGER_CONVERTED; }, .8F); di(p, "listo", c); if (vraal) com.codecinis.pulso.Pulso.ofrece(p);
    }
    private static void presta(ServerPlayer p, int c) { AttributeInstance a = p.getAttribute(Attributes.MAX_HEALTH); a.removeModifier(PRESTA); if (c > 0) a.addTransientModifier(new AttributeModifier(PRESTA, "codecinis presta", -2 * c, AttributeModifier.Operation.ADDITION)); if (p.getHealth() > p.getMaxHealth()) p.setHealth(p.getMaxHealth()); com.codecinis.pulso.Pulso.cambia(p); }
    /** Medios corazones que lleva el cuerpo que camina. */ public static int prestados(ServerPlayer p) { AttributeModifier m = p.getAttribute(Attributes.MAX_HEALTH).getModifier(PRESTA); return m == null ? 0 : (int) -m.getAmount(); }
    private static void pone(ServerPlayer p, CompoundTag v) {
        Levantado x = Registro.LEVANTADO.get().create(p.level()); if (x == null) return; x.arma(p, Partes.separa(v.getString("receta")), Hecho.values()[v.getInt("hecho")], v.getString("bloque"), v.getFloat("vida")); if (v.getBoolean("vraal")) { x.getAttribute(Attributes.MAX_HEALTH).setBaseValue(com.codecinis.pulso.Pulso.vida(x.receta())); x.setHealth(Math.max(1, v.getFloat("vida"))); } if (!v.getString("nombre").isEmpty()) x.setCustomName(Component.literal(v.getString("nombre"))); net.minecraft.world.phys.Vec3 m = p.getLookAngle().multiply(1, 0, 1).normalize().scale(1.8);
        x.moveTo(p.getX() + m.x, p.getY(), p.getZ() + m.z, p.getYRot() + 180, 0); if (!p.level().noCollision(x)) x.moveTo(p.getX(), p.getY(), p.getZ(), p.getYRot(), 0); p.level().addFreshEntity(x); x.pixeles(60); DE.put(p.getUUID(), x);
    }
    private static void vuelven(ServerPlayer p, @Nullable String menos) { CompoundTag t = lee(p), v = t.getCompound("viva"), h = t.getCompound("hay"); boolean ya = menos == null; for (String s : Partes.separa(v.getString("receta"))) { if (s.isEmpty()) continue; if (!ya && s.equals(menos)) { ya = true; continue; } h.putInt(s, h.getInt(s) + 1); } t.put("hay", h); t.remove("viva"); Hilo.guarda(p, QUE, t); presta(p, 0); }
    static void suelta(ServerPlayer p, String dice) { if (!lee(p).contains("viva")) return; Levantado v = DE.remove(p.getUUID()); if (v != null) { v.pixeles(50); v.discard(); } vuelven(p, null); suena(p, SoundEvents.SKELETON_STEP, .6F); di(p, dice); cuenta(p); }
    /** Cayo en una pelea: se pierde una parte y las demas vuelven. */
    static void cae(ServerPlayer p, Levantado v) { if (DE.get(p.getUUID()) != v) return; DE.remove(p.getUUID()); List<String> l = new ArrayList<>(); for (String s : v.receta()) if (!s.isEmpty()) l.add(s); String m = l.get(v.getRandom().nextInt(l.size())); vuelven(p, m); di(p, "cayo", Partes.de(m).nombre()); cuenta(p); }
    static void anota(ServerPlayer p, Levantado v) { CompoundTag t = lee(p); if (!t.contains("viva")) { v.discard(); return; } CompoundTag x = t.getCompound("viva"); if (Math.abs(x.getFloat("vida") - v.getHealth()) < .5F) return; x.putFloat("vida", v.getHealth()); t.put("viva", x); Hilo.guarda(p, QUE, t); cuenta(p); }

    @SubscribeEvent public static void alPasar(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || e.player.tickCount % 40 != 20 || !(e.player instanceof ServerPlayer p) || !p.isAlive() || p.isSpectator()) return;
        CompoundTag t = lee(p); if (!t.contains("viva")) return; CompoundTag v = t.getCompound("viva"); if (p.getAttribute(Attributes.MAX_HEALTH).getModifier(PRESTA) == null) presta(p, Partes.corazones(Partes.separa(v.getString("receta"))));
        // Otra clase no sostiene ese cuerpo.
        if (Partes.trabaja(clase(p)) == null && !(v.getBoolean("vraal") && com.codecinis.pulso.Pulso.tiene(p))) { suelta(p, "clase"); return; } Levantado x = DE.get(p.getUUID()); if (x != null && x.isAlive() && x.level() == p.level() && !x.isRemoved()) return; if (x != null) x.discard(); pone(p, v); cuenta(p);
    }
    @SubscribeEvent public static void alEntrar(PlayerEvent.PlayerLoggedInEvent e) { if (e.getEntity() instanceof ServerPlayer p) cuenta(p); }
    @SubscribeEvent public static void alSalir(PlayerEvent.PlayerLoggedOutEvent e) { Levantado v = DE.remove(e.getEntity().getUUID()); if (v != null) v.discard(); }

    /** El cuerpo vencido queda en el suelo, o su sombra pasa a quien vencio, segun con que trabaje. */
    @SubscribeEvent(priority = EventPriority.LOW) public static void alMorir(LivingDeathEvent e) {
        LivingEntity q = e.getEntity(); if (q instanceof ServerPlayer p) { suelta(p, "caes"); return; } if (com.codecinis.core.Edicion.hay()) return; if (q.level().isClientSide || !(e.getSource().getEntity() instanceof ServerPlayer p)) return;
        ResourceLocation k = BuiltInRegistries.ENTITY_TYPE.getKey(q.getType()); if (!k.getNamespace().equals("minecraft") || !(q instanceof net.minecraft.world.entity.monster.Enemy) || !Partes.hay(k.getPath()) || q.isBaby()) return;
        if (!Partes.corta(clase(p))) { Hecho h = Partes.trabaja(clase(p)); if (h != Hecho.SOMBRA && h != Hecho.LUZ || q.getRandom().nextInt(5) > 2) return; List<String> l = new ArrayList<>(); for (String s : Partes.entera(k.getPath())) if (!s.isEmpty()) l.add(s); String id = l.get(q.getRandom().nextInt(l.size())); suma(p, id, 1); di(p, h == Hecho.SOMBRA ? "sombra" : "marca", Partes.de(id).nombre()); suena(p, h == Hecho.SOMBRA ? SoundEvents.SOUL_ESCAPE : SoundEvents.AMETHYST_BLOCK_CHIME, 1); return; }
        List<Cadaver> hay = q.level().getEntitiesOfClass(Cadaver.class, q.getBoundingBox().inflate(48)); if (hay.size() >= 8) hay.stream().max(Comparator.comparingInt(c -> c.tickCount)).ifPresent(Entity::discard);
        Cadaver c = Registro.CADAVER.get().create(q.level()); if (c != null) { c.de(k.getPath(), q); q.level().addFreshEntity(c); }
    }
}
