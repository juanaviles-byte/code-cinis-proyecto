package com.codecinis.humo;

import com.codecinis.core.monstruos.Cosa;
import com.codecinis.core.monstruos.Estado;
import com.codecinis.core.monstruos.Quien;
import com.codecinis.core.monstruos.Recuerdo;
import com.codecinis.core.monstruos.Verbo;
import com.codecinis.monstruos.*;
import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.*;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.*;
import net.minecraft.stats.Stats;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.gametest.*;

/** Los monstruos vestidos en un servidor de verdad: por dentro siguen siendo los de siempre. */
@GameTestHolder("codecinis_humo")
@PrefixGameTestTemplate(false)
public final class MonstruosHumo {
    private static final String SALA = "sima";

    static <T extends Mob> T pone(GameTestHelper h, EntityType<T> t, double x, double z, boolean quieto) { T g = t.create(h.getLevel()); BlockPos p = h.absolutePos(new BlockPos(0, 2, 0)); g.setPersistenceRequired(); g.setNoAi(quieto); g.moveTo(p.getX() + x, p.getY(), p.getZ() + z, 0, 0); h.getLevel().addFreshEntity(g); return g; }
    /** El juego no deja que hieran a quien recién entró por 60 ciclos ({@code spawnInvulnerableTime}): las peleas parten después. */
    private static final int YA = 65;
    static ServerPlayer entra(GameTestHelper h, double x, double z, GameType modo) {
        Banco.cierra(h); ServerLevel l = h.getLevel(); ServerPlayer p = new ServerPlayer(l.getServer(), l, new GameProfile(UUID.randomUUID(), "mon" + l.random.nextInt(99999))); Connection c = new Connection(PacketFlow.SERVERBOUND); new EmbeddedChannel(c); l.getServer().getPlayerList().placeNewPlayer(c, p); BlockPos q = h.absolutePos(new BlockPos(0, 2, 0)); p.teleportTo(l, q.getX() + x, q.getY(), q.getZ() + z, 0, 0); p.setYHeadRot(0); p.setGameMode(modo); return p;
    }
    static void sale(GameTestHelper h, ServerPlayer p, Entity... e) { for (Entity x : e) x.discard(); h.getLevel().getServer().getPlayerList().remove(p); h.succeed(); }

    @GameTest(template = SALA, timeoutTicks = 200) public static void monstruosNacenVestidosYPorDentroIguales(GameTestHelper h) {
        ServerPlayer p = entra(h, 6, 3, GameType.CREATIVE); List<Mob> l = new ArrayList<>(); int i = 0;
        for (EntityType<?> t : Monstruos.SERES.keySet()) { @SuppressWarnings("unchecked") EntityType<Mob> m = (EntityType<Mob>) t; l.add(pone(h, m, 3 + i % 4 * 2, 6 + i / 4 * 2, true)); i++; }
        ZombieVillager otro = pone(h, EntityType.ZOMBIE_VILLAGER, 10, 11, true);
        h.runAfterDelay(30, () -> { for (Mob m : l) { Estado e = Monstruos.de(m); h.assertTrue(e != null, m.getType() + " sin vestir"); h.assertTrue(Quien.de(Monstruos.ser(m), e.historia) != null, m.getType() + " sin identidad");
                Mob limpio = (Mob) m.getType().create(h.getLevel()); for (Attribute a : List.of(Attributes.MAX_HEALTH, Attributes.MOVEMENT_SPEED, Attributes.ATTACK_DAMAGE, Attributes.ARMOR)) if (limpio.getAttribute(a) != null && !(m instanceof Slime)) h.assertTrue(limpio.getAttributeBaseValue(a) == m.getAttributeBaseValue(a), m.getType() + " cambió " + a.getDescriptionId());
                h.assertTrue(limpio.goalSelector.getAvailableGoals().size() == m.goalSelector.getAvailableGoals().size() && limpio.getBbHeight() == m.getBbHeight() || m instanceof Slime, m.getType() + " cambió por dentro"); }
            h.assertTrue(Monstruos.de(otro) == null, "tocó al zombi aldeano"); otro.discard(); sale(h, p, l.toArray(new Entity[0])); });
    }

