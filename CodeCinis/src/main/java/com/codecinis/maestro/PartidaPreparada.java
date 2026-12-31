package com.codecinis.maestro;

import com.codecinis.CodeCinis;
import com.codecinis.book.BookSync;
import com.codecinis.core.CodeCinisColecciones;
import com.codecinis.core.CodeCinisPlayerData;
import com.codecinis.core.Pillar;
import com.codecinis.core.PlayerDataEvents;
import com.codecinis.core.micelio.Ramas;
import com.codecinis.story.StoryNetwork;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

/**
 * Un mundo que viene listo para probar. Lo decide un dato del mundo, {@code data/codecinis_partida.dat}: sin él, nada de esto
 * existe y todo parte de cero. Con él, el primero que entra, se llame como se llame, recibe una sola vez la clase en Corona, sus
 * páginas, tres esbirros, dos siembras a medio crecer y lo que necesita para empezar. Queda anotado en el mundo y en el jugador.
 *
 * <p>No escribe nada a mano: pasa por las mismas puertas que quien lo gana jugando.
 */
@Mod.EventBusSubscriber(modid = CodeCinis.ID)
public final class PartidaPreparada extends SavedData {
    private static final String ARCHIVO = "codecinis_partida";
    /** Corona, el cuarto rango. Se cuenta desde cero. */
    private static final int RANGO = 3;
    private static final int MINUTO = 1200;
    /** A cuántos bloques del lugar tiene que haber alguien para que salgan los enemigos de la primera noche. */
    private static final int CERCA = 48;
    /** Los pares del libro: se lanza la de la izquierda, y la de la derecha le presta su margen. */
    private static final int CHISPA = 0, CANDIL = 1, ALIENTO = 2, RAIZ = 4, BROTE = 6, LLAMADO = 7;
    private static final int[][] PARES = {{CHISPA, CANDIL}, {CANDIL, CHISPA}, {ALIENTO, CHISPA}, {RAIZ, CANDIL}, {BROTE, ALIENTO}, {LLAMADO, CHISPA}};

    /** Quién la recibió. Nulo mientras nadie ha entrado. */
    @Nullable private UUID de;
    /** Las Camas de siembra del refugio, y dónde salen los tres de la primera noche: húmedo, seco y bosque. */
    private long[] camas = {}, noche = {};

    private PartidaPreparada() { }

    /** Deja un mundo listo para el próximo que entre. Solo lo llama quien prepara el mundo. */
    public static void prepara(ServerLevel l, List<BlockPos> camas, List<BlockPos> noche) {
        PartidaPreparada x = new PartidaPreparada();
        x.camas = camas.stream().mapToLong(BlockPos::asLong).toArray();
        x.noche = noche.stream().mapToLong(BlockPos::asLong).toArray();
        x.setDirty();
        l.getServer().overworld().getDataStorage().set(ARCHIVO, x);
    }

    /** Nulo en cualquier mundo que no venga preparado. No crea el archivo. */
    @Nullable
    private static PartidaPreparada en(MinecraftServer s) { return s.overworld().getDataStorage().get(PartidaPreparada::lee, ARCHIVO); }

    private static PartidaPreparada lee(CompoundTag t) {
        PartidaPreparada x = new PartidaPreparada();
        if (t.hasUUID("de")) x.de = t.getUUID("de");
        x.camas = t.getLongArray("camas");
        x.noche = t.getLongArray("noche");
        return x;
    }

    @Override public CompoundTag save(CompoundTag t) {
        t.putByte("v", (byte) 1);
        if (de != null) t.putUUID("de", de);
        t.putLongArray("camas", camas);
        t.putLongArray("noche", noche);
        return t;
    }

    // ---------------------------------------------------------------- al entrar

    /** Después de que el libro y la clase se pusieron al día, y antes de que se avise a su juego. */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void alEntrar(PlayerEvent.PlayerLoggedInEvent ev) {
        if (!(ev.getEntity() instanceof ServerPlayer p) || !Maestro.encendida()) return;
        PartidaPreparada x = en(p.server);
        if (x == null) return;
        CompoundTag suyo = p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        boolean yaLaTiene = suyo.getBoolean(ARCHIVO);
        // Si el juego se cerró de golpe pudo guardarse solo uno de los dos: vale lo que diga el jugador que la recibió.
        if (x.de != null && !(x.de.equals(p.getUUID()) && !yaLaTiene)) return;
        x.de = p.getUUID();
        x.setDirty();
        if (yaLaTiene) return;
        suyo.putBoolean(ARCHIVO, true);
        p.getPersistentData().put(Player.PERSISTED_NBT_TAG, suyo);
        p.getCapability(PlayerDataEvents.DATA).ifPresent(d -> x.da(p, d));
    }

