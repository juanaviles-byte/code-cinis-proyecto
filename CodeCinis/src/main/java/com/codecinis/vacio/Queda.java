package com.codecinis.vacio;

import com.codecinis.core.*;
import com.codecinis.core.vacio.*;
import com.codecinis.core.vacio.Camino.Abre;
import com.codecinis.core.vacio.Escena.Reverso;
import com.codecinis.hilo.Hilo;
import com.codecinis.magic.*;
import com.codecinis.memoria.Memoria;
import com.codecinis.mind.Mente;
import com.codecinis.vacio.Suyo.*;
import java.util.*;
import java.util.function.IntConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.*;
import net.minecraft.server.level.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.common.Tags;
import net.minecraftforge.fml.ModList;

/**
 * El camino del que Queda. Las visitas las pide siempre quien juega, con la vela. Aqui se decide todo: cada juego solo muestra lo que
 * recibe y devuelve que se contesto. Primero se guarda y despues se muestra.
 */
public final class Queda {
    /** Hasta donde llego, de 0 a 5. */ public static int etapa(ServerPlayer p) { return Suyo.de(p).c.etapa; }
    static final String V = "codecinis.vacio."; private static final String QUE = "vacio";
    /** Como se ve cada renglon de una visita. */ static final int CUENTA = 0, DICE = 1, PREGUNTA = 2, LIBRO = 3, USO = 4;
    private Queda() { }

    static int dia(ServerPlayer p) { return Memoria.dia(p.server); }
    static int clase(ServerPlayer p) { return p.getCapability(PlayerDataEvents.DATA).map(CodeCinisPlayerData::archetype).orElse(-1); }
    /** Un aviso corto de uso, en la linea del libro. */
    static void di(ServerPlayer p, String clave) { di(p, Component.translatable(clave)); }
    static void di(ServerPlayer p, Component c) { CompoundTag t = new CompoundTag(); t.putString("que", "dice"); t.putString("c", Component.Serializer.toJson(c)); Hilo.a(p, QUE, t); }
    /** Dos o tres renglones seguidos, sin abrir nada: lo que se cierra solo no interrumpe. */
    static void narra(ServerPlayer p, Component... l) { CompoundTag t = new CompoundTag(); t.putString("que", "narra"); ListTag q = new ListTag(); for (Component x : l) q.add(StringTag.valueOf(Component.Serializer.toJson(x))); t.put("l", q); Hilo.a(p, QUE, t); }
    static Component c(String k, Object... con) { return Component.translatable(V + k, con); }
    private static void libro(ServerPlayer p, String k) { Mente.anotar(p, c(k).getString()); }

    // ------------------------------------------------------------------ mostrar

    /** Una visita, o una escena: un dibujo, renglones y, al final, lo que se puede contestar. */
    static final class Hoja {
        final CompoundTag t = new CompoundTag(); private final ListTag pasos = new ListTag(), ops = new ListTag();
        Hoja(String dibujo) { t.putString("que", "muestra"); t.putString("dib", dibujo); }
        Hoja mas(int tipo, Component c) { CompoundTag x = new CompoundTag(); x.putInt("t", tipo); x.putString("c", Component.Serializer.toJson(c)); pasos.add(x); return this; }
        Hoja mas(int tipo, String k, Object... con) { return mas(tipo, c(k, con)); }
        Hoja op(Component c) { ops.add(StringTag.valueOf(Component.Serializer.toJson(c))); return this; }
        Hoja op(String... k) { for (String x : k) op(c(x)); return this; }
        void a(ServerPlayer p, Suyo u, IntConsumer f) { t.put("pasos", pasos); t.put("ops", ops); t.putInt("vez", ++u.vez); t.putInt("etapa", u.c.etapa); t.putBoolean("suave", u.suave); u.muestra = new Muestra(u.vez, f); Hilo.a(p, QUE, t); }
    }
    private static Hoja tres(Hoja h) { return h.op("op.0", "op.1", "op.2"); }
    static void cierraVista(ServerPlayer p, Suyo u) { if (u.muestra == null) return; u.muestra = null; CompoundTag t = new CompoundTag(); t.putString("que", "cierra"); Hilo.a(p, QUE, t); }

