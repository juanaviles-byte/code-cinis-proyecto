package com.codecinis.viva.clases.invocador_de_materia;

import com.mojang.math.Transformation;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * La copia de un bloque que se mueve. El bloque de verdad no se toca nunca. Para quien mira es el {@code block_display} del juego;
 * no se guarda con el mundo, así que un cierre brusco no deja nada tirado. Se mueve con un solo aviso por paso: el resto lo dibuja
 * cada juego.
 */
public final class Cuerpo extends Display.BlockDisplay {
    private final BlockState bloque;

    public Cuerpo(Level l, BlockState bloque, Vec3 base) {
        super(EntityType.BLOCK_DISPLAY, l);
        this.bloque = bloque;
        setPos(base);
        va(Vec3.ZERO, 0, .02F, 0);
        l.addFreshEntity(this);
    }

    public BlockState bloque() { return bloque; }

    @Override public boolean shouldBeSaved() { return false; }

    /** Hasta ese punto, contado desde donde nació, girado y con ese tamaño, en esos ticks. El punto es el centro de abajo. */
    public void va(Vec3 d, float giro, float mide, int ticks) {
        Quaternionf q = new Quaternionf().rotateY(giro);
        Vector3f esquina = new Vector3f(-mide / 2, 0, -mide / 2).rotate(q).add((float) d.x, (float) d.y, (float) d.z);
        CompoundTag t = new CompoundTag();
        t.put("block_state", NbtUtils.writeBlockState(bloque));
        Transformation.EXTENDED_CODEC.encodeStart(NbtOps.INSTANCE, new Transformation(esquina, q, new Vector3f(mide, mide, mide), null)).result().ifPresent(x -> t.put("transformation", x));
        t.putInt("interpolation_duration", ticks);
        t.putInt("start_interpolation", 0);
        t.putFloat("view_range", 1);
        readAdditionalSaveData(t);
    }
}
