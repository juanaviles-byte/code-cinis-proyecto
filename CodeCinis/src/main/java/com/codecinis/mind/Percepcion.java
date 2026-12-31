package com.codecinis.mind;

import com.codecinis.core.CodeCinisColecciones;
import com.codecinis.core.Confianza;
import com.codecinis.core.Confianza.Acto;
import com.codecinis.core.Confianza.Agravio;
import com.codecinis.core.data.MeaningDef;
import com.codecinis.magic.Fights;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TieredItem;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.EntityItemPickupEvent;
import net.minecraftforge.event.entity.player.PlayerDestroyItemEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.entity.player.PlayerWakeUpEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.jetbrains.annotations.Nullable;

/**
 * Primer paso de la mente: percibir. Cada cosa entra por un evento del juego; lo que no tiene evento (anochece, entra a
 * una cueva, sale de ella) se mira una vez por segundo junto con la comprobación del jugador, comparando con lo visto el
 * segundo anterior. Nada recorre bloques ni criaturas.
 *
 * <p>Los nombres de los momentos son los de la lista {@code moments} de {@code vocabulary/}: una prueba comprueba que
 * todos los que se usan aquí existan. Los momentos de la presión, los juramentos, los animales y las misiones los
 * avisarán sus partes con {@link Mente#momento}.
 *
 * <p>Los momentos de las treinta primeras frases (mientras el libro desconfía) entran por {@link Mente#recelo}: después de
 * aceptar no hacen nada.
 */
public final class Percepcion {
    /**
     * Todos los momentos que el juego sabe percibir. Lo lee la prueba que los compara con el vocabulario. Los últimos son
     * los de las treinta primeras frases: los perciben este archivo y, por lo que cada uno ya sabe, {@link Mente} (abrir el
     * libro, la fogata, lanzar al aire, el día sin abrirlo, las preguntas), los conjuros (lanzar, arrancar y restaurar una
     * página) y el cuidado del libro (el cofre).
     */
    public static final Set<String> MOMENTOS = Set.of(
            "entra_a_un_bioma", "se_queda_en_un_bioma", "llega_a_una_aldea",
            "mata_una_vaca_con_hambre_y_usa_la_carne", "mata_una_vaca_sin_hambre_y_deja_todo_en_el_suelo",
            "mata_un_animal_sin_hambre_y_deja_todo_en_el", "mata_un_animal_por_diversion", "huye_con_heridas_graves",
            "cae_la_primera_noche_sin_refugio", "planta_un_arbol_donde_corto_otro", "vence_a_su_primer_zombi_por_poco",
            "come_carne_podrida", "intenta_encender_fuego_bajo_la_lluvia", "encuentra_la_entrada_de_una_cueva",
            "anochece_y_esta_lejos_de_casa", "entra_a_un_bosque_por_primera_vez", "se_acerca_una_tormenta",
            "pasa_la_noche_a_la_intemperie", "atardece_el_primer_dia", "se_le_rompe_su_primera_herramienta",
            "vuelve_al_lugar_donde_murio", "escucha_un_monstruo_cerca", "entra_a_una_cueva_sin_luz",
            "usa_fuego_junto_al_libro", "cae_un_rayo_cerca", "golpea_a_un_aldeano",
            "abre_el_libro_por_primera_vez", "lanza_el_primer_hechizo", "lanza_al_aire_varias_veces", "cae_la_primera_noche",
            "trata_de_guardar_el_libro_en_un_cofre_y_este", "queda_con_poca_vida", "empieza_a_llover", "gasta_toda_la_brasa",
            "entra_bajo_tierra", "vence_a_un_enemigo", "mata_un_animal_sin_hambre", "duerme_en_una_cama", "muere_y_vuelve",
            "pasa_un_dia_entero_sin_abrirlo", "no_le_contesta", "le_contesta", "esta_a_oscuras",
            "enciende_una_fogata_y_se_queda_cerca", "rompe_una_herramienta", "arranca_una_pagina", "restaura_la_pagina",
            "pasa_la_noche_sin_dormir");
    /** Los hechos de la lista {@code facts} que este archivo anuncia. */
    public static final Set<String> HECHOS = Set.of("mata_animal_manso", "huye_de_combate");

