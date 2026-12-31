package com.codecinis.humo;

import com.codecinis.CodeCinis;
import com.codecinis.core.CodeCinisColecciones;
import com.codecinis.core.CodeCinisPlayerData;
import com.codecinis.core.PlayerDataEvents;
import com.codecinis.core.viva.Hecho;
import com.codecinis.magic.Spells;
import com.codecinis.soberano.ClaseDePrueba;
import com.codecinis.viva.Portador;
import com.codecinis.viva.Vivas;
import com.codecinis.viva.Vivas.Accion;
import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Lo que comparten las pruebas de Híbridas A. */
final class AyudaHibridasA {
    static final int PISO = 2;
    static final String SALA = "sima";

    private AyudaHibridasA() { }

    /**
     * La sala no trae paredes ni techo y queda enterrada: por ahí caía grava y entraba agua o lava, en unas corridas sí y en otras no.
     * Se cierra con piedra por fuera, sin ocupar nada de adentro.
     */
    static void cierra(GameTestHelper h) {
        Banco.despeja(h);
        var l = h.getLevel();
        var piedra = net.minecraft.world.level.block.Blocks.SMOOTH_STONE.defaultBlockState();
        // El techo queda alto: mirar hacia arriba tiene que seguir siendo mirar al aire. Lo que ya es firme no se toca, para no mover la luz.
        for (int x = -1; x <= 13; x++) for (int z = -1; z <= 13; z++) for (int y = 1; y <= 12; y++) {
            BlockPos b = h.absolutePos(new BlockPos(x, y, z));
            var s = l.getBlockState(b);
            if (y < 12 && x >= 0 && x <= 12 && z >= 0 && z <= 12) {
                if (y >= 7 && !s.isAir()) l.setBlock(b, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2);
            } else if (!s.isSolidRender(l, b) || s.getBlock() instanceof net.minecraft.world.level.block.FallingBlock) l.setBlock(b, piedra, 2);
        }
    }

    static ServerPlayer entra(GameTestHelper h, GameProfile quien) {
        ServerLevel l = h.getLevel();
        cierra(h);
        ServerPlayer p = new ServerPlayer(l.getServer(), l, quien);
        Connection c = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(c);
        l.getServer().getPlayerList().placeNewPlayer(c, p);
        p.setGameMode(GameType.SURVIVAL);
        pone(h, p, 6, 6);
        return p;
    }

    static ServerPlayer con(GameTestHelper h, int clase) {
        ServerPlayer p = entra(h, new GameProfile(UUID.randomUUID(), "ha" + h.getLevel().random.nextInt(999999)));
        p.getInventory().clearContent();
        h.assertTrue(ClaseDePrueba.cambia(p, clase), "no entró a la clase");
        h.assertTrue(Vivas.de(p) != null && Vivas.de(p).clase.numero == clase, "la base no lo atiende");
        return p;
    }

    static void pone(GameTestHelper h, ServerPlayer p, double x, double z) { pone(h, p, x, PISO, z); }

    static void pone(GameTestHelper h, ServerPlayer p, double x, double y, double z) {
        Vec3 v = punto(h, x, y, z);
        p.teleportTo(h.getLevel(), v.x, v.y, v.z, p.getYRot(), p.getXRot());
        // teleportTo no gira la cabeza, y el juego crea al jugador con ella torcida al azar hasta seis grados: así miraba a otro lado.
        p.setYHeadRot(p.getYRot());
        p.setOnGround(true);
    }

    static Vec3 punto(GameTestHelper h, double x, double y, double z) { return Vec3.atLowerCornerOf(h.absolutePos(BlockPos.ZERO)).add(x + .5, y, z + .5); }

