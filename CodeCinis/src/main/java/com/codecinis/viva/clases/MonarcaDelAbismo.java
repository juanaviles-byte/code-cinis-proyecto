package com.codecinis.viva.clases;

import com.codecinis.CodeCinis;
import com.codecinis.core.viva.Hecho;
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
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.DiggerItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.AbstractSkullBlock;
import net.minecraft.world.level.block.AnvilBlock;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Levanta sombras de lo que vence y las viste con siluetas que recorta. Ninguna es una criatura: tienen el contorno del que venció,
 * andan pegadas al suelo, se levantan solo para golpear y vuelven. No dejan nada en el mundo.
 *
 * <p>Modo, solo para el dibujo: 0 sin sombras; si no, 1 + 3 × contorno que se ve + cuántas hay − 1. Guarda: 0 los tres trajes, 1 su
 * primer vencido, 3 la orden (0 atacar, 1 cubrir, 2 esperar), y más 4 si se deshacen al golpear.
 */
public final class MonarcaDelAbismo extends ClaseViva {
    public static final boolean ENCENDIDA = true;
    private static final int PEGADA = 0, CRECIDA = 1, INQUIETA = 2, DESTENIDA = 3;
    private static final int TRAJES = 0, PRIMERO = 1, ORDEN = 3;
    private static final int E_RODEA = 0, E_PIE = 1, E_TAPA = 2, E_MARCHA = 3, E_LUZ = 4, E_MIRA = 5, E_PUERTA = 6, E_VISTA = 7;
    /** El contorno que dejó cada vencido. */
    static final int ARANA = 0, CREEPER = 1, DOS_PATAS = 2, BESTIA = 3, VOLADOR = 4;
    private static final int NADA = 0, ARCO = 1, YUNQUE = 2, PUERTA = 3, CAMA = 4, CALAVERA = 5, FILO = 6;
    /** Gestos del dibujo. Del 7 al 12, la silueta en la pared: 6 más la familia. */
    private static final int G_ECO = 1, G_LEVANTA = 2, G_GOLPE = 3, G_LARGA = 4, G_RODEA = 5, G_DESHACE = 6, G_OSCURO = 13;

    private record Caido(Vec3 donde, long cuando, EntityType<?> que, int contorno, boolean mayor) { }

    private static final class Sombra {
        int traje, contorno;
        boolean mayor;
        long hasta, listo;
        Vec3 donde;
        int familia() { return traje & 7; }
        boolean grande() { return (traje & 8) != 0; }
        boolean rara() { return (traje & 16) != 0; }
    }

    private static final class Suyo {
        final List<Sombra> dePie = new ArrayList<>(3);
        @Nullable Caido ultimo;
        /** Al último ya lo llamó. */
        boolean llamado;
        @Nullable LivingEntity blanco;
        long pelea = -1000;
        // El recorte que tiene en la pared.
        @Nullable Vec3 pared;
        Direction cara = Direction.NORTH;
        int familia, puntos;
        boolean grande, rara;
        /** Vueltas que le quedan para seguir el borde. */
        int quedan;
    }

    public MonarcaDelAbismo() { super(1, "monarca_del_abismo"); }

    @Override public boolean encendida() { return ENCENDIDA; }

    @Override
    protected Reglas comoEs() {
        return new Reglas()
                .pide(6)
                .si(Hecho.VENCE, 0, CRECIDA, 15)
                .si(Hecho.ANOCHECE, 0, CRECIDA, 60)
                .crece(1, Hecho.VENCE, 10).crece(1, Hecho.PROPIO_A, 3)
                .crece(2, Hecho.VENCE, 40).crece(2, Hecho.HACE, 2)
                .crece(3, Hecho.VENCE, 120).crece(3, Hecho.HACE, 6)
                .crece(4, Hecho.VENCE, 400).crece(4, Hecho.PROPIO_A, 80)
                .oye(Hecho.GOLPEA, Hecho.RECIBE, Hecho.RUIDO, Hecho.MUERE);
    }

    @Override public Set<Estado> completaMejor() { return EnumSet.of(Estado.QUEBRADO, Estado.SENALADO); }
    @Override public int modos() { return 2; }
    @Override public boolean taller(BlockState s) { return s.is(CodeCinis.PEDESTAL.get()); }

    @Override
    public void entra(Portador j) {
        j.suyo = new Suyo();
        cuenta(j);
    }

    @Override public void sale(Portador j) { vacia(j); }
    @Override public void muda(Portador j) { vacia(j); }

    private static Suyo s(Portador j) { return (Suyo) j.suyo; }

