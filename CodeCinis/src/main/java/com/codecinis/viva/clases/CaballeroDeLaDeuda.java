package com.codecinis.viva.clases;

import com.codecinis.core.viva.Hecho;
import com.codecinis.core.viva.Reglas;
import com.codecinis.viva.Boton;
import com.codecinis.viva.ClaseViva;
import com.codecinis.viva.Conjuro;
import com.codecinis.viva.Estado;
import com.codecinis.viva.Portador;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.stats.Stats;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TieredItem;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Toma por adelantado y vuelve a pagar. Lo vivo es la cadena: un eslabón por deuda, y cada deuda la hace más larga y más lenta.
 * Su oficio lo lleva la clase, no una receta: se engancha con L2, se tira caminando hacia atrás y se suelta con L2.
 */
public final class CaballeroDeLaDeuda extends ClaseViva {
    public static final boolean ENCENDIDA = true;
    private static final int SUELTA = 0, CARGADA = 1, TIRANTE = 2, MORDIDA = 3;
    private static final int E_LATIGO = 0, E_ARROJA = 1, E_CADENA = 2, E_DE_PIE = 3, E_COBRA = 4;
    private static final int G_LATIGO = 1, G_ENGANCHA = 2, G_SALDA = 3, G_APUNTA = 4, G_ARROJA = 5, G_COBRA = 6;
    private static final String T = "codecinis.viva.caballero_de_la_deuda.";
    private static final String ASPECTO = "aspecto";
    private static final int[] CUPO = {1, 3, 4, 5, 5};
    /** En el modo: de 0 a 5, cuántas debe, para que el dibujo muestre un eslabón por deuda. Este bit: arroja primero la más grande. */
    private static final int GRANDE = 8;

    private enum Cosa {
        CAMPO(SoundEvents.CROP_BREAK), ARBOL(SoundEvents.WOOD_HIT), ANIMAL(SoundEvents.COW_AMBIENT), CAMA(SoundEvents.WOOL_HIT),
        FOGATA(SoundEvents.CAMPFIRE_CRACKLE), AGUANTE(SoundEvents.CHAIN_HIT);
        final SoundEvent suena;
        Cosa(SoundEvent s) { suena = s; }
        String clave() { return T + "cosa." + name().toLowerCase(java.util.Locale.ROOT); }
    }

    private static final class Debe {
        Cosa que;
        /** 1 a 3. */
        int tamano;
        long vence;
        BlockPos donde = BlockPos.ZERO;
        String mundo = "";
        /** Qué animal es, si es uno. */
        String cual = "";
    }

    private static final class Suyo {
        /** De la más vieja a la más nueva. */
        final List<Debe> debe = new ArrayList<>(5);
        /** Las pagadas, como maña para el próximo tirón. */
        final List<Cosa> prendas = new ArrayList<>(3);
        /** La primera que no pagó: no se abre nunca. */
        @Nullable Cosa impaga;
        /** Lo que alguien le debe a él: vuelve al amanecer. */
        ItemStack leDeben = ItemStack.EMPTY;

        // De paso.
        @Nullable BlockPos gancho;
        @Nullable Animal bestia;
        double desde;
        int tira, mira, desorden, fuego;
        long suelta, pelea = -10000, prestado;
        float doble;
    }

    public CaballeroDeLaDeuda() { super(16, "caballero_de_la_deuda"); }

    @Override public boolean encendida() { return ENCENDIDA; }

    @Override
    protected Reglas comoEs() {
        // La necesidad es lo que debe: la pone cada segundo. Aquí solo se crece y se escucha.
        return new Reglas()
                .crece(1, Hecho.HACE, 3)
                .crece(2, Hecho.HACE, 10).crece(2, Hecho.VENCE, 25)
                .crece(3, Hecho.HACE, 25).crece(3, Hecho.PROPIO_B, 10)
                .crece(4, Hecho.HACE, 60).crece(4, Hecho.VENCE, 150)
                .oye(Hecho.DUERME, Hecho.AMANECE, Hecho.GOLPEA, Hecho.RECIBE);
    }

    @Override public Set<Estado> completaMejor() { return EnumSet.of(Estado.RESPALDADO, Estado.SENALADO); }
    @Override public int modos() { return 2; }

    /** Su oficio no usa la mesa de la base: engancha cosas del mundo con la mano vacía, y así poner bloques agachado sigue igual. */
    @Override public boolean taller(BlockState s) { return false; }

    @Override
    public boolean puede(Portador j, Boton b, Boton.Mira m) {
        Suyo x = x(j);
        return switch (b) {
            case GOLPE -> j.enemigoEnMira(alcance(j)) != null;
            case ESPECIAL -> j.enemigoEnMira(8) != null;
            case CONJURO_B -> !prenda(j).isEmpty();
            case OFICIO -> x.debe.size() < CUPO[j.vivo.rango()];
            case ORDENA -> j.vivo.rango() >= 2 && x.debe.size() >= 2;
            case L2 -> x.gancho != null || x.bestia != null || switch (m) {
                case AIRE -> true;
                case ENEMIGO -> !x.debe.isEmpty() && j.falta(E_ARROJA) == 0;
                case ALIADO -> j.mira(5) instanceof EntityHitResult e && carne(e.getEntity().getType()) != null;
                case BLOQUE -> j.mira(5) instanceof BlockHitResult h && cosa(j.mundo().getBlockState(h.getBlockPos())) != null;
            };
            default -> super.puede(j, b, m);
        };
    }

