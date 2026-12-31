package com.codecinis.magic;

import com.codecinis.CodeCinis;
import com.codecinis.book.BookSync;
import com.codecinis.book.CodeCinisItem;
import com.codecinis.core.CodeCinisColecciones;
import com.codecinis.core.CodeCinisPlayerData;
import com.codecinis.core.PlayerDataEvents;
import com.codecinis.core.data.Definitions;
import com.codecinis.core.data.PageDef;
import com.codecinis.core.data.PageDef.Margin;
import com.codecinis.net.BookFx;
import com.codecinis.net.BookNetwork;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Lanzar, arrancar y restaurar. Todo se decide en el servidor: el cliente solo pide. */
public final class Spells {
    static final double SPARK_RANGE = 12;
    /**
     * Dos corazones, y medio en la repetición. Salen de simular 432.000 peleas con las criaturas de los 48 mods
     * ({@code tools/equilibrio}): un enemigo común cae con 5 o 6 aciertos y una Brasa llena alcanza para unos tres.
     */
    public static final float SPARK_DAMAGE = 4;
    public static final float SPARK_REPEAT_DAMAGE = 1;
    /** La repetición llega un cuarto de segundo después: se siente como un segundo golpe, no como otro conjuro. */
    static final int REPEAT_DELAY = 5;
    static final double CANDLE_RANGE = 8;
    /** Medio segundo entre conjuros: así Chispa queda algo más lenta que una espada de piedra. */
    public static final int MIN_TICKS_BETWEEN_CASTS = 10;

    /** Sin Brasa y fuera de una pelea, una luz de Candil pequeña dura medio minuto: nadie queda a oscuras. */
    public static final int WEAK_CANDLE_TICKS = 20 * 30;

    /** Con cuánta fuerza sale: débil si falta Brasa, normal, o entera al arrancar la página. */
    enum Force {
        WEAK, NORMAL, FULL
    }

    /** Lo que hace un conjuro. Devuelve falso si no pudo hacer nada: entonces no gasta. */
    @FunctionalInterface
    interface Effect {
        boolean cast(ServerPlayer player, Optional<Margin> margin, Force force);
    }

    /** Si ese conjuro, lanzado ahora, alcanzaría a un enemigo. Solo se pregunta sin Brasa y en una pelea. */
    @FunctionalInterface
    interface Reach {
        boolean reaches(ServerPlayer player, Optional<Margin> margin);
    }

    /**
     * Un conjuro con todo lo suyo: qué hace, cuánto espera antes de repetirse, qué márgenes de la página de enfrente le
     * sirven y, si puede alcanzar enemigos, cómo se sabe. Un margen que no le sirve le baja el costo.
     */
    record Spell(Effect effect, int rest, java.util.Set<Margin> margins, Reach reach) {
    }

