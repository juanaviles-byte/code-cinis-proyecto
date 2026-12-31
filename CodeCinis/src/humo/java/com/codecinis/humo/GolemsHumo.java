package com.codecinis.humo;

import com.codecinis.core.golem.*;
import com.codecinis.core.vestuario.Vestuario;
import com.codecinis.golem.Golems;
import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.*;

/** Los gólems vestidos en un servidor de verdad: siguen siendo los de siempre y cada uno conserva lo suyo. */
@GameTestHolder("codecinis_humo")
@PrefixGameTestTemplate(false)
public final class GolemsHumo {
    private static final String SALA = "sima";

    private static IronGolem pone(GameTestHelper h, int x, int z) { IronGolem g = EntityType.IRON_GOLEM.create(h.getLevel()); BlockPos p = h.absolutePos(new BlockPos(x, 2, z)); g.setNoAi(true); g.moveTo(p.getX() + .5, p.getY(), p.getZ() + .5, 0, 0); h.getLevel().addFreshEntity(g); return g; }
    private static ServerPlayer entra(GameTestHelper h) {
        Banco.cierra(h); ServerLevel l = h.getLevel(); ServerPlayer p = new ServerPlayer(l.getServer(), l, new GameProfile(UUID.randomUUID(), "golem" + l.random.nextInt(99999))); Connection c = new Connection(PacketFlow.SERVERBOUND); new EmbeddedChannel(c); l.getServer().getPlayerList().placeNewPlayer(c, p); p.setGameMode(GameType.SURVIVAL); BlockPos q = h.absolutePos(new BlockPos(6, 2, 6)); p.moveTo(q.getX() + .5, q.getY(), q.getZ() + .5); p.setYHeadRot(p.getYRot()); p.getInventory().clearContent(); return p;
    }
    private static byte[] b(Entity g) { Traje t = Golems.de(g); return t == null ? null : t.bytes(); }

