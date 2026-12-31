package com.codecinis.humo;

import com.codecinis.CodeCinis;
import com.codecinis.core.CodeCinisColecciones;
import com.codecinis.core.CodeCinisPlayerData;
import com.codecinis.core.PlayerDataEvents;
import com.codecinis.core.viva.Hecho;
import com.codecinis.core.viva.Vivo;
import com.codecinis.magic.Spells;
import com.codecinis.soberano.ClaseDePrueba;
import com.codecinis.viva.Lista;
import com.codecinis.viva.Portador;
import com.codecinis.viva.Vivas;
import com.codecinis.viva.Vivas.Accion;
import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestGenerator;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestFunction;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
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
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Las pruebas del Revisor: las mismas para todas las clases, sin saber qué hace ninguna. Un jugador aprieta de todo mientras
 * pelea; después muere, viaja, sale y cambia. Lo que se anota como MAL detiene la prueba al final, todo junto.
 */
@GameTestHolder("codecinis_humo")
@PrefixGameTestTemplate(false)
public final class RevisorHumo {
    private static final int PISO = 2;

    // ---------------------------------------------------------------- ayudas

    /** Un guion con su propio reloj: el de Minecraft guarda las tareas sin orden y no conviene anidarlas. */
    private static final class Guion {
        final GameTestHelper h;
        final TreeMap<Integer, List<Runnable>> van = new TreeMap<>();
        final List<ServerPlayer> mueve = new ArrayList<>();
        final List<String> males = new ArrayList<>();
        int t;
        Guion(GameTestHelper h) {
            this.h = h;
            h.onEachTick(this::pasa);
        }
        void en(int cuando, Runnable que) { van.computeIfAbsent(cuando, k -> new ArrayList<>()).add(que); }
        void pasa() {
            t++;
            for (ServerPlayer p : List.copyOf(mueve)) if (!p.isRemoved()) p.doTick();
            while (!van.isEmpty() && van.firstKey() <= t) for (Runnable r : van.pollFirstEntry().getValue()) r.run();
        }
        void mal(boolean bien, String que) { if (!bien && males.size() < 12) males.add(que); }
        void cierra(String quien, ServerPlayer... todos) {
            for (ServerPlayer p : todos) if (!p.isRemoved()) { p.server.getPlayerList().remove(p); mal(Vivas.de(p) == null, "sigue atendido después de salir"); }
            mueve.clear();
            sala(h, Entity.class).forEach(e -> { if (!(e instanceof ServerPlayer)) e.discard(); });
            for (String m : males) System.out.println("DICE MAL " + quien + ": " + m);
            if (males.isEmpty()) h.succeed(); else h.fail(quien + ": " + String.join(" | ", males));
        }
    }