    static final ResourceLocation SPARK = id("chispa");
    static final ResourceLocation CANDLE = id("candil");
    static final ResourceLocation EMBER_BREATH = id("aliento_de_brasa");
    static final ResourceLocation DEW = id("rocio");
    static final ResourceLocation ROOT = id("raiz");
    static final ResourceLocation MIST = id("vaho");
    static final ResourceLocation SPROUT = id("brote");
    static final ResourceLocation CALL = id("llamado");
    /** Los dos propios de la clase que se prueba desde el Muestrario. Solo le salen a ella. */
    static final ResourceLocation HAND = id("mano_de_abajo");
    static final ResourceLocation CRUST = id("costra");
    static final ResourceLocation DOOR = id("puerta");
    static final ResourceLocation PLUMB = id("plomada");
    /** Los conjuros, por el nombre de su efecto. Para sumar uno basta agregarlo aquí y escribir su página. */
    private static final Map<ResourceLocation, Spell> SPELLS = Map.ofEntries(
            Map.entry(SPARK, new Spell(Spells::spark, 0, java.util.EnumSet.of(Margin.LEJOS, Margin.DOBLE), null)),
            Map.entry(CANDLE, new Spell(Spells::candle, 0, java.util.EnumSet.of(Margin.LEJOS), null)),
            Map.entry(EMBER_BREATH, new Spell(EmberBreath::cast, EmberBreath.WAIT, java.util.EnumSet.of(Margin.LEJOS, Margin.ANCHO),
                    EmberBreath::reaches)),
            Map.entry(DEW, new Spell(Dew::cast, 0, java.util.EnumSet.of(Margin.PARA_OTRO), null)),
            Map.entry(ROOT, new Spell(Root::cast, Root.WAIT, java.util.EnumSet.of(Margin.LEJOS, Margin.ANCHO, Margin.DOBLE), Root::reaches)),
            // Vaho espera lo que dura su nube: así nunca hay dos del mismo jugador.
            Map.entry(MIST, new Spell(Mist::cast, Mist.DURATION, java.util.EnumSet.of(Margin.ANCHO), null)),
            Map.entry(SPROUT, new Spell(Sprout::cast, Sprout.WAIT, java.util.EnumSet.of(Margin.LEJOS, Margin.ANCHO), null)),
            // «Para otro» será mandar a la bestia propia, que todavía no existe: por ahora no le cambia nada, pero tampoco le rebaja.
            Map.entry(CALL, new Spell(Call::cast, Call.WAIT, java.util.EnumSet.of(Margin.LEJOS, Margin.PARA_OTRO), null)),
            Map.entry(HAND, new Spell((player, margin, force) -> com.codecinis.soberano.Conjuros.mano(player, force.ordinal()),
                    com.codecinis.core.soberano.Propios.MANO_DESCANSA, java.util.EnumSet.allOf(Margin.class),
                    (player, margin) -> com.codecinis.soberano.Conjuros.manoAlcanza(player))),
            Map.entry(CRUST, new Spell((player, margin, force) -> com.codecinis.soberano.Conjuros.costra(player, force.ordinal()),
                    com.codecinis.core.soberano.Propios.COSTRA_DESCANSA, java.util.EnumSet.allOf(Margin.class),
                    (player, margin) -> com.codecinis.soberano.Conjuros.costraAlcanza(player))),
            Map.entry(DOOR, new Spell((player, margin, force) -> com.codecinis.soberano.Conjuros.puerta(player, force.ordinal()),
                    com.codecinis.core.soberano.Propios.PUERTA_DESCANSA, java.util.EnumSet.allOf(Margin.class),
                    (player, margin) -> com.codecinis.soberano.Conjuros.puertaAlcanza(player))),
            Map.entry(PLUMB, new Spell((player, margin, force) -> com.codecinis.soberano.Conjuros.plomada(player, force.ordinal()),
                    com.codecinis.core.soberano.Propios.PLOMADA_DESCANSA, java.util.EnumSet.allOf(Margin.class),
                    (player, margin) -> com.codecinis.soberano.Conjuros.plomadaAlcanza(player))));
    /**
     * Un margen que no tiene sentido con ese conjuro le bajaría el costo en un quinto (manifiesto, datos técnicos del libro).
     * Queda apagado, en 100: con 80, Chispa con Aliento de Brasa enfrente gastaría 4 y no 5, y el equilibrio de Chispa ya
     * está aprobado por la persona con 5. Para encenderlo basta poner 80 aquí; es una propuesta del informe de la noche.
     */
    static final int USELESS_MARGIN_PERCENT = 100;
    /** Por jugador: desde cuándo puede repetir cada conjuro. No se guarda: son esperas de segundos. */
    private static final Map<java.util.UUID, Map<ResourceLocation, Long>> READY = new java.util.HashMap<>();

    private Spells() {
    }

    /**
     * La Brasa que un conjuro deja sin tocar. Solo la clase que se prueba desde el Muestrario guarda algo: lo que cuesta
     * llamar, y solo frente a los tres conjuros básicos.
     */
    static int reserve(int archetype, @org.jetbrains.annotations.Nullable ResourceLocation effect) {
        boolean basic = SPARK.equals(effect) || CANDLE.equals(effect) || EMBER_BREATH.equals(effect);
        return basic && archetype == com.codecinis.soberano.ClaseDePrueba.NUMERO ? com.codecinis.core.soberano.Corte.BRASA : 0;
    }

    /** La Brasa que ese conjuro puede gastar: la que hay, menos la que se guarda. Nunca menos de cero. */
    static int usable(int ember, int reserve) {
        return Math.max(0, ember - reserve);
    }

