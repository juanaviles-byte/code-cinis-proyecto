package com.codecinis.viva;

import com.codecinis.core.viva.Agenda;
import com.codecinis.core.viva.Hecho;
import com.codecinis.core.viva.Lugares;
import com.codecinis.core.viva.Niveles;
import com.codecinis.core.viva.Trabajo;
import com.codecinis.core.viva.Vivo;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Un jugador que lleva una clase viva: lo suyo, y las manos con que la clase hace cosas. Solo en el servidor. */
public final class Portador {
    /** Cambia al renacer: no guardar una copia. */
    public ServerPlayer p;
    public final ClaseViva clase;
    /** Lo que se guarda. */
    public final Vivo vivo;
    /** Los lugares que recuerda, hasta 16. Se guardan. */
    public final Lugares lugares;
    /** Lo de paso de esta clase, del tipo que quiera. No se guarda. */
    @Nullable public Object suyo;

    @Nullable Trabajo trabajo;
    @Nullable BlockPos taller;
    /** Lo que puso en cada paso PON y de qué casilla, para gastar eso y no otro que también calce. */
    ItemStack[] puesto = {};
    int[] casilla = {};
    /** Trazando: por dónde iba la mirada en la cara. */
    @Nullable net.minecraft.core.Direction cara;
    double trazoX = Double.NaN, trazoY;
    int puede = -1;
    long golpe, aprieta, vista = -1, ruido;
    /** R2 sigue apretado; y si el especial de esta vez salió. */
    boolean mantiene, salio;
    int dentro, corre, quieto, clima = -1;
    double x, y, z;
    @Nullable Object bioma, mundo;
    private final long[] espera = new long[16];

    private final Agenda agenda = new Agenda();
    private boolean avisado;

    Portador(ServerPlayer p, ClaseViva clase, Vivo vivo, Lugares lugares) {
        this.lugares = lugares;
        this.p = p;
        this.clase = clase;
        this.vivo = vivo;
    }

    public ServerLevel mundo() { return (ServerLevel) p.level(); }
    /** La hora con que se mide todo. */
    public long ahora() { return p.server.overworld().getGameTime(); }

    /**
     * El número de esta clase en {@code vivas_numeros.json}, o el de fábrica. Si es daño (su golpe, su especial o lo que hiere una
     * criatura suya) ya viene con el nivel de la clase y su rango: es el único lugar donde se suma.
     */
    public float n(String clave, float deFabrica) {
        float n = Numeros.de(clase.nombre, clave, deFabrica);
        return Niveles.esDano(clase.nombre, clave) ? n * Niveles.dano(clase.nombre, vivo.rango()) : n;
    }

    /** Un lugar de este mundo, anotado ahora. Falso si ya hay 16. */
    public boolean recuerda(BlockPos b, int tipo, int dato) { return lugares.pone(new Lugares.Lugar(b.asLong(), aqui(), tipo, dato, (int) (ahora() / 20))); }

    /** El número de este mundo, para comparar con {@code Lugar.mundo()}. */
    public int aqui() { return Lugares.mundo(p.level().dimension().location().toString()); }

    /** Para lo que no cabe en {@link #vivo} ni en {@link #lugares}, como un objeto guardado. De esta clase, se guarda. Menos de 1 KB. */
    public net.minecraft.nbt.CompoundTag aparte() { return Vivas.aparte(this); }

    /**
     * Lo que puso en ese paso de la receta, de a uno: una copia, con su nombre y sus encantamientos. Vacío si ese paso no era de
     * poner. Vale mientras trabaja y dentro de {@code sale}.
     */
    public ItemStack puesto(int paso) { return paso >= 0 && paso < puesto.length && puesto[paso] != null ? puesto[paso] : ItemStack.EMPTY; }

    /** Dónde está ahora eso mismo en el inventario: la casilla de donde salió, u otra con lo mismo; -1 si ya no lo lleva. */
    public int dondeQuedo(int paso) {
        ItemStack s = puesto(paso);
        if (s.isEmpty()) return -1;
        net.minecraft.world.entity.player.Inventory i = p.getInventory();
        if (ItemStack.isSameItemSameTags(i.getItem(casilla[paso]), s)) return casilla[paso];
        for (int k = 0; k < i.getContainerSize(); k++) if (ItemStack.isSameItemSameTags(i.getItem(k), s)) return k;
        return -1;
    }

