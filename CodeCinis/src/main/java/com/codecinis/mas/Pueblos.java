package com.codecinis.mas;

import com.codecinis.core.*;
import com.codecinis.core.duelo.Naipes;
import com.codecinis.core.herreria.*;
import com.codecinis.hilo.Hilo;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.*;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.npc.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.*;
import net.minecraftforge.eventbus.api.*;

/** La gente de los pueblos: cuales conociste, que te encargan y que hace un herrero con tu arma. */
public final class Pueblos {
    static final String QUE = "pueblos"; public static final List<String[]> SON = Naipes.lee("pueblos.txt", 7), ENCARGOS = Naipes.lee("encargos.txt", 5);
    private static final Map<UUID, String> EN = new HashMap<>();
    private Pueblos() { }
    private static CodeCinisPlayerData d(ServerPlayer p) { return p.getCapability(PlayerDataEvents.DATA).orElse(null); }
    private static int clase(ServerPlayer p) { return d(p) == null ? -1 : com.codecinis.viva.Lista.hermana(d(p).archetype()); }
    public static String[] de(String id) { for (String[] s : SON) if (s[0].equals(id)) return s; return null; }
    private static ResourceKey<Structure> clave(String[] s) { return ResourceKey.create(Registries.STRUCTURE, new ResourceLocation(s[1])); }
    private static void di(ServerPlayer p, String c, Object... con) { p.displayClientMessage(Component.translatable("codecinis.pueblos." + c, con), true); }
    private static boolean suyo(ServerPlayer p, String[] s) { return Arrays.asList(s[5].split(",")).contains(String.valueOf(clase(p))); }
    private static long dia(ServerPlayer p) { return com.codecinis.memoria.Memoria.dia(p.server); }

    static void conecta() { Hilo.atiende(QUE, (p, t) -> { switch (t.getString("hace")) { case "toma" -> toma(p); case "deja" -> { CompoundTag x = Hilo.lee(p, QUE), y = x.getCompound("encargo"); if (!y.isEmpty()) com.codecinis.camino.Sucesos.rompe(p, y.getString("en") + y.getInt("n"), aPrueba(p, y)); x.remove("encargo"); Hilo.guarda(p, QUE, x); } case "entrega" -> entrega(p); case "ir" -> ir(p, t.getString("id")); case "herrero" -> { if (p.serverLevel().getEntity(t.getInt("ser")) instanceof Villager v && v.distanceToSqr(p) < 36) herrero(p, v); } default -> { } } cuenta(p); }); }