    /** Lanza la página izquierda del par abierto, con lo que le presta la derecha. */
    public static void cast(ServerPlayer player) {
        CodeCinisPlayerData data = data(player);
        if (data == null || !mayUse(player) || !data.readyToCast(player.level().getGameTime(), MIN_TICKS_BETWEEN_CASTS)) {
            return;
        }
        CodeCinisColecciones.Entry book = CodeCinisColecciones.get(player.server).of(player.getUUID());
        int left = data.bookmark(data.openPair(), false);
        int right = data.bookmark(data.openPair(), true);
        if (left == CodeCinisPlayerData.NO_PAGE || !book.hasPage(left)) {
            return;
        }
        if (book.isTorn(left)) {
            niega(player, left, 3, 0);
            return;
        }
        Optional<Margin> margin = right == CodeCinisPlayerData.NO_PAGE || !book.hasPage(right) || book.isTorn(right)
                ? Optional.empty() : page(right).flatMap(PageDef::margin);
        page(left).ifPresent(page -> {
            long now = player.level().getGameTime();
            ResourceLocation effect = page.effect().orElse(null);
            Spell spell = spell(page);
            if (spell == null) {
                return;
            }
            if (!rested(player, effect, now)) {
                niega(player, left, 2, (int) (READY.get(player.getUUID()).get(effect) - now));
                return;
            }
            int cost = cost(page, margin);
            // Quien lleva la clase nueva guarda siempre Brasa para llamar: sus conjuros básicos no gastan esa parte.
            int usable = usable(data.emberAt(now), reserve(data.archetype(), effect));
            int missing = Math.max(0, cost - usable);
            boolean spark = SPARK.equals(effect);
            boolean done;
            if (missing == 0) {
                done = run(page, player, margin, Force.NORMAL);
            } else if (!spark && spell.reach() != null && Fights.inFight(player) && spell.reach().reaches(player, margin)) {
                // Sin Brasa y en una pelea, y alcanza a un enemigo: sale entero y la diferencia pasa a Deuda, una sola vez.
                if (!Fights.canOwe(player, missing)) {
                    BookNetwork.fxTo(player, new BookFx(BookFx.Kind.REFUSE, player.getX(), player.getEyeY(), player.getZ(), left, 0, 0));
                    BookNetwork.gesture(player, 1, left, 0);
                    return;
                }
                done = run(page, player, margin, Force.NORMAL) && Fights.owe(player, missing);
            } else if (spark && Fights.inFight(player)) {
                // Sin Brasa y en una pelea: sale entera solo si alcanza a un enemigo, y entonces la diferencia pasa a Deuda.
                if (!Fights.canOwe(player, missing)) {
                    // Ya debe lo que una pelea o un día permiten: el libro se niega. Sin mensaje.
                    BookNetwork.fxTo(player, new BookFx(BookFx.Kind.REFUSE, player.getX(), player.getEyeY(), player.getZ(), left, 0, 0));
                    BookNetwork.gesture(player, 1, left, 0);
                    return;
                }
                SparkEntity.launchOwed(player, SPARK_RANGE, SPARK_DAMAGE, missing);
                done = true;
            } else {
                // Sin Brasa y sin nada en juego: sale débil y no suma Deuda.
                done = run(page, player, margin, Force.WEAK);
                if (done) com.codecinis.sonido.Sonidos.solo(player, "brasa.falta");
            }
            if (done) {
                data.spendEmber(Math.min(cost, usable), now);
                com.codecinis.mas.Guia.lanzo(player); com.codecinis.aprende.Aprende.hizo(player, "conjuro"); com.codecinis.logros.Logros.suma(player, "conj", 1); com.codecinis.logros.Logros.junta(player, "efectos", effect.toString()); com.codecinis.grimorios.Combate.lanzo(player, effect); com.codecinis.senales.Emisores.conjuro(player, page.pillar(), data.archetype(), missing == 0 ? 1 : .6F);
                com.codecinis.mascara.MarcasVivas.lanza(player);
                // Chispa suena sola al salir.
                if (!spark) com.codecinis.sonido.Sonidos.suena(player, "conjuro." + effect.getPath());
                if (spell.rest() > 0) {
                    READY.computeIfAbsent(player.getUUID(), id -> new java.util.HashMap<>()).put(effect, now + spell.rest());
                }
                if (missing == 0 && book.addUse(left)) {
                    CodeCinisColecciones.get(player.server).setDirty();
                }
                BookSync.send(player);
                BookNetwork.fxTo(player, new BookFx(BookFx.Kind.CAST, player.getX(), player.getEyeY(), player.getZ(), left, 0, 0,
                        book.uses(left)));
                BookNetwork.gesture(player, 0, left, book.uses(left));
                com.codecinis.mind.Mente.lanzo(player, missing == 0 && cost > 0 && data.emberAt(now) == 0);
            } else {
                niega(player, left, 1, 0);
            }
        });
    }