    /** La base dice lo general; un tick después, esto dice justo qué falta. */
    private static boolean no(Portador j, String clave, Object... con) {
        j.despues(1, () -> j.di(T + clave, con));
        return false;
    }

    // ---------------------------------------------------------------- guardar

    private static Suyo x(Portador j) { return (Suyo) j.suyo; }

    @Override
    public void entra(Portador j) {
        Suyo x = new Suyo();
        CompoundTag t = j.aparte();
        for (Tag q : t.getList("debe", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) q;
            int que = c.getByte("que");
            if (que < 0 || que >= Cosa.values().length || x.debe.size() >= 5) continue;
            Debe d = new Debe();
            d.que = Cosa.values()[que];
            d.tamano = Math.max(1, Math.min(3, c.getByte("tamano")));
            d.vence = c.getLong("vence");
            d.donde = BlockPos.of(c.getLong("donde"));
            d.mundo = c.getString("mundo");
            d.cual = c.getString("cual");
            x.debe.add(d);
        }
        for (byte b : t.getByteArray("prendas")) if (b >= 0 && b < Cosa.values().length && x.prendas.size() < 3) x.prendas.add(Cosa.values()[b]);
        if (t.contains("impaga")) x.impaga = Cosa.values()[Math.floorMod(t.getByte("impaga"), Cosa.values().length)];
        if (t.contains("le_deben")) x.leDeben = ItemStack.of(t.getCompound("le_deben"));
        j.suyo = x;
        cuenta(j);
    }

    private static void guarda(Portador j) {
        Suyo x = x(j);
        CompoundTag t = j.aparte();
        ListTag l = new ListTag();
        for (Debe d : x.debe) {
            CompoundTag c = new CompoundTag();
            c.putByte("que", (byte) d.que.ordinal());
            c.putByte("tamano", (byte) d.tamano);
            c.putLong("vence", d.vence);
            c.putLong("donde", d.donde.asLong());
            c.putString("mundo", d.mundo);
            c.putString("cual", d.cual);
            l.add(c);
        }
        t.put("debe", l);
        byte[] p = new byte[x.prendas.size()];
        for (int i = 0; i < p.length; i++) p[i] = (byte) x.prendas.get(i).ordinal();
        t.putByteArray("prendas", p);
        if (x.impaga != null) t.putByte("impaga", (byte) x.impaga.ordinal());
        if (x.leDeben.isEmpty()) t.remove("le_deben");
        else t.put("le_deben", x.leDeben.save(new CompoundTag()));
    }

    @Override public void sale(Portador j) { x(j).gancho = null; x(j).bestia = null; guarda(j); }
    @Override public void muda(Portador j) { x(j).gancho = null; x(j).bestia = null; x(j).prestado = 0; }

    /** Tras cada cambio: cuántos eslabones se ven, y cuánto pesa lo que debe. */
    private static void cuenta(Portador j) {
        Suyo x = x(j);
        j.vivo.modo(j.vivo.modo() & GRANDE | Math.min(5, x.debe.size()));
        pesa(j);
    }

    private static void pesa(Portador j) {
        Suyo x = x(j);
        int n = x.debe.size() * 14 + x.desorden;
        long pronto = Long.MAX_VALUE;
        for (Debe d : x.debe) {
            n += 4 * (d.tamano - 1);
            pronto = Math.min(pronto, d.vence);
        }
        n = Math.min(100, n);
        if (n != j.vivo.necesidad()) j.vivo.necesita(n - j.vivo.necesidad());
        if (n >= Reglas.PIDE) {
            if (j.vivo.animo() != MORDIDA) j.anima(MORDIDA, 5);
            return;
        }
        int a = pronto - j.ahora() < 1200 ? TIRANTE : x.debe.size() >= 2 ? CARGADA : SUELTA;
        if (j.vivo.animo() != a) j.anima(a, a == SUELTA ? 1 : 120);
    }

    // ---------------------------------------------------------------- pelear

    /** Con deudas alcanza lejos y vuelve lento; sin ellas, corto y rápido. Mordida, la cadena no se estira. */
    private static double alcance(Portador j) { return j.vivo.animo() == MORDIDA ? 3.3 : 3.3 + j.n("eslabon_largo", .7F) * x(j).debe.size(); }

    @Override
    public boolean golpe(Portador j) {
        Suyo x = x(j);
        if (j.falta(E_LATIGO) > 0) {
            j.suena(SoundEvents.CHAIN_STEP, .5F, .7F);          // la cadena todavía viene de vuelta
            return true;
        }
        LivingEntity q = j.enemigoEnMira(alcance(j));
        int n = x.debe.size();
        if (n > 0) j.lista(E_LATIGO, (int) (j.n("cada", 12) + j.n("eslabon_lento", 3) * n));
        j.gesto(G_LATIGO);
        j.suena(SoundEvents.CHAIN_HIT, .8F, 1.3F - .1F * n);
        return q != null && pega(j, q, j.n("golpe", 6) * (1 + j.n("eslabon_pega", .15F) * n));
    }

