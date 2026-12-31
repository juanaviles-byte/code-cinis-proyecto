package com.codecinis.sonido;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Los sonidos de Code Cinis por su clave: {@code clase.juez_crepuscular.golpe}. Cada uno es una lista de capas, la nuestra
 * primero y debajo, si lleva, las de Minecraft pedidas por su nombre. Nunca la misma versión dos veces seguidas.
 * Todo sale de {@code data/codecinis/sonidos.json}, que hace {@code sonidos/juego/arma.py} desde el banco.
 */
public final class Sonidos {
    /** Falso: no se registra ni suena ninguno, y todo sigue con los de Minecraft de antes. */
    public static final boolean ENCENDIDO = true;
    /** Con cuánto quedan debajo los de Minecraft que una clase pide por su cuenta mientras suena el nuestro. */
    public static final float DEBAJO = .35F;

    /** Una capa ya resuelta. {@code versiones}: 1 si es de Minecraft. */
    public record Capa(ResourceLocation id, float volumen, float tono, int retraso, int versiones) { }
    public record Sonido(String clave, float varia, Capa[] capas) { }
    private record Espera(ResourceLocation mundo, long cuando, Vec3 donde, Capa capa, float tono, ServerPlayer solo) { }

    private static final Map<String, Sonido> TODOS = lee("/data/codecinis/sonidos.json", "/data/codecinis/sonidos_reservados.json");
    private static final Map<ResourceLocation, Integer> ULTIMA = new HashMap<>();
    private static final List<Espera> COLA = new ArrayList<>();
    private static final RandomSource AZAR = RandomSource.create();
    /** Semilla con la que el juego elige la versión 0, 1 o 2 de un sonido de tres. */
    private static final long[] SEMILLA = semillas();

    private Sonidos() { }