    /**
     * El conjuro no salió: se le dice a quien lo pidió, y por qué. Ningún botón queda mudo. {@code porque}: 1 no había a quién
     * o dónde, 2 descansa todavía, con los ticks que quedan, 3 la página está rota. El 0 es el de siempre: ya debe demasiado.
     */
    private static void niega(ServerPlayer player, int page, int porque, int quedan) {
        BookNetwork.fxTo(player, new BookFx(BookFx.Kind.REFUSE, player.getX(), player.getEyeY(), player.getZ(), page, porque, quedan));
    }

    /** Cuántos ticks descansa el conjuro de esa página. Lo usa la pantalla para mostrar la espera. */
    public static int descansa(PageDef page) {
        Spell spell = spell(page);
        return spell == null ? 0 : spell.rest();
    }

    /** La Brasa que esa clase puede gastar en esa página, con esa Brasa. Lo usa la pantalla para avisar antes de lanzar. */
    public static int gastable(int ember, int archetype, PageDef page) {
        return usable(ember, reserve(archetype, page.effect().orElse(null)));
    }

    /** El conjuro sale una vez con toda su fuerza, sin gastar Brasa, y la página queda rota. */
    public static void tear(ServerPlayer player, int index) {
        CodeCinisColecciones all = CodeCinisColecciones.get(player.server);
        CodeCinisColecciones.Entry book = all.of(player.getUUID());
        if (mayUse(player) && valid(index) && book.hasPage(index) && !book.isTorn(index)) {
            // Si el conjuro no puede salir, como Candil sin un lugar libre, la página no se pierde.
            page(index).filter(page -> page.type() == PageDef.Type.CONJURO
                    && run(page, player, Optional.empty(), Force.FULL)).ifPresent(page -> {
                book.setTorn(index, true);
                all.setDirty();
                player.level().playSound(null, player.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1, 0.6F);
                com.codecinis.mind.Mente.recelo(player, false, "arranca_una_pagina");
            });
        }
        BookSync.send(player);
    }

    /** Carbón vegetal y un saco de tinta. Sin los dos no gasta ninguno. */
    public static void restore(ServerPlayer player, int index) {
        CodeCinisColecciones all = CodeCinisColecciones.get(player.server);
        CodeCinisColecciones.Entry book = all.of(player.getUUID());
        if (mayUse(player) && valid(index) && book.isTorn(index) && (player.getAbilities().instabuild
                || player.getInventory().countItem(Items.CHARCOAL) > 0 && player.getInventory().countItem(Items.INK_SAC) > 0)) {
            if (!player.getAbilities().instabuild) {
                take(player, Items.CHARCOAL);
                take(player, Items.INK_SAC);
            }
            book.setTorn(index, false);
            all.setDirty();
            com.codecinis.mind.Mente.acto(player, com.codecinis.core.Confianza.Acto.RESTAURAR_UNA_PAGINA, "restaura_la_pagina");
        }
        BookSync.send(player);
    }

    private static void take(ServerPlayer player, Item item) {
        player.getInventory().clearOrCountMatchingItems(stack -> stack.is(item), 1, player.inventoryMenu.getCraftSlots());
    }

    private static boolean run(PageDef page, ServerPlayer player, Optional<Margin> margin, Force force) {
        Spell spell = spell(page);
        return spell != null && spell.effect().cast(player, margin, force);
    }

    /** El conjuro de esa página. Nulo si la página no es un conjuro, o si su efecto todavía no existe. */
    private static Spell spell(PageDef page) {
        return page.effect().map(e -> SPELLS.containsKey(e) ? SPELLS.get(e) : ConjurosVivos.de(e)).orElse(null);
    }

