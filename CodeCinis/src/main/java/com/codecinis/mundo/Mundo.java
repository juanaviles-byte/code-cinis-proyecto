package com.codecinis.mundo;

import com.codecinis.core.memoria.*;
import com.codecinis.core.mundo.Causas;
import com.codecinis.core.mundo.Causas.*;
import com.codecinis.grimorios.Portador;
import com.codecinis.hilo.Hilo;
import com.codecinis.memoria.Memoria;
import com.codecinis.senales.*;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.*;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.common.*;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.event.entity.player.*;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.*;

/**
 * El mundo por causas, de este lado: junta lo que hacen los jugadores, deja pasar el dia y avisa. Que pasa lo decide {@link Causas};
 * lo que se conversa con quien viene esta en {@code grimorios.Asuntos}.
 */
public final class Mundo {
    public static final String QUE = "mundo"; private static final int CADA = 200;
    private Mundo() { }
    public static void conecta() {
        MinecraftForge.EVENT_BUS.register(Mundo.class); Senales.LUGARES.add(Mundo::oye); Hilo.atiende(QUE, Mundo::tablero); Memoria.tipo("mundo_razon", Hecho.HITO); Memoria.tipo("mundo_trato", Hecho.HITO); Memoria.tipo("mundo_solo", Hecho.INTIMO); Memoria.tipo("mundo_solo_trato", Hecho.INTIMO);
    }

    public static final class Datos extends SavedData {
        public final Causas c = new Causas(Portador::magias); /** Quien ya escucho a cada lado: en un trato hay que oir a los dos. */ public final Set<Integer> oidos = new HashSet<>(); /** Quien ya vino hoy a buscar a alguien. */ public int vino = -1;
        private static Datos lee(CompoundTag t) { Datos d = new Datos(); d.c.lee(t.getString("c")); for (int i : t.getIntArray("oidos")) d.oidos.add(i); d.vino = t.getInt("vino"); return d; }
        @Override public CompoundTag save(CompoundTag t) { t.putString("c", c.guarda()); t.putIntArray("oidos", oidos.stream().toList()); t.putInt("vino", vino); return t; }
    }
    public static Datos de(MinecraftServer s) { return s.overworld().getDataStorage().computeIfAbsent(Datos::lee, Datos::new, "codecinis_mundo"); }

    // ------------------------------------------------------------------ pasa el dia

    @SubscribeEvent public static void pasa(TickEvent.ServerTickEvent e) {
        MinecraftServer s = e.getServer(); if (e.phase != TickEvent.Phase.END || s.getTickCount() % CADA != 0 || s.getPlayerList().getPlayerCount() == 0) return; int dia = Memoria.dia(s); Datos d = de(s); if (dia <= d.c.dia()) return; dia(s, d, dia);
    }
    /** Si se durmio varias noches seguidas o se adelanto la hora, pasan de a uno, con tope. */
    public static void dia(MinecraftServer s, Datos d, int hasta) {
        if (d.c.dia() < 0) { d.c.pasa(hasta, new Random()); d.setDirty(); return; } Random r = new Random(s.overworld().getSeed() * 31 + hasta * 7919L + s.overworld().random.nextInt());
        boolean nuevo = false; for (int x = Math.max(d.c.dia() + 1, hasta - 6); x <= hasta; x++) { Asunto antes = d.c.abierto; /* si nadie alcanzo a venir a contarlo, no se cierra a escondidas */ if (antes != null && d.vino < 0) d.c.espera(x); Fin f = d.c.pasa(x, r); if (f != null) termino(s, d, f, null); if (d.c.abierto != antes) { d.oidos.clear(); d.vino = -1; nuevo = d.c.abierto != null; } }
        d.setDirty(); if (d.c.huella >= 0) for (ServerPlayer p : s.getPlayerList().getPlayers()) regala(p, d.c.huella); /* arriba de un arbol o encerrado nadie llega: al menos se sabe */ if (nuevo && d.c.abierto != null) for (ServerPlayer p : s.getPlayerList().getPlayers()) p.displayClientMessage(Component.translatable("codecinis.mundo.busca"), true); cuenta(s);
    }
    /** Se acabo: queda escrito y todos lo saben. {@code quien}: el que decidio, o nulo si nadie. */
    public static void termino(MinecraftServer s, Datos d, Fin f, @org.jetbrains.annotations.Nullable ServerPlayer quien) {
        String a = nombre(f.de().a), b = nombre(f.de().b); d.oidos.clear(); d.vino = -1; d.setDirty();
        if (quien != null) Memoria.confirma(quien, f.gana() < 0 ? "mundo_trato" : "mundo_razon", null, f.gana() < 0 ? a + ", " + b : nombre(f.gana()));
        else for (ServerPlayer p : s.getPlayerList().getPlayers()) { Memoria.confirma(p, f.gana() < 0 ? "mundo_solo_trato" : "mundo_solo", null, f.gana() < 0 ? a + ", " + b : nombre(f.gana())); p.displayClientMessage(Component.translatable("codecinis.mundo.solo" + (f.gana() < 0 ? ".trato" : ""), f.gana() < 0 ? a : nombre(f.gana()), b), true); } cuenta(s);
    }
    public static String nombre(int clase) { return Portador.titulo(clase).getString(); }