    public static void conecta(IEventBus mod) {
        if (!ENCENDIDO) return;
        DeferredRegister<SoundEvent> r = DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, "codecinis");
        for (Sonido s : TODOS.values()) {
            for (Capa c : s.capas) if (c.id.getNamespace().equals("codecinis")) r.register(c.id.getPath(), () -> SoundEvent.createVariableRangeEvent(c.id));
        }
        r.register(mod);
        MinecraftForge.EVENT_BUS.addListener(Sonidos::tick);
        MinecraftForge.EVENT_BUS.addListener((ServerStoppedEvent e) -> COLA.clear());
    }

    public static boolean hay(String clave) { return ENCENDIDO && TODOS.containsKey(clave); }
    public static Sonido de(String clave) { return ENCENDIDO ? TODOS.get(clave) : null; }
    public static Set<String> claves() { return TODOS.keySet(); }

    // ---------------------------------------------------------------- pedirlo, en el servidor

    /** Lo oyen todos los que están cerca. Falso si no existe: quien lo pide puede poner el de antes. */
    public static boolean suena(Entity de, String clave) { return !de.level().isClientSide && toca((ServerLevel) de.level(), de.position(), clave, 1, 1, null); }
    public static boolean suena(Level l, BlockPos b, String clave) { return suena(l, Vec3.atCenterOf(b), clave, 1, 1); }
    public static boolean suena(Level l, Vec3 a, String clave, float volumen, float tono) { return l instanceof ServerLevel s && toca(s, a, clave, volumen, tono, null); }

    /** Un aviso: lo oye solo ese jugador. */
    public static boolean solo(ServerPlayer p, String clave) { return toca(p.serverLevel(), p.position(), clave, 1, 1, p); }

    private static boolean toca(ServerLevel l, Vec3 a, String clave, float volumen, float tono, ServerPlayer solo) {
        Sonido s = de(clave);
        if (s == null) return false;
        float t = tono * (1 - s.varia + AZAR.nextFloat() * 2 * s.varia);
        for (Capa c : s.capas) {
            Capa x = volumen == 1 ? c : new Capa(c.id, c.volumen * volumen, c.tono, c.retraso, c.versiones);
            if (c.retraso <= 0) manda(l, a, x, c.tono * t, solo);
            else if (COLA.size() < 64) COLA.add(new Espera(l.dimension().location(), l.getGameTime() + c.retraso, a, x, c.tono * t, solo));
        }
        return true;
    }

    private static void manda(ServerLevel l, Vec3 a, Capa c, float tono, ServerPlayer solo) {
        SoundEvent e = ForgeRegistries.SOUND_EVENTS.getValue(c.id);
        if (e == null) return;
        long semilla = semilla(c);
        Holder<SoundEvent> h = ForgeRegistries.SOUND_EVENTS.getHolder(e).orElseGet(() -> Holder.direct(e));
        if (solo == null) l.playSeededSound(null, a.x, a.y, a.z, h, SoundSource.PLAYERS, c.volumen, tono, semilla);
        else if (!solo.hasDisconnected() && solo.serverLevel() == l) solo.connection.send(new ClientboundSoundPacket(h, SoundSource.PLAYERS, solo.getX(), solo.getY(), solo.getZ(), c.volumen, tono, semilla));
    }

    private static void tick(TickEvent.ServerTickEvent e) {
        if (COLA.isEmpty() || e.phase != TickEvent.Phase.END) return;
        for (Iterator<Espera> i = COLA.iterator(); i.hasNext(); ) {
            Espera x = i.next();
            ServerLevel l = null;
            for (ServerLevel w : e.getServer().getAllLevels()) if (w.dimension().location().equals(x.mundo)) l = w;
            if (l != null && l.getGameTime() < x.cuando) continue;
            i.remove();
            if (l != null) manda(l, x.donde, x.capa, x.tono, x.solo);
        }
    }

    // ---------------------------------------------------------------- la versión

    /** La semilla de una versión distinta de la anterior de ese mismo sonido. Sirve en los dos lados. */
    public static synchronized long semilla(Capa c) {
        if (c.versiones != 3) return AZAR.nextLong();
        int antes = ULTIMA.getOrDefault(c.id, -1), v = antes < 0 ? AZAR.nextInt(3) : (antes + 1 + AZAR.nextInt(2)) % 3;
        ULTIMA.put(c.id, v);
        return SEMILLA[v];
    }

    /** Qué versión elige el juego con esa semilla: la misma cuenta que hace al resolver un sonido de tres pesos iguales. */
    public static int version(long semilla) { return RandomSource.create(semilla).nextInt(3); }

    private static long[] semillas() {
        long[] s = {-1, -1, -1};
        for (long k = 1, faltan = 3; faltan > 0; k++) {
            int v = version(k);
            if (s[v] < 0) { s[v] = k; faltan--; }
        }
        return s;
    }

    // ---------------------------------------------------------------- los datos

    private static Map<String, Sonido> lee(String... archivos) {
        Map<String, Sonido> m = new HashMap<>();
        for (String a : archivos) {
            try (InputStream in = Sonidos.class.getResourceAsStream(a)) {
                if (in == null) continue;
                JsonObject o = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
                for (Map.Entry<String, JsonElement> e : o.entrySet()) {
                    JsonArray v = e.getValue().getAsJsonArray();
                    Capa[] capas = new Capa[v.size() - 1];
                    for (int i = 1; i < v.size(); i++) {
                        JsonArray c = v.get(i).getAsJsonArray();
                        ResourceLocation id = ResourceLocation.tryParse(c.get(0).getAsString());
                        capas[i - 1] = new Capa(id, c.get(1).getAsFloat(), c.get(2).getAsFloat(), c.get(3).getAsInt(), id.getNamespace().equals("codecinis") ? 3 : 1);
                    }
                    m.put(e.getKey(), new Sonido(e.getKey(), v.get(0).getAsFloat(), capas));
                }
            } catch (Exception e) {
                // Sin la lista el juego sigue: cada momento vuelve a su sonido de antes.
                com.mojang.logging.LogUtils.getLogger().error("Code Cinis: no se pudo leer {}", a, e);
            }
        }
        return m;
    }
}
