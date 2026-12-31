package com.codecinis.viva;

import com.codecinis.CodeCinis;
import com.codecinis.core.viva.Niveles;
import com.codecinis.ingeniero.Ingeniero;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * El aguante de las clases, en un solo lugar: baja o sube lo que llega de un golpe. No toca los corazones ni la barra.
 *
 * <p>Solo cuenta lo que viene de alguien. Caerse, ahogarse, el hambre, el vacío y lo que una clase se cobra a sí misma siguen
 * igual para todas: no son pelea.
 */
@Mod.EventBusSubscriber(modid = CodeCinis.ID)
public final class Aguante {
    private Aguante() { }

    /** La clase con nivel que lleva, o nulo. */
    @org.jetbrains.annotations.Nullable
    private static String clase(ServerPlayer p, @org.jetbrains.annotations.Nullable Portador j) { return j != null ? j.clase.nombre : Ingeniero.es(p) ? Ingeniero.NOMBRE : null; }

    static boolean dePelea(ServerPlayer p, DamageSource s) {
        Entity quien = s.getEntity() != null ? s.getEntity() : s.getDirectEntity();
        return quien != null && quien != p && !s.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
    }

    /** Antes que la piel del Ingeniero y que la armadura: así todo lo que lo cubre dura lo mismo que él. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void alRecibir(LivingHurtEvent e) {
        if (!Niveles.encendido() || !(e.getEntity() instanceof ServerPlayer p) || !dePelea(p, e.getSource())) return;
        Portador j = Vivas.de(p);
        String c = clase(p, j);
        if (c != null) e.setAmount(e.getAmount() * Niveles.recibe(c, j == null ? 0 : j.vivo.rango()));
    }
}
