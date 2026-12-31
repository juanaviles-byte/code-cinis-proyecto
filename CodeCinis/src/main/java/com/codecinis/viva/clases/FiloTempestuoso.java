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
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterials;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TieredItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightningRodBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Descarga. Su hoja late con la hora del juego: el golpe que cae en el latido carga, y el que no, pierde. La carga vive tres
 * segundos: o la suelta, o lo muerde. Nunca enciende fuego.
 */
public final class FiloTempestuoso extends ClaseViva {
    public static final boolean ENCENDIDA = true;
    private static final String T = "codecinis.viva.filo_tempestuoso.";
    private static final int AL_PULSO = 1, ACELERADA = 2, DESBOCADA = 3;
    private static final int G_LATE = 1, G_ACIERTA = 2, G_LINEA = 3, G_SALTA = 4, G_MUERDE = 5, G_GUARDA = 6;
    private static final int E_DESCARGA = 0, E_NUDO = 1, E_ANUNCIA = 2;
    /** Se guardan: su mejor racha y el último día en que usó el nudo. */
    private static final int MEJOR = 0, DIA = 1;
    /** Lugares: un metal que guarda carga; el dato es cuánta. */
    private static final int METAL = 1;
    private static final int TOPE = 8, VIVE = 60, NUDO = 1, REDONDO = 2;
    private static final String COSA = "codecinis_nudo";

    private static final class Suyo {
        int carga, racha;
        long gano, pelea;
        boolean retiene;
        final List<LivingEntity> tocados = new ArrayList<>();
    }

    public FiloTempestuoso() { super(13, "filo_tempestuoso"); }

    @Override public boolean encendida() { return ENCENDIDA; }

    @Override
    protected Reglas comoEs() {
        return new Reglas()
                .crece(1, Hecho.PROPIO_B, 8)                                    // PROPIO_B: una descarga con tres o más de carga
                .crece(2, Hecho.PROPIO_B, 45).crece(2, Hecho.HACE, 2)
                .crece(3, Hecho.VENCE, 150).crece(3, Hecho.HACE, 6)
                .crece(4, Hecho.PROPIO_B, 260).crece(4, Hecho.HACE, 12)
                .oye(Hecho.BLOQUEA);
    }

    @Override public Set<Estado> completaMejor() { return EnumSet.of(Estado.IMPREGNADO, Estado.SUJETO); }
    @Override public boolean taller(BlockState s) { return s.is(Blocks.LIGHTNING_ROD); }
    @Override public void entra(Portador j) { j.suyo = new Suyo(); }
    @Override public void sale(Portador j) { j.suyo = null; }
    @Override public void muda(Portador j) { j.suyo = new Suyo(); }

    private static Suyo s(Portador j) { return (Suyo) j.suyo; }

    /** No se pudo, y ya dijo por qué. Con {@code false}, en cambio, lo dice la base. */
    private static boolean no(Portador j, String que) {
        j.di(T + que);
        j.brazo();
        j.suena(SoundEvents.DISPENSER_FAIL, .35F, 1.5F);
        return true;
    }

    // ---------------------------------------------------------------- el pulso

    /** Cada cuánto late: más seguido con tormenta o acelerada. */
    private static int vuelta(Portador j) { return j.vivo.animo() == ACELERADA || j.mundo().isThundering() ? 14 : 20; }

    /** Cuántos ticks faltan para el próximo latido, o cuántos pasaron: el más corto. */
    private static int lejosDelLatido(Portador j) {
        int v = vuelta(j), f = (int) (j.ahora() % v);
        return Math.min(f, v - f);
    }

    /** Siete ticks de ventana, por el retraso del mando y del televisor. */
    private static boolean enElLatido(Portador j) { return lejosDelLatido(j) <= 3; }

    /** Mientras pelea, cada latido se ve en el arma y se oye. */
    private void pelea(Portador j) {
        Suyo s = s(j);
        s.pelea = j.ahora() + 120;
        j.cada("late", 1, () -> late(j, s));
    }

    /** Cada tick y solo peleando: una cuenta, y en el latido, lo que se ve y se oye. */
    private boolean late(Portador j, Suyo s) {
        if (j.suyo != s || s.pelea <= j.ahora()) return false;
        if (j.ahora() % vuelta(j) == 0) {
            j.gesto(G_LATE);
            j.suena(SoundEvents.NOTE_BLOCK_BASEDRUM.value(), .45F, .9F + .1F * s.carga);
            if (s.carga > 0 && j.ahora() - s.gano > VIVE && !s.retiene) muerde(j, s);
        }
        return true;
    }