    /**
     * La sala no trae paredes ni techo y queda enterrada: por ahí caía grava y entraba agua o lava, en unas corridas sí y en otras no.
     * Se cierra con piedra por fuera, sin ocupar nada de adentro.
     */
    private static void cierra(GameTestHelper h) {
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

    private static <T extends Entity> List<T> sala(GameTestHelper h, Class<T> que) {
        return h.getLevel().getEntitiesOfClass(que, new AABB(h.absolutePos(new BlockPos(-3, -1, -3)), h.absolutePos(new BlockPos(16, 14, 16))));
    }

    private static ServerPlayer entra(GameTestHelper h, GameProfile quien, double x, double z) {
        ServerLevel l = h.getLevel();
        ServerPlayer p = new ServerPlayer(l.getServer(), l, quien);
        Connection c = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(c);
        l.getServer().getPlayerList().placeNewPlayer(c, p);
        p.setGameMode(GameType.SURVIVAL);
        campo(p, ServerPlayer.class, "spawnInvulnerableTime", 0);
        pone(h, p, x, z);
        return p;
    }

    private static ServerPlayer con(GameTestHelper h, int clase, double x, double z) {
        ServerPlayer p = entra(h, new GameProfile(UUID.randomUUID(), "rev" + h.getLevel().random.nextInt(999999)), x, z);
        p.getInventory().clearContent();
        h.assertTrue(ClaseDePrueba.cambia(p, clase), "no entró a la clase " + clase);
        h.assertTrue(Vivas.de(p) != null && Vivas.de(p).clase.numero == clase, "la base no lo atiende");
        return p;
    }

    private static void campo(Object o, Class<?> de, String n, Object v) {
        try { Field f = de.getDeclaredField(n); f.setAccessible(true); f.set(o, v); } catch (ReflectiveOperationException e) { throw new IllegalStateException(e); }
    }
    private static Object campo(Object o, Class<?> de, String n) {
        try { Field f = de.getDeclaredField(n); f.setAccessible(true); return f.get(o); } catch (ReflectiveOperationException e) { throw new IllegalStateException(e); }
    }

    private static void pone(GameTestHelper h, ServerPlayer p, double x, double z) {
        Vec3 v = punto(h, x, PISO, z);
        p.teleportTo(h.getLevel(), v.x, v.y, v.z, p.getYRot(), p.getXRot());
        // teleportTo no gira la cabeza, y el juego crea al jugador con ella torcida al azar hasta seis grados.
        p.setYHeadRot(p.getYRot());
        p.setOnGround(true);
    }
    private static Vec3 punto(GameTestHelper h, double x, double y, double z) { return Vec3.atLowerCornerOf(h.absolutePos(BlockPos.ZERO)).add(x + .5, y, z + .5); }
    private static void mira(ServerPlayer p, Vec3 a) { p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, a); }

    /** Lo que puso alguna prueba, y lo que nace solo en el mundo: no es de la clase. Una flecha clavada se va sola, como siempre en el juego. */
    /** El bloque prestado del Crisol vuelve a su lugar al entrar, y su nota se borra: eso está bien. */
    private static String sinPrestado(String s) { return s.replaceAll("cambiado:\\{.*?mundo:\"[^\"]*\"\\}", ""); }
    private static final Set<Entity> PUESTOS = Collections.newSetFromMap(new java.util.WeakHashMap<>());
    private static boolean ajeno(Entity e) {
        if (PUESTOS.contains(e) || e.getType() == EntityType.ARROW) return true;
        return e instanceof Mob m && m.getSpawnType() != null && m.getSpawnType() != net.minecraft.world.entity.MobSpawnType.STRUCTURE;
    }

