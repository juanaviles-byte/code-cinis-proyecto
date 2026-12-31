package com.codecinis.viva;

import com.codecinis.core.viva.Hecho;
import com.codecinis.core.viva.Receta;
import com.codecinis.core.viva.Trabajo;
import com.codecinis.core.viva.Trabajo.Da;
import com.mojang.logging.LogUtils;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * El oficio de cada clase, guiado por {@code data/codecinis/oficios/<clase>.json}. Nada se gasta hasta el último paso: por eso
 * dejarlo a medias, morir o salir no pierde ni duplica nada.
 */
final class Oficio {
    private static final Map<String, List<Receta>> DE = new HashMap<>();
    /** Gestos que la base pide al dibujo de la clase, si los tiene: 14 un paso bien hecho, 15 terminó. */
    static final int PASO = 14, FIN = 15;
    private static final ItemStack[] NADA = {};

    private Oficio() { }

    static List<Receta> recetas(String clase) {
        return DE.computeIfAbsent(clase, c -> {
            try (InputStream en = Oficio.class.getResourceAsStream("/data/codecinis/oficios/" + c + ".json")) {
                return en == null ? List.of() : Receta.lee(new InputStreamReader(en, StandardCharsets.UTF_8));
            } catch (java.io.IOException | RuntimeException e) {
                LogUtils.getLogger().error("Code Cinis: el oficio de {} no se pudo leer", c, e);
                return List.of();
            }
        });
    }

    static boolean es(ItemStack s, String que) {
        if (s.isEmpty()) return false;
        if (que.startsWith("#")) return s.is(TagKey.create(Registries.ITEM, ResourceLocation.parse(que.substring(1))));
        return ResourceLocation.parse(que).equals(ForgeRegistries.ITEMS.getKey(s.getItem()));
    }

    /** L2 en su taller. Empieza la receta cuyo primer paso pide lo que lleva en la mano, o sigue la que está a medias. */
    static boolean usa(Portador j, BlockPos b) {
        ItemStack mano = j.p.getMainHandItem();
        long t = j.ahora();
        if (j.trabajo == null) {
            Receta r = cual(j, mano);
            if (r == null) return false;
            if (!j.clase.empieza(j, r, b)) {
                j.brazo();
                j.suena(SoundEvents.DISPENSER_FAIL, .35F, 1.5F);
                return true;
            }
            j.trabajo = new Trabajo(r, t);
            j.taller = b.immutable();
            j.puesto = new ItemStack[r.pasos.size()];
            java.util.Arrays.fill(j.puesto, ItemStack.EMPTY);
            j.casilla = new int[r.pasos.size()];
            j.trazoX = Double.NaN;
            // Sin objeto que poner, el primer L2 solo empieza; si el primer paso es tocar, ya cuenta.
            if (r.pasos.get(0).gesto != Receta.Gesto.PON && r.pasos.get(0).gesto != Receta.Gesto.TOCA) {
                if (!com.codecinis.sonido.Sonidos.suena(j.p, "oficio.empieza")) j.suena(SoundEvents.NOTE_BLOCK_XYLOPHONE.value(), .8F, .7F);
                dice(j);
                Vivas.alDia(j);
                return true;
            }
        }
        if (j.trabajo.ahora().gesto == Receta.Gesto.TOCA) {
            String que = j.trabajo.ahora().que;
            return (que == null || esBloque(j.p.level().getBlockState(b), que)) && sigue(j, j.trabajo.toca(b.asLong(), t));
        }
        ItemStack antes = mano.copyWithCount(1);
        int paso = j.trabajo.paso();
        boolean pone = j.trabajo.ahora().gesto == Receta.Gesto.PON;
        Da d = j.trabajo.usa(que -> es(mano, que), t);
        if (pone && d != Da.NADA) {
            j.puesto[paso] = antes;
            j.casilla[paso] = j.p.getInventory().selected;
        }
        if (d != Da.NADA && !antes.isEmpty()) {
            j.mundo().sendParticles(new ItemParticleOption(ParticleTypes.ITEM, antes), b.getX() + .5, b.getY() + 1.1, b.getZ() + .5, 5, .15, .05, .15, .03);
        }
        return sigue(j, d);
    }

    /** Primero la receta que pide lo que lleva en la mano; si no, una que no pida nada al empezar. */
    @org.jetbrains.annotations.Nullable
    static Receta cual(Portador j, ItemStack mano) { return cual(j.clase, j.vivo.modo(), mano); }

    /** En los dos lados. */
    @org.jetbrains.annotations.Nullable
    static Receta cual(ClaseViva clase, int modo, ItemStack mano) {
        Receta libre = null;
        for (Receta r : recetas(clase.nombre)) {
            if (r.modo >= 0 && r.modo != modo) continue;
            Receta.Paso p = r.pasos.get(0);
            if (p.gesto == Receta.Gesto.PON && es(mano, p.que)) return r;
            if (p.gesto != Receta.Gesto.PON && libre == null && clase.suArma(mano)) libre = r;
        }
        return libre;
    }