    /** Momentos que pasan una sola vez: su bit en {@link Confianza#primeraVez}. Se guardan: lo nuevo va al final. */
    private static final int PRIMER_ATARDECER = 0;
    private static final int PRIMERA_NOCHE = 1;
    private static final int PRIMER_ZOMBI = 2;
    private static final int PRIMERA_HERRAMIENTA = 3;
    private static final int PRIMER_BOSQUE = 4;

    private static final int ATARDECE = 12000;
    private static final int ANOCHECE = 13000;
    private static final int BAJO_TIERRA = 55;
    private static final int SEGUNDOS_EN_LA_CUEVA = 120;
    private static final double LEJOS_DE_CASA = 200;
    private static final float POR_POCO = 6;
    private static final float PODIA_MATARTE = 8;
    /** Poca vida: tres corazones o menos, lo mismo con que el libro flotante se acerca ({@code LiveBook.LOW_HEALTH}). */
    private static final float POCA_VIDA = 6;
    /** El último segundo de la noche: si el día empieza desde ahí, la noche pasó entera y nadie la saltó durmiendo. */
    private static final int FIN_DE_LA_NOCHE = 24000 - 100;

    /** Lo que se vio el segundo anterior. No se guarda. */
    static final class Vista {
        int hora = -1;
        boolean bajoTierra;
        int segundosBajoTierra;
        boolean truena;
        boolean nocheAfuera;
        boolean lejosDeDondeMurio = true;
        int vueltas;
        boolean vencio;
        boolean enBosque;
        /** El bioma en que estaba la última vez que se miró, y cuántas miradas seguidas lleva en él. Vacío al entrar al mundo. */
        @Nullable
        String bioma;
        int vueltasEnBioma;
        boolean enAldea;
        /** Venció por poco a su primer zombi: la frase se dice cuando la pelea termina, porque en pelea el libro calla. */
        boolean zombiPorPoco;
        @Nullable
        BlockPos tronco;
        long troncoCortado;
        /** Lo que miran las treinta primeras frases. Un golpe lo dejó con poca vida: se dice en la comprobación siguiente. */
        boolean quedoConPocaVida;
        boolean llueve;
        boolean aOscuras;
        /** Vio caer esta noche, y durmió en ella. */
        boolean vioAnochecer;
        boolean durmio;
        /** Un enemigo cayó por su mano en esta pelea. */
        boolean mato;
    }

    private Percepcion() {
    }

    private static Confianza confianza(ServerPlayer player) {
        return CodeCinisColecciones.get(player.server).of(player.getUUID()).confianza();
    }

    /** Ese «primer» momento todavía no se dijo, y el libro ya habla: mientras desconfía no se gasta. */
    private static boolean falta(ServerPlayer player, int momento) {
        Confianza trust = confianza(player);
        return trust.acepto() && !trust.yaPaso(momento);
    }

    /**
     * Una ocasión para un «primer» momento. La marca se gasta solo si la frase de verdad se dijo: si al libro no le tocaba
     * hablar, queda para la próxima ocasión. Devuelve verdadero si era una ocasión, se haya dicho o no.
     */
    private static boolean primero(ServerPlayer player, int momento, String nombre) {
        if (!falta(player, momento)) {
            return false;
        }
        if (Mente.momento(player, false, nombre)) {
            confianza(player).primeraVez(momento);
            CodeCinisColecciones.get(player.server).setDirty();
        }
        return true;
    }

