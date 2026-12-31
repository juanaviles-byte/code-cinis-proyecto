package com.codecinis.objetos;

import com.codecinis.maestro.Maestro;
import com.codecinis.objetos.Cosas.Familia;
import com.codecinis.objetos.Cosas.Ficha;
import com.codecinis.viva.Estado;
import com.codecinis.viva.Estados;
import com.codecinis.viva.Portador;
import com.codecinis.viva.Vivas;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Lo que sale de un oficio, en manos de cualquiera. Abre el estado de la clase que lo hizo, a nombre de quien lo usa: así lo
 * completa el otro, también quien se lo regaló. Nunca completa, nunca suma daño y nunca reemplaza un estado que ya está puesto.
 */
public final class CosaItem extends Item {
    /** A qué huele el trapo: el nombre de un ser. */
    public static final String PRESA = "presa";
    /** Para quién es, si tiene nombre. */
    public static final String PARA = "para";
    private static final double ALCANCE = 16, RADIO = 2.5;
    private final Ficha f;

    CosaItem(Ficha f, int apila) {
        super(new Properties().stacksTo(apila));
        this.f = f;
    }

    // ---------------------------------------------------------------- los cuatro modos de usarlo

    /** De un golpe: R2 a un enemigo. */
    @Override
    public boolean hurtEnemy(ItemStack s, LivingEntity q, LivingEntity quien) {
        if (f.familia != Familia.GOLPE || !(quien instanceof ServerPlayer p) || !Cosas.ENCENDIDA) return false;
        if (p.getCooldowns().isOnCooldown(this) || !Maestro.enemigo(q, p)) return false;
        if (Estados.de(q) != null) return no(p, "ocupado");
        abre(p, q, s);
        gasta(p, s);
        return true;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level l, Player quien, InteractionHand mano) {
        ItemStack s = quien.getItemInHand(mano);
        if (quien instanceof ServerPlayer p && Cosas.ENCENDIDA) {
            switch (f.familia) {
                case GOLPE -> no(p, "golpea");
                case LANZA -> lanza(p, s);
                case RESPIRA -> respira(p, p, s);
                case HUELE -> huele(p, s);
            }
        }
        return InteractionResultHolder.success(s);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack s, Player quien, LivingEntity q, InteractionHand mano) {
        if (f.familia != Familia.RESPIRA && f.familia != Familia.HUELE) return InteractionResult.PASS;
        if (quien instanceof ServerPlayer p && Cosas.ENCENDIDA) {
            // En creativo el juego trabaja sobre una copia: se usa siempre lo que hay en la mano.
            ItemStack real = p.getItemInHand(mano);
            if (f.familia == Familia.HUELE) toma(p, q, real);
            else if (Maestro.enemigo(q, p)) no(p, "a_los_tuyos");
            else respira(p, q, real);
        }
        return InteractionResult.sidedSuccess(quien.level().isClientSide);
    }

