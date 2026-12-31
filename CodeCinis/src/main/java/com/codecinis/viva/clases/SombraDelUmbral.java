package com.codecinis.viva.clases;

import com.codecinis.core.viva.Hecho;
import com.codecinis.core.viva.Lugares;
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
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Se hace olvidar. La penumbra se junta a oscuras y en silencio, y se gasta entera en una puñalada por la espalda. Lo que esconde
 * en un hueco se guarda de verdad, con todo lo que tenga, y vuelve siempre.
 *
 * <p>Modo: cuánta penumbra lleva, de 0 a 3, para el dibujo. Guarda: 0 la mejor noche sin ser visto, en segundos. Lugares: tipo 1, un
 * escondrijo; el objeto va en {@code aparte()}, con la posición por nombre.
 */
public final class SombraDelUmbral extends ClaseViva {
    public static final boolean ENCENDIDA = true;
    private static final int ARRIMADA = 1, ESPANTADA = 2, CELOSA = 3;
    private static final int NOCHE = 0;
    private static final int E_OJOS = 0, E_DA = 1, E_ESPANTA = 2, E_SALVA = 3;
    private static final int G_CORTE = 1, G_HONDA = 2, G_CUBRE = 3, G_SILUETA = 4, G_OJOS = 5, G_ESPANTO = 6, G_HUECO = 7, G_APAGON = 8;
    /** Segundos de juego en un día: lo que tarda algo en olvidarse. */
    static final int DIA = 1200;
    private static final String OLVIDADA = "codecinis_olvidada";

    private static final class Suyo {
        int penumbra, noche;
        long doblez, oscuro, olvidanHasta;
        final List<LivingEntity> olvidan = new ArrayList<>(4);
        // En su oficio: qué va a esconder y dónde.
        @Nullable ItemStack cosa;
        @Nullable BlockPos hueco;
    }

    public SombraDelUmbral() { super(8, "sombra_del_umbral"); }

    @Override public boolean encendida() { return ENCENDIDA; }

    @Override
    protected Reglas comoEs() {
        return new Reglas()
                .crece(1, Hecho.PROPIO_A, 5).crece(1, Hecho.VENCE, 6)
                .crece(2, Hecho.PROPIO_A, 30).crece(2, Hecho.HACE, 2)
                .crece(3, Hecho.VENCE, 110).crece(3, Hecho.HACE, 5)
                .crece(4, Hecho.PROPIO_A, 200).crece(4, Hecho.HACE, 10)
                .oye(Hecho.RECIBE, Hecho.CORRE, Hecho.QUIETO, Hecho.COME, Hecho.MUERE);
    }

    @Override public Set<Estado> completaMejor() { return EnumSet.of(Estado.DISTRAIDO, Estado.SENALADO); }
    @Override public boolean taller(BlockState s) { return !s.isAir() && !s.hasBlockEntity() && s.isCollisionShapeFullBlock(EmptyBlockGetter.INSTANCE, BlockPos.ZERO); }
    @Override public void entra(Portador j) { j.suyo = new Suyo(); pinta(j); }
    @Override public void sale(Portador j) { j.suyo = new Suyo(); }
    @Override public void muda(Portador j) { j.suyo = new Suyo(); pinta(j); }
    private static Suyo s(Portador j) { return (Suyo) j.suyo; }

    /** Lo preciso va un tick después: así queda sobre lo general que ya escribe la base. */
    private boolean falta(Portador j, String que) {
        j.despues(1, () -> dice(j, "no." + que));
        return false;
    }

    private void dice(Portador j, String que, Object... con) { j.di("codecinis.viva." + nombre + "." + que, con); }

    // ---------------------------------------------------------------- la penumbra

    private static boolean oscuro(Portador j) { return j.ahora() < s(j).oscuro || j.luz() <= 7; }

    private static void suma(Portador j, int n) {
        Suyo s = s(j);
        s.penumbra = Math.max(0, Math.min(100, s.penumbra + n));
        pinta(j);
    }

