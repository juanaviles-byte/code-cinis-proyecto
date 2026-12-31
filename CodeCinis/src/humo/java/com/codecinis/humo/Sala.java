package com.codecinis.humo;

import com.codecinis.core.CodeCinisColecciones;
import com.codecinis.core.CodeCinisPlayerData;
import com.codecinis.core.PlayerDataEvents;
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
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Lo que usan todas las pruebas de las clases puras. */
final class Sala {
    static final int PISO = 2;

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
        // En fácil, el juego le baja el daño a los monstruos.
        l.getServer().setDifficulty(net.minecraft.world.Difficulty.NORMAL, true);
        ServerPlayer p = new ServerPlayer(l.getServer(), l, quien);
        Connection c = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(c);
        l.getServer().getPlayerList().placeNewPlayer(c, p);
        p.setGameMode(GameType.SURVIVAL);
        // Recién entrado, el juego no deja que lo hieran por tres segundos.
        try {
            var f = ServerPlayer.class.getDeclaredField("spawnInvulnerableTime");
            f.setAccessible(true);
            f.setInt(p, 0);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
        pone(h, p, 6, 6);
        return p;
    }

    static ServerPlayer con(GameTestHelper h, int clase) {
        ServerPlayer p = entra(h, new GameProfile(UUID.randomUUID(), "pura" + h.getLevel().random.nextInt(99999)));
        p.getInventory().clearContent();
        h.assertTrue(ClaseDePrueba.cambia(p, clase), "no entró a la clase " + clase);
        h.assertTrue(Vivas.de(p) != null && Vivas.de(p).clase.numero == clase, "la base no lo atiende");
        return p;
    }

    static Portador j(ServerPlayer p) { return Vivas.de(p); }

    static Vec3 punto(GameTestHelper h, double x, double y, double z) { return Vec3.atLowerCornerOf(h.absolutePos(BlockPos.ZERO)).add(x, y, z); }

    static void pone(GameTestHelper h, ServerPlayer p, double x, double z) {
        Vec3 v = punto(h, x + .5, PISO, z + .5);
        p.teleportTo(h.getLevel(), v.x, v.y, v.z, 0, 0);
        // teleportTo no gira la cabeza, y el juego crea al jugador con ella torcida al azar hasta seis grados: así miraba a otro lado.
        p.setYHeadRot(0);
        p.setOnGround(true);
    }

    static void mira(ServerPlayer p, Vec3 a) { p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, a); }
    static void mira(ServerPlayer p, Entity q) { mira(p, q.getBoundingBox().getCenter()); }

    static Mob enemigo(GameTestHelper h, int x, int z, float vida) {
        Mob q = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(x, PISO, z));
        q.getAttribute(Attributes.MAX_HEALTH).setBaseValue(vida);
        q.getAttribute(Attributes.ARMOR).setBaseValue(0);
        q.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1);
        q.setHealth(vida);
        return q;
    }

    static void golpe(ServerPlayer p) { Vivas.pide(p, Accion.GOLPE); }
    static void usa(ServerPlayer p) { Vivas.pide(p, Accion.USA); }
    static void cambia(ServerPlayer p) { Vivas.pide(p, Accion.CAMBIA); }
    static void ordena(ServerPlayer p) { Vivas.pide(p, Accion.ORDENA); }
    /** R2 apretado y soltado después de esos ticks. El toque que lo empieza también golpea. */
    static void mantiene(GameTestHelper h, ServerPlayer p, int desde, int ticks) {
        h.runAfterDelay(desde, () -> golpe(p));
        h.runAfterDelay(desde + 9, () -> Vivas.pide(p, Accion.ESPECIAL));
        for (int i = 14; i < ticks; i += 5) h.runAfterDelay(desde + i, () -> Vivas.pide(p, Accion.SOSTIENE));
        h.runAfterDelay(desde + ticks, () -> Vivas.pide(p, Accion.SUELTA));
    }
    static void usaAgachado(ServerPlayer p) {
        p.setShiftKeyDown(true);
        usa(p);
        p.setShiftKeyDown(false);
    }

    static void mano(ServerPlayer p, Item i, int n) { p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(i, n)); }
    static int hay(ServerPlayer p, Item i) { return p.getInventory().countItem(i); }
    static CodeCinisPlayerData datos(ServerPlayer p) { return p.getCapability(PlayerDataEvents.DATA).orElseThrow(IllegalStateException::new); }
    static boolean pagina(ServerPlayer p, int n) { return CodeCinisColecciones.get(p.server).of(p.getUUID()).hasPage(n); }
    /** Lanza uno de sus dos conjuros sin pasar por el libro: 0 o 1. */
    static boolean conjuro(ServerPlayer p, int cual, int fuerza) {
        try {
            var m = com.codecinis.viva.ClaseViva.class.getDeclaredMethod("conjuros");
            m.setAccessible(true);
            return ((com.codecinis.viva.Conjuro[]) m.invoke(j(p).clase))[cual].hace().lanza(j(p), fuerza);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    static void igual(GameTestHelper h, double hay, double espera, String que) { h.assertTrue(Math.abs(hay - espera) < .06, que + ": hay " + hay + " y debía ser " + espera); }

    static void fin(GameTestHelper h, ServerPlayer... todos) {
        for (ServerPlayer p : todos) {
            p.server.getPlayerList().remove(p);
            h.assertTrue(Vivas.de(p) == null, "la base lo sigue atendiendo después de salir");
        }
        AABB sala = new AABB(h.absolutePos(new BlockPos(-2, 0, -2)), h.absolutePos(new BlockPos(15, 12, 15)));
        h.getLevel().getEntitiesOfClass(Entity.class, sala, e -> !(e instanceof ServerPlayer)).forEach(Entity::discard);
        h.succeed();
    }

    private Sala() { }
}
