package com.codecinis.aprende;

import com.codecinis.core.cuerpos.Cuerpo;
import com.codecinis.maestro.Leccion41;
import com.codecinis.mas.Practica;
import com.codecinis.soberano.Leccion42;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.npc.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Las lecciones, una por una. Aqui se dice que pasa y que hay que lograr; lo que se lee esta en los textos. */
final class Lecciones {
    private Lecciones() { }
    private static final EntityType<? extends Mob> ZOMBI = EntityType.ZOMBIE;

    /** Un enemigo quieto al frente, y otro igual si ese cae antes de terminar. */
    private static void blanco(Ses s, EntityType<? extends Mob> t, double f, double r) { LivingEntity q = s.enemigo(t, f, r, true); q.setHealth(q.getMaxHealth()); }
    private static void queHaya(Ses s, EntityType<? extends Mob> t, double f, double r) { if (s.vivos() == 0) blanco(s, t, f, r); }
    private static LivingEntity primero(Ses s) { for (Entity e : s.seres) if (e instanceof LivingEntity q && q.isAlive() && !q.isRemoved()) return q; return null; }
    /** Mientras se muestra algo, la vista va hacia el blanco. */
    private static void apunta(Ses s) { LivingEntity q = primero(s); if (q != null) s.mira(q); }
    /** Enemigos de a poco, sin pasar de tres a la vez, hasta juntar los que pide el paso. */
    private static void oleada(Ses s, int total, EntityType<? extends Mob>... t) { int van = s.va("vence") + (int) s.vivos(); if (s.t() % 30 == 5 && van < total && s.vivos() < 3) { double r = (s.va("vence") * 5 + van * 3) % 13 - 6; s.enemigo(t[van % t.length], 9, r, false); } }
    private static void conBrasa(Ses s) { if (s.t() % 20 == 0 && s.brasa() < 60) s.brasa(100); }
    private static int paso(boolean b) { return b ? 1 : 0; }

    // ------------------------------------------------------------------ el libro: igual para todos

    private static Leccion libro() {
        return new Leccion("libro").que()
            .mira(90, s -> { long t = s.t(); if (t == 1) { s.chispa(); blanco(s, ZOMBI, 7, 0); } apunta(s); if (t == 35 || t == 65) com.codecinis.magic.Spells.cast(s.p); })
            .haz(1, s -> { s.limpia(); s.manoLibre(); }, s -> s.ve("libro"))
            .haz(2, s -> { s.chispa(); blanco(s, ZOMBI, 7, 0); }, s -> queHaya(s, ZOMBI, 7, 0), s -> s.va("conjuro"))
            .haz(1, s -> { s.limpia(); s.guarda.put("par", s.d().openPair()); }, s -> paso(s.d().openPair() != (int) s.guarda.getOrDefault("par", 0)))
            .usa(2, s -> { s.chispa(); s.enemigo(ZOMBI, 10, -3, false); s.enemigo(ZOMBI, 10, 3, false); }, s -> { conBrasa(s); oleada(s, 2, ZOMBI); }, s -> s.va("vence"))
            .haz(1, s -> { }, s -> 1 - s.ve("libro"));
    }

    // ------------------------------------------------------------------ la 41