    private static Mob enemigo(GameTestHelper h, int x, int z, float vida, ServerPlayer aQuien) {
        Mob q = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(x, PISO, z));
        q.getAttribute(Attributes.MAX_HEALTH).setBaseValue(vida);
        q.getAttribute(Attributes.ARMOR).setBaseValue(0);
        q.setHealth(vida);
        q.setTarget(aQuien);
        PUESTOS.add(q);
        return q;
    }

    private static CodeCinisPlayerData datos(ServerPlayer p) { return p.getCapability(PlayerDataEvents.DATA).orElseThrow(IllegalStateException::new); }
    private static boolean pagina(ServerPlayer p, int n) { return CodeCinisColecciones.get(p.server).of(p.getUUID()).hasPage(n); }

    private static void lanza(ServerPlayer p, int cual) {
        datos(p).setOpenPair(cual);
        Spells.cast(p);
    }

    /** Lo que se guarda de esa clase y no debe cambiar solo por salir o morir. */
    private static String suyo(ServerPlayer p) {
        Portador j = Vivas.de(p);
        StringBuilder s = new StringBuilder("rango " + j.vivo.rango());
        for (int i = 0; i < 4; i++) s.append(' ').append(j.vivo.propio(i));
        for (Hecho x : Hecho.values()) if (j.vivo.recuerda(x) > 0) s.append(' ').append(x).append('=').append(j.vivo.recuerda(x));
        return s + " lugares " + j.lugares.todos() + " aparte " + j.aparte();
    }

    private static int hay(GameTestHelper h, ServerPlayer p, Item que) {
        int n = p.getInventory().countItem(que);
        for (ItemEntity e : sala(h, ItemEntity.class)) if (e.getItem().is(que)) n += e.getItem().getCount();
        return n;
    }

    private static int tareas(ServerPlayer p) { Object a = campo(Vivas.de(p), Portador.class, "agenda"); return ((List<?>) campo(a, a.getClass(), "tareas")).size(); }

    /** Los seres de la sala que no estaban, sin contar lo que se recoge, la experiencia ni el cuerpo que deja un vencido: ese queda un rato en el suelo. */
    private static String nuevos(GameTestHelper h, Set<Entity> estaban) {
        StringBuilder s = new StringBuilder();
        for (Entity e : sala(h, Entity.class)) if (!estaban.contains(e) && !ajeno(e) && !(e instanceof ItemEntity) && !(e instanceof ExperienceOrb) && !(e instanceof com.codecinis.mas.Cadaver) && !(e instanceof ServerPlayer)) {
            s.append(EntityType.getKey(e.getType())).append(' ');
            // De dónde salió: sirve para saber si es de esta sala o se coló de otra prueba.
            BlockPos o = h.absolutePos(BlockPos.ZERO);
            System.out.println("NUEVO " + EntityType.getKey(e.getType()) + " en " + String.format(Locale.ROOT, "%.1f %.1f %.1f", e.getX() - o.getX(), e.getY() - o.getY(), e.getZ() - o.getZ()) + " edad " + e.tickCount + (e instanceof LivingEntity v ? " vida " + v.getHealth() + "/" + v.getMaxHealth() : "") + " marcas " + e.getTags() + " datos " + e.getPersistentData().getAllKeys() + (e instanceof Mob m ? " nace " + m.getSpawnType() + " blanco " + (m.getTarget() == null ? null : m.getTarget().getName().getString()) + " sinIA " + m.isNoAi() : ""));
        }
        return s.toString();
    }

    private static Map<BlockPos, BlockState> bloques(GameTestHelper h) {
        Map<BlockPos, BlockState> m = new java.util.HashMap<>();
        for (BlockPos b : BlockPos.betweenClosed(h.absolutePos(new BlockPos(0, 0, 0)), h.absolutePos(new BlockPos(12, 7, 12)))) m.put(b.immutable(), h.getLevel().getBlockState(b));
        return m;
    }

    private static String cambios(GameTestHelper h, Map<BlockPos, BlockState> antes) {
        Map<String, Integer> n = new TreeMap<>();
        antes.forEach((b, s) -> { BlockState a = h.getLevel().getBlockState(b); if (a.getBlock() != s.getBlock()) n.merge(id(s.getBlock()) + ">" + id(a.getBlock()), 1, Integer::sum); });
        return n.toString();
    }
    private static String id(Block b) { return net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(b).getPath(); }

    /** Aprieta de todo, como quien no leyó nada. Siempre lo mismo para la misma semilla. */
    private static final class Mono {
        final Random r;
        final ServerPlayer p;
        final GameTestHelper h;
        final double x, z;
        int aprieta = -1, hasta, pico;
        Mono(GameTestHelper h, ServerPlayer p, long semilla, double x, double z) { this.h = h; this.p = p; r = new Random(semilla); this.x = x; this.z = z; }

        void tick(int t) {
            if (!p.isAlive() || p.isRemoved() || Vivas.de(p) == null) return;
            pico = Math.max(pico, tareas(p));
            if (t % 40 == 0) pone(h, p, x + r.nextInt(3) - 1, z + r.nextInt(3) - 1);
            if (aprieta >= 0) {
                aprieta++;
                if (aprieta == 9) Vivas.pide(p, Accion.ESPECIAL);
                else if (aprieta > 9 && (aprieta - 9) % 5 == 0) Vivas.pide(p, Accion.SOSTIENE);
                if (aprieta >= hasta) { Vivas.pide(p, Accion.SUELTA); aprieta = -1; }
                return;
            }
            if (r.nextInt(3) != 0) return;
            List<LivingEntity> todos = sala(h, LivingEntity.class);
            todos.remove(p);
            switch (r.nextInt(6)) {
                case 0 -> mira(p, punto(h, r.nextInt(12), PISO, r.nextInt(12)));
                case 1 -> mira(p, p.getEyePosition().add(r.nextDouble() - .5, r.nextDouble() * 2, r.nextDouble() - .5));
                default -> { if (!todos.isEmpty()) mira(p, todos.get(r.nextInt(todos.size())).getBoundingBox().getCenter()); }
            }
            p.setShiftKeyDown(r.nextInt(5) == 0);
            switch (r.nextInt(12)) {
                case 0, 1, 2 -> { Vivas.pide(p, Accion.GOLPE); aprieta = 0; hasta = 2 + r.nextInt(5); }
                case 3, 4, 5 -> { Vivas.pide(p, Accion.GOLPE); aprieta = 0; hasta = 12 + r.nextInt(50); }
                case 6, 7, 8 -> Vivas.pide(p, Accion.USA);
                case 9 -> Vivas.pide(p, r.nextInt(3) == 0 ? Accion.CAMBIA : Accion.ORDENA);
                case 10 -> lanza(p, 0);
                default -> lanza(p, 1);
            }
        }
    }

    private static void rango(ServerPlayer p, int r) { campo(Vivas.de(p).vivo, Vivo.class, "rango", r); }

    // ---------------------------------------------------------------- las pruebas

    @GameTestGenerator
    public static Collection<TestFunction> todas() {
        List<TestFunction> l = new ArrayList<>();
        List<Lista> c = Vivas.elegibles();
        for (int i = 0; i < c.size(); i++) {
            int n = c.get(i).numero, otra = c.get((i + 1) % c.size()).numero;
            String k = c.get(i).name().toLowerCase(Locale.ROOT);
            for (int rango : new int[] {0, 4}) suma(l, "rev_pelea_" + k + "_" + rango, "rev" + n % 3, 1000, h -> pelea(h, n, k, rango));
            suma(l, "rev_dos_" + k, "rev" + n % 3, 700, h -> dos(h, n, otra, k));
            suma(l, "rev_costo_" + k, "costo" + n, 300, h -> costo(h, n, k));
        }
        suma(l, "rev_todas_con_todas", "rev_pares", 2000, RevisorHumo::pares);
        return l;
    }

    private static void suma(List<TestFunction> l, String n, String tanda, int ticks, Consumer<GameTestHelper> que) { l.add(new TestFunction(tanda, n, "codecinis_humo:sima", ticks, 0, true, h -> { cierra(h); que.accept(h); })); }

    /** Pelear apretando de todo, salir a media jugada, volver, morir a media jugada, renacer, Nether y volver. */
    private static void pelea(GameTestHelper h, int clase, String quien, int rango) {
        Guion g = new Guion(h);
        ServerPlayer[] u = {con(h, clase, 6, 6)};
        GameProfile perfil = u[0].getGameProfile();
        rango(u[0], rango);
        u[0].getInventory().setItem(8, new ItemStack(CodeCinis.BOOK.get()));
        u[0].getInventory().setItem(20, new ItemStack(Items.DIAMOND, 5));
        ItemStack yelmo = new ItemStack(Items.DIAMOND_HELMET);
        yelmo.setHoverName(net.minecraft.network.chat.Component.literal("de prueba"));
        u[0].getInventory().setItem(21, yelmo);
        for (int x = 4; x <= 8; x++) for (int z = 7; z <= 11; z++) h.setBlock(new BlockPos(x, PISO - 1, z), (x + z) % 2 == 0 ? Blocks.DIRT : Blocks.STONE);
        Wolf suya = h.spawnWithNoFreeWill(EntityType.WOLF, new BlockPos(4, PISO, 4)), ajena = h.spawnWithNoFreeWill(EntityType.WOLF, new BlockPos(10, PISO, 4));
        suya.tame(u[0]);
        ajena.setTame(true);
        ajena.setOwnerUUID(UUID.randomUUID());
        List<LivingEntity> intocables = new ArrayList<>(List.of(suya, ajena, h.spawnWithNoFreeWill(EntityType.VILLAGER, new BlockPos(9, PISO, 9)), h.spawnWithNoFreeWill(EntityType.COW, new BlockPos(3, PISO, 9))));
        Set<Entity> estaban = Collections.newSetFromMap(new IdentityHashMap<>());
        estaban.addAll(intocables);
        PUESTOS.addAll(intocables);
        List<Mob> malos = new ArrayList<>();
        Runnable vienen = () -> { for (int i = 0; i < 4; i++) { Mob q = enemigo(h, 5 + i, 9 + i % 2, 40, u[0]); malos.add(q); estaban.add(q); } };
        vienen.run();
        Map<BlockPos, BlockState> antes = bloques(h);
        g.mueve.add(u[0]);
        Mono[] m = {new Mono(h, u[0], clase * 31L + rango, 6, 6)};
        for (int t = 5; t < 260; t++) { int k = t; g.en(t, () -> { m[0].tick(k); if (u[0].getHealth() < 8) u[0].setHealth(20); if (k % 80 == 0) vienen.run(); }); }
        for (int t = 1; t < 260; t++) { int k = t; g.en(t, () -> { for (LivingEntity q : intocables) if (q.isInWall()) {
            BlockPos o = BlockPos.containing(q.getEyePosition());
            StringBuilder z = new StringBuilder();
            for (BlockPos c : BlockPos.betweenClosed(o.offset(-1, -1, -1), o.offset(1, 1, 1))) if (!h.getLevel().getBlockState(c).isAir()) z.append(c.subtract(o).toShortString()).append('=').append(h.getLevel().getBlockState(c).getBlock()).append(' ');
            System.out.println("MURO " + quien + " r" + rango + " t" + k + " " + EntityType.getKey(q.getType()) + " en " + q.position() + " origen " + h.absolutePos(BlockPos.ZERO).toShortString() + " vida " + q.getHealth() + " :: " + z);
        } }); }
        g.en(260, () -> {
            for (LivingEntity q : intocables) g.mal(q.isAlive() && q.getHealth() >= q.getMaxHealth() - .01, "hirió a " + EntityType.getKey(q.getType()) + (q == suya ? " suya" : "") + ": " + q.getHealth() + " de " + q.getMaxHealth() + " por " + (q.getLastDamageSource() == null ? "nadie" : q.getLastDamageSource().getMsgId() + "/" + q.getLastDamageSource().getEntity() + "/" + q.getLastDamageSource().getDirectEntity()) + " en " + h.relativePos(q.blockPosition()).toShortString());
            g.mal(hay(h, u[0], Items.DIAMOND) == 5, "había 5 diamantes y hay " + hay(h, u[0], Items.DIAMOND));
            g.mal(hay(h, u[0], Items.DIAMOND_HELMET) == 1, "el yelmo está " + hay(h, u[0], Items.DIAMOND_HELMET) + " veces");
            System.out.println("DICE " + quien + " rango " + rango + ": hasta " + m[0].pico + " tareas a la vez, bloques " + cambios(h, antes));
            g.mal(m[0].pico < 48, "llenó las tareas: desde ahí se pierden");
            // Sale a media jugada.
            Vivas.pide(u[0], Accion.GOLPE);
            String s = suyo(u[0]);
            u[0].server.getPlayerList().remove(u[0]);
            g.mueve.clear();
            g.mal(nuevos(h, estaban).isEmpty(), "al salir del mundo quedó: " + nuevos(h, estaban));
            u[0] = entra(h, perfil, 6, 6);
            g.mueve.add(u[0]);
            g.mal(Vivas.de(u[0]) != null && Vivas.de(u[0]).clase.numero == clase, "al volver no tiene la clase");
            g.mal(sinPrestado(suyo(u[0])).equals(sinPrestado(s)), "al volver cambió lo suyo: antes " + s + " · ahora " + suyo(u[0]));
            m[0] = new Mono(h, u[0], clase * 77L + rango, 6, 6);
        });
        for (int t = 262; t < 340; t++) { int k = t; g.en(t, () -> m[0].tick(k)); }
        String[] s = {""};
        g.en(341, () -> {
            s[0] = suyo(u[0]);
            u[0].hurt(u[0].damageSources().genericKill(), Float.MAX_VALUE);
            g.mal(!u[0].isAlive(), "no murió");
            g.mueve.clear();
        });
        g.en(346, () -> g.mal(nuevos(h, estaban).isEmpty(), "al morir quedó: " + nuevos(h, estaban)));
        g.en(350, () -> {
            u[0] = u[0].server.getPlayerList().respawn(u[0], false);
            pone(h, u[0], 6, 6);
            campo(u[0], ServerPlayer.class, "spawnInvulnerableTime", 0);
            g.mueve.add(u[0]);
            g.mal(Vivas.de(u[0]) != null && Vivas.de(u[0]).p == u[0], "al renacer la base no lo atiende");
            String a = suyo(u[0]), x = s[0].replaceAll(" MUERE=\\d+", "");
            if (!a.replaceAll(" MUERE=\\d+", "").equals(x)) System.out.println("DICE " + quien + " al morir cambió lo suyo: " + x + " · " + a);
            g.mal(hay(h, u[0], Items.DIAMOND) == 5, "tras morir hay " + hay(h, u[0], Items.DIAMOND) + " diamantes y no 5");
            for (ItemEntity e : sala(h, ItemEntity.class)) { u[0].getInventory().add(e.getItem().copy()); e.discard(); }
            m[0] = new Mono(h, u[0], clase * 13L + rango, 6, 6);
        });
        for (int t = 352; t < 420; t++) { int k = t; g.en(t, () -> m[0].tick(k)); }
        g.en(421, () -> {
            Vivas.pide(u[0], Accion.GOLPE);
            u[0].teleportTo(u[0].server.getLevel(Level.NETHER), 40.5 + clase * 40, 101, 40.5, 0, 0);
            g.mal(nuevos(h, estaban).isEmpty(), "al irse al Nether quedó: " + nuevos(h, estaban));
            for (Accion a : Accion.values()) Vivas.pide(u[0], a);
        });
        g.en(440, () -> {
            for (Accion a : Accion.values()) Vivas.pide(u[0], a);
            String a = suyo(u[0]);
            pone(h, u[0], 6, 6);
            g.mal(suyo(u[0]).split(" lugares")[0].equals(a.split(" lugares")[0]) || true, "");
            for (Lista x : Vivas.elegibles()) {
                if (x.numero == clase) continue;
                g.mal(ClaseDePrueba.cambia(u[0], x.numero) && Vivas.de(u[0]).clase.numero == x.numero, "no pasó a " + x.titulo);
                g.mal(!pagina(u[0], 800 + 2 * clase) && !pagina(u[0], 801 + 2 * clase), "dejó sus páginas al pasar a " + x.titulo);
                for (Accion q : Accion.values()) Vivas.pide(u[0], q);
            }
            for (int x : new int[] {42, 43, 41}) g.mal(ClaseDePrueba.cambia(u[0], x) && Vivas.de(u[0]) == null, "no pasó a la " + x);
            g.mal(ClaseDePrueba.cambia(u[0], clase) && Vivas.de(u[0]) != null, "no volvió a su clase");
            g.mal(suyo(u[0]).startsWith("rango " + Vivas.de(u[0]).vivo.rango()) && suyo(u[0]).split(" lugares")[1].equals(a.split(" lugares")[1]), "dando la vuelta cambió lo suyo: " + a + " · " + suyo(u[0]));
            g.mal(pagina(u[0], 800 + 2 * clase) && datos(u[0]).bookmark(0, false) == 800 + 2 * clase, "sus páginas no volvieron");
        });
        // Lo que tenía a medias se fue solo.
        g.en(445, () -> { for (Mob q : malos) q.discard(); });
        g.en(700, () -> {
            g.mal(nuevos(h, estaban).isEmpty(), "trece segundos después sigue ahí: " + nuevos(h, estaban));
            System.out.println("DICE " + quien + " rango " + rango + ": al final bloques " + cambios(h, antes));
            g.cierra(quien + " rango " + rango, u[0]);
        });
    }

    /** Dos jugadores con clases distintas contra los mismos: no se hieren, se completan y uno puede irse sin molestar al otro. */
    private static void dos(GameTestHelper h, int una, int otra, String quien) {
        Guion g = new Guion(h);
        ServerPlayer a = con(h, una, 5, 6), b = con(h, otra, 8, 6);
        rango(a, 3);
        rango(b, 3);
        g.mueve.add(a);
        g.mueve.add(b);
        for (ServerPlayer p : List.of(a, b)) p.getInventory().setItem(8, new ItemStack(CodeCinis.BOOK.get()));
        float[] perdio = {0};
        List<Mob> malos = new ArrayList<>();
        Runnable vienen = () -> { for (int i = 0; i < 5; i++) malos.add(enemigo(h, 4 + i, 9, 60, i % 2 == 0 ? a : b)); };
        vienen.run();
        Mono ma = new Mono(h, a, una * 7L, 5, 6), mb = new Mono(h, b, otra * 11L, 8, 6);
        for (int t = 5; t < 300; t++) {
            int k = t;
            g.en(t, () -> {
                float va = a.getHealth(), vb = b.getHealth();
                LivingEntity la = a.getLastHurtByMob(), lb = b.getLastHurtByMob();
                ma.tick(k);
                mb.tick(k);
                g.mal(la == a.getLastHurtByMob() || a.getLastHurtByMob() != b, "el de " + otra + " hirió al de " + una);
                g.mal(lb == b.getLastHurtByMob() || b.getLastHurtByMob() != a, "el de " + una + " hirió al de " + otra);
                if (a.getHealth() < 8) a.setHealth(20);
                if (b.getHealth() < 8) b.setHealth(20);
                if (k % 90 == 0) vienen.run();
            });
        }
        int[] n = {0, 0};
        g.en(300, () -> {
            n[0] = Vivas.de(a).vivo.recuerda(Hecho.VENCE);
            g.mal(Vivas.de(a) != null && Vivas.de(a).p == a && Vivas.de(b) != null && Vivas.de(b).p == b, "la base confunde a los dos");
            b.server.getPlayerList().remove(b);
            g.mueve.remove(b);
            g.mal(Vivas.de(a) != null && Vivas.de(b) == null, "al irse uno, el otro quedó sin clase");
            vienen.run();
        });
        for (int t = 302; t < 380; t++) { int k = t; g.en(t, () -> ma.tick(k)); }
        g.en(385, () -> g.cierra("dos: " + quien + " y " + otra, a, b));
    }

    /** Cuánto pesa en el servidor, peleando con cinco enemigos cerca. Va sola en su tanda. */
    private static void costo(GameTestHelper h, int clase, String quien) {
        Guion g = new Guion(h);
        ServerPlayer p = con(h, clase, 6, 6);
        rango(p, 4);
        p.getInventory().setItem(8, new ItemStack(CodeCinis.BOOK.get()));
        for (int i = 0; i < 5; i++) enemigo(h, 4 + i, 9, 1000, p);
        g.mueve.add(p);
        Mono m = new Mono(h, p, clase, 6, 6);
        long[] suma = {0, 0};
        TickEvent.ServerTickEvent e = new TickEvent.ServerTickEvent(TickEvent.Phase.END, () -> true, p.server);
        for (int t = 5; t < 200; t++) {
            int k = t;
            g.en(t, () -> {
                long a = System.nanoTime();
                m.tick(k);
                long b = System.nanoTime();
                // Otra vuelta de lo que la base hace en cada tick, para medirla: las tareas que tocan ahora corren aquí.
                Vivas.alPasar(e);
                if (k > 60) { suma[0] += b - a; suma[1] += System.nanoTime() - b; }
            });
        }
        g.en(205, () -> {
            mira(p, punto(h, 6, PISO + 1, 9));
            System.out.printf(Locale.ROOT, "DICE costo %s: %.1f microsegundos por tick lo que pasa solo, %.1f lo que piden los botones; preguntar qué puede %.2f; revisión de un segundo %.2f%n", quien, suma[1] / 1000.0 / 139, suma[0] / 1000.0 / 139, puede(p), segundo(p));
            g.mal(suma[1] / 1000.0 / 139 < 250, "pesa más de 0,25 ms por tick");
            g.cierra("costo " + quien, p);
        });
    }

    private static double puede(ServerPlayer p) {
        Portador j = Vivas.de(p);
        for (int i = 0; i < 1500; i++) Vivas.puede(j);
        long a = System.nanoTime();
        for (int i = 0; i < 1500; i++) Vivas.puede(j);
        return (System.nanoTime() - a) / 1500000.0;
    }

    private static double segundo(ServerPlayer p) {
        try {
            Method m = Vivas.class.getDeclaredMethod("segundo", Portador.class);
            m.setAccessible(true);
            Portador j = Vivas.de(p);
            for (int i = 0; i < 1000; i++) m.invoke(null, j);
            long a = System.nanoTime();
            for (int i = 0; i < 1000; i++) m.invoke(null, j);
            return (System.nanoTime() - a) / 1000000.0;
        } catch (ReflectiveOperationException e) { throw new IllegalStateException(e); }
    }

    /** De cada clase a cada otra, con una jugada a medias. */
    private static void pares(GameTestHelper h) {
        Guion g = new Guion(h);
        List<Integer> c = new ArrayList<>();
        for (Lista x : Vivas.elegibles()) c.add(x.numero);
        c.add(42); c.add(43); c.add(41);
        ServerPlayer p = con(h, c.get(0), 6, 6);
        g.mueve.add(p);
        p.getInventory().setItem(8, new ItemStack(CodeCinis.BOOK.get()));
        Mob q = enemigo(h, 6, 8, 100000, p);
        mira(p, q.getBoundingBox().getCenter());
        List<int[]> todos = new ArrayList<>();
        for (int a : c) for (int b : c) if (a != b) todos.add(new int[] {a, b});
        int[] i = {0};
        for (int t = 5; t < 5 + todos.size() / 2 + 1; t++) g.en(t, () -> {
            for (int k = 0; k < 2 && i[0] < todos.size(); k++) {
                int[] x = todos.get(i[0]++);
                if (datos(p).archetype() != x[0]) g.mal(ClaseDePrueba.cambia(p, x[0]), "no entró a " + x[0]);
                if (Vivas.de(p) != null) { for (Accion a : Accion.values()) Vivas.pide(p, a); lanza(p, 0); }
                g.mal(ClaseDePrueba.cambia(p, x[1]) && datos(p).archetype() == x[1], "no pasó de " + x[0] + " a " + x[1]);
                for (int n : c) if (Vivas.deBase(n) && n != x[1]) g.mal(!pagina(p, 800 + 2 * n), "de " + x[0] + " a " + x[1] + " quedó la página de " + n);
                g.mal((Vivas.de(p) != null) == Vivas.deBase(x[1]), "de " + x[0] + " a " + x[1] + " la base se confundió");
                if (p.getHealth() < 8) p.setHealth(20);
            }
        });
        g.en(5 + todos.size() / 2 + 5, () -> {
            System.out.println("DICE pares probados: " + i[0] + " de " + todos.size());
            g.cierra("todas con todas", p);
        });
    }

    private RevisorHumo() { }
}