    static void revisar(ServerPlayer player, Vista vista, long now) {
        ServerLevel level = player.serverLevel();
        BlockPos pos = player.blockPosition();
        boolean sky = level.canSeeSky(pos);
        int hora = (int) (level.getDayTime() % 24000L);
        // En la primera comprobación no hay con qué comparar: lo que ya estaba así al entrar no «empieza».
        boolean first = vista.hora < 0;
        if (vista.hora >= 0 && level.dimensionType().hasSkyLight()) {
            if (vista.hora < ATARDECE && hora >= ATARDECE) {
                primero(player, PRIMER_ATARDECER, "atardece_el_primer_dia");
            }
            if (vista.hora < ANOCHECE && hora >= ANOCHECE) {
                vista.nocheAfuera = sky;
                vista.vioAnochecer = true;
                Mente.recelo(player, false, "cae_la_primera_noche");
                // Si era la ocasión de la primera noche, no se suma otra frase encima.
                boolean primera = sky && primero(player, PRIMERA_NOCHE, "cae_la_primera_noche_sin_refugio");
                if (!primera && lejosDeCasa(player)) {
                    Mente.momento(player, false, "anochece_y_esta_lejos_de_casa");
                }
            }
            if (hora < vista.hora && hora < ATARDECE) {
                if (vista.nocheAfuera && sky) {
                    Mente.momento(player, false, "pasa_la_noche_a_la_intemperie");
                }
                if (vista.vioAnochecer && !vista.durmio && vista.hora >= FIN_DE_LA_NOCHE) {
                    Mente.recelo(player, false, "pasa_la_noche_sin_dormir");
                }
                vista.nocheAfuera = false;
                vista.vioAnochecer = false;
                vista.durmio = false;
            }
        }
        vista.hora = hora;

        if (vista.quedoConPocaVida) {
            // El golpe ya se aplicó: se mira la vida que le quedó. Es un aviso: una sola vez por pelea.
            vista.quedoConPocaVida = false;
            if (player.getHealth() <= POCA_VIDA) {
                Mente.recelo(player, true, "queda_con_poca_vida");
            }
        }

        // Empieza a llover, y a él le llueve encima.
        boolean rain = level.isRaining();
        if (rain && !vista.llueve && !first && level.isRainingAt(pos.above())) {
            Mente.recelo(player, false, "empieza_a_llover");
        }
        vista.llueve = rain;

        boolean thunder = level.isThundering();
        if (thunder && !vista.truena && sky) {
            Mente.momento(player, true, "se_acerca_una_tormenta");
        }
        vista.truena = thunder;

        boolean under = !sky && pos.getY() < BAJO_TIERRA && level.dimensionType().hasSkyLight();
        boolean dark = level.getMaxLocalRawBrightness(pos) == 0;
        if (under && !vista.bajoTierra) {
            if (dark) {
                Mente.momento(player, true, "entra_a_una_cueva_sin_luz", "encuentra_la_entrada_de_una_cueva", "esta_a_oscuras",
                        "entra_bajo_tierra");
            } else {
                Mente.momento(player, false, "encuentra_la_entrada_de_una_cueva", "entra_bajo_tierra");
            }
        } else if (dark && !vista.aOscuras && !first) {
            Mente.recelo(player, false, "esta_a_oscuras");
        }
        vista.aOscuras = dark;
        if (under) {
            vista.segundosBajoTierra++;
        } else if (sky) {
            if (vista.segundosBajoTierra >= SEGUNDOS_EN_LA_CUEVA) {
                Mente.acto(player, Acto.SALIR_VIVO_DE_UNA_CUEVA);
            }
            vista.segundosBajoTierra = 0;
        }
        vista.bajoTierra = under;

        if (++vista.vueltas % 5 == 0) {
            // La ocasión es entrar al bosque, no estar en él: así, si esa vez no le tocaba hablar, lo intenta en la próxima
            // entrada y no cada cinco segundos.
            boolean bosque = level.getBiome(pos).is(BiomeTags.IS_FOREST);
            if (bosque && !vista.enBosque) {
                primero(player, PRIMER_BOSQUE, "entra_a_un_bosque_por_primera_vez");
            }
            vista.enBosque = bosque;
            lugares(player, level, pos, vista);
            player.getLastDeathLocation().filter(death -> death.dimension() == level.dimension()).map(GlobalPos::pos)
                    .ifPresent(death -> {
                        double distance = death.distSqr(pos);
                        if (distance > 48 * 48) {
                            vista.lejosDeDondeMurio = true;
                        } else if (distance < 6 * 6 && vista.lejosDeDondeMurio) {
                            vista.lejosDeDondeMurio = false;
                            Mente.momento(player, false, "vuelve_al_lugar_donde_murio");
                        }
                    });
        }
    }

