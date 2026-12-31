package com.codecinis.humo;

import com.codecinis.core.CodeCinisPlayerData;
import com.codecinis.core.PlayerDataEvents;
import com.codecinis.core.viva.Hecho;
import com.codecinis.soberano.ClaseDePrueba;
import com.codecinis.viva.Conjuro;
import com.codecinis.viva.ClaseViva;
import com.codecinis.viva.Portador;
import com.codecinis.viva.Vivas;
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

/** Lo que usan todas las pruebas de Híbridas B: un jugador de verdad en un servidor de verdad. */
class Banco {
    static final int PISO = 2;
    static final String SALA = "sima";

    /**
     * La sala no trae paredes ni techo y queda enterrada: por ahí caía grava y entraba agua o lava, en unas corridas sí y en otras no.
     * Se cierra con piedra por fuera, sin ocupar nada de adentro.
     */
    /** Las salas que ya se despejaron en esta corrida. */
    private static final java.util.Set<BlockPos> DESPEJADAS = new java.util.HashSet<>();

    /**
     * Saca de la sala a los seres que dejaron pruebas anteriores, una sola vez y antes de que la prueba ponga los suyos.
     * El juego reparte las salas tanda por tanda y a veces una cae sobre el lugar de otra más vieja; sus enemigos, que nadie retiró,
     * vuelven a cargarse un instante después de que el juego limpia. En la actualización 7 una prueba partió con 25 de más.
     */
    static void despeja(GameTestHelper h) {
        if (!DESPEJADAS.add(h.absolutePos(BlockPos.ZERO))) return;
        // Solo al empezar: una prueba que trae a su jugador más tarde ya puso a los suyos, y no hay que llevárselos.
        if (h.getTick() > 0) return;
        var caja = new net.minecraft.world.phys.AABB(h.absolutePos(new BlockPos(-1, 0, -1)), h.absolutePos(new BlockPos(14, 13, 14)));
        for (var e : h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.Entity.class, caja, e -> !(e instanceof net.minecraft.world.entity.player.Player))) e.discard();
    }

    static void cierra(GameTestHelper h) {
        despeja(h);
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
        campo(p, "spawnInvulnerableTime", 0);          // si no, los tres primeros segundos nada lo hiere
        pone(h, p, 6, 6);
        return p;
    }

    static ServerPlayer con(GameTestHelper h, int clase) {
        ServerPlayer p = entra(h, new GameProfile(UUID.randomUUID(), "hb" + h.getLevel().random.nextInt(999999)));
        p.getInventory().clearContent();
        h.assertTrue(ClaseDePrueba.cambia(p, clase), "no entró a la clase");
        h.assertTrue(Vivas.de(p) != null && Vivas.de(p).clase.numero == clase, "la base no lo atiende");
        return p;
    }

    static void pone(GameTestHelper h, ServerPlayer p, double x, double z) {
        Vec3 v = Vec3.atLowerCornerOf(h.absolutePos(BlockPos.ZERO)).add(x + .5, PISO, z + .5);
        p.teleportTo(h.getLevel(), v.x, v.y, v.z, 0, 0);
        // teleportTo no gira la cabeza, y el juego crea al jugador con ella torcida al azar hasta seis grados: así miraba a otro lado.
        p.setYHeadRot(0);
        p.setOnGround(true);
    }

    static void mira(ServerPlayer p, Vec3 a) { p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, a); }
    static void mira(GameTestHelper h, ServerPlayer p, BlockPos b) { mira(p, Vec3.atCenterOf(h.absolutePos(b))); }

    static Mob enemigo(GameTestHelper h, EntityType<? extends Mob> t, int x, int z, float vida) {
        Mob q = h.spawnWithNoFreeWill(t, new BlockPos(x, PISO, z));
        q.getAttribute(Attributes.MAX_HEALTH).setBaseValue(vida);
        q.getAttribute(Attributes.ARMOR).setBaseValue(0);
        q.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1);
        q.setHealth(vida);
        return q;
    }
    static Mob enemigo(GameTestHelper h, int x, int z, float vida) { return enemigo(h, EntityType.ZOMBIE, x, z, vida); }

    static int hay(ServerPlayer p, Item i) { return p.getInventory().countItem(i); }
    static void lleva(ServerPlayer p, Item i, int n) { p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(i, n)); }
    static void guarda(ServerPlayer p, Item i, int n) { p.getInventory().setItem(20, new ItemStack(i, n)); }
    static CodeCinisPlayerData datos(ServerPlayer p) { return p.getCapability(PlayerDataEvents.DATA).orElseThrow(IllegalStateException::new); }
    static void hechos(ServerPlayer p, Hecho k, int n) { for (int i = 0; i < n; i++) Vivas.de(p).avisa(k, 1, null); }

    /** Lanza uno de sus dos conjuros sin el libro. */
    static boolean conjuro(ServerPlayer p, int cual, int fuerza) {
        try {
            java.lang.reflect.Method m = buscado(Vivas.de(p).clase);
            m.setAccessible(true);
            return ((Conjuro[]) m.invoke(Vivas.de(p).clase))[cual].hace().lanza(Vivas.de(p), fuerza);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }
    private static java.lang.reflect.Method buscado(ClaseViva c) throws NoSuchMethodException { return c.getClass().getDeclaredMethod("conjuros"); }

    static Object campo(Object o, String n) {
        try {
            java.lang.reflect.Field f = o.getClass().getDeclaredField(n);
            f.setAccessible(true);
            return f.get(o);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }
    static void campo(Object o, String n, Object v) {
        try {
            java.lang.reflect.Field f = o.getClass().getDeclaredField(n);
            f.setAccessible(true);
            f.set(o, v);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    /** La luz se calcula aparte, y el servidor de pruebas corre sin freno: se la espera hasta un segundo. */
    static void esperaLuz(GameTestHelper h, BlockPos b) {
        for (int i = 0; i < 200 && h.getLevel().getMaxLocalRawBrightness(h.absolutePos(b)) < 9; i++) {
            ((net.minecraft.server.level.ThreadedLevelLightEngine) h.getLevel().getLightEngine()).tryScheduleUpdate();
            try { Thread.sleep(5); } catch (InterruptedException e) { return; }
        }
    }

    static void fin(GameTestHelper h, ServerPlayer... todos) {
        for (ServerPlayer p : todos) {
            p.server.getPlayerList().remove(p);
            h.assertTrue(Vivas.de(p) == null, "la base lo sigue atendiendo después de salir");
        }
        h.getLevel().getEntitiesOfClass(Entity.class, new AABB(h.absolutePos(BlockPos.ZERO), h.absolutePos(new BlockPos(13, 9, 13))), e -> !(e instanceof ServerPlayer)).forEach(Entity::discard);
        // Una línea por prueba: si después se cae el servidor, se sabe igual cuáles pasaron.
        System.out.println("DICE bien: " + StackWalker.getInstance().walk(s -> s.filter(f -> !f.getMethodName().equals("fin")).findFirst().map(f -> f.getClassName().replaceAll(".*\\.", "") + " " + f.getMethodName().replaceAll("lambda\\$(\\w+)\\$\\d+", "$1")).orElse("?")));
        h.succeed();
    }
}