    private static boolean esBloque(net.minecraft.world.level.block.state.BlockState s, String que) {
        if (que.startsWith("#")) return s.is(TagKey.create(Registries.BLOCK, ResourceLocation.parse(que.substring(1))));
        return ResourceLocation.parse(que).equals(ForgeRegistries.BLOCKS.getKey(s.getBlock()));
    }

    /** En cada tick, solo con R2 apretado en su oficio: por dónde pasa la mirada. Los puntos que faltan se ven en la cara. */
    static void traza(Portador j) {
        float[] f = j.trabajo.punto();
        if (f == null) return;
        if (!(j.p.pick(5, 1, false) instanceof net.minecraft.world.phys.BlockHitResult h) || h.getType() != net.minecraft.world.phys.HitResult.Type.BLOCK || !h.getBlockPos().equals(j.taller) || !Double.isNaN(j.trazoX) && h.getDirection() != j.cara) {
            return;
        }
        j.cara = h.getDirection();
        net.minecraft.world.phys.Vec3 v = h.getLocation().subtract(net.minecraft.world.phys.Vec3.atLowerCornerOf(j.taller));
        net.minecraft.world.phys.Vec3 der = derecha(j.cara), arr = arriba(j.cara);
        double x = 8 + 16 * v.subtract(.5, .5, .5).dot(der), y = 8 + 16 * v.subtract(.5, .5, .5).dot(arr);
        boolean primera = Double.isNaN(j.trazoX);
        sigue(j, j.trabajo.mira(primera ? x : j.trazoX, primera ? y : j.trazoY, x, y, j.ahora()));
        j.trazoX = x;
        j.trazoY = y;
        if (j.trabajo != null && (f = j.trabajo.punto()) != null && j.ahora() % 4 == 0) {
            net.minecraft.world.phys.Vec3 q = net.minecraft.world.phys.Vec3.atCenterOf(j.taller).add(net.minecraft.world.phys.Vec3.atLowerCornerOf(j.cara.getNormal()).scale(.53))
                    .add(der.scale((f[0] - 8) / 16)).add(arr.scale((f[1] - 8) / 16));
            j.mundo().sendParticles(j.p, ParticleTypes.WAX_ON, true, q.x, q.y, q.z, 1, 0, 0, 0, 0);
        }
    }

    /** Hacia dónde es la derecha y hacia dónde es arriba, para quien mira esa cara de frente. */
    private static net.minecraft.world.phys.Vec3 derecha(net.minecraft.core.Direction c) {
        return net.minecraft.world.phys.Vec3.atLowerCornerOf((c.getAxis().isVertical() ? net.minecraft.core.Direction.EAST : c.getCounterClockWise()).getNormal());
    }
    private static net.minecraft.world.phys.Vec3 arriba(net.minecraft.core.Direction c) {
        return c.getAxis().isVertical() ? new net.minecraft.world.phys.Vec3(0, 0, c == net.minecraft.core.Direction.UP ? -1 : 1) : new net.minecraft.world.phys.Vec3(0, 1, 0);
    }

    /** El paso lo cuenta la clase: ahí los botones son de ella. */
    static boolean esDeLaClase(Portador j) { return j.trabajo.ahora().gesto == Receta.Gesto.HECHO; }

    static boolean golpea(Portador j) { return sigue(j, j.trabajo.golpea(j.ahora())); }
    static boolean suelta(Portador j, long aguanto) {
        j.trazoX = Double.NaN;
        j.trabajo.corta();
        return sigue(j, j.trabajo.suelta(aguanto, j.ahora()));
    }
    static void camina(Portador j, double bloques) { sigue(j, j.trabajo.camina(bloques, j.ahora())); }
    static void hecho(Portador j, Hecho h) { sigue(j, j.trabajo.hecho(h, j.ahora())); }

    /** Cada segundo, solo con algo a medias. */
    static void revisa(Portador j) {
        if (j.trabajo.abandonado(j.ahora()) || j.p.distanceToSqr(j.taller.getCenter()) > j.trabajo.receta.lejos * j.trabajo.receta.lejos || !j.clase.taller(j.p.level().getBlockState(j.taller))) deja(j);
    }

    static void deja(Portador j) {
        if (j.trabajo == null) return;
        j.trabajo = null;
        j.taller = null;
        j.puesto = NADA;
        Vivas.alDia(j);
    }

