package com.codecinis.aprende;

import com.codecinis.core.*;
import com.codecinis.manos.Manos;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket;
import net.minecraft.server.level.*;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Alguien aprendiendo: en que leccion va, que lleva hecho y lo que se puso en el mundo para el. */
public final class Ses {
    static final String DE_PRACTICA = "codecinis_practica";
    public final ServerPlayer p; final Aprende m;
    @Nullable Leccion lec; int paso; long desde; boolean listo; long listoEn;
    /** Lo que cuenta en este paso, y lo que el juego del jugador dice que tiene delante. */
    private final Map<String, Integer> n = new HashMap<>(); final Set<String> ve = new HashSet<>();
    final List<Entity> seres = new ArrayList<>(); final Map<BlockPos, BlockState> puse = new LinkedHashMap<>();
    Vec3 centro = Vec3.ZERO; float yaw; int mantiene; boolean solto = true;
    /** Para lo que cada leccion necesite recordar entre sus pasos. */ public final Map<String, Object> guarda = new HashMap<>();
    String dicho = "";
    /** Lo prestado para la leccion: al terminar vuelve, para que la barra no se llene. */ private final Map<net.minecraft.world.item.Item, Integer> prestado = new LinkedHashMap<>();
    Ses(ServerPlayer p, Aprende m) { this.p = p; this.m = m; }

    public ServerLevel l() { return p.serverLevel(); }
    public long t() { return l().getGameTime() - desde; }
    /** Un lugar visto desde la estacion: tantos pasos adelante y tantos a la derecha. */
    public Vec3 en(double f, double r) { float a = yaw * Mth.DEG_TO_RAD; double fx = -Mth.sin(a), fz = Mth.cos(a); return centro.add(fx * f - fz * r, 0, fz * f + fx * r); }
    public BlockPos bloque(double f, double r, int y) { return BlockPos.containing(en(f, r)).above(y); }

    // ------------------------------------------------------------------ contar
    public int va(String k) { return n.getOrDefault(k, 0); }
    public void suma(String k, int cuanto) { n.merge(k, cuanto, Integer::sum); }
    void borraCuenta() { n.clear(); }
    /** Lo que el juego del jugador muestra: «libro», «pagina:caminos», «par:1». */
    public int ve(String k) { return ve.contains(k) || va("ve:" + k) > 0 ? 1 : 0; }

    // ------------------------------------------------------------------ poner y sacar
    public LivingEntity enemigo(EntityType<? extends Mob> t, double f, double r, boolean quieto) {
        Mob q = t.create(l()); if (q == null) return p; Vec3 v = en(f, r); q.moveTo(v.x, v.y, v.z, yaw + 180, 0); q.setYHeadRot(yaw + 180); q.setYBodyRot(yaw + 180); q.setPersistenceRequired(); q.getPersistentData().putBoolean(DE_PRACTICA, true);
        q.setCanPickUpLoot(false); if (quieto) q.setNoAi(true); else q.setTarget(p); if (q instanceof net.minecraft.world.entity.monster.Zombie z) z.setBaby(false);
        /* con algo en la cabeza no se queman de dia */ if (q.getMobType() == MobType.UNDEAD) q.setItemSlot(EquipmentSlot.HEAD, new ItemStack(net.minecraft.world.item.Items.STONE_BUTTON)); l().addFreshEntity(q); seres.add(q); Aprende.brillo(l(), v, 1); return q;
    }
    public Entity pone(Entity e, double f, double r) { Vec3 v = en(f, r); e.moveTo(v.x, v.y, v.z, yaw + 180, 0); e.getPersistentData().putBoolean(DE_PRACTICA, true); if (e instanceof Mob q) q.setPersistenceRequired(); l().addFreshEntity(e); seres.add(e); return e; }
    /** Pone un bloque y recuerda lo que habia. */
    public void pone(BlockPos b, BlockState s) { puse.putIfAbsent(b.immutable(), l().getBlockState(b)); l().setBlock(b, s, 3); }
    public long vivos() { return seres.stream().filter(e -> e instanceof LivingEntity q && !(e instanceof net.minecraft.world.entity.npc.Villager) && q.isAlive() && !q.isRemoved()).count(); }
    void limpia() { for (Entity e : seres) if (!e.isRemoved()) e.discard(); seres.clear(); }
    void repone() { for (var e : puse.entrySet()) l().setBlock(e.getKey(), e.getValue(), 3); puse.clear(); }
    public void da(ItemStack s) { if (!p.getInventory().add(s)) p.drop(s, false); p.containerMenu.broadcastChanges(); }
    /** Le deja esa cantidad, sin juntar de mas. */
    public void ten(ItemStack s) { int hay = 0; for (ItemStack x : p.getInventory().items) if (ItemStack.isSameItemSameTags(x, s)) hay += x.getCount(); if (hay < s.getCount()) { s.setCount(s.getCount() - hay); prestado.merge(s.getItem(), s.getCount(), Integer::sum); da(s); } }
    void devuelve() { for (var e : prestado.entrySet()) { int f = e.getValue(); for (int k = 0; k < p.getInventory().getContainerSize() && f > 0; k++) { ItemStack x = p.getInventory().getItem(k); if (x.is(e.getKey())) { int q = Math.min(f, x.getCount()); x.shrink(q); f -= q; } } } prestado.clear(); p.containerMenu.broadcastChanges(); }