    private static void pinta(Portador j) { j.vivo.modo(s(j).penumbra >= 90 ? 3 : (s(j).penumbra + 10) / 40); }

    private static void espanta(Portador j, int cuanto) {
        // Quien pasó cinco minutos de noche sin ser visto ya no se espanta tanto.
        suma(j, j.vivo.propio(NOCHE) >= 300 ? -cuanto / 2 : -cuanto);
        s(j).noche = 0;
        if (!j.lista(E_ESPANTA, 40)) return;
        j.anima(ESPANTADA, 4);
        j.gesto(G_ESPANTO);
    }

    /** Se le va de la cabeza por un rato. A los grandes, un segundo. */
    private static void olvida(Portador j, LivingEntity q, int ticks) {
        Suyo s = s(j);
        if (!(q instanceof Mob m)) return;
        m.setTarget(null);
        m.getNavigation().stop();
        if (!s.olvidan.contains(q) && s.olvidan.size() < 12) s.olvidan.add(q);
        s.olvidanHasta = j.ahora() + (q.getMaxHealth() >= 100 ? 20 : ticks);
        // El monstruo vuelve a buscar solo: hay que quitárselo de la cabeza mientras dure.
        j.cada("olvido", 1, () -> {
            for (LivingEntity x : s.olvidan) if (x.isAlive() && x instanceof Mob y && y.getTarget() == j.p) y.setTarget(null);
            if (j.ahora() < s.olvidanHasta && !s.olvidan.isEmpty()) return true;
            s.olvidan.clear();
            return false;
        });
    }

    /** No lo está mirando: le da la espalda, o atiende a otra cosa. */
    private static boolean deEspaldas(Portador j, LivingEntity q) {
        Vec3 a = j.p.position().subtract(q.position()).multiply(1, 0, 1).normalize();
        return q.getViewVector(1).multiply(1, 0, 1).normalize().dot(a) < -.2 || s(j).olvidan.contains(q) && j.ahora() < s(j).olvidanHasta;
    }

    private static boolean ya(Portador j, LivingEntity q, float dano) {
        q.invulnerableTime = 0;
        boolean dio = j.hiere(q, dano);
        q.invulnerableTime = Math.min(q.invulnerableTime, 10);
        return dio;
    }

    // ---------------------------------------------------------------- pelea

    @Override
    public boolean puede(Portador j, Boton b, Boton.Mira m) {
        if (j.trabaja()) ve(j);
        return switch (b) {
            case L2 -> switch (m) {
                case ENEMIGO -> j.falta(E_OJOS) == 0;
                case ALIADO -> s(j).penumbra >= 30 && j.falta(E_DA) == 0;
                default -> true;
            };
            case ORDENA -> s(j).penumbra >= 80;
            default -> super.puede(j, b, m);
        };
    }

    /** De frente es poca cosa; por la espalda gasta toda la penumbra y entra entera. */
    @Override
    public boolean golpe(Portador j) {
        LivingEntity q = j.enemigoEnMira(3.2);
        if (q == null) return j.enemigoEnMira(7) == null || falta(j, "cerca");
        Suyo s = s(j);
        float d = j.n("golpe", 5.5F);
        if (!deEspaldas(j, q)) {
            j.hiere(q, d * .8F);
            j.gesto(G_CORTE, q.position());
            j.suena(SoundEvents.PLAYER_ATTACK_WEAK, .8F, 1.3F);
            espanta(j, 25);
            return true;
        }
        boolean honda = s.penumbra >= 40;
        j.hiere(q, d * (1.15F + j.n("espalda", 1.6F) * s.penumbra / 100));
        j.gesto(honda ? G_HONDA : G_CORTE, q.position());
        j.suena(honda ? SoundEvents.PLAYER_ATTACK_CRIT : SoundEvents.PLAYER_ATTACK_WEAK, .9F, .7F);
        s.olvidan.remove(q);
        espanta(j, 100);
        if (!honda) return true;
        s.penumbra = 0;
        pinta(j);
        dice(j, "honda");
        j.avisa(Hecho.PROPIO_A, 1, null);
        // Fragua: el que no vio quién fue, culpa al que tenga al lado.
        if (j.vivo.rango() >= 2 && q instanceof Mob m && q.getMaxHealth() < 100) j.despues(2, () -> culpa(j, m));
        return true;
    }

