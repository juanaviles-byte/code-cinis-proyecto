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
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.npc.InventoryCarrier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/**
 * Sentencia. Donde hay luz marca; en la sombra cobra la marca. Su raya en el suelo le da el lado que le falta, y a quien la
 * cruza la sentencia le vale doble. Si reparte siempre para el mismo lado, sus dos brazos se niegan.
 */
public final class JuezCrepuscular extends ClaseViva {
    public static final boolean ENCENDIDA = true;
    private static final String T = "codecinis.viva.juez_crepuscular.";
    private static final int DE_ACUERDO = 0, PIDE_LUZ = 1, PIDE_SOMBRA = 2, HUELGA = 3;
    private static final int G_LUZ = 1, G_SOMBRA = 2, G_RAYA = 3, G_CITA = 4, G_CRUZA = 5, G_DUDA = 6, G_BALANZA = 7, G_PERDON = 8;
    /** Lo que se guarda: balanza de −4 (sombra) a 4 (luz); sentencias seguidas, con el signo del lado; perdones; especie perdonada. */
    private static final int BALANZA = 0, RACHA = 1, PERDONES = 2, ESPECIE = 3;
    private static final int E_CITA = 0, E_DUDA = 1, E_PERDON = 2, E_ABSUELVE = 3;
    private static final int LUZ = 1, SOMBRA = -1;
    private static final DustParticleOptions MARFIL = new DustParticleOptions(new Vector3f(.98F, .94F, .8F), 1.3F), TINTA = new DustParticleOptions(new Vector3f(.06F, .09F, .2F), 1.3F);
    static final String CARAS = "codecinis_dos_caras";
    static final int ABSUELTA = 1, CONDENADA = 2, MITAD_CLARA = 3, MITAD_OSCURA = 4;

    private static final class Acusado {
        final LivingEntity q;
        long marca, cruzo;
        int lado;
        boolean pego;
        Acusado(LivingEntity q) { this.q = q; }
    }

    private static final class Suyo {
        final List<Acusado> acusados = new ArrayList<>();
        /** La raya: su centro, hacia dónde queda lo lejano y qué lado es el de acá. */
        Vec3 centro, hacia;
        int cerca, mio, plano;
        double medio;
        long hasta;
        float filo;
        boolean ambos;
        int vueltas;
    }

    public JuezCrepuscular() { super(10, "juez_crepuscular"); }

    @Override public boolean encendida() { return ENCENDIDA; }

    @Override
    protected Reglas comoEs() {
        return new Reglas()
                .crece(1, Hecho.PROPIO_B, 6)                                    // PROPIO_B: una sentencia cobrada
                .crece(2, Hecho.PROPIO_B, 40).crece(2, Hecho.HACE, 2)
                .crece(3, Hecho.VENCE, 150).crece(3, Hecho.HACE, 6)
                .crece(4, Hecho.PROPIO_B, 300).crece(4, Hecho.HACE, 12)
                .oye(Hecho.COME, Hecho.DUERME);
    }

    @Override public Set<Estado> completaMejor() { return EnumSet.of(Estado.SENALADO, Estado.SUJETO); }
    @Override public boolean taller(BlockState s) { return s.is(CodeCinis.PEDESTAL.get()); }
    @Override public void entra(Portador j) { j.suyo = new Suyo(); }
    @Override public void sale(Portador j) { j.suyo = null; }
    @Override public void muda(Portador j) { j.suyo = new Suyo(); }

    private static Suyo s(Portador j) { return (Suyo) j.suyo; }
    /** Un golpe sin nadie delante: silba y no reclama, porque así empieza también el mantenido. */
    private static boolean alVacio(Portador j) { suena(j, SoundEvents.PLAYER_ATTACK_WEAK, .5F, .8F); return true; }

    /** Un golpe que no es el toque: entra entero, aunque el toque haya sido hace nada. */
    private static boolean entero(Portador j, LivingEntity q, float dano) { q.invulnerableTime = 0; return j.hiere(q, dano); }

    /** Nunca suena dos veces igual: el tono se mueve un poco. */
    private static void suena(Portador j, SoundEvent que, float volumen, float tono) { j.suena(que, volumen, tono * (.94F + .12F * j.p.getRandom().nextFloat())); }

