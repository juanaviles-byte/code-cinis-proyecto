package com.codecinis.viva.clases;

import com.codecinis.core.viva.Hecho;
import com.codecinis.core.viva.Lugares.Lugar;
import com.codecinis.core.viva.Receta;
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
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.BellBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import org.jetbrains.annotations.Nullable;

/**
 * Le pone hora a los golpes. Mientras corre un plazo, lo que pega no hiere: se anota, y a la hora justa cae todo junto. También
 * escribe tratos con cosas: una puerta que se abre al amanecer, una fogata que se enciende al anochecer.
 */
public final class SegadorDelPacto extends ClaseViva {
    public static final boolean ENCENDIDA = true;
    private static final int SECA = 0, CORRIENDO = 1, IMPACIENTE = 2, BURLONA = 3;
    private static final int E_COBRA = 0, E_APLAZA = 1;
    private static final int G_TAJO = 1, G_FIRMA = 2, G_ANOTA = 3, G_VENCE = 4, G_RELOJ = 5, G_TRATO = 6;
    /** Se guarda: 0, qué especie se le escapó. Los tratos con cosas van en los lugares: tipo 1 a 4, la hora; dato, cuántas veces quedan. */
    private static final int ESCAPO = 0;
    private static final int MARCA = 9, RARO = 128;
    private static final String T = "codecinis.viva.segador_del_pacto.";
    private static final String[] HORAS = {"anochecer", "amanecer", "lejos", "caer"};

    private static final class Plazo {
        LivingEntity q;
        long vence;
        float anotado, premio;
        int largo;
    }

    private static final class Suyo {
        final List<Plazo> plazos = new ArrayList<>(3);
        int en, seguidos, elige;
        boolean firmado, aplaza, elegir;
        /** Lo que había en el bloque firmado. */
        @Nullable BlockState marca;
    }

    public SegadorDelPacto() { super(23, "segador_del_pacto"); }

    @Override public boolean encendida() { return ENCENDIDA; }

    @Override
    protected Reglas comoEs() {
        // Pide que cumpla: la necesidad sube solo cuando una presa se escapa. PROPIO_A: un plazo cumplido.
        return new Reglas()
                .crece(1, Hecho.PROPIO_A, 5)
                .crece(2, Hecho.PROPIO_A, 25).crece(2, Hecho.HACE, 3)
                .crece(3, Hecho.PROPIO_A, 70).crece(3, Hecho.HACE, 8)
                .crece(4, Hecho.PROPIO_A, 180).crece(4, Hecho.HACE, 20)
                .oye(Hecho.ANOCHECE, Hecho.AMANECE, Hecho.MUERE, Hecho.RECIBE);
    }

    @Override public Set<Estado> completaMejor() { return EnumSet.of(Estado.DISTRAIDO, Estado.SENALADO); }
    @Override public int modos() { return HORAS.length; }
    @Override public boolean taller(BlockState s) { return sabe(s); }

    /** Una cosa que puede cumplir: se abre, se enciende o suena. */
    private static boolean sabe(BlockState s) {
        return s.hasProperty(BlockStateProperties.OPEN) && (s.is(BlockTags.DOORS) || s.is(BlockTags.TRAPDOORS) || s.is(BlockTags.FENCE_GATES)) || s.is(BlockTags.CAMPFIRES) || s.is(BlockTags.CANDLES) || s.getBlock() instanceof BellBlock;
    }