    /** Lo que el libro de cada uno muestra. */
    public static void cuenta(MinecraftServer s) { for (ServerPlayer p : s.getPlayerList().getPlayers()) cuenta(p); }
    public static void cuenta(ServerPlayer p) {
        Datos d = de(p.server); CompoundTag t = new CompoundTag(); t.putString("que", "estado"); t.putInt("huella", d.c.huella); t.putInt("queda", Math.max(0, d.c.huellaHasta - d.c.dia())); Asunto x = d.c.abierto; if (x != null) { t.putInt("a", x.a); t.putInt("b", x.b); t.putInt("grado", x.grado); t.putInt("dias", Math.max(0, x.hasta - d.c.dia())); t.putString("causa", x.causa); t.putBoolean("vino", !d.oidos.isEmpty()); } Hilo.a(p, QUE, t);
    }
    @SubscribeEvent public static void entra(PlayerEvent.PlayerLoggedInEvent e) { if (e.getEntity() instanceof ServerPlayer p) cuenta(p); }

    /** El Canciller ve las tensiones como piezas y, una vez al dia, mueve una: la acerca o la aparta. */
    private static void tablero(ServerPlayer p, CompoundTag t) {
        if (com.codecinis.viva.Vivas.de(p) == null || com.codecinis.viva.Vivas.de(p).clase.numero != 3) return; Datos d = de(p.server); CompoundTag g = Hilo.lee(p, "tablero"); int hoy = d.c.dia(); boolean puede = !g.contains("dia") || g.getInt("dia") != hoy;
        if (t.getString("hace").equals("mueve") && puede && d.c.mueve(t.getInt("a"), t.getInt("b"), t.getBoolean("mas") ? 8 : -8)) { d.setDirty(); g.putInt("dia", hoy); Hilo.guarda(p, "tablero", g); puede = false; p.playNotifySound(net.minecraft.sounds.SoundEvents.STONE_BUTTON_CLICK_ON, net.minecraft.sounds.SoundSource.PLAYERS, 1, .6F); }
        CompoundTag r = new CompoundTag(); r.putString("que", "tablero"); r.putBoolean("puede", puede); net.minecraft.nbt.ListTag l = new net.minecraft.nbt.ListTag(); List<Lee> hay = d.c.lee(); for (int i = 0; i < Math.min(6, hay.size()); i++) { Lee x = hay.get(i); CompoundTag q = new CompoundTag(); q.putInt("a", x.a()); q.putInt("b", x.b()); q.putInt("f", (int) Math.min(100, x.fuerza() * 100 / 30)); q.putInt("s", x.seria()); l.add(q); } r.put("l", l); Hilo.a(p, QUE, r);
    }

    // ------------------------------------------------------------------ lo que se hace