    /** Lo que no se suelta le pega a él. Nunca lo mata. */
    private static void muerde(Portador j, Suyo s) {
        int c = s.carga;
        s.carga = s.racha = 0;
        s.tocados.clear();
        if (redondo(j)) return;
        if (c >= 3 && j.p.getHealth() > 4) j.p.hurt(j.p.damageSources().magic(), 1 + c / 4);
        j.gesto(G_MUERDE);
        j.suena(SoundEvents.FIRE_EXTINGUISH, .5F, 1.8F);
        j.di(T + "se_fue");
    }

    private static void suma(Portador j, int n) {
        Suyo s = s(j);
        s.carga = Math.max(0, Math.min(TOPE, s.carga + n));
        s.gano = j.ahora();
    }

    /** El rayo redondo, en la otra mano, no deja que la carga lo muerda. */
    private static boolean redondo(Portador j) { return cosa(j.p.getOffhandItem()) == REDONDO; }
    private static int cosa(ItemStack s) { return s.hasTag() ? s.getTag().getInt(COSA) : 0; }

    // ---------------------------------------------------------------- pelear

    @Override
    public boolean golpe(Portador j) {
        LivingEntity q = j.enemigoEnMira(3.3);
        pelea(j);
        if (q == null) {
            j.suena(SoundEvents.PLAYER_ATTACK_WEAK, .5F, 1.2F);
            return true;
        }
        Suyo s = s(j);
        boolean bien = enElLatido(j);
        int dia = com.codecinis.memoria.Memoria.dia(j.mundo().getServer()) + 1;
        if (cosa(j.p.getOffhandItem()) == NUDO && j.vivo.propio(DIA) != dia) {
            // El nudo: el primer golpe del día sale cargado.
            j.vivo.propio(DIA, dia);
            suma(j, 4);
            j.di(T + "nudo");
        }
        if (!j.hiere(q, j.n("golpe", 6) * (bien ? 1 + .06F * s.carga : .75F))) return false;
        if (!s.tocados.contains(q)) s.tocados.add(q);
        if (!bien) {
            s.racha = 0;
            s.carga = Math.max(0, s.carga - 1);
            j.suena(SoundEvents.CHAIN_HIT, 1, .6F);
            if (j.lista(E_ANUNCIA, 60)) j.di(T + "a_destiempo");
            return true;
        }
        suma(j, 1);
        s.racha++;
        if (s.racha > j.vivo.propio(MEJOR)) j.vivo.propio(MEJOR, s.racha);
        j.gesto(G_ACIERTA, q.position());
        j.suena(SoundEvents.NOTE_BLOCK_BELL.value(), .8F, .7F + .12F * s.carga);
        j.anima(s.racha >= 5 ? ACELERADA : AL_PULSO, 6);
        if (s.racha == TOPE && j.vivo.rango() >= 4) aLaVez(j, s);
        return true;
    }

    /** En Ceniza Eterna: ocho aciertos, y el golpe ocurre en todos los que tocó, a la vez. */
    private static void aLaVez(Portador j, Suyo s) {
        for (LivingEntity q : s.tocados) if (q.isAlive() && q.level() == j.p.level() && q.distanceToSqr(j.p) < 32 * 32) pega(j, q, j.n("especial", 6) + s.carga);
        s.tocados.clear();
        s.racha = 0;
    }

    private static void pega(Portador j, LivingEntity q, float d) {
        q.invulnerableTime = 0;
        j.hiere(q, d);
        j.mundo().sendParticles(ParticleTypes.ELECTRIC_SPARK, q.getX(), q.getY() + q.getBbHeight() * .6, q.getZ(), 14, .3, .4, .3, .1);
    }

    private static void hilo(Portador j, Vec3 a, Vec3 b) {
        int n = (int) Math.min(24, a.distanceTo(b) * 3);
        for (int i = 0; i <= n; i++) {
            Vec3 v = a.lerp(b, n == 0 ? 0 : i / (double) n);
            j.mundo().sendParticles(ParticleTypes.ELECTRIC_SPARK, v.x, v.y, v.z, 1, .08, .08, .08, 0);
        }
    }

