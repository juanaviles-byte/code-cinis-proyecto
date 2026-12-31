package com.codecinis.viva.clases;

import com.codecinis.core.viva.Hecho;
import com.codecinis.core.viva.Receta;
import com.codecinis.core.viva.Reglas;
import com.codecinis.viva.Boton;
import com.codecinis.viva.ClaseViva;
import com.codecinis.viva.Conjuro;
import com.codecinis.viva.Estado;
import com.codecinis.viva.Portador;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.InfestedBlock;
import net.minecraft.world.level.block.TripWireBlock;
import net.minecraft.world.level.block.TripWireHookBlock;
import net.minecraft.world.level.block.TrappedChestBlock;
import net.minecraft.world.level.block.TntBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Desenmascara. Alumbra a uno sin soltarlo y junta hasta tres pruebas; después lo acusa. Con una sola, la linterna puede
 * equivocarse, y se achica de vergüenza. También calca paredes y le contestan.
 */
public final class InquisidorDelUmbral extends ClaseViva {
    public static final boolean ENCENDIDA = true;
    private static final String T = "codecinis.viva.inquisidor_del_umbral.";
    private static final int SOSPECHA = 1, CONVENCIDA = 2, AVERGONZADA = 3;
    private static final int G_GOLPE = 1, G_UNA = 2, G_DOS = 3, G_TRES = 4, G_HAZ = 5, G_ACUSA = 6, G_MAL = 7, G_HALLA = 8;
    /** Se guardan: casos armados; la especie de su acusado más difícil y su vida; dónde fue su peor error. */
    private static final int CASOS = 0, DIFICIL = 1, VIDA = 2, ERROR = 3;
    private static final int E_ENCANDILA = 0, E_ACUSA = 1, E_BUSCA = 2, E_MIRA = 3;
    /** Las preguntas del calco, en el orden de la cruceta. */
    private static final int HUECO = 0, GENERADOR = 1, TRAMPA = 2, MONSTRUOS = 3, LIQUIDO = 4;
    private static final int PASOS = 60;

    private static final class Suyo {
        @Nullable LivingEntity acusado;
        int pruebas, luz;
        long hasta, brillo;
        /** Por dónde caminó el último minuto. */
        final Vec3[] pasos = new Vec3[PASOS];
        int paso;
        boolean falsa;
    }

    public InquisidorDelUmbral() { super(12, "inquisidor_del_umbral"); }

    @Override public boolean encendida() { return ENCENDIDA; }

    @Override
    protected Reglas comoEs() {
        return new Reglas()
                .si(Hecho.DUERME, -100, 0, 1)
                .crece(1, Hecho.PROPIO_B, 5)                                    // PROPIO_B: acusó bien, con dos pruebas o más
                .crece(2, Hecho.PROPIO_B, 35).crece(2, Hecho.HACE, 3)
                .crece(3, Hecho.VENCE, 150).crece(3, Hecho.HACE, 9)
                .crece(4, Hecho.PROPIO_B, 220).crece(4, Hecho.HACE, 18);
    }

    @Override public Set<Estado> completaMejor() { return EnumSet.of(Estado.SENALADO, Estado.DISTRAIDO); }
    @Override public int modos() { return 5; }
    /** Cualquier bloque firme. Solo empieza con papel en la mano, así que agacharse sigue sirviendo para lo demás. */
    @Override public boolean taller(BlockState s) { return s.canOcclude() && !s.hasBlockEntity(); }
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

    private static int especie(LivingEntity q) { return EntityType.getKey(q.getType()).toString().hashCode() | 1; }

    /** Las pruebas que tiene contra ese, si no se enfriaron. */
    private static int pruebas(Portador j, LivingEntity q) {
        Suyo s = s(j);
        return s.acusado == q && s.hasta > j.ahora() ? s.pruebas : 0;
    }