    @GameTest(template = SALA, timeoutTicks = 200) public static void monstruoSeVeIgualAlVolver(GameTestHelper h) {
        ServerPlayer p = entra(h, 6, 3, GameType.CREATIVE); Zombie z = pone(h, EntityType.ZOMBIE, 6, 8, true);
        h.runAfterDelay(20, () -> { z.hurt(h.getLevel().damageSources().inFire(), 1); long antes = Monstruos.de(z).guarda(); CompoundTag t = new CompoundTag(); z.save(t); z.discard(); Zombie o = (Zombie) EntityType.create(t, h.getLevel()).orElseThrow(); o.setUUID(UUID.randomUUID()); h.getLevel().addFreshEntity(o);
            h.runAfterDelay(20, () -> { Estado e = Monstruos.de(o); h.assertTrue(e != null && e.guarda() == antes && e.quemado && e.recuerdo == Recuerdo.FUEGO.ordinal(), "cambió al guardar"); sale(h, p, o); }); });
    }

    @GameTest(template = SALA, timeoutTicks = 200) public static void elGolpeSueltaYDespuesBota(GameTestHelper h) {
        ServerPlayer p = entra(h, 6, 3, GameType.CREATIVE); Husk z = pone(h, EntityType.HUSK, 6, 8, true); Husk testigo = EntityType.HUSK.create(h.getLevel());
        h.runAfterDelay(20, () -> { int[] v = new int[4]; for (int i = 0; i < 4; i++) { z.invulnerableTime = 0; float s = z.getHealth(); z.hurt(h.getLevel().damageSources().playerAttack(p), 2); testigo.invulnerableTime = 0; float q = testigo.getHealth(); testigo.hurt(h.getLevel().damageSources().playerAttack(p), 2); h.assertTrue(Math.abs(s - z.getHealth() - (q - testigo.getHealth())) < 1e-4, "el daño cambió"); for (int k : Monstruos.de(z).zonas) v[i] += k; }
            h.assertTrue(v[0] == 1 && v[1] == 2 && v[3] >= v[1], "no se gasta: " + Arrays.toString(v)); h.assertTrue(Monstruos.de(z).recuerdo != 0, "no se acuerda"); System.out.println("DICE gasto por golpe " + Arrays.toString(v)); sale(h, p, z); });
    }

    // En tanda propia: «nadie repite» se lleva para todo el servidor, y con monstruos de otras pruebas a la vez se veía una repetición que no era.
    @GameTest(template = SALA, batch = "monstruos_solos", timeoutTicks = 400) public static void contestanALoQueHayYNadieRepite(GameTestHelper h) {
        ServerPlayer p = entra(h, 6, 3, GameType.CREATIVE); h.setBlock(new BlockPos(4, 2, 7), Blocks.CAMPFIRE); h.setBlock(new BlockPos(9, 2, 7), Blocks.LANTERN); h.setBlock(new BlockPos(9, 2, 10), Blocks.POPPY); BlockPos q = h.absolutePos(new BlockPos(6, 2, 9)); ItemEntity cosa = new ItemEntity(h.getLevel(), q.getX(), q.getY(), q.getZ(), new ItemStack(Items.EMERALD)); h.getLevel().addFreshEntity(cosa);
        List<Mob> l = new ArrayList<>(); for (int i = 0; i < 24; i++) { double x = 3 + i % 6 * 1.4, y = 6 + i / 6 * 1.6; l.add(i % 3 == 0 ? pone(h, EntityType.HUSK, x, y, true) : i % 3 == 1 ? pone(h, EntityType.CREEPER, x, y, true) : pone(h, EntityType.STRAY, x, y, true)); }
        long[] antes = {Monstruos.nanos, Monstruos.miradas, Monstruos.gestos, Monstruos.mensajes()}; int[] turnos = new int[24]; int[] ultimo = {-1}, malos = {0}, van = {0}; Set<String> que = new TreeSet<>(); Arrays.fill(turnos, -1);
        for (int t = 25; t < 325; t++) h.runAfterDelay(t, () -> { int nuevos = 0; for (int i = 0; i < 24; i++) { Estado e = vivo(l.get(i)); if (e == null) continue; if (turnos[i] >= 0 && turnos[i] != e.turno) { nuevos++; van[0]++; que.add(Verbo.de(e.verbo) + " " + Cosa.de(e.cosa)); if (e.verbo == ultimo[0] && nuevos == 1) malos[0]++; ultimo[0] = nuevos == 1 ? e.verbo : -1; } turnos[i] = e.turno; } });
        h.runAfterDelay(330, () -> { double ms = (Monstruos.nanos - antes[0]) / 1e6; System.out.printf("DICE 24 monstruos, 330 ciclos: %.4f ms por ciclo, %d miradas (%.4f ms cada una), %d gestos, %d mensajes%n", ms / 330, Monstruos.miradas - antes[1], ms / Math.max(1, Monstruos.miradas - antes[1]), Monstruos.gestos - antes[2], Monstruos.mensajes() - antes[3]); System.out.println("DICE " + que);
            h.assertTrue(van[0] > 30, "casi no hacen nada: " + van[0]); h.assertTrue(malos[0] == 0, "se repitió " + malos[0]); h.assertTrue(que.stream().anyMatch(x -> x.endsWith("FUEGO")) && que.stream().anyMatch(x -> x.endsWith("COSA")), "no miran alrededor: " + que); for (Mob m : l) m.discard(); sale(h, p, cosa); });
    }
    private static Estado vivo(Mob m) { return Monstruos.viendo(m); }