    /** Lleva la hoja atrás y retiene. */
    @Override
    public boolean especial(Portador j) {
        pelea(j);
        s(j).retiene = true;
        j.suena(SoundEvents.TRIDENT_RETURN, .8F, .7F);
        j.di(T + "suelta_en_el_latido");
        return true;
    }

    @Override
    public void sostiene(Portador j, int ticks) {
        Suyo s = s(j);
        if (!s.retiene) return;
        pelea(j);
        if (ticks <= 70) return;
        // Aguantó demasiado: calambre.
        s.retiene = false;
        j.anima(DESBOCADA, 6);
        s.carga = Math.max(s.carga, 4);
        muerde(j, s);
        j.di(T + "calambre");
    }

    /** Soltar en un latido la dispara entera, en línea. */
    @Override
    public void suelta(Portador j, int ticks) {
        Suyo s = s(j);
        if (!s.retiene) return;
        s.retiene = false;
        boolean bien = enElLatido(j);
        Vec3 a = j.p.getEyePosition().add(0, -.4, 0), f = j.p.getViewVector(1);
        int c = s.carga;
        float d = (j.n("especial", 6) + j.n("por_carga", 1.4F) * c) * (bien ? 1 : .55F);
        double largo = bien ? 9 : 5;
        int n = 0;
        for (LivingEntity q : j.mundo().getEntitiesOfClass(LivingEntity.class, j.p.getBoundingBox().expandTowards(f.scale(largo)).inflate(1), j::enemigo)) {
            Vec3 v = q.getBoundingBox().getCenter().subtract(a);
            double t = v.dot(f);
            if (t < 0 || t > largo || v.subtract(f.scale(t)).lengthSqr() > 1.4 + q.getBbWidth() || n++ >= 8) continue;
            pega(j, q, d);
            if (bien) j.deja(q, Estado.QUEBRADO, 100);
        }
        hilo(j, a, a.add(f.scale(largo)));
        j.gesto(G_LINEA);
        j.suena(bien ? SoundEvents.TRIDENT_THUNDER : SoundEvents.CHAIN_BREAK, bien ? .5F : 1, bien ? 1.7F : .7F);
        if (!bien) j.di(T + "solto_tarde");
        gasta(j, c, n > 0);
    }

    private static void gasta(Portador j, int c, boolean dio) {
        Suyo s = s(j);
        s.carga = 0;
        s.tocados.clear();
        if (dio && c >= 3) j.avisa(Hecho.PROPIO_B, 1, null);
    }

    /** Lleva hierro, oro o malla, o está mojado: por ahí salta. */
    private static boolean conduce(LivingEntity q) {
        if (q.isInWaterOrRain()) return true;
        for (ItemStack s : q.getAllSlots()) {
            if (s.getItem() instanceof ArmorItem a && (a.getMaterial() == ArmorMaterials.IRON || a.getMaterial() == ArmorMaterials.GOLD || a.getMaterial() == ArmorMaterials.CHAIN)) return true;
            if (s.getItem() instanceof TieredItem i && (i.getTier() == Tiers.IRON || i.getTier() == Tiers.GOLD)) return true;
        }
        return false;
    }

    /** Descarga ahora, con lo que haya, y salta por el metal y lo mojado. */
    @Override
    public boolean alEnemigo(Portador j, LivingEntity q) {
        Suyo s = s(j);
        if (s.carga == 0) return false;
        if (q.distanceToSqr(j.p) > 100) return no(j, "lejos");
        if (!j.lista(E_DESCARGA, (int) j.n("descarga_cada", 20))) return no(j, "espera");
        int c = s.carga;
        float d = 2 + j.n("por_carga", 1.4F) * c;
        hilo(j, j.p.getEyePosition().add(0, -.4, 0), q.getBoundingBox().getCenter());
        pega(j, q, d);
        j.deja(q, Estado.QUEBRADO, 100);
        j.gesto(G_SALTA, q.position());
        int salta = salta(j, q, d * .6F, 3);
        j.suena(SoundEvents.TRIDENT_THUNDER, .35F, 1.9F);
        gasta(j, c, true);
        // En Corona, si termina en metal, un poco vuelve a la hoja.
        if (j.vivo.rango() >= 3 && (salta > 0 || conduce(q))) suma(j, 2);
        return true;
    }

