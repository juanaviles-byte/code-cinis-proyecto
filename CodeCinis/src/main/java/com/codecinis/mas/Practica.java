package com.codecinis.mas;

import com.codecinis.hilo.Hilo;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.*;
import net.minecraft.server.level.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;

/** Lo que las lecciones necesitan de cada oficio: mirar como va, y hacerlo una vez para mostrarlo. No cambia ninguna regla. */
public final class Practica {
    private Practica() { }
    /** Hace algo con ese objeto en la mano y devuelve lo que habia. */
    public static void con(ServerPlayer p, ItemStack s, Runnable r) { int i = p.getInventory().selected; ItemStack antes = p.getInventory().getItem(i); p.getInventory().setItem(i, s); try { r.run(); } finally { p.getInventory().setItem(i, antes); } }

    // ------------------------------------------------------------------ el caldero
    public static boolean echa(ServerPlayer p, BlockPos b, ItemStack s) { boolean[] si = {false}; con(p, s, () -> si[0] = Alquimia.usa(p, b)); p.swing(InteractionHand.MAIN_HAND, true); return si[0]; }
    public static void revuelve(ServerPlayer p, BlockPos b) { Alquimia.revuelve(p, b); p.swing(InteractionHand.MAIN_HAND, true); }
    private static CompoundTag caldo(ServerLevel l, BlockPos b) { return Alquimia.Calderos.de(l).son.get(b.asLong()); }
    public static int cosas(ServerLevel l, BlockPos b) { CompoundTag c = caldo(l, b); return c == null ? 0 : c.getInt("cosas"); }
    /** Veces que se revolvio a tiempo. */
    public static int aTiempo(ServerLevel l, BlockPos b) { CompoundTag c = caldo(l, b); return c == null ? 0 : c.getInt("bien"); }
    public static void vacia(ServerLevel l, BlockPos b) { Alquimia.Calderos c = Alquimia.Calderos.de(l); c.son.remove(b.asLong()); c.setDirty(); l.setBlock(b, Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, 3), 3); }
    public static boolean esBrebaje(ItemStack s) { return s.is(Registro.BREBAJE.get()); }

    // ------------------------------------------------------------------ cartas, arcanos y partes
    public static ItemStack carta(int n) { return new ItemStack(Registro.CARTA.get(), n); }
    public static int cartas(ServerPlayer p) { CompoundTag h = Hilo.lee(p, "cartas").getCompound("hay"); int n = 0; for (String k : h.getAllKeys()) n += h.getInt(k); return n; }
    public static int enMazo(ServerPlayer p) { return Hilo.lee(p, "cartas").getList("saco", Tag.TAG_STRING).size(); }
    /** Una Deuda chica para aprender a pagarla, y el dia sin gastar. */
    public static void debe(ServerPlayer p, int n) { p.getCapability(com.codecinis.core.PlayerDataEvents.DATA).ifPresent(d -> d.setDebt(n, d.debtExpiry())); var todo = com.codecinis.core.CodeCinisColecciones.get(p.server); var e = todo.of(p.getUUID()); int hoy = com.codecinis.memoria.Memoria.dia(p.server); e.addPaidDebt(hoy, -e.paidDebt(hoy)); todo.setDirty(); com.codecinis.book.BookSync.send(p); }
    public static int duelos(ServerPlayer p) { CompoundTag t = Hilo.lee(p, "cartas"); return t.getInt("ganados") + t.getInt("perdidos"); }
    public static Block altar() { return Registro.ALTAR.get(); }
    public static Block mesa() { return Registro.MESA.get(); }
    public static boolean arcano(ServerPlayer p) { return Hilo.lee(p, "arcano").contains("n"); }
    /** Para poder repetir la leccion el mismo dia. */
    public static void olvidaArcano(ServerPlayer p) { CompoundTag t = Hilo.lee(p, "arcano"); t.remove("n"); Hilo.guarda(p, "arcano", t); Arcanos.pone(p); Arcanos.cuenta(p); }
    public static int partes(ServerPlayer p) { CompoundTag h = Hilo.lee(p, "partes").getCompound("hay"); int n = 0; for (String k : h.getAllKeys()) n += h.getInt(k); return n; }
    public static int partesEncima(ServerPlayer p) { return ParteItem.lleva(p).values().stream().mapToInt(Integer::intValue).sum(); }
    public static void cadaver(ServerPlayer p, LivingEntity q, String criatura) { Cadaver c = Registro.CADAVER.get().create(p.level()); if (c == null) return; c.de(criatura, q); p.level().addFreshEntity(c); }
    public static boolean esCadaver(net.minecraft.world.entity.Entity q) { return q instanceof Cadaver; }

    // ------------------------------------------------------------------ el arma y el herrero
    public static boolean tratada(ItemStack s) { return Herreria.lee(s) >= 0; }
    public static void herrero(ServerPlayer p, Villager v) { Pueblos.herrero(p, v); }

    // ------------------------------------------------------------------ marcas y materia
    public static int marcas(ServerPlayer p) { return Hilo.lee(p, "viajes").getList("son", Tag.TAG_COMPOUND).size(); }
    public static void olvidaMarcas(ServerPlayer p) { CompoundTag t = Hilo.lee(p, "viajes"); t.put("son", new ListTag()); Hilo.guarda(p, "viajes", t); Viajes.cuenta(p); }
    public static BlockState materia(int tipo, int capas) { return Materia.hay(Materia.Tipo.values()[tipo], capas); }
    public static boolean esMateria(BlockState s, int tipo) { return Materia.es(s, Materia.Tipo.values()[tipo]); }
    public static ItemStack materiaEnMano(int tipo, int n) { return new ItemStack(Registro.MATERIA.get(tipo).get(), n); }
}
