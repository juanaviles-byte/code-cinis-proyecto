package com.codecinis.compat;

import com.codecinis.client.ClientSecrets;
import net.minecraftforge.registries.ForgeRegistries;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.EntityAccessor;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;

/**
 * Jade no cuenta secretos: al mirar un bloque o una criatura que sigue oculta para este jugador, no muestra nada. Solo
 * existe si Jade está instalado: es Jade quien carga esta clase.
 */
@WailaPlugin
public final class JadeSecrets implements IWailaPlugin {
    private static boolean registered;

    /** Si Jade ya cargó esta pieza. Para las pruebas. */
    public static boolean registered() {
        return registered;
    }

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registered = true;
        registration.addRayTraceCallback((hit, accessor, original) -> {
            // En una leccion, arriba va lo que hay que hacer.
            if (com.codecinis.client.aprende.VistaAprende.hay()) return null;
            // En un duelo, arriba van las barras. Y un portador se presenta solo: sus corazones no dicen nada.
            if (com.codecinis.client.grimorios.VistaGrimorios.enDuelo() || accessor instanceof EntityAccessor e && e.getEntity() instanceof com.codecinis.grimorios.Portador) {
                return null;
            }
            if (accessor instanceof BlockAccessor block && ClientSecrets.hidesBlock(ForgeRegistries.BLOCKS.getKey(block.getBlock()))) {
                return null;
            }
            if (accessor instanceof EntityAccessor entity
                    && ClientSecrets.hidesEntity(ForgeRegistries.ENTITY_TYPES.getKey(entity.getEntity().getType()))) {
                return null;
            }
            return accessor;
        });
    }
}