    // ------------------------------------------------------------------ el primer contacto

    /** Lo unico que empieza el. Se guarda antes de que se vea, y no se repite nunca. */
    static void nota(ServerPlayer p, Suyo u) {
        if (!u.c.puedeNotar(u.q.alguna, u.luna == dia(p) && u.solo)) return; if (Fights.inFight(p) || u.muestra != null) return;
        u.c.nota(dia(p)); u.recuerda(dia(p), V + "e1.senal", ""); u.guarda(p); cuenta(p); di(p, V + "aviso.linea");
    }
    private static void primera(ServerPlayer p, Suyo u) {
        if (u.c.etapa != 1 || u.c.hecha || u.c.cerrado) return; tres(new Hoja("umbral").mas(CUENTA, "e1.senal").mas(DICE, "e1.dice")).a(p, u, i -> {
            if (!u.c.responde(i)) return; if (i == Camino.CALLA) { u.sinLetra = dia(p); u.cronica.removeIf(r -> r.clave().equals(V + "e1.senal")); } u.guardado = true; u.guarda(p); boolean salio = Hueco.saca(p, u);
            new Hoja("umbral").mas(i == Camino.CALLA ? CUENTA : DICE, "e1.r" + i).mas(LIBRO, "e1.libro").mas(USO, salio ? "aviso.hueco" : "aviso.hueco_libro").a(p, u, null); cuenta(p); });
    }
    /** La pagina pegada, que solo se lee a oscuras. */
    private static void lee(ServerPlayer p, Suyo u) { if (!u.c.lee(oscuro(p), dia(p))) { di(p, V + "aviso.luz"); return; } u.guarda(p); new Hoja("umbral").mas(DICE, "e2.dice").mas(USO, "aviso.enciende").a(p, u, null); cuenta(p); }
    static boolean oscuro(ServerPlayer p) { return VelaNegra.cerca(p.level(), p.blockPosition()) || p.level().getMaxLocalRawBrightness(p.blockPosition()) <= 3; }

    // ------------------------------------------------------------------ la vela