    /** De uno en otro, solo entre los que conducen. Devuelve cuántos. */
    private static int salta(Portador j, LivingEntity de, float d, int cuantos) {
        List<LivingEntity> ya = new ArrayList<>(List.of(de));
        LivingEntity a = de;
        for (int i = 0; i < cuantos; i++) {
            LivingEntity b = null;
            for (LivingEntity q : j.enemigosCerca(a.position(), 5)) if (!ya.contains(q) && conduce(q) && (b == null || q.distanceToSqr(a) < b.distanceToSqr(a))) b = q;
            if (b == null) break;
            hilo(j, a.getBoundingBox().getCenter(), b.getBoundingBox().getCenter());
            pega(j, b, d);
            ya.add(b);
            a = b;
        }
        return ya.size() - 1;
    }

    // ---------------------------------------------------------------- el metal

    private static boolean metal(BlockState s) {
        return s.getSoundType() == SoundType.METAL || s.getSoundType() == SoundType.COPPER || s.getSoundType() == SoundType.CHAIN || s.is(BlockTags.ANVIL) || s.getSoundType() == SoundType.ANVIL;
    }

    /** Recoge la carga que un metal guarda. */
    @Override
    public boolean alBloque(Portador j, BlockPos b, BlockState s, Direction cara) {
        if (taller(s) && j.p.isShiftKeyDown()) return no(j, "oficio.pide");
        if (!metal(s)) return false;
        Lugar x = j.lugares.en(b.asLong(), j.aqui());
        if (x == null || x.tipo() != METAL) {
            // Con tormenta, cualquier pararrayos le presta un poco.
            if (!(s.getBlock() instanceof LightningRodBlock) || !j.mundo().isThundering()) return no(j, "metal_vacio");
            if (!j.lista(E_NUDO, 200)) return no(j, "espera");
            suma(j, 3);
        } else {
            j.lugares.quita(x);
            suma(j, x.dato());
        }
        pelea(j);
        hilo(j, Vec3.atCenterOf(b), j.p.getEyePosition().add(0, -.5, 0));
        j.gesto(G_GUARDA, Vec3.atBottomCenterOf(b.relative(cara)));
        j.suena(SoundEvents.COPPER_HIT, 1, 1.6F);
        j.di(T + "carga", s(j).carga);
        return true;
    }

    /** Escucha su pulso: empieza a latir y dice cuánta carga lleva. */
    @Override
    public boolean alAire(Portador j) {
        pelea(j);
        j.di(T + "carga", s(j).carga);
        return true;
    }

    /** Descarga al suelo, sin daño, para no morderse. */
    @Override
    public boolean cambia(Portador j) {
        Suyo s = s(j);
        if (s.carga == 0) return no(j, "cambia.falta");
        s.carga = 0;
        j.gesto(G_GUARDA, j.p.position());
        j.suena(SoundEvents.CHAIN_FALL, 1, 1.4F);
        return true;
    }

    @Override
    public boolean ordena(Portador j) {
        j.di(T + "mejor", j.vivo.propio(MEJOR));
        return true;
    }

    @Override
    public boolean puede(Portador j, Boton b, Boton.Mira m) {
        if (b == Boton.L2 && m == Boton.Mira.ENEMIGO) return s(j).carga > 0 && j.falta(E_DESCARGA) == 0;
        if (b == Boton.L2 && m == Boton.Mira.BLOQUE) return metal(j.mundo().getBlockState(mirado(j)));
        if (b == Boton.L2 && m == Boton.Mira.ALIADO) return false;
        if (b == Boton.CAMBIA) return s(j).carga > 0;
        if (b == Boton.CONJURO_B) return metal(j.mundo().getBlockState(mirado(j)));
        return super.puede(j, b, m);
    }

    private static BlockPos mirado(Portador j) {
        HitResult h = j.p.pick(16, 1, false);
        return h instanceof BlockHitResult r && h.getType() == HitResult.Type.BLOCK ? r.getBlockPos() : BlockPos.containing(h.getLocation());
    }

    // ---------------------------------------------------------------- vivir

    @Override
    public void segundo(Portador j) {
        // Si alguien lo persigue de cerca, la hoja despierta antes del primer golpe.
        Suyo s = s(j);
        if (!j.corre("late") && j.p.getLastHurtByMob() != null && j.p.tickCount - j.p.getLastHurtByMobTimestamp() < 40) pelea(j);
    }