    public static void acto(MinecraftServer s, Eje e, double n) { Datos d = de(s); d.c.acto(e, n); d.setDirty(); }
    private static void acto(Player p, Eje e, double n) { if (p instanceof ServerPlayer q && !(q instanceof net.minecraftforge.common.util.FakePlayer)) acto(q.server, e, n); }
    /** Lo que ya queda escrito en la memoria tambien pesa en el mundo. */
    public static void hecho(ServerPlayer p, String tipo) {
        switch (tipo) {
            case "aldeano_golpeado" -> { acto(p, Eje.GENTE, -2); acto(p, Eje.LEY, -1); } case "aldeano_muerto" -> { acto(p, Eje.GENTE, -4); acto(p, Eje.LEY, -3); } case "aldeano_ayudado" -> { acto(p, Eje.GENTE, 2); acto(p, Eje.LEY, 1); } case "aldeano_curado" -> acto(p, Eje.GENTE, 3);
            case "encargo_hecho" -> acto(p, Eje.GENTE, 1.5); case "lugar_obra" -> { acto(p, Eje.GENTE, 1); acto(p, Eje.FRAGUA, .5); } case "duelo_ganado", "duelo_perdido", "duelo_empatado" -> acto(p, Eje.LEY, 1); case "pacto_cumplido" -> { acto(p, Eje.LEY, 3); acto(p, Eje.GENTE, 1); } case "pacto_roto" -> { acto(p, Eje.LEY, -4); acto(p, Eje.SECRETO, 1); } default -> { }
        }
    }
    private static void oye(ServerLevel l, Senal s) {
        if (s.quien() == null || !(l.getEntity(s.quien()) instanceof ServerPlayer p) || s.saltos() > 0) return; switch (s.que()) { case CUIDADO -> { acto(p, Eje.GENTE, .4 * s.fuerza()); acto(p, Eje.TIERRA, .3 * s.fuerza()); } case FORJA -> acto(p, Eje.FRAGUA, .8 * s.fuerza()); case FUEGO -> acto(p, Eje.TIERRA, -.4 * s.fuerza()); default -> { } }
    }
    /** Cada magia deja lo suyo, muy de a poco. */
    public static void conjuro(ServerPlayer p, com.codecinis.core.Pillar q) { switch (q) { case SOMBRAS -> acto(p, Eje.SECRETO, .15); case VIGILIA -> acto(p, Eje.SECRETO, -.15); case VIRTUD -> acto(p, Eje.GENTE, .1); case OFICIO -> acto(p, Eje.TIERRA, .1); case ALQUIMIA -> acto(p, Eje.FRAGUA, .1); case CORRUPCION -> acto(p, Eje.GENTE, -.15); case TEMPLE -> acto(p, Eje.LEY, .1); } }
    @SubscribeEvent public static void rompe(BlockEvent.BreakEvent e) {
        if (!(e.getPlayer() instanceof ServerPlayer p) || p.isCreative()) return; BlockState b = e.getState();
        if (b.is(Tags.Blocks.ORES)) { acto(p, Eje.FRAGUA, .25); acto(p, Eje.TIERRA, -.12); if (huella(p.server) == 19 && p.hasCorrectToolForDrops(b) && p.getRandom().nextInt(7) == 0 && e.getLevel() instanceof ServerLevel l && net.minecraft.world.item.enchantment.EnchantmentHelper.getItemEnchantmentLevel(net.minecraft.world.item.enchantment.Enchantments.SILK_TOUCH, p.getMainHandItem()) == 0) { List<ItemStack> q = Block.getDrops(b, l, e.getPos(), null, p, p.getMainHandItem()); if (!q.isEmpty()) Block.popResource(l, e.getPos(), q.get(0).copyWithCount(1)); } }
        else if (b.is(BlockTags.LOGS)) acto(p, Eje.TIERRA, -.12); else if (b.getBlock() instanceof CropBlock c && c.isMaxAge(b)) acto(p, Eje.TIERRA, .08); else if (b.is(Blocks.SPAWNER)) { acto(p, Eje.LEY, 2); acto(p, Eje.SECRETO, -1); }
    }
    @SubscribeEvent public static void pone(BlockEvent.EntityPlaceEvent e) { if (!(e.getEntity() instanceof ServerPlayer p)) return; BlockState b = e.getPlacedBlock(); if (b.is(BlockTags.SAPLINGS)) acto(p, Eje.TIERRA, .5); else if (b.is(BlockTags.CROPS)) acto(p, Eje.TIERRA, .06); else if (b.is(Blocks.TORCH) || b.is(Blocks.WALL_TORCH) || b.is(Blocks.LANTERN)) acto(p, Eje.SECRETO, -.06); }
    @SubscribeEvent public static void abona(BonemealEvent e) { acto(e.getEntity(), Eje.TIERRA, .1); }
    @SubscribeEvent public static void cria(BabyEntitySpawnEvent e) { if (e.getCausedByPlayer() != null) acto(e.getCausedByPlayer(), Eje.TIERRA, .7); }
    @SubscribeEvent public static void comercia(TradeWithVillagerEvent e) { acto(e.getEntity(), Eje.GENTE, .4); acto(e.getEntity(), Eje.LEY, .15); if (e.getEntity() instanceof ServerPlayer p && huella(p.server) == 3 && p.getRandom().nextInt(5) == 0) da(p, new ItemStack(Items.EMERALD)); }
    @SubscribeEvent public static void funde(PlayerEvent.ItemSmeltedEvent e) { boolean metal = e.getSmelting().is(Tags.Items.INGOTS); acto(e.getEntity(), Eje.FRAGUA, Math.min(1.5, (metal ? .12 : .03) * e.getSmelting().getCount())); }
    @SubscribeEvent public static void hace(PlayerEvent.ItemCraftedEvent e) { if (e.getCrafting().getItem() instanceof TieredItem || e.getCrafting().getItem() instanceof ArmorItem) acto(e.getEntity(), Eje.FRAGUA, .6); }
    /** Un cofre que nadie habia abierto: algo guardado sale a la luz. */
    @SubscribeEvent public static void cofre(PlayerInteractEvent.RightClickBlock e) { if (e.getHand() == InteractionHand.MAIN_HAND && e.getEntity() instanceof ServerPlayer p && p.level().getBlockEntity(e.getPos()) instanceof net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity c && c.saveWithoutMetadata().contains("LootTable")) acto(p, Eje.SECRETO, 1.5); }
    @SubscribeEvent public static void cae(LivingDeathEvent e) {
        if (!(e.getSource().getEntity() instanceof ServerPlayer p)) return; LivingEntity q = e.getEntity(); if (q instanceof net.minecraft.world.entity.animal.Animal) { acto(p, Eje.TIERRA, -.1); return; } if (!(q instanceof Enemy)) return; ServerLevel l = p.serverLevel(); acto(p, Eje.LEY, l.isVillage(q.blockPosition()) ? .5 : .1); if (l.isVillage(q.blockPosition())) acto(p, Eje.GENTE, .3);
        // Andar de noche y a escondidas, sin luz: eso tambien se nota.
        if (p.isCrouching() && l.getMaxLocalRawBrightness(p.blockPosition()) < 6) acto(p, Eje.SECRETO, .6);
    }

