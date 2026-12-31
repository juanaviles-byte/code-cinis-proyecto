package com.codecinis.ingeniero;

import com.codecinis.core.piel.Especial;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.Tags;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * Lo que el mazo y el taladro dejan en un enemigo: aturdido, o con la guardia abierta. Se consulta solo cuando alguien
 * recibe un golpe; no corre por tick ni se guarda en la partida.
 */
public final class Marcas {
    private static final class Marca {
        long aturdido, guardia;
        int golpes;
    }

    private static final Map<LivingEntity, Marca> DE = new WeakHashMap<>();

    private Marcas() { }

    private static Marca de(LivingEntity q, long t) {
        if (DE.size() > 32) DE.values().removeIf(m -> t > m.aturdido && t > m.guardia);
        return DE.computeIfAbsent(q, k -> new Marca());
    }

    /** Lo levanta del suelo y lo deja un momento sin moverse ni pegar. A los jefes y a los que nada empuja, no. */
    static void levanta(LivingEntity q, Vec3 hacia, long t) {
        double cede = 1 - q.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
        if (cede <= .01 || q.getType().is(Tags.EntityTypes.BOSSES)) return;
        q.setDeltaMovement(hacia.x * .15 * cede, Especial.LEVANTA * cede, hacia.z * .15 * cede);
        q.hurtMarked = true;
        q.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, Especial.ATURDE, 6, false, false, false));
        de(q, t).aturdido = t + Especial.ATURDE;
    }

    /** Un golpe más del taladro sobre su guardia. */
    static void abre(LivingEntity q, long t) {
        Marca m = de(q, t);
        m.golpes = t < m.guardia ? Math.min(Especial.GUARDIA_MAXIMA, m.golpes + 1) : 1;
        m.guardia = t + Especial.GUARDIA_DURA;
        if (q.isBlocking()) q.stopUsingItem();
    }

    /** Un aturdido no pega con el cuerpo. Lo que ya venía volando, o una explosión, sigue igual. */
    @SubscribeEvent
    public static void alAtacarAturdido(LivingAttackEvent ev) {
        if (DE.isEmpty() || ev.getEntity().level().isClientSide || !(ev.getSource().getEntity() instanceof LivingEntity q) || ev.getSource().getDirectEntity() != q || ev.getSource().is(DamageTypeTags.IS_EXPLOSION)) return;
        Marca m = DE.get(q);
        if (m != null && q.level().getGameTime() < m.aturdido) ev.setCanceled(true);
    }

    /** Con la guardia abierta, todo golpe entra un poco más: el del Ingeniero y el de quien pelee a su lado. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void alHerirConGuardiaAbierta(LivingHurtEvent ev) {
        if (DE.isEmpty()) return;
        Marca m = DE.get(ev.getEntity());
        if (m != null && ev.getEntity().level().getGameTime() < m.guardia) ev.setAmount(ev.getAmount() * Especial.guardia(m.golpes));
    }
}