    private void da(ServerPlayer p, CodeCinisPlayerData d) {
        if (d.archetype() != Maestro.NUMERO) d.evolveTo(Maestro.NUMERO, Pillar.OFICIO.bit());
        d.setTier(RANGO);
        CodeCinisColecciones todas = CodeCinisColecciones.get(p.server);
        CodeCinisColecciones.Entry libro = todas.of(p.getUUID());
        libro.reachRank(Maestro.NUMERO, RANGO);
        for (int i = 0; i < PARES.length; i++) {
            libro.sew(PARES[i][0]);
            d.setBookmark(i, false, PARES[i][0]);
            d.setBookmark(i, true, PARES[i][1]);
        }
        d.setOpenPair(0);
        todas.setDirty();

        // El primero, su Cama y una espora, como cualquiera que entra a la clase.
        Maestro.entra(p);
        familia(p);
        long ahora = p.level().getGameTime();
        for (long c : camas) siembra(p, BlockPos.of(c), ahora);

        Inventory v = p.getInventory();
        for (int h = 0; h < Hongo.CUANTOS; h++) {
            ItemStack s = HongoItem.de(RegistroMaestro.ESPORA, h);
            s.setCount(3);
            v.placeItemBackInInventory(s);
        }
        for (ItemStack s : new ItemStack[] {new ItemStack(Items.WATER_BUCKET), new ItemStack(Items.BONE_MEAL, 16), new ItemStack(Items.COOKED_BEEF, 8),
                new ItemStack(Items.APPLE, 8), new ItemStack(Items.HONEY_BOTTLE, 4), new ItemStack(Items.COD, 6), new ItemStack(Items.TORCH, 24)}) v.placeItemBackInInventory(s);
        // Esta clase pega con la mano vacía: el primer lugar queda libre.
        int libre = v.getFreeSlot();
        if (!v.getItem(0).isEmpty() && libre > 0) v.setItem(libre, v.removeItemNoUpdate(0));
        // Cada cosa ya se avisó por separado: sin esto, en su pantalla la primera seguiría en la mano.
        p.inventoryMenu.sendAllDataToRemote();

        StoryNetwork.sendClass(p);
        BookSync.send(p);
    }

    /** Con el que ya tiene, tres: un Brote de Savia, un Joven de Colmillo y un Adulto de Corteza. Sus cuerpos salen en un segundo. */
    private static void familia(ServerPlayer p) {
        Colonia c = Maestro.colonia(p);
        if (c.cuantos() == 0) return;
        Ficha uno = c.todos().get(0);
        uno.rama = Ramas.SAVIA;
        int[][] otros = {{1, Ramas.JOVEN, Ramas.COLMILLO}, {0, Ramas.ADULTO, Ramas.CORTEZA}};
        for (int i = 0; i < otros.length; i++) {
            Ficha f = c.suma((uno.hongo + otros[i][0]) % Hongo.CUANTOS, (uno.caracter + 1 + i) % Hongo.CARACTERES, otros[i][1], 0);
            if (f == null) continue;
            f.rama = otros[i][2];
            f.vida = f.vidaEntera();
        }
        c.guarda(p);
    }

    /** Dos siembras regadas que partieron hace un rato: a una le faltan doce minutos y a la otra ocho. */
    private static void siembra(ServerPlayer p, BlockPos b, long ahora) {
        ServerLevel l = p.server.overworld();
        BlockState s = l.getBlockState(b);
        if (!(s.getBlock() instanceof CamaBlock bloque) || !(l.getBlockEntity(b) instanceof CamaBlockEntity cama)) return;
        for (int i = 0; i < CamaBlockEntity.LUGARES; i++) cama.siembra(i % Hongo.CUANTOS, l.random.nextInt(Hongo.CARACTERES), ahora - (8 + 4L * i) * MINUTO);
        cama.riega();
        // Su propio paso saca la cuenta, cambia el dibujo y deja anotado cuándo volver a mirarla.
        bloque.tick(s, l, b, l.random);
        Maestro.miraCama(p, b);
    }

    // ---------------------------------------------------------------- la primera noche

    /** Tres enemigos comunes, una sola vez, cuando ya es de noche y hay alguien cerca. */
    @SubscribeEvent
    public static void alPasar(TickEvent.PlayerTickEvent ev) {
        if (ev.phase != TickEvent.Phase.END || ev.player.tickCount % 100 != 0 || !(ev.player instanceof ServerPlayer p)) return;
        PartidaPreparada x = en(p.server);
        if (x == null || x.noche.length == 0 || p.level() != p.server.overworld()) return;
        ServerLevel l = p.serverLevel();
        if (!l.isNight() || l.getDifficulty() == Difficulty.PEACEFUL || !BlockPos.of(x.noche[0]).closerToCenterThan(p.position(), CERCA)) return;
        for (int i = 0; i < x.noche.length; i++) {
            // El mismo en lo húmedo y en lo seco, para que se note la diferencia.
            Mob m = (i == 2 ? EntityType.SKELETON : EntityType.ZOMBIE).spawn(l, BlockPos.of(x.noche[i]), MobSpawnType.EVENT);
            if (m != null) m.setPersistenceRequired();
        }
        x.noche = new long[0];
        x.setDirty();
    }
}