    @Override
    public boolean puede(Portador j, Boton b, Boton.Mira m) {
        Suyo x = x(j);
        return switch (b) {
            case ESPECIAL -> x.plazos.size() < cabe(j) && j.enemigoEnMira(12) != null;
            case ORDENA -> j.vivo.rango() >= 2 && j.falta(E_APLAZA) == 0;
            case OFICIO -> tratos(j) < 3;
            case L2 -> switch (m) {
                case ENEMIGO -> { LivingEntity q = j.enemigoEnMira(16); yield q != null && plazo(j, q) != null; }
                case BLOQUE -> j.mira(5) instanceof BlockHitResult h && h.getType() == HitResult.Type.BLOCK && sabe(j.mundo().getBlockState(h.getBlockPos()));
                case ALIADO -> false;
                case AIRE -> true;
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

    @Override public void entra(Portador j) { j.suyo = new Suyo(); }
    @Override public void muda(Portador j) { x(j).plazos.clear(); x(j).aplaza = false; }

    // ---------------------------------------------------------------- los plazos

    private static int cabe(Portador j) { return j.vivo.rango() >= 3 ? 3 : 1; }

    @Nullable
    private static Plazo plazo(Portador j, LivingEntity q) { for (Plazo z : x(j).plazos) if (z.q == q) return z; return null; }

    /** Tajo que escribe. Con un plazo corriendo no hiere: anota. */
    @Override
    public boolean golpe(Portador j) {
        LivingEntity q = j.enemigoEnMira(3.3);
        if (q == null) return false;
        Suyo x = x(j);
        Plazo z = plazo(j, q);
        float dano = j.n("golpe", 6);
        if (z != null) {
            z.anotado = Math.min(j.n("tope", 60), z.anotado + dano);
            j.gesto(G_ANOTA, q.position().add(0, q.getBbHeight() + .3, 0));
            j.suena(SoundEvents.VILLAGER_WORK_CARTOGRAPHER, 1, 1.4F);
            j.di(T + "anotado", Math.round(z.anotado), segundos(j, z));
            return true;
        }
        if (!j.hiere(q, dano)) return false;
        j.gesto(G_TAJO);
        x.seguidos = x.en == q.getId() ? x.seguidos + 1 : 1;
        x.en = q.getId();
        if (x.seguidos == 3 && q.isAlive()) {
            x.firmado = true;
            j.deja(q, Estado.SENALADO, 200);
            j.gesto(G_FIRMA, q.position().add(0, q.getBbHeight() * .6, 0));
            j.suena(SoundEvents.BOOK_PAGE_TURN, 1, .8F);
            j.di(T + "firmado");
        }
        return true;
    }

    private static int segundos(Portador j, Plazo z) { return (int) Math.max(0, Math.ceil((z.vence - j.ahora()) / 20.0)); }

    @Override
    public boolean especial(Portador j) {
        if (x(j).plazos.size() >= cabe(j)) return no(j, "falta.corre");
        if (j.enemigoEnMira(12) == null) return no(j, "falta.enemigo");
        x(j).elige = 0;
        x(j).elegir = true;
        sostiene(j, 9);
        return true;
    }

    /** Cuanto más mantiene, más largo y más fuerte: tres, seis o diez segundos. */
    @Override
    public void sostiene(Portador j, int ticks) {
        if (!x(j).elegir) return;
        int n = ticks < 22 ? 1 : ticks < 40 ? 2 : 3;
        j.gesto(G_RELOJ);
        if (n == x(j).elige) return;
        x(j).elige = n;
        j.suena(SoundEvents.NOTE_BLOCK_HAT.value(), 1, .8F + .25F * n);
        j.di(T + "elige." + n);
    }

    @Override
    public void suelta(Portador j, int ticks) {
        Suyo x = x(j);
        // Si el especial no salió, la base igual avisa al seguir y al soltar: sin esto, se saltaba el descanso.
        if (!x.elegir) return;
        x.elegir = false;
        LivingEntity q = j.enemigoEnMira(14);
        if (q == null || x.elige == 0 || plazo(j, q) != null || x.plazos.size() >= cabe(j)) { j.di(T + "falta.enemigo"); return; }
        Plazo z = new Plazo();
        z.q = q;
        z.largo = x.elige == 1 ? 60 : x.elige == 2 ? 120 : 200;
        z.vence = j.ahora() + z.largo;
        z.premio = x.elige == 1 ? 1.15F : x.elige == 2 ? 1.35F : 1.6F;
        // Firmado a tajos, el trato vale más. Al que se le parece al que escapó, también.
        z.anotado = j.n("especial", 9) * (x.firmado && x.en == q.getId() ? 1 : .5F) * (j.vivo.propio(ESCAPO) == especie(q) ? 1.2F : 1);
        // Desde Corona, vencen todos juntos: el nuevo se arrima al que ya corre, si alcanza.
        if (!x.plazos.isEmpty()) z.vence = Math.max(z.vence, x.plazos.get(0).vence);
        for (Plazo o : x.plazos) o.vence = z.vence;
        x.plazos.add(z);
        x.firmado = false;
        x.seguidos = 0;
        j.deja(q, Estado.SENALADO, z.largo);
        j.gesto(G_FIRMA, q.position().add(0, q.getBbHeight() * .6, 0));
        j.suena(SoundEvents.VILLAGER_WORK_LIBRARIAN, 1, 1);
        j.di(T + "corre", segundos(j, z));
        anima(j);
        j.cada("plazos", 5, () -> corre(j));
    }

    private static int especie(LivingEntity q) { return net.minecraft.world.entity.EntityType.getKey(q.getType()).toString().hashCode(); }

    /** Solo mientras hay un plazo: cada cuarto de segundo. */
    private static boolean corre(Portador j) {
        Suyo x = x(j);
        for (Plazo z : List.copyOf(x.plazos)) {
            if (z.q.isDeadOrDying()) { cumplio(j, z); continue; }
            if (z.q.isRemoved() || z.q.level() != j.p.level() || z.q.distanceToSqr(j.p) > 32 * 32) { escapa(j, z); continue; }
            long quedan = z.vence - j.ahora();
            if (quedan <= 0) vence(j, z, 1);
            else if (quedan <= 60 && quedan % 20 < 5) {
                j.mundo().playSound(null, z.q.blockPosition(), SoundEvents.NOTE_BLOCK_HAT.value(), SoundSource.PLAYERS, 1, 1.9F - quedan * .01F);
                j.gesto(G_ANOTA, z.q.position().add(0, z.q.getBbHeight() + .3, 0));
            }
        }
        anima(j);
        return !x.plazos.isEmpty();
    }

    private static void anima(Portador j) {
        if (j.vivo.necesidad() >= Reglas.PIDE) return;
        long pronto = Long.MAX_VALUE;
        for (Plazo z : x(j).plazos) pronto = Math.min(pronto, z.vence);
        int a = pronto == Long.MAX_VALUE ? SECA : pronto - j.ahora() <= 60 ? IMPACIENTE : CORRIENDO;
        if (j.vivo.animo() != a) j.anima(a, a == SECA ? 1 : 12);
    }

    /** Cae todo junto. La letra chica cambia una sola cosa: a favor si ha sido puntual; en contra, si no. */
    private static void vence(Portador j, Plazo z, float parte) {
        x(j).plazos.remove(z);
        LivingEntity q = z.q;
        float premio = parte < 1 ? 1 : z.premio;
        // En un jefe, la mitad del premio.
        if (q.getMaxHealth() >= 100) premio = 1 + (premio - 1) / 2;
        int azar = j.p.getRandom().nextInt(100);
        String letra = null;
        if (parte == 1 && j.vivo.animo() == BURLONA && azar < 25) { premio *= .6F; letra = "letra.contra"; }
        else if (parte == 1 && j.vivo.animo() != BURLONA && azar < 15) { efecto(q, MobEffects.MOVEMENT_SLOWDOWN, 80, 3); letra = "letra.favor"; }
        q.invulnerableTime = 0;
        float dano = Math.min(j.n("tope", 60), z.anotado * premio * parte);
        j.hiere(q, dano);
        j.gesto(G_VENCE, q.position().add(0, q.getBbHeight() * .5, 0));
        j.mundo().playSound(null, q.blockPosition(), SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, 1, parte < 1 ? 1.5F : .8F);
        j.di(T + (letra != null ? letra : parte < 1 ? "cobro.antes" : "vencio"), Math.round(dano));
        if (parte == 1) {
            j.vivo.necesita(-20);
            if (q.getMaxHealth() >= 10) j.avisa(Hecho.PROPIO_A, 1, q);
        }
    }

    /** Cayó antes de la hora: el trato está cumplido. */
    private static void cumplio(Portador j, Plazo z) {
        x(j).plazos.remove(z);
        j.vivo.necesita(-10);
        j.di(T + "cumplido");
    }

    /** Se fue: lo anotado le llega a él, con tope. Nunca lo derriba. */
    private static void escapa(Portador j, Plazo z) {
        x(j).plazos.remove(z);
        j.vivo.propio(ESCAPO, especie(z.q));
        j.vivo.necesita(40);
        float d = Math.min(Math.min(6, z.anotado / 2), j.p.getHealth() - 1);
        if (d > 0) j.p.hurt(j.p.damageSources().magic(), d);
        j.gesto(G_VENCE, j.p.position().add(0, 1, 0));
        j.suena(SoundEvents.VILLAGER_NO, .8F, .7F);
        j.di(T + "escapo", z.q.getType().getDescription());
    }

    /** Cobra antes de la hora: recibe la mitad. */
    @Override
    public boolean alEnemigo(Portador j, LivingEntity q) {
        Plazo z = plazo(j, q);
        if (z == null) return no(j, "falta.plazo");
        if (!j.lista(E_COBRA, 10)) return no(j, "falta.espera");
        vence(j, z, .5F);
        anima(j);
        return true;
    }

    /** Cuánto falta, y qué tratos tiene puestos. */
    @Override
    public boolean alAire(Portador j) {
        Suyo x = x(j);
        j.gesto(G_RELOJ);
        if (x.plazos.isEmpty()) j.di(T + "nada", tratos(j));
        else j.di(T + "quedan", segundos(j, x.plazos.get(0)), Math.round(x.plazos.get(0).anotado));
        j.suena(SoundEvents.NOTE_BLOCK_HAT.value(), .6F, 1);
        return true;
    }

    @Override public boolean alAliado(Portador j, LivingEntity q) { return no(j, "falta.nadie"); }

    /** Desde Fragua: el próximo golpe que reciba llega igual, pero después. */
    @Override
    public boolean ordena(Portador j) {
        if (j.vivo.rango() < 2) return no(j, "falta.fragua");
        if (!j.lista(E_APLAZA, 300)) return no(j, "falta.espera");
        x(j).aplaza = true;
        j.gesto(G_FIRMA);
        j.suena(SoundEvents.BOOK_PAGE_TURN, 1, 1.3F);
        j.di(T + "aplaza");
        return true;
    }

    private static void llegaDespues(Portador j, int cuanto) {
        x(j).aplaza = false;
        j.gesto(G_RELOJ);
        j.di(T + "aplazado");
        j.despues(1, () -> j.p.heal(cuanto));
        j.despues(100, () -> {
            // Ceniza Eterna: cede el plazo a otro que haya firmado.
            if (j.vivo.rango() >= 4 && !x(j).plazos.isEmpty()) {
                LivingEntity q = x(j).plazos.get(0).q;
                q.invulnerableTime = 0;
                j.hiere(q, cuanto);
                j.gesto(G_VENCE, q.position().add(0, 1, 0));
                j.di(T + "cedido");
                return;
            }
            j.p.invulnerableTime = 0;
            j.p.hurt(j.p.damageSources().magic(), cuanto);
            j.gesto(G_VENCE, j.p.position().add(0, 1, 0));
            j.suena(SoundEvents.BELL_BLOCK, .6F, .6F);
        });
    }

    // ---------------------------------------------------------------- tratos con cosas

    private static int tratos(Portador j) { int n = 0; for (int i = 1; i <= 4; i++) n += j.lugares.de(i).size(); return n; }

    @Override
    public boolean cambia(Portador j) {
        super.cambia(j);
        j.di(T + "hora", Component.translatable(T + "hora." + HORAS[j.vivo.modo() & 3]));
        return true;
    }

    /** Muestra el trato que tiene esa cosa. */
    @Override
    public boolean alBloque(Portador j, BlockPos b, BlockState s, Direction cara) {
        Lugar l = j.lugares.en(b.asLong(), j.aqui());
        if (l == null && s.is(BlockTags.DOORS)) l = j.lugares.en((s.getValue(DoorBlock.HALF) == net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER ? b.below() : b).asLong(), j.aqui());
        if (l == null || l.tipo() > 4) return no(j, sabe(s) ? "falta.sinTrato" : "falta.cosa");
        j.gesto(G_TRATO, b.getCenter());
        j.di(T + "trato", Component.translatable(T + "hora." + HORAS[l.tipo() - 1 & 3]), l.dato() & 127);
        return true;
    }

    /** No sale un objeto: la cosa queda firmada, para tres veces. */
    /** La base ya soltó el taller cuando llama a {@code sale}: vale el bloque que mira. */
    @Nullable
    private static BlockPos lugar(Portador j) { return j.lugar() != null ? j.lugar() : j.mira(5) instanceof net.minecraft.world.phys.BlockHitResult h && h.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK ? h.getBlockPos() : null; }

    @Override
    public ItemStack sale(Portador j, Receta r, int calidad, ItemStack que) {
        BlockPos b = lugar(j);
        BlockState s = b == null ? null : j.mundo().getBlockState(b);
        if (s == null || !sabe(s)) return ItemStack.EMPTY;
        if (s.is(BlockTags.DOORS) && s.getValue(DoorBlock.HALF) == net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER) b = b.below();
        Lugar antes = j.lugares.en(b.asLong(), j.aqui());
        if (antes != null) j.lugares.quita(antes);
        // El más viejo de tres cede su lugar.
        if (tratos(j) >= 3) { Lugar viejo = null; for (int i = 1; i <= 4; i++) for (Lugar l : j.lugares.de(i)) if (viejo == null || l.hora() < viejo.hora()) viejo = l; if (viejo != null) j.lugares.quita(viejo); }
        boolean raro = que.is(net.minecraft.world.item.Items.GLOW_INK_SAC);
        int hora = j.vivo.modo() & 3;
        j.recuerda(b, 1 + hora, 2 + calidad | (raro ? RARO : 0));
        j.gesto(G_TRATO, b.getCenter());
        int veces = 2 + calidad;
        j.despues(2, () -> j.di(T + (raro ? "escrito.raro" : "escrito"), Component.translatable(T + "hora." + HORAS[hora]), veces));
        return ItemStack.EMPTY;
    }

    /** Cumplen todas las de esa hora que estén en este mundo y cargadas. Las demás esperan su próxima vez. */
    private static void cumple(Portador j, int tipo) { for (Lugar l : List.copyOf(j.lugares.de(tipo))) cumple(j, l); }

    private static void cumple(Portador j, Lugar l) {
        BlockPos b = BlockPos.of(l.pos());
        if (l.mundo() != j.aqui() || !j.mundo().isLoaded(b)) return;
        BlockState s = j.mundo().getBlockState(b);
        j.lugares.quita(l);
        if (!sabe(s)) return;
        if (s.getBlock() instanceof DoorBlock d) d.setOpen(null, j.mundo(), s, b, !s.getValue(BlockStateProperties.OPEN));
        else if (s.hasProperty(BlockStateProperties.OPEN)) { j.mundo().setBlock(b, s.cycle(BlockStateProperties.OPEN), 3); j.mundo().playSound(null, b, SoundEvents.WOODEN_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 1, 1); }
        else if (s.hasProperty(BlockStateProperties.LIT)) {
            boolean agua = s.hasProperty(BlockStateProperties.WATERLOGGED) && s.getValue(BlockStateProperties.WATERLOGGED);
            if (!agua) j.mundo().setBlock(b, s.cycle(BlockStateProperties.LIT), 3);
            j.mundo().playSound(null, b, SoundEvents.FLINTANDSTEEL_USE, SoundSource.BLOCKS, 1, 1);
        } else j.mundo().playSound(null, b, SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 2, 1);
        j.gesto(G_TRATO, b.getCenter());
        j.di(T + "cumple", s.getBlock().getName());
        // La letra chica: cumplió, y además golpeó.
        if ((l.dato() & RARO) != 0) for (LivingEntity q : j.enemigosCerca(b.getCenter(), 3)) { j.hiere(q, 5); q.push(0, .4, 0); q.hurtMarked = true; }
        int n = (l.dato() & 127) - 1;
        if (n > 0) j.recuerda(b, l.tipo(), n | l.dato() & RARO);
    }

    // ---------------------------------------------------------------- lo que pasa

    @Override
    public void hecho(Portador j, Hecho h, int cuanto, @Nullable Object con) {
        switch (h) {
            case ANOCHECE -> cumple(j, 1);
            case AMANECE -> cumple(j, 2);
            case MUERE -> { cumple(j, 4); x(j).plazos.clear(); }
            case RECIBE -> { if (x(j).aplaza && cuanto < j.p.getHealth()) llegaDespues(j, cuanto); }
            default -> { }
        }
    }

    @Override
    public void segundo(Portador j) {
        if (j.lugares.de(3).isEmpty() && j.lugares.de(MARCA).isEmpty()) return;
        // «Cuando me aleje»: a cien pasos.
        for (Lugar l : List.copyOf(j.lugares.de(3))) if (l.mundo() == j.aqui() && BlockPos.of(l.pos()).distSqr(j.p.blockPosition()) > 40 * 40) cumple(j, l);
        for (Lugar l : List.copyOf(j.lugares.de(MARCA))) vigila(j, l);
    }

    /** El bloque firmado: si alguien lo rompe, queda señalado. */
    private static void vigila(Portador j, Lugar l) {
        BlockPos b = BlockPos.of(l.pos());
        if (j.ahora() / 20 - l.hora() > 1200) { j.lugares.quita(l); return; }
        if (l.mundo() != j.aqui() || !j.mundo().isLoaded(b)) return;
        BlockState s = j.mundo().getBlockState(b);
        Suyo x = x(j);
        if (x.marca == null) { x.marca = s; return; }
        if (s.is(x.marca.getBlock())) return;
        j.lugares.quita(l);
        LivingEntity quien = null;
        for (LivingEntity q : j.mundo().getEntitiesOfClass(LivingEntity.class, new AABB(b).inflate(6), q -> q.isAlive() && q != j.p && (q instanceof Player || j.enemigo(q)))) if (quien == null || q.distanceToSqr(b.getCenter()) < quien.distanceToSqr(b.getCenter())) quien = q;
        j.suena(SoundEvents.VILLAGER_NO, 1, .8F);
        if (quien == null) { j.di(T + "marca.rota"); return; }
        efecto(quien, MobEffects.GLOWING, 400, 0);
        if (j.enemigo(quien)) j.deja(quien, Estado.SENALADO, 200);
        j.gesto(G_FIRMA, quien.position().add(0, 1, 0));
        j.di(T + "marca.quien", quien.getDisplayName());
    }

    @Override
    public boolean decide(Portador j) {
        j.gesto(G_RELOJ);
        j.suena(SoundEvents.VILLAGER_WORK_CARTOGRAPHER, .6F, j.vivo.animo() == BURLONA ? 1.8F : 1);
        if (j.vivo.animo() == BURLONA) j.di(T + "burla");
        return true;
    }

    // ---------------------------------------------------------------- conjuros

    @Override
    protected Conjuro[] conjuros() {
        return new Conjuro[] {
            new Conjuro("plazo", 140, (j, fuerza) -> {
                LivingEntity q = j.enemigoEnMira(16);
                if (q == null) return no(j, "falta.enemigo");
                float d = j.n("plazo", 4);
                j.hiere(q, d);
                j.gesto(G_FIRMA, q.position().add(0, q.getBbHeight() * .6, 0));
                j.suena(SoundEvents.VILLAGER_WORK_LIBRARIAN, 1, .8F);
                j.despues(100, () -> {
                    if (!q.isAlive()) return;
                    q.invulnerableTime = 0;
                    j.hiere(q, d * (1 + .5F * fuerza));
                    j.gesto(G_VENCE, q.position().add(0, q.getBbHeight() * .5, 0));
                    j.mundo().playSound(null, q.blockPosition(), SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, .8F, 1.1F);
                });
                return true;
            }, j -> j.enemigoEnMira(16) != null),
            new Conjuro("firma", 100, (j, fuerza) -> {
                if (!(j.mira(6) instanceof BlockHitResult h) || h.getType() != HitResult.Type.BLOCK) return no(j, "falta.bloque");
                Lugar hay = j.lugares.en(h.getBlockPos().asLong(), j.aqui());
                if (hay != null && hay.tipo() <= 4) return no(j, "falta.conTrato");
                for (Lugar l : List.copyOf(j.lugares.de(MARCA))) j.lugares.quita(l);
                if (!j.recuerda(h.getBlockPos(), MARCA, 0)) return no(j, "falta.lugar");
                x(j).marca = j.mundo().getBlockState(h.getBlockPos());
                j.gesto(G_TRATO, h.getBlockPos().getCenter());
                j.suena(SoundEvents.BOOK_PAGE_TURN, 1, 1);
                j.di(T + "marca");
                return true;
            }, null)
        };
    }

    @Override public void sale(Portador j) { x(j).plazos.clear(); }

}