    /** No se pudo, y ya dijo por qué. Con {@code false}, en cambio, lo dice la base. */
    private static boolean no(Portador j, String que) {
        j.di(T + que);
        j.brazo();
        suena(j, SoundEvents.DISPENSER_FAIL, .35F, 1.5F);
        return true;
    }

    // ---------------------------------------------------------------- de qué lado está

    /** Un minuto al amanecer y otro al anochecer: todo el suelo es borde. */
    private static boolean borde(Level l) {
        long h = l.getDayTime() % 24000;
        return l.dimensionType().hasSkyLight() && (h >= 12200 && h < 13400 || h >= 22800);
    }

    /** Cuánto pasó de la raya: negativo de este lado, positivo del otro. */
    private static double pasado(Suyo s, Vec3 v) { return (v.x - s.centro.x) * s.hacia.x + (v.z - s.centro.z) * s.hacia.z; }

    private static boolean hayRaya(Portador j) { return s(j).hasta > j.ahora(); }

    private static int lado(Portador j) {
        Suyo s = s(j);
        if (hayRaya(j) && j.p.position().distanceToSqr(s.centro) < 49) return pasado(s, j.p.position()) < 0 ? s.cerca : -s.cerca;
        return j.luz() >= 8 ? LUZ : SOMBRA;
    }

    private static Acusado acusado(Portador j, LivingEntity q) {
        List<Acusado> l = s(j).acusados;
        l.removeIf(a -> !a.q.isAlive());
        for (Acusado a : l) if (a.q == q) return a;
        if (l.size() >= 16) {
            // Primero se olvida a uno sin marca: una marca no se pierde porque llegó otro.
            int sale = 0;
            for (int i = l.size() - 1; i >= 0; i--) if (l.get(i).marca <= j.ahora()) sale = i;
            l.remove(sale);
        }
        Acusado a = new Acusado(q);
        l.add(a);
        return a;
    }

    /** Si lleva una marca viva. Solo mira: no anota a nadie. */
    private static boolean marcado(Portador j, LivingEntity q) {
        for (Acusado a : s(j).acusados) if (a.q == q) return a.marca > j.ahora();
        return false;
    }

    // ---------------------------------------------------------------- pelear

    @Override
    public boolean golpe(Portador j) {
        LivingEntity q = j.enemigoEnMira(3.3);
        if (q == null) return alVacio(j);
        Suyo s = s(j);
        Acusado a = acusado(j, q);
        long t = j.ahora();
        if (!a.pego && inocente(j, q) && j.lista(E_DUDA, 1200)) {
            // El mazo se detiene a un dedo de la cabeza. Una vez: el segundo golpe es decisión suya.
            a.pego = true;
            j.gesto(G_DUDA, q.position());
            suena(j, SoundEvents.ARMOR_EQUIP_GENERIC, 1, .6F);
            j.di(T + "duda");
            return true;
        }
        a.pego = true;
        int lado = j.vivo.modo() == 1 ? -lado(j) : lado(j), racha = j.vivo.propio(RACHA);
        boolean ambos = s.ambos || borde(j.mundo()), marcado = a.marca > t;
        boolean cobra = marcado && (ambos || lado == SOMBRA), marca = ambos || lado == LUZ, huelga = Math.abs(racha) >= 4;
        if (huelga && racha * lado < 0) {
            huelga = false;
            empareja(j);
        }
        float d = j.n("golpe", 6);
        if (cobra) d += j.n("cobra", 6) * (a.cruzo > t ? 2 : 1);
        if (huelga) d *= .4F;
        if (!j.hiere(q, d)) return false;
        s.ambos = false;
        if (cobra) {
            j.gesto(G_SOMBRA, q.position());
            suena(j, SoundEvents.ANVIL_LAND, .45F, a.cruzo > t ? .6F : .9F);
            j.mundo().sendParticles(TINTA, q.getX(), q.getY() + q.getBbHeight() * .6, q.getZ(), 14, .3, .4, .3, 0);
            a.marca = a.cruzo = 0;
            j.avisa(Hecho.PROPIO_B, 1, q);
        }
        if (marca && (!cobra || ambos)) {
            if (!cobra) {
                j.gesto(G_LUZ, q.position());
                suena(j, SoundEvents.BELL_BLOCK, .5F, marcado ? 1.7F : 1.3F);
            }
            a.marca = t + 200;
            j.deja(q, Estado.SENALADO, 100);
        }
        if (!huelga && !ambos && (cobra || marca && !marcado)) sentencia(j, cobra ? SOMBRA : LUZ);
        else if (!cobra && !marca) {
            suena(j, SoundEvents.WOOD_HIT, .8F, .6F);
            // En la sombra y sin nada que cobrar: el brazo claro reclama, y así se entiende qué falta.
            if (++s.plano % 5 == 0) {
                j.anima(PIDE_LUZ, 8);
                j.di(T + "sin_marca");
            }
        }
        return true;
    }