    private void vacia(Portador j) {
        Suyo s = s(j);
        s.dePie.clear();
        s.ultimo = null;
        s.blanco = null;
        s.pared = null;
        cuenta(j);
    }

    /** Muestra a la última que llegó. */
    private static void cuenta(Portador j) {
        List<Sombra> l = s(j).dePie;
        muestra(j, l.isEmpty() ? 0 : l.get(l.size() - 1).contorno);
    }

    private static void muestra(Portador j, int contorno) {
        int n = Math.min(3, s(j).dePie.size());
        j.vivo.modo(n == 0 ? 0 : 1 + 3 * contorno + n - 1);
    }

    static int contorno(LivingEntity q) {
        if (q instanceof net.minecraft.world.entity.monster.Creeper) return CREEPER;
        if (q instanceof net.minecraft.world.entity.FlyingMob || q instanceof net.minecraft.world.entity.monster.Blaze || q instanceof net.minecraft.world.entity.monster.Vex) return VOLADOR;
        if (q instanceof net.minecraft.world.entity.monster.Spider || q instanceof net.minecraft.world.entity.monster.Silverfish || q instanceof net.minecraft.world.entity.monster.Endermite) return ARANA;
        // Más ancho que alto, o casi: anda en cuatro patas o arrastrándose.
        return q.getBbWidth() * 1.3F >= q.getBbHeight() ? BESTIA : DOS_PATAS;
    }

    private static boolean seDeshacen(Portador j) { return (j.vivo.propio(ORDEN) & 4) != 0; }
    private static int orden(Portador j) { return j.vivo.propio(ORDEN) & 3; }

    /** Lo preciso va un tick después: así queda sobre lo general que ya escribe la base. */
    private boolean falta(Portador j, String que) {
        j.despues(1, () -> j.di("codecinis.viva." + nombre + ".no." + que));
        return false;
    }

    @Override
    public boolean puede(Portador j, Boton b, Boton.Mira m) {
        Suyo s = s(j);
        return switch (b) {
            case GOLPE -> j.enemigoEnMira(3.5) != null;
            case ESPECIAL -> llamable(j) || !s.dePie.isEmpty();
            case L2 -> switch (m) {
                case ENEMIGO -> j.falta(E_RODEA) == 0;
                case ALIADO -> !s.dePie.isEmpty() && j.falta(E_TAPA) == 0;
                default -> true;
            };
            case CONJURO_B -> queda(j);
            default -> super.puede(j, b, m);
        };
    }

    private static boolean queda(Portador j) {
        Caido c = s(j).ultimo;
        return c != null && j.ahora() - c.cuando <= 6000 && c.donde.distanceTo(j.p.position()) <= 32;
    }

    private void dice(Portador j, String que) { j.di("codecinis.viva." + nombre + "." + que); }

    /** Cuántas caben. Desteñida, su sombra no da para más de una. */
    static int caben(int rango, int animo) { return animo == DESTENIDA ? 1 : Math.min(3, rango + 1); }

    /** Un golpe que entra aunque el enemigo acabe de recibir otro, sin tapar el siguiente. */
    private static boolean ya(Portador j, LivingEntity q, float dano) {
        q.invulnerableTime = 0;
        boolean dio = j.hiere(q, dano);
        q.invulnerableTime = Math.min(q.invulnerableTime, 10);
        return dio;
    }

    // ---------------------------------------------------------------- pelea

    /** Barre con el asta, y su sombra repite el barrido un instante después. */
    @Override
    public boolean golpe(Portador j) {
        LivingEntity q = j.enemigoEnMira(3.5);
        boolean claro = j.luz() >= 9;
        j.gesto(claro ? G_ECO : G_OSCURO);
        if (q == null) return j.enemigoEnMira(8) != null ? falta(j, "cerca") : true;
        List<LivingEntity> todos = new ArrayList<>(3);
        todos.add(q);
        for (LivingEntity x : j.enemigosCerca(q.position(), 1.5)) if (x != q && todos.size() < 3 && x.distanceTo(j.p) < 4.5) todos.add(x);
        for (LivingEntity x : todos) j.hiere(x, j.n("golpe", 4.5F) * (x == q ? 1 : .5F));
        j.suena(SoundEvents.PLAYER_ATTACK_SWEEP, .5F, .7F);
        // Con luz la sombra sale larga y alcanza al de atrás; a oscuras es de todos lados y alcanza a los que lo rodean.
        Vec3 donde = claro ? q.position().add(q.position().subtract(j.p.position()).multiply(1, 0, 1).normalize().scale(2)) : j.p.position();
        j.despues(6, () -> {
            boolean dio = false;
            for (LivingEntity x : j.enemigosCerca(donde, claro ? 1 : 2)) if (!todos.contains(x) && todos.size() < 4) todos.add(x);
            for (LivingEntity x : todos) if (x.isAlive() && x.distanceTo(j.p) < 7) dio |= ya(j, x, j.n("eco", 1.5F) * (j.vivo.animo() == CRECIDA ? 1.5F : 1));
            if (dio) j.suena(SoundEvents.WOOL_HIT, .7F, .5F);
        });
        return true;
    }

