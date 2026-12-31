package com.codecinis.aldeas;

import com.codecinis.CodeCinis;
import com.mojang.datafixers.util.Either;
import com.mojang.datafixers.util.Pair;
import com.mojang.logging.LogUtils;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.levelgen.structure.pools.SinglePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorList;
import net.minecraftforge.event.server.ServerAboutToStartEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;
import org.slf4j.Logger;

/**
 * Suma seis edificios a la lista de casas de la aldea de llanura de Minecraft, una vez, al iniciar el servidor.
 * <p>
 * Se hace por código y no con un archivo porque un archivo reemplazaría la lista entera y borraría lo que suman otros
 * mods (Farmer's Delight y Bountiful también la amplían por código). Si algo falla queda una línea en el registro y el
 * servidor sigue: la aldea de llanura sale como la de Minecraft.
 * <p>
 * Los pesos y el procesador son los del paquete de piezas de las aldeas (primera tanda).
 */
@Mod.EventBusSubscriber(modid = CodeCinis.ID)
public final class CasasDeLlanura {
    private static final Logger LOGGER = LogUtils.getLogger();

    /** La lista de Minecraft que se amplía. */
    private static final ResourceLocation LISTA = new ResourceLocation("minecraft", "village/plains/houses");
    /** El procesador que no cambia nada: el mismo que nombran las piezas. */
    private static final ResourceLocation SIN_CAMBIOS = new ResourceLocation("minecraft", "empty");

    /** Cada edificio con su peso: cuántas veces entra en el sorteo. La lista de Minecraft suma 87. */
    private static final String[] EDIFICIOS = {"copias", "taberna", "escuela", "lavadero", "mirador", "cerrada"};
    private static final int[] PESOS = {9, 5, 5, 3, 1, 4};

    /** Nombres de los campos privados, como los conoce Forge: rawTemplates, templates y template. */
    private static final String CAMPO_PARES = "f_210559_";
    private static final String CAMPO_SORTEO = "f_210560_";
    private static final String CAMPO_PIEZA = "f_210411_";

    private CasasDeLlanura() {
    }

    @SubscribeEvent
    public static void alIniciar(ServerAboutToStartEvent evento) {
        try {
            int sumados = suma(evento.getServer().registryAccess());
            if (sumados > 0) {
                LOGGER.info("Code Cinis: {} edificios sumados a la aldea de llanura", sumados);
            }
        } catch (Throwable e) {
            LOGGER.warn("Code Cinis: no se pudieron sumar edificios a la aldea de llanura: {}", e.toString());
        }
    }

    /** Devuelve cuántos edificios sumó. Los que ya estaban en la lista no se repiten. */
    @SuppressWarnings("unchecked")
    private static int suma(RegistryAccess registros) throws ReflectiveOperationException {
        Registry<StructureTemplatePool> listas = registros.registryOrThrow(Registries.TEMPLATE_POOL);
        StructureTemplatePool lista = listas.get(LISTA);
        if (lista == null) {
            throw new IllegalStateException("falta la lista " + LISTA);
        }
        Holder<StructureProcessorList> procesador = registros.registryOrThrow(Registries.PROCESSOR_LIST)
                .getHolderOrThrow(ResourceKey.create(Registries.PROCESSOR_LIST, SIN_CAMBIOS));

        // Todo lo que puede fallar va antes de tocar la lista: o se suman los seis o no cambia nada.
        Field campoPares = ObfuscationReflectionHelper.findField(StructureTemplatePool.class, CAMPO_PARES);
        Field campoSorteo = ObfuscationReflectionHelper.findField(StructureTemplatePool.class, CAMPO_SORTEO);
        Field campoPieza = ObfuscationReflectionHelper.findField(SinglePoolElement.class, CAMPO_PIEZA);
        List<Pair<StructurePoolElement, Integer>> pares =
                (List<Pair<StructurePoolElement, Integer>>) campoPares.get(lista);
        ObjectArrayList<StructurePoolElement> sorteo = (ObjectArrayList<StructurePoolElement>) campoSorteo.get(lista);

        Set<ResourceLocation> yaEstan = new HashSet<>();
        for (Pair<StructurePoolElement, Integer> par : pares) {
            if (par.getFirst() instanceof SinglePoolElement pieza) {
                ((Either<ResourceLocation, ?>) campoPieza.get(pieza)).left().ifPresent(yaEstan::add);
            }
        }

        List<Pair<StructurePoolElement, Integer>> nuevos = new ArrayList<>();
        for (int i = 0; i < EDIFICIOS.length; i++) {
            ResourceLocation id = new ResourceLocation(CodeCinis.ID, "aldea/llanura/" + EDIFICIOS[i] + "_2");
            if (yaEstan.contains(id)) {
                continue;
            }
            StructurePoolElement pieza = StructurePoolElement.single(id.toString(), procesador)
                    .apply(StructureTemplatePool.Projection.RIGID);
            nuevos.add(Pair.of(pieza, PESOS[i]));
        }
        if (nuevos.isEmpty()) {
            return 0;
        }

        // La lista de pares puede ser de solo lectura: se cambia por una copia ampliada.
        List<Pair<StructurePoolElement, Integer>> ampliada = new ArrayList<>(pares);
        ampliada.addAll(nuevos);
        campoPares.set(lista, ampliada);
        // El sorteo guarda cada pieza tantas veces como pesa.
        for (Pair<StructurePoolElement, Integer> par : nuevos) {
            for (int i = 0; i < par.getSecond(); i++) {
                sorteo.add(par.getFirst());
            }
        }
        return nuevos.size();
    }
}