    private static boolean pega(Portador j, LivingEntity q, float dano) {
        Suyo x = x(j);
        if (x.impaga != null) dano += 1;
        boolean doble = x.doble > 0;
        if (doble) dano *= 1 + x.doble;
        if (!j.hiere(q, dano)) return false;
        if (x.fuego > 0) {
            x.fuego--;
            q.setSecondsOnFire(4);
        }
        if (doble) {
            x.doble = 0;
            efecto(j.p, MobEffects.MOVEMENT_SLOWDOWN, 80, 1);
            j.suena(SoundEvents.ANVIL_LAND, .5F, 1.2F);
            debeAguante(j);
        }
        return true;
    }

    private static void efecto(LivingEntity q, MobEffect e, int ticks, int nivel) { q.addEffect(new MobEffectInstance(e, ticks, nivel, false, false, true)); }

    /** Engancha al enemigo y tira: le roba el aguante, y eso también se debe. */
    @Override
    public boolean especial(Portador j) {
        LivingEntity q = j.enemigoEnMira(8);
        if (q == null) return no(j, "falta.enemigo");
        Suyo x = x(j);
        Vec3 v = j.p.position().subtract(q.position());
        double lejos = Math.max(.1, v.horizontalDistance()), fuerza = Math.min(1.3, .3 + lejos * .16) * (1 - q.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE));
        // El toque con que empieza a mantener no se come este golpe.
        q.invulnerableTime = 0;
        pega(j, q, j.n("especial", 5));
        if (lejos > 2) q.setDeltaMovement(v.x / lejos * fuerza, .25 * Math.min(1, fuerza), v.z / lejos * fuerza);
        q.hurtMarked = true;
        efecto(q, MobEffects.WEAKNESS, 100, 0);
        j.deja(q, Estado.QUEBRADO, 100);
        efecto(j.p, MobEffects.MOVEMENT_SPEED, 80, 0);
        j.gesto(G_ENGANCHA, q.position().add(0, q.getBbHeight() * .5, 0));
        j.suena(SoundEvents.CHAIN_PLACE, 1, .7F);
        if (!x.prendas.isEmpty()) gasta(j, q, x.prendas.remove(0));
        debeAguante(j);
        guarda(j);
        return true;
    }

    /** Una prenda saldada hace en un golpe lo que esa cosa sabía hacer. */
    private static void gasta(Portador j, LivingEntity q, Cosa c) {
        switch (c) {
            case CAMPO -> j.p.getFoodData().eat(3, .6F);
            case ARBOL -> efecto(j.p, MobEffects.ABSORPTION, 300, 1);
            case ANIMAL -> j.cura(j.p, 5);
            case CAMA -> efecto(q, MobEffects.MOVEMENT_SLOWDOWN, 100, 3);
            case FOGATA -> q.setSecondsOnFire(6);
            case AGUANTE -> efecto(j.p, MobEffects.DAMAGE_BOOST, 100, 0);
        }
        j.gesto(G_SALDA);
        j.suena(c.suena, 1, 1.2F);
        j.di(T + "prenda", Component.translatable(c.clave()));
    }

    /** El aguante robado se anota en un solo eslabón, que crece. Sin lugar para otro, no se roba más. */
    private static void debeAguante(Portador j) {
        Suyo x = x(j);
        Debe d = null;
        for (Debe o : x.debe) if (o.que == Cosa.AGUANTE) d = o;
        if (d != null) d.tamano = Math.min(3, d.tamano + 1);
        else if (x.debe.size() < CUPO[j.vivo.rango()]) anota(j, Cosa.AGUANTE, 1, j.p.blockPosition(), "");
        cuenta(j);
        guarda(j);
    }

    private static void anota(Portador j, Cosa c, int tamano, BlockPos donde, String cual) {
        Debe d = new Debe();
        d.que = c;
        d.tamano = tamano;
        // Un día de juego por algo chico, dos por algo grande. El aguante, cinco minutos.
        d.vence = j.ahora() + (c == Cosa.AGUANTE ? 6000 : (long) (j.n("plazo", 24000) * (.5F + .5F * tamano)));
        d.donde = donde.immutable();
        d.mundo = j.mundo().dimension().location().toString();
        d.cual = cual;
        x(j).debe.add(d);
        cuenta(j);
        guarda(j);
    }

    /** Paga con él: le arroja un eslabón. Si cae, queda saldado; si no, vuelve más pesado. */
    @Override
    public boolean alEnemigo(Portador j, LivingEntity q) {
        Suyo x = x(j);
        if (x.gancho != null || x.bestia != null) return toma(j);
        if (x.debe.isEmpty()) return no(j, "falta.deuda");
        if (q.distanceToSqr(j.p) > 144) return no(j, "falta.cerca");
        if (!j.lista(E_ARROJA, 40)) return no(j, "falta.espera");
        Debe d = cual(j);
        j.gesto(G_APUNTA);
        j.suena(SoundEvents.CHAIN_BREAK, 1, .8F);
        j.despues(5, () -> {
            if (!q.isAlive() || !x.debe.contains(d)) return;
            j.gesto(G_ARROJA, q.position().add(0, q.getBbHeight() * .6, 0));
            j.suena(d.que.suena, 1, .8F);
            j.suena(SoundEvents.ANVIL_LAND, .35F, 1.5F - .25F * d.tamano);
            q.invulnerableTime = 0;
            pega(j, q, j.n("arroja", 5) + j.n("arroja_mas", 3) * d.tamano);
            if (!q.isAlive()) {
                salda(j, d, q.position());
                if (q.getMaxHealth() >= 10) {
                    j.avisa(Hecho.PROPIO_B, 1, q);
                    j.avisa(Hecho.HACE, 1, "arroja");
                }
            } else {
                d.tamano = Math.min(3, d.tamano + 1);
                j.di(T + "vuelve", Component.translatable(d.que.clave()));
            }
            cuenta(j);
            guarda(j);
        });
        return true;
    }

    /** La que toca pagar: la más vieja, o la más grande si así lo eligió. */
    private static Debe cual(Portador j) {
        List<Debe> l = x(j).debe;
        Debe d = l.get(0);
        if ((j.vivo.modo() & GRANDE) != 0) for (Debe o : l) if (o.tamano > d.tamano) d = o;
        return d;
    }

    @Override
    public boolean cambia(Portador j) {
        j.vivo.modo(j.vivo.modo() ^ GRANDE);
        j.di(T + ((j.vivo.modo() & GRANDE) != 0 ? "orden.grande" : "orden.vieja"));
        return true;
    }

    /** Desde Fragua junta las dos más viejas en una. Antes, muestra lo que debe. */
    @Override
    public boolean ordena(Portador j) {
        Suyo x = x(j);
        if (j.vivo.rango() < 2 || x.debe.size() < 2) return alAire(j);
        Debe a = x.debe.get(0), b = x.debe.remove(1);
        a.tamano = Math.min(3, a.tamano + b.tamano);
        a.vence = Math.max(a.vence, b.vence) + 6000;
        j.gesto(G_COBRA);
        j.suena(SoundEvents.SMITHING_TABLE_USE, .8F, .8F);
        j.di(T + "junta", Component.translatable(a.que.clave()));
        cuenta(j);
        guarda(j);
        return true;
    }

    // ---------------------------------------------------------------- su oficio: tomar por adelantado

    @Nullable
    private static Cosa cosa(BlockState s) {
        if (s.getBlock() instanceof CropBlock) return Cosa.CAMPO;
        if (s.is(BlockTags.LOGS)) return Cosa.ARBOL;
        if (s.getBlock() instanceof BedBlock) return Cosa.CAMA;
        return s.getBlock() instanceof CampfireBlock ? Cosa.FOGATA : null;
    }

    @Nullable
    private static Debe debeEn(Portador j, BlockPos b, @Nullable Cosa c) {
        String m = j.mundo().dimension().location().toString();
        for (Debe d : x(j).debe) {
            if (d.que == Cosa.AGUANTE || d.que == Cosa.ANIMAL || !d.mundo.equals(m)) continue;
            // Una cama o un árbol se tocan por cualquier lado.
            double r = d.que == Cosa.CAMPO ? .1 : d.que == Cosa.ARBOL ? 40 : 1.1;
            if (d.que == c && d.donde.distSqr(b) <= r) return d;
            // Rompieron la cosa: se paga ahí mismo, con comida.
            if (c == null && d.donde.distSqr(b) <= 4 && cosa(j.mundo().getBlockState(d.donde)) != d.que) return d;
        }
        return null;
    }

    @Override
    public boolean alBloque(Portador j, BlockPos b, BlockState s, Direction cara) {
        Suyo x = x(j);
        if (x.gancho != null || x.bestia != null) return toma(j);
        Cosa c = cosa(s);
        Debe d = debeEn(j, b, c);
        if (d != null) return paga(j, d, Vec3.atCenterOf(b));
        if (c == null) return no(j, "falta.cosa");
        if (!cabe(j)) return false;
        if (!j.mundo().mayInteract(j.p, b)) return no(j, "falta.permiso");
        switch (c) {
            case CAMPO -> {
                CropBlock k = (CropBlock) s.getBlock();
                if (k.isMaxAge(s)) return no(j, "falta.maduro");
                if (k.getAge(s) < 2) return no(j, "falta.verde");
            }
            case ARBOL -> { if (!vivo(j, b)) return no(j, "falta.arbol"); }
            case FOGATA -> { if (!s.getValue(CampfireBlock.LIT)) return no(j, "falta.fuego"); }
            default -> { }
        }
        x.gancho = b.immutable();
        engancha(j, Vec3.atCenterOf(b), c);
        return true;
    }

    @Override
    public boolean alAliado(Portador j, LivingEntity q) {
        Suyo x = x(j);
        if (x.gancho != null || x.bestia != null) return toma(j);
        if (!(q instanceof Animal a) || carne(q.getType()) == null) return no(j, "falta.cosa");
        String tipo = EntityType.getKey(q.getType()).toString();
        for (Debe d : x.debe) if (d.que == Cosa.ANIMAL && d.cual.equals(tipo)) return paga(j, d, q.position());
        if (!cabe(j)) return false;
        // La edad del animal es el descanso del juego después de criar: así no se le pide dos veces seguidas.
        if (a.getAge() != 0) return no(j, "falta.cansado");
        x.bestia = a;
        engancha(j, q.position(), Cosa.ANIMAL);
        return true;
    }

    @Nullable private static Item carne(EntityType<?> t) { return t == EntityType.COW ? Items.BEEF : t == EntityType.SHEEP ? Items.MUTTON : t == EntityType.PIG ? Items.PORKCHOP : null; }

    /** Un árbol de verdad: con hojas que nadie puso, arriba del tronco. */
    private static boolean vivo(Portador j, BlockPos b) {
        BlockPos.MutableBlockPos m = b.mutable();
        for (int i = 0; i < 24 && j.mundo().getBlockState(m).is(BlockTags.LOGS); i++) m.move(Direction.UP);
        for (BlockPos p : new BlockPos[] {m, m.below().north(), m.below().south(), m.below().east(), m.below().west()}) {
            BlockState s = j.mundo().getBlockState(p);
            if (s.getBlock() instanceof LeavesBlock && !s.getValue(LeavesBlock.PERSISTENT)) return true;
        }
        return false;
    }

    private static boolean cabe(Portador j) {
        if (x(j).debe.size() < CUPO[j.vivo.rango()]) return true;
        return no(j, "falta.cupo");
    }

    private static void engancha(Portador j, Vec3 donde, Cosa c) {
        Suyo x = x(j);
        x.desde = j.p.position().distanceTo(donde);
        x.tira = 1;
        x.suelta = j.ahora() + 200;
        j.gesto(G_ENGANCHA, donde);
        j.suena(SoundEvents.CHAIN_PLACE, 1, 1);
        j.suena(c.suena, .8F, 1);
        j.di(T + "tira.1");
        j.cada("tira", 4, () -> tira(j));
    }

    /** Mientras retrocede: cada dos pasos adelanta más, hasta tres. */
    private static boolean tira(Portador j) {
        Suyo x = x(j);
        if (x.gancho == null && x.bestia == null) return false;
        Vec3 donde = x.gancho != null ? Vec3.atCenterOf(x.gancho) : x.bestia.position();
        double lejos = j.p.position().distanceTo(donde);
        if (j.ahora() > x.suelta || lejos > 12 || x.bestia != null && !x.bestia.isAlive()) {
            x.gancho = null;
            x.bestia = null;
            j.suena(SoundEvents.CHAIN_FALL, 1, .8F);
            j.di(T + "solto");
            return false;
        }
        int n = (int) Math.max(1, Math.min(3, 1 + (lejos - x.desde) / 1.5));
        if (n > x.tira) {
            j.suena(SoundEvents.CHAIN_STEP, 1, .8F + .2F * n);
            j.gesto(G_ENGANCHA, donde);
            j.di(T + "tira." + n);
            x.tira = n;
        }
        return true;
    }

    /** Suelta el tirón: se lleva lo adelantado y queda el eslabón. */
    private static boolean toma(Portador j) {
        Suyo x = x(j);
        BlockPos b = x.gancho;
        Animal a = x.bestia;
        int n = x.tira;
        x.gancho = null;
        x.bestia = null;
        if (a != null) {
            if (!a.isAlive() || a.getAge() != 0) return no(j, "solto");
            a.setAge(6000);
            da(j, new ItemStack(carne(a.getType()), n));
            anota(j, Cosa.ANIMAL, n, a.blockPosition(), EntityType.getKey(a.getType()).toString());
            listo(j, Cosa.ANIMAL, a.position());
            return true;
        }
        BlockState s = j.mundo().getBlockState(b);
        Cosa c = cosa(s);
        if (c == null) return no(j, "solto");
        switch (c) {
            case CAMPO -> {
                int van = 0;
                for (BlockPos p : BlockPos.withinManhattan(b, 1, 0, 1)) {
                    BlockState t = j.mundo().getBlockState(p);
                    if (van >= n || t.getBlock() != s.getBlock() || !j.mundo().mayInteract(j.p, p)) continue;
                    CropBlock k = (CropBlock) t.getBlock();
                    if (k.getAge(t) < 2 || k.isMaxAge(t)) continue;
                    for (ItemStack i : Block.getDrops(k.getStateForAge(k.getMaxAge()), j.mundo(), p, null, j.p, ItemStack.EMPTY)) da(j, i);
                    j.mundo().setBlock(p, k.getStateForAge(0), 3);
                    van++;
                }
                if (van == 0) return no(j, "solto");
                n = van;                                        // debe lo que se llevó, no lo que tiró
            }
            case ARBOL -> da(j, new ItemStack(s.getBlock(), 2 * n));
            case CAMA -> {
                j.p.heal(4 * n);
                j.p.resetStat(Stats.CUSTOM.get(Stats.TIME_SINCE_REST));
                j.p.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
                j.p.removeEffect(MobEffects.WEAKNESS);
            }
            case FOGATA -> {
                x.fuego = 2 + 2 * n;
                efecto(j.p, MobEffects.FIRE_RESISTANCE, 200 * n, 0);
            }
            default -> { }
        }
        anota(j, c, n, b, "");
        listo(j, c, Vec3.atCenterOf(b));
        return true;
    }

    private static void listo(Portador j, Cosa c, Vec3 donde) {
        j.gesto(G_ENGANCHA, donde);
        j.suena(c.suena, 1, 1);
        j.suena(SoundEvents.CHAIN_BREAK, .8F, 1.2F);
        Debe d = x(j).debe.get(x(j).debe.size() - 1);
        j.di(T + "debes." + c.name().toLowerCase(java.util.Locale.ROOT), precio(d), pago(d));
    }

    private static void da(Portador j, ItemStack s) { if (!s.isEmpty()) j.p.getInventory().placeItemBackInInventory(s); }

    // ---------------------------------------------------------------- pagar

    private static int precio(Debe d) {
        return switch (d.que) {
            case CAMPO -> 2 * d.tamano;
            case ANIMAL -> 1 + 2 * d.tamano;
            default -> d.tamano;
        };
    }

    private static Component pago(Debe d) {
        return switch (d.que) {
            case CAMPO -> Items.BONE_MEAL.getDescription();
            case ARBOL -> Component.translatable(T + "pago.retono");
            case ANIMAL -> (d.cual.equals("minecraft:pig") ? Items.CARROT : Items.WHEAT).getDescription();
            case FOGATA -> Component.translatable(T + "pago.carbon");
            default -> Component.translatable(T + "pago.dormir");
        };
    }

    private static Predicate<ItemStack> sirve(Debe d) {
        return switch (d.que) {
            case CAMPO -> s -> s.is(Items.BONE_MEAL);
            case ARBOL -> s -> s.is(ItemTags.SAPLINGS);
            case ANIMAL -> d.cual.equals("minecraft:pig") ? s -> s.is(Items.CARROT) : s -> s.is(Items.WHEAT);
            case FOGATA -> s -> s.is(ItemTags.COALS);
            default -> s -> false;
        };
    }

    private static int hay(Inventory i, Predicate<ItemStack> que) {
        int n = 0;
        for (int k = 0; k < i.getContainerSize(); k++) if (que.test(i.getItem(k))) n += i.getItem(k).getCount();
        return n;
    }

    /** Se paga con L2 en el mismo lugar y sale de la mochila: no hace falta tenerlo en la mano. */
    private static boolean paga(Portador j, Debe d, Vec3 donde) {
        if (d.que == Cosa.CAMA && cosa(j.mundo().getBlockState(d.donde)) == Cosa.CAMA) return no(j, "falta.dormir");
        boolean rota = d.que != Cosa.ANIMAL && cosa(j.mundo().getBlockState(d.donde)) != d.que;
        Predicate<ItemStack> que = rota ? s -> s.isEdible() && s.getItem() != Items.ROTTEN_FLESH && !s.hasCustomHoverName() : sirve(d);
        int n = precio(d);
        Inventory i = j.p.getInventory();
        if (!j.p.getAbilities().instabuild) {
            int tiene = hay(i, que);
            if (tiene < n) {
                return no(j, "falta.pago", n - tiene, rota ? Component.translatable(T + "pago.comida") : pago(d));
            }
            // Si llega con de sobra y temprano, a veces le quedan debiendo a él. Desde Corona, más seguido.
            boolean sobra = !rota && tiene >= 2 * n && d.vence - j.ahora() > j.n("plazo", 24000) / 2;
            ItemStack uno = ItemStack.EMPTY;
            for (int k = 0, falta = n; k < i.getContainerSize() && falta > 0; k++) {
                ItemStack s = i.getItem(k);
                if (!que.test(s)) continue;
                int q = Math.min(falta, s.getCount());
                if (uno.isEmpty()) uno = s.copyWithCount(1);
                i.removeItem(k, q);
                falta -= q;
            }
            if (sobra && x(j).leDeben.isEmpty() && j.p.getRandom().nextInt(100) < (j.vivo.rango() >= 3 ? 30 : 8)) {
                // Vuelve justo lo que puso: ni más ni otra cosa.
                x(j).leDeben = uno.copyWithCount(n);
                j.di(T + "te_deben");
                j.suena(SoundEvents.AMETHYST_BLOCK_RESONATE, 1, 1.4F);
            }
        }
        cierra(j, d, donde);
        return true;
    }

    private static void cierra(Portador j, Debe d, Vec3 donde) {
        Suyo x = x(j);
        boolean enOrden = x.debe.indexOf(d) == 0;
        if (!enOrden) x.desorden = Math.min(60, x.desorden + 20);
        salda(j, d, donde);
        if (x.leDeben.isEmpty()) j.di(enOrden ? T + "saldada" : T + "desorden", Component.translatable(d.que.clave()));
        j.avisa(Hecho.HACE, enOrden ? 2 : 1, "salda");
        cuenta(j);
        guarda(j);
    }

    private static void salda(Portador j, Debe d, Vec3 donde) {
        Suyo x = x(j);
        x.debe.remove(d);
        // La cuarta no se pierde: la más vieja sale como objeto, y se puede regalar.
        if (x.prendas.size() >= 3) da(j, prenda(x.prendas.remove(0)));
        x.prendas.add(d.que);
        j.gesto(G_SALDA, donde);
        j.suena(SoundEvents.CHAIN_BREAK, 1, 1.5F);
        j.suena(SoundEvents.NOTE_BLOCK_BELL.value(), .5F, 1.2F);
    }

    /** El objeto lo registra Objetos. Si no está puesto, la más vieja se olvida, como antes. */
    private static ItemStack prenda(Cosa c) {
        Item i = net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("codecinis", "prenda_saldada"));
        if (i == null || i == Items.AIR) return ItemStack.EMPTY;
        ItemStack s = new ItemStack(i);
        if (c == Cosa.FOGATA) s.getOrCreateTag().putInt(ASPECTO, 1);
        return s;
    }

    /** L2 a la nada: la próxima que debe, qué pide y hacia dónde queda. De a una, dando la vuelta. */
    @Override
    public boolean alAire(Portador j) {
        Suyo x = x(j);
        if (x.gancho != null || x.bestia != null) return toma(j);
        if (x.debe.isEmpty()) {
            j.di(T + "nada");
            j.suena(SoundEvents.CHAIN_STEP, .5F, 1.4F);
            return true;
        }
        Debe d = x.debe.get(x.mira++ % x.debe.size());
        j.gesto(G_APUNTA);
        j.suena(d.que.suena, .7F, 1);
        int min = (int) Math.max(1, (d.vence - j.ahora()) / 1200);
        Component que = Component.translatable(d.que.clave());
        if (d.que == Cosa.AGUANTE) j.di(T + "lista.aguante", min);
        else if (!d.mundo.equals(j.mundo().dimension().location().toString())) j.di(T + "lista.lejos", que, precio(d), pago(d), min);
        else {
            Vec3 v = Vec3.atCenterOf(d.donde).subtract(j.p.position());
            Direction r = Direction.getNearest(v.x, 0, v.z);
            j.di(T + "lista", que, precio(d), pago(d), (int) v.horizontalDistance(), Component.translatable(T + "hacia." + r.getName()), min);
        }
        return true;
    }

    // ---------------------------------------------------------------- lo que pasa

    @Override
    public void segundo(Portador j) {
        Suyo x = x(j);
        long t = j.ahora();
        if (x.desorden > 0 && t % 3 == 0) x.desorden--;
        for (int i = 0; i < x.debe.size(); i++) {
            Debe d = x.debe.get(i);
            // Nunca cobra en plena pelea, y de a una.
            if (t >= d.vence && t - x.pelea > 160 && j.lista(E_COBRA, 200)) {
                cobra(j, d);
                break;
            }
        }
        // Un campo prendado no crece hasta que se paga: si creciera, daría dos veces. Se mira uno por segundo.
        if (!x.debe.isEmpty()) {
            Debe d = x.debe.get((int) (t / 20 % x.debe.size()));
            if (d.que == Cosa.CAMPO && d.mundo.equals(j.mundo().dimension().location().toString()) && j.mundo().isLoaded(d.donde)) {
                BlockState s = j.mundo().getBlockState(d.donde);
                if (s.getBlock() instanceof CropBlock k && k.getAge(s) > 0) j.mundo().setBlock(d.donde, k.getStateForAge(0), 2);
            }
        }
        pesa(j);
    }

    /** Venció: la cadena cobra comida o sueño, nunca un objeto. */
    private static void cobra(Portador j, Debe d) {
        Suyo x = x(j);
        x.debe.remove(d);
        if (x.impaga == null) x.impaga = d.que;
        x.desorden = Math.min(60, x.desorden + 25);
        if (d.que == Cosa.CAMA) {
            efecto(j.p, MobEffects.MOVEMENT_SLOWDOWN, 200 * d.tamano, 0);
            efecto(j.p, MobEffects.DIG_SLOWDOWN, 200 * d.tamano, 0);
        } else {
            FoodData f = j.p.getFoodData();
            f.setFoodLevel(Math.max(Math.min(4, f.getFoodLevel()), f.getFoodLevel() - 1 - 2 * d.tamano));
        }
        j.gesto(G_COBRA);
        j.suena(SoundEvents.CHAIN_PLACE, 1, .5F);
        j.di(T + (d.que == Cosa.CAMA ? "cobro.sueno" : "cobro.comida"), Component.translatable(d.que.clave()));
        cuenta(j);
        guarda(j);
    }

    @Override
    public void hecho(Portador j, Hecho h, int cuanto, @Nullable Object con) {
        Suyo x = x(j);
        switch (h) {
            case GOLPEA -> x.pelea = j.ahora();
            case RECIBE -> {
                x.pelea = j.ahora();
                // Ceniza Eterna: pide un momento de pie. Llega antes de que el golpe reste la vida.
                if (j.vivo.rango() >= 4 && cuanto + 1 >= j.p.getHealth() && cuanto < j.p.getMaxHealth() && x.prestado == 0 && j.lista(E_DE_PIE, 12000)) {
                    j.p.setHealth(Math.min(j.p.getMaxHealth(), cuanto + 1.5F));
                    x.prestado = j.ahora() + 120;
                    j.gesto(G_COBRA);
                    j.suena(SoundEvents.TOTEM_USE, .4F, .6F);
                    j.di(T + "de_pie");
                    j.despues(120, () -> {
                        if (x.prestado == 0) return;
                        x.prestado = 0;
                        j.p.hurt(j.p.damageSources().genericKill(), Float.MAX_VALUE);
                    });
                }
            }
            case VENCE -> {
                if (x.prestado == 0) return;
                x.prestado = 0;
                j.p.heal(6);
                j.di(T + "quedas");
            }
            case DUERME -> {
                for (Debe d : List.copyOf(x.debe)) if (d.que == Cosa.CAMA || d.que == Cosa.AGUANTE) cierra(j, d, j.p.position());
            }
            case AMANECE -> {
                if (x.leDeben.isEmpty()) return;
                da(j, x.leDeben);
                x.leDeben = ItemStack.EMPTY;
                j.gesto(G_SALDA);
                j.suena(SoundEvents.NOTE_BLOCK_BELL.value(), 1, 1.5F);
                j.di(T + "te_pagan");
                guarda(j);
            }
            default -> { }
        }
    }

    /** La cadena apunta sola hacia donde hay que pagar. */
    @Override
    public boolean decide(Portador j) {
        Suyo x = x(j);
        if (x.debe.isEmpty()) return false;
        j.gesto(j.vivo.animo() == MORDIDA ? G_COBRA : G_APUNTA);
        j.suena(x.debe.get(0).que.suena, .5F, .7F);
        return true;
    }

    // ---------------------------------------------------------------- conjuros

    @Override
    protected Conjuro[] conjuros() {
        return new Conjuro[] {
            new Conjuro("adelanto", 200, (j, fuerza) -> {
                if (j.enemigoEnMira(16) == null) return no(j, "falta.enemigo");
                x(j).doble = fuerza == 0 ? .5F : fuerza == 1 ? 1 : 1.5F;
                j.gesto(G_COBRA);
                j.suena(SoundEvents.CHAIN_PLACE, 1, .6F);
                j.di(T + "adelanto");
                return true;
            }, j -> j.enemigoEnMira(16) != null),
            new Conjuro("empeno", 600, CaballeroDeLaDeuda::empena, null)
        };
    }

    /** Lo empeñado no sale de la mochila: queda descansando, sin poder usarse, mientras él lleva su dureza. */
    private static boolean empena(Portador j, int fuerza) {
        ItemStack mejor = prenda(j);
        if (mejor.isEmpty()) return no(j, "falta.prenda");
        float dura = dureza(mejor);
        int ticks = (int) (100 + 80 * dura) * (fuerza + 1) / 2;
        efecto(j.p, MobEffects.DAMAGE_RESISTANCE, ticks, dura >= 3 ? 1 : 0);
        j.p.getCooldowns().addCooldown(mejor.getItem(), ticks * 2);
        j.gesto(G_SALDA);
        j.suena(SoundEvents.ARMOR_EQUIP_NETHERITE, 1, .8F);
        j.di(T + "empeno", mejor.getHoverName(), ticks / 20);
        return true;
    }

    /** Lo más duro de su barra o de la otra mano, que no esté ya empeñado. */
    private static ItemStack prenda(Portador j) {
        ItemStack mejor = ItemStack.EMPTY;
        float dura = 0;
        for (int k = 0; k <= 9; k++) {
            ItemStack s = k == 9 ? j.p.getOffhandItem() : j.p.getInventory().getItem(k);
            float d = s.isEmpty() || j.p.getCooldowns().isOnCooldown(s.getItem()) ? 0 : dureza(s);
            if (d > dura) { dura = d; mejor = s; }
        }
        return mejor;
    }

    /** De 0 a 4, como los metales de las herramientas. */
    private static float dureza(ItemStack s) {
        if (s.getItem() instanceof TieredItem t) return Math.min(4, Math.max(.5F, t.getTier().getLevel()));
        if (s.getItem() instanceof ArmorItem a) return Math.min(4, a.getMaterial().getToughness() + a.getDefense() / 2F);
        if (s.getItem() instanceof BlockItem b) {
            float d = b.getBlock().defaultDestroyTime();
            return d < 1.5F ? 0 : Math.min(4, d / 2);
        }
        return 0;
    }
}