    private static final List<Leccion> HONGOS = List.of(
        libro(),
        new Leccion("esporas").que()
            .mira(90, s -> { long t = s.t(); if (t == 1) { s.manoLibre(); blanco(s, ZOMBI, 2.3, 0); } apunta(s); if (t == 30 || t == 50 || t == 70) Leccion41.pega(s.p); })
            .haz(3, s -> { s.limpia(); blanco(s, ZOMBI, 2.6, 0); }, s -> queHaya(s, ZOMBI, 2.6, 0), s -> s.va("espora"))
            .usa(1, s -> { s.limpia(); s.frena(s.enemigo(ZOMBI, 9, 0, false)); }, s -> s.va("vence")),
        new Leccion("manda").que(s -> Leccion41.llama(s.p))
            .mira(110, s -> { long t = s.t(); if (t == 1) { s.manoLibre(); Leccion41.llama(s.p); blanco(s, ZOMBI, 8, 0); } if (t < 60) apunta(s); if (t == 40) Leccion41.manda(s.p); })
            .haz(1, s -> { s.limpia(); Leccion41.llama(s.p); blanco(s, ZOMBI, 8, 2); }, s -> queHaya(s, ZOMBI, 8, 2), s -> s.va("manda"))
            .usa(2, s -> { s.limpia(); Leccion41.sana(s.p); }, s -> oleada(s, 2, ZOMBI), s -> s.va("vence")),
        new Leccion("ordenes").que(s -> Leccion41.llama(s.p))
            .mira(80, s -> { long t = s.t(); s.mira(Vec3.atBottomCenterOf(s.bloque(4, 1, 0))); if (t == 1) s.manoLibre(); if (t == 40) Leccion41.manda(s.p); })
            .haz(1, s -> { Leccion41.llama(s.p); }, s -> paso(Leccion41.orden(s.p) == 1))
            .haz(1, s -> s.manoLibre(), s -> paso(Leccion41.orden(s.p) == 3))
            .haz(1, s -> { }, s -> paso(Leccion41.orden(s.p) == 0)),
        new Leccion("comida").que(s -> { Leccion41.llama(s.p); Leccion41.conHambre(s.p); })
            .mira(70, s -> { long t = s.t(); LivingEntity c = Leccion41.uno(s.p); if (c != null) s.mira(c); if (t == 40) Leccion41.come(s.p, new ItemStack(Items.BREAD)); })
            .haz(1, s -> { Leccion41.conHambre(s.p); s.ten(new ItemStack(Items.COOKED_BEEF, 4)); s.enMano(Items.COOKED_BEEF); }, s -> s.va("come"))
            .usa(2, s -> { Leccion41.conHambre(s.p); s.ten(new ItemStack(Items.APPLE, 4)); s.ten(new ItemStack(Items.COOKED_COD, 4)); s.enMano(Items.APPLE); }, s -> s.va("come")),
        new Leccion("siembra").que(s -> s.pone(s.bloque(3, 0, 0), Leccion41.cama().defaultBlockState()))
            .mira(110, s -> { long t = s.t(); BlockPos b = s.bloque(3, 0, 0); s.mira(Vec3.atCenterOf(b)); if (t == 25) Leccion41.muestra(s.p, b, 1); if (t == 50) Leccion41.muestra(s.p, b, 2); if (t == 75) Leccion41.muestra(s.p, b, 3); })
            .haz(1, s -> { Leccion41.muestra(s.p, s.bloque(3, 0, 0), 0); s.ten(Leccion41.espora(s.p, 2)); s.enMano(Leccion41.espora(s.p, 1).getItem()); }, s -> paso(Leccion41.cama(s.p, s.bloque(3, 0, 0)) >= 1))
            .haz(1, s -> { s.ten(new ItemStack(Items.WATER_BUCKET)); s.enMano(Items.WATER_BUCKET); }, s -> paso(Leccion41.cama(s.p, s.bloque(3, 0, 0)) >= 2))
            .haz(1, s -> { Leccion41.brota(s.p, s.bloque(3, 0, 0)); s.guarda.put("eran", Leccion41.cuantos(s.p)); s.manoLibre(); }, s -> { int eran = (int) s.guarda.getOrDefault("eran", 0); return paso(Leccion41.cuantos(s.p) > eran || eran >= Leccion41.TOPE); }),
        new Leccion("cae").que(s -> { Leccion41.llama(s.p); Leccion41.sana(s.p); })
            .mira(60, s -> { if (s.t() == 5) Leccion41.tumba(s.p); LivingEntity c = Leccion41.uno(s.p); if (c != null) s.mira(c); Leccion41.aguanta(s.p); })
            .haz(1, s -> { if (!Leccion41.caido(s.p)) Leccion41.tumba(s.p); s.manoLibre(); }, s -> Leccion41.aguanta(s.p), s -> paso(s.t() > 10 && !Leccion41.caido(s.p))),
        new Leccion("poderes").que()
            .haz(1, s -> { Leccion41.descansa(s.p); for (int r = -2; r <= 2; r += 2) blanco(s, ZOMBI, 4, r); }, s -> { conBrasa(s); queHaya(s, ZOMBI, 4, 0); }, s -> s.va("poder0"))
            .haz(1, s -> { s.limpia(); s.p.setHealth(8); }, Lecciones::conBrasa, s -> s.va("poder1"))
            .usa(1, s -> { for (int r = -5; r <= 5; r += 5) s.enemigo(ZOMBI, 8, r, false); }, s -> { conBrasa(s); if (s.vivos() == 0) s.enemigo(ZOMBI, 7, 0, false); }, s -> s.va("poder2")),
        new Leccion("vivero").que(s -> { s.pone(s.bloque(2, 0, 0), Leccion41.cama().defaultBlockState()); Leccion41.muestra(s.p, s.bloque(2, 0, 0), 2); })
            .usa(8, s -> { Leccion41.sana(s.p); Leccion41.llama(s.p); }, s -> { conBrasa(s); oleada(s, 8, ZOMBI, EntityType.SPIDER, ZOMBI, EntityType.SKELETON); }, s -> s.va("vence"))
    );