    /** Uno de cada cinco engaña a la linterna. Siempre el mismo, para poder comprobarlo. Desde Fragua, la especie que ya le mintió no. */
    private static boolean engana(Portador j, LivingEntity q) {
        if (j.vivo.rango() >= 2 && especie(q) == j.vivo.propio(DIFICIL)) return false;
        return Math.floorMod(q.getUUID().hashCode() * 31 + 7, 5) == 0;
    }

    // ---------------------------------------------------------------- pelear

    /** Golpe con la linterna: encandila un instante y deja un brillo pegado, que junta pruebas el doble de rápido. */
    @Override
    public boolean golpe(Portador j) {
        LivingEntity q = j.enemigoEnMira(3.3);
        if (q == null) return alVacio(j);
        if (!j.hiere(q, j.n("golpe", 6))) return false;
        if (j.lista(E_ENCANDILA, 50)) {
            q.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 14, 5, false, false));
            j.mundo().sendParticles(ParticleTypes.FLASH, q.getX(), q.getEyeY(), q.getZ(), 1, 0, 0, 0, 0);
        }
        q.addEffect(new MobEffectInstance(MobEffects.GLOWING, 60, 0, false, false));
        Suyo s = s(j);
        if (s.acusado == null || s.acusado == q || s.hasta <= j.ahora()) {
            s.brillo = j.ahora() + 100;
            if (s.acusado != q) nuevo(s, q);
        }
        j.gesto(G_GOLPE, q.position());
        suena(j, SoundEvents.LANTERN_HIT, 1, .9F);
        return true;
    }

    private static void nuevo(Suyo s, @Nullable LivingEntity q) {
        s.acusado = q;
        s.pruebas = s.luz = 0;
    }

    /** Abre la tapa. El haz trabaja mientras siga apretado. */
    @Override
    public boolean especial(Portador j) {
        suena(j, SoundEvents.LANTERN_PLACE, 1, 1.4F);
        alumbra(j);
        return true;
    }

    @Override public void sostiene(Portador j, int ticks) { alumbra(j); }

    private void alumbra(Portador j) {
        Suyo s = s(j);
        LivingEntity q = j.enemigoEnMira(12);
        j.gesto(G_HAZ);
        if (q == null) return;
        if (q != s.acusado || s.hasta <= j.ahora() && s.pruebas > 0) {
            // Mover el haz a otro pierde lo juntado.
            if (s.pruebas > 0 && s.acusado != q && s.hasta > j.ahora()) j.di(T + "perdida");
            nuevo(s, q);
            s.brillo = 0;
        }
        s.hasta = j.ahora() + 200;
        if (j.vivo.rango() >= 4) q.removeEffect(MobEffects.INVISIBILITY);
        q.addEffect(new MobEffectInstance(MobEffects.GLOWING, 20, 0, false, false));
        if (s.pruebas >= 3) return;
        s.luz += (s.brillo > j.ahora() ? 2 : 1) * (j.vivo.animo() == AVERGONZADA ? 1 : 2);
        if (s.luz < 6) return;
        s.luz = 0;
        s.pruebas++;
        j.gesto(G_UNA + s.pruebas - 1, q.position());
        suena(j, SoundEvents.NOTE_BLOCK_CHIME.value(), 1, .8F + .3F * s.pruebas);
        if (s.pruebas == 1 && engana(j, q)) {
            suena(j, SoundEvents.CANDLE_EXTINGUISH, 1, .6F);
            j.di(T + "duda");
        } else {
            j.di(T + "pruebas." + s.pruebas);
        }
        if (s.pruebas == 3) j.anima(CONVENCIDA, 12);
    }

    /** Lo acusa con lo que tenga. */
    @Override
    public boolean alEnemigo(Portador j, LivingEntity q) {
        int n = pruebas(j, q);
        if (n == 0 && j.vivo.propio(CASOS) > 0) {
            if (j.falta(E_ACUSA) > 0) return no(j, "espera");
            j.vivo.propio(CASOS, j.vivo.propio(CASOS) - 1);
            j.di(T + "caso");
            n = 3;
        }
        if (n == 0) return false;
        if (!j.lista(E_ACUSA, (int) j.n("acusa_cada", 40))) return no(j, "espera");
        nuevo(s(j), null);
        if (n == 1 && engana(j, q)) {
            j.vivo.necesita(100);
            j.anima(AVERGONZADA, 15);
            j.vivo.propio(ERROR, (int) j.p.blockPosition().asLong());
            j.gesto(G_MAL, q.position());
            suena(j, SoundEvents.FIRE_EXTINGUISH, .6F, .7F);
            j.di(T + "mal");
            return true;
        }
        j.vivo.necesita(-100);
        j.anima(CONVENCIDA, 8);
        entero(j, q, j.n("acusa", 5) * n);
        q.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30 + 20 * n, n == 3 ? 6 : n, false, false));
        if (n >= 2) {
            q.addEffect(new MobEffectInstance(MobEffects.GLOWING, 200, 0, false, false));
            j.deja(q, Estado.SENALADO, 140);
            j.avisa(Hecho.PROPIO_B, 1, q);
        }
        if (n == 3) q.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 1, false, false));
        j.gesto(G_ACUSA, q.position());
        suena(j, SoundEvents.BELL_BLOCK, 1, .5F + .2F * n);
        return true;
    }

    // ---------------------------------------------------------------- mirar

    /** Un aldeano que oculta algo baja la mirada. De los demás, dice si están heridos. */
    @Override
    public boolean alAliado(Portador j, LivingEntity q) {
        String que = q.getHealth() < q.getMaxHealth() ? "aliado.herido" : "aliado.nada";
        if (q instanceof Villager v && que.equals("aliado.nada")) {
            if (v.getBrain().getMemory(MemoryModuleType.HOME).isEmpty()) que = "aliado.sin_cama";
            else if (v.getVillagerData().getProfession() == VillagerProfession.NONE) que = "aliado.sin_oficio";
            else if (v.getBrain().getMemory(MemoryModuleType.JOB_SITE).isEmpty()) que = "aliado.sin_mesa";
        }
        j.di(T + que);
        j.gesto(G_HALLA, q.position());
        suena(j, SoundEvents.LANTERN_STEP, 1, 1.2F);
        return true;
    }

    /** De lado, su luz muestra las trampas a cuatro bloques. */
    @Override
    public boolean alBloque(Portador j, BlockPos b, BlockState s, Direction cara) {
        if (!j.lista(E_MIRA, 20)) return no(j, "espera");
        BlockPos t = trampa(j.mundo(), b, 4);
        suena(j, SoundEvents.LANTERN_STEP, 1, t == null ? 1.3F : .6F);
        if (t == null) {
            j.di(T + "bloque.nada");
            j.gesto(G_HALLA, Vec3.atBottomCenterOf(b.relative(cara)));
            return true;
        }
        j.gesto(G_MAL, Vec3.atBottomCenterOf(t));
        j.mundo().sendParticles(ParticleTypes.WAX_ON, t.getX() + .5, t.getY() + .5, t.getZ() + .5, 16, .4, .4, .4, .1);
        j.di(T + "bloque.trampa", t.getX(), t.getY(), t.getZ());
        return true;
    }

    @Nullable
    private static BlockPos trampa(ServerLevel l, BlockPos b, int r) {
        for (BlockPos k : BlockPos.withinManhattan(b, r, r, r)) {
            if (!com.codecinis.mas.Cargado.esta(l, k)) continue;
            BlockState s = l.getBlockState(k);
            Block x = s.getBlock();
            if (x instanceof TrappedChestBlock || x instanceof TripWireBlock || x instanceof TripWireHookBlock || x instanceof TntBlock || x instanceof InfestedBlock || s.is(BlockTags.PRESSURE_PLATES)) return k.immutable();
        }
        return null;
    }

    /** Comprueba su sospecha: si alguien se esconde cerca, lo deja a la vista. */
    @Override
    public boolean alAire(Portador j) {
        LivingEntity q = escondido(j, 10);
        s(j).falsa = false;
        if (q == null) {
            j.di(T + "aire.nada");
            suena(j, SoundEvents.LANTERN_STEP, 1, 1.4F);
            if (j.vivo.animo() == SOSPECHA) j.anima(0, 1);
            return true;
        }
        q.removeEffect(MobEffects.INVISIBILITY);
        q.addEffect(new MobEffectInstance(MobEffects.GLOWING, 100, 0, false, false));
        j.gesto(G_HALLA, q.position());
        j.di(T + "aire.alguien", rumbo(q.position().subtract(j.p.position())), (int) q.distanceTo(j.p));
        suena(j, SoundEvents.NOTE_BLOCK_CHIME.value(), 1, .6F);
        j.anima(CONVENCIDA, 5);
        return true;
    }

    /** Invisible, o detrás de algo. */
    @Nullable
    private static LivingEntity escondido(Portador j, double r) {
        List<LivingEntity> l = j.mundo().getEntitiesOfClass(LivingEntity.class, j.p.getBoundingBox().inflate(r), q -> j.enemigo(q) && (q.isInvisible() || !j.p.hasLineOfSight(q)));
        return l.stream().min(Comparator.comparingDouble(q -> q.distanceToSqr(j.p))).orElse(null);
    }

    /** Elige qué le va a preguntar al muro. */
    @Override
    public boolean cambia(Portador j) {
        super.cambia(j);
        j.di(T + "pregunta." + j.vivo.modo());
        return true;
    }

    @Override public boolean ordena(Portador j) { j.di(T + "casos", j.vivo.propio(CASOS)); return true; }

    @Override
    public boolean puede(Portador j, Boton b, Boton.Mira m) {
        if (b == Boton.L2 && m == Boton.Mira.ENEMIGO) {
            LivingEntity q = j.enemigoEnMira(16);
            return q != null && j.falta(E_ACUSA) == 0 && (pruebas(j, q) > 0 || j.vivo.propio(CASOS) > 0);
        }
        return super.puede(j, b, m);
    }

    // ---------------------------------------------------------------- vivir

    @Override
    public void segundo(Portador j) {
        Suyo s = s(j);
        Vec3 antes = s.pasos[(s.paso + PASOS - 1) % PASOS];
        if (antes == null || antes.distanceToSqr(j.p.position()) > 1) s.pasos[s.paso++ % PASOS] = j.p.position();
        if (j.vivo.necesidad() > 0) j.vivo.necesita(-4);
        if (j.vivo.animo() != 0 || !j.lista(E_BUSCA, 80)) return;
        // Una de cada cinco sospechas es falsa. La misma en el mismo sitio y el mismo día.
        long dia = com.codecinis.memoria.Memoria.dia(j.mundo().getServer());
        SectionPos k = SectionPos.of(j.p.blockPosition());
        boolean falsa = Math.floorMod(k.hashCode() * 31L + dia * 17, 23) == 0;
        if (!falsa && escondido(j, 8) == null) return;
        s.falsa = falsa;
        j.anima(SOSPECHA, 5);
    }

    @Override
    public void hecho(Portador j, Hecho h, int cuanto, @Nullable Object con) {
        if (h == Hecho.VENCE && con instanceof LivingEntity q && q.getMaxHealth() > j.vivo.propio(VIDA)) {
            j.vivo.propio(VIDA, (int) q.getMaxHealth());
            j.vivo.propio(DIFICIL, especie(q));
        }
        // Tres calcos hacen un caso.
        if (h == Hecho.HACE && j.vivo.recuerda(Hecho.HACE) % 3 == 0) {
            j.vivo.propio(CASOS, Math.min(j.vivo.rango() >= 3 ? 3 : 1, j.vivo.propio(CASOS) + 1));
            j.di(T + "casos", j.vivo.propio(CASOS));
        }
    }

    @Override
    public boolean decide(Portador j) {
        if (j.vivo.animo() == AVERGONZADA) return false;
        j.anima(SOSPECHA, 6);
        suena(j, SoundEvents.CANDLE_AMBIENT, 1, .7F);
        return true;
    }

    // ---------------------------------------------------------------- calcar

    @Override
    public ItemStack sale(Portador j, Receta r, int calidad, ItemStack que) {
        MutableComponent dice;
        int pregunta = j.vivo.modo();
        if (calidad < 2 && j.p.getRandom().nextInt(3) == 0) dice = Component.translatable("codecinis.cosa.calco.roto");
        else if (j.p.getRandom().nextInt(25) == 0) {
            // El raro: algo que no está en el muro.
            Direction d = Direction.Plane.HORIZONTAL.getRandomDirection(j.p.getRandom());
            dice = Component.translatable("codecinis.cosa.calco.raro." + j.p.getRandom().nextInt(3), Component.translatable("codecinis.rumbo." + d.getName()));
        } else dice = contesta(j, pregunta);
        que.setHoverName(Component.translatable("codecinis.cosa.calco." + pregunta).withStyle(e -> e.withItalic(false)));
        ListTag l = new ListTag();
        l.add(StringTag.valueOf(Component.Serializer.toJson(dice.copy().withStyle(e -> e.withItalic(false).withColor(0xE5C95F)))));
        que.getOrCreateTagElement("display").put("Lore", l);
        j.p.displayClientMessage(dice, false);
        return que;
    }

    /** Se mira una sola vez, y cerca. Nunca minerales. */
    private static MutableComponent contesta(Portador j, int pregunta) {
        ServerLevel l = j.mundo();
        HitResult h = j.p.pick(5, 1, false);
        BlockPos b = h instanceof BlockHitResult x ? x.getBlockPos() : j.p.blockPosition();
        Direction adentro = h instanceof BlockHitResult x ? x.getDirection().getOpposite() : Direction.DOWN;
        String c = "codecinis.cosa.calco.";
        switch (pregunta) {
            case HUECO -> {
                for (int i = 1; i <= 8; i++) if (l.getBlockState(b.relative(adentro, i)).isAir()) return Component.translatable(c + "hueco", i);
                return Component.translatable(c + "macizo");
            }
            case GENERADOR -> {
                BlockPos cerca = null;
                for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) {
                    LevelChunk k = l.getChunkSource().getChunkNow((b.getX() >> 4) + x, (b.getZ() >> 4) + z);
                    if (k == null) continue;
                    for (BlockEntity e : k.getBlockEntities().values()) if (e instanceof SpawnerBlockEntity && e.getBlockPos().distSqr(b) <= 32 * 32 && (cerca == null || e.getBlockPos().distSqr(b) < cerca.distSqr(b))) cerca = e.getBlockPos();
                }
                return cerca == null ? Component.translatable(c + "sin_generador") : Component.translatable(c + "generador", rumbo(Vec3.atLowerCornerOf(cerca.subtract(b))), (int) Math.sqrt(cerca.distSqr(b)));
            }
            case TRAMPA -> {
                BlockPos t = trampa(l, b, 6);
                return t == null ? Component.translatable(c + "sin_trampa") : Component.translatable(c + "trampa", rumbo(Vec3.atLowerCornerOf(t.subtract(b))), (int) Math.sqrt(t.distSqr(b)));
            }
            case MONSTRUOS -> {
                List<LivingEntity> q = l.getEntitiesOfClass(LivingEntity.class, new AABB(b).inflate(16), j::enemigo);
                if (q.isEmpty()) return Component.translatable(c + "sin_monstruos");
                LivingEntity e = q.stream().min(Comparator.comparingDouble(x -> x.distanceToSqr(Vec3.atCenterOf(b)))).get();
                return Component.translatable(c + "monstruos", q.size(), rumbo(e.position().subtract(Vec3.atCenterOf(b))));
            }
            default -> {
                for (BlockPos k : BlockPos.withinManhattan(b.relative(adentro, 4), 5, 5, 5)) {
                    if (!com.codecinis.mas.Cargado.esta(l, k) || l.getFluidState(k).isEmpty()) continue;
                    return Component.translatable(c + (l.getFluidState(k).is(FluidTags.LAVA) ? "lava" : "agua"), rumbo(Vec3.atLowerCornerOf(k.subtract(b))));
                }
                return Component.translatable(c + "seco");
            }
        }
    }

    private static Component rumbo(Vec3 v) { return Component.translatable("codecinis.rumbo." + Direction.getNearest(v.x, v.y, v.z).getName()); }

    // ---------------------------------------------------------------- sus dos conjuros

    @Override
    protected Conjuro[] conjuros() {
        return new Conjuro[] {
            new Conjuro("pregunta", 140, this::pregunta, j -> j.enemigoEnMira(16) != null || !j.enemigosCerca(j.p.position(), 8).isEmpty()),
            new Conjuro("pisadas", 100, this::pisadas, null)
        };
    }

    /** Quien se esconde o finge cerca del que mira queda quieto y brilla. */
    private boolean pregunta(Portador j, int fuerza) {
        LivingEntity mira = j.enemigoEnMira(16);
        Vec3 v = mira != null ? mira.position() : j.p.position();
        List<LivingEntity> l = j.enemigosCerca(v, 8);
        if (l.isEmpty()) return false;
        for (LivingEntity q : l) {
            q.removeEffect(MobEffects.INVISIBILITY);
            q.addEffect(new MobEffectInstance(MobEffects.GLOWING, 160, 0, false, false));
            q.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40 + 20 * fuerza, 6, false, false));
            if (q instanceof Creeper c) c.setSwellDir(-1);
            j.mundo().sendParticles(ParticleTypes.WAX_ON, q.getX(), q.getEyeY() + .5, q.getZ(), 6, .2, .2, .2, .05);
        }
        if (mira != null) j.deja(mira, Estado.SENALADO, 100);
        j.gesto(G_HALLA, v);
        suena(j, SoundEvents.BELL_RESONATE, .8F, 1.4F);
        return true;
    }

    /** Se enciende por dónde pasó el último minuto, y brilla quien lo venga siguiendo. */
    private boolean pisadas(Portador j, int fuerza) {
        Suyo s = s(j);
        int n = 0;
        AABB todo = null;
        for (Vec3 v : s.pasos) {
            if (v == null) continue;
            n++;
            AABB uno = new AABB(v, v).inflate(2.5);
            if (v.distanceToSqr(j.p.position()) < 48 * 48) todo = todo == null ? uno : todo.minmax(uno);
        }
        if (n < 2 || todo == null) return false;
        for (int vez = 0; vez < 3 + fuerza; vez++) j.despues(1 + vez * 20, () -> {
            for (Vec3 v : s.pasos) if (v != null) j.mundo().sendParticles(j.p, ParticleTypes.WAX_ON, true, v.x, v.y + .1, v.z, 2, .15, .02, .15, 0);
        });
        int siguen = 0;
        for (LivingEntity q : j.mundo().getEntitiesOfClass(LivingEntity.class, todo, j::enemigo)) {
            boolean pisa = false;
            for (Vec3 v : s.pasos) if (v != null && v.distanceToSqr(q.position()) < 6.3) { pisa = true; break; }
            if (!pisa) continue;
            q.addEffect(new MobEffectInstance(MobEffects.GLOWING, 160, 0, false, false));
            siguen++;
        }
        j.di(T + (siguen > 0 ? "pisadas.siguen" : "pisadas.nadie"), siguen);
        suena(j, SoundEvents.AMETHYST_BLOCK_CHIME, 1, .8F);
        return true;
    }
}