    static void mira(ServerPlayer p, Vec3 a) { p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, a); }
    static void mira(ServerPlayer p, Entity q) { mira(p, q.getEyePosition()); }
    static void mira(GameTestHelper h, ServerPlayer p, BlockPos b) { mira(p, Vec3.atCenterOf(h.absolutePos(b))); }

    /** Zombi quieto, sin armadura, que ya persigue a ese jugador. */
    static Mob enemigo(GameTestHelper h, double x, double z, float vida, ServerPlayer aQuien) {
        Mob q = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos((int) x, PISO, (int) z));
        q.getAttribute(Attributes.MAX_HEALTH).setBaseValue(vida);
        q.getAttribute(Attributes.ARMOR).setBaseValue(0);
        q.setHealth(vida);
        q.setTarget(aQuien);
        return q;
    }

    static void firme(Mob q, double cuanto) { q.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(cuanto); }

    /** Deja esas cosas en la barra, desde la primera casilla. */
    static void barra(ServerPlayer p, ItemStack... s) {
        for (int i = 0; i < s.length; i++) p.getInventory().setItem(i, s[i]);
        p.getInventory().selected = 0;
    }

    static void usa(ServerPlayer p) { Vivas.pide(p, Accion.USA); }
    static void golpe(ServerPlayer p) { Vivas.pide(p, Accion.GOLPE); }

    /** Aprieta, llega al especial y suelta. */
    static void mantiene(GameTestHelper h, ServerPlayer p, int cuando) {
        h.runAfterDelay(cuando, () -> Vivas.pide(p, Accion.GOLPE));
        h.runAfterDelay(cuando + 9, () -> Vivas.pide(p, Accion.ESPECIAL));
        h.runAfterDelay(cuando + 12, () -> Vivas.pide(p, Accion.SUELTA));
    }

    /** Camina en redondo, a paso parejo: una vuelta cada ochenta ticks. */
    static void pasea(GameTestHelper h, ServerPlayer p, int desde, int ticks, double x, double z, double radio) {
        for (int i = 0; i <= ticks; i += 2) {
            double a = i / 80.0 * Math.PI * 2;
            h.runAfterDelay(desde + i, () -> pone(h, p, x + radio * Math.sin(a), z - radio * Math.cos(a)));
        }
    }

    static void lleva(ServerPlayer p, Item i, int n) { p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(i, n)); }
    static int hay(ServerPlayer p, Item i) { return p.getInventory().countItem(i); }
    static void rango(ServerPlayer p, int r) {
        Portador j = Vivas.de(p);
        try {
            java.lang.reflect.Field f = j.vivo.getClass().getDeclaredField("rango");
            f.setAccessible(true);
            f.setInt(j.vivo, r);
        } catch (ReflectiveOperationException e) { throw new IllegalStateException(e); }
    }

    static CodeCinisPlayerData datos(ServerPlayer p) { return p.getCapability(PlayerDataEvents.DATA).orElseThrow(IllegalStateException::new); }

    /** Lanza por el libro, como el jugador: el primero o el segundo de los suyos. */
    static void lanza(ServerPlayer p, int cual) {
        if (hay(p, CodeCinis.BOOK.get()) == 0) p.getInventory().add(new ItemStack(CodeCinis.BOOK.get()));
        datos(p).setOpenPair(cual);
        Spells.cast(p);
    }

    /** El número del director para esa clase, o el de fábrica: las pruebas no fijan ninguno. */
    static float n(ServerPlayer p, String clave, float deFabrica) { return Vivas.de(p).n(clave, deFabrica); }

    /** Que haya perdido eso, contando desde donde estaba. */
    static void perdio(GameTestHelper h, Mob q, float antes, float cuanto, String que) {
        h.assertTrue(Math.abs(antes - q.getHealth() - cuanto) < .05F, que + ": perdió " + (antes - q.getHealth()) + " y tocaba " + cuanto);
    }

    /** Entrar, salir del mundo, volver, morir, renacer, Nether y pasar por otra clase: lo suyo sigue, y no queda nada de más. */
    static void vaYVuelve(GameTestHelper h, int clase) {
        ServerPlayer[] u = {con(h, clase)};
        int a = 800 + 2 * clase;
        h.assertTrue(CodeCinisColecciones.get(u[0].server).of(u[0].getUUID()).hasPage(a) && datos(u[0]).bookmark(0, false) == a && datos(u[0]).bookmark(0, true) == a + 1, "sus conjuros no quedaron en el libro");
        Vivas.de(u[0]).vivo.propio(3, 7);
        for (Accion x : Accion.values()) Vivas.pide(u[0], x);
        int guardado = Vivas.de(u[0]).vivo.propio(3);
        GameProfile quien = u[0].getGameProfile();
        u[0].server.getPlayerList().remove(u[0]);
        u[0] = entra(h, quien);
        h.assertTrue(Vivas.de(u[0]) != null && Vivas.de(u[0]).vivo.propio(3) == guardado, "al volver olvidó lo suyo");
        h.runAfterDelay(25, () -> u[0].hurt(u[0].damageSources().genericKill(), Float.MAX_VALUE));
        h.runAfterDelay(50, () -> {
            u[0] = u[0].server.getPlayerList().respawn(u[0], false);
            pone(h, u[0], 6, 6);
            h.assertTrue(Vivas.de(u[0]) != null && Vivas.de(u[0]).p == u[0], "al renacer se perdió");
            for (Accion x : Accion.values()) Vivas.pide(u[0], x);
            u[0].teleportTo(u[0].server.getLevel(Level.NETHER), 40.5, 101, 40.5, 0, 0);
        });
        h.runAfterDelay(80, () -> {
            for (Accion x : Accion.values()) Vivas.pide(u[0], x);
            pone(h, u[0], 6, 6);
            h.assertTrue(ClaseDePrueba.cambia(u[0], 42) && Vivas.de(u[0]) == null, "no pasó a otra clase");
            h.assertTrue(!CodeCinisColecciones.get(u[0].server).of(u[0].getUUID()).hasPage(a), "dejó sus páginas");
            h.assertTrue(ClaseDePrueba.cambia(u[0], clase) && Vivas.de(u[0]).vivo.propio(3) == guardado, "al volver a la clase olvidó lo suyo");
        });
        h.runAfterDelay(110, () -> fin(h, u[0]));
    }

    /** Lo que cuesta su revisión de cada segundo, en microsegundos. */
    static double segundo(ServerPlayer p) {
        try {
            java.lang.reflect.Method m = Vivas.class.getDeclaredMethod("segundo", Portador.class);
            m.setAccessible(true);
            Portador j = Vivas.de(p);
            for (int i = 0; i < 3000; i++) m.invoke(null, j);
            long a = System.nanoTime();
            for (int i = 0; i < 5000; i++) m.invoke(null, j);
            return (System.nanoTime() - a) / 1000.0 / 5000;
        } catch (ReflectiveOperationException e) { throw new IllegalStateException(e); }
    }

    static void fin(GameTestHelper h, ServerPlayer... todos) {
        for (ServerPlayer p : todos) p.server.getPlayerList().remove(p);
        h.getLevel().getEntitiesOfClass(Entity.class, new AABB(h.absolutePos(BlockPos.ZERO), h.absolutePos(new BlockPos(13, 9, 13))), e -> !(e instanceof ServerPlayer)).forEach(Entity::discard);
        h.succeed();
    }
}
