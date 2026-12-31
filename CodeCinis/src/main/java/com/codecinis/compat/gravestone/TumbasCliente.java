package com.codecinis.compat.gravestone;

import com.codecinis.core.tumba.EleccionTumba;
import com.codecinis.core.tumba.EleccionTumba.Vista;
import com.codecinis.core.tumba.FichaTumba;
import com.codecinis.core.tumba.MarcaTumba;
import de.maxhenkel.gravestone.Main;
import de.maxhenkel.gravestone.tileentity.GraveStoneTileEntity;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.IntFunction;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** Solo cliente, y solo si Gravestone está instalado. */
public final class TumbasCliente {
    /** Qué marca tiene dibujada cada tumba, para rehacer su trozo de mundo solo cuando haga falta. */
    static final Map<BlockPos, Long> DIBUJADA = new ConcurrentHashMap<>();
    static Map<String, FichaTumba> lista = Map.of();
    static IntFunction<String> nombre = n -> null;

    private TumbasCliente() {
    }

    /** {@code fichas} sale de tumbas.json; {@code nombres}, de la lista de clases que el mod ya tiene. */
    public static void registra(IEventBus mod, Map<String, FichaTumba> fichas, IntFunction<String> nombres) {
        lista = fichas;
        nombre = nombres;
        mod.addListener(TumbasCliente::pideModelos);
        mod.addListener(TumbasCliente::envuelve);
        mod.addListener(TumbasCliente::colores);
        mod.addListener(TumbasCliente::prepara);
    }

    private static void pideModelos(ModelEvent.RegisterAdditional e) {
        lista.values().forEach(f -> e.register(new ResourceLocation(f.modelo())));
    }

    private static void envuelve(ModelEvent.ModifyBakingResult e) {
        DIBUJADA.clear();
        Map<String, BakedModel> pieles = new HashMap<>();
        BakedModel falta = e.getModels().get(net.minecraft.client.resources.model.ModelBakery.MISSING_MODEL_LOCATION);
        lista.forEach((id, f) -> {
            BakedModel m = e.getModels().get(new ResourceLocation(f.modelo()));
            if (m != null && m != falta) pieles.put(id, m);
        });
        for (BlockState estado : Main.GRAVESTONE.get().getStateDefinition().getPossibleStates()) {
            e.getModels().computeIfPresent(BlockModelShaper.stateToModelLocation(estado), (k, m) -> new ModeloTumba(m, pieles));
        }
    }

    /** 1 es la gema y 2 el canto. El 0 se deja libre: las astillas al romper lo usan para teñirse. */
    private static void colores(RegisterColorHandlersEvent.Block e) {
        e.register((estado, mundo, pos, capa) -> {
            if (mundo == null || pos == null || capa < 1 || capa > 2) return -1;
            Vista v = vista(mundo, pos);
            return capa == 1 ? v.gema() : v.canto();
        }, Main.GRAVESTONE.get());
    }

    /** Gravestone registra su dibujante en este mismo aviso; lo encolado corre después de todos, así que el nuestro queda. */
    private static void prepara(FMLClientSetupEvent e) {
        e.enqueueWork(() -> BlockEntityRenderers.register(Main.GRAVESTONE_TILEENTITY.get(), DibujoTumba::new));
    }

    static long marca(BlockEntity b) {
        return b instanceof GraveStoneTileEntity && b.getPersistentData().contains(MarcaTumba.CLAVE, Tag.TAG_LONG)
                ? b.getPersistentData().getLong(MarcaTumba.CLAVE) : 0;
    }

    static Vista vista(BlockGetter mundo, BlockPos pos) {
        return vista(mundo.getBlockEntity(pos));
    }

    static Vista vista(BlockEntity b) {
        long n = marca(b);
        if (n == 0) return Vista.ORIGINAL;
        var yo = Minecraft.getInstance().player;
        boolean dueno = yo != null && yo.getUUID().equals(((GraveStoneTileEntity) b).getDeath().getPlayerUUID());
        return EleccionTumba.elige(MarcaTumba.lee(n), dueno, nombre, lista);
    }
}