    // ------------------------------------------------------------------ quien juega
    public CodeCinisPlayerData d() { return p.getCapability(PlayerDataEvents.DATA).orElseThrow(IllegalStateException::new); }
    public int clase() { return d().archetype(); }
    public int brasa() { return d().emberAt(l().getGameTime()); }
    public void brasa(int cuanta) { d().setEmber(cuanta, l().getGameTime()); com.codecinis.book.BookSync.send(p); }
    /** Deja a la vista el par que empieza con Chispa: cada clase ordena su libro a su manera. */
    public void chispa() { int c = com.codecinis.core.data.Definitions.PAGES.all().stream().filter(x -> x.effect().map(e -> e.getPath().equals("chispa")).orElse(false)).mapToInt(x -> x.index()).findFirst().orElse(0); for (int k = 0; k < CodeCinisPlayerData.BOOKMARK_PAIRS; k++) if (d().bookmark(k, false) == c) { d().setOpenPair(k); com.codecinis.book.BookSync.send(p); return; } }
    public void lleno() { p.setHealth(p.getMaxHealth()); p.getFoodData().setFoodLevel(20); p.getFoodData().setSaturation(5); p.clearFire(); brasa(100); }
    /** La mano libre: con el instrumento de su clase o sin nada. */
    public void manoLibre() { Inventory i = p.getInventory(); /* si lo tiene a mano, primero su instrumento */ if (clase() == 3) for (int k = 0; k < 9; k++) if (i.getItem(k).is(Manos.suyo(3).getItem())) { elige(k); return; } for (int k = 0; k < 9; k++) if (Manos.libre(i.getItem(k))) { elige(k); return; } }
    /** Nada en la mano, ni siquiera el instrumento. */ public void manoVacia() { for (int k = 0; k < 9; k++) if (p.getInventory().getItem(k).isEmpty()) { elige(k); return; } }
    public void enMano(net.minecraft.world.item.Item que) { Inventory i = p.getInventory(); for (int k = 0; k < 9; k++) if (i.getItem(k).is(que)) { elige(k); return; }
        /* si la barra esta llena, cambia de lugar con algo que no sea su instrumento */ for (int k = 9; k < i.items.size(); k++) if (i.getItem(k).is(que)) for (int d = 8; d >= 0; d--) if (!Manos.es(i.getItem(d))) { ItemStack x = i.getItem(d); i.setItem(d, i.getItem(k)); i.setItem(k, x); p.containerMenu.broadcastChanges(); elige(d); return; } }
    private void elige(int k) { p.getInventory().selected = k; p.connection.send(new ClientboundSetCarriedItemPacket(k)); }
    /** Gira de a poco la vista hacia ese punto. Se llama en cada tick mientras se muestra algo. */
    public void mira(Vec3 a) {
        Vec3 o = p.getEyePosition(), v = a.subtract(o); double h = Math.sqrt(v.x * v.x + v.z * v.z); float y = (float) (Mth.atan2(v.z, v.x) * Mth.RAD_TO_DEG) - 90, x = (float) -(Mth.atan2(v.y, h) * Mth.RAD_TO_DEG);
        float dy = Mth.wrapDegrees(y - p.getYRot()), dx = x - p.getXRot(); if (Math.abs(dy) < .6F && Math.abs(dx) < .6F) return; float k = Math.abs(dy) + Math.abs(dx) < 6 ? 1 : .3F;
        p.connection.teleport(p.getX(), p.getY(), p.getZ(), p.getYRot() + dy * k, Mth.clamp(p.getXRot() + dx * k, -90, 90), EnumSet.of(RelativeMovement.X, RelativeMovement.Y, RelativeMovement.Z));
    }
    public void mira(LivingEntity q) { mira(q.getBoundingBox().getCenter()); }
    public void aSuLugar() { p.teleportTo(l(), centro.x, centro.y, centro.z, yaw, 8); }
    public void frena(LivingEntity q) { q.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 1200, 1, false, false)); }
}
