package com.codecinis.viva.clases;

import com.codecinis.core.viva.Hecho;
import com.codecinis.core.viva.Receta;
import com.codecinis.core.viva.Reglas;
import com.codecinis.viva.Boton;
import com.codecinis.viva.ClaseViva;
import com.codecinis.viva.Conjuro;
import com.codecinis.viva.Estado;
import com.codecinis.viva.Portador;
import com.codecinis.viva.clases.nigromante_de_escoria.PuenteDeHueso;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.jetbrains.annotations.Nullable;

/**
 * Lo roto se acuerda de para qué servía. Lleva amarrado un apaño de una o dos costumbres, que mete su golpe entre los suyos. Los
 * restos no son criaturas ni objetos sueltos: se dibujan sobre él.
 */
public final class NigromanteDeEscoria extends ClaseViva {
    public static final boolean ENCENDIDA = true;
    private static final DeferredRegister<Block> BLOQUES = DeferredRegister.create(ForgeRegistries.BLOCKS, "codecinis");
    private static final RegistryObject<Block> PUENTE = BLOQUES.register("puente_de_hueso", PuenteDeHueso::new);

    private static final int CONTENTOS = 0, OCUPADOS = 1, TERCOS = 2, OCIOSOS = 3;
    private static final int E_URNA = 0, E_JUNTAN = 1, E_TAPA = 2, E_RESTOS = 3, E_LUGAR = 4;
    /** Tipo de lugar que recuerda: donde cayeron tres seguidos. */
    private static final int PELEA = 1;
    private static final int G_EXPRIME = 1, G_SALE = 2, G_URNA = 3, G_REJA = 4, G_ASTILLA = 5, G_APANO = 6;
    /** Se guarda: 0, el apaño (costumbre, costumbre, cuál trabaja, usos); 1, la urna; 2, cuánto ha usado cada una de las dos que más; 3, la que más. */
    private static final int APANO = 0, URNA = 1, CUENTA = 2, MEJOR = 3;
    private static final String T = "codecinis.viva.nigromante_de_escoria.";
    private static final int LLENA = 12;