    /** Bajo techo, sin nadie malo cerca y fuera de una pelea. Nulo si se puede. */
    static String falta(ServerPlayer p, boolean techo) {
        if (Fights.inFight(p)) return "aviso.pelea"; if (!p.level().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(16, 8, 16), q -> q instanceof Enemy && q.isAlive()).isEmpty()) return "aviso.cerca";
        return techo && p.level().canSeeSky(p.blockPosition().above()) ? "aviso.techo" : null;
    }
    static void vela(ServerPlayer p, @org.jetbrains.annotations.Nullable BlockPos b) {
        Suyo u = Suyo.de(p); if (u.c.cerrado || u.c.etapa == 0) { return; } boolean puesto = enSuPuesto(p); String f = falta(p, !puesto); if (f != null) { di(p, V + f); return; }
        if (u.c.etapa == 5 && u.c.fin == 0 && !puesto && casiEnSuPuesto(p)) { di(p, V + "aviso.arriba"); return; }
        int d = dia(p); if (u.c.etapa == 2) u.ultima = laUltima(p, u); boolean pendiente = !u.encargo.isEmpty() || pide(p, u);
        Abre a = u.c.que(d, dondeTermino(p, u), !u.ultima.isEmpty(), pendiente, puesto, u.charlo); u.c.abre(a, d); u.guarda(p);
        switch (a) {
            case SEGUNDA -> segunda(p, u); case TERCERA -> tercera(p, u); case CUARTA -> cuarta(p, u); case QUINTA -> quinta(p, u); case CHARLA -> charla(p, u);
            case PRIMERO -> di(p, V + (u.c.hecha ? "aviso.pagina" : "aviso.linea")); case MANANA -> di(p, V + "aviso.manana"); case PENDIENTE -> di(p, V + "aviso.pendiente");
            case LUGAR -> di(p, V + (u.c.fin == 0 && u.c.etapa == 5 ? ModList.get().isLoaded("twilightforest") ? "aviso.puesto" : "aviso.puesto2" : u.c.etapa == 2 ? "aviso.lugar" : "aviso.manana")); default -> { } }
        cuenta(p);
    }
    private static final int[] FONDO = {0, 1, 2, 3, 4, 8, 6, 4, 7, 3, 5, 4, 3, 4, 9, 5, 2, 5, 2, 2, 4, 5, 6, 3, 7, 2, 0, 6, 4, 2, 6, 4, 5, 0, 7, 3, 0, 7, 4, 4}; private static final String[] DIBUJO = {"templo", "nieve", "mesa", "sala", "campo", "colina", "pieza", "oscuro", "armas", "rastro"};

    private static void segunda(ServerPlayer p, Suyo u) {
        int n = clase(p); boolean hay = n >= 0 && n < FONDO.length; Hoja h = new Hoja(hay ? DIBUJO[FONDO[n]] : "umbral"); h.t.putInt("clase", n);
        // La que todavia no tiene visita escrita recibe la de su etapa, sin nada inventado.
        if (hay) h.mas(CUENTA, "visita." + n + ".ve").mas(DICE, "visita." + n + ".dice").mas(PREGUNTA, "visita." + n + ".pregunta"); else h.mas(DICE, "e2.dice");
        tres(h).a(p, u, i -> { if (!u.c.responde(i)) return; u.charlo = dia(p); u.guarda(p); Hueco.revisa(p, u); Hoja r = new Hoja(h.t.getString("dib")).mas(i == Camino.CALLA ? CUENTA : DICE, "e2.r" + i).mas(LIBRO, "e2.libro"); r.a(p, u, null); cuenta(p); });
    }

    // ------------------------------------------------------------------ la ultima vez

    /** Algo cierto de esta partida. Se elige una vez y se guarda. */
    private static String laUltima(ServerPlayer p, Suyo u) {
        List<String> l = new ArrayList<>(); if (u.antorcha != null && u.casa != null && u.antorcha.mundo.equals(u.casa.mundo) && u.antorcha.b.closerThan(u.casa.b, 32)) l.add("antorcha"); if (u.puerta != null) l.add("puerta"); if (u.casa != null) l.add("cama"); if (p.getInventory().hasAnyMatching(s -> s.getItem() instanceof PickaxeItem)) l.add("herramienta"); if (u.sendero != null) l.add("sendero"); if (!u.bestia.isEmpty()) l.add("animal");
        return l.isEmpty() ? "" : l.get(p.getRandom().nextInt(l.size()));
    }
    /** Donde algo suyo termino, o una ruina de gente que ya no esta. */
    private static boolean dondeTermino(ServerPlayer p, Suyo u) { for (Sitio s : u.fines) if (s.cerca(p, 24)) return true; return en(p, k -> k.getNamespace().equals("dungeons_arise")); }
    private static boolean en(ServerPlayer p, java.util.function.Predicate<ResourceLocation> q) { ServerLevel l = p.serverLevel(); var r = l.registryAccess().registryOrThrow(Registries.STRUCTURE); for (var s : l.structureManager().getAllStructuresAt(p.blockPosition()).keySet()) { ResourceLocation k = r.getKey(s); if (k != null && q.test(k)) return true; } return false; }

    private static void tercera(ServerPlayer p, Suyo u) {
        tres(new Hoja("sombra").mas(CUENTA, u.ultima.equals("animal") ? c("e3.animal", u.bestia) : c("e3." + u.ultima)).mas(DICE, "e3.dice").mas(USO, "aviso.recuerdo")).a(p, u, i -> tercera(p, u, i));
    }
    private static void tercera(ServerPlayer p, Suyo u, int i) {
        if (i == Camino.CALLA) { if (!u.c.responde(i)) return; u.cronica.add(new Recuerdo(dia(p), "", "", true)); u.charlo = dia(p); u.guarda(p); new Hoja("sombra").mas(CUENTA, "e3.r2").mas(LIBRO, "e3.libro").a(p, u, null); cuenta(p); return; }
        // Aceptar y discutir llevan a elegir. Nada se entrega sin elegirlo, y se puede no entregar nada.
        Hoja h = new Hoja("sombra"); if (i == Camino.DISCUTE) h.mas(DICE, "e3.r1"); recuerdos(p, u, h.mas(USO, "aviso.elige"), "op.ninguno", r -> {
            if (!u.c.responde(i)) return; if (r >= 0) entrega(u, r); u.charlo = dia(p); u.guarda(p); Hoja f = new Hoja("sombra"); if (r >= 0 && i == Camino.ACEPTA) f.mas(DICE, "e3.r0"); if (r >= 0) f.mas(LIBRO, "e3.libro"); else f.mas(USO, "aviso.nada"); f.a(p, u, null); cuenta(p); });
    }
    /** La lista de lo que recuerda, y al final no entregar. Contesta el lugar en la Cronica, o -1. */
    private static void recuerdos(ServerPlayer p, Suyo u, Hoja h, String no, IntConsumer f) {
        List<Integer> son = new ArrayList<>(); for (int i = 0; i < u.cronica.size(); i++) if (!u.cronica.get(i).hueco() && !u.cronica.get(i).clave().equals(V + "e1.senal")) son.add(i); while (son.size() > 9) son.remove(0);
        for (int i : son) h.op(c("dia", u.cronica.get(i).dia() + 1, u.cronica.get(i).dice())); h.op(no); h.t.putBoolean("lista", true); h.a(p, u, n -> f.accept(n >= 0 && n < son.size() ? son.get(n) : -1));
    }
    private static Component entrega(Suyo u, int i) { Recuerdo r = u.cronica.get(i); u.cronica.set(i, new Recuerdo(r.dia(), "", "", true)); return r.dice(); }

    // ------------------------------------------------------------------ lo pendiente

    /** Busca algo que de verdad quedo a medias. */
    private static boolean pide(ServerPlayer p, Suyo u) {
        int d = dia(p); if (!(u.c.etapa == 3 && u.c.hecha && d > u.c.desde || u.c.etapa == 4 && !u.c.hecha)) return false;
        for (Sitio s : u.luces) if (d - s.dia >= 2 && !s.cerca(p, 48)) { u.encargo = "luz"; u.encargoEn = s; return true; }
        CodeCinisColecciones.Entry e = CodeCinisColecciones.get(p.server).of(p.getUUID()); for (int m = 1; m <= 64; m++) if (e.missionSlot(m) >= 0) { u.encargo = "promesa"; u.mision = m; return true; }
        if (u.vecino != null && d - u.vecino.dia >= 3) { u.encargo = "visita"; u.encargoEn = u.vecino; return true; }
        if (u.obra != null && u.obra.dia < d && u.enObra >= 6) { u.encargo = "obra"; u.encargoEn = u.obra; u.encargoVan = 0; return true; } return false;
    }
    /** El nombre del lugar, si se puede saber sin cargarlo. */
    static Component lugar(ServerPlayer p, Sitio s) { ServerLevel l = p.server.getLevel(ResourceKey.create(Registries.DIMENSION, new ResourceLocation(s.mundo))); if (l != null) { var k = l.getUncachedNoiseBiome(s.b.getX() >> 2, s.b.getY() >> 2, s.b.getZ() >> 2).unwrapKey(); if (k.isPresent()) return Component.translatable(k.get().location().toLanguageKey("biome")); } return c("lejos"); }

    private static Component encargo(ServerPlayer p, Suyo u) { return u.encargo.equals("luz") ? c("e4.luz", lugar(p, u.encargoEn), dia(p) - u.encargoEn.dia) : c("e4." + u.encargo); }
    private static void cuarta(ServerPlayer p, Suyo u) {
        tres(new Hoja("umbral").mas(DICE, "e4.dice").mas(DICE, encargo(p, u))).a(p, u, i -> {
            if (i == Camino.DISCUTE) { motivo(p, u, true); return; } if (!u.c.responde(i)) return; u.charlo = dia(p); u.guarda(p); new Hoja("umbral").mas(LIBRO, "e4.libro").mas(USO, "aviso.encargo").a(p, u, null); cuenta(p); });
    }
    /** Negarse tambien abre lo que sigue. Se puede antes de empezar o despues, desde el libro. */
    private static void motivo(ServerPlayer p, Suyo u, boolean primero) {
        if (u.c.etapa != 4) return; new Hoja("umbral").mas(USO, "aviso.motivo").op("e4.motivo0", "e4.motivo1", "e4.motivo2").a(p, u, i -> { if (i < 0 || i > 2 || u.c.etapa != 4 || primero && !u.c.responde(Camino.DISCUTE)) return; u.charlo = dia(p); resuelve(p, u); new Hoja("umbral").mas(DICE, "e4.m" + i).mas(LIBRO, "e4.libro").mas(USO, ModList.get().isLoaded("twilightforest") ? "aviso.puesto" : "aviso.puesto2").a(p, u, null); });
    }
    private static void resuelve(ServerPlayer p, Suyo u) { if (!u.c.resuelve(dia(p))) return; u.encargo = ""; u.encargoEn = null; u.guarda(p); cuenta(p); }
    static void cumple(ServerPlayer p, Suyo u) { if (u.c.etapa != 4 || !u.c.hecha || u.encargo.isEmpty()) return; resuelve(p, u); di(p, V + "aviso.cumplido"); }

    // ------------------------------------------------------------------ la ultima visita

    private static boolean castillo() { return ModList.get().isLoaded("twilightforest"); }
    private static boolean casiEnSuPuesto(ServerPlayer p) { return en(p, k -> castillo() ? k.toString().equals("twilightforest:final_castle") : k.getPath().equals("ancient_city")); }
    /** Arriba del castillo; o, si ese mundo falta, junto al gran marco de la ciudad. */
    static boolean enSuPuesto(ServerPlayer p) {
        Suyo u = Suyo.de(p); if (u.c.etapa != 5 || u.c.fin != 0 || u.c.cerrado || !casiEnSuPuesto(p)) return false; BlockPos b = p.blockPosition();
        if (castillo()) return b.getY() >= p.level().getHeight(Heightmap.Types.MOTION_BLOCKING, b.getX(), b.getZ()) - 1;
        for (BlockPos q : BlockPos.withinManhattan(b, 9, 6, 9)) if (p.level().getBlockState(q).is(Blocks.REINFORCED_DEEPSLATE)) return true; return false;
    }
    static void quinta(ServerPlayer p, Suyo u) {
        if (u.c.hecha) { fin(p, u); return; } Hoja h = new Hoja("puesto"); if (castillo()) h.mas(CUENTA, "e5.ve"); for (int i = 1; i <= 4; i++) h.mas(DICE, "e5.d" + i);
        tres(h).a(p, u, i -> { if (!u.c.responde(i)) return; u.guarda(p); fin(p, u); });
    }
    private static final int[] PARTES = {0, 5, 5, 5};
    private static void fin(ServerPlayer p, Suyo u) {
        int f = u.c.cual(); Hoja h = new Hoja("puesto"); for (int i = 1; i <= PARTES[f]; i++) h.mas(CUENTA, "fin." + f + ".t" + i);
        // Ser testigo cuesta un recuerdo: se elige cual, y se puede volver otro dia.
        if (f == Camino.TESTIGO && u.cronica.stream().anyMatch(r -> !r.hueco() && !r.clave().equals(V + "e1.senal"))) { recuerdos(p, u, h.mas(USO, "aviso.testigo"), "op.despues", r -> { if (r < 0) return; Component era = entrega(u, r); termina(p, u, new Hoja("puesto").mas(DICE, "fin.1.cuesta", Component.literal("“").append(era).append("”"))); }); return; }
        termina(p, u, f == Camino.TESTIGO ? h : h.mas(DICE, "fin." + f + ".cuesta"));
    }
    private static void termina(ServerPlayer p, Suyo u, Hoja h) { if (!u.c.termina()) return; u.charlo = dia(p); if (u.c.fin == Camino.SILENCIO) u.q.pegada = null; u.recuerda(dia(p), V + "cronica.puesto", ""); u.guarda(p); h.mas(LIBRO, "fin." + u.c.fin + ".libro").mas(USO, "don." + u.c.fin).a(p, u, null); cuenta(p); }

    // ------------------------------------------------------------------ las visitas cortas

    private static void charla(ServerPlayer p, Suyo u) {
        List<Integer> l = new ArrayList<>(); for (int i = 0; i < 15; i++) if ((u.frases >> i & 1) == 0) l.add(i); if (l.isEmpty()) { u.frases = 0; for (int i = 0; i < 15; i++) l.add(i); }
        int f = l.get(p.getRandom().nextInt(l.size())); u.frases |= 1L << f; u.charlo = dia(p); u.guarda(p); preguntale(p, u, new Hoja("umbral").mas(DICE, "frase." + (f + 1)));
    }
    /** Lo que se le puede preguntar. A veces no contesta: lo que ocurre es la respuesta. */
    private static void preguntale(ServerPlayer p, Suyo u, Hoja h) {
        List<Integer> l = new ArrayList<>(); for (int i = 0; i < 6; i++) if ((u.silencios >> i & 1) == 0 && (i < 5 || u.c.etapa >= 3)) l.add(i); for (int i : l) h.op("silencio." + (i + 1) + ".que"); h.op("op.irse"); h.t.putBoolean("lista", true);
        h.a(p, u, n -> { if (n < 0 || n >= l.size()) { u.muestra = null; cierraVistaSola(p); return; } int i = l.get(n); u.silencios |= 1L << i; u.guarda(p); Hoja r = new Hoja("umbral"); if (i < 5) r.mas(CUENTA, "silencio." + (i + 1) + ".pasa"); else for (int k = 1; k <= 5; k++) r.mas(DICE, "origen." + k); r.a(p, u, null); });
    }
    private static void cierraVistaSola(ServerPlayer p) { CompoundTag t = new CompoundTag(); t.putString("que", "cierra"); Hilo.a(p, QUE, t); }

    // ------------------------------------------------------------------ los dones

    /** Un enemigo comun casi vencido, o algo que iba a apagarse. Una vez al dia, y solo se gasta si ocurre. */
    private static void don(ServerPlayer p, Suyo u) {
        if (u.c.cerrado || !Hueco.enMano(p)) return; int d = dia(p); if (u.uso == d) { di(p, V + "aviso.don_manana"); return; }
        if (u.c.fin == Camino.TESTIGO) {
            LivingEntity q = mira(p); if (q == null) { di(p, V + "aviso.don_nadie"); return; } u.uso = d; u.guarda(p); q.invulnerableTime = 0; q.hurt(p.damageSources().indirectMagic(p, p), q.getMaxHealth() * 20 + 100); if (q.isAlive()) q.kill();
        } else if (u.c.fin == Camino.TODAVIA) {
            MobEffectInstance e = p.getActiveEffects().stream().filter(x -> x.getEffect().getCategory() == MobEffectCategory.BENEFICIAL && !x.isInfiniteDuration() && !x.isAmbient() && !x.getEffect().isInstantenous() && !(clave(x).equals(u.apagada) && d <= u.apagadaDia)).min(Comparator.comparingInt(MobEffectInstance::getDuration)).orElse(null); long h = p.server.overworld().getDayTime() % 24000; int falta = (int) (24000 - h);
            if (e != null && e.getDuration() < falta) { u.uso = d; u.apagada = clave(e); u.apagadaDia = d + 1; u.guarda(p); p.addEffect(new MobEffectInstance(e.getEffect(), falta, e.getAmplifier(), e.isAmbient(), e.isVisible(), e.showIcon())); di(p, c("aviso.don_dura", Component.translatable(e.getDescriptionId()))); }
            // Sin nada que lo acompane, dura la vela que tenga al lado.
            else { BlockPos b = VelaNegra.halla(p.level(), p.blockPosition()); if (b == null) { di(p, V + "aviso.don_nada"); return; } u.uso = d; u.guarda(p); VelaNegra.enciende(p.serverLevel(), b, p.level().getBlockState(b), falta); di(p, c("aviso.don_dura", Component.translatable("block.codecinis.vela_negra"))); }
        } cuenta(p);
    }
    private static String clave(MobEffectInstance e) { return e.getDescriptionId(); }
    @org.jetbrains.annotations.Nullable private static LivingEntity mira(ServerPlayer p) {
        var o = p.getEyePosition(); var m = p.getLookAngle(); LivingEntity r = null; double mejor = 64; for (LivingEntity q : p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(8), q -> q instanceof Enemy && !ConjurosDelReves.perdona(p, q) && !q.hasCustomName() && !q.getType().is(Tags.EntityTypes.BOSSES) && q.canChangeDimensions() && q.getMaxHealth() <= 50 && q.getHealth() < q.getMaxHealth() * .25F)) { var v = q.getBoundingBox().getCenter().subtract(o); double d = v.lengthSqr(); if (d < mejor && v.normalize().dot(m) > .93 && p.hasLineOfSight(q)) { mejor = d; r = q; } } return r;
    }

    // ------------------------------------------------------------------ lo que se pide desde el libro

    static void atiende(ServerPlayer p, CompoundTag t) {
        Suyo u = Suyo.de(p); switch (t.getString("hace")) {
            case "responde" -> { Muestra m = u.muestra; if (m == null || m.vez() != t.getInt("vez")) return; u.muestra = null; if (m.alContestar() != null) m.alContestar().accept(t.getInt("op")); }
            case "deja" -> { if (u.muestra != null && u.muestra.vez() == t.getInt("vez")) u.muestra = null; }
            case "linea" -> primera(p, u); case "lee" -> lee(p, u); case "pega" -> Vislumbres.abre(p, u);
            case "hueco" -> { if (!Hueco.saca(p, u)) di(p, V + "aviso.sin_lugar"); cuenta(p); }
            case "vela" -> { if (hazVela(p, u)) cuenta(p); else di(p, V + "aviso.vela"); }
            case "motivo" -> motivo(p, u, false);
            case "pared" -> { if (u.encargo.equals("obra")) cumple(p, u); }
            case "cierra" -> { if (u.c.etapa < 1) return; u.c.cierra(); u.muestra = null; Hueco.alCaer(p, u); u.guarda(p); di(p, V + "aviso.cerrado"); cuenta(p); }
            case "suave" -> { u.suave = !u.suave; u.guarda(p); cuenta(p); }
            case "don" -> don(p, u);
            case "reverso" -> reverso(p, u, t.getInt("r"));
            case "marca" -> { int r = t.getInt("r"); if (r >= 0 && r < 8) { ConjurosDelReves.marca(p, Reverso.values()[r]); di(p, V + "aviso.marcado"); } }
            case "cierra_una" -> Vislumbres.cierraEn(p, u, t.getString("como"));
            default -> { Sucesos.leeDeNoche(p); cuenta(p); } }
    }
    /** Con este libro en la mano, un Reverso gasta Quietud y no Brasa. */
    private static void reverso(ServerPlayer p, Suyo u, int r) { if (r < 0 || r >= 8 || !Hueco.enMano(p) || !u.q.sabe.contains(Reverso.values()[r])) return; Reverso q = Reverso.values()[r]; if (u.quietud < q.brasa) { di(p, V + "aviso.quietud"); return; } if (!Reversos.lanza(p, q, 1)) { di(p, "codecinis.page.reverso_" + q.id() + ".falta"); return; } u.quietud -= q.brasa; u.guarda(p); quietud(p, u); }
    /** Una vela cualquiera, tinta y carbon. Se hace en el libro: no hay receta que la cuente antes de tiempo. */
    private static boolean hazVela(ServerPlayer p, Suyo u) {
        if (u.c.etapa < 1 || !u.c.hecha && u.c.etapa == 1 || u.c.cerrado) return false; var v = p.getInventory(); boolean libre = p.getAbilities().instabuild; int a = -1, b = -1, c = -1;
        for (int i = 0; i < v.getContainerSize(); i++) { ItemStack s = v.getItem(i); if (a < 0 && s.is(net.minecraft.tags.ItemTags.CANDLES)) a = i; if (b < 0 && s.is(Items.INK_SAC)) b = i; if (c < 0 && (s.is(Items.CHARCOAL) || s.is(Items.COAL))) c = i; }
        if (!libre && (a < 0 || b < 0 || c < 0)) return false; if (!libre) { v.removeItem(a, 1); v.removeItem(b, 1); v.removeItem(c, 1); } ItemStack s = new ItemStack(ConectaVacio.VELA_COSA.get()); if (!v.add(s)) p.drop(s, false); return true;
    }

    static void quietud(ServerPlayer p, Suyo u) { CompoundTag t = new CompoundTag(); t.putString("que", "quietud"); t.putInt("n", u.quietud); Hilo.a(p, QUE, t); }
    /** Todo lo que su libro puede mostrar, y nada mas. */
    static void cuenta(ServerPlayer p) {
        Suyo u = Suyo.de(p); int d = dia(p); CompoundTag t = new CompoundTag(); t.putString("que", "estado"); t.putInt("etapa", u.c.etapa); t.putBoolean("hecha", u.c.hecha); t.putInt("fin", u.c.fin); t.putBoolean("cerrado", u.c.cerrado); t.putBoolean("guardado", u.guardado); t.putBoolean("suave", u.suave); t.putInt("hojas", u.c.hojas(d)); t.putInt("quietud", u.quietud); t.putBoolean("sin_letra", u.sinLetra == d); t.putBoolean("uso", u.uso == d);
        t.putBoolean("pegada", u.q.pegada != null); t.putBoolean("abrible", u.q.abrible(d)); t.putInt("sabe", bits(u.q.sabe)); t.putBoolean("acuerdate", u.cuidado == d); ListTag l = new ListTag(); for (Escena e : u.q.abiertas.keySet()) l.add(StringTag.valueOf(e.id())); t.put("abiertas", l);
        l = new ListTag(); for (Escena e : u.saberes) { CompoundTag x = new CompoundTag(); x.putString("e", e.id()); x.putBoolean("sabe", u.q.cerradas.contains(e)); l.add(x); } t.put("saberes", l);
        l = new ListTag(); for (Sitio s : u.cofres) if (s.dia >= 0) { CompoundTag x = new CompoundTag(); x.putInt("x", s.b.getX()); x.putInt("z", s.b.getZ()); x.putInt("n", s.dia); x.putBoolean("aqui", s.aqui(p.level())); l.add(x); } t.put("cofres", l);
        if (u.c.etapa > 0) { l = new ListTag(); for (Recuerdo r : u.cronica) { CompoundTag x = new CompoundTag(); x.putInt("d", r.dia()); x.putString("c", Component.Serializer.toJson(r.dice())); l.add(x); } t.put("cronica", l); }
        if (u.c.etapa == 4 && u.c.hecha && !u.encargo.isEmpty()) { t.putString("encargo", Component.Serializer.toJson(encargo(p, u))); t.putString("encargo_es", u.encargo); if (u.encargoEn != null) t.putString("donde", Component.Serializer.toJson(c("donde", u.encargoEn.b.getX(), u.encargoEn.b.getZ()))); }
        t.putBoolean("confia", Vislumbres.deConfianza(p) != null); t.putBoolean("altar", Vislumbres.altar(p)); Hilo.a(p, QUE, t);
    }
    private static int bits(Collection<Reverso> l) { int n = 0; for (Reverso r : l) n |= 1 << r.ordinal(); return n; }
}