    /** Lo que gasta esa página con ese margen enfrente: un quinto menos si el margen no le sirve a su conjuro. */
    public static int cost(PageDef page, Optional<Margin> margin) {
        Spell spell = spell(page);
        boolean useless = spell != null && margin.isPresent() && !spell.margins().contains(margin.get());
        return useless ? page.cost() * USELESS_MARGIN_PERCENT / 100 : page.cost();
    }

    /** Ya pasó la espera propia de ese conjuro. Si el reloj del mundo retrocedió, también. */
    private static boolean rested(ServerPlayer player, ResourceLocation effect, long now) {
        Long ready = READY.getOrDefault(player.getUUID(), Map.of()).get(effect);
        return ready == null || now >= ready || ready - now > 20 * 60;
    }

    /** Al salir del mundo se olvidan sus esperas. */
    public static void forget(java.util.UUID player) {
        READY.remove(player);
        Mist.forget(player);
        Root.forget(player);
        Call.forget(player);
    }

    /**
     * Dentro de la comprobación del jugador de cada segundo, la única periódica: lo que un conjuro dejó para un momento
     * después. Vaho devuelve a sus perseguidores, Raíz mira su surco por segunda vez y Llamado deja responder a los animales
     * que faltaban. Sin nada pendiente, cada uno sale en una comparación; ninguno mira alrededor por su cuenta.
     */
    public static void check(ServerPlayer player) {
        Mist.check(player);
        Root.check(player);
        Call.check(player);
        com.codecinis.soberano.Conjuros.revisa(player);
    }

    /** A quién no toca ningún conjuro de daño o de sujetar: otros jugadores, animales con dueño y lo que no está vivo. */
    static boolean spares(ServerPlayer caster, net.minecraft.world.entity.LivingEntity target) {
        Boolean duelo = com.codecinis.grimorios.Combate.rival(target, caster); if (duelo != null) return !duelo;
        return target == caster || !target.isAlive() || target.isSpectator() || target instanceof net.minecraft.world.entity.player.Player
                || target instanceof net.minecraft.world.entity.decoration.ArmorStand
                || target instanceof net.minecraft.world.entity.OwnableEntity owned && owned.getOwnerUUID() != null;
    }

    /** Cuánto se estira un alcance: el doble arrancada, una vez y media con «lejos» enfrente, la mitad débil. */
    static double stretch(Optional<Margin> margin, Force force, Margin longer) {
        return force == Force.FULL ? 2 : force == Force.WEAK ? 0.5 : margin.filter(longer::equals).isPresent() ? 1.5 : 1;
    }

    private static boolean spark(ServerPlayer player, Optional<Margin> margin, Force force) {
        if (force == Force.WEAK) {
            // Débil: llega la mitad de lejos, pega como la repetición y no se repite.
            SparkEntity.launchWeak(player, SPARK_RANGE / 2, SPARK_REPEAT_DAMAGE);
            return true;
        }
        boolean fullForce = force == Force.FULL;
        double range = SPARK_RANGE * (fullForce || margin.filter(Margin.LEJOS::equals).isPresent() ? 2 : 1);
        if (fullForce) {
            SparkEntity.launchFull(player, range, SPARK_DAMAGE * 2);
        } else {
            SparkEntity.launch(player, range, SPARK_DAMAGE, 0);
        }
        if (margin.filter(Margin.DOBLE::equals).isPresent()) {
            SparkEntity.launch(player, range, SPARK_REPEAT_DAMAGE, REPEAT_DELAY);
        }
        return true;
    }