    @Override
    public void hecho(Portador j, Hecho h, int cuanto, @Nullable Object con) {
        // Desde Fragua, bloquear en el latido también carga.
        if (h != Hecho.BLOQUEA || j.vivo.rango() < 2 || !enElLatido(j)) return;
        suma(j, 2);
        pelea(j);
        j.gesto(G_ACIERTA, j.p.position());
        j.suena(SoundEvents.NOTE_BLOCK_BELL.value(), .8F, 1.6F);
    }

    /** Salta sola al metal más cercano que tenga delante. */
    @Override
    public boolean decide(Portador j) {
        BlockPos b = mirado(j);
        if (!metal(j.mundo().getBlockState(b)) || b.distSqr(j.p.blockPosition()) > 36) return false;
        hilo(j, j.p.getEyePosition().add(0, -.5, 0), Vec3.atCenterOf(b));
        j.suena(SoundEvents.COPPER_HIT, .8F, 1.9F);
        return true;
    }

    // ---------------------------------------------------------------- pescar rayos

    @Override
    public ItemStack sale(Portador j, Receta r, int calidad, ItemStack que) {
        boolean tormenta = j.mundo().isThundering();
        boolean redondo = calidad == 2 && j.p.getRandom().nextInt(100) < (tormenta ? 25 : 6);
        if (calidad == 0) j.p.knockback(.8, j.p.getForward().x, j.p.getForward().z);
        j.suena(SoundEvents.TRIDENT_THUNDER, .6F, 1.4F);
        BlockPos b = mirado(j);
        hilo(j, Vec3.atCenterOf(b).add(0, 3, 0), Vec3.atCenterOf(b));
        que.getOrCreateTag().putInt(COSA, redondo ? REDONDO : NUDO);
        String c = "codecinis.cosa." + (redondo ? "rayo_redondo" : "nudo_de_cobre");
        que.setHoverName(Component.translatable(c).withStyle(e -> e.withItalic(false)));
        ListTag l = new ListTag();
        l.add(StringTag.valueOf(Component.Serializer.toJson(Component.translatable(c + ".hace").withStyle(e -> e.withItalic(false).withColor(0xE8B878)))));
        que.getOrCreateTagElement("display").put("Lore", l);
        return que;
    }

    // ---------------------------------------------------------------- sus dos conjuros

    @Override
    protected Conjuro[] conjuros() {
        return new Conjuro[] {
            new Conjuro("arco", 120, this::arco, j -> j.enemigoEnMira(16) != null),
            new Conjuro("guardarrayos", 60, this::guarda, null)
        };
    }

    /** Al que mira, y de ahí entre los que lleven metal. */
    private boolean arco(Portador j, int fuerza) {
        LivingEntity q = j.enemigoEnMira(16);
        if (q == null) return false;
        float d = j.n("arco", 5) + 2 * fuerza;
        hilo(j, j.p.getEyePosition().add(0, -.4, 0), q.getBoundingBox().getCenter());
        pega(j, q, conduce(q) ? d * 1.4F : d);
        j.gesto(G_SALTA, q.position());
        salta(j, q, d, 5);
        j.suena(SoundEvents.TRIDENT_THUNDER, .4F, 1.8F);
        return true;
    }

    /** Deja en un metal la carga que lleva y un poco más. Tocarlo con L2 la devuelve. */
    private boolean guarda(Portador j, int fuerza) {
        BlockPos b = mirado(j);
        if (!metal(j.mundo().getBlockState(b))) return false;
        for (Lugar x : j.lugares.de(METAL)) if (j.lugares.de(METAL).size() >= 3) { j.lugares.quita(x); break; }
        int c = Math.min(TOPE, s(j).carga + 1 + fuerza + (j.mundo().isThundering() ? 2 : 0));
        if (!j.recuerda(b, METAL, c)) return false;
        s(j).carga = 0;
        hilo(j, j.p.getEyePosition().add(0, -.4, 0), Vec3.atCenterOf(b));
        j.gesto(G_GUARDA, Vec3.atBottomCenterOf(b.above()));
        j.suena(SoundEvents.COPPER_PLACE, 1, .7F);
        j.di(T + "guardo", c);
        return true;
    }
}
