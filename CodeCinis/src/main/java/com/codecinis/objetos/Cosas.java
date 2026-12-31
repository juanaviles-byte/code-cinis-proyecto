package com.codecinis.objetos;

import com.codecinis.CodeCinis;
import com.codecinis.core.viva.Receta;
import com.codecinis.viva.Estado;
import com.codecinis.viva.Portador;
import com.google.gson.Gson;
import com.mojang.logging.LogUtils;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegisterEvent;

/**
 * Los instrumentos de las clases y lo que sale de sus oficios. Qué es cada cosa se lee de {@code data/codecinis/objetos/lista.json}.
 * Se conecta solo: no hay que tocar el constructor del mod.
 */
@Mod.EventBusSubscriber(modid = CodeCinis.ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class Cosas {
    /** Apagada, los objetos existen igual (un mundo guardado no pierde nada), pero no hacen nada. */
    public static final boolean ENCENDIDA = true;
    /** Qué aspecto se ve: 0, 1 o 2. En los instrumentos lo pone el rango; en lo demás es la variante. */
    public static final String ASPECTO = "aspecto";

    /** Cómo se usa algo en manos de cualquiera. Una regla por familia. */
    public enum Familia { GOLPE, LANZA, RESPIRA, HUELE }

    /** Lo que sale de un oficio. */
    static final class Ficha {
        int clase;
        Familia familia;
        /** El que deja la clase que lo hizo. */
        Estado estado;
        /** Cuánto dura el estado, por variante. */
        int[] ticks = {100, 100, 160};
        /** Las clases que su ficha nombra en «con quién se busca». */
        int[] pareja = {};
        int color = 0xFFFFFF;
        /** Qué variante sale, por el comienzo del nombre de la receta. */
        Map<String, Integer> receta = Map.of();
    }

    private static final class Lista {
        Map<String, Integer> instrumentos;
        Map<String, Ficha> cosas;
        /** Dónde se pone lo vivo de cada clase con su instrumento en la mano: x, y, z y tamaño. */
        Map<String, float[]> encaje = Map.of();
    }

    static final Lista LISTA = lee();

    private Cosas() { }

    private static Lista lee() {
        try (InputStream en = Cosas.class.getResourceAsStream("/data/codecinis/objetos/lista.json")) {
            return new Gson().fromJson(new InputStreamReader(en, StandardCharsets.UTF_8), Lista.class);
        } catch (java.io.IOException | RuntimeException e) {
            LogUtils.getLogger().error("Code Cinis: la lista de objetos no se pudo leer", e);
            Lista l = new Lista();
            l.instrumentos = Map.of();
            l.cosas = Map.of();
            return l;
        }
    }

    public static ResourceLocation id(String nombre) { return ResourceLocation.fromNamespaceAndPath(CodeCinis.ID, nombre); }

    /** Va al final de todos: si una clase ya registró ese nombre, el de aquí se retira. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void alRegistrar(RegisterEvent e) {
        if (!e.getRegistryKey().equals(ForgeRegistries.Keys.ITEMS)) return;
        LISTA.instrumentos.forEach((n, clase) -> pone(e, n, () -> new InstrumentoItem(clase, n)));
        LISTA.cosas.forEach((n, f) -> pone(e, n, () -> new CosaItem(f, 16)));
    }

    private static void pone(RegisterEvent e, String nombre, java.util.function.Supplier<Item> que) {
        if (!ForgeRegistries.ITEMS.containsKey(id(nombre))) e.register(ForgeRegistries.Keys.ITEMS, id(nombre), que);
    }

    @SubscribeEvent
    public static void alMostrar(BuildCreativeModeTabContentsEvent e) {
        if (!e.getTabKey().equals(CreativeModeTabs.TOOLS_AND_UTILITIES)) return;
        for (String n : LISTA.instrumentos.keySet()) if (item(n) instanceof InstrumentoItem i) e.accept(i);
        for (String n : LISTA.cosas.keySet()) if (item(n) instanceof CosaItem) for (int v = 0; v < 3; v++) e.accept(de(n, v));
    }

    /** x, y, z en píxeles y tamaño; tamaño 0, ahí no se ve. Nulo: queda como está. */
    @org.jetbrains.annotations.Nullable
    public static float[] encaje(String clase) { return LISTA.encaje.get(clase); }

    static Item item(String nombre) { return ForgeRegistries.ITEMS.getValue(id(nombre)); }

    /** Todos los de aquí, para el dibujo. */
    public static List<Item> todos() {
        List<Item> l = new java.util.ArrayList<>();
        for (String n : LISTA.instrumentos.keySet()) if (item(n) instanceof InstrumentoItem i) l.add(i);
        for (String n : LISTA.cosas.keySet()) if (item(n) instanceof CosaItem i) l.add(i);
        return l;
    }

    /** Una cosa de oficio, en una de sus tres variantes. Para el {@code sale} de cada clase. */
    public static ItemStack de(String nombre, int variante) {
        ItemStack s = new ItemStack(item(nombre));
        if (variante > 0 && !s.isEmpty()) s.getOrCreateTag().putInt(ASPECTO, Math.min(2, variante));
        return s;
    }

    // ---------------------------------------------------------------- de dónde salen

    /**
     * Terminó un oficio. La clase ya guardó o entregó lo suyo; <b>si salió perfecto, sobra uno para regalar.</b> Es la misma regla para
     * todas. Lo llama la base, una vez, al final de cada oficio.
     */
    public static void sobra(Portador j, Receta r, int calidad, boolean raro) {
        if (!ENCENDIDA || calidad < 2) return;
        for (Map.Entry<String, Ficha> e : LISTA.cosas.entrySet()) {
            // La que registra su propia clase ya sale de ahí.
            if (e.getValue().clase != j.clase.numero || !(item(e.getKey()) instanceof CosaItem) || r.sale.equals(CodeCinis.ID + ":" + e.getKey())) continue;
            ItemStack s = de(e.getKey(), variante(j, e.getKey(), e.getValue(), r, raro));
            j.p.getInventory().placeItemBackInInventory(s);
            j.despues(30, () -> j.di("codecinis.objetos.sobra", s.getHoverName()));
            return;
        }
    }

    // ---------------------------------------------------------------- para las clases que registran lo suyo

    /** Un objeto de esta lista, para registrarlo desde su clase con ese mismo nombre: sirve en manos de cualquiera. */
    public static Item cosa(String nombre, int apila) {
        Ficha f = LISTA.cosas.get(nombre);
        return f == null ? new Item(new Item.Properties().stacksTo(apila)) : new CosaItem(f, apila);
    }

    /** Un objeto que solo su clase sabe poner. En otras manos contesta de quién es. */
    public static Item deClase(int clase, Item.Properties p) { return new PrestadaItem(clase, p); }

    /** Un sahumerio con nombre: a esa persona o animal le cura el doble. */
    public static ItemStack para(net.minecraft.world.entity.LivingEntity quien) {
        ItemStack s = de("sahumerio", 1);
        if (!s.isEmpty()) s.getOrCreateTag().putUUID(CosaItem.PARA, quien.getUUID());
        return s;
    }

    /** El lugar, el cielo y la receta deciden: siempre se entiende por qué. */
    private static int variante(Portador j, String nombre, Ficha f, Receta r, boolean raro) {
        for (Map.Entry<String, Integer> e : f.receta.entrySet()) if (r.nombre.startsWith(e.getKey())) return e.getValue();
        var b = j.p.level().getBiome(j.p.blockPosition());
        return switch (nombre) {
            case "frasco_del_lugar" -> b.is(BiomeTags.IS_OCEAN) || b.is(BiomeTags.IS_BEACH) || b.is(BiomeTags.IS_RIVER) ? 2 : b.is(BiomeTags.IS_MOUNTAIN) || b.value().getBaseTemperature() < .2F ? 1 : 0;
            case "nudo_de_cobre" -> raro ? 2 : j.p.level().isThundering() ? 1 : 0;
            case "nudo_de_viento" -> aspectoDe(j.vivo.rango());
            case "lamina_suelta" -> raro ? 2 : 1;
            case "trapo_con_rastro" -> 0;
            case "capsula" -> raro ? 2 : Math.min(1, aspectoDe(j.vivo.rango()));
            default -> raro ? 2 : 0;
        };
    }

    public static int aspecto(ItemStack s) { return s.hasTag() ? net.minecraft.util.Mth.clamp(s.getTag().getInt(ASPECTO), 0, 2) : 0; }

    /** Ascua y Llama, Fragua y Corona, Ceniza Eterna. */
    public static int aspectoDe(int rango) { return rango >= 4 ? 2 : rango >= 2 ? 1 : 0; }

    static Component titulo(int clase) {
        com.codecinis.viva.Lista l = com.codecinis.viva.Lista.de(clase);
        return Component.literal(l == null ? "" : l.titulo);
    }
}