    /** Para qué servía. El número más uno es lo que mira el dibujo. */
    private enum Costumbre {
        CAVAR(SoundEvents.SHOVEL_FLATTEN), CORTAR(SoundEvents.PLAYER_ATTACK_SWEEP), TAPAR(SoundEvents.SHIELD_BLOCK), TIRAR(SoundEvents.CROSSBOW_SHOOT),
        ALUMBRAR(SoundEvents.FLINTANDSTEEL_USE), ARAR(SoundEvents.HOE_TILL), JUNTAR(SoundEvents.BUCKET_FILL);
        final SoundEvent suena;
        final TagKey<Item> cosas = TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("codecinis", "costumbre/" + name().toLowerCase(Locale.ROOT)));
        Costumbre(SoundEvent s) { suena = s; }
        Component dice() { return Component.translatable(T + "costumbre." + name().toLowerCase(Locale.ROOT)); }
        @Nullable static Costumbre de(int masUno) { return masUno < 1 || masUno > values().length ? null : values()[masUno - 1]; }
        @Nullable static Costumbre de(ItemStack s) {
            for (Costumbre c : values()) if (s.is(c.cosas)) return c;
            return null;
        }
    }

    private static final class Suyo {
        int seguidos, elegido, exprime = -1;
        long ultimo, volteo;
        boolean aprieta;
        /** Caídos hace poco y cerca uno del otro: con tres, ahí hubo una pelea. */
        int caidos, turnos;
        long cayo;
        @Nullable Vec3 donde;
    }

    public NigromanteDeEscoria() { super(20, "nigromante_de_escoria"); }

    @Override public boolean encendida() { return ENCENDIDA; }
    @Override public void registra(IEventBus modBus) { if (modBus != null) BLOQUES.register(modBus); }

    @Override
    protected Reglas comoEs() {
        // Piden que les dé un uso: cada golpe los calma.
        return new Reglas().pide(5)
                .si(Hecho.GOLPEA, -6, OCUPADOS, 5).si(Hecho.ROMPE, -1, CONTENTOS, 0)
                .crece(1, Hecho.VENCE, 8).crece(1, Hecho.HACE, 1)
                .crece(2, Hecho.VENCE, 40).crece(2, Hecho.HACE, 5)
                .crece(3, Hecho.VENCE, 110).crece(3, Hecho.PROPIO_B, 15)
                .crece(4, Hecho.VENCE, 260).crece(4, Hecho.HACE, 20)
                .oye(Hecho.RECIBE, Hecho.QUIEBRA);
    }

    @Override public Set<Estado> completaMejor() { return EnumSet.of(Estado.DISTRAIDO, Estado.SUJETO); }
    @Override public int modos() { return 2; }
    @Override public boolean taller(BlockState s) { return s.canOcclude(); }

    @Override
    public boolean puede(Portador j, Boton b, Boton.Mira m) {
        return switch (b) {
            case ESPECIAL -> gastado(j) >= 0 || urna(j) >= 3;
            case CAMBIA -> gastado(j) >= 0;
            case ORDENA -> costumbre(j, 1) != null;
            case OFICIO -> true;
            case L2 -> switch (m) {
                case ENEMIGO -> urna(j) >= 2 && j.falta(E_URNA) == 0;
                case AIRE -> urna(j) < LLENA && resto(j) >= 0;
                default -> false;
            };
            default -> super.puede(j, b, m);
        };
    }

    private static Suyo x(Portador j) { return (Suyo) j.suyo; }

    /** La base dice lo general; un tick después, esto dice justo qué falta. */
    private static boolean no(Portador j, String clave, Object... con) {
        j.despues(1, () -> j.di(T + clave, con));
        return false;
    }

    private static void efecto(LivingEntity q, MobEffect e, int ticks, int nivel) { q.addEffect(new MobEffectInstance(e, ticks, nivel, false, false, true)); }

    @Override public void entra(Portador j) { j.suyo = new Suyo(); muestra(j); }

    // ---------------------------------------------------------------- el apaño y la urna

    @Nullable private static Costumbre costumbre(Portador j, int cual) { return Costumbre.de(j.vivo.propio(APANO) >> 4 * cual & 15); }
    private static int activa(Portador j) { return j.vivo.propio(APANO) >> 8 & 1; }
    private static int usos(Portador j) { return j.vivo.propio(APANO) >> 16; }
    private static int urna(Portador j) { return j.vivo.propio(URNA); }

    private static void apano(Portador j, int a, int b, int activa, int usos) {
        j.vivo.propio(APANO, usos <= 0 ? 0 : a | b << 4 | activa << 8 | usos << 16);
        muestra(j);
    }

    /** El dibujo muestra la costumbre que trabaja ahora. */
    private static void muestra(Portador j) { j.vivo.modo(usos(j) <= 0 ? 0 : j.vivo.propio(APANO) >> 4 * activa(j) & 15); }

    /** Los pares que se gustan inventan una tercera costumbre. */
    private static boolean seGustan(@Nullable Costumbre a, @Nullable Costumbre b) {
        if (a == null || b == null) return false;
        int par = 1 << a.ordinal() | 1 << b.ordinal();
        return par == p(Costumbre.CAVAR, Costumbre.TAPAR) || par == p(Costumbre.CORTAR, Costumbre.TIRAR) || par == p(Costumbre.ARAR, Costumbre.ALUMBRAR) || par == p(Costumbre.JUNTAR, Costumbre.TAPAR);
    }
    private static int p(Costumbre a, Costumbre b) { return 1 << a.ordinal() | 1 << b.ordinal(); }

    // ---------------------------------------------------------------- pelear

    /** Golpes seguidos: al tercero, el apaño mete el suyo. Si están ociosos, cuando se les antoja. */
    @Override
    public boolean golpe(Portador j) {
        LivingEntity q = j.enemigoEnMira(3.3);
        if (q == null || !j.hiere(q, j.n("golpe", 6))) return false;
        Suyo x = x(j);
        x.seguidos = j.ahora() - x.ultimo < 45 ? x.seguidos + 1 : 1;
        x.ultimo = j.ahora();
        boolean ya = j.vivo.animo() == OCIOSOS ? j.p.getRandom().nextInt(4) == 0 : x.seguidos % 3 == 0;
        if (ya && usos(j) > 0) j.despues(4, () -> trabaja(j, q));
        return true;
    }

    private static void trabaja(Portador j, LivingEntity q) {
        Costumbre a = costumbre(j, activa(j)), otra = costumbre(j, 1 - activa(j));
        if (a == null || !q.isAlive()) return;
        // Tercos: lo hacen, pero a su manera.
        if (j.vivo.animo() == TERCOS && otra != null) a = otra;
        float f = 1 + (j.vivo.propio(MEJOR) == a.ordinal() + 1 ? .25F : 0);
        hace(j, q, a, f * j.n("apano", 4));
        j.gesto(G_APANO);
        if (seGustan(a, otra) && x(j).seguidos % 6 == 0) tercera(j, q);
        cuenta(j, a);
        int u = usos(j) - 1;
        apano(j, j.vivo.propio(APANO) & 15, j.vivo.propio(APANO) >> 4 & 15, activa(j), u);
        if (u <= 0) {
            j.suena(SoundEvents.ITEM_BREAK, 1, .7F);
            j.di(T + "desarmo");
        }
    }

    /** Recuerda la que más le duró: sale mejor que todas. */
    private static void cuenta(Portador j, Costumbre a) {
        int v = j.vivo.propio(CUENTA), quien = v & 15, n = v >> 4;
        if (quien == a.ordinal() + 1) n++;
        else if (--n < 0) { quien = a.ordinal() + 1; n = 1; }
        j.vivo.propio(CUENTA, quien | n << 4);
        if (n >= 15 && j.vivo.propio(MEJOR) != quien) j.vivo.propio(MEJOR, quien);
    }

    private static void hace(Portador j, LivingEntity q, Costumbre c, float dano) {
        q.invulnerableTime = 0;
        j.suena(c.suena, 1, .8F);
        j.gesto(G_SALE, q.position().add(0, q.getBbHeight() * .5, 0));
        switch (c) {
            case CAVAR -> { j.hiere(q, dano * (1 + q.getArmorValue() * .05F)); efecto(q, MobEffects.MOVEMENT_SLOWDOWN, 40, 1); }
            case CORTAR -> {
                j.hiere(q, dano);
                int n = 0;
                for (LivingEntity o : j.enemigosCerca(q.position(), 2.5)) if (o != q && n++ < 3) j.hiere(o, dano * .7F);
            }
            case TAPAR -> {
                j.hiere(q, dano * .5F);
                if (j.lista(E_TAPA, 100)) efecto(j.p, MobEffects.ABSORPTION, 100, 0);
                empuja(j, q, .7);
            }
            case TIRAR -> {
                LivingEntity lejos = q;
                for (LivingEntity o : j.enemigosCerca(j.p.position(), 8)) if (o.distanceToSqr(j.p) > lejos.distanceToSqr(j.p) && j.p.hasLineOfSight(o)) lejos = o;
                j.hiere(lejos, dano * 1.2F);
                if (lejos != q) j.gesto(G_SALE, lejos.position().add(0, lejos.getBbHeight() * .5, 0));
            }
            case ALUMBRAR -> { j.hiere(q, dano * .5F); q.setSecondsOnFire(4); efecto(q, MobEffects.GLOWING, 80, 0); }
            case ARAR -> { j.hiere(q, dano * .8F); q.push(0, .42, 0); q.hurtMarked = true; efecto(q, MobEffects.MOVEMENT_SLOWDOWN, 50, 2); }
            case JUNTAR -> {
                j.hiere(q, dano * .6F);
                for (LivingEntity o : j.enemigosCerca(q.position(), 5)) if (o != q) {
                    Vec3 v = q.position().subtract(o.position()).multiply(.25, 0, .25);
                    o.push(v.x, .15, v.z);
                    o.hurtMarked = true;
                }
            }
        }
    }

    private static void empuja(Portador j, LivingEntity q, double f) {
        Vec3 v = q.position().subtract(j.p.position()).multiply(1, 0, 1).normalize().scale(f);
        q.push(v.x, .2, v.z);
        q.hurtMarked = true;
    }

    /** La tercera costumbre: se le cierra encima. */
    private static void tercera(Portador j, LivingEntity q) {
        efecto(q, MobEffects.BLINDNESS, 80, 0);
        efecto(q, MobEffects.MOVEMENT_SLOWDOWN, 60, 5);
        j.hiere(q, 2);
        j.gesto(G_REJA, q.position());
        j.suena(SoundEvents.IRON_TRAPDOOR_CLOSE, 1, .7F);
        j.di(T + "tercera");
    }

    // ---- exprimir algo gastado

    /** Bajo un cuarto de su uso, sin encantamientos y sin nombre: nunca toma algo querido. */
    private static boolean sirve(ItemStack s) {
        return s.isDamageableItem() && !s.isEnchanted() && !s.hasCustomHoverName() && s.getMaxDamage() - s.getDamageValue() < s.getMaxDamage() / 4F && Costumbre.de(s) != null;
    }

    /** El lugar de la mochila del que toca exprimir, o −1. */
    private static int gastado(Portador j) {
        Inventory i = j.p.getInventory();
        int van = 0, primero = -1;
        for (int k = 0; k < i.getContainerSize(); k++) {
            if (!sirve(i.getItem(k))) continue;
            if (primero < 0) primero = k;
            if (van++ == x(j).elegido) return k;
        }
        x(j).elegido = 0;
        return primero;
    }

    @Override
    public boolean cambia(Portador j) {
        x(j).elegido++;
        int k = gastado(j);
        if (k < 0) return no(j, "falta.gastado");
        ItemStack s = j.p.getInventory().getItem(k);
        j.di(T + "elegido", s.getHoverName(), Costumbre.de(s).dice());
        return true;
    }

    @Override
    public boolean especial(Portador j) {
        int k = gastado(j);
        x(j).exprime = k;
        if (k < 0 && urna(j) < 3) return no(j, "falta.gastado");
        x(j).aprieta = true;
        j.gesto(G_EXPRIME);
        j.suena(SoundEvents.GRINDSTONE_USE, .7F, .7F);
        if (k >= 0) j.di(T + "exprime", j.p.getInventory().getItem(k).getHoverName());
        else j.di(T + "exprime.urna");
        return true;
    }

    @Override public void sostiene(Portador j, int ticks) { if (!x(j).aprieta) return; j.gesto(G_EXPRIME); if (ticks % 10 < 5) j.suena(SoundEvents.BONE_BLOCK_STEP, .7F, Math.min(1.8F, .6F + ticks * .02F)); }

    /** Al soltar sale su última fuerza. Agachado, se arrepiente y no gasta nada. */
    @Override
    public void suelta(Portador j, int ticks) {
        Suyo x = x(j);
        // Si el especial no salió, la base igual avisa al seguir y al soltar: sin esto, se saltaba el descanso.
        if (!x.aprieta) return;
        x.aprieta = false;
        int k = x.exprime;
        x.exprime = -1;
        if (j.p.isShiftKeyDown()) { j.di(T + "guarda"); return; }
        Costumbre c;
        float f;
        if (k >= 0) {
            ItemStack s = j.p.getInventory().getItem(k);
            if (!sirve(s)) { j.di(T + "falta.gastado"); return; }
            c = Costumbre.de(s);
            // Una de buen material todavía tiene más adentro.
            f = 1.4F + Math.min(1, s.getMaxDamage() / 1500F);
            j.p.getInventory().removeItem(k, 1);
            j.suena(SoundEvents.ITEM_BREAK, 1, .6F);
            suma(j, 2);
        } else {
            c = Costumbre.CAVAR;
            f = 1;
            suma(j, -3);
        }
        float dano = j.n("especial", 9) * f;
        LivingEntity q = j.enemigoEnMira(c == Costumbre.TIRAR ? 16 : 7);
        Vec3 v = j.p.getViewVector(1).multiply(1, 0, 1).normalize();
        j.gesto(G_SALE, j.p.position().add(v.scale(2.5)).add(0, 1, 0));
        if (c == Costumbre.CORTAR) {
            // La espada corta en línea.
            int n = 0;
            for (LivingEntity o : j.enemigosCerca(j.p.position().add(v.scale(3.5)), 4)) {
                Vec3 d = o.position().subtract(j.p.position()).multiply(1, 0, 1);
                if (d.dot(v) > 0 && d.subtract(v.scale(d.dot(v))).length() < 1.6 && n++ < 5) { o.invulnerableTime = 0; j.hiere(o, dano); j.gesto(G_SALE, o.position().add(0, 1, 0)); }
            }
            j.suena(c.suena, 1, .6F);
        } else if (c == Costumbre.TAPAR) {
            for (LivingEntity o : j.enemigosCerca(j.p.position(), 4)) { o.invulnerableTime = 0; j.hiere(o, dano * .4F); empuja(j, o, 1.3); }
            efecto(j.p, MobEffects.ABSORPTION, 200, 1);
            j.gesto(G_REJA, j.p.position().add(v));
            j.suena(c.suena, 1, .6F);
        } else if (q != null) hace(j, q, c, dano);
        else j.suena(c.suena, 1, .6F);
        if (q != null && !q.isAlive() && k >= 0) j.avisa(Hecho.PROPIO_B, 1, q);
    }

    // ---- la urna

    private static void suma(Portador j, int n) { j.vivo.propio(URNA, Math.max(0, Math.min(LLENA, urna(j) + n))); }

    private static final Item[] RESTOS = {Items.ROTTEN_FLESH, Items.BONE, Items.STRING, Items.POISONOUS_POTATO, Items.COBBLESTONE, Items.DEAD_BUSH, Items.FLINT};

    private static int resto(Portador j) {
        Inventory i = j.p.getInventory();
        for (Item r : RESTOS) for (int k = 0; k < i.getContainerSize(); k++) if (i.getItem(k).is(r)) return k;
        return -1;
    }

    /** L2 a la nada: echa un resto a la urna. */
    @Override
    public boolean alAire(Portador j) {
        if (urna(j) >= LLENA) return no(j, "falta.llena");
        int k = resto(j);
        if (k < 0) return no(j, "falta.resto");
        Component que = j.p.getInventory().getItem(k).getHoverName();
        if (!j.p.getAbilities().instabuild) j.p.getInventory().removeItem(k, 1);
        suma(j, 1);
        j.gesto(G_URNA);
        j.suena(SoundEvents.DECORATED_POT_PLACE, 1, .7F + .05F * urna(j));
        j.di(T + "urna", que, urna(j), LLENA);
        return true;
    }

    /** Le echa la urna encima: los restos se le pegan. */
    @Override
    public boolean alEnemigo(Portador j, LivingEntity q) {
        if (urna(j) < 2) return no(j, "falta.urna");
        if (q.distanceToSqr(j.p) > 81) return no(j, "falta.cerca");
        if (!j.lista(E_URNA, (int) j.n("urna_cada", 80))) return no(j, "falta.espera");
        int n = Math.min(4, urna(j));
        suma(j, -n);
        j.gesto(G_ASTILLA);
        j.suena(SoundEvents.DECORATED_POT_SHATTER, .8F, .7F);
        j.despues(5, () -> {
            if (!q.isAlive()) return;
            j.hiere(q, j.n("urna", 1.2F) * n);
            efecto(q, MobEffects.MOVEMENT_SLOWDOWN, 30 + 20 * n, 2);
            j.deja(q, Estado.IMPREGNADO, 140);
            j.gesto(G_URNA, q.position());
        });
        return true;
    }

    /** Da vuelta el apaño: la otra costumbre pasa a trabajar. Muy seguido, se ponen tercos. */
    @Override
    public boolean ordena(Portador j) {
        if (usos(j) <= 0) return no(j, "falta.apano");
        if (costumbre(j, 1) == null) return no(j, "falta.segunda");
        Suyo x = x(j);
        if (j.ahora() - x.volteo < 60 && j.vivo.rango() < 3) j.anima(TERCOS, 8);
        x.volteo = j.ahora();
        apano(j, j.vivo.propio(APANO) & 15, j.vivo.propio(APANO) >> 4 & 15, 1 - activa(j), usos(j));
        j.gesto(G_APANO);
        Costumbre c = costumbre(j, activa(j));
        j.suena(c.suena, .7F, 1.2F);
        j.di(T + (j.vivo.animo() == TERCOS ? "tercos" : "trabaja"), c.dice(), usos(j));
        return true;
    }

    @Override public boolean alBloque(Portador j, BlockPos b, BlockState s, Direction cara) { return no(j, "falta.oficio"); }
    @Override public boolean alAliado(Portador j, LivingEntity q) { return no(j, "falta.olor"); }

    // ---------------------------------------------------------------- su oficio: desarmar y amarrar

    /** Lo querido no se desarma: ni encantado ni con nombre. Se dice antes de empezar. */
    @Override
    public boolean empieza(Portador j, Receta r, BlockPos donde) {
        ItemStack s = j.p.getMainHandItem();
        if (!s.isEnchanted() && !s.hasCustomHoverName()) return true;
        j.di(T + "falta.querida");
        return false;
    }

    /** Desarma <b>la que él acostó</b>, no otra que se le parezca. La saca la clase, para no tomar nunca una con encantamientos o con nombre. */
    @Override
    public ItemStack sale(Portador j, Receta r, int calidad, ItemStack que) {
        Costumbre c = Costumbre.valueOf(r.nombre.toUpperCase(Locale.ROOT));
        Inventory i = j.p.getInventory();
        int cual = j.dondeQuedo(0);
        if (cual < 0) {
            i.placeItemBackInInventory(new ItemStack(Items.STRING));
            j.despues(2, () -> j.di(T + "falta.querida"));
            return new ItemStack(Items.BONE);
        }
        if (!j.p.getAbilities().instabuild) i.removeItem(cual, 1);
        int nueva = c.ordinal() + 1, primera = usos(j) > 0 ? j.vivo.propio(APANO) & 15 : 0;
        int dura = (int) (j.n("apano_dura", 20) * (1 + .5F * calidad) * (j.vivo.rango() >= 2 ? 1.5F : 1));
        // El que ya llevaba se queda con ella; si eran dos, sale la segunda.
        if (primera == 0 || primera == nueva) apano(j, nueva, 0, 0, dura);
        else apano(j, primera, nueva, 1, dura);
        boolean gustan = seGustan(costumbre(j, 0), costumbre(j, 1));
        j.despues(2, () -> j.di(T + (gustan ? "apano.gustan" : "apano"), c.dice(), dura));
        return ItemStack.EMPTY;
    }

    // ---------------------------------------------------------------- lo que pasa

    @Override
    public void hecho(Portador j, Hecho h, int cuanto, @Nullable Object con) {
        if (h == Hecho.VENCE) {
            suma(j, 1);
            if (con instanceof LivingEntity q) cayo(j, q.position());
            return;
        }
        if (h == Hecho.QUIEBRA) { if (con instanceof ItemStack s) ultimo(j, s); return; }
        if (h == Hecho.GOLPEA) { if (con instanceof LivingEntity q) despierta(j, q); return; }
        if (h != Hecho.RECIBE || usos(j) <= 0 || j.p.getHealth() - cuanto > 7 || !j.lista(E_JUNTAN, 900)) return;
        // Con poca vida, los restos se juntan delante de él y arman algo.
        Vec3 v = j.p.getViewVector(1).multiply(1, 0, 1).normalize();
        j.gesto(G_REJA, j.p.position().add(v));
        j.suena(SoundEvents.IRON_DOOR_CLOSE, 1, .8F);
        efecto(j.p, MobEffects.ABSORPTION, 160, 1);
        for (LivingEntity o : j.enemigosCerca(j.p.position(), 3)) empuja(j, o, 1);
        j.di(T + "juntan");
    }

    // ---------------------------------------------------------------- Fragua: lo que se le rompe en la mano

    /** No se va: da un último golpe solo, medio segundo después, y sus astillas quedan en la urna. */
    private static void ultimo(Portador j, ItemStack rota) {
        Costumbre c = Costumbre.de(rota);
        if (j.vivo.rango() < 2 || c == null) return;
        float dano = j.n("especial", 9) * (1 + Math.min(1, rota.getMaxDamage() / 1500F));
        Component nombre = rota.getHoverName();
        j.gesto(G_ASTILLA);
        j.despues(8, () -> {
            LivingEntity q = j.enemigoEnMira(7);
            if (q == null) for (LivingEntity o : j.enemigosCerca(j.p.position(), 6)) if (q == null || o.distanceToSqr(j.p) < q.distanceToSqr(j.p)) q = o;
            suma(j, 2);
            j.gesto(G_APANO);
            j.di(T + (q == null ? "ultimo.nadie" : "ultimo"), nombre);
            if (q == null) { j.suena(c.suena, 1, .6F); return; }
            hace(j, q, c, dano);
            if (!q.isAlive()) j.avisa(Hecho.PROPIO_B, 1, q);
        });
    }

    // ---------------------------------------------------------------- Ceniza Eterna: los restos del suelo

    /** Tres que caen seguidos a menos de ocho bloques: el lugar se acuerda. Guarda hasta ocho; se olvida el más viejo. */
    private static void cayo(Portador j, Vec3 v) {
        Suyo x = x(j);
        boolean sigue = x.donde != null && j.ahora() - x.cayo < 600 && x.donde.distanceToSqr(v) < 64;
        x.caidos = sigue ? x.caidos + 1 : 1;
        if (!sigue) x.donde = v;
        x.cayo = j.ahora();
        if (x.caidos != 3) return;
        java.util.List<com.codecinis.core.viva.Lugares.Lugar> l = j.lugares.de(PELEA);
        for (var o : l) if (o.mundo() == j.aqui() && BlockPos.of(o.pos()).distSqr(BlockPos.containing(x.donde)) < 100) return;
        if (l.size() >= 8) {
            var viejo = l.get(0);
            for (var o : l) if (o.hora() < viejo.hora()) viejo = o;
            j.lugares.quita(viejo);
        }
        j.recuerda(BlockPos.containing(x.donde), PELEA, 0);
    }

    /** Hubo una pelea o hay una casa: ahí queda algo que se acuerda. */
    private static boolean seAcuerda(Portador j, BlockPos b) {
        for (var o : j.lugares.de(PELEA)) if (o.mundo() == j.aqui() && BlockPos.of(o.pos()).distSqr(b) < 144) return true;
        return j.mundo().structureManager().getStructureWithPieceAt(b, net.minecraft.tags.StructureTags.VILLAGE).isValid();
    }

    /** Lo que hacían se nota en lo que hay alrededor: un huerto araba, una luz alumbraba, una puerta tapaba. En campo pelado, cortaban. */
    private static Costumbre hacian(Portador j, BlockPos b) {
        int[] n = new int[Costumbre.values().length];
        for (BlockPos p : BlockPos.betweenClosed(b.offset(-3, -1, -3), b.offset(3, 2, 3))) {
            BlockState s = j.mundo().getBlockState(p);
            if (s.isAir()) continue;
            if (s.is(net.minecraft.world.level.block.Blocks.FARMLAND) || s.is(net.minecraft.tags.BlockTags.CROPS)) n[Costumbre.ARAR.ordinal()]++;
            else if (s.is(net.minecraft.tags.BlockTags.DOORS) || s.is(net.minecraft.tags.BlockTags.FENCES) || s.is(net.minecraft.tags.BlockTags.TRAPDOORS)) n[Costumbre.TAPAR.ordinal()]++;
            else if (!s.getFluidState().isEmpty() || s.is(net.minecraft.tags.BlockTags.CAULDRONS)) n[Costumbre.JUNTAR.ordinal()]++;
            else if (s.getLightEmission(j.mundo(), p) > 9) n[Costumbre.ALUMBRAR.ordinal()] += 2;
        }
        int mejor = Costumbre.CORTAR.ordinal();
        for (int i = 0; i < n.length; i++) if (n[i] > n[mejor]) mejor = i;
        return Costumbre.values()[mejor];
    }

    /** Al pelear en un lugar así, los restos del suelo se levantan un momento: cuatro turnos, uno cada segundo y medio. Una vez por minuto. */
    private static void despierta(Portador j, LivingEntity q) {
        if (j.vivo.rango() < 4 || j.falta(E_RESTOS) > 0 || !j.lista(E_LUGAR, 40)) return;
        BlockPos b = q.blockPosition();
        if (!seAcuerda(j, b) || !j.lista(E_RESTOS, (int) j.n("restos_cada", 1200))) return;
        Costumbre c = hacian(j, b);
        Vec3 v = q.position();
        x(j).turnos = 4;
        j.gesto(G_URNA, v);
        j.suena(SoundEvents.BONE_BLOCK_PLACE, 1, .6F);
        j.di(T + "restos", c.dice());
        j.cada("restos", 30, () -> {
            LivingEntity o = null;
            for (LivingEntity k : j.enemigosCerca(v, 7)) if (o == null || k.distanceToSqr(v) < o.distanceToSqr(v)) o = k;
            j.gesto(G_REJA, o == null ? v : o.position());
            if (o != null) hace(j, o, c, j.n("restos", 3));
            return --x(j).turnos > 0;
        });
    }

    @Override
    public boolean decide(Portador j) {
        j.gesto(usos(j) > 0 ? G_APANO : G_URNA);
        // Ociosos, tamborilean contra la urna.
        boolean pide = j.vivo.animo() == OCIOSOS;
        for (int i = 0; i < (pide ? 4 : 1); i++) j.despues(1 + 4 * i, () -> j.suena(SoundEvents.DECORATED_POT_STEP, pide ? .9F : .5F, pide ? 1.3F : .9F));
        if (pide) j.di(T + "ociosos");
        return true;
    }

    // ---------------------------------------------------------------- conjuros

    @Override
    protected Conjuro[] conjuros() {
        return new Conjuro[] {
            new Conjuro("astillas", 100, (j, fuerza) -> {
                if (j.enemigoEnMira(9) == null) return no(j, "falta.enemigo");
                Vec3 v = j.p.getViewVector(1);
                // Los restos de la urna se suman a los del suelo.
                int mas = Math.min(3, urna(j)), n = 0;
                suma(j, -mas);
                j.gesto(G_ASTILLA);
                j.suena(SoundEvents.BONE_BLOCK_BREAK, 1, .6F);
                for (LivingEntity o : j.enemigosCerca(j.p.position().add(v.scale(4.5)), 5)) {
                    if (o.getBoundingBox().getCenter().subtract(j.p.getEyePosition()).normalize().dot(v) < .75 || n++ >= 5) continue;
                    j.hiere(o, j.n("astillas", 3) * (.6F + .4F * fuerza) + mas);
                    j.deja(o, Estado.IMPREGNADO, 100);
                    j.gesto(G_SALE, o.position().add(0, o.getBbHeight() * .5, 0));
                }
                return true;
            }, j -> j.enemigoEnMira(9) != null),
            new Conjuro("puente_de_hueso", 120, NigromanteDeEscoria::tiende, null)
        };
    }

    /** Desde el borde donde está parado, hacia donde mira, hasta ocho bloques o hasta topar. */
    private static boolean tiende(Portador j, int fuerza) {
        Direction d = j.p.getDirection();
        BlockPos b = j.p.blockPosition().below();
        // Hasta tres pasos de suelo firme antes del hueco.
        int salto = 0;
        while (salto < 3 && !hueco(j, b)) { b = b.relative(d); salto++; }
        if (!hueco(j, b)) return no(j, "falta.hueco");
        int n = 0, largo = 4 + 2 * fuerza;
        while (n < largo && hueco(j, b) && j.mundo().mayInteract(j.p, b)) {
            BlockPos aqui = b;
            int turno = Math.min(7, n);
            j.despues(1 + 2 * n, () -> {
                if (!hueco(j, aqui)) return;
                j.mundo().setBlock(aqui, PUENTE.get().defaultBlockState().setValue(PuenteDeHueso.TURNO, turno), 3);
                j.mundo().playSound(null, aqui, SoundEvents.BONE_BLOCK_PLACE, net.minecraft.sounds.SoundSource.BLOCKS, 1, .8F + .08F * turno);
            });
            b = b.relative(d);
            n++;
        }
        j.gesto(G_ASTILLA);
        j.di(T + "puente");
        return n > 0;
    }

    /** Solo donde no hay nada: ni agua, ni pasto, ni nadie adentro. */
    private static boolean hueco(Portador j, BlockPos b) { return j.mundo().getBlockState(b).isAir() && j.mundo().isUnobstructed(PUENTE.get().defaultBlockState(), b, net.minecraft.world.phys.shapes.CollisionContext.empty()); }
}