    // ------------------------------------------------------------------ la 42

    private static final List<Leccion> SIMA = List.of(
        libro(),
        new Leccion("arena").que()
            .mira(110, s -> { long t = s.t(); if (t == 1) { s.manoLibre(); for (int r = -1; r <= 1; r++) blanco(s, ZOMBI, 3, r * 1.4); } if (t == 60) { s.limpia(); blanco(s, ZOMBI, 9, 0); } apunta(s); if (t == 35 || t == 90) Leccion42.pega(s.p); })
            .haz(3, s -> { s.limpia(); blanco(s, ZOMBI, 3, 0); }, s -> queHaya(s, ZOMBI, 3, 0), s -> s.va("hiere"))
            .usa(3, s -> s.limpia(), s -> oleada(s, 3, ZOMBI), s -> s.va("vence")),
        new Leccion("corrupto").que()
            .mira(110, s -> { long t = s.t(); if (t == 1) { Leccion42.descansa(s.p); s.manoLibre(); blanco(s, ZOMBI, 8, 0); } if (t < 70) apunta(s); if (t == 40) Leccion42.llama(s.p); })
            .haz(1, s -> { s.limpia(); Leccion42.descansa(s.p); blanco(s, ZOMBI, 8, 2); }, s -> queHaya(s, ZOMBI, 8, 2), s -> s.va("corrupto"))
            .usa(2, s -> { s.limpia(); Leccion42.descansa(s.p); }, s -> { conBrasa(s); oleada(s, 2, ZOMBI); }, s -> s.va("vence")),
        new Leccion("corte").que(s -> { Leccion42.descansa(s.p); Leccion42.llama(s.p); })
            .haz(1, s -> blanco(s, ZOMBI, 9, 0), s -> { queHaya(s, ZOMBI, 9, 0); conCorrupto(s); }, s -> s.va("fuerte"))
            .haz(1, s -> { s.limpia(); Leccion42.descansa(s.p); }, s -> { if (s.va("recoge") == 0) conCorrupto(s); }, s -> s.va("recoge")),
        new Leccion("marea").que()
            .mira(80, s -> { long t = s.t(); if (t == 1) { Leccion42.descansa(s.p); s.manoLibre(); for (int r = -2; r <= 2; r += 2) blanco(s, ZOMBI, 7, r); } if (t < 40) apunta(s); if (t == 40) Leccion42.marea(s.p); })
            .haz(1, s -> { s.limpia(); Leccion42.descansa(s.p); for (int r = -2; r <= 2; r += 2) blanco(s, ZOMBI, 7, r); }, s -> { conBrasa(s); conCorrupto(s); queHaya(s, ZOMBI, 7, 0); }, s -> s.va("marea")),
        new Leccion("dobla").que()
            .haz(1, s -> { s.manoLibre(); herido(s, EntityType.SKELETON); }, s -> { if (s.vivos() == 0) herido(s, EntityType.SKELETON); }, s -> Math.max(s.va("dobla"), s.va("carta")))
            .haz(1, s -> { if (s.vivos() == 0) herido(s, EntityType.SKELETON); }, s -> { if (s.vivos() == 0 && s.va("carta") == 0) herido(s, EntityType.SKELETON); }, s -> Math.max(s.va("carta"), paso(Leccion42.tope(s.p, "minecraft:skeleton"))))
            .usa(1, s -> { s.limpia(); herido(s, EntityType.CREEPER); }, s -> { if (s.vivos() == 0 && s.va("carta") == 0) herido(s, EntityType.CREEPER); }, s -> Math.max(s.va("carta"), paso(Leccion42.tope(s.p, "minecraft:creeper")))),
        new Leccion("ser").que(s -> { Leccion42.carta(s.p, "minecraft:skeleton"); Leccion42.carta(s.p, "minecraft:creeper"); })
            .mira(170, s -> { long t = s.t(); if (t == 1) Leccion42.descansa(s.p); if (t == 10) Leccion42.ser(s.p, Cuerpo.COBRE); if (t == 125) Leccion42.vuelve(s.p); })
            .haz(1, s -> { Leccion42.descansa(s.p); s.manoLibre(); }, Lecciones::conBrasa, s -> paso(Leccion42.dentro(s.p)))
            .usa(2, s -> { }, s -> { conBrasa(s); oleada(s, 2, ZOMBI); }, s -> s.va("vence"))
            .haz(1, s -> s.limpia(), s -> paso(Leccion42.suyo(s.p)))
            .alFinal(s -> Leccion42.vuelve(s.p)),
        new Leccion("sima").que(s -> Leccion42.descansa(s.p))
            .usa(10, s -> { }, s -> { conBrasa(s); oleada(s, 10, ZOMBI, EntityType.SKELETON, EntityType.SPIDER); }, s -> s.va("vence")).alFinal(s -> Leccion42.vuelve(s.p))
    );
    private static void conCorrupto(Ses s) { if (s.t() % 40 == 20 && Leccion42.corte(s.p) == 0) { Leccion42.descansa(s.p); Leccion42.llama(s.p); } }
    private static void herido(Ses s, EntityType<? extends Mob> t) { LivingEntity q = s.enemigo(t, 4, 0, true); q.setHealth(q.getMaxHealth() * .3F); }