    /** Saca una de eso mismo. Para lo que se pide con {@code "cuantos": 0} y la clase gasta en {@code sale}. Falso si ya no la lleva. */
    public boolean gasta(int paso) {
        if (p.getAbilities().instabuild) return !puesto(paso).isEmpty();
        int k = dondeQuedo(paso);
        if (k >= 0) p.getInventory().removeItem(k, 1);
        return k >= 0;
    }

    /** Está a medio hacer algo de su oficio. */
    public boolean trabaja() { return trabajo != null; }
    /** Por qué paso va, desde 0; -1 si no trabaja. */
    public int paso() { return trabajo == null ? -1 : trabajo.paso(); }
    /** El nombre de la receta que está haciendo, o nulo. */
    @Nullable public String receta() { return trabajo == null ? null : trabajo.receta.nombre; }
    /** El bloque donde trabaja, o nulo. */
    @Nullable public BlockPos lugar() { return taller; }

    // ---------------------------------------------------------------- mirar

    /** El enemigo que mira, o el más cercano al centro de la mira. Nunca un jugador, un aldeano ni una mascota. */
    @Nullable
    public LivingEntity enemigoEnMira(double alcance) {
        LivingEntity q = com.codecinis.soberano.Soberano.apuntado(p, alcance);
        return enemigo(q) ? q : null;
    }

    public boolean enemigo(@Nullable net.minecraft.world.entity.Entity q) { return com.codecinis.maestro.Maestro.enemigo(q, p); }

    /** Los enemigos a esa distancia de ese punto. Hasta 8 bloques y 12 enemigos. */
    public List<LivingEntity> enemigosCerca(Vec3 de, double radio) {
        double r = Math.min(8, radio);
        List<LivingEntity> l = p.level().getEntitiesOfClass(LivingEntity.class, new AABB(de, de).inflate(r), q -> enemigo(q) && q.distanceToSqr(de) <= (r + 1) * (r + 1));
        return l.size() > 12 ? l.subList(0, 12) : l;
    }

    /** Lo que mira: un ser, un bloque o nada. */
    public HitResult mira(double alcance) {
        HitResult b = p.pick(alcance, 1, false);
        Vec3 a = p.getEyePosition(), v = p.getViewVector(1);
        double hasta = b.getType() == HitResult.Type.MISS ? alcance : b.getLocation().distanceTo(a);
        EntityHitResult e = ProjectileUtil.getEntityHitResult(p, a, a.add(v.scale(hasta)), p.getBoundingBox().expandTowards(v.scale(hasta)).inflate(1),
                q -> q instanceof LivingEntity && q.isPickable() && !q.isSpectator(), hasta * hasta);
        return e != null ? e : b;
    }

    /** La luz donde está, de 0 a 15, contando si es de noche. */
    public int luz() { return p.level().getMaxLocalRawBrightness(p.blockPosition()); }

    // ---------------------------------------------------------------- hacer

    /** Hiere, solo si es enemigo. */
    public boolean hiere(LivingEntity q, float dano) { return enemigo(q) && q.hurt(p.damageSources().playerAttack(p), dano); }

    /** Cura a quien sea, y cuenta como {@link Hecho#CURA} si es otro. */
    public void cura(LivingEntity q, float cuanto) {
        q.heal(cuanto);
        if (q != p) avisa(Hecho.CURA, Math.round(cuanto), q);
    }

    /** Deja al enemigo, o al compañero con RESPALDADO, en ese estado: otro jugador lo completa con su golpe. */
    public void deja(LivingEntity q, Estado e, int ticks) { Estados.deja(this, q, e, ticks); }

    /** Muestra el gesto con ese número de su dibujo, sobre el jugador. De 1 a 15. */
    public void gesto(int cual) { RedViva.gesto(p, cual, null); }

    /** Lo mismo, en un lugar del mundo. */
    public void gesto(int cual, Vec3 donde) { RedViva.gesto(p, cual, donde); }