    // ------------------------------------------------------------------ el dia despues de una crisis: siete dias de quien tuvo la razon. Todo suma, nada quita

    public static int huella(MinecraftServer s) { return s == null ? -1 : de(s).c.huella; }
    private static void da(ServerPlayer p, ItemStack s) { if (!p.getInventory().add(s)) p.drop(s, false); }
    public static ItemStack cosa(String id, int n) { return new ItemStack(BuiltInRegistries.ITEM.get(new ResourceLocation(id)), n); }
    private static void regala(ServerPlayer p, int clase) { Fuerza f = Causas.TODAS.get(clase); if (f == null) return; da(p, cosa(f.deja(), 1)); p.displayClientMessage(Component.translatable("codecinis.mundo.regalo", nombre(clase)), true); }
    @SubscribeEvent public static void crece(BlockEvent.CropGrowEvent.Pre e) { if (e.getLevel() instanceof ServerLevel l && huella(l.getServer()) == 11 && l.random.nextInt(5) == 0) e.setResult(Event.Result.ALLOW); }
    @SubscribeEvent public static void ven(LivingEvent.LivingVisibilityEvent e) { if (e.getEntity() instanceof ServerPlayer p && huella(p.server) == 14) e.modifyVisibility(.7); }
    @SubscribeEvent public static void golpea(LivingHurtEvent e) { if (e.getSource().getEntity() instanceof ServerPlayer p && e.getEntity() instanceof Enemy && huella(p.server) == 16) e.setAmount(e.getAmount() * 1.1F); }
    @SubscribeEvent public static void sana(LivingHealEvent e) { if (e.getEntity() instanceof ServerPlayer p && huella(p.server) == 22) e.setAmount(e.getAmount() * 1.3F); }
    @SubscribeEvent public static void aprende(PlayerXpEvent.XpChange e) { if (e.getAmount() > 0 && e.getEntity() instanceof ServerPlayer p && huella(p.server) == 45) { int n = e.getAmount(); e.setAmount(n + n / 5 + (p.getRandom().nextInt(5) < n % 5 ? 1 : 0)); } }
    @SubscribeEvent public static void nace(MobSpawnEvent.FinalizeSpawn e) { if (e.getSpawnType() == MobSpawnType.NATURAL && e.getEntity() instanceof Enemy && e.getLevel() instanceof ServerLevel l && huella(l.getServer()) == 18 && l.canSeeSky(BlockPos.containing(e.getX(), e.getY(), e.getZ())) && l.random.nextInt(3) == 0) e.setSpawnCancelled(true); }
}