    static List<Leccion> deClase(int clase) { return clase == 42 ? SIMA : clase == 3 ? SELLO : HONGOS; }

    // ------------------------------------------------------------------ la 3

    private static int piezas(Ses s) { int n = 0; for (String q : new String[] {"peon", "torre", "alfil", "caballo", "dama"}) n += paso(s.va("pieza:" + q) > 0); return n; }
    private static final List<Leccion> SELLO = List.of(
        libro(),
        new Leccion("edicto").que()
            .haz(2, s -> s.manoLibre(), s -> s.va("punto"))
            .haz(1, s -> { s.manoLibre(); blanco(s, ZOMBI, 4, 0); }, s -> queHaya(s, ZOMBI, 4, 0), s -> s.va("edicto"))
            .usa(2, s -> s.limpia(), s -> { conBrasa(s); oleada(s, 2, ZOMBI); }, s -> s.va("vence")),
        new Leccion("piezas").que()
            .haz(1, s -> s.manoLibre(), Lecciones::conBrasa, s -> Math.min(1, piezas(s)))
            .haz(3, s -> { }, Lecciones::conBrasa, Lecciones::piezas)
            .usa(3, s -> s.limpia(), s -> { conBrasa(s); oleada(s, 3, ZOMBI); }, s -> s.va("vence")),
        new Leccion("trato").que(s -> { com.codecinis.canciller.Cancilleria.olvida(s.p); s.pone(s.bloque(4, 3, 0), Blocks.BELL.defaultBlockState()); vecino(s, VillagerProfession.FARMER, 3, 0); }, Lecciones::enCasa)
            .haz(1, s -> s.manoLibre(), Lecciones::enCasa, s -> s.va("conversa"))
            .haz(1, s -> { s.ten(new ItemStack(Items.EMERALD, 16)); s.ten(new ItemStack(Items.BREAD, 16)); s.manoLibre(); }, Lecciones::enCasa, s -> s.va("trato"))
            .que().alFinal(s -> com.codecinis.canciller.Cancilleria.olvida(s.p)),
        new Leccion("mesa").que()
            .haz(1, s -> { }, s -> s.ve("pagina:canciller"))
            .haz(3, s -> { }, s -> s.va("orden"))
            .usa(1, s -> { }, s -> s.va("batalla")),
        new Leccion("defensa").que()
            .usa(6, s -> { }, s -> { conBrasa(s); oleada(s, 6, ZOMBI, EntityType.SPIDER, ZOMBI, EntityType.SKELETON); }, s -> s.va("vence"))
    );

