package com.codecinis.core;

import com.codecinis.CodeCinis;
import com.mojang.logging.LogUtils;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.CapabilityToken;
import net.minecraftforge.common.capabilities.ICapabilitySerializable;
import net.minecraftforge.common.capabilities.RegisterCapabilitiesEvent;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

/** Une {@link CodeCinisPlayerData} a cada jugador, la guarda con él y la conserva al morir o cambiar de dimensión. */
public final class PlayerDataEvents {
    public static final Capability<CodeCinisPlayerData> DATA = CapabilityManager.get(new CapabilityToken<>() { });
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final ResourceLocation KEY = ResourceLocation.fromNamespaceAndPath(CodeCinis.ID, "player");

    private PlayerDataEvents() {
    }

    public static void onRegisterCapabilities(RegisterCapabilitiesEvent event) {
        event.register(CodeCinisPlayerData.class);
    }

    @SubscribeEvent
    public static void onAttach(AttachCapabilitiesEvent<Entity> event) {
        if (event.getObject() instanceof Player) {
            // Sin invalidar el LazyOptional al desaparecer el jugador: sería definitivo y onClone no podría leer
            // los datos de quien acaba de morir, ni siquiera después de reviveCaps().
            event.addCapability(KEY, new Provider());
        }
    }

    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone event) {
        Player original = event.getOriginal();
        original.reviveCaps();
        original.getCapability(DATA).ifPresent(old -> event.getEntity().getCapability(DATA)
                .ifPresent(fresh -> fresh.deserializeNBT(old.serializeNBT())));
        original.invalidateCaps();
    }

    /** Un mundo guardado con un Code Cinis más nuevo se puede abrir sin dañarlo, pero hay que saber que no se guarda. */
    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player
                && (player.getCapability(DATA).map(CodeCinisPlayerData::isFromNewerVersion).orElse(false)
                || CodeCinisColecciones.get(player.server).isFromNewerVersion())) {
            LOGGER.warn("Code Cinis: este mundo se guardó con una versión más nueva del mod. Sus datos se conservan "
                    + "intactos y lo que cambie ahora no se guardará.");
            player.sendSystemMessage(Component.translatable("codecinis.data.newer_version"));
        }
    }

    private static final class Provider implements ICapabilitySerializable<CompoundTag> {
        private final CodeCinisPlayerData data = new CodeCinisPlayerData();
        private final LazyOptional<CodeCinisPlayerData> holder = LazyOptional.of(() -> data);

        @Override
        public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
            return DATA.orEmpty(capability, holder);
        }

        @Override
        public CompoundTag serializeNBT() {
            return data.serializeNBT();
        }

        @Override
        public void deserializeNBT(CompoundTag tag) {
            data.deserializeNBT(tag);
        }
    }
}
