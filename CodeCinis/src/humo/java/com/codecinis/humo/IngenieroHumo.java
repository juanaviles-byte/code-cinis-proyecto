package com.codecinis.humo;

import com.codecinis.CodeCinis;
import com.codecinis.core.piel.Arma;
import com.codecinis.core.piel.Especial;
import com.codecinis.core.piel.Piel;
import com.codecinis.ingeniero.Ingeniero;
import com.codecinis.ingeniero.Ingeniero.Accion;
import com.codecinis.ingeniero.Virote;
import com.codecinis.soberano.ClaseDePrueba;
import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.game.ClientboundAnimatePacket;
import net.minecraft.network.protocol.game.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Los tres especiales y las respuestas del Ingeniero, con un jugador de servidor de verdad y por el mismo camino que un pedido del mando. */
@GameTestHolder("codecinis_humo")
@PrefixGameTestTemplate(false)
public final class IngenieroHumo {
    private static final int PISO = 2;
    private static final String SALA = "sima";
    private static final Map<UUID, EmbeddedChannel> CABLE = new HashMap<>();

    // ---------------------------------------------------------------- ayudas

    private static ServerPlayer jugador(GameTestHelper h, Arma arma) {
        // La sala no trae paredes ni techo y queda enterrada: se cierra, como pide arreglos.md del paquete de la actualización 7.
        Banco.cierra(h);
        ServerLevel l = h.getLevel();
        ServerPlayer p = new ServerPlayer(l.getServer(), l, new GameProfile(UUID.randomUUID(), "humo" + l.random.nextInt(99999)));
        Connection c = new Connection(PacketFlow.SERVERBOUND);
        CABLE.put(p.getUUID(), new EmbeddedChannel(c));
        l.getServer().getPlayerList().placeNewPlayer(c, p);
        p.setGameMode(GameType.SURVIVAL);
        // Recién llegado, nada lo hiere durante tres segundos, y aquí ese tiempo no corre.
        try {
            Field f = ServerPlayer.class.getDeclaredField("spawnInvulnerableTime");
            f.setAccessible(true);
            f.setInt(p, 0);
        } catch (ReflectiveOperationException x) {
            throw new IllegalStateException(x);
        }
        p.getInventory().clearContent();
        pone(h, p, 6, 2);
        h.assertTrue(ClaseDePrueba.cambia(p, ClaseDePrueba.INGENIERO), "no entró a la clase");
        p.getInventory().setItem(8, new ItemStack(CodeCinis.BOOK.get()));
        if (arma != null) {
            Ingeniero.pide(p, Accion.CUBRE);
            for (int i = 0; i < 4 && piel(p).arma() != arma; i++) Ingeniero.pide(p, Accion.ARMA);
            h.assertTrue(piel(p).arma() == arma, "no sacó " + arma + " | lleva " + piel(p).arma() + ", cubre " + piel(p).cubre() + ", vivo " + p.isAlive() + ", vida " + p.getHealth() + ", hora " + p.level().getGameTime()
                    + ", libro " + com.codecinis.book.CodeCinisItem.isCarriedBy(p));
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

    private static Object estado(ServerPlayer p) {
        try {
            Field f = Ingeniero.class.getDeclaredField("DE");
            f.setAccessible(true);
            return ((Map<?, ?>) f.get(null)).get(p.getUUID());
        } catch (ReflectiveOperationException x) {
            throw new IllegalStateException(x);
        }
    }

    private static Piel piel(ServerPlayer p) {
        try {
            Field f = estado(p).getClass().getDeclaredField("piel");
            f.setAccessible(true);
            return (Piel) f.get(estado(p));
        } catch (ReflectiveOperationException x) {
            throw new IllegalStateException(x);
        }
    }

    private static Mob enemigo(GameTestHelper h, double x, double z) {
        Mob q = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos((int) x, PISO, (int) z));
        Vec3 v = Vec3.atLowerCornerOf(h.absolutePos(BlockPos.ZERO)).add(x + .5, PISO, z + .5);
        q.setPos(v);
        q.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100);
        q.getAttribute(Attributes.ARMOR).setBaseValue(0);
        q.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(0);
        q.setHealth(100);
        return q;
    }

