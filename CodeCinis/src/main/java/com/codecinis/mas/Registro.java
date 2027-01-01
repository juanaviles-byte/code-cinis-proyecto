package com.codecinis.mas;

import com.codecinis.CodeCinis;
import java.util.function.Supplier;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.registries.*;

/** Lo que se suma para que el mundo entero quede disponible: muebles, cartas, partes, cuerpos y materia viva. */
public final class Registro {
    static final DeferredRegister<Block> BLOQUES = DeferredRegister.create(ForgeRegistries.BLOCKS, CodeCinis.ID);
    static final DeferredRegister<Item> OBJETOS = DeferredRegister.create(ForgeRegistries.ITEMS, CodeCinis.ID);
    static final DeferredRegister<EntityType<?>> SERES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, CodeCinis.ID);

    public static final RegistryObject<Block> ATRIL = mueble("atril_de_clases", "clases", MapColor.WOOD, SoundType.WOOD);
    public static final RegistryObject<Block> ALTAR = mueble("altar_de_arcanos", "arcano", MapColor.STONE, SoundType.STONE);
    public static final RegistryObject<Block> MESA = mueble("mesa_de_costura", "cuerpos", MapColor.WOOD, SoundType.WOOD);


    /** La materia viva, en el orden de {@link Materia.Tipo}. */
    public static final java.util.List<RegistryObject<Block>> MATERIA = new java.util.ArrayList<>();
    public static final RegistryObject<EntityType<Levantado>> LEVANTADO = SERES.register("cuerpo_levantado", () -> EntityType.Builder.<Levantado>of(Levantado::new, MobCategory.MISC).sized(.7F, 1.9F).noSave().noSummon().clientTrackingRange(6).build("cuerpo_levantado"));
    public static final RegistryObject<EntityType<Cadaver>> CADAVER = SERES.register("cadaver", () -> EntityType.Builder.<Cadaver>of(Cadaver::new, MobCategory.MISC).sized(1.5F, .5F).clientTrackingRange(5).updateInterval(20).build("cadaver"));
    public static final RegistryObject<Item> CARTA = OBJETOS.register("carta_en_blanco", () -> new CartaEnBlanco(new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> MAZO = OBJETOS.register("mazo", () -> new MazoItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> BREBAJE = OBJETOS.register("brebaje", () -> new Frascos.Brebaje(new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> POLVO = OBJETOS.register("polvo", () -> new Frascos.Polvo(new Item.Properties()));
    public static final RegistryObject<Block> MORTERO = bloque("mortero", () -> new Frascos.Mortero(Properties.of().mapColor(MapColor.STONE).strength(1.5F, 6).sound(SoundType.STONE).noOcclusion()));
    public static final RegistryObject<EntityType<Frascos.Lanzado>> LANZADO = SERES.register("brebaje_lanzado", () -> EntityType.Builder.<Frascos.Lanzado>of(Frascos.Lanzado::new, MobCategory.MISC).sized(.25F, .25F).clientTrackingRange(4).updateInterval(10).build("brebaje_lanzado"));
    static {
        String[] n = {"ceniza_viva", "brasa_viva", "vaho", "espora_viva", "savia_viva", "barro_de_ceniza", "rescoldo", "costra_fraguada", "ambar"};
        for (Materia.Tipo t : Materia.Tipo.values()) MATERIA.add(bloque(n[t.ordinal()], () -> new Materia(t, switch (t) {
            case CENIZA -> Properties.of().mapColor(MapColor.COLOR_GRAY).strength(.2F).sound(SoundType.SAND).noOcclusion();
            case BRASA -> Properties.of().mapColor(MapColor.FIRE).strength(.4F).sound(SoundType.BASALT).lightLevel(s -> 9).randomTicks();
            case VAHO -> Properties.of().mapColor(MapColor.WOOL).strength(0).sound(SoundType.WOOL).noOcclusion().noCollission().replaceable().noLootTable();
            case ESPORA -> Properties.of().mapColor(MapColor.TERRACOTTA_YELLOW).strength(.1F).sound(SoundType.FUNGUS).noOcclusion().noCollission().randomTicks();
            case SAVIA -> Properties.of().mapColor(MapColor.COLOR_ORANGE).strength(.3F).sound(SoundType.HONEY_BLOCK).noOcclusion();
            case BARRO -> Properties.of().mapColor(MapColor.TERRACOTTA_GRAY).strength(.5F).sound(SoundType.MUD);
            case RESCOLDO -> Properties.of().mapColor(MapColor.COLOR_GRAY).strength(.5F).sound(SoundType.BASALT).lightLevel(s -> 4).randomTicks();
            case COSTRA -> Properties.of().mapColor(MapColor.STONE).strength(1.8F, 6).sound(SoundType.DEEPSLATE);
            case AMBAR -> Properties.of().mapColor(MapColor.COLOR_ORANGE).strength(.8F).sound(SoundType.AMETHYST).lightLevel(s -> 3).noOcclusion();
        })));
    }

    private Registro() { }

    static RegistryObject<Block> bloque(String nombre, Supplier<Block> b) {
        RegistryObject<Block> r = BLOQUES.register(nombre, b);
        OBJETOS.register(nombre, () -> new BlockItem(r.get(), new Item.Properties()));
        return r;
    }
    private static RegistryObject<Block> mueble(String nombre, String capitulo, MapColor c, SoundType s) { return bloque(nombre, () -> new Mueble(capitulo, Properties.of().mapColor(c).strength(2, 6).sound(s).noOcclusion())); }

    public static void conecta(IEventBus bus) {
        BLOQUES.register(bus); OBJETOS.register(bus); SERES.register(bus);
        bus.addListener((net.minecraftforge.event.BuildCreativeModeTabContentsEvent e) -> { if (e.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) OBJETOS.getEntries().forEach(o -> e.accept(o.get())); });
        MinecraftForge.EVENT_BUS.register(DesdeCero.class); MinecraftForge.EVENT_BUS.register(Comienza.class); MinecraftForge.EVENT_BUS.register(Pueblos.class); MinecraftForge.EVENT_BUS.register(Materia.class); MinecraftForge.EVENT_BUS.register(Costura.class); MinecraftForge.EVENT_BUS.register(Herreria.class); MinecraftForge.EVENT_BUS.register(com.codecinis.maestro.Micelio.class); com.codecinis.maestro.Micelio.conecta(); MinecraftForge.EVENT_BUS.register(Turnos.class); MinecraftForge.EVENT_BUS.register(Alquimia.class); MinecraftForge.EVENT_BUS.register(Cartas.class); MinecraftForge.EVENT_BUS.register(Duelistas.class); MinecraftForge.EVENT_BUS.register(com.codecinis.lugares.Lugares.class); MinecraftForge.EVENT_BUS.register(Arcanos.class); MinecraftForge.EVENT_BUS.register(Viajes.class);
        bus.addListener((EntityAttributeCreationEvent e) -> e.put(LEVANTADO.get(), Levantado.atributos().build()));
        com.codecinis.aldeas.AldeaFirme.conecta(bus); com.codecinis.aldeas.obra.Remate.conecta(bus); com.codecinis.manos.Manos.conecta(bus); com.codecinis.bloques.Recoge.conecta(bus); com.codecinis.armadura.Armaduras.conecta(bus); com.codecinis.armadura.Traje.conecta(bus); com.codecinis.carga.Cargas.conecta(bus); com.codecinis.aldeas.Vida.conecta(); com.codecinis.mascara.Mascara.conecta(bus); com.codecinis.armadura.Reaccion.conecta(); com.codecinis.camino.Caminos.conecta(); Guia.conecta(); DesdeCero.conecta(); com.codecinis.aprende.Aprende.conecta(); com.codecinis.aspecto.Aspectos.conecta(); Pueblos.conecta(); Costura.conecta(); Herreria.conecta(); Alquimia.conecta(); Cartas.conecta(); Duelistas.conecta(); com.codecinis.lugares.Lugares.conecta(); Arcanos.conecta(); Viajes.conecta(); com.codecinis.metal.Colada.conecta(bus);
        ParteItem.conecta(bus); com.codecinis.ritual.CartaDeAltar.conecta(bus); com.codecinis.memoria.ConectaMemoria.conecta(bus); com.codecinis.grimorios.ConectaGrimorios.conecta(bus); com.codecinis.vacio.ConectaVacio.conecta(bus); com.codecinis.pulso.ConectaPulso.conecta(bus); com.codecinis.libros.ConectaLibros.conecta(bus); com.codecinis.logros.Suenan.conecta(bus); com.codecinis.logros.Logros.conecta(); com.codecinis.senales.Senales.conecta(); com.codecinis.mundo.Mundo.conecta(); com.codecinis.senales.Emisores.conecta(); com.codecinis.vivo.Cuenta.conecta();
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.codecinis.client.mas.ConectaMas.conecta(bus));
    }
}
