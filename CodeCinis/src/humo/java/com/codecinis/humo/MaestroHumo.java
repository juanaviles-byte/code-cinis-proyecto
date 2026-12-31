package com.codecinis.humo;

import com.codecinis.core.CodeCinisPlayerData;
import com.codecinis.core.PlayerDataEvents;
import com.codecinis.core.micelio.Ramas;
import com.codecinis.maestro.CamaBlockEntity;
import com.codecinis.maestro.Colonia;
import com.codecinis.maestro.Esbirro;
import com.codecinis.maestro.Ficha;
import com.codecinis.maestro.HongoItem;
import com.codecinis.maestro.Maestro;
import com.codecinis.maestro.Maestro.Accion;
import com.codecinis.maestro.RegistroMaestro;
import com.codecinis.soberano.ClaseDePrueba;
import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** La clase 41 en un servidor de verdad: que nada se repita ni se pierda, y que no hiera a quien no debe. */
@GameTestHolder("codecinis_humo")
@PrefixGameTestTemplate(false)
public final class MaestroHumo {
    private static final int PISO = 2;
    private static final String SALA = "sima";
    private static final BlockPos CAMA = new BlockPos(6, PISO, 8);

    // ---------------------------------------------------------------- ayudas

    private static ServerPlayer entra(GameTestHelper h, GameProfile quien) {
        // La sala no trae paredes ni techo y queda enterrada: se cierra, como pide arreglos.md del paquete de la actualización 7.
        Banco.cierra(h);
        ServerLevel l = h.getLevel();
        ServerPlayer p = new ServerPlayer(l.getServer(), l, quien);
        Connection c = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(c);
        l.getServer().getPlayerList().placeNewPlayer(c, p);
        p.setGameMode(GameType.SURVIVAL);
        pone(h, p, 6, 6);
        return p;
    }

    /** Un jugador con la clase. Nadie lo mueve: su tick se llama a mano. {@code uno[0]} es siempre el de ahora. */
    private static ServerPlayer[] maestro(GameTestHelper h) {
        ServerPlayer p = entra(h, new GameProfile(UUID.randomUUID(), "humo" + h.getLevel().random.nextInt(99999)));
        p.getInventory().clearContent();
        h.assertTrue(ClaseDePrueba.cambia(p, Maestro.NUMERO), "no entró a la clase");
        ServerPlayer[] uno = {p};
        h.onEachTick(() -> { if (uno[0] != null && !uno[0].isRemoved()) uno[0].doTick(); });
        return uno;
    }

    private static void pone(GameTestHelper h, ServerPlayer p, double x, double z) {
        Vec3 v = Vec3.atLowerCornerOf(h.absolutePos(BlockPos.ZERO)).add(x + .5, PISO, z + .5);
        p.teleportTo(h.getLevel(), v.x, v.y, v.z, 0, 0);
        // teleportTo no gira la cabeza, y el juego crea al jugador con ella torcida al azar hasta seis grados.
        p.setYHeadRot(0);
        p.setOnGround(true);
    }

    /** Todos los cuerpos de ese jugador, en todos los mundos. */
    private static List<Esbirro> cuerpos(ServerPlayer p) {
        List<Esbirro> l = new ArrayList<>();
        for (ServerLevel n : p.server.getAllLevels()) for (Entity e : n.getAllEntities()) if (e instanceof Esbirro c && !c.isRemoved() && p.getUUID().equals(c.dueno())) l.add(c);
        return l;
    }

    private static void son(GameTestHelper h, ServerPlayer p, int fichas, int cuerpos, String cuando) {
        h.assertTrue(Maestro.colonia(p).cuantos() == fichas, cuando + ": hay " + Maestro.colonia(p).cuantos() + " fichas y no " + fichas);
        int n = cuerpos(p).size();
        h.assertTrue(n == cuerpos, cuando + ": hay " + n + " cuerpos y no " + cuerpos);
    }

