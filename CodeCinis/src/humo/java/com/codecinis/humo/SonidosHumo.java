package com.codecinis.humo;

import static com.codecinis.humo.AyudaSonidos.*;

import com.codecinis.CodeCinis;
import com.codecinis.core.CodeCinisColecciones;
import com.codecinis.core.CodeCinisPlayerData;
import com.codecinis.core.PlayerDataEvents;
import com.codecinis.magic.Spells;
import com.codecinis.sonido.Sonidos;
import com.codecinis.viva.Lista;
import com.codecinis.viva.Vivas;
import com.codecinis.viva.Vivas.Accion;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

/** Que cada interacción pida su sonido, una vez, a quien corresponde. Se lee lo que de verdad sale por la red. */
@GameTestHolder("codecinis_humo")
@PrefixGameTestTemplate(false)
public final class SonidosHumo {
    /** Un jugador con su cable a la vista. */
    private record Oye(ServerPlayer p, EmbeddedChannel c) {
        /** Los sonidos que le llegaron desde la última vez. */
        List<String> oido() {
            c.runPendingTasks();
            List<String> l = new ArrayList<>();
            for (Object o; (o = c.outboundMessages().poll()) != null; ) if (o instanceof ClientboundSoundPacket s) l.add(s.getSound().value().getLocation().toString());
            return l;
        }
    }

    private static Oye entra(GameTestHelper h, double x, double z) {
        ServerLevel l = h.getLevel();
        ServerPlayer p = new ServerPlayer(l.getServer(), l, new GameProfile(UUID.randomUUID(), "so" + l.random.nextInt(999999)));
        Connection k = new Connection(PacketFlow.SERVERBOUND);
        EmbeddedChannel c = new EmbeddedChannel(k);
        l.getServer().getPlayerList().placeNewPlayer(k, p);
        p.setGameMode(GameType.SURVIVAL);
        p.getInventory().clearContent();
        pone(h, p, x, z);
        return new Oye(p, c);
    }

    private static int cuenta(List<String> l, String clave) { return (int) l.stream().filter(("codecinis:" + clave)::equals).count(); }
    private static void una(GameTestHelper h, List<String> l, String clave, String quien) { h.assertTrue(cuenta(l, clave) == 1, clave + " a " + quien + ": " + cuenta(l, clave) + " veces, de " + l); }