    /** Tres minutos seguidos en el mismo bioma, contados en miradas de cinco segundos. */
    private static final int MIRADAS_PARA_QUEDARSE = 36;

    /**
     * Dentro de la mirada de cada cinco segundos: entrar a un bioma, quedarse en él y llegar a una aldea. La ocasión es el
     * cambio, no estar ahí. Solo en la superficie. Al entrar al mundo anota dónde está, sin decir nada.
     */
    private static void lugares(ServerPlayer player, ServerLevel level, BlockPos pos, Vista vista) {
        if (pos.getY() < BAJO_TIERRA) {
            return;
        }
        String bioma = level.getBiome(pos).unwrapKey().map(key -> key.location().getPath()).orElse("");
        boolean aldea = level.isVillage(pos);
        if (vista.bioma == null) {
            vista.bioma = bioma;
            vista.enAldea = aldea;
            return;
        }
        Context lugar = new Context(Map.of(), Set.of("bioma." + bioma));
        if (!bioma.equals(vista.bioma)) {
            vista.bioma = bioma;
            vista.vueltasEnBioma = 0;
            Mente.momento(player, false, lugar, "entra_a_un_bioma");
        } else if (++vista.vueltasEnBioma == MIRADAS_PARA_QUEDARSE) {
            Mente.momento(player, false, lugar, "se_queda_en_un_bioma");
        }
        if (aldea && !vista.enAldea) {
            // Solo al llegar se pregunta cuál es: la busca entre las aldeas que tienen una pieza justo ahí.
            net.minecraft.world.level.levelgen.structure.StructureStart inicio =
                    level.structureManager().getStructureWithPieceAt(pos, net.minecraft.tags.StructureTags.VILLAGE);
            if (inicio.isValid()) {
                net.minecraft.resources.ResourceLocation id = level.registryAccess()
                        .registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE).getKey(inicio.getStructure());
                if (id != null) {
                    Mente.momento(player, false, new Context(Map.of(), Set.of("aldea." + id.getPath())), "llega_a_una_aldea");
                }
            }
        }
        vista.enAldea = aldea;
    }

    private static boolean lejosDeCasa(ServerPlayer player) {
        BlockPos home = player.getRespawnPosition() != null && player.getRespawnDimension() == player.level().dimension()
                ? player.getRespawnPosition() : player.serverLevel().getSharedSpawnPos();
        return home.distSqr(player.blockPosition()) > LEJOS_DE_CASA * LEJOS_DE_CASA;
    }

    /** La pelea se apagó sola: si ningún enemigo suyo cayó y quedó malherido, huyó. */
    static void terminoLaPelea(ServerPlayer player, Vista vista) {
        boolean won = vista.vencio;
        vista.vencio = false;
        if (vista.mato) {
            // Venció a un enemigo: se dice ahora, porque en pelea el libro calla.
            vista.mato = false;
            if (player.isAlive()) {
                Mente.recelo(player, false, "vence_a_un_enemigo");
            }
        }
        if (vista.zombiPorPoco) {
            // Ahora sí puede hablar: durante la pelea calla.
            vista.zombiPorPoco = false;
            primero(player, PRIMER_ZOMBI, "vence_a_su_primer_zombi_por_poco");
        }
        if (!won && player.isAlive()) {
            Map<String, Integer> numbers = new HashMap<>();
            numbers.put("vida", Math.round(player.getHealth() * 100 / player.getMaxHealth()));
            numbers.put("hambre", player.getFoodData().getFoodLevel());
            Mente.hecho(player, "huye_de_combate", numbers, Set.of(), null);
        }
    }

    /** Un hecho ya interpretado: a qué momentos del libro corresponde y si lo acerca o lo aleja. */
    static void juzgado(ServerPlayer player, String fact, @Nullable MeaningDef meaning, Context context, @Nullable Object detalle) {
        if (meaning == null) {
            return;
        }
        if (fact.equals("mata_animal_manso")) {
            boolean cow = Boolean.TRUE.equals(detalle);
            if (meaning.trust() < 0) {
                // Mientras desconfía, primero lo dice: herido, hoy ya no conversa.
                Mente.reproche(player, "mata_un_animal_sin_hambre");
                Mente.agravio(player, Agravio.MATAR_ANIMALES_SIN_NECESIDAD);
                if (cow) {
                    Mente.momento(player, false, context, "mata_una_vaca_sin_hambre_y_deja_todo_en_el_suelo",
                            "mata_un_animal_sin_hambre_y_deja_todo_en_el", "mata_un_animal_por_diversion");
                } else {
                    Mente.momento(player, false, context, "mata_un_animal_sin_hambre_y_deja_todo_en_el",
                            "mata_un_animal_por_diversion");
                }
            } else if (cow && context.marks().contains("despues.recoge_carne")) {
                Mente.momento(player, false, context, "mata_una_vaca_con_hambre_y_usa_la_carne");
            }
        } else if (fact.equals("huye_de_combate") && context.numbers().getOrDefault("vida", 100) <= 35) {
            Mente.momento(player, false, context, "huye_con_heridas_graves");
        }
    }

    /** El jugador murió de verdad (si otro mod lo salvó, este aviso no llega): un aviso sin juzgar queda ignorado. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onPlayerDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            Mente.murio(player);
        }
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        // El enemigo que venía por un jugador cayó, por la causa que sea (otro jugador, una caída, el sol): ese jugador no
        // huyó. Se mira solo a quién perseguía el que murió: no se busca a nadie.
        if (event.getEntity() instanceof Enemy && event.getEntity() instanceof Mob mob
                && mob.getTarget() instanceof ServerPlayer hunted) {
            Mente.sesion(hunted).vista.vencio = true;
        }
        if (!(event.getSource().getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (event.getEntity() instanceof Enemy) {
            Mente.sesion(player).vista.vencio = true;
            Mente.sesion(player).vista.mato = true;
            Mente.vencio(player);
            if (player.getHealth() <= PODIA_MATARTE) {
                Mente.acto(player, Acto.VENCER_ALGO_QUE_PODIA_MATARTE);
            }
            if (event.getEntity() instanceof Zombie && player.getHealth() <= POR_POCO && falta(player, PRIMER_ZOMBI)) {
                // En pelea el libro calla: se guarda en la sesión y se dice cuando la pelea termina.
                Mente.sesion(player).vista.zombiPorPoco = true;
            }
        } else if (event.getEntity() instanceof Animal animal && !(animal instanceof Enemy)) {
            Map<String, Integer> numbers = new HashMap<>();
            numbers.put("hambre", player.getFoodData().getFoodLevel());
            numbers.put("vida", Math.round(player.getHealth() * 100 / player.getMaxHealth()));
            Set<String> marks = new HashSet<>();
            for (ItemStack stack : player.getInventory().items) {
                if (stack.isEdible()) {
                    marks.add("lleva_comida");
                    break;
                }
            }
            Mente.hecho(player, "mata_animal_manso", numbers, marks, animal instanceof Cow);
        }
    }

    @SubscribeEvent
    public static void onPickup(EntityItemPickupEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            Mente.despues(player, "mata_animal_manso", "despues.recoge_carne", 8);
        }
    }

    @SubscribeEvent
    public static void onEat(LivingEntityUseItemEvent.Finish event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getItem().is(Items.ROTTEN_FLESH)) {
            Mente.momento(player, false, "come_carne_podrida");
        }
    }

    @SubscribeEvent
    public static void onToolBreak(PlayerDestroyItemEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getOriginal().getItem() instanceof TieredItem
                && !primero(player, PRIMERA_HERRAMIENTA, "se_le_rompe_su_primera_herramienta")) {
            Mente.recelo(player, false, "rompe_una_herramienta");
        }
    }

    /**
     * Un golpe que deja al jugador con tres corazones o menos. Aquí solo se anota: el golpe todavía no se aplicó, y la frase
     * se decide en la comprobación de ese segundo, con la vida que de verdad le quedó.
     */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDamage(LivingDamageEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && !(player instanceof net.minecraftforge.common.util.FakePlayer)
                && player.getHealth() > POCA_VIDA && player.getHealth() - event.getAmount() <= POCA_VIDA) {
            Mente.sesion(player).vista.quedoConPocaVida = true;
        }
    }

    /** Despertó después de dormir de verdad en una cama, no de acostarse y levantarse. */
    @SubscribeEvent
    public static void onWakeUp(PlayerWakeUpEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && player.isSleepingLongEnough()) {
            Mente.sesion(player).vista.durmio = true;
            Mente.recelo(player, false, "duerme_en_una_cama");
        }
    }

    /** Murió y volvió. Volver del End sin morir no cuenta. */
    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && !event.isEndConquered()) {
            Mente.recelo(player, false, "muere_y_vuelve");
        }
    }

    @SubscribeEvent
    public static void onLightning(EntityJoinLevelEvent event) {
        if (event.getEntity() instanceof LightningBolt bolt && event.getLevel() instanceof ServerLevel level) {
            for (ServerPlayer player : level.players()) {
                if (player.distanceToSqr(bolt) < 24 * 24) {
                    Mente.momento(player, true, "cae_un_rayo_cerca");
                }
            }
        }
    }

    @SubscribeEvent
    public static void onAttack(AttackEntityEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getTarget() instanceof AbstractVillager) {
            Mente.momento(player, false, "golpea_a_un_aldeano");
        }
    }

    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (event.getPlayer() instanceof ServerPlayer player && event.getState().is(BlockTags.LOGS)) {
            Vista vista = Mente.sesion(player).vista;
            vista.tronco = event.getPos().immutable();
            vista.troncoCortado = player.level().getGameTime();
        }
    }

    @SubscribeEvent
    public static void onPlace(BlockEvent.EntityPlaceEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getPlacedBlock().is(BlockTags.SAPLINGS)) {
            Vista vista = Mente.sesion(player).vista;
            long now = player.level().getGameTime();
            if (vista.tronco != null && now - vista.troncoCortado < 10 * 60 * 20 && vista.tronco.distSqr(event.getPos()) <= 5 * 5) {
                vista.tronco = null;
                Mente.momento(player, false, "planta_un_arbol_donde_corto_otro");
            }
        }
    }

    @SubscribeEvent
    public static void onUseOnBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getItemStack().is(Items.FLINT_AND_STEEL)) {
            if (player.level().isRainingAt(event.getPos().above())) {
                Mente.momento(player, false, "intenta_encender_fuego_bajo_la_lluvia");
            } else {
                Mente.momento(player, false, "usa_fuego_junto_al_libro");
            }
        }
    }

    /**
     * Escucha después de Vaho ({@code magic/Mist}): si la nube canceló que el monstruo lo eligiera, este aviso no llega, y
     * el libro no avisa en falso.
     */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onTarget(LivingChangeTargetEvent event) {
        if (event.getNewTarget() instanceof ServerPlayer player && event.getEntity() instanceof Enemy && !Fights.recent(player)
                && Mente.puedeAvisar(player)) {
            Mente.momento(player, true, "escucha_un_monstruo_cerca");
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            Mente.olvidar(player);
        }
    }
}
