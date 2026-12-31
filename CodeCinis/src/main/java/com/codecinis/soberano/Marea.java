package com.codecinis.soberano;

import com.codecinis.core.soberano.Corte;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** La marea: ocho hileras de brazos que corren ocho bloques hacia donde se miraba, sujetan y se van. Es una entidad y un solo dibujo. */
public final class Marea extends Entity {
    public static final int DURA = 44, CORRE = 16;
    public static final double LARGO = 8;
    /**
     * Cuántas de las ocho hileras se dibujan: cuatro. Con las ocho, en el PC de la persona y con los 38 mods, el peor
     * segundo de la marea costaba cerca de 0,24 ms por cuadro junto a la máscara, el arma y un corrupto, y con la barra de
     * experiencia pasaba de 0,25. Con seis no alcanzó a bajar lo suficiente. Se dibujan la primera, la tercera, la sexta y
     * la última, así la ola sigue llegando igual de lejos. Solo cambia el dibujo: la marea sujeta lo mismo. Para volver a
     * las ocho, que {@link #seDibuja} devuelva siempre verdadero.
     */
    public static final int HILERAS = 4;

    public static boolean seDibuja(int hilera) {
        return hilera == 0 || hilera == 2 || hilera == 5 || hilera == 7;
    }
    private final Set<Integer> tocados = new HashSet<>();
    private ServerPlayer dueno;

    public Marea(EntityType<? extends Marea> tipo, Level nivel) {
        super(tipo, nivel);
        noPhysics = true;
    }

    Marea(ServerPlayer p) {
        this(Formas.MAREA.get(), p.level());
        dueno = p;
        moveTo(p.getX(), p.getY(), p.getZ(), p.getYRot(), 0);
    }

    @Override public void tick() {
        super.tick();
        if (level().isClientSide) return;
        if (tickCount > DURA || dueno == null) {
            discard();
            return;
        }
        if (tickCount > CORRE || !(level() instanceof ServerLevel l)) return;
        double z = LARGO * tickCount / CORRE;
        Vec3 m = Vec3.directionFromRotation(0, getYRot()), c = position().add(m.scale(z));
        Soberano.granos(l, c, 1.5 + z * .3, .5, 5);
        for (LivingEntity q : Soberano.cerca(this, LARGO + 2)) {
            Vec3 d = q.position().subtract(position());
            double a = d.dot(m), lado = Math.abs(d.x * m.z - d.z * m.x);
            if (Soberano.enemigo(q, dueno) && a > 0 && a < z + .6 && lado < 1 + a * .28 && Math.abs(d.y) < 2 && tocados.add(q.getId())) {
                q.hurt(damageSources().indirectMagic(this, dueno), Corte.DANO_MAREA);
                q.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, Corte.SUJETA, 6, false, false));
                q.setDeltaMovement(Vec3.ZERO);
            }
        }
    }

    @Override protected void defineSynchedData() { }
    @Override protected void readAdditionalSaveData(CompoundTag t) { }
    @Override protected void addAdditionalSaveData(CompoundTag t) { }
    @Override public boolean shouldBeSaved() { return false; }
}