    // ------------------------------------------------------------------ las mecanicas

    private static Item cosa(String id) { return BuiltInRegistries.ITEM.get(new ResourceLocation(id)); }
    private static Villager vecino(Ses s, VillagerProfession q, double f, double r) { s.guarda.put("oficio", q); Villager v = EntityType.VILLAGER.create(s.l()); v.setVillagerData(v.getVillagerData().setProfession(q).setLevel(2)); v.setVillagerXp(10); s.pone(v, f, r); planta(v); return v; }
    private static void planta(Villager v) { quieto(v, net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED, 0); quieto(v, net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE, 1); }
    private static void quieto(LivingEntity q, net.minecraft.world.entity.ai.attributes.Attribute a, double v) { var x = q.getAttribute(a); if (x != null) x.setBaseValue(v); }
    /** Que no lo empujen fuera de su jardin. */ private static void enCasa(Ses s) { Villager v = elVecino(s); if (v == null) v = adopta(s); if (v == null) { if (s.t() % 20 == 10 && s.guarda.get("oficio") instanceof VillagerProfession o) vecino(s, o, 3, 0); return; } Vec3 c = s.en(3, 0); if (v.position().distanceTo(c) > .8) v.teleportTo(c.x, c.y, c.z); }
    private static Villager elVecino(Ses s) { for (Entity e : s.seres) if (e instanceof Villager v && !v.isRemoved()) return v; return null; }
    /** Otro mod cambia a los aldeanos por los suyos al aparecer: el que quedo en su lugar es el vecino de esta leccion. */
    private static Villager adopta(Ses s) { for (Villager v : s.l().getEntitiesOfClass(Villager.class, new net.minecraft.world.phys.AABB(BlockPos.containing(s.centro)).inflate(16))) { v.getPersistentData().putBoolean(Ses.DE_PRACTICA, true); s.seres.add(v); planta(v); return v; } return null; }
    private static final BlockState FOGATA = Blocks.CAMPFIRE.defaultBlockState();

