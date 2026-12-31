package com.codecinis.humo;

import com.codecinis.CodeCinis;
import com.codecinis.core.CodeCinisColecciones;
import com.codecinis.core.CodeCinisPlayerData;
import com.codecinis.core.PlayerDataEvents;
import com.codecinis.core.soberano.Propios;
import com.codecinis.soberano.ClaseDePrueba;
import com.codecinis.soberano.Conjuros;
import com.codecinis.soberano.Corrupto;
import com.codecinis.soberano.Soberano;
import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Las piezas hundidas y los dos conjuros nuevos, con un jugador de servidor de verdad: pasan por los mismos caminos que el juego. */
@GameTestHolder("codecinis_humo")
@PrefixGameTestTemplate(false)
public final class HundidasHumo {
    /** La primera capa libre: el suelo de la sala queda en la 1, porque el bloque de estructura ocupa la 0. */
    private static final int PISO = 2;
    private static final String SALA = "sima", CLAVE = "codecinis_hundidas";
    private static final BlockPos PEDESTAL = new BlockPos(6, PISO, 8);

    // ---------------------------------------------------------------- ayudas

    private static ServerPlayer jugador(GameTestHelper h, boolean conClase) {
        // La sala no trae paredes ni techo y queda enterrada: se cierra, como pide arreglos.md del paquete de la actualización 7.
        Banco.cierra(h);
        ServerLevel l = h.getLevel();
        ServerPlayer p = new ServerPlayer(l.getServer(), l, new GameProfile(UUID.randomUUID(), "humo" + l.random.nextInt(99999)));
        Connection c = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(c);
        l.getServer().getPlayerList().placeNewPlayer(c, p);
        p.setGameMode(GameType.SURVIVAL);
        p.getInventory().clearContent();
        pone(h, p, 6, 6);
        h.setBlock(PEDESTAL, CodeCinis.PEDESTAL.get());
        if (conClase) {
            h.assertTrue(ClaseDePrueba.cambia(p), "no entró a la clase");
            p.getInventory().setItem(8, new ItemStack(CodeCinis.BOOK.get()));
        }
        return p;
    }

    private static void pone(GameTestHelper h, ServerPlayer p, double x, double z) {
        Vec3 v = Vec3.atLowerCornerOf(h.absolutePos(BlockPos.ZERO)).add(x + .5, PISO, z + .5);
        p.teleportTo(h.getLevel(), v.x, v.y, v.z, 0, 0);
        // teleportTo no gira la cabeza, y el juego crea al jugador con ella torcida al azar hasta seis grados.
        p.setYHeadRot(0);
        p.setOnGround(true);
    }