    /** Para cuando una prueba falla: el largo del surco del mazo, lo que hay por delante y quién está cerca. */
    private static String alrededor(ServerPlayer p) {
        StringBuilder s = new StringBuilder("surco de " + Ingeniero.surco(p.level(), p.getX(), p.getY(), p.getZ(), 0, 1).largo() + " | bloques:");
        BlockPos pies = p.blockPosition();
        for (int z = 1; z <= 5; z++) for (int y = -1; y <= 1; y++) {
            var b = p.level().getBlockState(pies.offset(0, y, z));
            if (y < 0 ? !b.is(Blocks.SMOOTH_STONE) : !b.isAir()) s.append(' ').append(z).append('/').append(y).append('=').append(net.minecraftforge.registries.ForgeRegistries.BLOCKS.getKey(b.getBlock()).getPath());
        }
        s.append(" | cerca:");
        for (LivingEntity q : p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(8))) {
            s.append(' ').append(net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.getKey(q.getType()).getPath()).append('@')
                    .append(String.format(Locale.ROOT, "%.1f,%.1f,%.1f", q.getX() - p.getX(), q.getY() - p.getY(), q.getZ() - p.getZ())).append(q.isAlive() ? "" : "+")
                    .append(" vida ").append(q.getHealth());
        }
        return s.toString();
    }

    private static void perdio(GameTestHelper h, LivingEntity q, double cuanto, String quien) {
        double fue = q.getMaxHealth() - q.getHealth();
        h.assertTrue(Math.abs(fue - cuanto) < .02, String.format(Locale.ROOT, "%s perdió %.3f y debía perder %.3f", quien, fue, cuanto));
    }

    /** Qué le llegó al juego de ese jugador desde la última vez que se preguntó. */
    private record Llego(java.util.List<SoundEvent> suena, int brazo, int gestos) {
        /** El de siempre, o el nuestro para ese mismo momento. */
        boolean oyo(SoundEvent antes, String nuestro) { return suena.stream().anyMatch(x -> x == antes || x.getLocation().getPath().matches(".*ingeniero_de_lo_arcano\\.(" + nuestro + ").*")); }
    }

    private static Llego llego(ServerPlayer p) {
        java.util.List<SoundEvent> s = new java.util.ArrayList<>();
        int brazo = 0, gestos = 0;
        for (Object o; (o = CABLE.get(p.getUUID()).readOutbound()) != null; ) {
            if (o instanceof ClientboundSoundPacket q) s.add(q.getSound().value());
            else if (o instanceof ClientboundAnimatePacket q && q.getId() == p.getId()) brazo++;
            else if (o instanceof ClientboundCustomPayloadPacket q && q.getIdentifier().toString().equals("codecinis:ingeniero") && q.getData().getByte(0) == 2) gestos++;
        }
        return new Llego(s, brazo, gestos);
    }

    private static void fin(GameTestHelper h, ServerPlayer p) {
        p.server.getPlayerList().remove(p);
        CABLE.remove(p.getUUID());
        h.succeed();
    }

    // ---------------------------------------------------------------- mazo

    @GameTest(template = SALA)
    public static void mazoHiereALosTresPrimerosDeLaLinea(GameTestHelper h) {
        ServerPlayer p = jugador(h, Arma.MAZO);
        Mob a = enemigo(h, 6, 4), b = enemigo(h, 6, 5), c = enemigo(h, 6, 6), d = enemigo(h, 6, 7), lado = enemigo(h, 9, 5);
        llego(p);
        Ingeniero.pide(p, Accion.ESPECIAL);
        double dano = Arma.MAZO.dano * Especial.MAZO.fuerza;
        perdio(h, a, dano, "el primero");
        perdio(h, b, dano, "el segundo");
        perdio(h, c, dano, "el tercero | " + alrededor(p) + " | invulnerable " + c.invulnerableTime);
        perdio(h, d, 0, "el cuarto");
        perdio(h, lado, 0, "el del lado");
        h.assertTrue(a.getDeltaMovement().y > .3, "no lo levantó");
        Llego l = llego(p);
        h.assertTrue(l.suena.contains(SoundEvents.ANVIL_LAND) && l.brazo > 0 && l.gestos == 1, "sin respuesta: " + l);
        for (int x = 0; x < 13; x++) for (int z = 0; z < 13; z++) h.assertBlockPresent(Blocks.SMOOTH_STONE, new BlockPos(x, 1, z));
        fin(h, p);
    }

    @GameTest(template = SALA)
    public static void mazoAturdeYDespuesSeRepone(GameTestHelper h) {
        ServerPlayer p = jugador(h, Arma.MAZO);
        Mob a = enemigo(h, 6, 4);
        Ingeniero.pide(p, Accion.CUBRE); // guarda la piel para medir el golpe entero
        Ingeniero.pide(p, Accion.CUBRE);
        for (int k = 0; k < 4 && piel(p).arma() != Arma.MAZO; k++) Ingeniero.pide(p, Accion.ARMA);
        Ingeniero.pide(p, Accion.ESPECIAL);
        h.runAfterDelay(5, () -> {
            p.invulnerableTime = 0;
            float antes = p.getHealth();
            a.doHurtTarget(p);
            h.assertTrue(p.getHealth() == antes, "aturdido igual pegó");
        });
        h.runAfterDelay(Especial.ATURDE + 3, () -> {
            p.invulnerableTime = 0;
            float antes = p.getHealth();
            a.doHurtTarget(p);
            h.assertTrue(p.getHealth() < antes, "repuesto no pegó");
            fin(h, p);
        });
    }

    @GameTest(template = SALA)
    public static void mazoAlAireYContraUnaParedResponde(GameTestHelper h) {
        ServerPlayer p = jugador(h, Arma.MAZO);
        for (int y = PISO; y < PISO + 3; y++) h.setBlock(new BlockPos(6, y, 3), Blocks.STONE);
        Mob detras = enemigo(h, 6, 4);
        llego(p);
        Ingeniero.pide(p, Accion.ESPECIAL);
        Llego l = llego(p);
        h.assertTrue(l.suena.contains(SoundEvents.ANVIL_LAND) && l.brazo > 0, "mudo contra la pared: " + l);
        perdio(h, detras, 0, "el que está tras la pared");
        h.assertTrue(piel(p).calor.grados(h.getLevel().getGameTime()) == 0, "calentó sin acertar");
        fin(h, p);
    }

    // ---------------------------------------------------------------- ballesta

    @GameTest(template = SALA)
    public static void ballestaTresVirotesEnAbanico(GameTestHelper h) {
        ServerPlayer p = jugador(h, Arma.BALLESTA);
        double lejos = 6, t = Math.tan(Math.toRadians(Especial.ABANICO)) * lejos;
        Mob a = enemigo(h, 6 - t, 2 + lejos), b = enemigo(h, 6, 2 + lejos), c = enemigo(h, 6 + t, 2 + lejos);
        llego(p);
        Ingeniero.pide(p, Accion.ESPECIAL);
        h.assertTrue(virotes(h, p) == 3, "salieron " + virotes(h, p));
        Llego l = llego(p);
        h.assertTrue(l.oyo(SoundEvents.CROSSBOW_SHOOT, "virote") && l.brazo > 0 && l.gestos == 1, "sin respuesta: " + l);
        h.runAfterDelay(14, () -> {
            double dano = Arma.BALLESTA.dano * Especial.BALLESTA.fuerza;
            perdio(h, a, dano, "el de un lado");
            perdio(h, b, dano, "el del medio");
            perdio(h, c, dano, "el del otro lado");
            h.assertTrue(virotes(h, p) == 0, "quedaron virotes");
            float g = piel(p).calor.grados(h.getLevel().getGameTime());
            h.assertTrue(g > 0 && g <= Especial.BALLESTA.calienta, "debía calentar una sola vez: " + g);
            fin(h, p);
        });
    }

    @GameTest(template = SALA)
    public static void ballestaPegadoYAlAire(GameTestHelper h) {
        ServerPlayer p = jugador(h, Arma.BALLESTA);
        Mob a = enemigo(h, 6, 2.7);
        Ingeniero.pide(p, Accion.ESPECIAL);
        h.runAfterDelay(4, () -> {
            h.assertTrue(a.getHealth() < 100, "pegado no lo hirió");
            a.discard();
        });
        h.runAfterDelay(40, () -> {
            p.setXRot(-80);
            Ingeniero.pide(p, Accion.ATACA);
            h.assertTrue(virotes(h, p) == 1, "un toque debía sacar uno: " + virotes(h, p));
        });
        h.runAfterDelay(55, () -> {
            h.assertTrue(virotes(h, p) == 0, "el virote perdido no se deshizo");
            fin(h, p);
        });
    }

    private static int virotes(GameTestHelper h, ServerPlayer p) { return h.getLevel().getEntitiesOfClass(Virote.class, new AABB(h.absolutePos(BlockPos.ZERO), h.absolutePos(new BlockPos(13, 9, 13))).inflate(12), v -> v.getOwner() == null || v.getOwner() == p).size(); }

    // ---------------------------------------------------------------- taladro

    @GameTest(template = SALA)
    public static void taladroAbreLaGuardiaDeAPoco(GameTestHelper h) {
        ServerPlayer p = jugador(h, Arma.TALADRO);
        Mob a = enemigo(h, 6, 4);
        Vec3 estaba = a.position();
        llego(p);
        for (int i = 0; i < 6; i++) h.runAfterDelay(1 + i * 5, () -> Ingeniero.pide(p, Accion.ESPECIAL));
        h.runAfterDelay(30, () -> {
            double uno = Arma.TALADRO.dano * Especial.TALADRO.fuerza;
            perdio(h, a, uno * (1 + 1.05 + 1.10 + 1.15 + 1.20 + 1.25), "el taladrado");
            h.assertTrue(a.position().distanceTo(estaba) < .01, "lo empujó");
            Llego l = llego(p);
            h.assertTrue(l.oyo(SoundEvents.GRINDSTONE_USE, "taladro") && l.gestos == 6, "sin respuesta: " + l);
            fin(h, p);
        });
    }

    @GameTest(template = SALA)
    public static void taladroRompeComoPicoDeHierro(GameTestHelper h) {
        ServerPlayer p = jugador(h, Arma.TALADRO);
        BlockPos b = new BlockPos(6, PISO, 4);
        h.setBlock(b, Blocks.STONE);
        BlockPos x = h.absolutePos(b);
        float taladro = p.getDigSpeed(Blocks.STONE.defaultBlockState(), x);
        for (var que : new net.minecraft.world.level.block.Block[] {Blocks.STONE, Blocks.IRON_ORE, Blocks.DIAMOND_ORE}) h.assertTrue(p.hasCorrectToolForDrops(que.defaultBlockState()), "no saca " + que);
        h.assertFalse(p.hasCorrectToolForDrops(Blocks.OBSIDIAN.defaultBlockState()), "saca obsidiana");
        h.assertTrue(p.getDigSpeed(Blocks.DIRT.defaultBlockState(), x) == 1, "la tierra debía seguir igual");
        h.assertTrue(p.gameMode.destroyBlock(x), "no rompió");
        // El libro recoge lo que su portador saca: va directo al inventario. Se cuenta ahí y en el suelo.
        int n = p.getInventory().countItem(Items.COBBLESTONE);
        for (ItemEntity e : h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(x).inflate(2))) if (e.getItem().is(Items.COBBLESTONE)) n += e.getItem().getCount();
        h.assertTrue(n == 1, "sacó " + n);
        Ingeniero.pide(p, Accion.ARMA);
        h.assertTrue(piel(p).arma() == Arma.ESPADA && !p.hasCorrectToolForDrops(Blocks.STONE.defaultBlockState()), "la espada saca piedra");
        p.getInventory().setItem(0, new ItemStack(Items.IRON_PICKAXE));
        p.getInventory().selected = 0;
        float pico = p.getDigSpeed(Blocks.STONE.defaultBlockState(), x);
        h.assertTrue(taladro == pico, "taladro " + taladro + ", pico " + pico);
        fin(h, p);
    }

    // ---------------------------------------------------------------- siempre responde

    @GameTest(template = SALA)
    public static void loQueNoSePuedeTambienResponde(GameTestHelper h) {
        ServerPlayer p = jugador(h, null);
        llego(p);
        // Sin la piel puesta no hay arma ni armadura que cambiar.
        Ingeniero.pide(p, Accion.ARMA);
        Llego l = llego(p);
        h.assertTrue(l.oyo(SoundEvents.DISPENSER_FAIL, "objeto") && l.brazo == 1, "cambiar de arma sin piel: " + l);
        Ingeniero.pide(p, Accion.ARMA);
        h.assertTrue(llego(p).suena.isEmpty(), "apretar muy seguido no debía repetir el ruido");
        h.runAfterDelay(8, () -> {
            Ingeniero.pide(p, Accion.ARMADURA);
            h.assertTrue(llego(p).oyo(SoundEvents.DISPENSER_FAIL, "objeto"), "cambiar de armadura sin piel");
        });
        h.runAfterDelay(16, () -> {
            p.getInventory().clearContent();
            com.codecinis.core.CodeCinisColecciones.get(p.server).of(p.getUUID()).setKeptBook(null);
            Ingeniero.pide(p, Accion.CUBRE);
            h.assertTrue(llego(p).oyo(SoundEvents.DISPENSER_FAIL, "objeto") && !piel(p).cubre(), "cubrirse sin libro");
            p.getInventory().setItem(8, new ItemStack(CodeCinis.BOOK.get()));
        });
        h.runAfterDelay(24, () -> {
            Ingeniero.pide(p, Accion.CUBRE);
            for (int k = 0; k < 4 && piel(p).arma() != Arma.MAZO; k++) Ingeniero.pide(p, Accion.ARMA);
            Ingeniero.pide(p, Accion.ESPECIAL);
            llego(p);
            // Antes de tiempo: el pedido repetido del botón mantenido calla, y el toque nuevo avisa.
            Ingeniero.pide(p, Accion.ESPECIAL);
            h.assertTrue(llego(p).suena.isEmpty(), "el botón mantenido no debía avisar");
            Ingeniero.pide(p, Accion.ATACA);
            h.assertTrue(llego(p).oyo(SoundEvents.DISPENSER_FAIL, "objeto"), "un toque antes de tiempo quedó mudo");
            fin(h, p);
        });
    }

    /** Un monstruo pegado al cuerpo, con la mira al frente: el toque y el especial de cada arma tienen que alcanzarlo. */
    @GameTest(template = SALA, timeoutTicks = 1000)
    public static void aLosPegadosTambienLesPega(GameTestHelper h) {
        ServerPlayer p = jugador(h, Arma.ESPADA);
        int i = 0;
        for (Arma arma : new Arma[] {Arma.ESPADA, Arma.MAZO, Arma.BALLESTA, Arma.TALADRO}) for (Accion que : new Accion[] {Accion.ATACA, Accion.ESPECIAL}) h.runAfterDelay(1 + 100 * i++, () -> {
            for (int k = 0; k < 4 && piel(p).arma() != arma; k++) Ingeniero.pide(p, Accion.ARMA);
            h.assertTrue(piel(p).arma() == arma, "no sacó " + arma + " | lleva " + piel(p).arma() + ", cubre " + piel(p).cubre() + ", vivo " + p.isAlive() + ", vida " + p.getHealth() + ", hora " + p.level().getGameTime()
                    + ", libro " + com.codecinis.book.CodeCinisItem.isCarriedBy(p));
            Mob a = enemigo(h, 6, 2.65);
            Ingeniero.pide(p, que);
            h.runAfterDelay(3, () -> {
                h.assertTrue(a.getHealth() < 100, arma + " " + que + ": no alcanzó al que está pegado");
                a.discard();
            });
        });
        h.runAfterDelay(100 * i + 1, () -> fin(h, p));
    }

    @GameTest(template = SALA, timeoutTicks = 700)
    public static void mantenerRecogeElArmaYAvisa(GameTestHelper h) {
        ServerPlayer p = jugador(h, Arma.TALADRO);
        Mob a = enemigo(h, 6, 4);
        boolean[] listo = {false};
        for (int i = 1; i < 600; i += 5) h.runAfterDelay(i, () -> {
            if (listo[0]) return;
            a.setHealth(100);
            llego(p);
            Ingeniero.pide(p, Accion.ESPECIAL);
            if (piel(p).arma() != null) return;
            listo[0] = true;
            h.assertTrue(llego(p).oyo(SoundEvents.FIRE_EXTINGUISH, "enfria|espera"), "se recogió sin avisar");
            Ingeniero.pide(p, Accion.ARMA);
            h.assertTrue(piel(p).arma() == null && llego(p).oyo(SoundEvents.FIRE_EXTINGUISH, "enfria|espera"), "sacar otra antes de tiempo quedó mudo");
            h.runAfterDelay(55, () -> {
                Ingeniero.pide(p, Accion.ARMA);
                h.assertTrue(piel(p).arma() != null, "no volvió a sacar arma | cubre " + piel(p).cubre() + ", vivo " + p.isAlive() + ", vida " + p.getHealth() + ", hora " + p.level().getGameTime() + ", libro " + com.codecinis.book.CodeCinisItem.isCarriedBy(p));
                fin(h, p);
            });
        });
    }

    /** Dejar la clase, morir o irse del mundo con virotes en el aire: nada se cae y nada queda. */
    @GameTest(template = SALA, timeoutTicks = 300)
    public static void morirYDejarLaClaseEnMedio(GameTestHelper h) {
        ServerPlayer p = jugador(h, Arma.BALLESTA);
        Mob a = enemigo(h, 6, 9);
        a.setHealth(1);
        Ingeniero.pide(p, Accion.ESPECIAL);
        ClaseDePrueba.cambia(p, ClaseDePrueba.INGENIERO);
        h.runAfterDelay(12, () -> {
            h.assertTrue(virotes(h, p) == 0, "quedaron virotes");
            h.assertTrue(ClaseDePrueba.cambia(p, ClaseDePrueba.INGENIERO), "no volvió");
            Ingeniero.revisa(p);
            if (!piel(p).cubre()) Ingeniero.pide(p, Accion.CUBRE);
            for (int k = 0; k < 4 && piel(p).arma() != Arma.BALLESTA; k++) Ingeniero.pide(p, Accion.ARMA);
            Mob b = enemigo(h, 6, 9);
            Ingeniero.pide(p, Accion.ESPECIAL);
            b.discard();
            p.kill();
            h.assertTrue(!p.isAlive(), "seguía vivo");
            Ingeniero.pide(p, Accion.ATACA);
            p.server.getPlayerList().remove(p);
            CABLE.remove(p.getUUID());
        });
        h.runAfterDelay(30, () -> {
            h.assertTrue(virotes(h, p) == 0, "quedaron virotes sin dueño");
            h.succeed();
        });
    }
}