    public void suena(SoundEvent s, float volumen, float tono) { p.level().playSound(null, p.blockPosition(), s, SoundSource.PLAYERS, volumen * com.codecinis.sonido.Momentos.fuerza(this), tono); }

    /** Un renglón sobre la barra: solo para lo que no se entiende mirando. */
    public void di(String clave, Object... con) { p.displayClientMessage(Component.translatable(clave, con), true); }

    public void brazo() { p.swing(InteractionHand.MAIN_HAND, true); }

    // ---------------------------------------------------------------- el tiempo

    /** Si ya pasó esa espera; si pasó, empieza otra. {@code cual} de 0 a 9, a gusto de la clase. */
    public boolean lista(int cual, int ticks) {
        if (falta(cual) > 0) return false;
        espera[cual] = ahora() + ticks;
        return true;
    }

    /** Ticks que le faltan a esa espera. */
    public int falta(int cual) { return (int) Mth.clamp(espera[cual] - ahora(), 0, 72000); }

    void sinEspera(int cual) { espera[cual] = 0; }

    /**
     * Hace algo una vez, dentro de unos ticks. Si antes muere, cambia de mundo o deja la clase, no pasa. <b>Falso si ya hay 48
     * esperando:</b> entonces tampoco va a pasar, y si puso algo en el mundo hay que recogerlo ahí mismo. Para lo que se llama a sí
     * mismo está {@link #cada}.
     */
    public boolean despues(int ticks, Runnable que) { return cupo(agenda.despues(ahora(), ticks, que), "despues"); }

    /**
     * Hace algo cada tantos ticks, hasta que devuelva falso. Va por nombre: pedirla otra vez no la duplica, solo cambia lo que hace,
     * así que no hace falta llevar la cuenta de si ya corre. No ocupa lugar en {@link #despues}. Se corta al morir, cambiar de mundo
     * o dejar la clase; se vuelve a pedir en {@code muda} si hace falta. Hasta 16 nombres; falso si no cabe.
     */
    public boolean cada(String nombre, int ticks, java.util.function.BooleanSupplier que) { return cupo(agenda.cada(ahora(), nombre, ticks, que), nombre); }

    /** Si eso se está repitiendo. */
    public boolean corre(String nombre) { return agenda.corre(nombre); }

    /** Deja de repetirlo. */
    public void corta(String nombre) { agenda.corta(nombre); }

    /** Nada se bota en silencio: la primera vez queda escrito en el registro. */
    private boolean cupo(boolean cabe, String que) {
        if (!cabe && !avisado) {
            avisado = true;
            com.mojang.logging.LogUtils.getLogger().warn("Code Cinis: {} dejó demasiado para después y no cupo ({})", clase.nombre, que);
        }
        return cabe;
    }

    void olvidaTareas() { agenda.olvida(); }

    void tick() {
        if (trabajo != null && aprieta != 0) Oficio.traza(this);
        agenda.tick(ahora());
    }

    // ---------------------------------------------------------------- contar

    /** Pasó algo. La base avisa casi todo sola; la clase, solo lo que cuenta ella: PROPIO_A, PROPIO_B. */
    public void avisa(Hecho h, int cuanto, @Nullable Object con) {
        if (trabajo != null) {
            Oficio.hecho(this, h);
        }
        int piden = Niveles.hechos(clase.nombre);
        // Puede ser justo el que faltaba, aunque a la clase no le interese: por eso se mira antes de descartarlo.
        if (vivo.vive(h) && !clase.reglas().quiere(h) && vivo.sube(clase.reglas(), piden)) Vivas.crecio(this);
        if (!clase.reglas().quiere(h) || (dentro & h.bit) != 0) return;
        dentro |= h.bit;
        try {
            if (vivo.hecho(clase.reglas(), h, piden)) Vivas.crecio(this);
            clase.hecho(this, h, cuanto, con);
        } finally {
            dentro &= ~h.bit;
        }
        Vivas.alDia(this);
    }

    /** Le cambia el ánimo por unos segundos. */
    public void anima(int cual, int segundos) { vivo.anima(cual, segundos); }
}