    @GameTest(template = SALA) public static void golemNaceVestidoYIgualDeFuerte(GameTestHelper h) {
        IronGolem g = pone(h, 6, 8);
        h.runAfterDelay(35, () -> { h.assertTrue(b(g) != null && b(g).length == 16, "sin traje"); h.assertTrue(g.getHealth() == 100 && g.getMaxHealth() == 100 && g.getBbHeight() == 2.7F, "cambió por dentro"); h.assertTrue(g.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE) == 15, "cambió su golpe"); g.discard(); h.succeed(); });
    }

    @GameTest(template = SALA) public static void golemSeVeIgualAlVolver(GameTestHelper h) {
        IronGolem g = pone(h, 6, 8);
        h.runAfterDelay(35, () -> { byte[] antes = b(g); CompoundTag t = new CompoundTag(); g.save(t); g.discard(); IronGolem o = (IronGolem) EntityType.create(t, h.getLevel()).orElseThrow(); o.setUUID(UUID.randomUUID()); o.moveTo(o.getX() + 3, o.getY(), o.getZ()); h.getLevel().addFreshEntity(o);
            h.runAfterDelay(35, () -> { h.assertTrue(Arrays.equals(antes, b(o)), "cambió al guardar"); o.discard(); h.succeed(); }); });
    }

    @GameTest(template = SALA) public static void golemSeGastaYElRemiendoSeNota(GameTestHelper h) {
        IronGolem g = pone(h, 6, 8);
        h.runAfterDelay(35, () -> { Vestuario v = Vestuario.comun(); byte[] nuevo = b(g); g.hurt(h.getLevel().damageSources().generic(), 40); h.assertTrue(g.getHealth() == 60, "el daño cambió: " + g.getHealth()); h.assertTrue(!Golems.de(g).seVe(v).equals(Traje.lee(nuevo).seVe(v)), "no se nota el golpe");
            ServerPlayer p = entra(h); p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_INGOT, 3)); String gastado = Golems.de(g).seVe(v); p.interactOn(g, InteractionHand.MAIN_HAND);
            h.assertTrue(g.getHealth() == 85 && p.getMainHandItem().getCount() == 2, "la reparación cambió: " + g.getHealth()); h.assertTrue(!Golems.de(g).seVe(v).equals(gastado), "no se nota el remiendo");
            p.interactOn(g, InteractionHand.MAIN_HAND); byte[] lleno = b(g); p.interactOn(g, InteractionHand.MAIN_HAND); h.assertTrue(g.getHealth() == 100 && p.getMainHandItem().getCount() == 1 && Arrays.equals(lleno, b(g)), "sano no debe cambiar ni gastar hierro");
            p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY); p.interactOn(g, InteractionHand.MAIN_HAND); h.assertTrue(Arrays.equals(lleno, b(g)), "saludar lo cambió"); h.getLevel().getServer().getPlayerList().remove(p); g.discard(); h.succeed(); });
    }

    @GameTest(template = SALA) public static void golemArmadoEntreTelares(GameTestHelper h) {
        for (int i = 4; i < 7; i++) h.setBlock(new BlockPos(i, 2, 10), Blocks.LOOM); h.setBlock(new BlockPos(6, 2, 7), Blocks.IRON_BLOCK); for (int i = 5; i < 8; i++) h.setBlock(new BlockPos(i, 3, 7), Blocks.IRON_BLOCK); h.setBlock(new BlockPos(6, 4, 7), Blocks.CARVED_PUMPKIN);
        h.runAfterDelay(35, () -> { List<IronGolem> l = h.getLevel().getEntitiesOfClass(IronGolem.class, new net.minecraft.world.phys.AABB(h.absolutePos(new BlockPos(6, 3, 7))).inflate(4)); h.assertTrue(l.size() == 1 && l.get(0).isPlayerCreated(), "no se armó: " + l.size()); String n = Vestuario.comun().identidad("golem", Golems.de(l.get(0)).quien()).nombre(); h.assertTrue(n.equals("lanudo"), "salió " + n); l.forEach(Entity::discard); h.succeed(); });
    }

    @GameTest(template = SALA) public static void golemNaceDeSuAldea(GameTestHelper h) {
        ServerLevel l = h.getLevel(); BlockPos p = h.absolutePos(new BlockPos(6, 2, 8)); var chunk = l.getChunk(p); var s = l.registryAccess().registryOrThrow(Registries.STRUCTURE).get(new ResourceLocation("codecinis", "aldea_hongal")); h.assertTrue(s != null, "no está la aldea"); long de = ChunkPos.asLong(2000, -3000); chunk.addReferenceForStructure(s, de);
        IronGolem a = pone(h, 6, 8), c = pone(h, 8, 8);
        h.runAfterDelay(35, () -> { Reparto r = Golems.reparto(); Vestuario v = Vestuario.comun(); String debe = r.toca(l.getSeed(), r.lugares.get("hongal"), Math.floorDiv(2000, 34), Math.floorDiv(-3000, 34), null), sale = v.identidad("golem", Golems.de(a).quien()).nombre();
            Map<net.minecraft.world.level.levelgen.structure.Structure, it.unimi.dsi.fastutil.longs.LongSet> m = new HashMap<>(chunk.getAllReferences()); m.remove(s); chunk.setAllReferences(m); h.assertTrue(debe.equals(sale), "debía ser " + debe + " y salió " + sale); h.assertTrue(Golems.de(c).quien() == Golems.de(a).quien(), "dos tipos en la misma aldea"); h.assertTrue(!Golems.de(a).seVe(v).equals(Golems.de(c).seVe(v)), "dos iguales"); a.discard(); c.discard(); h.succeed(); });
    }

    @GameTest(template = SALA) public static void golemNoTocaALosDemas(GameTestHelper h) {
        SnowGolem s = h.spawn(EntityType.SNOW_GOLEM, new BlockPos(5, 2, 8)); Cow c = h.spawn(EntityType.COW, new BlockPos(8, 2, 8)); c.setNoAi(true);
        h.runAfterDelay(35, () -> { h.assertTrue(b(s) == null && b(c) == null && !c.getPersistentData().contains("codecinis_golem"), "vistió a otro"); float antes = c.getHealth(); c.hurt(h.getLevel().damageSources().generic(), 3); h.assertTrue(c.getHealth() == antes - 3, "cambió el daño de otro"); s.discard(); c.discard(); h.succeed(); });
    }

    @GameTest(template = SALA) public static void golemMuchosALaVez(GameTestHelper h) {
        List<IronGolem> l = new ArrayList<>(); for (int i = 0; i < 40; i++) l.add(pone(h, 6, 8));
        h.runAfterDelay(45, () -> { for (IronGolem g : l) h.assertTrue(b(g) != null, "quedó uno sin vestir"); l.forEach(Entity::discard); h.succeed(); });
    }
}