    /** El pueblo donde esta parado, o nulo. */
    private static String[] aqui(ServerPlayer p) { var m = p.serverLevel().structureManager(); BlockPos b = p.blockPosition(); for (String[] s : SON) { Structure e = p.serverLevel().registryAccess().registryOrThrow(Registries.STRUCTURE).get(clave(s)); if (e != null && m.getStructureAt(b, e).isValid()) return s; } return null; }
    @SubscribeEvent public static void alPasar(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p) || p.tickCount % 40 != 7) return; String[] s = aqui(p); String antes = EN.get(p.getUUID()); if (s == null) { EN.remove(p.getUUID()); return; } if (s[0].equals(antes)) return; EN.put(p.getUUID(), s[0]);
        CompoundTag t = Hilo.lee(p, QUE), v = t.getCompound("vistos"), q = v.getCompound(s[0]); boolean nuevo = !v.contains(s[0]); if (nuevo) q.putLong("dia", dia(p)); if (q.getLong("ultimo") != dia(p) || nuevo) { q.putInt("veces", q.getInt("veces") + 1); q.putLong("ultimo", dia(p)); } v.put(s[0], q); t.put("vistos", v); Hilo.guarda(p, QUE, t); di(p, nuevo ? "llegas" : "vuelves", s[2]); if (nuevo) { p.level().playSound(null, p.blockPosition(), SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, .6F, 1.2F); p.giveExperiencePoints(15); } cuenta(p);
    }

    // ------------------------------------------------------------------ encargos

    /** Uno a la vez y uno al dia por pueblo. */
    private static void toma(ServerPlayer p) { String[] s = aqui(p); if (s == null) { di(p, "lejos"); return; } CompoundTag t = Hilo.lee(p, QUE); if (t.contains("encargo")) { di(p, "ya"); return; } CompoundTag q = t.getCompound("vistos").getCompound(s[0]); if (q.contains("encargo") && q.getLong("encargo") == dia(p)) { di(p, "manana"); return; } List<Integer> l = new ArrayList<>(); for (int i = 0; i < ENCARGOS.size(); i++) if (ENCARGOS.get(i)[0].equals(s[0]) || ENCARGOS.get(i)[0].equals("*")) l.add(i); CompoundTag x = new CompoundTag(); x.putString("en", s[0]); x.putInt("n", l.get(p.getRandom().nextInt(l.size()))); x.putLong("dia", dia(p)); t.put("encargo", x); Hilo.guarda(p, QUE, t); di(p, "tomado", ENCARGOS.get(x.getInt("n"))[4]); p.level().playSound(null, p.blockPosition(), SoundEvents.VILLAGER_YES, SoundSource.PLAYERS, .8F, 1); }
    /** Pasó por una pelea y duró al menos un día. */
    private static boolean aPrueba(ServerPlayer p, CompoundTag x) { return x.getBoolean("prueba") && x.contains("dia") && dia(p) > x.getLong("dia"); }
    /** Lo hirieron con un encargo encima. Se anota una vez por encargo. */
    public static void aPrueba(ServerPlayer p) { CompoundTag t = Hilo.lee(p, QUE), x = t.getCompound("encargo"); if (x.isEmpty() || x.getBoolean("prueba")) return; x.putBoolean("prueba", true); t.put("encargo", x); Hilo.guarda(p, QUE, t); }
    private static void entrega(ServerPlayer p) {
        CompoundTag t = Hilo.lee(p, QUE), x = t.getCompound("encargo"); String[] s = aqui(p); if (x.isEmpty()) return; if (s == null || !s[0].equals(x.getString("en"))) { di(p, "alli", de(x.getString("en")) == null ? "" : de(x.getString("en"))[2]); return; } String[] e = ENCARGOS.get(Math.floorMod(x.getInt("n"), ENCARGOS.size())); int n = Integer.parseInt(e[3]);
        if (e[1].equals("trae")) { Item i = BuiltInRegistries.ITEM.get(new ResourceLocation(e[2])); if (p.getInventory().countItem(i) < n) { di(p, "falta", p.getInventory().countItem(i), n); return; } p.getInventory().clearOrCountMatchingItems(k -> k.is(i), n, p.inventoryMenu.getCraftSlots()); } else if (x.getInt("van") < n) { di(p, "falta", x.getInt("van"), n); return; }
        com.codecinis.camino.Sucesos.cumple(p, x.getString("en") + x.getInt("n"), !x.contains("dia") || x.getLong("dia") == dia(p), aPrueba(p, x)); com.codecinis.mascara.MarcasVivas.cumple(p); com.codecinis.magic.Pago.acto(p, com.codecinis.magic.Pago.PALABRA); t.remove("encargo"); CompoundTag v = t.getCompound("vistos"), q = v.getCompound(s[0]); q.putInt("hechos", q.getInt("hechos") + 1); q.putLong("encargo", dia(p)); v.put(s[0], q); t.put("vistos", v); Hilo.guarda(p, QUE, t); int k = suyo(p, s) ? 2 : 1; da(p, new ItemStack(Items.EMERALD, 3 * k)); da(p, new ItemStack(BuiltInRegistries.ITEM.get(new ResourceLocation(s[6])), k)); if (q.getInt("hechos") % 2 == 1) da(p, new ItemStack(Registro.CARTA.get())); p.giveExperiencePoints(20); di(p, "hecho", s[2]); p.level().playSound(null, p.blockPosition(), SoundEvents.VILLAGER_CELEBRATE, SoundSource.PLAYERS, 1, 1);
    }
    private static void da(ServerPlayer p, ItemStack s) { if (!p.getInventory().add(s)) p.drop(s, false); }
    @SubscribeEvent public static void alMorir(LivingDeathEvent e) { if (!(e.getSource().getEntity() instanceof ServerPlayer p)) return; CompoundTag t = Hilo.lee(p, QUE); if (!t.contains("encargo")) return; CompoundTag x = t.getCompound("encargo"); String[] q = ENCARGOS.get(Math.floorMod(x.getInt("n"), ENCARGOS.size())); int n = Integer.parseInt(q[3]); if (!q[1].equals("vence") || x.getInt("van") >= n || !EntityType.getKey(e.getEntity().getType()).toString().equals(q[2])) return; x.putInt("van", x.getInt("van") + 1); t.put("encargo", x); Hilo.guarda(p, QUE, t); di(p, "van", x.getInt("van"), n); cuenta(p); }

    // ------------------------------------------------------------------ el herrero

    public static boolean esHerrero(net.minecraft.world.entity.Entity q) { return q instanceof Villager v && !v.isBaby() && (v.getVillagerData().getProfession() == VillagerProfession.WEAPONSMITH || v.getVillagerData().getProfession() == VillagerProfession.TOOLSMITH || v.getVillagerData().getProfession() == VillagerProfession.ARMORER); }
    /** Le deja el arma como nueva y con el trato de tu clase, con el mineral que lleves. En Los herreros, a mitad de precio. */
    public static void herrero(ServerPlayer p, Villager v) {
        ItemStack s = p.getMainHandItem(); if (!esHerrero(v) || !Herreria.arma(s)) return; int trato = Herreria.tratoDe(clase(p)), m = -1; if (trato == Trato.NINGUNO) { di(p, "sinclase"); return; } for (ItemStack x : p.getInventory().items) if (x != s && !x.is(Items.EMERALD) && Herreria.mineral(x) >= 0 && x.getCount() >= Herreria.cuesta(Herreria.mineral(x)) && (m < 0 || Sintonia.cuenta(clase(p), Herreria.mineral(x)) > Sintonia.cuenta(clase(p), m))) m = Herreria.mineral(x); if (m < 0) { di(p, "sinmineral"); return; } CompoundTag tiene = s.hasTag() ? s.getTag().getCompound(Herreria.TRATO) : new CompoundTag(); if (!s.isDamaged() && tiene.contains("m") && tiene.getInt("m") == m && tiene.getInt("t") == trato) { di(p, "yaesta"); return; }
        String[] a = aqui(p); int paga = a != null && a[0].equals("herreros") ? 2 : 4; boolean libre = p.getAbilities().instabuild; if (!libre && p.getInventory().countItem(Items.EMERALD) < paga) { di(p, "esmeraldas", paga); return; } if (!libre) { p.getInventory().clearOrCountMatchingItems(x -> x.is(Items.EMERALD), paga, p.inventoryMenu.getCraftSlots()); int c = Herreria.cuesta(m); for (ItemStack x : p.getInventory().items) if (c > 0 && x != s && Herreria.mineral(x) == m) { int k = Math.min(c, x.getCount()); x.shrink(k); c -= k; } }
        s.setDamageValue(0); Herreria.pone(s, m, trato); com.codecinis.aprende.Aprende.hizo(p, "herrero"); v.swing(InteractionHand.MAIN_HAND, true); v.getLookControl().setLookAt(p); Herreria.granos(p, v, m, trato); p.level().playSound(null, v.blockPosition(), SoundEvents.SMITHING_TABLE_USE, SoundSource.NEUTRAL, 1, .9F); p.level().playSound(null, v.blockPosition(), SoundEvents.VILLAGER_WORK_WEAPONSMITH, SoundSource.NEUTRAL, 1, 1); di(p, libre ? "herrero" : "herrero.cobra", Component.translatable("codecinis.trato." + Trato.CLAVE[trato]), Component.translatable("codecinis.metal." + Mineral.clave(m)), paga, Herreria.cuesta(m));
    }
    @SubscribeEvent(priority = EventPriority.HIGH) public static void alUsar(PlayerInteractEvent.EntityInteract e) { if (e.getHand() != InteractionHand.MAIN_HAND || !e.getEntity().isShiftKeyDown() || !esHerrero(e.getTarget()) || !Herreria.arma(e.getItemStack())) return; if (e.getEntity() instanceof ServerPlayer p) herrero(p, (Villager) e.getTarget()); e.setCanceled(true); e.setCancellationResult(net.minecraft.world.InteractionResult.SUCCESS); }

    // ------------------------------------------------------------------ ir, solo donde todo es gratis

    private static void ir(ServerPlayer p, String id) {
        String[] s = de(id); if (s == null || !DesdeCero.regala(p.server)) return; ServerLevel l = p.server.overworld(); var r = l.registryAccess().registryOrThrow(Registries.STRUCTURE); var h = r.getHolder(clave(s)); if (h.isEmpty()) return; var q = l.getChunkSource().getGenerator().findNearestMapStructure(l, HolderSet.direct(h.get()), p.blockPosition(), 60, false); if (q == null) { di(p, "nohay", s[2]); return; }
        BlockPos b = q.getFirst(); l.getChunk(b); BlockPos hondo = null; for (int lejos : new int[] {20, 44, 400}) if (hondo == null) hondo = dentro(l, b, h.get().value(), lejos); if (hondo != null) { p.teleportTo(l, hondo.getX() + .5, hondo.getY(), hondo.getZ() + .5, p.getYRot(), 5); return; } int y = l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, b.getX() + 8, b.getZ() + 8); p.teleportTo(l, b.getX() + 8.5, y + 1, b.getZ() + 8.5, p.getYRot(), 10); p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.SLOW_FALLING, 200, 0, false, false));
    }

    static void cuenta(ServerPlayer p) {
        CompoundTag t = Hilo.lee(p, QUE); String[] s = aqui(p); t.putString("aqui", s == null ? "" : s[0]); t.putBoolean("libre", DesdeCero.regala(p.server)); t.putInt("clase", clase(p)); CompoundTag f = com.codecinis.aldeas.Ficha.de(p); if (!f.isEmpty()) { t.put("aldea", f); if (s != null) { CompoundTag v = t.getCompound("vistos"), q = v.getCompound(s[0]); if (v.contains(s[0]) && !Arrays.equals(q.getIntArray("como"), f.getIntArray("nivel"))) { q.putIntArray("como", f.getIntArray("nivel")); v.put(s[0], q); CompoundTag g = Hilo.lee(p, QUE); g.put("vistos", v.copy()); Hilo.guarda(p, QUE, g); } } } if (t.contains("encargo")) { CompoundTag x = t.getCompound("encargo"); String[] e = ENCARGOS.get(Math.floorMod(x.getInt("n"), ENCARGOS.size())); if (e[1].equals("trae")) x.putInt("van", Math.min(Integer.parseInt(e[3]), p.getInventory().countItem(BuiltInRegistries.ITEM.get(new ResourceLocation(e[2]))))); t.put("encargo", x); } Hilo.a(p, QUE, t);
    }
    @SubscribeEvent public static void alEntrar(PlayerEvent.PlayerLoggedInEvent e) { if (e.getEntity() instanceof ServerPlayer p) cuenta(p); }
    @SubscribeEvent public static void alSalir(PlayerEvent.PlayerLoggedOutEvent e) { EN.remove(e.getEntity().getUUID()); }

    /** Un lugar donde pararse adentro de un pueblo que esta bajo tierra; nulo si esta a la vista. */
    @org.jetbrains.annotations.Nullable private static BlockPos dentro(ServerLevel l, BlockPos b, net.minecraft.world.level.levelgen.structure.Structure e, int cerca) {
        var x = l.structureManager().getStartForStructure(net.minecraft.core.SectionPos.of(b), e, l.getChunk(b)); if (x == null || !x.isValid()) return null; var todo = x.getBoundingBox(); int alto = l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, b.getX() + 8, b.getZ() + 8);
        // Casi todo abajo: se entra. A la vista: se llega a lo firme mas cercano al medio, nunca al agua.
        // Solo las casas de alrededor del centro: mirar todas haria nacer el pueblo entero de una vez.
        var piezas = x.getPieces().stream().filter(z -> z.getBoundingBox().getCenter().distSqr(new BlockPos(b.getX() + 8, z.getBoundingBox().getCenter().getY(), b.getZ() + 8)) < cerca * cerca).toList(); int abajo = 0; for (var pieza : piezas) if (pieza.getBoundingBox().getCenter().getY() < l.getHeight(Heightmap.Types.OCEAN_FLOOR, pieza.getBoundingBox().getCenter().getX(), pieza.getBoundingBox().getCenter().getZ()) - 5) abajo++;
        boolean hondo = abajo * 2 > piezas.size() || todo.maxY() < alto - 2; BlockPos medio = new BlockPos(b.getX() + 8, alto, b.getZ() + 8), mejor = null; double gana = Double.MAX_VALUE;
        for (var pieza : piezas) { var c = pieza.getBoundingBox(); BlockPos m = c.getCenter(); int lejos = Math.min(7, Math.min(c.getXSpan(), c.getZSpan()) / 2);
            for (int r = 0; r <= lejos; r += 1) for (int i = -r; i <= r; i++) for (int k = -r; k <= r; k++) { if (Math.max(Math.abs(i), Math.abs(k)) != r) continue; int X = m.getX() + i, Z = m.getZ() + k, techo = l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, X, Z);
                for (int y = hondo ? c.minY() + 1 : techo; y < (hondo ? Math.min(c.maxY(), techo - 4) : techo + 1); y++) { BlockPos q = new BlockPos(X, y, Z); if (!l.getBlockState(q).isAir() || !l.getBlockState(q.above()).isAir() || !l.getBlockState(q.below()).isFaceSturdy(l, q.below(), net.minecraft.core.Direction.UP) || !l.getFluidState(q.below()).isEmpty()) continue; double d = medio.distToCenterSqr(X, medio.getY(), Z); if (d < gana) { gana = d; mejor = q; } } } }
        return mejor;
    }
}