    private static boolean sigue(Portador j, Da d) {
        if (d == Da.NADA) return false;
        if (d == Da.SIGUE) {
            if (!com.codecinis.sonido.Momentos.suyo(j, "oficio")) j.suena(SoundEvents.COPPER_HIT, .6F, 1);
            return true;
        }
        Trabajo w = j.trabajo;
        // Se oye si salió a tiempo: sube como una escala; tosco, suena sordo.
        if (d == Da.BIEN) {
            if (w.termino()) { } else if (!com.codecinis.sonido.Momentos.suyo(j, "oficio")) j.suena(SoundEvents.NOTE_BLOCK_XYLOPHONE.value(), .8F, .7F + .15F * w.paso());
            j.gesto(PASO);
        } else {
            if (!com.codecinis.sonido.Sonidos.suena(j.p, "oficio.se_pasa")) j.suena(SoundEvents.NOTE_BLOCK_BASEDRUM.value(), .8F, .8F);
        }
        if (w.termino()) termina(j, w);
        else dice(j);
        Vivas.alDia(j);
        return true;
    }

    private static void dice(Portador j) {
        String s = j.trabajo.ahora().dice;
        if (!s.isEmpty()) j.p.displayClientMessage(Component.literal(s), true);
    }

    private static void termina(Portador j, Trabajo w) {
        BlockPos donde = j.taller;
        ItemStack[] puesto = j.puesto;
        deja(j);
        Receta r = w.receta;
        if (!j.p.getAbilities().instabuild && !gasta(j.p.getInventory(), r, puesto, j.casilla)) {
            j.di("codecinis.viva.falta_algo");
            Vivas.nada(j, null);
            return;
        }
        int calidad = w.calidad();
        boolean raro = r.raroDeCada100 > 0 && j.p.getRandom().nextInt(100) < r.raroDeCada100 * (calidad == 2 ? 2 : 1);
        ItemStack s = new ItemStack(ForgeRegistries.ITEMS.getValue(ResourceLocation.parse(raro ? r.raro : r.sale)), r.cuantos);
        // Ya no trabaja, pero la clase todavía puede preguntar dónde fue y con qué: lugar() y puesto() valen mientras dura «sale».
        j.taller = donde;
        j.puesto = puesto;
        try {
            s = j.clase.sale(j, r, calidad, s);
        } finally {
            if (j.trabajo == null) {
                j.taller = null;
                j.puesto = NADA;
            }
        }
        if (s != null && !s.isEmpty()) j.p.getInventory().placeItemBackInInventory(s);
        com.codecinis.objetos.Cosas.sobra(j, r, calidad, raro);
        j.gesto(FIN);
        boolean suyo = com.codecinis.sonido.Momentos.suyo(j, "termina");
        // Lo raro se nota: el brillo queda encima, bajito.
        if (raro || !suyo) j.suena(raro ? SoundEvents.AMETHYST_BLOCK_RESONATE : SoundEvents.PLAYER_LEVELUP, suyo ? .4F : .7F, calidad == 2 ? 1.5F : 1.1F);
        j.avisa(Hecho.HACE, calidad, r.nombre);
    }

    /**
     * Todo o nada: primero cuenta y después saca. Cada paso gasta <b>lo que el jugador puso</b>: esa casilla, después otra igual,
     * después la misma cosa. Solo si no alcanza toma otra que también calce, y nunca una con nombre, encantada o marcada.
     */
    private static boolean gasta(Inventory i, Receta r, ItemStack[] puesto, int[] casilla) {
        int[] quita = new int[i.getContainerSize()], falta = new int[r.pasos.size()];
        for (int p = 0; p < falta.length; p++) falta[p] = r.pasos.get(p).gesto == Receta.Gesto.PON ? r.pasos.get(p).cuantos : 0;
        // Por vueltas, y no paso a paso: así lo que sobra de un paso no se lleva lo que se puso en otro.
        for (int vuelta = 0; vuelta < 4; vuelta++) {
            for (int p = 0; p < falta.length; p++) {
                for (int k = 0; k < quita.length && falta[p] > 0; k++) {
                    ItemStack s = i.getItem(k);
                    int hay = s.getCount() - quita[k];
                    if (hay <= 0 || !toma(vuelta, s, puesto[p], k == casilla[p], r.pasos.get(p).que)) continue;
                    int n = Math.min(hay, falta[p]);
                    quita[k] += n;
                    falta[p] -= n;
                }
            }
        }
        for (int f : falta) if (f > 0) return false;
        for (int k = 0; k < quita.length; k++) if (quita[k] > 0) i.removeItem(k, quita[k]);
        return true;
    }

    private static boolean toma(int vuelta, ItemStack s, ItemStack puesto, boolean esa, String que) {
        return switch (vuelta) {
            case 0 -> esa && ItemStack.isSameItemSameTags(s, puesto);
            case 1 -> ItemStack.isSameItemSameTags(s, puesto);
            case 2 -> !s.hasTag() && s.is(puesto.getItem());
            default -> !s.hasTag() && es(s, que);
        };
    }
}