    private static void culpa(Portador j, Mob m) {
        if (!m.isAlive()) return;
        for (LivingEntity x : j.enemigosCerca(m.position(), 6)) if (x != m) {
            m.setTarget(x);
            return;
        }
        olvida(j, m, 60);
    }

    /** Contiene la respiración: la penumbra sube mientras la sostiene. */
    @Override
    public boolean especial(Portador j) {
        suma(j, oscuro(j) ? 20 : 10);
        j.gesto(G_CUBRE);
        j.suena(SoundEvents.WOOL_STEP, 1, .5F);
        return true;
    }

    @Override
    public void sostiene(Portador j, int ticks) {
        suma(j, oscuro(j) ? 10 : 5);
        j.p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 8, 0, false, false));
        if (ticks % 20 < 5) j.gesto(G_CUBRE);
        if (s(j).penumbra >= 100 && ticks % 40 < 5) dice(j, "llena");
    }

    /** Al soltar, un paso corto hacia donde mira, y deja su silueta: a ella la miran. */
    @Override
    public void suelta(Portador j, int ticks) {
        Vec3 desde = j.p.position(), v = Vec3.directionFromRotation(0, j.p.getYRot()), hasta = desde;
        for (double k = .5; k <= 4; k += .5) {
            Vec3 x = desde.add(v.scale(k)).add(0, hasta.y - desde.y, 0);
            if (!j.mundo().noCollision(j.p, j.p.getBoundingBox().move(x.subtract(desde)))) {
                x = x.add(0, 1, 0);
                if (!j.mundo().noCollision(j.p, j.p.getBoundingBox().move(x.subtract(desde)))) break;
            }
            hasta = x;
        }
        if (hasta.distanceTo(desde) < .4) {
            dice(j, "no.paso");
            return;
        }
        j.gesto(G_SILUETA, desde);
        j.p.teleportTo(hasta.x, hasta.y, hasta.z);
        j.suena(SoundEvents.WOOL_FALL, 1, .6F);
        if (s(j).penumbra >= 50) for (LivingEntity q : j.enemigosCerca(desde, 8)) if (q instanceof Mob m && m.getTarget() == j.p) olvida(j, q, 50);
    }

    /** Le tapa los ojos: deja de existir para él. */
    @Override
    public boolean alEnemigo(Portador j, LivingEntity q) {
        if (!j.lista(E_OJOS, 100)) return false;
        olvida(j, q, 80 + s(j).penumbra / 2);
        q.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1, false, false));
        j.deja(q, Estado.DISTRAIDO, 100);
        j.gesto(G_OJOS, q.position().add(0, q.getEyeHeight(), 0));
        j.suena(SoundEvents.WOOL_PLACE, 1, .5F);
        dice(j, "te_olvido");
        return true;
    }

    /** Lo tapa con su penumbra. */
    @Override
    public boolean alAliado(Portador j, LivingEntity q) {
        if (s(j).penumbra < 30) return falta(j, "penumbra");
        if (!j.lista(E_DA, 160)) return false;
        suma(j, -30);
        q.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 100, 0, false, true));
        for (LivingEntity x : j.enemigosCerca(q.position(), 8)) if (x instanceof Mob m && m.getTarget() == q) m.setTarget(null);
        j.gesto(G_SILUETA, q.position());
        j.suena(SoundEvents.WOOL_PLACE, 1, .7F);
        return true;
    }

    /** Todos lo olvidan a la vez. Gasta la penumbra. */
    @Override
    public boolean ordena(Portador j) {
        if (s(j).penumbra < 80) return falta(j, "llenar");
        for (LivingEntity q : j.enemigosCerca(j.p.position(), j.vivo.rango() >= 4 ? 8 : 6)) olvida(j, q, 80);
        s(j).penumbra = 20;
        pinta(j);
        j.p.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 60, 0, false, false));
        j.gesto(G_SILUETA, j.p.position());
        j.suena(SoundEvents.SOUL_ESCAPE, .8F, .5F);
        dice(j, "todos_olvidan");
        return true;
    }

    @Override
    public boolean alAire(Portador j) {
        j.gesto(G_CUBRE);
        j.suena(SoundEvents.WOOL_STEP, .7F, .6F);
        if (j.vivo.animo() == CELOSA) dice(j, "pide"); else dice(j, "lleva", s(j).penumbra);
        return true;
    }

    // ---------------------------------------------------------------- lo que pasa

    @Override
    public void segundo(Portador j) {
        Suyo s = s(j);
        boolean o = oscuro(j), bajo = j.p.isShiftKeyDown();
        j.vivo.necesita(o ? -4 : 1);
        if (o && !j.p.isSprinting()) suma(j, bajo ? 10 : 4); else if (!o) suma(j, bajo ? 2 : -2);
        if (j.mundo().isNight() && ++s.noche > j.vivo.propio(NOCHE) && s.noche % 60 == 0) j.vivo.propio(NOCHE, s.noche);
        if (j.trabaja()) ve(j); else if (!j.lugares.vacio()) revisa(j);
    }

    @Override
    public void hecho(Portador j, Hecho h, int cuanto, @Nullable Object con) {
        Suyo s = s(j);
        switch (h) {
            case RECIBE -> {
                if (j.ahora() >= s.doblez) {
                    espanta(j, 40);
                    return;
                }
                // La silueta recibió el golpe en su lugar.
                s.doblez = 0;
                j.despues(1, () -> j.cura(j.p, cuanto));
                if (con instanceof LivingEntity q && j.enemigo(q)) {
                    olvida(j, q, 60);
                    j.deja(q, Estado.DISTRAIDO, 80);
                }
                j.gesto(G_SILUETA, alLado(j));
                j.suena(SoundEvents.WOOL_BREAK, 1, .6F);
                dice(j, "doblez");
            }
            case CORRE -> { if (!olvidado(j.p.getItemBySlot(EquipmentSlot.FEET))) espanta(j, 15); }
            case QUIETO -> {
                if (!oscuro(j)) return;
                suma(j, 8);
                if (j.vivo.animo() == 0) j.anima(ARRIMADA, 3);
            }
            case COME -> {
                if (!(con instanceof ItemStack x) || !olvidado(x)) return;
                suma(j, 100);
                j.p.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 200, 0, false, true));
                dice(j, "comio");
            }
            case MUERE -> j.suyo = new Suyo();
            default -> { }
        }
    }

    private static Vec3 alLado(Portador j) { return j.p.position().add(Vec3.directionFromRotation(0, j.p.getYRot() + 90)); }

    /** Lo tapa un segundo antes de que algo lo vea, si está callado. */
    @Override
    public boolean decide(Portador j) {
        if (j.vivo.animo() != ESPANTADA && j.falta(E_SALVA) == 0) for (LivingEntity q : j.enemigosCerca(j.p.position(), 8)) if (q instanceof Mob m && m.getTarget() == j.p) {
            j.lista(E_SALVA, 600);
            olvida(j, q, 60);
            j.gesto(G_CUBRE);
            dice(j, "te_tapo");
            return true;
        }
        j.gesto(j.vivo.animo() == CELOSA ? G_ESPANTO : G_CUBRE);
        if (j.vivo.animo() == CELOSA) dice(j, "pide");
        return true;
    }

    // ---------------------------------------------------------------- los escondrijos

    private static boolean olvidado(ItemStack s) { return s.getTag() != null && s.getTag().getBoolean(OLVIDADA); }
    /** Con el mundo: la misma posición en el Nether es otro escondrijo. */
    private static String clave(long pos, int mundo) { return "h" + Long.toHexString(pos) + "_" + Integer.toHexString(mundo); }

    /** Al terminar, la base ya olvidó el lugar y el objeto: se miran antes. */
    private static void ve(Portador j) {
        Suyo s = s(j);
        if (j.lugar() != null) s.hueco = j.lugar();
        if (j.paso() == 1 && !j.p.getMainHandItem().isEmpty()) s.cosa = j.p.getMainHandItem().copyWithCount(1);
    }

    /** Saca lo que escondió: al otro día, cambiado. Antes, solo agachado, e igual que estaba. */
    @Override
    public boolean alBloque(Portador j, BlockPos b, BlockState st, Direction cara) {
        Lugares.Lugar l = j.lugares.en(b.asLong(), j.aqui());
        if (l == null || l.tipo() != 1) {
            boolean o = oscuro(j);
            if (o) suma(j, 6);
            j.gesto(G_CUBRE);
            j.suena(st.getSoundType().getHitSound(), .4F, .6F);
            dice(j, o ? "lleva" : "mucha_luz", s(j).penumbra);
            return true;
        }
        int van = (int) (j.ahora() / 20) - l.hora();
        if (van < DIA && !j.p.isShiftKeyDown()) return falta(j, "todavia");
        ItemStack s = saca(j, l);
        if (s.isEmpty()) return falta(j, "vacio");
        if (van >= DIA) {
            s = cambia(s);
            dice(j, "olvidada");
            if (j.p.getRandom().nextInt(100) < 18) {
                Item[] r = {Items.STICK, Items.STONE_BUTTON, Items.PAPER, Items.GOLD_NUGGET, Items.STRING, Items.FEATHER, Items.FLOWER_POT, Items.BONE_MEAL};
                ItemStack x = new ItemStack(r[j.p.getRandom().nextInt(r.length)]);
                x.setHoverName(Component.translatable("codecinis.viva." + nombre + ".ajeno"));
                j.p.getInventory().placeItemBackInInventory(x);
                j.despues(40, () -> dice(j, "habia_algo"));
            }
        } else dice(j, "igual");
        j.p.getInventory().placeItemBackInInventory(s);
        j.gesto(G_HUECO, Vec3.atCenterOf(b));
        j.suena(SoundEvents.BARREL_OPEN, .5F, .6F);
        return true;
    }

    private static ItemStack saca(Portador j, Lugares.Lugar l) {
        CompoundTag t = j.aparte();
        ItemStack s = ItemStack.of(t.getCompound(clave(l.pos(), l.mundo())));
        t.remove(clave(l.pos(), l.mundo()));
        j.lugares.quita(l);
        return s;
    }

    /** Si alguien rompió el bloque, la cosa cae ahí mismo. Nunca se pierde. */
    private static void revisa(Portador j) {
        for (Lugares.Lugar l : j.lugares.de(1)) {
            BlockPos b = BlockPos.of(l.pos());
            if (l.mundo() != j.aqui() || b.distSqr(j.p.blockPosition()) > 2304 || !j.mundo().isLoaded(b) || !j.mundo().getBlockState(b).isAir()) continue;
            Block.popResource(j.mundo(), b, saca(j, l));
        }
    }

    /** Lo olvidado cambia, según qué era. */
    static ItemStack cambia(ItemStack s) {
        if (s.is(Items.ARROW)) {
            ItemStack x = PotionUtils.setPotion(new ItemStack(Items.TIPPED_ARROW), Potions.WEAKNESS);
            x.getOrCreateTag().putBoolean(OLVIDADA, true);
            return x;
        }
        // Lo gastado vuelve descansado; lo demás solo deja de hacer ruido.
        if (s.isDamageableItem()) s.setDamageValue(s.getDamageValue() / 2);
        if (!s.hasCustomHoverName()) s.setHoverName(Component.translatable("codecinis.viva.sombra_del_umbral.olvidado", s.getHoverName()));
        s.getOrCreateTag().putBoolean(OLVIDADA, true);
        return s;
    }

    /** Guarda la cosa de verdad, con todo lo que tenga. Si no se puede, vuelve la lana y nada cambió. */
    @Override
    public ItemStack sale(Portador j, Receta r, int calidad, ItemStack que) {
        Suyo s = s(j);
        ItemStack cosa = s.cosa;
        BlockPos b = s.hueco;
        s.cosa = null;
        s.hueco = null;
        int donde = -1;
        if (cosa != null) for (int i = 0; i < j.p.getInventory().getContainerSize() && donde < 0; i++) if (ItemStack.isSameItemSameTags(j.p.getInventory().getItem(i), cosa)) donde = i;
        String no = b == null || donde < 0 ? "cosa" : cosa.save(new CompoundTag()).toString().length() > 280 ? "pesada" : j.lugares.de(1).size() >= 3 ? "tres"
                : j.lugares.en(b.asLong(), j.aqui()) != null ? "ocupado" : j.luz() > 7 ? "luz" : null;
        if (no == null && !j.recuerda(b, 1, 0)) no = "tres";
        if (no != null) {
            falta(j, no);
            // Vuelve la lana que puso, de su color.
            ItemStack lana = j.puesto(2);
            return lana.isEmpty() ? que : lana;
        }
        j.aparte().put(clave(b.asLong(), j.aqui()), j.p.getInventory().removeItem(donde, 1).save(new CompoundTag()));
        j.gesto(G_HUECO, Vec3.atCenterOf(b));
        dice(j, "escondida");
        return ItemStack.EMPTY;
    }

    // ---------------------------------------------------------------- conjuros

    @Override
    protected Conjuro[] conjuros() {
        return new Conjuro[] {
            new Conjuro("doblez", 200, (j, fuerza) -> {
                s(j).doblez = j.ahora() + 160 + 80L * fuerza;
                j.gesto(G_SILUETA, alLado(j));
                j.suena(SoundEvents.WOOL_PLACE, 1, .5F);
                LivingEntity q = j.enemigoEnMira(12);
                if (q != null) {
                    ya(j, q, 2 + fuerza);
                    olvida(j, q, 30);
                    j.gesto(G_OJOS, q.position().add(0, q.getEyeHeight(), 0));
                }
                dice(j, "doblez_puesto");
                return true;
            }, j -> j.enemigoEnMira(12) != null),
            new Conjuro("apagon", 240, (j, fuerza) -> {
                int dura = 120 + 60 * fuerza;
                // La luz se la come solo para él: ninguna antorcha se apaga de verdad.
                s(j).oscuro = j.ahora() + dura;
                suma(j, 40 + 20 * fuerza);
                j.gesto(G_APAGON, j.p.position());
                j.suena(SoundEvents.CANDLE_EXTINGUISH, 1, .5F);
                j.suena(SoundEvents.SOUL_ESCAPE, .6F, .5F);
                j.mundo().sendParticles(ParticleTypes.SMOKE, j.p.getX(), j.p.getY() + 1, j.p.getZ(), 40, 2.5, 1, 2.5, 0);
                for (LivingEntity q : j.enemigosCerca(j.p.position(), 7)) {
                    olvida(j, q, 50);
                    q.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, dura, 0, false, false));
                }
                j.despues(dura, () -> { j.suena(SoundEvents.FIRECHARGE_USE, .4F, 1.6F); dice(j, "luz_vuelve"); });
                dice(j, "apagado");
                return true;
            }, null)
        };
    }
}