    private static boolean inocente(Portador j, LivingEntity q) {
        return j.vivo.animo() != HUELGA && q instanceof Mob m && m.getTarget() == null && m.getLastHurtByMob() == null && m.getLastHurtMob() == null;
    }

    private static void sentencia(Portador j, int lado) {
        int b = Math.max(-4, Math.min(4, j.vivo.propio(BALANZA) + lado)), r = j.vivo.propio(RACHA);
        r = r * lado > 0 ? Math.max(-4, Math.min(4, r + lado)) : lado;
        j.vivo.propio(BALANZA, b);
        j.vivo.propio(RACHA, r);
        if (Math.abs(r) >= 4) {
            j.vivo.necesita(100);
            j.anima(HUELGA, 120);
            suena(j, SoundEvents.CHAIN_FALL, 1, .5F);
            j.di(T + (r > 0 ? "huelga_luz" : "huelga_sombra"));
        } else if (Math.abs(r) >= 2) {
            j.anima(r > 0 ? PIDE_SOMBRA : PIDE_LUZ, 12);
        } else if (j.vivo.animo() != HUELGA) {
            j.anima(DE_ACUERDO, 1);
        }
    }

    private static void empareja(Portador j) {
        j.vivo.propio(RACHA, 0);
        j.vivo.propio(BALANZA, 0);
        j.vivo.necesita(-100);
        j.anima(DE_ACUERDO, 1);
        j.gesto(G_BALANZA);
        suena(j, SoundEvents.AMETHYST_BLOCK_CHIME, 1, 1.2F);
    }

    /** Raya el suelo un paso adelante. De este lado queda la luz o la sombra que hoy le falta. */
    @Override
    public boolean especial(Portador j) {
        Vec3 f = adelante(j);
        int falta = j.luz() >= 8 ? SOMBRA : LUZ;
        raya(j, j.p.position().add(f.scale(1.6)), f, 2, 160, falta, 0);
        for (LivingEntity q : j.enemigosCerca(s(j).centro, 2)) if (entero(j, q, j.n("especial", 5))) q.knockback(.4, -f.x, -f.z);
        j.di(T + (falta == LUZ ? "raya_luz" : "raya_sombra"));
        return true;
    }

    private static Vec3 adelante(Portador j) { return Vec3.directionFromRotation(0, j.p.getYRot()); }

    private void raya(Portador j, Vec3 centro, Vec3 hacia, double medio, int dura, int cerca, float filo) {
        Suyo s = s(j);
        s.centro = centro;
        s.hacia = hacia;
        s.medio = medio;
        s.hasta = j.ahora() + dura;
        s.cerca = cerca;
        s.filo = filo;
        s.mio = pasado(s, j.p.position()) < 0 ? -1 : 1;
        for (Acusado a : s.acusados) a.lado = 0;
        j.gesto(G_RAYA, centro);
        suena(j, SoundEvents.GRINDSTONE_USE, .7F, .7F);
        s.vueltas = 0;
        dibuja(j, s);
        j.cada("raya", 5, () -> vigila(j, s));
    }

    /** Cuatro veces por segundo mientras dure: quién cruza. Dos veces por segundo la vuelve a dibujar. */
    private boolean vigila(Portador j, Suyo s) {
        if (j.suyo != s || !hayRaya(j)) return false;
        if (++s.vueltas % 2 == 0) dibuja(j, s);
        for (LivingEntity q : j.enemigosCerca(s.centro, s.medio + 2)) {
            double p = pasado(s, q.position());
            int lado = p < 0 ? -1 : 1;
            Acusado a = acusado(j, q);
            if (a.lado != 0 && a.lado != lado && alLado(s, q.position()) <= s.medio + .7) {
                cruza(j, a);
                if (s.filo > 0) entero(j, q, s.filo);
            }
            a.lado = lado;
        }
        int mio = pasado(s, j.p.position()) < 0 ? -1 : 1;
        if (mio != s.mio && j.vivo.rango() >= 2 && alLado(s, j.p.position()) <= s.medio + .7) {
            s.ambos = true;
            j.gesto(G_BALANZA);
            j.di(T + "cruzaste");
        }
        s.mio = mio;
        return true;
    }