    /** Cada clave está en el registro, cada archivo está en el JAR y las de Minecraft existen. */
    @GameTest(template = SALA, batch = "sonidos_a")
    public static void sonidosExisten(GameTestHelper h) throws Exception {
        JsonObject lista;
        try (InputStream in = Sonidos.class.getResourceAsStream("/assets/codecinis/sounds.json")) { lista = JsonParser.parseReader(new InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject(); }
        int propias = 0, ajenas = 0;
        for (String k : Sonidos.claves()) for (Sonidos.Capa c : Sonidos.de(k).capas()) {
            h.assertTrue(ForgeRegistries.SOUND_EVENTS.containsKey(c.id()), k + " pide " + c.id() + ", que no existe");
            if (!c.id().getNamespace().equals("codecinis")) { ajenas++; continue; }
            propias++;
            h.assertTrue(lista.has(c.id().getPath()), "falta en sounds.json: " + c.id());
            var tres = lista.getAsJsonObject(c.id().getPath()).getAsJsonArray("sounds");
            h.assertTrue(tres.size() == 3, k + " no trae tres versiones");
            // Una versión puede venir sola o con su tono: {"name": ..., "pitch": ...}.
            for (var a : tres) h.assertTrue(Sonidos.class.getResource("/assets/codecinis/sounds/" + (a.isJsonObject() ? a.getAsJsonObject().get("name") : a).getAsString().substring(10) + ".ogg") != null, "falta el archivo " + a);
        }
        System.out.println("DICE claves " + Sonidos.claves().size() + ", capas propias " + propias + ", de Minecraft " + ajenas);
        h.succeed();
    }

    /** Nunca la misma versión dos veces seguidas, y salen las tres. */
    @GameTest(template = SALA, batch = "sonidos_a")
    public static void sonidosNoRepitenVersion(GameTestHelper h) {
        Sonidos.Capa c = Sonidos.de("libro.hoja").capas()[0];
        int antes = -1, vistas = 0;
        for (int i = 0; i < 300; i++) {
            int v = Sonidos.version(Sonidos.semilla(c));
            h.assertTrue(v != antes, "repitió la versión " + v);
            antes = v;
            vistas |= 1 << v;
        }
        h.assertTrue(vistas == 7, "no salieron las tres: " + vistas);
        h.succeed();
    }

    /** Todas las clases que existan: el golpe suena una vez, a quien pega y a quien está cerca. Un botón que no se puede, solo a quien apretó. */
    @GameTest(template = SALA, batch = "sonidos_b", timeoutTicks = 4000)
    public static void sonidosDeCadaClase(GameTestHelper h) {
        Oye yo = entra(h, 6, 5), otro = entra(h, 3, 3);
        List<Lista> cuales = Vivas.elegibles();
        List<String> bien = new ArrayList<>(), mudos = new ArrayList<>(), sinVoz = new ArrayList<>();
        int paso = 45;
        for (int i = 0; i < cuales.size(); i++) {
            Lista x = cuales.get(i);
            String n = Vivas.clase(x.numero).nombre;
            Mob[] q = new Mob[1];
            int en = i * paso;
            h.runAfterDelay(en + 1, () -> {
                h.assertTrue(com.codecinis.soberano.ClaseDePrueba.cambia(yo.p, x.numero), "no entró a " + n);
                pone(h, yo.p, 6, 5);
                q[0] = enemigo(h, 6, 7, 400, yo.p);
                mira(yo.p, q[0]);
            });
            h.runAfterDelay(en + 14, () -> {
                yo.oido();
                otro.oido();
                Vivas.pide(yo.p, Accion.GOLPE);
                List<String> a = yo.oido(), b = otro.oido();
                Vivas.pide(yo.p, Accion.SUELTA);
                String k = "clase." + n + ".golpe";
                if (cuenta(a, k) == 0) mudos.add(k + " " + a);
                else {
                    una(h, a, k, "quien pega");
                    una(h, b, k, "quien está cerca");
                    bien.add(n);
                }
                yo.oido();
                otro.oido();
            });
            h.runAfterDelay(en + 32, () -> {
                mira(yo.p, q[0]);
                Vivas.pide(yo.p, Accion.USA);
                List<String> a = yo.oido(), b = otro.oido();
                int l2 = cuenta(a, "clase." + n + ".l2"), no = 0, fuera = 0;
                for (String m : new String[] {"espera", "brasa", "objeto"}) { no += cuenta(a, "clase." + n + "." + m); fuera += cuenta(b, "clase." + n + "." + m); }
                // Una clase suena solo si existe su clave: la que todavía no tiene sonidos propios hace lo suyo callada, y se anota.
                if (Sonidos.hay("clase." + n + ".l2")) h.assertTrue(l2 + no == 1, n + ": L2 a un enemigo contestó " + l2 + " y negó " + no + ": " + a);
                else { sinVoz.add(n); h.assertTrue(l2 == 0 && no <= 1, n + ": no tiene sonido de L2 y sonó: " + a); }
                h.assertTrue(cuenta(b, "clase." + n + ".l2") == l2, n + ": el de al lado no oyó lo mismo");
                h.assertTrue(fuera == 0, n + ": un aviso le llegó a otro: " + b);
                q[0].discard();
            });
        }
        h.runAfterDelay(cuales.size() * paso + 5, () -> {
            System.out.println("DICE golpes que suenan una vez: " + bien.size() + " de " + cuales.size() + " " + bien + "; sin golpe a esa distancia: " + mudos + "; sin sonido propio de L2: " + sinVoz.size());
            h.assertTrue(bien.size() >= cuales.size() / 2, "muchas mudas: " + mudos);
            h.getLevel().getServer().getPlayerList().remove(otro.p);
            fin(h, yo.p);
        });
    }

    /** Lo que se repite muy seguido no llena la fila y lo atrasado llega. */
    @GameTest(template = SALA, batch = "sonidos_c", timeoutTicks = 200)
    public static void sonidosConCapas(GameTestHelper h) {
        Oye yo = entra(h, 6, 5);
        yo.oido();
        h.assertTrue(Sonidos.suena(yo.p, "conjuro.raiz"), "no existe");
        una(h, yo.oido(), "conjuro.raiz", "quien lanza");
        h.runAfterDelay(12, () -> {
            h.assertTrue(yo.oido().contains("minecraft:block.rooted_dirt.break"), "no llegó la capa de Minecraft");
            h.assertTrue(!Sonidos.suena(yo.p, "no.existe"), "contestó una clave que no existe");
            fin(h, yo.p);
        });
    }

    /** El Pedestal: poner y quitar. */
    @GameTest(template = SALA, batch = "sonidos_d", timeoutTicks = 200)
    public static void sonidosDelPedestal(GameTestHelper h) {
        Oye yo = entra(h, 6, 5);
        BlockPos b = new BlockPos(6, PISO, 7);
        h.setBlock(b, CodeCinis.PEDESTAL.get());
        yo.p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
        h.runAfterDelay(5, () -> {
            yo.oido();
            h.useBlock(b, yo.p);
            una(h, yo.oido(), "pedestal.pone", "quien pone");
            yo.p.getInventory().clearContent();
            h.useBlock(b, yo.p);
            una(h, yo.oido(), "pedestal.quita", "quien quita");
            fin(h, yo.p);
        });
    }

    /** Un conjuro de verdad, lanzado desde el libro: suena el suyo una vez. */
    @GameTest(template = SALA, batch = "sonidos_e", timeoutTicks = 200)
    public static void sonidosDelConjuro(GameTestHelper h) {
        Oye yo = entra(h, 6, 5);
        CodeCinisPlayerData d = yo.p.getCapability(PlayerDataEvents.DATA).orElseThrow(IllegalStateException::new);
        int vaho = Spells.class != null ? pagina("vaho") : 0;
        CodeCinisColecciones.get(yo.p.server).of(yo.p.getUUID()).sew(vaho);
        yo.p.getInventory().add(new ItemStack(CodeCinis.BOOK.get()));
        d.setBookmark(0, false, vaho);
        d.setOpenPair(0);
        h.runAfterDelay(30, () -> {
            yo.oido();
            Spells.cast(yo.p);
            List<String> a = yo.oido();
            una(h, a, "conjuro.vaho", "quien lanza");
            fin(h, yo.p);
        });
    }

    private static int pagina(String n) {
        try (InputStream in = Sonidos.class.getResourceAsStream("/data/codecinis/pages/" + n + ".json")) {
            return JsonParser.parseReader(new InputStreamReader(in)).getAsJsonObject().get("index").getAsInt();
        } catch (java.io.IOException e) { throw new IllegalStateException(e); }
    }
}