    @GameTest(template = SALA, timeoutTicks = 400) public static void avisaAntesDePegarYPegaIgual(GameTestHelper h) {
        ServerPlayer p = entra(h, 6, 3, GameType.SURVIVAL); p.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200); p.setHealth(200); Husk z = pone(h, EntityType.HUSK, 6, 11, false); int[] aviso = {-1}, pega = {-1}; int[] golpes = {0}; float[] vida = {200};
        for (int t = 5; t < 260; t++) { int k = t; h.runAfterDelay(t, () -> { p.connection.resetPosition(); z.setTarget(p); if (aviso[0] < 0 && vivo(z) != null && vivo(z).avisa) aviso[0] = k; if (p.getHealth() < vida[0]) { golpes[0]++; if (pega[0] < 0) pega[0] = k; } vida[0] = p.getHealth(); }); }
        h.runAfterDelay(262, () -> { System.out.println("DICE aviso en " + aviso[0] + ", primer golpe en " + pega[0] + ", golpes " + golpes[0]); h.assertTrue(golpes[0] > 0, "no pega"); h.assertTrue(aviso[0] >= 0 && aviso[0] < pega[0], "no avisó antes"); sale(h, p, z); });
    }

    @GameTest(template = SALA, timeoutTicks = 200) public static void recuerdanAlQueCayo(GameTestHelper h) {
        ServerPlayer p = entra(h, 6, 3, GameType.CREATIVE); Husk a = pone(h, EntityType.HUSK, 5, 8, true), b = pone(h, EntityType.HUSK, 7, 8, true);
        h.runAfterDelay(20, () -> { a.hurt(h.getLevel().damageSources().playerAttack(p), 500); });
        h.runAfterDelay(80, () -> { Estado e = vivo(b); h.assertTrue(e.recuerdo == Recuerdo.CAYO_OTRO.ordinal(), "no lo recuerda: " + e.recuerdo); h.assertTrue(e.cosa == Cosa.CAIDO.ordinal() && e.verbo != 0, "no lo miró: " + Cosa.de(e.cosa)); sale(h, p, b); });
    }

    /** Que lleve jugando bastante, y que sea de noche. */
    private static void veterano(ServerPlayer p) { p.getStats().setValue(p, Stats.CUSTOM.get(Stats.PLAY_TIME), 24000 * 5); p.serverLevel().setDayTime(24000L * 20 + 18000); }

    @GameTest(template = SALA, timeoutTicks = 200) public static void elQueTeVencioVuelveYSueltaLoSuyo(GameTestHelper h) {
        ServerPlayer p = entra(h, 6, 3, GameType.SURVIVAL); veterano(p); Husk z = pone(h, EntityType.HUSK, 6, 6, true); List<String> momentos = new ArrayList<>(); java.util.function.Consumer<FamaEvent> oye = e -> { if (e.jugador() == p) momentos.add(e.momento() + " " + e.apodo()); }; MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, FamaEvent.class, oye);
        h.runAfterDelay(YA, () -> { h.assertTrue(Fama.activo(p) == null, "partió con fama"); p.setHealth(1); p.invulnerableTime = 0; z.doHurtTarget(p); h.assertTrue(p.isDeadOrDying(), "no murió"); h.assertTrue(Fama.activo(p) != null, "no se hizo fama"); h.assertTrue(z.hasCustomName(), "sin apodo"); z.discard(); Fama.envejece(p, 1); });
        Husk[] v = new Husk[3];
        h.runAfterDelay(YA + 5, () -> { v[0] = pone(h, EntityType.HUSK, 5, 7, true); v[1] = pone(h, EntityType.HUSK, 7, 7, true); });
        h.runAfterDelay(YA + 20, () -> { int n = 0; Husk el = null; for (int i = 0; i < 2; i++) if (v[i].hasCustomName()) { n++; el = v[i]; } h.assertTrue(n == 1, "volvieron " + n); h.assertTrue(Math.abs(el.getMaxHealth() - 24) < 1e-4 && el.getHealth() == el.getMaxHealth(), "vida " + el.getMaxHealth()); h.assertTrue(el.getAttributeBaseValue(Attributes.ATTACK_DAMAGE) == 3 && el.getAttributeValue(Attributes.ATTACK_DAMAGE) == 3, "pega distinto");
            Estado e = Monstruos.de(el); String debe = Quien.de("desierto", e.historia).suelta; el.hurt(h.getLevel().damageSources().playerAttack(p), 500); boolean salio = h.getLevel().getEntitiesOfClass(ItemEntity.class, el.getBoundingBox().inflate(3)).stream().anyMatch(i -> net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(i.getItem().getItem()).toString().equals(debe));
            System.out.println("DICE fama " + momentos + ", suelta " + debe); h.assertTrue(salio, "no soltó " + debe); h.assertTrue(Fama.activo(p) == null && Fama.recordados(p) == 1, "no pasó a los recordados"); for (ItemEntity i : h.getLevel().getEntitiesOfClass(ItemEntity.class, el.getBoundingBox().inflate(4))) i.discard(); sale(h, p, v[0], v[1]); });
    }

    @GameTest(template = SALA, timeoutTicks = 100) public static void alNuevoNoLoMolestan(GameTestHelper h) {
        ServerPlayer p = entra(h, 6, 3, GameType.SURVIVAL); Husk z = pone(h, EntityType.HUSK, 6, 6, true);
        h.runAfterDelay(15, () -> { p.setHealth(1); p.invulnerableTime = 0; boolean dio = z.doHurtTarget(p); System.out.println("DICE recién entrado: el golpe entra " + dio + ", muerto " + p.isDeadOrDying()); });
        h.runAfterDelay(YA, () -> { p.setHealth(1); p.invulnerableTime = 0; z.doHurtTarget(p); h.assertTrue(p.isDeadOrDying(), "no murió"); h.assertTrue(Fama.activo(p) == null, "molestó a uno nuevo"); sale(h, p, z); });
    }

    /** Se descarga estando vivo, y mientras tanto vuelve en otro cuerpo: el viejo deja de ser él. */
    @GameTest(template = SALA, timeoutTicks = 200) public static void conFamaNoSeDuplica(GameTestHelper h) {
        ServerPlayer p = entra(h, 6, 3, GameType.SURVIVAL); veterano(p); Stray z = pone(h, EntityType.STRAY, 6, 6, true); CompoundTag viejo = new CompoundTag(); Stray[] v = new Stray[2];
        h.runAfterDelay(YA, () -> { p.setHealth(1); p.invulnerableTime = 0; z.doHurtTarget(p); h.assertTrue(Fama.activo(p) != null, "no se hizo fama"); z.save(viejo); z.discard(); Fama.envejece(p, 1); });
        h.runAfterDelay(YA + 5, () -> v[0] = pone(h, EntityType.STRAY, 5, 7, true));
        h.runAfterDelay(YA + 15, () -> { h.assertTrue(v[0].hasCustomName(), "no volvió"); v[1] = (Stray) EntityType.create(viejo, h.getLevel()).orElseThrow(); v[1].setUUID(UUID.randomUUID()); h.getLevel().addFreshEntity(v[1]); });
        h.runAfterDelay(YA + 30, () -> { h.assertTrue(v[0].hasCustomName() && !v[1].hasCustomName() && v[1].getMaxHealth() == 20, "hay dos"); sale(h, p, v[0], v[1]); });
    }

    @GameTest(template = SALA) public static void ochoBytesDeIdaYVuelta(GameTestHelper h) {
        Random r = new Random(7); for (int i = 0; i < 20000; i++) { Estado e = new Estado(); e.semilla = r.nextInt(1 << 16); e.historia = r.nextInt(8); e.lugar = r.nextInt(6); for (int k = 0; k < Estado.ZONAS; k++) e.zonas[k] = r.nextInt(3); e.recuerdo = r.nextInt(16); e.verbo = r.nextInt(Verbo.CUANTOS); e.cosa = r.nextInt(Cosa.CUANTAS); e.rumbo = r.nextInt(32); e.altura = r.nextInt(4); e.turno = r.nextInt(8); e.cierre = r.nextInt(4); e.mana = r.nextInt(4); e.mojado = r.nextBoolean(); e.quemado = r.nextBoolean(); e.avisa = r.nextBoolean();
            long d = e.junta(); Estado o = Estado.abre(d); h.assertTrue(o.junta() == d && o.semilla == e.semilla && o.cosa == e.cosa && o.verbo == e.verbo && Arrays.equals(o.zonas, e.zonas) && d != 0, "se pierde algo en el viaje"); }
        for (Quien q : Quien.todos()) h.assertTrue(q.zonas.size() <= Estado.ZONAS && q.manas[1] != null, q.nombre + ": zonas o mañas"); h.succeed();
    }
}