    private static boolean candle(ServerPlayer player, Optional<Margin> margin, Force force) {
        boolean fullForce = force == Force.FULL;
        double range = CANDLE_RANGE * (fullForce || margin.filter(Margin.LEJOS::equals).isPresent() ? 2 : 1);
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getLookAngle().scale(range));
        BlockHitResult hit = player.level().clip(new ClipContext(eye, end, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
        BlockPos pos = hit.getType() == HitResult.Type.MISS ? BlockPos.containing(end) : hit.getBlockPos().relative(hit.getDirection());
        Vec3 at = Vec3.atCenterOf(pos);
        int uses = usesOf(player, CANDLE);
        if (player.level().getBlockState(pos).is(CodeCinis.CANDLE_LIGHT.get())) {
            // Ya hay una luz ahí: responde con un destello breve, para que no parezca que el botón falló. No gasta nada.
            BookNetwork.fx(player.level(), new BookFx(BookFx.Kind.CANDLE_FLASH, at.x, at.y - 0.1, at.z, 0, 0, 0, uses));
            return false;
        }
        boolean weak = force == Force.WEAK;
        if (!CandleLights.place(player, pos, weak, uses)) {
            return false;
        }
        // Candil no viaja: las motas del lugar se juntan ahí. Cada cliente dibuja y hace sonar ese momento.
        BookNetwork.fx(player.level(), new BookFx(BookFx.Kind.CANDLE_LIT, at.x, at.y - 0.1, at.z, weak ? 1 : 0, 0, 0, uses));
        return true;
    }

    /** Los conjuros que escuchan lo que pasa en el mundo. Se llama una vez, al cargar el mod. */
    public static void listen() {
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(Dew.class);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(Root.class);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(Call.class);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(Mist.class);
    }

    /** Hay muestrario en este JAR: es una versión de pruebas. La versión final se arma sin él y esto queda falso. */
    private static final boolean TESTING = Spells.class.getResource("/com/codecinis/client/Muestrario.class") != null;
    /** El par donde quedan los conjuros que se prueban: el cuarto. */
    public static final int TRY_PAIR = 3;

    /**
     * Solo para pruebas: cose ese conjuro y lo deja abierto en el cuarto par, con esa otra página enfrente. Así se pueden
     * probar las páginas que en el juego entregan misiones que todavía no existen, sin regalarlas: en la versión final no
     * hay muestrario y esto no hace nada.
     */
    public static boolean tryPage(ServerPlayer player, int index, int facing) {
        CodeCinisPlayerData data = data(player);
        // Solo en mundos con trucos: una página de prueba queda cosida en el libro y no debe poder pedirse en una partida de verdad.
        if (!TESTING || !player.hasPermissions(2) || data == null || !valid(index) || page(index).filter(page -> page.type() == PageDef.Type.CONJURO).isEmpty()) {
            return false;
        }
        CodeCinisColecciones all = CodeCinisColecciones.get(player.server);
        CodeCinisColecciones.Entry book = all.of(player.getUUID());
        boolean withFacing = facing != index && valid(facing) && page(facing).isPresent();
        if (book.sew(index) | (withFacing && book.sew(facing))) {
            all.setDirty();
        }
        data.setBookmark(TRY_PAIR, false, index);
        data.setBookmark(TRY_PAIR, true, withFacing ? facing : CodeCinisPlayerData.NO_PAGE);
        data.setOpenPair(TRY_PAIR);
        BookSync.send(player);
        return true;
    }

    /** Cuántas veces ha lanzado ese conjuro con Brasa: solo sirve para dibujarlo. Cero si no es un jugador. */
    static int usesOf(net.minecraft.world.entity.LivingEntity owner, ResourceLocation spell) {
        if (!(owner instanceof ServerPlayer player)) {
            return 0;
        }
        CodeCinisColecciones.Entry book = CodeCinisColecciones.get(player.server).of(player.getUUID());
        return Definitions.PAGES.all().stream().filter(page -> spell.equals(page.effect().orElse(null))).mapToInt(page -> book.uses(page.index()))
                .max().orElse(0);
    }

    private static boolean mayUse(ServerPlayer player) {
        return player.isAlive() && !player.isSpectator() && CodeCinisItem.isCarriedBy(player);
    }

    private static boolean valid(int index) {
        return index >= 0 && index < CodeCinisColecciones.PAGES;
    }

    public static Optional<PageDef> page(int index) {
        return Definitions.PAGES.all().stream().filter(page -> page.index() == index).findFirst();
    }

    private static CodeCinisPlayerData data(ServerPlayer player) {
        return player.getCapability(PlayerDataEvents.DATA).orElse(null);
    }

    private static ResourceLocation id(String name) {
        return ResourceLocation.fromNamespaceAndPath(CodeCinis.ID, name);
    }
}