    private static void usa(GameTestHelper h, ServerPlayer p, boolean agachado) {
        BlockPos b = h.absolutePos(PEDESTAL);
        p.setShiftKeyDown(agachado);
        p.gameMode.useItemOn(p, p.level(), p.getMainHandItem(), InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(b), Direction.NORTH, b, false));
        p.setShiftKeyDown(false);
    }

    private static ListTag guardadas(ServerPlayer p) {
        return p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getCompound(CLAVE).getList("p", Tag.TAG_COMPOUND);
    }

    /** Todas las que existen de ese objeto: guardadas, en el inventario y en el suelo de la sala. */
    private static int hay(GameTestHelper h, ServerPlayer p, Item que) {
        int n = p.getInventory().countItem(que);
        for (Tag t : guardadas(p)) if (ItemStack.of((CompoundTag) t).is(que)) n++;
        for (ItemEntity e : suelo(h)) if (e.getItem().is(que)) n += e.getItem().getCount();
        return n;
    }

    private static List<ItemEntity> suelo(GameTestHelper h) { return h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(BlockPos.ZERO), h.absolutePos(new BlockPos(13, 9, 13)))); }

    private static ItemStack rara() {
        ItemStack s = new ItemStack(Items.DIAMOND_SWORD);
        s.enchant(Enchantments.SHARPNESS, 3);
        s.setDamageValue(77);
        s.setHoverName(Component.literal("prueba"));
        s.getOrCreateTag().putInt("de_otro_mod", 41);
        return s;
    }

    private static void mano(ServerPlayer p, ItemStack s) { p.setItemInHand(InteractionHand.MAIN_HAND, s); }

    private static void fin(GameTestHelper h, ServerPlayer p) {
        p.server.getPlayerList().remove(p);
        h.succeed();
    }

    private static Mob enemigo(GameTestHelper h, int x, int z) {
        Mob q = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(x, PISO, z));
        q.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100);
        q.getAttribute(Attributes.ARMOR).setBaseValue(0);
        q.setHealth(100);
        return q;
    }

    // ---------------------------------------------------------------- hundir y sacar

    @GameTest(batch = "hundidas", template = SALA)
    public static void hundeYDevuelveIgual(GameTestHelper h) {
        ServerPlayer p = jugador(h, true);
        ItemStack s = rara();
        mano(p, s.copy());
        usa(h, p, true);
        h.assertTrue(p.getMainHandItem().isEmpty(), "la mano no quedó vacía");
        h.assertTrue(guardadas(p).size() == 1, "no se guardó");
        // Botón mantenido: Minecraft lo repite cada cuatro ticks. No la devuelve.
        h.runAfterDelay(4, () -> usa(h, p, true));
        h.runAfterDelay(8, () -> {
            usa(h, p, true);
            h.assertTrue(p.getMainHandItem().isEmpty() && guardadas(p).size() == 1, "mantener el botón la sacó");
        });
        h.runAfterDelay(20, () -> {
            usa(h, p, true);
            h.assertTrue(ItemStack.matches(s, p.getMainHandItem()), "volvió distinta");
            h.assertTrue(guardadas(p).isEmpty() && hay(h, p, Items.DIAMOND_SWORD) == 1, "quedó repetida");
            fin(h, p);
        });
    }

    @GameTest(batch = "hundidas", template = SALA)
    public static void cabenDosYNadaMas(GameTestHelper h) {
        ServerPlayer p = jugador(h, true);
        mano(p, new ItemStack(Items.IRON_SWORD));
        usa(h, p, true);
        h.runAfterDelay(10, () -> { mano(p, new ItemStack(Items.IRON_PICKAXE)); usa(h, p, true); });
        h.runAfterDelay(20, () -> { mano(p, new ItemStack(Items.IRON_AXE)); usa(h, p, true); });
        h.runAfterDelay(30, () -> {
            h.assertTrue(p.getMainHandItem().is(Items.IRON_AXE) && guardadas(p).size() == 2, "la tercera entró");
            mano(p, new ItemStack(Items.BOW));
            usa(h, p, true);
            h.assertTrue(p.getMainHandItem().is(Items.BOW), "el arco entró");
            fin(h, p);
        });
    }

    @GameTest(batch = "hundidas", template = SALA)
    public static void sinLaClaseNoHaceNada(GameTestHelper h) {
        ServerPlayer p = jugador(h, false);
        mano(p, new ItemStack(Items.IRON_SWORD));
        usa(h, p, true);
        h.assertTrue(p.getMainHandItem().is(Items.IRON_SWORD) && guardadas(p).isEmpty(), "se hundió sin la clase");
        fin(h, p);
    }

    // ---------------------------------------------------------------- no se pierde ni se repite

    @GameTest(batch = "hundidas", template = SALA)
    public static void seConservaAlMorir(GameTestHelper h) { muere(h, false); }

    @GameTest(batch = "hundidas", template = SALA)
    public static void seConservaAlMorirConKeepInventory(GameTestHelper h) { muere(h, true); }

    private static void muere(GameTestHelper h, boolean guarda) {
        ServerPlayer p = jugador(h, true);
        ItemStack s = rara();
        mano(p, s.copy());
        usa(h, p, true);
        ServerPlayer[] otraVez = new ServerPlayer[1];
        h.runAfterDelay(10, () -> {
            // La regla vale para todo el mundo: se cambia y se repone en el mismo tick, sin tocar a las otras pruebas.
            GameRules.BooleanValue regla = p.server.getGameRules().getRule(GameRules.RULE_KEEPINVENTORY);
            boolean antes = regla.get();
            regla.set(guarda, p.server);
            p.getInventory().setItem(3, new ItemStack(Items.STICK));
            p.hurt(p.damageSources().genericKill(), Float.MAX_VALUE);
            h.assertTrue(p.isDeadOrDying(), "no murió");
            h.assertTrue(suelo(h).stream().noneMatch(e -> e.getItem().is(Items.DIAMOND_SWORD)), "cayó al suelo");
            // Muerto no puede sacarla, y si ahí pierde la clase no se le devuelve a un inventario ya soltado.
            usa(h, p, true);
            Soberano.deja(p);
            h.assertTrue(guardadas(p).size() == 1, "muerto, salió de su lugar");
            ServerPlayer n = p.server.getPlayerList().respawn(p, false);
            regla.set(antes, p.server);
            h.assertTrue(n.getInventory().countItem(Items.STICK) == (guarda ? 1 : 0), "la regla no se aplicó");
            pone(h, n, 6, 6);
            otraVez[0] = n;
        });
        h.runAfterDelay(35, () -> {
            ServerPlayer n = otraVez[0];
            h.assertTrue(guardadas(n).size() == 1, "se perdió al morir");
            n.getInventory().setItem(n.getInventory().selected, ItemStack.EMPTY);
            usa(h, n, true);
            h.assertTrue(ItemStack.matches(s, n.getMainHandItem()) && hay(h, n, Items.DIAMOND_SWORD) == 1, "volvió distinta o repetida");
            suelo(h).forEach(e -> e.discard());
            fin(h, n);
        });
    }

    @GameTest(batch = "hundidas", template = SALA)
    public static void seConservaAlCambiarDeDimensionYAlSalir(GameTestHelper h) {
        ServerPlayer p = jugador(h, true);
        ItemStack s = rara();
        mano(p, s.copy());
        usa(h, p, true);
        ServerLevel otro = p.server.getLevel(Level.NETHER);
        if (otro != null) p.teleportTo(otro, 0, 100, 0, 0, 0);
        h.assertTrue(guardadas(p).size() == 1, "se perdió al cambiar de dimensión");
        pone(h, p, 6, 6);
        CompoundTag disco = p.saveWithoutId(new CompoundTag());
        GameProfile quien = p.getGameProfile();
        p.server.getPlayerList().remove(p);
        // Lo que queda en el disco, leído por un jugador nuevo.
        ServerPlayer n = new ServerPlayer(p.server, h.getLevel(), quien);
        n.load(disco);
        h.assertTrue(guardadas(n).size() == 1 && ItemStack.matches(s, ItemStack.of(guardadas(n).getCompound(0))), "no se guardó igual");
        h.succeed();
    }

    @GameTest(batch = "hundidas", template = SALA)
    public static void dejarLaClaseLaDevuelve(GameTestHelper h) {
        ServerPlayer p = jugador(h, true);
        mano(p, new ItemStack(Items.IRON_SWORD));
        usa(h, p, true);
        h.runAfterDelay(10, () -> {
            mano(p, rara());
            usa(h, p, true);
            // Un solo lugar libre: una vuelve al inventario y la otra cae a sus pies.
            for (int i = 0; i < 36; i++) if (i != 8 && i != 20) p.getInventory().setItem(i, new ItemStack(Items.DIRT, 64));
            ClaseDePrueba.cambia(p);
            h.assertTrue(guardadas(p).isEmpty(), "quedó algo guardado");
            h.assertTrue(suelo(h).stream().filter(e -> !e.getItem().is(Items.DIRT)).count() == 1, "no cayó a sus pies");
            h.assertTrue(hay(h, p, Items.IRON_SWORD) == 1 && hay(h, p, Items.DIAMOND_SWORD) == 1, "se perdió o se repitió");
            suelo(h).forEach(e -> e.discard());
            fin(h, p);
        });
    }

    /** Si la clase se va por otro camino, una orden o un dato cambiado, también vuelve sola. */
    @GameTest(batch = "hundidas", template = SALA)
    public static void perderLaClasePorOtroCaminoLaDevuelve(GameTestHelper h) {
        ServerPlayer p = jugador(h, true);
        mano(p, new ItemStack(Items.IRON_SWORD));
        usa(h, p, true);
        p.getCapability(PlayerDataEvents.DATA).ifPresent(d -> d.setArchetype(CodeCinisPlayerData.NO_ARCHETYPE));
        h.runAfterDelay(45, () -> {
            // El jugador de prueba no tiene quien lo mueva: su tick se llama a mano.
            for (int i = 0; i < 21; i++) { p.tickCount++; p.doTick(); }
            h.assertTrue(guardadas(p).isEmpty() && hay(h, p, Items.IRON_SWORD) == 1, "no volvió");
            fin(h, p);
        });
    }

    /** Un objeto de un mod que falta, o un formato más nuevo, se conserva tal cual. */
    @GameTest(batch = "hundidas", template = SALA)
    public static void loDesconocidoSeConserva(GameTestHelper h) {
        ServerPlayer p = jugador(h, true);
        CompoundTag ajena = new CompoundTag();
        ajena.putString("id", "modquefalta:sable");
        ajena.putByte("Count", (byte) 1);
        ListTag l = new ListTag();
        l.add(ajena.copy());
        CompoundTag t = new CompoundTag();
        t.putByte("v", (byte) 1);
        t.put("p", l);
        CompoundTag todo = p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        todo.put(CLAVE, t);
        p.getPersistentData().put(Player.PERSISTED_NBT_TAG, todo);
        net.minecraftforge.event.ForgeEventFactory.firePlayerLoggedIn(p);
        mano(p, new ItemStack(Items.IRON_SWORD));
        usa(h, p, true);
        h.assertTrue(guardadas(p).size() == 2, "no se sumó");
        boolean esta = false;
        for (Tag x : guardadas(p)) esta |= x.equals(ajena);
        h.assertTrue(esta, "se perdió la desconocida");
        fin(h, p);
    }

    // ---------------------------------------------------------------- usarlas

    @GameTest(batch = "hundidas", template = SALA)
    public static void laEspadaSumaYGasta(GameTestHelper h) {
        ServerPlayer p = jugador(h, true);
        Mob q = enemigo(h, 6, 8);
        h.setBlock(PEDESTAL, Blocks.AIR);
        h.setBlock(new BlockPos(1, PISO, 1), CodeCinis.PEDESTAL.get());
        h.runAfterDelay(2, () -> {
            Soberano.pide(p, Soberano.Accion.ATACA);
            h.assertTrue(Math.abs(q.getHealth() - 96) < .01, "la garra sola no hizo 4: " + q.getHealth());
        });
        h.runAfterDelay(10, () -> {
            mano(p, new ItemStack(Items.IRON_SWORD));
            BlockPos b = h.absolutePos(new BlockPos(1, PISO, 1));
            p.setShiftKeyDown(true);
            p.gameMode.useItemOn(p, p.level(), p.getMainHandItem(), InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(b), Direction.NORTH, b, false));
            p.setShiftKeyDown(false);
            h.assertTrue(p.getMainHandItem().isEmpty(), "no se hundió");
            q.setHealth(100);
            q.invulnerableTime = 0;
        });
        h.runAfterDelay(40, () -> {
            q.setHealth(100);
            q.invulnerableTime = 0;
            Soberano.pide(p, Soberano.Accion.ATACA);
            h.assertTrue(Math.abs(q.getHealth() - 91) < .01, "con espada no hizo 9: " + q.getHealth());
            h.assertTrue(ItemStack.of(guardadas(p).getCompound(0)).getDamageValue() == 1, "no se gastó");
            q.discard();
            fin(h, p);
        });
    }

    /** Con dos usos por delante la materia ya no la toma: no se rompe adentro. */
    @GameTest(batch = "hundidas", template = SALA)
    public static void unaPiezaGastadaNoSeRompe(GameTestHelper h) {
        ServerPlayer p = jugador(h, true);
        ItemStack s = new ItemStack(Items.WOODEN_PICKAXE);
        s.setDamageValue(s.getMaxDamage() - 4);
        mano(p, s);
        usa(h, p, true);
        for (int i = 0; i < 5; i++) {
            BlockPos b = new BlockPos(2 + i, PISO, 2);
            h.setBlock(b, Blocks.STONE);
            p.gameMode.destroyBlock(h.absolutePos(b));
        }
        ItemStack queda = ItemStack.of(guardadas(p).getCompound(0));
        h.assertTrue(queda.is(Items.WOODEN_PICKAXE) && queda.getMaxDamage() - queda.getDamageValue() == 2, "le quedan " + (queda.getMaxDamage() - queda.getDamageValue()));
        int piedras = suelo(h).stream().filter(e -> e.getItem().is(Items.COBBLESTONE)).mapToInt(e -> e.getItem().getCount()).sum();
        h.assertTrue(piedras == 2, "piedras: " + piedras);
        suelo(h).forEach(e -> e.discard());
        fin(h, p);
    }

    @GameTest(batch = "hundidas", template = SALA)
    public static void elPicoPicaConSusEncantamientos(GameTestHelper h) {
        ServerPlayer p = jugador(h, true);
        BlockPos b = new BlockPos(3, PISO, 3);
        h.setBlock(b, Blocks.STONE);
        float antes = p.getDigSpeed(Blocks.STONE.defaultBlockState(), h.absolutePos(b));
        ItemStack s = new ItemStack(Items.DIAMOND_PICKAXE);
        s.enchant(Enchantments.SILK_TOUCH, 1);
        s.enchant(Enchantments.BLOCK_EFFICIENCY, 2);
        mano(p, s);
        float conEl = p.getDigSpeed(Blocks.STONE.defaultBlockState(), h.absolutePos(b));
        usa(h, p, true);
        float hundido = p.getDigSpeed(Blocks.STONE.defaultBlockState(), h.absolutePos(b));
        h.assertTrue(hundido > antes * 8 && Math.abs(hundido - conEl) < .01, "en la mano " + conEl + ", hundido " + hundido);
        h.assertTrue(p.hasCorrectToolForDrops(Blocks.OBSIDIAN.defaultBlockState()), "no cosecha obsidiana");
        p.gameMode.destroyBlock(h.absolutePos(b));
        h.assertBlockNotPresent(Blocks.STONE, b);
        h.assertTrue(suelo(h).stream().filter(e -> e.getItem().is(Items.STONE)).count() == 1, "no salió con Toque de seda");
        h.assertTrue(ItemStack.of(guardadas(p).getCompound(0)).getDamageValue() == 1, "no se gastó");
        // Con algo en la mano, todo es como siempre.
        mano(p, new ItemStack(Items.STICK));
        h.assertTrue(!p.hasCorrectToolForDrops(Blocks.OBSIDIAN.defaultBlockState()), "la usó con la mano ocupada");
        suelo(h).forEach(e -> e.discard());
        fin(h, p);
    }

    // ---------------------------------------------------------------- los conjuros y la corte

    private static Corrupto suyo(GameTestHelper h, ServerPlayer p) {
        return h.getLevel().getEntitiesOfClass(Corrupto.class, new AABB(h.absolutePos(new BlockPos(-3, -1, -3)), h.absolutePos(new BlockPos(16, 7, 16))), c -> p.getUUID().equals(c.dueno())).stream().findFirst().orElse(null);
    }

    @GameTest(batch = "hundidas", template = SALA)
    public static void puertaCambiaLosLugares(GameTestHelper h) {
        ServerPlayer p = jugador(h, true);
        h.setBlock(PEDESTAL, Blocks.AIR);
        h.assertTrue(!Conjuros.puerta(p, 1), "salió sin corrupto");
        Soberano.pide(p, Soberano.Accion.LLAMA);
        Corrupto c = suyo(h, p);
        h.assertTrue(c != null, "no salió el corrupto");
        c.setNoAi(true);
        h.runAfterDelay(16, () -> {
            Mob q = enemigo(h, 6, 5);
            Vec3 mio = p.position(), suyo = c.position();
            h.assertTrue(Conjuros.puerta(p, 1), "no salió");
            h.assertTrue(p.position().distanceTo(suyo) < 1 && c.position().distanceTo(mio) < 1, "no cambiaron: " + p.position() + " " + suyo + " / " + c.position() + " " + mio + " " + c.especie() + " " + c.isRemoved());
            h.assertTrue(Math.abs(q.getHealth() - 98) < .01 && q.getTarget() == c, "el enemigo: " + q.getHealth());
            q.discard();
            fin(h, p);
        });
    }

    @GameTest(batch = "hundidas", template = SALA)
    public static void plomadaJunta(GameTestHelper h) {
        ServerPlayer p = jugador(h, true);
        h.setBlock(PEDESTAL, Blocks.AIR);
        pone(h, p, 6, 1);
        Mob medio = h.spawn(EntityType.HUSK, new BlockPos(6, PISO, 7)), lado = h.spawn(EntityType.HUSK, new BlockPos(10, PISO, 7));
        for (Mob q : List.of(medio, lado)) {
            q.goalSelector.removeAllGoals(g -> true);
            q.targetSelector.removeAllGoals(g -> true);
            q.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100);
            q.setHealth(100);
        }
        double antes = medio.distanceTo(lado);
        h.runAfterDelay(5, () -> {
            h.assertTrue(Conjuros.plomada(p, 1), "no salió: " + p.position() + " " + p.getViewVector(1) + " " + medio.position() + " " + medio.isAlive() + " " + p.hasLineOfSight(medio) + " " + Soberano.es(p));
            h.assertTrue(medio.getHealth() < 98 && lado.getHealth() == 100, "el peso: " + medio.getHealth());
        });
        // Todo se agenda desde aquí: agendar dentro de algo agendado hace fallar al propio Minecraft.
        for (int i = 6; i < 45; i++) h.runAfterDelay(i, p::doTick);
        h.runAfterDelay(55, () -> {
            double queda = medio.distanceTo(lado);
            h.assertTrue(queda < antes - 2, "de " + antes + " a " + queda);
            medio.discard();
            lado.discard();
            fin(h, p);
        });
    }

    /** Pedidos que el juego de uno no manda, o repetidos: nada sale de su lugar y no se golpea dos veces. */
    @GameTest(batch = "hundidas", template = SALA)
    public static void unPedidoFalsoNoHaceNada(GameTestHelper h) {
        ServerPlayer p = jugador(h, true), otro = jugador(h, false);
        mano(p, new ItemStack(Items.IRON_SWORD));
        usa(h, p, true);
        h.setBlock(PEDESTAL, Blocks.AIR);
        Mob q = enemigo(h, 6, 8);
        h.runAfterDelay(10, () -> {
            for (int i = 0; i < 5; i++) for (Soberano.Accion a : Soberano.Accion.values()) if (a != Soberano.Accion.LLAMA && a != Soberano.Accion.MAREA) Soberano.pide(p, a);
            h.assertTrue(suyo(h, p) == null, "salió un corrupto");
            h.assertTrue(guardadas(p).size() == 1 && ItemStack.of(guardadas(p).getCompound(0)).getDamageValue() == 1, "no golpeó una sola vez: " + guardadas(p));
            float vida = q.getHealth();
            q.invulnerableTime = 0;
            for (Soberano.Accion a : Soberano.Accion.values()) Soberano.pide(otro, a);
            usa(h, p, true);
            h.assertTrue(p.getMainHandItem().isEmpty(), "salió sin Pedestal");
            h.assertTrue(q.getHealth() == vida, "pegó sin la clase");
            q.discard();
            otro.server.getPlayerList().remove(otro);
            fin(h, p);
        });
    }

    // ---------------------------------------------------------------- mundos de antes

    /** Un libro como lo dejó la actualización 3: dos propios en los pares 1 y 2, Chispa y Candil en el 3 y el 4. */
    @GameTest(batch = "hundidas", template = SALA)
    public static void unMundoDeAntesRecibeLosDosNuevos(GameTestHelper h) {
        ServerPlayer p = jugador(h, true);
        CodeCinisPlayerData d = p.getCapability(PlayerDataEvents.DATA).orElseThrow(IllegalStateException::new);
        CodeCinisColecciones.Entry libro = CodeCinisColecciones.get(p.server).of(p.getUUID());
        h.assertTrue(d.bookmark(2, false) == Propios.PAGINA_PUERTA && d.bookmark(3, false) == Propios.PAGINA_PLOMADA, "entrar no puso los cuatro");
        libro.unsew(Propios.PAGINA_PUERTA);
        libro.unsew(Propios.PAGINA_PLOMADA);
        d.setBookmark(2, false, 0);
        d.setBookmark(2, true, 1);
        d.setBookmark(3, false, 1);
        d.setBookmark(3, true, 0);
        for (int par = 4; par < 6; par++) for (boolean der : new boolean[] {false, true}) d.setBookmark(par, der, CodeCinisPlayerData.NO_PAGE);
        d.setOpenPair(2);
        ClaseDePrueba.alDia(p);
        int[] quiere = {Propios.PAGINA_MANO, Propios.PAGINA_COSTRA, Propios.PAGINA_PUERTA, Propios.PAGINA_PLOMADA, 0, 1};
        for (int par = 0; par < 6; par++) h.assertTrue(d.bookmark(par, false) == quiere[par], "par " + (par + 1) + ": " + d.bookmark(par, false));
        h.assertTrue(d.openPair() == 4 && libro.hasPage(Propios.PAGINA_PUERTA), "no quedó en Chispa");
        ClaseDePrueba.alDia(p);
        h.assertTrue(d.bookmark(4, false) == 0, "la segunda vez movió algo");
        fin(h, p);
    }
}