    private static List<ItemEntity> suelo(GameTestHelper h) { return h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(BlockPos.ZERO), h.absolutePos(new BlockPos(13, 9, 13)))); }

    private static int hay(GameTestHelper h, ServerPlayer p, Item que) {
        int n = p.getInventory().countItem(que);
        for (ItemEntity e : suelo(h)) if (e.getItem().is(que)) n += e.getItem().getCount();
        return n;
    }

    private static void usa(GameTestHelper h, ServerPlayer p, ItemStack en) {
        BlockPos b = h.absolutePos(CAMA);
        p.setItemInHand(InteractionHand.MAIN_HAND, en);
        p.gameMode.useItemOn(p, p.level(), p.getMainHandItem(), InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(b), Direction.UP, b, false));
    }

    /** Hace pasar los minutos de lo sembrado, por el mismo camino con que se guarda en el disco. */
    private static void pasan(GameTestHelper h, float minutos) {
        CamaBlockEntity c = (CamaBlockEntity) h.getBlockEntity(CAMA);
        CompoundTag t = c.saveWithFullMetadata();
        for (Tag x : t.getList("l", Tag.TAG_COMPOUND)) ((CompoundTag) x).putLong("d", ((CompoundTag) x).getLong("d") - (long) (minutos * 1200));
        c.load(t);
    }

    private static Mob enemigo(GameTestHelper h, EntityType<? extends Mob> que, int x, int z, float vida) {
        Mob q = h.spawnWithNoFreeWill(que, new BlockPos(x, PISO, z));
        q.getAttribute(Attributes.MAX_HEALTH).setBaseValue(vida);
        if (q.getAttribute(Attributes.ARMOR) != null) q.getAttribute(Attributes.ARMOR).setBaseValue(0);
        q.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1);
        q.setHealth(vida);
        return q;
    }

    private static void golpea(Esbirro c, LivingEntity quien, float cuanto) {
        c.invulnerableTime = 0;
        c.hurt(c.damageSources().mobAttack(quien), cuanto);
    }

    private static void apaga(boolean si) {
        try {
            java.lang.reflect.Field f = Maestro.class.getDeclaredField("apagadaEnPrueba");
            f.setAccessible(true);
            f.setBoolean(null, si);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void fin(GameTestHelper h, ServerPlayer[] uno) {
        ServerPlayer p = uno[0];
        uno[0] = null;
        p.server.getPlayerList().remove(p);
        h.assertTrue(cuerpos(p).isEmpty(), "quedaron cuerpos al salir");
        suelo(h).forEach(Entity::discard);
        h.succeed();
    }

    // ---------------------------------------------------------------- no se repite ni se pierde

    @GameTest(template = SALA, batch = "a")
    public static void parteConUnoYUnaSolaVez(GameTestHelper h) {
        ServerPlayer[] u = maestro(h);
        ServerPlayer p = u[0];
        son(h, p, 1, 1, "al entrar");
        int id = Maestro.colonia(p).todos().get(0).id;
        h.assertTrue(p.getInventory().countItem(RegistroMaestro.CAMA_OBJETO.get()) == 1 && p.getInventory().countItem(RegistroMaestro.ESPORA.get()) == 1, "no recibió su Cama y su espora");
        for (int i = 0; i < 3; i++) {
            ClaseDePrueba.cambia(p, Maestro.NUMERO);
            h.assertTrue(!Maestro.es(p) && cuerpos(p).isEmpty(), "al dejarla quedó un cuerpo");
            ClaseDePrueba.cambia(p, Maestro.NUMERO);
        }
        son(h, p, 1, 1, "al volver tres veces");
        h.assertTrue(Maestro.colonia(p).todos().get(0).id == id, "no volvió el mismo");
        h.assertTrue(hay(h, p, RegistroMaestro.CAMA_OBJETO.get()) == 1 && hay(h, p, RegistroMaestro.ESPORA.get()) == 1, "se repitió lo que recibe al empezar");
        h.runAfterDelay(65, () -> { son(h, p, 1, 1, "tres segundos después"); fin(h, u); });
    }

    @GameTest(template = SALA, batch = "a")
    public static void pasaPorLasOtrasClases(GameTestHelper h) {
        ServerPlayer[] u = maestro(h);
        ServerPlayer p = u[0];
        ClaseDePrueba.cambia(p, ClaseDePrueba.NUMERO);
        h.assertTrue(cuerpos(p).isEmpty(), "siguió con la 42");
        ClaseDePrueba.cambia(p, ClaseDePrueba.INGENIERO);
        h.assertTrue(cuerpos(p).isEmpty(), "siguió con el Ingeniero");
        ClaseDePrueba.cambia(p, Maestro.NUMERO);
        son(h, p, 1, 1, "al volver");
        // Se va por otro camino: un dato cambiado.
        p.getCapability(PlayerDataEvents.DATA).ifPresent(d -> d.setArchetype(CodeCinisPlayerData.NO_ARCHETYPE));
        h.runAfterDelay(25, () -> {
            h.assertTrue(cuerpos(p).isEmpty(), "quedó un cuerpo sin la clase");
            p.getCapability(PlayerDataEvents.DATA).ifPresent(d -> d.setArchetype(Maestro.NUMERO));
        });
        h.runAfterDelay(50, () -> { son(h, p, 1, 1, "con la clase otra vez"); fin(h, u); });
    }

    @GameTest(template = SALA, batch = "a")
    public static void saleYEntraAlMundo(GameTestHelper h) {
        ServerPlayer[] u = maestro(h);
        Ficha f = Maestro.colonia(u[0]).todos().get(0);
        int id = f.id, hongo = f.hongo;
        cuerpos(u[0]).get(0).setHealth(3);
        for (int i = 0; i < 3; i++) {
            h.runAfterDelay(5 + i * 30, () -> {
                ServerPlayer p = u[0];
                u[0] = null;
                p.server.getPlayerList().remove(p);
                h.assertTrue(cuerpos(p).isEmpty(), "quedó el cuerpo sin su jugador");
                // Lo que quedó en el disco lo lee placeNewPlayer.
                u[0] = entra(h, p.getGameProfile());
            });
            h.runAfterDelay(30 + i * 30, () -> son(h, u[0], 1, 1, "al volver a entrar"));
        }
        h.runAfterDelay(100, () -> {
            Ficha n = Maestro.colonia(u[0]).todos().get(0);
            h.assertTrue(n.id == id && n.hongo == hongo && Math.abs(n.vida - 3) < .5, "volvió distinto: vida " + n.vida);
            fin(h, u);
        });
    }

    @GameTest(template = SALA, batch = "a", timeoutTicks = 200)
    public static void cambiaDeDimension(GameTestHelper h) {
        ServerPlayer[] u = maestro(h);
        ServerPlayer p = u[0];
        ServerLevel otro = p.server.getLevel(Level.NETHER);
        BlockPos b = new BlockPos(40, 100, 40);
        for (int x = -4; x <= 4; x++) for (int z = -4; z <= 4; z++) for (int y = 0; y < 5; y++) otro.setBlockAndUpdate(b.offset(x, y, z), y == 0 ? Blocks.STONE.defaultBlockState() : Blocks.AIR.defaultBlockState());
        p.teleportTo(otro, 40.5, 101, 40.5, 0, 0);
        p.setOnGround(true);
        h.runAfterDelay(45, () -> {
            son(h, p, 1, 1, "en el Nether");
            h.assertTrue(cuerpos(p).get(0).level() == otro, "se quedó en el otro mundo");
            pone(h, p, 6, 6);
        });
        h.runAfterDelay(90, () -> {
            son(h, p, 1, 1, "de vuelta");
            h.assertTrue(cuerpos(p).get(0).level() == h.getLevel(), "se quedó en el Nether");
            fin(h, u);
        });
    }

    /** Quien se queda, se queda: ni la distancia ni nada lo trae de vuelta hasta que lo llamen. */
    @GameTest(template = SALA, batch = "a", timeoutTicks = 200)
    public static void quienEsperaSeQuedaAunqueSeAleje(GameTestHelper h) {
        ServerPlayer[] u = maestro(h);
        ServerPlayer p = u[0];
        p.getInventory().clearContent();
        p.setXRot(89);
        p.setYRot(0);
        // Mirando el suelo le manda esperar, y se va más lejos de lo que antes lo traía de vuelta.
        Maestro.pide(p, Accion.ORDENA);
        h.assertTrue(Maestro.colonia(p).todos().get(0).orden == Ficha.ESPERA, "no se quedó a esperar");
        BlockPos b = h.absolutePos(new BlockPos(6, PISO, 6)).offset(0, 60, 0);
        for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) h.getLevel().setBlockAndUpdate(b.offset(x, -1, z), Blocks.STONE.defaultBlockState());
        p.teleportTo(h.getLevel(), b.getX() + .5, b.getY(), b.getZ() + .5, 0, 0);
        p.setOnGround(true);
        h.runAfterDelay(80, () -> {
            son(h, p, 1, 1, "lejos");
            h.assertTrue(Maestro.colonia(p).todos().get(0).orden == Ficha.ESPERA, "dejó de esperar");
            h.assertTrue(cuerpos(p).get(0).distanceTo(p) > 48, "lo trajo la distancia: está a " + cuerpos(p).get(0).distanceTo(p));
            for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) h.getLevel().setBlockAndUpdate(b.offset(x, -1, z), Blocks.AIR.defaultBlockState());
            pone(h, p, 6, 6);
            fin(h, u);
        });
    }

    @GameTest(template = SALA, batch = "a", timeoutTicks = 1200)
    public static void seAlejaElJugador(GameTestHelper h) {
        ServerPlayer[] u = maestro(h);
        ServerPlayer p = u[0];
        p.getInventory().clearContent();
        // El que lo sigue va con él. Al que se le mandó esperar no lo trae la distancia: eso lo mira quienEsperaSeQuedaAunqueSeAleje.
        h.assertTrue(Maestro.colonia(p).todos().get(0).orden != Ficha.ESPERA, "partió esperando");
        BlockPos b = h.absolutePos(new BlockPos(6, PISO, 6)).offset(0, 60, 900);
        for (int x = -4; x <= 4; x++) for (int z = -4; z <= 4; z++) h.getLevel().setBlockAndUpdate(b.offset(x, -1, z), Blocks.STONE.defaultBlockState());
        p.teleportTo(h.getLevel(), b.getX() + .5, b.getY(), b.getZ() + .5, 0, 0);
        p.setOnGround(true);
        // El servidor de pruebas corre sin pausas y el terreno nuevo tarda: se espera, y nunca puede haber más de uno.
        int[] paso = {0};
        h.onEachTick(() -> h.assertTrue(u[0] == null || cuerpos(p).size() <= 1, "hay más de un cuerpo"));
        h.succeedWhen(() -> {
            son(h, p, 1, 1, paso[0] == 0 ? "lejos" : "de vuelta");
            h.assertTrue(cuerpos(p).get(0).distanceTo(p) < 8, "no llegó: está a " + cuerpos(p).get(0).distanceTo(p));
            if (paso[0]++ == 0) {
                pone(h, p, 6, 6);
                h.fail("falta volver");
            }
            u[0] = null;
            p.server.getPlayerList().remove(p);
            h.assertTrue(cuerpos(p).isEmpty(), "quedaron cuerpos al salir");
        });
    }

    @GameTest(template = SALA, batch = "a", timeoutTicks = 200)
    public static void muereElJugador(GameTestHelper h) {
        ServerPlayer[] u = maestro(h);
        int id = Maestro.colonia(u[0]).todos().get(0).id;
        h.runAfterDelay(5, () -> u[0].hurt(u[0].damageSources().genericKill(), Float.MAX_VALUE));
        h.runAfterDelay(40, () -> {
            h.assertTrue(u[0].isDeadOrDying(), "no murió");
            // Minecraft retira al jugador muerto al segundo; el cuerpo se va con él y vuelve al renacer.
            h.assertTrue(cuerpos(u[0]).size() <= 1, "con su jugador muerto hay " + cuerpos(u[0]).size());
            ServerPlayer n = u[0].server.getPlayerList().respawn(u[0], false);
            u[0] = n;
            pone(h, n, 6, 6);
        });
        h.runAfterDelay(80, () -> {
            son(h, u[0], 1, 1, "al renacer");
            h.assertTrue(Maestro.colonia(u[0]).todos().get(0).id == id, "no es el mismo");
            fin(h, u);
        });
    }

    // ---------------------------------------------------------------- otro mod lo mata, lo borra o lo copia

    @GameTest(template = SALA, batch = "a", timeoutTicks = 300)
    public static void otroModLoBorra(GameTestHelper h) {
        ServerPlayer[] u = maestro(h);
        h.runAfterDelay(5, () -> cuerpos(u[0]).get(0).discard());
        h.runAfterDelay(40, () -> { son(h, u[0], 1, 1, "borrado"); cuerpos(u[0]).get(0).remove(Entity.RemovalReason.KILLED); });
        h.runAfterDelay(80, () -> {
            son(h, u[0], 1, 1, "quitado como muerto");
            h.assertTrue(!Maestro.colonia(u[0]).todos().get(0).caido(), "cayó sin que nadie le pegara");
            cuerpos(u[0]).get(0).setHealth(0);
        });
        h.runAfterDelay(110, () -> {
            son(h, u[0], 1, 1, "sin vida");
            h.assertTrue(Maestro.colonia(u[0]).todos().get(0).caido() && cuerpos(u[0]).get(0).isAlive(), "no quedó caído");
            // Caído, nada lo toca.
            cuerpos(u[0]).get(0).kill();
            cuerpos(u[0]).get(0).die(u[0].damageSources().generic());
        });
        h.runAfterDelay(130, () -> { son(h, u[0], 1, 1, "matado dos veces"); fin(h, u); });
    }

    @GameTest(template = SALA, batch = "a")
    public static void unCuerpoDeMasSeVa(GameTestHelper h) {
        ServerPlayer[] u = maestro(h);
        Esbirro bueno = cuerpos(u[0]).get(0), solo = RegistroMaestro.ESBIRRO.get().create(h.getLevel());
        solo.moveTo(bueno.position());
        h.getLevel().addFreshEntity(solo);
        // Una copia hecha con sus datos no trae dueño: no hay nada que copiar.
        CompoundTag t = new CompoundTag();
        h.assertTrue(!bueno.saveAsPassenger(t) && !bueno.shouldBeSaved(), "el cuerpo se guarda");
        h.runAfterDelay(5, () -> { h.assertTrue(solo.isRemoved() && !bueno.isRemoved(), "sobró o faltó uno"); fin(h, u); });
    }

    // ---------------------------------------------------------------- la Cama

    @GameTest(template = SALA, batch = "b", timeoutTicks = 200)
    public static void laCamaNoRepiteNada(GameTestHelper h) {
        ServerPlayer[] u = maestro(h);
        ServerPlayer p = u[0];
        p.getInventory().clearContent();
        h.setBlock(CAMA, RegistroMaestro.CAMA.get());
        Item espora = RegistroMaestro.ESPORA.get();
        ItemStack tres = HongoItem.de(RegistroMaestro.ESPORA, 1);
        tres.setCount(3);
        usa(h, p, tres);
        usa(h, p, p.getMainHandItem());
        usa(h, p, p.getMainHandItem());
        h.assertTrue(p.getMainHandItem().getCount() == 1, "con dos lugares quedaron " + p.getMainHandItem().getCount());
        // Seca no avanza.
        pasan(h, 60);
        usa(h, p, ItemStack.EMPTY);
        son(h, p, 1, 1, "seca");
        usa(h, p, new ItemStack(Items.WATER_BUCKET));
        h.assertTrue(p.getMainHandItem().is(Items.BUCKET), "no devolvió el balde vacío");
        usa(h, p, new ItemStack(Items.WATER_BUCKET));
        h.assertTrue(p.getMainHandItem().is(Items.WATER_BUCKET), "gastó un balde de más");
        usa(h, p, new ItemStack(Items.BONE_MEAL, 3));
        h.assertTrue(p.getMainHandItem().getCount() == 2, "el abono");
        pasan(h, 10.1F);
        usa(h, p, ItemStack.EMPTY);
        h.assertTrue(Maestro.colonia(p).cuantos() == 2, "con abono no brotó en la mitad");
        usa(h, p, ItemStack.EMPTY);
        h.assertTrue(Maestro.colonia(p).cuantos() == 2, "brotó dos veces, o el otro antes de tiempo");
        // Se rompe con una siembra adentro: cae esa espora, una vez, y la Cama.
        p.getInventory().clearContent();
        h.getLevel().destroyBlock(h.absolutePos(CAMA), true);
        h.runAfterDelay(3, () -> {
            h.assertTrue(hay(h, p, espora) == 1, "cayeron " + hay(h, p, espora) + " esporas y no 1");
            h.assertTrue(hay(h, p, RegistroMaestro.CAMA_OBJETO.get()) == 1, "la Cama no cayó una vez");
        });
        h.runAfterDelay(30, () -> { son(h, p, 2, 2, "al final"); fin(h, u); });
    }

    @GameTest(template = SALA, batch = "b", timeoutTicks = 200)
    public static void nuncaMasDeTres(GameTestHelper h) {
        ServerPlayer[] u = maestro(h);
        ServerPlayer p = u[0];
        h.setBlock(CAMA, RegistroMaestro.CAMA.get());
        for (int i = 0; i < 4; i++) {
            usa(h, p, HongoItem.de(RegistroMaestro.ESPORA, i % 2));
            usa(h, p, new ItemStack(Items.WATER_BUCKET));
            pasan(h, 20.1F);
            usa(h, p, ItemStack.EMPTY);
            usa(h, p, ItemStack.EMPTY);
        }
        h.assertTrue(Maestro.colonia(p).cuantos() == Colonia.TOPE, "hay " + Maestro.colonia(p).cuantos());
        // El cuarto no se pierde: sigue en la Cama.
        CamaBlockEntity c = (CamaBlockEntity) h.getBlockEntity(CAMA);
        h.assertTrue(c.minutos(0) == 0 && c.minutos(1) == 0, "los que no cupieron se perdieron: " + c.minutos(0) + " " + c.minutos(1));
        h.runAfterDelay(45, () -> { son(h, p, 3, 3, "con tres"); fin(h, u); });
    }

    @GameTest(template = SALA, batch = "b")
    public static void quienNoEsDeLaClaseNoLaUsa(GameTestHelper h) {
        ServerPlayer p = entra(h, new GameProfile(UUID.randomUUID(), "humo" + h.getLevel().random.nextInt(99999)));
        p.getInventory().clearContent();
        h.setBlock(CAMA, RegistroMaestro.CAMA.get());
        usa(h, p, HongoItem.de(RegistroMaestro.ESPORA, 0));
        h.assertTrue(p.getMainHandItem().getCount() == 1, "sembró sin la clase");
        usa(h, p, new ItemStack(Items.WATER_BUCKET));
        h.assertTrue(p.getMainHandItem().is(Items.WATER_BUCKET), "el balde se derramó");
        Maestro.pide(p, Accion.ATACA);
        Maestro.pide(p, Accion.LEVANTA);
        h.assertTrue(cuerpos(p).isEmpty(), "salió un esbirro sin la clase");
        p.server.getPlayerList().remove(p);
        h.succeed();
    }

    // ---------------------------------------------------------------- pelear

    @GameTest(template = SALA, batch = "c", timeoutTicks = 200)
    public static void pegaYDejaHastaSeisEsporas(GameTestHelper h) {
        ServerPlayer[] u = maestro(h);
        ServerPlayer p = u[0];
        p.getInventory().clearContent();
        Mob q = enemigo(h, EntityType.HUSK, 6, 8, 100);
        // Que espere lejos: así nadie se come las esporas.
        p.setXRot(89);
        Maestro.pide(p, Accion.ORDENA);
        p.setXRot(0);
        Maestro.pide(p, Accion.ATACA);
        h.assertTrue(Math.abs(q.getHealth() - 96) < .01, "el golpe no hizo 4: " + q.getHealth());
        Maestro.pide(p, Accion.ATACA);
        h.assertTrue(Math.abs(q.getHealth() - 96) < .01, "pegó antes de tiempo");
        for (int i = 1; i < 9; i++) h.runAfterDelay(i * 14, () -> Maestro.pide(p, Accion.ATACA));
        h.runAfterDelay(9 * 14, () -> {
            // Cada espora que ya lleva suma un 8 % al golpe: 4 × (9 + 0,08 × (0+1+2+3+4+5+6+6+6)) = 46,56.
            float debia = 0;
            for (int k = 0; k < 9; k++) debia += 4 * (1 + .08F * Math.min(k, 6));
            h.assertTrue(Math.abs(q.getHealth() - (100 - debia)) < .01, "nueve golpes no hicieron " + debia + ": " + q.getHealth());
            h.assertTrue(esporas(q) == 6, "hay " + esporas(q) + " esporas y no 6");
            q.discard();
            fin(h, u);
        });
    }

    private static int esporas(LivingEntity q) {
        try {
            java.lang.reflect.Method m = Maestro.class.getDeclaredMethod("esporas", LivingEntity.class);
            m.setAccessible(true);
            return (int) m.invoke(null, q);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    @GameTest(template = SALA, batch = "d", timeoutTicks = 300)
    public static void peleaYComeEsporas(GameTestHelper h) {
        ServerPlayer[] u = maestro(h);
        ServerPlayer p = u[0];
        p.getInventory().clearContent();
        Mob q = enemigo(h, EntityType.HUSK, 6, 8, 100);
        cuerpos(p).get(0).setHealth(2);
        Maestro.pide(p, Accion.ATACA);
        h.succeedWhen(() -> {
            h.assertTrue(q.getHealth() < 95.9, "el esbirro todavía no pega");
            // 1,2 y la mitad más por la espora.
            h.assertTrue(Math.abs(q.getHealth() - (96 - 1.8)) < .01, "pegó distinto: " + q.getHealth());
            h.assertTrue(esporas(q) == 0, "no se comió la espora");
            h.assertTrue(cuerpos(p).get(0).getHealth() >= 3, "no sanó");
            q.discard();
            ServerPlayer x = u[0];
            u[0] = null;
            x.server.getPlayerList().remove(x);
        });
    }

    @GameTest(template = SALA, batch = "e", timeoutTicks = 300)
    public static void noHiereAQuienNoDebe(GameTestHelper h) {
        ServerPlayer[] u = maestro(h);
        ServerPlayer p = u[0], otro = entra(h, new GameProfile(UUID.randomUUID(), "humo" + h.getLevel().random.nextInt(99999)));
        pone(h, otro, 4, 6);
        List<LivingEntity> amigos = new ArrayList<>(List.of(otro, p));
        amigos.add(enemigo(h, EntityType.VILLAGER, 8, 8, 20));
        amigos.add(enemigo(h, EntityType.WANDERING_TRADER, 4, 8, 20));
        amigos.add(enemigo(h, EntityType.IRON_GOLEM, 9, 5, 50));
        amigos.add(enemigo(h, EntityType.COW, 4, 4, 10));
        Wolf lobo = (Wolf) enemigo(h, EntityType.WOLF, 8, 4, 20);
        lobo.tame(otro);
        amigos.add(lobo);
        // Aunque alguno venga por el jugador, y aunque otro mod se los ponga de blanco.
        lobo.setTarget(p);
        Maestro.pide(p, Accion.CUIDA);
        Esbirro c = cuerpos(p).get(0);
        h.onEachTick(() -> {
            if (u[0] == null || c.isRemoved()) return;
            LivingEntity x = amigos.get(c.tickCount / 10 % amigos.size());
            c.setTarget(x);
            c.moveTo(x.getX() + .8, x.getY(), x.getZ(), 0, 0);
        });
        // Todo golpe que reciban queda anotado con su autor.
        List<String> golpes = new java.util.concurrent.CopyOnWriteArrayList<>();
        java.util.function.Consumer<net.minecraftforge.event.entity.living.LivingHurtEvent> oye = ev -> {
            if (amigos.contains(ev.getEntity())) golpes.add((ev.getSource().getEntity() instanceof Esbirro ? "ESBIRRO " : "otro ") + ev.getSource() + " a " + ev.getEntity().getType() + " " + ev.getAmount());
        };
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(net.minecraftforge.eventbus.api.EventPriority.NORMAL, false, net.minecraftforge.event.entity.living.LivingHurtEvent.class, oye);
        for (LivingEntity x : amigos) h.assertTrue(!Maestro.enemigo(x, p), "cuenta como enemigo: " + x.getType());
        h.assertTrue(!c.hurt(p.damageSources().playerAttack(p), 5) && !c.hurt(p.damageSources().playerAttack(otro), 5), "un jugador lo hirió");
        h.runAfterDelay(200, () -> {
            net.minecraftforge.common.MinecraftForge.EVENT_BUS.unregister(oye);
            golpes.forEach(g -> System.out.println("GOLPE " + g));
            h.assertTrue(golpes.stream().noneMatch(g -> g.startsWith("ESBIRRO")), "hirió: " + golpes);
            for (LivingEntity x : amigos) if (!(x instanceof ServerPlayer)) x.discard();
            otro.server.getPlayerList().remove(otro);
            fin(h, u);
        });
    }

    // ---------------------------------------------------------------- esconderse, caer, levantarse, morir

    @GameTest(template = SALA, batch = "f", timeoutTicks = 300)
    public static void seEscondeUnaVezCaeYSeLevanta(GameTestHelper h) {
        ServerPlayer[] u = maestro(h);
        ServerPlayer p = u[0];
        Mob q = enemigo(h, EntityType.HUSK, 11, 11, 100);
        Esbirro c = cuerpos(p).get(0);
        h.runAfterDelay(3, () -> {
            golpea(c, q, 50);
            h.assertTrue(c.estado() == Esbirro.ESCONDIDO && Math.abs(c.getHealth() - .9) < .01, "no se escondió: " + c.estado() + " con " + c.getHealth());
            q.setTarget(c);
            h.assertTrue(q.getTarget() != c, "lo siguen buscando escondido");
            golpea(c, q, 50);
            h.assertTrue(c.estado() == Esbirro.CAIDO && Maestro.colonia(p).todos().get(0).caido(), "no cayó al segundo golpe");
            pone(h, p, 6, 6);
        });
        // Una pasada corta no alcanza; seguidas, sí.
        h.runAfterDelay(200, () -> { p.teleportTo(h.getLevel(), c.getX() + 1, c.getY(), c.getZ(), 0, 0); Maestro.pide(p, Accion.LEVANTA); });
        h.runAfterDelay(260, () -> h.assertTrue(c.estado() == Esbirro.CAIDO, "se levantó sin mantener"));
        for (int i = 0; i <= 6; i++) h.runAfterDelay(262 + i * 5, () -> Maestro.pide(p, Accion.LEVANTA));
        h.runAfterDelay(294, () -> {
            h.assertTrue(c.estado() == Esbirro.DE_PIE && !Maestro.colonia(p).todos().get(0).caido(), "no se levantó");
            son(h, p, 1, 1, "de pie");
            h.assertTrue(suelo(h).stream().noneMatch(e -> e.getItem().is(RegistroMaestro.SOMBRERO.get())), "dejó su sombrero vivo");
            q.discard();
            fin(h, u);
        });
    }

    @GameTest(template = SALA, batch = "g", timeoutTicks = 600)
    public static void mueren20SegundosYDejanLoSuyo(GameTestHelper h) {
        ServerPlayer[] u = maestro(h);
        ServerPlayer p = u[0];
        p.getInventory().clearContent();
        pone(h, p, 2, 2);
        Esbirro c = cuerpos(p).get(0);
        c.moveTo(Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(10, PISO, 10))));
        c.kill();
        h.runAfterDelay(385, () -> son(h, p, 1, 1, "a los 19 segundos"));
        h.runAfterDelay(430, () -> {
            son(h, p, 0, 0, "a los 21 segundos");
            h.assertTrue(hay(h, p, RegistroMaestro.SOMBRERO.get()) == 1 && hay(h, p, RegistroMaestro.ESPORA.get()) == 1, "no dejó un sombrero y una espora");
        });
        // Muerto de verdad: ni al salir y entrar, ni al volver a la clase, aparece otro.
        h.runAfterDelay(440, () -> {
            u[0] = null;
            p.server.getPlayerList().remove(p);
            u[0] = entra(h, p.getGameProfile());
            ClaseDePrueba.cambia(u[0], Maestro.NUMERO);
            ClaseDePrueba.cambia(u[0], Maestro.NUMERO);
        });
        h.runAfterDelay(470, () -> {
            son(h, u[0], 0, 0, "después de morir");
            h.assertTrue(hay(h, u[0], RegistroMaestro.SOMBRERO.get()) == 1, "se repitió el sombrero");
            fin(h, u);
        });
    }

    @GameTest(template = SALA, batch = "h", timeoutTicks = 700)
    public static void caidoYSuJugadorEnOtroMundo(GameTestHelper h) {
        ServerPlayer[] u = maestro(h);
        ServerPlayer p = u[0];
        p.getInventory().clearContent();
        cuerpos(p).get(0).kill();
        ServerLevel otro = p.server.getLevel(Level.NETHER);
        p.teleportTo(otro, 40.5, 101, 40.5, 0, 0);
        h.runAfterDelay(60, () -> {
            h.assertTrue(cuerpos(p).isEmpty() && Maestro.colonia(p).cuantos() == 1, "el caído cruzó con él");
            // Sale del mundo caído y vuelve: sigue caído, no se salva ni muere dos veces.
            u[0] = null;
            p.server.getPlayerList().remove(p);
            u[0] = entra(h, p.getGameProfile());
        });
        h.runAfterDelay(100, () -> { son(h, u[0], 1, 1, "de vuelta donde cayó"); h.assertTrue(cuerpos(u[0]).get(0).estado() == Esbirro.CAIDO, "se levantó solo"); });
        // Con margen: al volver a entrar su cuenta parte de lo último guardado, y la revisión es una vez por segundo.
        h.runAfterDelay(540, () -> {
            son(h, u[0], 0, 0, "al final");
            h.assertTrue(hay(h, u[0], RegistroMaestro.SOMBRERO.get()) == 1 && hay(h, u[0], RegistroMaestro.ESPORA.get()) == 1, "no dejó lo suyo una vez");
            fin(h, u);
        });
    }

    // ---------------------------------------------------------------- crecer, buscar, apagar

    @GameTest(template = SALA, batch = "i", timeoutTicks = 400)
    public static void creceConTresLecciones(GameTestHelper h) {
        ServerPlayer[] u = maestro(h);
        ServerPlayer p = u[0];
        p.getInventory().clearContent();
        Ficha f = Maestro.colonia(p).todos().get(0);
        long[] dia = {h.getLevel().getDayTime()};
        for (int i = 0; i < 4; i++) {
            int n = i;
            h.runAfterDelay(1 + i * 60, () -> {
                // La cuarta, al día siguiente: hoy solo valen dos.
                if (n == 3) {
                    h.assertTrue(f.lecciones == 2 && f.etapa == Ramas.BROTE, "en un día aprendió " + f.lecciones);
                    h.getLevel().setDayTime(dia[0] + 24000);
                }
                p.getInventory().clearContent();
                p.getInventory().setItem(0, new ItemStack(Items.ROTTEN_FLESH));
                enemigo(h, EntityType.HUSK, 6, 8, 5);
                pone(h, p, 6, 6);
                cuerpos(p).get(0).moveTo(p.getX() + 1, p.getY(), p.getZ() + 1);
                Maestro.pide(p, Accion.ATACA);
            });
        }
        h.runAfterDelay(240, () -> {
            h.getLevel().setDayTime(dia[0]);
            h.assertTrue(f.etapa == Ramas.JOVEN && f.lecciones == 0, "no creció: etapa " + f.etapa + ", lecciones " + f.lecciones);
            Esbirro c = cuerpos(p).get(0);
            h.assertTrue(c.getMaxHealth() == 12 && Math.abs(c.getBbHeight() - .7) < .01, "no cambió de porte");
            fin(h, u);
        });
    }

    @GameTest(template = SALA, batch = "j", timeoutTicks = 700)
    public static void buscaYTraeSinCopiar(GameTestHelper h) {
        ServerPlayer[] u = maestro(h);
        ServerPlayer p = u[0];
        p.getInventory().clearContent();
        pone(h, p, 3, 3);
        Vec3 v = Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(10, PISO, 10)));
        ItemEntity x = new ItemEntity(h.getLevel(), v.x, v.y, v.z, new ItemStack(Items.DIAMOND, 5), 0, 0, 0);
        h.getLevel().addFreshEntity(x);
        Maestro.pide(p, Accion.BUSCA);
        h.succeedWhen(() -> {
            h.assertTrue(hay(h, p, Items.DIAMOND) == 5, "hay " + hay(h, p, Items.DIAMOND) + " diamantes y no 5");
            h.assertTrue(!x.isAlive() || x.distanceTo(p) < 2, "todavía no lo trae");
            h.assertTrue(Maestro.colonia(p).todos().get(0).orden == Ficha.SIGUE, "no volvió a seguirlo");
            ServerPlayer n = u[0];
            u[0] = null;
            n.server.getPlayerList().remove(n);
            suelo(h).forEach(Entity::discard);
        });
    }

    /** Sola en su tanda: apaga la clase para todos. */
    @GameTest(template = SALA, batch = "z", timeoutTicks = 200)
    public static void apagadaNoRompeNada(GameTestHelper h) {
        ServerPlayer[] u = maestro(h);
        h.setBlock(CAMA, RegistroMaestro.CAMA.get());
        usa(h, u[0], HongoItem.de(RegistroMaestro.ESPORA, 1));
        int id = Maestro.colonia(u[0]).todos().get(0).id;
        apaga(true);
        try {
            for (int i = 0; i < 25; i++) { u[0].tickCount++; u[0].doTick(); }
            h.assertTrue(cuerpos(u[0]).isEmpty(), "apagada, quedó un cuerpo");
            usa(h, u[0], HongoItem.de(RegistroMaestro.ESPORA, 1));
            h.assertTrue(u[0].getMainHandItem().getCount() == 1, "apagada, la Cama siembra");
            ServerPlayer p = u[0];
            u[0] = null;
            p.server.getPlayerList().remove(p);
            p = entra(h, p.getGameProfile());
            h.assertTrue(p.getCapability(PlayerDataEvents.DATA).map(CodeCinisPlayerData::archetype).orElse(-9) != Maestro.NUMERO, "siguió con la clase apagada");
            h.assertTrue(!ClaseDePrueba.cambia(p, Maestro.NUMERO), "entró a una clase apagada");
            u[0] = p;
        } finally {
            apaga(false);
        }
        h.assertTrue(((CamaBlockEntity) h.getBlockEntity(CAMA)).minutos(0) == 20, "se perdió lo sembrado");
        ClaseDePrueba.cambia(u[0], Maestro.NUMERO);
        son(h, u[0], 1, 1, "encendida otra vez");
        h.assertTrue(Maestro.colonia(u[0]).todos().get(0).id == id, "no volvió el mismo");
        fin(h, u);
    }
}