    /** Uno que cayó hace menos de cinco segundos y a doce bloques: todavía se le puede llamar. */
    private static boolean llamable(Portador j) {
        Caido c = s(j).ultimo;
        return c != null && !s(j).llamado && j.ahora() - c.cuando <= 100 && c.donde.distanceTo(j.p.position()) <= 12;
    }

    /**
     * Clava el estandarte: llama al que cayó recién, y después cada sombra de pie golpea en esa zona. Sin caído, golpean donde está.
     * Mientras llama, no se mueve.
     */
    @Override
    public boolean especial(Portador j) {
        boolean llama = llamable(j);
        if (!llama && s(j).dePie.isEmpty()) return falta(j, "caido");
        Caido c = s(j).ultimo;
        Vec3 zona = llama ? c.donde : j.p.position().add(j.p.getForward().multiply(1, 0, 1).normalize().scale(1.5));
        if (llama) s(j).llamado = true;
        j.p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 22, 9, false, false));
        if (llama) j.vivo.modo(1 + 3 * c.contorno + Math.max(0, Math.min(3, s(j).dePie.size()) - 1));
        j.gesto(G_LEVANTA, zona);
        j.suena(SoundEvents.SOUL_ESCAPE, 1, .6F);
        j.mundo().sendParticles(ParticleTypes.SQUID_INK, zona.x, zona.y + .2, zona.z, 10, .3, .1, .3, .02);
        j.despues(20, () -> {
            if (llama) levanta(j, c);
            float dano = j.n("especial", 3) * s(j).dePie.size();
            boolean dio = false;
            for (LivingEntity q : j.enemigosCerca(zona, 3)) dio |= ya(j, q, dano);
            if (dio) j.gesto(G_RODEA, zona);
        });
        return true;
    }

    private void levanta(Portador j, Caido c) {
        Suyo s = s(j);
        while (s.dePie.size() >= caben(j.vivo.rango(), j.vivo.animo())) s.dePie.remove(0);
        Sombra x = new Sombra();
        x.traje = libre(j);
        x.mayor = c.mayor && j.vivo.rango() >= 3;
        x.donde = c.donde;
        x.contorno = c.contorno;
        x.hasta = j.ahora() + (long) j.n("dura", 1200);
        x.listo = j.ahora() + 20;
        s.dePie.add(x);
        cuenta(j);
        j.suena(SoundEvents.WARDEN_EMERGE, .25F, 1.8F);
        dice(j, "de_pie." + s.dePie.size());
        j.avisa(Hecho.PROPIO_A, 1, null);
    }

    /** El primer traje guardado que ninguna lleva puesto. */
    private static int libre(Portador j) {
        int t = j.vivo.propio(TRAJES);
        for (int i = 0; i < 3; i++) {
            int traje = t >> i * 8 & 255;
            if (traje == NADA) continue;
            boolean puesto = false;
            for (Sombra x : s(j).dePie) puesto |= x.traje == traje;
            if (!puesto) return traje;
        }
        return NADA;
    }

    /** Rodean al que mira y queda distraído. Si se deshacen, caen todas encima y golpean fuerte una vez. */
    @Override
    public boolean alEnemigo(Portador j, LivingEntity q) {
        Suyo s = s(j);
        if (!j.lista(E_RODEA, s.dePie.isEmpty() ? 80 : 60)) return falta(j, "vuelven");
        s.blanco = q;
        s.pelea = j.ahora();
        if (s.dePie.isEmpty()) {
            // Sin nadie de pie va la suya: distrae poco.
            j.gesto(G_LARGA);
            distrae(j, q, 40);
            j.suena(SoundEvents.WOOL_STEP, 1, .5F);
            dice(j, "va_la_tuya");
            return true;
        }
        if (!seDeshacen(j)) {
            j.gesto(G_RODEA, q.position());
            distrae(j, q, 60 + 20 * s.dePie.size());
            j.suena(SoundEvents.SOUL_ESCAPE, 1, .8F);
            return true;
        }
        float dano = 0;
        for (Sombra x : s.dePie) dano += j.n("deshace", 6) * peso(j, x);
        s.dePie.clear();
        j.gesto(G_DESHACE, q.position());
        // El dibujo todavía usa su contorno: se borra cuando terminó de caer.
        if (!j.despues(18, () -> cuenta(j))) cuenta(j);
        distrae(j, q, 100);
        float d = dano;
        j.despues(5, () -> { if (q.isAlive()) ya(j, q, d); });
        j.suena(SoundEvents.WARDEN_ATTACK_IMPACT, .7F, .7F);
        return true;
    }

    private static void distrae(Portador j, LivingEntity q, int ticks) {
        if (q instanceof Mob m && q.getMaxHealth() < 100) m.setTarget(null);
        q.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, Math.min(60, ticks), 1, false, false));
        j.deja(q, Estado.DISTRAIDO, ticks);
    }

    private static float peso(Portador j, Sombra x) {
        return (x.grande() ? 1.5F : 1) * (x.mayor ? 2 : 1) * (x.familia() == FILO ? 1.25F : 1) * (j.vivo.animo() == DESTENIDA ? .7F : 1);
    }

    /** Una sombra tapa al compañero un momento. */
    @Override
    public boolean alAliado(Portador j, LivingEntity q) {
        if (s(j).dePie.isEmpty()) return falta(j, "sombra");
        if (!j.lista(E_TAPA, 200)) return falta(j, "vuelven");
        q.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 100, 0, false, true));
        j.gesto(G_RODEA, q.position());
        j.suena(SoundEvents.WOOL_PLACE, 1, .6F);
        return true;
    }

    /** En una luz, su sombra se repone. */
    @Override
    public boolean alBloque(Portador j, BlockPos b, BlockState st, Direction cara) {
        if (luz(st)) {
            boolean pedia = j.vivo.animo() == DESTENIDA;
            j.vivo.necesita(-40);
            j.gesto(G_LARGA);
            j.suena(SoundEvents.FIRE_AMBIENT, .7F, 1.4F);
            if (pedia) dice(j, "repuesta");
            return true;
        }
        j.gesto(G_LARGA);
        j.suena(st.getSoundType().getHitSound(), .5F, .5F);
        return true;
    }

    /** Con todo crecido, la Marcha. Antes, su sombra se estira hacia donde mira. */
    @Override
    public boolean alAire(Portador j) {
        if (j.vivo.rango() >= 4 && j.lista(E_MARCHA, 1200)) {
            marcha(j, 0);
            return true;
        }
        j.gesto(G_LARGA);
        j.suena(SoundEvents.WOOL_STEP, .6F, .5F);
        if (j.vivo.animo() == DESTENIDA) dice(j, "no.luz_propia");
        return true;
    }

    /** Todos los que levantó cruzan el campo: tres segundos, de a seis pasos. */
    private void marcha(Portador j, int paso) {
        Vec3 v = j.p.getViewVector(1).multiply(1, 0, 1).normalize(), en = j.p.position().add(v.scale(2 + paso * 1.8));
        j.gesto(G_RODEA, en);
        j.suena(SoundEvents.SOUL_ESCAPE, 1, .5F + paso * .05F);
        for (LivingEntity q : j.enemigosCerca(en, 2.5)) {
            ya(j, q, j.n("marcha", 4));
            q.push(v.x * .5, .2, v.z * .5);
            q.hurtMarked = true;
        }
        if (paso < 6) j.despues(8, () -> marcha(j, paso + 1));
    }

    @Override
    public boolean cambia(Portador j) {
        j.vivo.propio(ORDEN, j.vivo.propio(ORDEN) ^ 4);
        dice(j, "modo." + (seDeshacen(j) ? 1 : 0));
        return true;
    }

    @Override
    public boolean ordena(Portador j) {
        int o = (orden(j) + 1) % 3;
        j.vivo.propio(ORDEN, j.vivo.propio(ORDEN) & 4 | o);
        dice(j, "orden." + o);
        j.suena(SoundEvents.WOOL_HIT, .8F, .7F + .15F * o);
        return true;
    }

    // ---------------------------------------------------------------- las sombras de pie

    @Override
    public void segundo(Portador j) {
        Suyo s = s(j);
        long t = j.ahora();
        BlockPos b = j.p.blockPosition();
        boolean deDia = j.mundo().isDay() && j.mundo().canSeeSky(b);
        if (deDia || j.mundo().getBrightness(LightLayer.BLOCK, b) >= 9) {
            boolean pedia = j.vivo.animo() == DESTENIDA;
            j.vivo.necesita(deDia ? -2 : -5);
            if (pedia && j.vivo.animo() != DESTENIDA) dice(j, "repuesta");
        }
        if (!j.p.isShiftKeyDown() && j.lista(E_LUZ, 160)) chisporrotea(j, b);
        if (s.dePie.isEmpty()) return;
        if (s.dePie.removeIf(x -> x.hasta <= t)) {
            cuenta(j);
            j.suena(SoundEvents.SOUL_ESCAPE, .5F, 1.4F);
            if (s.dePie.isEmpty()) {
                dice(j, "se_fueron");
                return;
            }
        }
        // En calma se turnan: se ve el contorno de cada una.
        if (s.dePie.size() > 1 && t - s.pelea > 60 && j.lista(E_VISTA, 80)) {
            s.dePie.add(s.dePie.remove(0));
            cuenta(j);
        }
        if (orden(j) == 2 || t - s.pelea > 200 && !hayCama(s)) return;
        // Una por segundo: así cada golpe se alcanza a ver.
        for (Sombra x : s.dePie) {
            if (x.listo > t) continue;
            LivingEntity q = blanco(j, x);
            if (q == null) continue;
            ataca(j, x, q);
            return;
        }
    }

    private static boolean hayCama(Suyo s) {
        for (Sombra x : s.dePie) if (x.familia() == CAMA) return true;
        return false;
    }

    @Nullable
    private static LivingEntity blanco(Portador j, Sombra x) {
        Suyo s = s(j);
        if (x.familia() == CAMA) {
            // Se queda cuidando donde se levantó.
            if (x.donde.distanceTo(j.p.position()) > 32) return null;
            List<LivingEntity> l = j.enemigosCerca(x.donde, 6);
            return l.isEmpty() ? null : l.get(0);
        }
        double lejos = x.familia() == ARCO ? 16 : 9;
        if (s.blanco != null && s.blanco.isAlive() && s.blanco.level() == j.p.level() && j.enemigo(s.blanco) && s.blanco.distanceTo(j.p) <= lejos) return s.blanco;
        s.blanco = null;
        for (LivingEntity q : j.enemigosCerca(j.p.position(), 8)) if (q instanceof Mob m && m.getTarget() == j.p) return s.blanco = q;
        return null;
    }

    private void ataca(Portador j, Sombra x, LivingEntity q) {
        boolean cubre = orden(j) == 1;
        x.listo = j.ahora() + (x.familia() == YUNQUE ? 80 : x.grande() ? 60 : 40) + (cubre ? 20 : 0);
        muestra(j, x.contorno);
        j.gesto(G_GOLPE, q.position());
        float d = j.n("sombra", 2.5F) * peso(j, x) * (x.familia() == YUNQUE ? 1.8F : 1) * (cubre ? .5F : 1);
        int f = x.familia();
        j.despues(5, () -> {
            if (!q.isAlive()) return;
            ya(j, q, d);
            j.suena(SoundEvents.SOUL_ESCAPE, .6F, 1.2F);
            switch (f) {
                case YUNQUE -> {
                    q.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 3, false, false));
                    j.suena(SoundEvents.ANVIL_LAND, .3F, .8F);
                }
                case PUERTA -> aparta(j, q, .7);
                case CALAVERA -> { if (q instanceof Mob m && q.getMaxHealth() < 100) m.setTarget(null); }
                default -> { }
            }
        });
        if (x.rara()) {
            // Los brazos de más: el segundo golpe va donde quiere.
            j.despues(12, () -> {
                List<LivingEntity> l = j.enemigosCerca(q.position(), 4);
                if (!l.isEmpty()) ya(j, l.get(j.p.getRandom().nextInt(l.size())), d * .6F);
            });
        }
        List<Sombra> l = s(j).dePie;
        if (j.vivo.rango() >= 2 && l.size() > 1) {
            // Fragua: se pasan el traje en plena pelea.
            int primero = l.get(0).traje;
            for (int i = 0; i + 1 < l.size(); i++) l.get(i).traje = l.get(i + 1).traje;
            l.get(l.size() - 1).traje = primero;
        }
    }

    private static void aparta(Portador j, LivingEntity q, double fuerza) {
        Vec3 v = q.position().subtract(j.p.position()).multiply(1, 0, 1).normalize().scale(fuerza);
        q.push(v.x, .15, v.z);
        q.hurtMarked = true;
    }

    /** Cada ocho segundos, si hay una antorcha al lado, traga saliva. Mira 45 bloques. */
    private static void chisporrotea(Portador j, BlockPos b) {
        for (BlockPos x : BlockPos.betweenClosed(b.offset(-2, 0, -2), b.offset(2, 1, 2))) {
            if (!j.mundo().getBlockState(x).is(BlockTags.WALL_POST_OVERRIDE) || !luz(j.mundo().getBlockState(x))) continue;
            j.mundo().playSound(null, x, SoundEvents.FIRE_EXTINGUISH, net.minecraft.sounds.SoundSource.BLOCKS, .08F, 1.8F);
            j.mundo().sendParticles(ParticleTypes.SMOKE, x.getX() + .5, x.getY() + .7, x.getZ() + .5, 2, .05, .05, .05, 0);
            return;
        }
    }

    private static boolean luz(BlockState s) { return s.getLightEmission() >= 7; }

    // ---------------------------------------------------------------- lo que pasa

    @Override
    public void hecho(Portador j, Hecho h, int cuanto, @Nullable Object con) {
        Suyo s = s(j);
        switch (h) {
            case VENCE -> {
                if (!(con instanceof LivingEntity q)) return;
                s.ultimo = new Caido(q.position(), j.ahora(), q.getType(), contorno(q), q.getMaxHealth() >= 100);
                s.llamado = false;
                s.pelea = j.ahora();
                if (j.vivo.propio(PRIMERO) == 0) j.vivo.propio(PRIMERO, EntityType.getKey(q.getType()).hashCode() | 1);
                if (s.dePie.size() < caben(j.vivo.rango(), j.vivo.animo())) dice(j, "puedes_levantar");
            }
            case GOLPEA -> {
                s.pelea = j.ahora();
                if (con instanceof LivingEntity q) s.blanco = q;
            }
            case RECIBE -> recibe(j, s, cuanto, con);
            case RUIDO -> { if (con instanceof LivingEntity q && j.enemigo(q) && atras(j, q)) avisaAtras(j, q); }
            case ANOCHECE -> tocaPuertas(j);
            case MUERE -> vacia(j);
            default -> { }
        }
    }

    /** Cubriéndolo, una sombra se cruza: devuelve parte del golpe y aparta al que pegó. Y una vez por pelea, su sombra pone el pie. */
    private void recibe(Portador j, Suyo s, int cuanto, @Nullable Object con) {
        if (!(con instanceof LivingEntity q) || !j.enemigo(q)) return;
        s.pelea = j.ahora();
        if (s.blanco == null) s.blanco = q;
        if (orden(j) == 1 && !s.dePie.isEmpty()) {
            Sombra x = s.dePie.get(0);
            for (Sombra y : s.dePie) if (y.familia() == PUERTA) x = y;
            x.hasta -= 100;
            float parte = x.familia() == PUERTA ? .5F : .3F;
            j.despues(1, () -> j.cura(j.p, Math.min(4, cuanto * parte)));
            if (q.distanceTo(j.p) < 5) aparta(j, q, .5);
            j.gesto(G_RODEA, j.p.position());
            j.suena(SoundEvents.WOOL_PLACE, 1, .5F);
            return;
        }
        if (q.distanceTo(j.p) < 4 && j.lista(E_PIE, 600)) {
            j.gesto(G_LARGA, q.position());
            q.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 5, false, false));
            j.suena(SoundEvents.WOOL_FALL, 1, .5F);
            dice(j, "puso_el_pie");
        }
    }

    private static boolean atras(Portador j, LivingEntity q) {
        Vec3 v = q.position().subtract(j.p.position()).multiply(1, 0, 1).normalize();
        return j.p.getViewVector(1).multiply(1, 0, 1).normalize().dot(v) < -.2 && j.p.hasLineOfSight(q);
    }

    private static void avisaAtras(Portador j, LivingEntity q) {
        if (!j.lista(E_MIRA, 100)) return;
        j.anima(INQUIETA, 4);
        // Sale del jugador hacia él, aunque la luz diga otra cosa.
        j.gesto(G_LARGA, j.p.position().add(q.position().subtract(j.p.position()).normalize()));
        j.suena(SoundEvents.WOOL_STEP, .8F, .5F);
    }

    /** Al anochecer llega antes que él a la puerta más cercana. */
    private static void tocaPuertas(Portador j) {
        if (!j.lista(E_PUERTA, 2400)) return;
        BlockPos b = j.p.blockPosition();
        for (BlockPos x : BlockPos.betweenClosed(b.offset(-6, -1, -6), b.offset(6, 1, 6))) {
            if (!(j.mundo().getBlockState(x).getBlock() instanceof DoorBlock)) continue;
            j.mundo().playSound(null, x, SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR, net.minecraft.sounds.SoundSource.PLAYERS, .25F, .7F);
            j.gesto(G_LARGA);
            return;
        }
    }

    @Override
    public boolean decide(Portador j) {
        for (LivingEntity q : j.enemigosCerca(j.p.position(), 8)) {
            if (!atras(j, q)) continue;
            avisaAtras(j, q);
            return true;
        }
        j.gesto(G_ECO);
        return true;
    }

    @Override public void crece(Portador j, int rango) { j.gesto(G_LEVANTA, j.p.position().add(j.p.getForward().multiply(-1.5, 0, -1.5))); }

    // ---------------------------------------------------------------- recortar siluetas

    static int familia(ItemStack i) {
        if (i.isEmpty()) return NADA;
        if (i.getItem() instanceof BowItem || i.getItem() instanceof CrossbowItem) return ARCO;
        if (i.getItem() instanceof SwordItem || i.getItem() instanceof DiggerItem || i.getItem() instanceof TridentItem) return FILO;
        if (!(i.getItem() instanceof BlockItem x)) return NADA;
        Block b = x.getBlock();
        return b instanceof AnvilBlock ? YUNQUE : b instanceof DoorBlock ? PUERTA : b instanceof BedBlock ? CAMA : b instanceof AbstractSkullBlock ? CALAVERA : NADA;
    }

    @Override
    public boolean enOficio(Portador j, int boton, int ticks) {
        if (boton == 1) return true;
        int f = familia(j.p.getMainHandItem());
        if (f == NADA) return falta(j, "silueta");
        return j.mira(6) instanceof BlockHitResult h && h.getType() == HitResult.Type.BLOCK ? recorta(j, h.getBlockPos(), h.getDirection(), f) : falta(j, "pared");
    }

    /** La pared, el Pedestal y una luz tienen que estar en línea. El primer toque pone la tijera; después basta seguir el borde con la mirada. */
    private boolean recorta(Portador j, BlockPos b, Direction cara, int familia) {
        if (cara.getAxis().isVertical()) return falta(j, "pared");
        BlockPos ped = null;
        int lejos = 0;
        for (int k = 1; k <= 5 && ped == null; k++) for (int y = 0; y >= -3 && ped == null; y--) {
            BlockPos x = b.relative(cara, k).above(y);
            if (j.mundo().getBlockState(x).is(CodeCinis.PEDESTAL.get())) { ped = x; lejos = k; }
        }
        if (ped == null || !ped.equals(j.lugar())) return falta(j, "pared");
        BlockState llama = null;
        for (int k = 1; k <= 5 && llama == null; k++) for (int y = -1; y <= 2; y++) {
            BlockState x = j.mundo().getBlockState(ped.relative(cara, k).above(y));
            if (luz(x)) { llama = x; break; }
        }
        if (llama == null) return falta(j, "luz");
        Suyo s = s(j);
        Vec3 centro = Vec3.atCenterOf(ped.relative(cara.getOpposite(), lejos - 1)).add(Vec3.atLowerCornerOf(cara.getNormal()).scale(-.48)).add(0, 1, 0);
        if (s.pared == null || s.pared.distanceToSqr(centro) > .01 || s.familia != familia || s.puntos == 15) s.puntos = 0;
        s.pared = centro;
        s.cara = cara;
        s.familia = familia;
        s.grande = lejos >= 4;
        s.rara = llama.getBlock() instanceof CampfireBlock;
        j.gesto(6 + familia, centro);
        if (!j.corre("borde")) {
            s.quedan = 60;
            if (borde(j)) j.cada("borde", 2, () -> borde(j));
        }
        return true;
    }

    /** Seis segundos siguiendo el borde: cuatro esquinas de la silueta. Cada una suena a tela. */
    private boolean borde(Portador j) {
        Suyo s = s(j);
        if (s.pared == null || s.puntos == 15 || s.quedan-- <= 0 || !j.trabaja()) return false;
        if (j.mira(6) instanceof BlockHitResult h && h.getType() == HitResult.Type.BLOCK && h.getDirection() == s.cara) {
            Vec3 v = h.getLocation().subtract(s.pared);
            double lado = v.dot(Vec3.atLowerCornerOf(s.cara.getClockWise().getNormal()));
            if (Math.abs(v.dot(Vec3.atLowerCornerOf(s.cara.getNormal()))) < .2 && Math.abs(lado) < 2 && Math.abs(v.y) < 2 && Math.abs(lado) > .1 && Math.abs(v.y) > .1) {
                int punto = 1 << ((lado > 0 ? 1 : 0) + (v.y > 0 ? 2 : 0));
                if ((s.puntos & punto) == 0) {
                    s.puntos |= punto;
                    j.suena(SoundEvents.SHEEP_SHEAR, .8F, .8F + .12F * Integer.bitCount(s.puntos));
                    j.mundo().sendParticles(ParticleTypes.SMOKE, h.getLocation().x, h.getLocation().y, h.getLocation().z, 4, .05, .05, .05, 0);
                    j.gesto(6 + s.familia, s.pared);
                    j.avisa(Hecho.PROPIO_B, 1, null);
                }
            }
        }
        return true;
    }

    /** El traje entra en el estandarte: el más viejo de tres se va. La cosa nunca se gastó. */
    @Override
    public ItemStack sale(Portador j, Receta r, int calidad, ItemStack que) {
        Suyo s = s(j);
        if (s.familia == NADA) return ItemStack.EMPTY;
        int traje = s.familia | (s.grande ? 8 : 0) | (s.rara ? 16 : 0);
        j.vivo.propio(TRAJES, (j.vivo.propio(TRAJES) & 0xFFFF) << 8 | traje);
        for (Sombra x : s.dePie) if (x.traje == NADA) { x.traje = traje; break; }
        dice(j, "traje." + s.familia);
        s.pared = null;
        s.puntos = 0;
        return ItemStack.EMPTY;
    }

    // ---------------------------------------------------------------- conjuros

    @Override
    protected Conjuro[] conjuros() {
        return new Conjuro[] {
            new Conjuro("sombra_larga", 120, (j, fuerza) -> {
                LivingEntity q = j.enemigoEnMira(14);
                if (q == null) return falta(j, "enemigo");
                Vec3 desde = j.p.position(), v = q.position().subtract(desde).multiply(1, 0, 1).normalize();
                j.gesto(G_LARGA);
                j.gesto(G_GOLPE, q.position());
                j.suena(SoundEvents.WOOL_FALL, 1, .5F);
                List<LivingEntity> todos = new ArrayList<>(3);
                todos.add(q);
                for (LivingEntity x : j.enemigosCerca(desde.add(q.position()).scale(.5), 8)) {
                    Vec3 a = x.position().subtract(desde);
                    double largo = a.dot(v);
                    if (x != q && todos.size() < 3 && largo > 0 && a.subtract(v.scale(largo)).horizontalDistance() < 1.2) todos.add(x);
                }
                for (LivingEntity x : todos) {
                    ya(j, x, 3 + 1.5F * fuerza);
                    x.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30 + 10 * fuerza, 5, false, false));
                    x.setDeltaMovement(x.getDeltaMovement().multiply(0, 1, 0).add(0, -.3, 0));
                    x.hurtMarked = true;
                    j.deja(x, Estado.DISTRAIDO, 80);
                }
                return true;
            }, j -> j.enemigoEnMira(14) != null),
            new Conjuro("lo_que_queda", 100, (j, fuerza) -> {
                Caido c = s(j).ultimo;
                if (!queda(j)) return falta(j, "muerto");
                double radio = 24 + 12 * fuerza;
                LivingEntity otro = null;
                for (LivingEntity x : j.mundo().getEntitiesOfClass(LivingEntity.class, new AABB(c.donde, c.donde).inflate(radio, 16, radio), x -> x.isAlive() && x instanceof Enemy)) {
                    boolean igual = x.getType() == c.que;
                    if (otro == null || igual && otro.getType() != c.que || igual == (otro.getType() == c.que) && x.distanceToSqr(c.donde) < otro.distanceToSqr(c.donde)) otro = x;
                }
                j.gesto(G_LEVANTA, c.donde);
                j.suena(SoundEvents.SOUL_ESCAPE, 1, .7F);
                if (otro == null) {
                    dice(j, "iba_solo");
                    return true;
                }
                Vec3 v = otro.position().subtract(c.donde).normalize();
                for (int i = 1; i <= 12; i++) j.mundo().sendParticles(ParticleTypes.SCULK_SOUL, c.donde.x + v.x * i * .7, c.donde.y + .3, c.donde.z + v.z * i * .7, 1, 0, 0, 0, 0);
                otro.addEffect(new MobEffectInstance(MobEffects.GLOWING, 100 + 60 * fuerza, 0, false, false));
                j.di("codecinis.viva." + nombre + ".iba_hacia", (int) otro.position().distanceTo(j.p.position()));
                return true;
            }, null)
        };
    }
}