    private static double alLado(Suyo s, Vec3 v) { return Math.abs((v.x - s.centro.x) * s.hacia.z - (v.z - s.centro.z) * s.hacia.x); }

    private static void cruza(Portador j, Acusado a) {
        a.cruzo = j.ahora() + 160;
        j.gesto(G_CRUZA, a.q.position());
        suena(j, SoundEvents.NOTE_BLOCK_BELL.value(), 1, .8F);
    }

    private static void dibuja(Portador j, Suyo s) {
        for (double l = -s.medio; l <= s.medio + .01; l += .8) {
            double x = s.centro.x + s.hacia.z * l, z = s.centro.z - s.hacia.x * l;
            for (int k = -1; k <= 1; k += 2) {
                boolean clara = k < 0 == (s.cerca == LUZ);
                j.mundo().sendParticles(clara ? MARFIL : TINTA, x + s.hacia.x * .14 * k, s.centro.y + .08, z + s.hacia.z * .14 * k, 1, 0, 0, 0, 0);
            }
        }
    }

    /** Lo cita: el marcado es tirado al otro lado de la raya. */
    @Override
    public boolean alEnemigo(Portador j, LivingEntity q) {
        if (!marcado(j, q)) return false;
        Acusado a = acusado(j, q);
        if (!j.lista(E_CITA, (int) j.n("cita", 60))) return no(j, "espera");
        Suyo s = s(j);
        Vec3 tira;
        if (hayRaya(j)) {
            double p = pasado(s, q.position());
            tira = s.hacia.scale(p < 0 ? 1 : -1).scale(Math.min(1.5, .55 + Math.abs(p) * .22));
        } else {
            tira = j.p.position().subtract(q.position()).multiply(1, 0, 1).normalize().scale(.9);
            j.di(T + "sin_raya");
        }
        double suelto = 1 - Math.min(1, q.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE));
        q.setDeltaMovement(tira.x * suelto, .28 * suelto, tira.z * suelto);
        q.hurtMarked = true;
        a.pego = true;
        j.gesto(G_CITA, q.position());
        suena(j, SoundEvents.CHAIN_PLACE, 1, .7F);
        return true;
    }

    /** Absuelve: le quita un mal a un animal, un aldeano o un compañero. */
    @Override
    public boolean alAliado(Portador j, LivingEntity q) {
        for (MobEffectInstance e : q.getActiveEffects()) {
            if (e.getEffect().getCategory() != MobEffectCategory.HARMFUL) continue;
            if (!j.lista(E_ABSUELVE, 100)) return no(j, "espera");
            q.removeEffect(e.getEffect());
            j.gesto(G_LUZ, q.position());
            suena(j, SoundEvents.AMETHYST_BLOCK_CHIME, 1, 1.4F);
            return true;
        }
        return false;
    }

    @Override
    public boolean alBloque(Portador j, BlockPos b, BlockState s, Direction cara) {
        if (taller(s)) return no(j, "oficio.pide");
        return alAire(j);
    }

    /** Pesa dónde está parado: marca o cobra. */
    @Override
    public boolean alAire(Portador j) {
        j.gesto(G_BALANZA);
        int l = j.vivo.modo() == 1 ? -lado(j) : lado(j);
        j.di(T + (borde(j.mundo()) || s(j).ambos ? "estas_borde" : l == LUZ ? "estas_luz" : "estas_sombra"));
        suena(j, SoundEvents.CHAIN_STEP, 1, l == LUZ ? 1.5F : .7F);
        return true;
    }

    /** Desde Llama, marca en la sombra y cobra en la luz. */
    @Override
    public boolean cambia(Portador j) {
        if (j.vivo.rango() < 1) return no(j, "cambia.falta");
        j.vivo.modo(1 - j.vivo.modo());
        j.gesto(G_BALANZA);
        j.di(T + (j.vivo.modo() == 1 ? "al_reves" : "al_derecho"));
        return true;
    }

    /** Desde Corona perdona: el marcado deja algo y se va. */
    @Override
    public boolean ordena(Portador j) {
        if (j.vivo.rango() < 3) return no(j, "ordena.falta");
        LivingEntity q = j.enemigoEnMira(8);
        if (q == null || !marcado(j, q)) return no(j, "ordena.sin_marca");
        if (q.getMaxHealth() > 40 || q.hasCustomName()) return no(j, "ordena.no");
        if (!j.lista(E_PERDON, 1200)) return no(j, "espera");
        if (!dejaTodo(q)) q.spawnAtLocation(new ItemStack(Items.GOLD_NUGGET, 3));
        ExperienceOrb.award(j.mundo(), q.position(), 5);
        j.gesto(G_PERDON, q.position());
        j.mundo().sendParticles(MARFIL, q.getX(), q.getY() + 1, q.getZ(), 20, .3, .6, .3, 0);
        suena(j, SoundEvents.BELL_RESONATE, 1, 1.2F);
        if (j.vivo.propio(PERDONES) == 0) j.vivo.propio(ESPECIE, especie(q));
        j.vivo.propio(PERDONES, j.vivo.propio(PERDONES) + 1);
        empareja(j);
        q.discard();
        return true;
    }

    /** Suelta cuanto llevaba: en las manos, puesto y guardado. Puede ser de un jugador. Falso si no tenía nada. */
    private static boolean dejaTodo(LivingEntity q) {
        boolean algo = false;
        for (EquipmentSlot x : EquipmentSlot.values()) {
            ItemStack s = q.getItemBySlot(x);
            if (s.isEmpty()) continue;
            q.setItemSlot(x, ItemStack.EMPTY);
            q.spawnAtLocation(s);
            algo = true;
        }
        if (q instanceof InventoryCarrier c) for (ItemStack s : c.getInventory().removeAllItems()) {
            if (s.isEmpty()) continue;
            q.spawnAtLocation(s);
            algo = true;
        }
        return algo;
    }

    private static int especie(LivingEntity q) { return EntityType.getKey(q.getType()).toString().hashCode() | 1; }

    @Override
    public boolean puede(Portador j, Boton b, Boton.Mira m) {
        if (b == Boton.L2 && m == Boton.Mira.ENEMIGO) {
            LivingEntity q = j.enemigoEnMira(16);
            return q != null && j.falta(E_CITA) == 0 && marcado(j, q);
        }
        if (b == Boton.L2 && m == Boton.Mira.ALIADO) {
            return j.mira(5) instanceof net.minecraft.world.phys.EntityHitResult h && h.getEntity() instanceof LivingEntity q
                    && q.getActiveEffects().stream().anyMatch(e -> e.getEffect().getCategory() == MobEffectCategory.HARMFUL);
        }
        if (b == Boton.CONJURO_B) {
            if (j.p.isOnFire() || j.p.getTicksFrozen() > 0) return true;
            BlockPos k = mirado(j);
            return j.mundo().isLoaded(k) && (j.mundo().getMaxLocalRawBrightness(k) < 8 || j.mundo().getBlockState(k).getBlock() instanceof BaseFireBlock || CampfireBlock.isLitCampfire(j.mundo().getBlockState(k.below())));
        }
        return super.puede(j, b, m);
    }

    /** El aire junto al bloque que mira. */
    private static BlockPos mirado(Portador j) {
        HitResult h = j.p.pick(16, 1, false);
        return h instanceof BlockHitResult r && h.getType() == HitResult.Type.BLOCK ? r.getBlockPos().relative(r.getDirection()) : BlockPos.containing(h.getLocation());
    }

    // ---------------------------------------------------------------- vivir

    @Override
    public void segundo(Portador j) {
        caras(j, j.p.getOffhandItem());
        int perdonada = j.vivo.propio(ESPECIE);
        boolean eterna = j.vivo.rango() >= 4 && !hayRaya(j);
        if (perdonada == 0 && !eterna) return;
        Vec3 f = adelante(j);
        for (LivingEntity q : j.enemigosCerca(j.p.position(), 6)) {
            Acusado a = acusado(j, q);
            // Los de la especie que perdonó primero esperan a que él pegue.
            if (perdonada != 0 && !a.pego && q instanceof Mob m && m.getTarget() == j.p && especie(q) == perdonada) m.setTarget(null);
            if (!eterna) continue;
            // Él es la raya: su costado claro y su costado oscuro.
            int lado = (q.getX() - j.p.getX()) * -f.z + (q.getZ() - j.p.getZ()) * f.x > 0 ? 1 : -1;
            if (a.lado != 0 && a.lado != lado) cruza(j, a);
            a.lado = lado;
        }
    }

    @Override
    public boolean decide(Portador j) {
        int a = j.vivo.animo();
        if (a == DE_ACUERDO) return false;
        j.gesto(G_BALANZA);
        suena(j, SoundEvents.ARMOR_EQUIP_LEATHER, .8F, a == PIDE_LUZ ? 1.4F : .6F);
        return true;
    }

    @Override
    public void hecho(Portador j, Hecho h, int cuanto, @Nullable Object con) {
        if (h == Hecho.DUERME) empareja(j);
        if (h == Hecho.COME && con instanceof ItemStack s && s.hasTag()) {
            boolean dia = j.mundo().isDay();
            switch (s.getTag().getInt(CARAS)) {
                case ABSUELTA -> { if (dia) j.cura(j.p, 4); else da(j, MobEffects.ABSORPTION, 1200, 0); }
                case CONDENADA -> da(j, dia ? MobEffects.DAMAGE_BOOST : MobEffects.MOVEMENT_SPEED, 400, 0);
                default -> { }
            }
        }
    }

    private static void da(Portador j, MobEffect e, int ticks, int nivel) { j.p.addEffect(new MobEffectInstance(e, ticks, nivel, false, false, true)); }

    // ---------------------------------------------------------------- pesar

    /** El fiel, en la otra mano: de día una cosa y de noche otra. */
    private static void caras(Portador j, ItemStack s) {
        if (!s.hasTag() || !s.is(Items.IRON_INGOT)) return;
        boolean dia = j.mundo().isDay();
        switch (s.getTag().getInt(CARAS)) {
            case ABSUELTA -> da(j, dia ? MobEffects.MOVEMENT_SPEED : MobEffects.NIGHT_VISION, dia ? 60 : 260, 0);
            case CONDENADA -> da(j, dia ? MobEffects.DIG_SPEED : MobEffects.DAMAGE_RESISTANCE, 60, 0);
            case MITAD_CLARA -> { if (dia) { da(j, MobEffects.MOVEMENT_SPEED, 60, 1); da(j, MobEffects.DIG_SPEED, 60, 0); } }
            case MITAD_OSCURA -> { if (!dia) { da(j, MobEffects.DAMAGE_RESISTANCE, 60, 0); da(j, MobEffects.NIGHT_VISION, 260, 0); } }
            default -> { }
        }
    }

    /** Dónde se para es la sentencia: en la luz absuelve, en la sombra condena. En el minuto del borde, se parte en dos. */
    @Override
    public ItemStack sale(Portador j, Receta r, int calidad, ItemStack que) {
        boolean absuelve = lado(j) == LUZ;
        j.gesto(absuelve ? G_LUZ : G_SOMBRA, j.p.position().add(adelante(j)));
        String cara = absuelve ? "absuelta" : "condenada";
        if (r.nombre.equals("flecha")) {
            if (absuelve) return nombra(new ItemStack(Items.SPECTRAL_ARROW, que.getCount()), 0, "flecha_" + cara);
            ItemStack f = new ItemStack(Items.TIPPED_ARROW, que.getCount());
            PotionUtils.setCustomEffects(f, List.of(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 800, 2), new MobEffectInstance(MobEffects.WEAKNESS, 800, 0)));
            return nombra(f, 0, "flecha_" + cara);
        }
        if (r.nombre.equals("fiel") && borde(j.mundo()) && calidad == 2) {
            j.p.getInventory().placeItemBackInInventory(nombra(que.copy(), MITAD_OSCURA, "mitad_oscura"));
            return nombra(que, MITAD_CLARA, "mitad_clara");
        }
        return nombra(que, absuelve ? ABSUELTA : CONDENADA, r.nombre + "_" + cara);
    }

    private static ItemStack nombra(ItemStack s, int cara, String clave) {
        if (cara != 0) s.getOrCreateTag().putInt(CARAS, cara);
        s.setHoverName(Component.translatable("codecinis.cosa." + clave).withStyle(e -> e.withItalic(false)));
        ListTag dice = new ListTag();
        dice.add(StringTag.valueOf(Component.Serializer.toJson(Component.translatable("codecinis.cosa." + clave + ".hace").withStyle(e -> e.withItalic(false).withColor(0xB9B4A2)))));
        s.getOrCreateTagElement("display").put("Lore", dice);
        return s;
    }

    // ---------------------------------------------------------------- sus dos conjuros

    @Override
    protected Conjuro[] conjuros() {
        return new Conjuro[] {
            new Conjuro("filo_del_ocaso", 120, this::filo, j -> j.enemigoEnMira(16) != null),
            new Conjuro("balanza", 100, this::balanza, null)
        };
    }

    /** Una raya con filo delante del que mira: hiere a quien la cruce. */
    private boolean filo(Portador j, int fuerza) {
        LivingEntity q = j.enemigoEnMira(16);
        if (q == null) return false;
        Vec3 f = q.position().subtract(j.p.position()).multiply(1, 0, 1);
        double lejos = f.length();
        f = lejos < .5 ? adelante(j) : f.scale(1 / lejos);
        Vec3 c = j.p.position().add(f.scale(Math.max(1, lejos - 1.5)));
        raya(j, new Vec3(c.x, q.getY(), c.z), f, 3, 160, j.luz() >= 8 ? SOMBRA : LUZ, j.n("filo", 5) + 2 * fuerza);
        acusado(j, q).lado = 1;
        return true;
    }

    /** Empareja: el fuego o el hielo que llevas pasa al que miras; lo que arde se apaga; lo oscuro se aclara para ti. */
    private boolean balanza(Portador j, int fuerza) {
        LivingEntity q = j.enemigoEnMira(16);
        boolean arde = j.p.isOnFire(), helado = j.p.getTicksFrozen() > 0;
        if (q != null && (arde || helado)) {
            if (arde) q.setSecondsOnFire(3 + 2 * fuerza);
            else j.deja(q, Estado.SUJETO, 100);
            if (helado) q.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 2));
            j.p.clearFire();
            j.p.setTicksFrozen(0);
            j.di(T + "balanza_pasa");
            return pesa(j, q.position());
        }
        BlockPos b = mirado(j);
        boolean apago = false;
        for (BlockPos k : BlockPos.betweenClosed(b.offset(-2, -2, -2), b.offset(2, 2, 2))) {
            if (!j.mundo().isLoaded(k) || !j.p.mayInteract(j.mundo(), k)) continue;
            BlockState s = j.mundo().getBlockState(k);
            if (s.getBlock() instanceof BaseFireBlock) {
                j.mundo().removeBlock(k, false);
                apago = true;
            } else if (CampfireBlock.isLitCampfire(s)) {
                CampfireBlock.dowse(j.p, j.mundo(), k, s);
                j.mundo().setBlockAndUpdate(k, s.setValue(CampfireBlock.LIT, false));
                apago = true;
            }
        }
        if (arde) {
            j.p.clearFire();
            apago = true;
        }
        if (apago) {
            suena(j, SoundEvents.FIRE_EXTINGUISH, .7F, 1);
            j.di(T + "balanza_apaga");
            return pesa(j, Vec3.atBottomCenterOf(b));
        }
        if (j.mundo().isLoaded(b) && j.mundo().getMaxLocalRawBrightness(b) < 8) {
            da(j, MobEffects.NIGHT_VISION, 400 + 200 * fuerza, 0);
            for (LivingEntity o : j.enemigosCerca(Vec3.atCenterOf(b), 8)) o.addEffect(new MobEffectInstance(MobEffects.GLOWING, 160, 0));
            j.di(T + "balanza_aclara");
            return pesa(j, Vec3.atBottomCenterOf(b));
        }
        return false;
    }

    private static boolean pesa(Portador j, Vec3 donde) {
        j.gesto(G_BALANZA, donde);
        j.mundo().sendParticles(ParticleTypes.END_ROD, donde.x, donde.y + .6, donde.z, 8, .5, .3, .5, .01);
        suena(j, SoundEvents.BELL_BLOCK, .7F, .8F);
        return true;
    }
}