    /** De lanzar: L2, hasta 16 bloques. Alcanza a tres. */
    private void lanza(ServerPlayer p, ItemStack s) {
        Vec3 de = p.getEyePosition(), hasta = de.add(p.getLookAngle().scale(ALCANCE));
        HitResult b = p.pick(ALCANCE, 1, false);
        if (b.getType() != HitResult.Type.MISS) hasta = b.getLocation();
        EntityHitResult e = ProjectileUtil.getEntityHitResult(p.level(), p, de, hasta, new AABB(de, hasta).inflate(1), q -> Maestro.enemigo(q, p));
        Vec3 donde = e != null ? e.getEntity().position().add(0, e.getEntity().getBbHeight() / 2, 0) : hasta;
        List<LivingEntity> cerca = p.level().getEntitiesOfClass(LivingEntity.class, new AABB(donde, donde).inflate(RADIO), q -> q.isAlive() && Maestro.enemigo(q, p) && Estados.de(q) == null);
        if (cerca.isEmpty()) {
            no(p, "nadie");
            return;
        }
        cerca.sort(java.util.Comparator.comparingDouble(q -> q.distanceToSqr(donde)));
        for (LivingEntity q : cerca.subList(0, Math.min(3, cerca.size()))) abre(p, q, s);
        ServerLevel l = p.serverLevel();
        for (int i = 1; i < 6; i++) {
            Vec3 v = de.lerp(donde, i / 6.0);
            l.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, s.copyWithCount(1)), v.x, v.y, v.z, 1, .02, .02, .02, 0);
        }
        gasta(p, s);
    }

    /** De respirar: L2 al aire para uno, o a un compañero, animal o aldeano. A quien lleva su nombre le hace el doble. */
    private void respira(ServerPlayer p, LivingEntity q, ItemStack s) {
        MobEffect mal = null;
        for (MobEffectInstance x : q.getActiveEffects()) if (x.getEffect().getCategory() == MobEffectCategory.HARMFUL) mal = x.getEffect();
        if (mal == null && q.getHealth() >= q.getMaxHealth()) {
            no(p, "sano");
            return;
        }
        boolean suyo = s.hasTag() && s.getTag().hasUUID(PARA) && s.getTag().getUUID(PARA).equals(q.getUUID());
        if (mal != null) q.removeEffect(mal);
        q.heal(suyo ? 8 : 4);
        if (q != p) abre(p, q, s);
        else humo(q, 8);
        Suena.RESPIRA.en(q);
        gasta(p, s);
    }

    /** Un trapo limpio toma el olor de quien se toca. */
    private void toma(ServerPlayer p, LivingEntity q, ItemStack s) {
        if (q instanceof Player) {
            no(p, "gente");
            return;
        }
        ItemStack x = s.split(1);
        x.getOrCreateTag().putString(PRESA, EntityType.getKey(q.getType()).toString());
        x.getTag().putInt(Cosas.ASPECTO, 1);
        p.getInventory().placeItemBackInInventory(x);
        humo(q, 6);
        Suena.TOMA.en(p);
        p.displayClientMessage(Component.translatable("codecinis.objetos.huele", q.getType().getDescription()), true);
        p.getCooldowns().addCooldown(this, 20);
    }

    /** Un trapo con olor dice dónde está el más cercano de esa especie. No se gasta. */
    private void huele(ServerPlayer p, ItemStack s) {
        EntityType<?> t = presa(s);
        if (t == null) {
            no(p, "limpio");
            return;
        }
        LivingEntity mas = null;
        for (LivingEntity q : p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(32, 16, 32), q -> q.getType() == t && q.isAlive() && q != p)) if (mas == null || q.distanceToSqr(p) < mas.distanceToSqr(p)) mas = q;
        p.getCooldowns().addCooldown(this, 40);
        if (mas == null) {
            p.displayClientMessage(Component.translatable("codecinis.objetos.sin_rastro", t.getDescription()), true);
            Suena.FALTA.en(p);
            return;
        }
        p.displayClientMessage(Component.translatable("codecinis.objetos.rastro", t.getDescription(), (int) mas.distanceTo(p), InstrumentoItem.rumbo(p, mas)), true);
        Suena.HUELE.en(p);
        Vec3 v = mas.position().subtract(p.position()).normalize();
        for (int i = 1; i < 5; i++) p.serverLevel().sendParticles(p, polvo(), true, p.getX() + v.x * i, p.getY() + .15, p.getZ() + v.z * i, 3, .1, .02, .1, 0);
    }

    @Nullable
    private static EntityType<?> presa(ItemStack s) { return s.hasTag() && s.getTag().contains(PRESA) ? EntityType.byString(s.getTag().getString(PRESA)).orElse(null) : null; }

    // ---------------------------------------------------------------- lo común

    /** Deja el estado de la clase que lo hizo. Quien no lleva una clase de estas consigue lo mismo, más simple y sin jugada de a dos. */
    private void abre(ServerPlayer p, LivingEntity q, ItemStack s) {
        Portador j = Vivas.de(p);
        int ticks = f.ticks[Cosas.aspecto(s)];
        if (j != null) j.deja(q, f.estado, ticks);
        else simple(p, q, f.estado, ticks);
        boolean pareja = false;
        if (j != null) for (int c : f.pareja) pareja |= c == j.clase.numero;
        humo(q, pareja ? 18 : 9);
        Suena.abre(f.estado).en(q);
        if (pareja) Suena.PAREJA.en(q);
    }

    private static void simple(ServerPlayer p, LivingEntity q, Estado e, int ticks) {
        switch (e) {
            case QUEBRADO -> q.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, ticks, 0, false, false), p);
            case SENALADO -> q.addEffect(new MobEffectInstance(MobEffects.GLOWING, ticks, 0, false, false), p);
            case IMPREGNADO, SUJETO -> q.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, 1, false, false), p);
            case DISTRAIDO -> { if (q instanceof Mob m) m.setTarget(null); }
            case RESPALDADO -> q.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, ticks, 0, false, false), p);
        }
    }

    private void gasta(ServerPlayer p, ItemStack s) {
        if (!p.getAbilities().instabuild) s.shrink(1);
        p.getCooldowns().addCooldown(this, 30);
    }

    /** No se pudo: se oye y dice por qué. No gasta nada. */
    private boolean no(ServerPlayer p, String que) {
        p.displayClientMessage(Component.translatable("codecinis.objetos.no." + que), true);
        Suena.FALTA.en(p);
        return false;
    }

    private DustParticleOptions polvo() { return new DustParticleOptions(Vec3.fromRGB24(f.color).toVector3f(), 1.1F); }
    private void humo(LivingEntity q, int cuanto) { if (q.level() instanceof ServerLevel l) l.sendParticles(polvo(), q.getX(), q.getY(.6), q.getZ(), cuanto, q.getBbWidth() * .4, q.getBbHeight() * .25, q.getBbWidth() * .4, 0); }

    @Override public String getDescriptionId(ItemStack s) { return Cosas.aspecto(s) == 0 ? getDescriptionId() : getDescriptionId() + "." + Cosas.aspecto(s); }

    @Override
    public void appendHoverText(ItemStack s, @Nullable Level l, List<Component> t, TooltipFlag x) {
        t.add(Component.translatable("codecinis.objetos.familia." + f.familia.name().toLowerCase(java.util.Locale.ROOT) + (f.familia == Familia.GOLPE || f.familia == Familia.LANZA ? "." + f.estado.name().toLowerCase(java.util.Locale.ROOT) : "")).withStyle(ChatFormatting.GRAY));
        EntityType<?> q = presa(s);
        if (q != null) t.add(Component.translatable("codecinis.objetos.huele", q.getDescription()).withStyle(ChatFormatting.DARK_GRAY));
        t.add(Component.translatable("codecinis.objetos.lo_hizo", Cosas.titulo(f.clase)).withStyle(ChatFormatting.DARK_GRAY));
    }
}