    private static void olla(Ses s) { s.pone(s.bloque(3, 0, 0), FOGATA); s.pone(s.bloque(3, 0, 1), Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, 3)); Practica.vacia(s.l(), s.bloque(3, 0, 1)); }
    private static BlockPos caldero(Ses s) { return s.bloque(3, 0, 1); }
    private static ItemStack espada() { ItemStack e = new ItemStack(Items.IRON_SWORD); e.setDamageValue(120); return e; }

    static List<Leccion> mecanicas() { return com.codecinis.core.Edicion.hay() ? MECANICAS.stream().filter(l -> !l.id.equals("partes")).toList() : MECANICAS; }
    private static final List<Leccion> MECANICAS = List.of(
        libro(),
        new Leccion("brasa").que()
            .mira(90, s -> { long t = s.t(); if (t == 1) { s.brasa(40); s.chispa(); blanco(s, ZOMBI, 7, 0); } apunta(s); if (t == 30 || t == 50 || t == 70) com.codecinis.magic.Spells.cast(s.p); })
            .haz(1, s -> { s.limpia(); s.chispa(); s.brasa(30); blanco(s, ZOMBI, 7, 0); }, s -> queHaya(s, ZOMBI, 7, 0), s -> paso(s.va("conjuro") > 0 && s.brasa() < 18))
            .haz(1, s -> { s.limpia(); s.pone(s.bloque(2, 2, 0), FOGATA); s.brasa(4); }, s -> paso(s.brasa() >= 24))
            .usa(1, s -> { s.chispa(); s.brasa(0); s.frena(s.enemigo(ZOMBI, 7, 0, false)); }, s -> { if (s.brasa() > 6) s.brasa(0); if (s.vivos() == 0) s.frena(s.enemigo(ZOMBI, 7, 0, false)); }, s -> Math.max(s.va("debe"), paso(s.va("conjuro") >= 4)))
            .haz(3, s -> { s.limpia(); s.pone(s.bloque(2, 2, 0), FOGATA); s.brasa(60); Practica.debe(s.p, 3); }, s -> s.va("paga")).que(),
        new Leccion("caminos").que()
            .haz(1, s -> { }, s -> s.ve("pagina:caminos"))
            .haz(1, s -> { }, s -> s.ve("pagina:guia")),
        new Leccion("gente").que(s -> vecino(s, VillagerProfession.FARMER, 3, 0), Lecciones::enCasa)
            .haz(1, s -> s.manoVacia(), Lecciones::enCasa, s -> s.va("habla"))
            .haz(1, s -> { }, Lecciones::enCasa, s -> s.va("pregunta"))
            .que(),
        new Leccion("herrero").que(s -> vecino(s, VillagerProfession.WEAPONSMITH, 3, 0), Lecciones::enCasa)
            .haz(1, s -> { s.ten(espada()); s.ten(new ItemStack(Items.IRON_INGOT, 8)); s.ten(new ItemStack(Items.EMERALD, 8)); s.enMano(Items.IRON_SWORD); }, Lecciones::enCasa, s -> s.va("herrero"))
            .usa(1, s -> s.frena(s.enemigo(ZOMBI, 8, 2, false)), s -> s.va("vence")),
        new Leccion("yunque").que(s -> s.pone(s.bloque(3, 0, 0), Blocks.ANVIL.defaultBlockState()))
            .haz(1, s -> { s.ten(new ItemStack(Items.STONE_SWORD)); s.ten(new ItemStack(Items.COPPER_INGOT, 16)); s.enMano(Items.STONE_SWORD); }, s -> s.ve("pagina:herreria"))
            .haz(1, s -> { }, s -> s.va("trata"))
            .usa(1, s -> s.frena(s.enemigo(ZOMBI, 8, 2, false)), s -> s.va("vence")),
        new Leccion("caldero").que(Lecciones::olla)
            .mira(230, s -> { long t = s.t(); BlockPos b = caldero(s); s.mira(Vec3.atCenterOf(b).add(0, .4, 0)); if (t == 1) Practica.vacia(s.l(), b); if (t == 30) Practica.echa(s.p, b, new ItemStack(Items.HONEY_BOTTLE)); if (t == 55 || t == 75) Practica.echa(s.p, b, new ItemStack(Items.APPLE)); if (t == 110 || t == 142 || t == 174) Practica.revuelve(s.p, b); if (t == 215) Practica.echa(s.p, b, new ItemStack(Items.GLASS_BOTTLE)); })
            .haz(2, s -> { Practica.vacia(s.l(), caldero(s)); s.ten(new ItemStack(Items.APPLE, 8)); s.ten(new ItemStack(Items.SUGAR, 8)); s.enMano(Items.APPLE); }, s -> Practica.cosas(s.l(), caldero(s)))
            .haz(1, s -> s.manoLibre(), s -> Practica.aTiempo(s.l(), caldero(s)))
            .haz(1, s -> { s.ten(new ItemStack(Items.GLASS_BOTTLE, 3)); s.enMano(Items.GLASS_BOTTLE); if (Practica.cosas(s.l(), caldero(s)) == 0) s.guarda.put("vacio", 1); }, s -> s.va("envasa"))
            .usa(1, s -> { for (int k = 0; k < 9; k++) if (Practica.esBrebaje(s.p.getInventory().getItem(k))) { s.enMano(s.p.getInventory().getItem(k).getItem()); break; } }, s -> s.va("bebe")),
        new Leccion("materia").que()
            .mira(130, s -> { long t = s.t(); s.mira(Vec3.atCenterOf(s.bloque(4, 0, 1))); if (t == 1) for (int k = 0; k < 2; k++) s.pone(s.bloque(4, 0, k), Blocks.STONE_BRICKS.defaultBlockState()); if (t == 20 || t == 35 || t == 50) s.pone(s.bloque(4, 0, 6), Practica.materia(0, 6)); if (t == 80) { s.pone(s.bloque(4, 2, 0), Practica.materia(1, 8)); s.pone(s.bloque(4, 3, 0), Practica.materia(4, 8)); } })
            .haz(4, s -> { s.ten(Practica.materiaEnMano(0, 16)); s.enMano(Practica.materiaEnMano(0, 1).getItem()); }, s -> s.va("pone"))
            .usa(1, s -> s.ten(Practica.materiaEnMano(4, 16)), s -> { if (s.t() % 10 != 0) return; for (BlockPos b : BlockPos.betweenClosed(BlockPos.containing(s.centro).offset(-9, -1, -9), BlockPos.containing(s.centro).offset(9, 5, 9))) if (Practica.esMateria(s.l().getBlockState(b), 7)) { s.puse.putIfAbsent(b.immutable(), Blocks.AIR.defaultBlockState()); s.suma("costra", 1); return; } }, s -> s.va("costra"))
            .alFinal(s -> Mapa.barre(s.l(), BlockPos.containing(s.centro), 10)),
        new Leccion("partes").que()
            .haz(1, s -> { s.ten(new ItemStack(Items.SHEARS)); s.enMano(Items.SHEARS); if (s.clase() != 42) cuerpo(s); }, s -> { if (s.clase() == 42) { oleada(s, 40, ZOMBI, EntityType.SKELETON); conBrasa(s); } else if (s.t() % 100 == 99 && s.p.level().getEntities(s.p, s.p.getBoundingBox().inflate(12), Practica::esCadaver).isEmpty()) cuerpo(s); }, s -> s.clase() == 42 ? s.va("parte") : Practica.partesEncima(s.p))
            .haz(1, s -> { s.limpia(); s.guarda.put("eran", Practica.partes(s.p)); }, s -> paso(s.clase() == 42 || Practica.partes(s.p) > (int) s.guarda.getOrDefault("eran", 0)))
            .haz(1, s -> { }, s -> s.ve("pagina:cuerpos")),
        new Leccion("cartas").que()
            .haz(1, s -> { s.ten(Practica.carta(4)); s.enMano(Practica.carta(1).getItem()); s.enemigo(EntityType.SHEEP, 3, 0, true); }, s -> queHaya(s, EntityType.SHEEP, 3, 0), s -> s.va("captura"))
            .usa(1, s -> { s.limpia(); s.ten(Practica.carta(4)); herido(s, ZOMBI); }, s -> { if (s.vivos() == 0 && s.va("captura") == 0) herido(s, ZOMBI); }, s -> s.va("captura"))
            .haz(1, s -> s.limpia(), s -> Practica.enMazo(s.p)),
        new Leccion("duelo").que()
            .haz(1, s -> { }, s -> s.ve("pagina:mazo"))
            .usa(1, s -> s.guarda.put("eran", Practica.duelos(s.p)), s -> paso(Practica.duelos(s.p) > (int) s.guarda.getOrDefault("eran", 0))),
        new Leccion("arcanos").que(s -> { s.pone(s.bloque(3, 0, 0), Practica.altar().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, net.minecraft.core.Direction.fromYRot(s.yaw + 180))); Practica.olvidaArcano(s.p); })
            .haz(1, s -> { }, s -> s.ve("pagina:arcano"))
            .haz(1, s -> { }, s -> paso(Practica.arcano(s.p))),
        new Leccion("viajes").que().lejos(90)
            .haz(1, s -> { Practica.olvidaMarcas(s.p); }, s -> Practica.marcas(s.p))
            .haz(1, s -> { }, s -> paso(s.p.position().distanceTo(s.centro) > 18))
            .usa(1, s -> { }, Lecciones::conBrasa, s -> s.va("viaja")),
        new Leccion("carga").que()
            .haz(1, s -> s.ten(new ItemStack(Items.COBBLESTONE, 32)), s -> s.va("carga"))
            .usa(1, s -> { }, s -> s.va("mete")),
        new Leccion("escucha").que()
            .haz(1, s -> { }, s -> s.ve("libro"))
            .haz(1, s -> { }, s -> s.va("oye")),
        new Leccion("tumba").que(s -> { Block b = BuiltInRegistries.BLOCK.get(new ResourceLocation("gravestone", "gravestone")); if (b != Blocks.AIR) s.pone(s.bloque(3, 0, 0), b.defaultBlockState()); }).que()
    );
    private static void cuerpo(Ses s) { LivingEntity q = s.enemigo(ZOMBI, 2.5, 0, true); Practica.cadaver(s.p, q, "zombie"); q.discard(); s.seres.remove(q); }
}
