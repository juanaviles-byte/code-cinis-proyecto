package com.codecinis.client.duelo;

import com.codecinis.CodeCinis;
import com.codecinis.core.duelo.*;
import com.codecinis.core.duelo.Contienda.*;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import java.lang.reflect.Method;
import java.util.*;
import net.minecraft.client.*;
import net.minecraft.client.model.BookModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.*;
import net.minecraft.util.*;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.*;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;
import org.joml.Matrix4f; import org.joml.Vector3f; import org.joml.Vector4f;

/**
 * La arena donde se ve el duelo. Vive solo en la pantalla de quien juega: flota muy arriba, con su propio suelo y su cielo, y no pone
 * ni quita nada del mundo. Recibe lo que paso, en orden, y lo cuenta de a uno: quien entra, quien ataca, que dispara y quien cae.
 */
@Mod.EventBusSubscriber(modid = CodeCinis.ID, value = Dist.CLIENT)
public final class Arena {
    static Arena VIVA; private static final double ALTO = 1200; static final float ANCHO = 3.7F, FONDO = 2.9F;
    static final Map<String, Integer> TINTA = Map.of("virtud", 0xF0D890, "vigilia", 0x9CC8E8, "alquimia", 0xE88A3A, "naturaleza", 0x7EAA4C, "temple", 0xB8B0A8, "sombras", 0x7A6AA8, "corrupcion", 0xA84848, "oficio", 0xC09058);
    static int tinta(List<String> t) { return t == null || t.isEmpty() ? 0xD8CDB4 : TINTA.getOrDefault(t.get(0), 0xD8CDB4); }

    /** Uno sobre la arena. */
    static final class Actor { final int uid, p; int zona; Figuras.Cuerpo c; final Figuras.Pose pose = new Figuras.Pose(); Ser ser; float x, z, y0, grande = 1, antes = 1, edad, muere = -1, dano, guardia, empuja, brilla; int color = 0xFFFFFF; Golpe g; Actor(int uid, int p, int zona) { this.uid = uid; this.p = p; this.zona = zona; } }
    /** Un ataque en curso. */
    private static final class Golpe { float t; int da, dura; float tx, ty, tz; String tiro; boolean lanzado; Actor a; }
    private static final class Tiro { String que; float x0, y0, z0, x1, y1, z1, t; int dura, color; }
    record Aviso(String texto, int color, float x, float y, float z, int[] edad) { }
    /** Una carta que se muestra grande un momento. */
    static final class Muestra { String id; List<String> t; int p, edad, dura; }

    final int yo; Contienda foto; final Map<Integer, Actor> actores = new LinkedHashMap<>(); final Escena escena = new Escena(); final Granitos g = new Granitos(); final List<Aviso> avisos = new ArrayList<>(); private final List<Tiro> tiros = new ArrayList<>(); private final Deque<Suceso> cola = new ArrayDeque<>();
    String ahora = ""; float resta; int edad, entra; float sacude; Muestra muestra; String cartel = ""; int cartelEdad = 99, cartelColor; float vida0 = 20, vida1 = 20; int tiembla0, tiembla1; Integer fin; boolean prisa; AbstractClientPlayer rival; String[] pactos = {"", ""};
    /** Lo que la pantalla quiere señalar: de quien y que zona. */ int marcaP = -1, marcaZ = -1; final Set<Integer> puede = new HashSet<>();
    private final Vec3 centro; private float cx, cy = 13, cz = 16, lx, ly, lz; private float bx, by, bz, bk; private int foco; private long ultimo; private final BookModel libro; private float[] pantalla = new float[16]; private Matrix4f todo = new Matrix4f(); private Vec3 ojo = Vec3.ZERO; private float lluvia, trueno;
    private static final ResourceLocation NAIPES = ResourceLocation.fromNamespaceAndPath(CodeCinis.ID, "textures/duelo/naipes.png"), TINTAS = ResourceLocation.fromNamespaceAndPath(CodeCinis.ID, "textures/duelo/tinta.png"), PIXEL = ResourceLocation.fromNamespaceAndPath(CodeCinis.ID, "textures/duelo/pixel.png"), LIBRO = new ResourceLocation("textures/entity/enchanting_table_book.png");
    private static Method MUEVE;

    Arena(int yo) {
        this.yo = yo; Minecraft mc = Minecraft.getInstance(); ClientLevel l = mc.level; BlockPos p = mc.player.blockPosition(); centro = new Vec3(p.getX() + .5, ALTO, p.getZ() + .5); escena.lee(l, p); libro = new BookModel(mc.getEntityModels().bakeLayer(ModelLayers.BOOK)); lluvia = l.getRainLevel(1); trueno = l.getThunderLevel(1); l.setRainLevel(0); l.setThunderLevel(0); VIVA = this;
    }
    void cierra() { if (VIVA == this) VIVA = null; escena.suelta(); ClientLevel l = Minecraft.getInstance().level; if (l != null) { l.setRainLevel(lluvia); l.setThunderLevel(trueno); } }

    float x(int z) { return (z - 1) * ANCHO; } float z(int p) { return p == yo ? FONDO : -FONDO; }
    void recibe(List<Suceso> l) { cola.addAll(l); }
    boolean quieta() { return cola.isEmpty() && resta <= 0; }
    static void suena(SoundEvent e, float v, float t) { Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(e, t, v)); }
    private void aviso(String t, int c, float x, float y, float z) { avisos.add(new Aviso(t, c, x, y, z, new int[1])); }
    void cartel(String t, int c) { cartel = t; cartelColor = c; cartelEdad = 0; }
    private void mira(float x, float y, float z, float k, int dura) { bx = x; by = y; bz = z; bk = k; foco = dura; }
    private static String t(String c, Object... con) { return net.minecraft.client.resources.language.I18n.get("codecinis.contienda." + c, con); }
    private static String nombre(String id) { var n = Naipes.TODAS.get(id); return n == null ? "" : n.nombre(); }

    // ------------------------------------------------------------------ lo que pasa

    void pasa() {
        edad++; entra++; g.pasa(); escena.pasa(); escena.aire(g, edad); cartelEdad++; if (tiembla0 > 0) tiembla0--; if (tiembla1 > 0) tiembla1--; if (foco > 0) foco--; sacude *= .8F; if (muestra != null && ++muestra.edad > muestra.dura) muestra = null; avisos.removeIf(a -> ++a.edad[0] > 34);
        for (Iterator<Actor> i = actores.values().iterator(); i.hasNext(); ) { Actor a = i.next(); a.edad++; a.antes = a.grande; float q = grande(a); a.grande += (q - a.grande) * .2F; if (a.dano > 0) a.dano--; if (a.brilla > 0) a.brilla--; a.empuja *= .8F; a.guardia += ((a.ser.guardia ? 1 : 0) - a.guardia) * .25F; if (a.muere >= 0 && ++a.muere > 26) { i.remove(); continue; } if (a.g != null) golpe(a); }
        for (Iterator<Tiro> i = tiros.iterator(); i.hasNext(); ) { Tiro t = i.next(); t.t++; estela(t); if (t.t >= t.dura) i.remove(); }
        if (entra < 46) return; float v = prisa ? 3 : 1; if (resta > 0) resta -= v; while (resta <= 0 && !cola.isEmpty()) { Suceso s = cola.poll(); foto = s.foto(); ahora = s.que(); resta = cuenta(s); pon(foto); }
    }
    private static float grande(Actor a) { return (a.ser.mayor ? 1.65F : 1.13F) * (1 + .07F * a.ser.crece + .08F * a.ser.funde); }
    /** Los numeros de cada uno quedan como en la foto. Si faltara alguien, aparece sin mas. */
    private void pon(Contienda f) {
        if (!escena.es.equals(f.suelo)) escena.pone(f.suelo);
        for (int p = 0; p < 2; p++) for (int i = 0; i < Contienda.ZONAS; i++) { Ser s = f.j[p].zona[i]; if (s == null) continue; Actor a = actores.get(s.uid); if (a == null) { a = nace(s, p, i); a.edad = 60; } a.ser = s; a.zona = i; }
        for (Actor a : actores.values()) if (a.muere < 0 && a.g == null && Arrays.stream(f.j[a.p].zona).noneMatch(s -> s != null && s.uid == a.uid)) a.muere = 0;
    }
    private Actor nace(Ser s, int p, int i) { Actor a = new Actor(s.uid, p, i); a.ser = s; a.x = x(i); a.z = z(p); var n = Naipes.TODAS.get(s.f); a.c = new Figuras.Cuerpo(s.f, n == null ? 2 : n.cuesta(), tinta(s.t)); a.grande = a.antes = grande(a); a.pose.t = s.uid * 37; actores.put(s.uid, a); return a; }
    private Actor en(int p, int z) { if (z < 0) return null; Actor r = null; for (Actor a : actores.values()) if (a.p == p && a.zona == z && a.muere < 0) r = a; return r; }
    private float alto(Actor a) { return a.c.alto * a.grande + (a.c.vuela ? .7F : 0); }
    private void ense(String id, List<String> t, int p, int dura) { muestra = new Muestra(); muestra.id = id; muestra.t = t; muestra.p = p; muestra.dura = dura; }

    /** Empieza a contar uno. Devuelve cuanto hay que esperar antes del siguiente. */
    private float cuenta(Suceso s) {
        boolean mio = s.p() == yo; Actor a = en(s.p(), s.zona()); float x = x(Math.max(0, s.zona())), z = z(s.p());
        switch (s.que()) {
            case "turno" -> { cartel(t(mio ? "turno.tuyo" : "turno.suyo"), mio ? 0xFFD070 : 0xE0A890); suena(mio ? SoundEvents.BELL_BLOCK : SoundEvents.BOOK_PAGE_TURN, .5F, mio ? 1.5F : .8F); return 16; }
            case "roba" -> { suena(SoundEvents.BOOK_PAGE_TURN, .7F, 1.5F); float q = mio ? 6.9F : -6.9F; g.estalla(q, .5F, z * 1.5F, 6, .08F, 0xF0E4C8, 0xC8B890); return 5; }
            case "combate" -> { cartel(t("combate"), 0xFF7048); suena(SoundEvents.RAID_HORN.value(), .35F, 1.5F); g.anillo(0, .1F, 0, .55F, 40, 0xFFB050, 0xFF7038); return 14; }
            case "lanza" -> { Carta k = s.foto().fuera; ense(s.carta(), k == null ? List.of() : k.t, s.p(), mio ? 15 : 30); suena(SoundEvents.BOOK_PAGE_TURN, 1, .9F); return mio ? 12 : 26; }
            case "entra" -> {
                Ser u = s.foto().j[s.p()].zona[s.zona()]; if (u == null) return 0; a = nace(u, s.p(), s.zona()); a.pose.arma = 0; int costo = Naipes.TODAS.get(u.f).cuesta(); if (!mio) ense(u.f, u.t, s.p(), 18); float an = a.c.ancho * a.grande, al = alto(a); g.junta(x, z, Math.max(.5F, an), al, 60 + costo * 12, a.c.colores); g.columna(x, z, .8F, 26, a.c.tinta, 0xFFF4D8); mira(x, al * .5F, z, costo >= 4 ? .72F : .5F, 26); suena(SoundEvents.ENCHANTMENT_TABLE_USE, .8F, 1.3F - costo * .08F); if (costo >= 5) { suena(SoundEvents.RAVAGER_ROAR, .35F, .8F); sacude = .25F; } return 24;
            }
            case "funde" -> {
                if (a == null) return 0; int[] c = a.c.colores; Ser u = s.foto().j[s.p()].zona[s.zona()]; ense(s.carta(), List.of(), s.p(), 16); for (int i = 0; i < 90; i++) { float q = g.r.nextFloat() * Mth.TWO_PI, r = 1.2F + g.r.nextFloat() * 1.4F; g.pon(Granitos.GIRA, x + Mth.cos(q) * r, g.r.nextFloat() * 2.4F, z + Mth.sin(q) * r, 0, 0, 0, c[g.r.nextInt(c.length)], .08F, 22 + g.r.nextInt(12), x, 1.2F, z); }
                actores.remove(a.uid); Actor b = nace(u, s.p(), s.zona()); b.grande = b.antes = a.grande; b.pose.arma = 0; g.junta(x, z, .9F, alto(b) * 1.2F, 90, b.c.colores); boolean m = s.n() > 0; mira(x, 1.4F, z, m ? .85F : .65F, m ? 44 : 32); if (m) { cartel(t("mayor"), 0xFFD070); sacude = .5F; suena(SoundEvents.ENDER_DRAGON_GROWL, .35F, 1.2F); g.anillo(x, .1F, z, .6F, 46, b.c.tinta, 0xFFFFFF); } suena(SoundEvents.EVOKER_PREPARE_SUMMON, .7F, 1.4F); return m ? 40 : 28;
            }
            case "escenario" -> { escena.pone(s.carta()); cartel(nombre(s.carta()), 0xFFFFFF); foco = 0; suena(SoundEvents.EVOKER_PREPARE_WOLOLO, .5F, .7F); suena(SoundEvents.ROOTED_DIRT_BREAK, 1, .6F); for (int i = 0; i < 120; i++) { float q = g.r.nextFloat() * Mth.TWO_PI, r = g.r.nextFloat() * 7; g.pon(Granitos.CAE, Mth.cos(q) * r, .1F, Mth.sin(q) * r, Mth.cos(q) * .05F, .18F + .2F * g.r.nextFloat(), Mth.sin(q) * .05F, escena.cielo(1)[g.r.nextInt(3)], .10F, 34); } sacude = .3F; return 36; }
            case "cosa" -> { if (a != null) { ense(s.carta(), List.of(), s.p(), 14); g.columna(x, z, .6F, 34, 0xFFC850, 0xFFF0C0); a.brilla = 12; a.color = 0xFFD070; suena(SoundEvents.ARMOR_EQUIP_IRON, 1, 1); } return 14; }
            case "pone" -> { suena(SoundEvents.BOOK_PUT, .9F, .7F); g.estalla(pactoX(s.zona()), .15F, z * 1.85F, 14, .1F, 0xB5480F, 0x3A2418); return 10; }
            case "postura" -> { if (a != null) { g.anillo(x, .08F, z, .2F, 16, 0xD8E4F0); suena(SoundEvents.ARMOR_EQUIP_LEATHER, .9F, 1.1F); } return 8; }
            case "ofrenda" -> { if (a != null) g.columna(x, z, .7F, 40, 0xFF9632, 0xFFD070); suena(SoundEvents.FIRECHARGE_USE, .5F, .8F); return 8; }
            case "declara" -> { if (a != null) { a.brilla = 10; a.color = 0xFF8050; } suena(SoundEvents.CROSSBOW_LOADING_END, .5F, .8F); return 5; }
            case "ataca" -> { return a == null ? 0 : lanza(a, s.lado(), s.a(), s.n()); }
            case "dano" -> { if (a != null) { a.dano = 9; a.empuja = .35F; aviso("-" + s.n(), 0xFF6048, x, alto(a) + .3F, z); g.estalla(x, alto(a) * .6F, z, 18, .16F, a.c.colores); } suena(SoundEvents.PLAYER_ATTACK_STRONG, .7F, 1); return 9; }
            case "cae" -> { if (a != null) muere(a); return 16; }
            case "entrega" -> { if (a != null) { a.muere = 0; g.columna(x, z, .8F, 70, 0xFF9632, 0xFFD070, 0xFFF0C0); suena(SoundEvents.BLAZE_SHOOT, .5F, .7F); } return 14; }
            case "vuelve" -> { if (a != null) { a.muere = 0; for (int i = 0; i < 60; i++) g.pon(Granitos.JUNTA, x + g.al(), g.r.nextFloat() * alto(a), z + g.al(), 0, 0, 0, a.c.colores[g.r.nextInt(a.c.colores.length)], .07F, 20 + g.r.nextInt(8), 0, 2, z * 2.3F); suena(SoundEvents.ENDERMAN_TELEPORT, .6F, 1.2F); } return 18; }
            case "estalla" -> { g.estalla(x, .8F, z, 60, .3F, 0xFF9632, 0xFFE070, 0x6A5A50); sacude = .3F; suena(SoundEvents.GENERIC_EXPLODE, .4F, 1.4F); return 8; }
            case "manto" -> { if (a != null) { aviso(t("manto"), 0xFFF0C0, x, alto(a) + .3F, z); g.anillo(x, alto(a) * .5F, z, .16F, 26, 0xFFF0C0, 0xF0D890); a.brilla = 10; a.color = 0xFFF0C0; } suena(SoundEvents.SHIELD_BLOCK, .8F, 1.4F); return 12; }
            case "vida" -> { if (mio) tiembla0 = s.n() < 0 ? 12 : 0; else tiembla1 = s.n() < 0 ? 12 : 0; float q = mio ? 5.6F : -7.4F; aviso((s.n() > 0 ? "+" : "") + s.n(), s.n() > 0 ? 0x90E070 : 0xFF5040, 0, mio ? 1.2F : 2.6F, q); if (s.n() < 0) { sacude = Math.max(sacude, .12F + .05F * -s.n()); suena(SoundEvents.PLAYER_HURT, .6F, mio ? .9F : 1.3F); g.estalla(0, mio ? .8F : 2, q, 20 - s.n() * 4, .2F, mio ? new int[] {0xD84030, 0xFFB050} : new int[] {0xE8D8B0, 0xB5480F}); } else { suena(SoundEvents.AMETHYST_BLOCK_CHIME, .8F, 1.2F); g.columna(0, q, 1.4F, 24, 0x90E070, 0xE8FFD0); } return 11; }
            case "quieta" -> { if (a != null) { aviso(t("quieta"), 0xA8D8F0, x, alto(a) + .3F, z); g.columna(x, z, .7F, 22, 0xA8D8F0, 0xE8F6FF); } suena(SoundEvents.CHAIN_PLACE, .9F, .8F); return 12; }
            case "sube" -> { if (a != null) { g.columna(x, z, .6F, 26, 0x90E070, 0xFFF0A0); a.brilla = 10; a.color = 0xB0F090; aviso("▲", 0xB0F090, x, alto(a) + .3F, z); } suena(SoundEvents.EXPERIENCE_ORB_PICKUP, .6F, 1.1F); return 9; }
            case "debil" -> { if (a != null) { for (int i = 0; i < 22; i++) g.pon(Granitos.CAE, x + g.al() * .5F, alto(a) * g.r.nextFloat() + .3F, z + g.al() * .5F, 0, 0, 0, 0x8878A0, .07F, 20); a.brilla = 8; a.color = 0x9080B0; aviso("▼", 0xC0A8E0, x, alto(a) + .3F, z); } suena(SoundEvents.FIRE_EXTINGUISH, .5F, .8F); return 9; }
            case "crece" -> { if (a != null) { g.junta(x, z, .7F, alto(a), 40, a.c.tinta, 0xFFF4D8); aviso(t("crece"), 0xFFE090, x, alto(a) + .4F, z); a.brilla = 12; a.color = 0xFFF0C0; } suena(SoundEvents.PLAYER_LEVELUP, .35F, 1.5F); return 12; }
            case "brota" -> { if (a != null) g.columna(x, z, .6F, 20, 0x7EAA4C, 0xC8F090); suena(SoundEvents.BONE_MEAL_USE, .7F, 1); return 7; }
            case "conjuro" -> { conjuro(s); return 16; }
            case "contesta" -> { boolean pacto = Naipes.TODAS.get(s.carta()).tipo() == Naipes.Tipo.PACTO; ense(s.carta(), List.of(), s.p(), 30); cartel(t(mio ? "contesta.tuyo" : "contesta.suyo"), 0xFFB050); suena(pacto ? SoundEvents.CHAIN_BREAK : SoundEvents.ILLUSIONER_CAST_SPELL, .9F, pacto ? .7F : 1.3F); g.columna(0, z * 1.85F, 1.6F, 46, 0xFF7030, 0xFFD070); sacude = .2F; return 28; }
            case "juramento" -> { ense(s.carta(), List.of(), s.p(), 24); if (a != null) { g.anillo(x, .6F, z, .25F, 34, 0xFFD070, 0xFFFFFF); a.brilla = 18; a.color = 0xFFD070; } suena(SoundEvents.TOTEM_USE, .4F, 1.3F); return 24; }
            case "anula" -> { cartel(t("anula"), 0xC0D0E0); g.estalla(0, 1.6F, 0, 60, .24F, 0xC0D0E0, 0x6A7A90, 0xFFFFFF); suena(SoundEvents.GLASS_BREAK, .9F, .7F); return 18; }
            case "rompe" -> { g.estalla(pactoX(Math.max(0, s.zona())), .3F, z * 1.85F, 40, .2F, 0xB5480F, 0xE8D8B0, 0x3A2418); aviso(nombre(s.carta()), 0xFFB050, 0, 1, z * 1.85F); suena(SoundEvents.ITEM_BREAK, .9F, .8F); return 14; }
            case "protege", "detiene" -> { if (a != null) { g.anillo(x, .8F, z, .2F, 30, 0xF0E4C8, 0x9CC8E8); if (s.que().equals("protege")) aviso(t("protege"), 0xF0E4C8, x, alto(a) + .3F, z); } suena(SoundEvents.SHIELD_BLOCK, .8F, .9F); return 14; }
            case "sello" -> { int c = TINTA.getOrDefault(s.carta(), 0xFFFFFF); cartel(t("sello", Naipes.TINTAS.get(s.carta()).nombre()), c); for (int i = 0; i < 3; i++) { g.columna(x(i), z, .6F, 34, c, 0xFFFFFF); } g.anillo(0, .1F, z, .6F, 50, c, 0xFFFFFF); suena(SoundEvents.BEACON_ACTIVATE, .8F, 1.4F); return 26; }
            case "pierde" -> { g.estalla(mio ? 4 : -4, 1, z * 2, 24, .14F, 0xE8D8B0, 0x3A2418); suena(SoundEvents.BOOK_PAGE_TURN, 1, .5F); return 8; }
            case "fin" -> { fin = s.p(); foco = 0; suena(s.p() == yo ? SoundEvents.UI_TOAST_CHALLENGE_COMPLETE : SoundEvents.BELL_RESONATE, .9F, s.p() == yo ? 1 : .6F); return 10; }
            default -> { return 0; }
        }
    }
    float pactoX(int i) { return i == 0 ? -1.5F : 1.5F; }
    private void muere(Actor a) { a.muere = 0; a.g = null; float al = alto(a); for (int i = 0; i < 70; i++) g.pon(Granitos.CAE, a.x + g.al() * a.c.ancho, al * g.r.nextFloat(), a.z + g.al() * a.c.ancho, g.al() * .06F, .04F + .1F * g.r.nextFloat(), g.al() * .06F, a.c.colores[g.r.nextInt(a.c.colores.length)], .05F + .07F * g.r.nextFloat(), 24 + g.r.nextInt(20)); suena(SoundEvents.SAND_BREAK, 1, .7F); suena(SoundEvents.SOUL_ESCAPE, .9F, .8F); }
    private void conjuro(Suceso s) {
        String c = s.carta(); int k = switch (c) { case "torre", "trato", "bestia", "sol" -> 0xFF7030; case "estrella", "huerta", "aguas", "arbol" -> 0x90E070; case "luna", "volteado", "balanza" -> 0x9CC8E8; case "guardiana", "baluarte" -> 0xF0D890; case "cosecha", "campana" -> 0xB8A0D8; default -> 0xFFD070; }; float z = z(s.lado()); boolean mal = s.lado() != s.p();
        List<Integer> l = new ArrayList<>(); if (s.a() >= 0) l.add(s.a()); else if (c.equals("baluarte") || c.equals("aguas") || c.equals("arbol")) for (int i = 0; i < 3; i++) if (en(s.lado(), i) != null) l.add(i);
        if (l.isEmpty()) { g.columna(0, z(s.p()) * 1.8F, 2.4F, 40, k, 0xFFF4D8); suena(SoundEvents.ENCHANTMENT_TABLE_USE, .8F, 1.4F); return; }
        for (int i : l) { Actor a = en(s.lado(), i); float al = a == null ? 1 : alto(a); if (mal) { for (int q = 0; q < 34; q++) g.pon(Granitos.CAE, x(i) + g.al() * .7F, al + 2.6F + g.r.nextFloat() * 1.6F, z + g.al() * .7F, 0, -.26F, 0, g.r.nextBoolean() ? k : 0xFFF4D8, .09F, 22); g.anillo(x(i), .1F, z, .3F, 24, k); } else { g.columna(x(i), z, .8F, 40, k, 0xFFF4D8); g.anillo(x(i), .1F, z, .2F, 18, k); } mira(x(i), al * .5F, z, .45F, 18); }
        suena(mal ? SoundEvents.ILLUSIONER_CAST_SPELL : SoundEvents.AMETHYST_BLOCK_RESONATE, .9F, mal ? .8F : 1.2F); if (c.equals("torre") && mal) { sacude = .35F; suena(SoundEvents.LIGHTNING_BOLT_IMPACT, .5F, 1.2F); }
    }

    // ------------------------------------------------------------------ atacar

    /** Con que ataca cada una. Vacio: va y golpea. */
    private static String tiro(String id) { return switch (id) { case "m_skeleton", "m_piglin" -> "flecha"; case "m_stray" -> "hielo"; case "m_blaze" -> "fuego"; case "m_ghast" -> "bola"; case "m_witch" -> "frasco"; case "m_snow_golem" -> "nieve"; case "m_llama" -> "escupo"; case "m_shulker" -> "perla"; case "m_guardian" -> "rayo"; case "m_drowned" -> "tridente"; case "m_squid", "m_dolphin", "m_axolotl" -> "agua"; case "sobre", "comodin" -> "carta"; case "hongo", "m_mooshroom" -> "espora"; case "grabadora" -> "tinta"; case "arana", "m_spider", "m_cave_spider" -> "tela"; case "m_allay" -> "nota"; default -> ""; }; }
    private float lanza(Actor a, int lado, int z, int fuerza) {
        Actor b = en(lado, z); Golpe q = a.g = new Golpe(); q.a = b; q.tiro = tiro(a.c.id); q.tx = z < 0 ? 0 : x(z); q.tz = z < 0 ? (lado == yo ? 6.4F : -7.2F) : z(lado); q.ty = b == null ? 1.6F : alto(b) * .55F; boolean t = !q.tiro.isEmpty(); q.da = t ? 17 : 14; q.dura = t ? 28 : 28; a.pose.lejos = t; mira((a.x + q.tx) / 2, 1.1F, (a.z + q.tz) / 2, .62F, 30); suena(grito(a.c.id), .7F, a.ser.mayor ? .7F : 1); return q.da;
    }
    private static SoundEvent grito(String id) { return switch (id) { case "m_skeleton", "m_stray", "m_piglin" -> SoundEvents.CROSSBOW_LOADING_MIDDLE; case "m_blaze" -> SoundEvents.BLAZE_AMBIENT; case "m_ghast" -> SoundEvents.GHAST_WARN; case "m_creeper" -> SoundEvents.CREEPER_PRIMED; case "m_enderman" -> SoundEvents.ENDERMAN_STARE; case "m_ravager" -> SoundEvents.RAVAGER_ROAR; case "m_hoglin" -> SoundEvents.HOGLIN_ANGRY; case "lobo", "m_wolf" -> SoundEvents.WOLF_GROWL; case "m_phantom" -> SoundEvents.PHANTOM_SWOOP; case "cuervo", "buho", "m_parrot" -> SoundEvents.PARROT_IMITATE_PHANTOM; case "abeja", "m_bee" -> SoundEvents.BEE_LOOP_AGGRESSIVE; case "zorro", "m_fox" -> SoundEvents.FOX_AGGRO; case "golem", "m_iron_golem" -> SoundEvents.IRON_GOLEM_ATTACK; case "m_witch" -> SoundEvents.WITCH_AMBIENT; case "m_zombie", "m_husk" -> SoundEvents.ZOMBIE_AMBIENT; case "m_guardian" -> SoundEvents.GUARDIAN_ATTACK; case "serpiente", "arana", "m_spider", "m_cave_spider" -> SoundEvents.SPIDER_AMBIENT; default -> SoundEvents.PLAYER_ATTACK_SWEEP; }; }
    private void golpe(Actor a) {
        Golpe q = a.g; q.t++; if (q.tiro.isEmpty()) { if (q.t == q.da) impacto(a, q); } else {
            if (q.t == 8) { q.lanzado = true; int n = q.tiro.equals("fuego") ? 3 : q.tiro.equals("carta") ? 4 : q.tiro.equals("rayo") ? 0 : 1; for (int i = 0; i < n; i++) { Tiro t = new Tiro(); t.que = q.tiro; t.color = a.c.tinta; t.x0 = a.x + g.al() * .15F * i; t.y0 = alto(a) * .7F; t.z0 = a.z + (a.z > 0 ? -.4F : .4F); t.x1 = q.tx + g.al() * .2F * i; t.y1 = q.ty + g.al() * .2F * i; t.z1 = q.tz; t.dura = 9; t.t = -i * 1.5F; tiros.add(t); } suena(switch (q.tiro) { case "fuego", "bola" -> SoundEvents.BLAZE_SHOOT; case "frasco" -> SoundEvents.SPLASH_POTION_THROW; case "nieve" -> SoundEvents.SNOWBALL_THROW; case "tridente" -> SoundEvents.TRIDENT_THROW; case "agua" -> SoundEvents.DOLPHIN_SPLASH; case "perla" -> SoundEvents.SHULKER_SHOOT; case "rayo" -> SoundEvents.BEACON_POWER_SELECT; case "carta" -> SoundEvents.BOOK_PAGE_TURN; case "escupo" -> SoundEvents.LLAMA_SPIT; default -> SoundEvents.ARROW_SHOOT; }, .9F, 1); }
            if (q.t == q.da) impacto(a, q);
        }
        if (q.t >= q.dura) { a.g = null; a.pose.lejos = false; a.pose.golpe = 0; }
    }
    private void impacto(Actor a, Golpe q) {
        int[] c = switch (q.tiro) { case "fuego", "bola" -> new int[] {0xFF7A20, 0xFFE070, 0x5A4A44}; case "nieve", "hielo" -> new int[] {0xF4F8FF, 0xA8D8F0}; case "agua", "tridente" -> new int[] {0x4A90D8, 0xC8E8FF}; case "espora" -> new int[] {0xE8D890, 0xA8C070}; case "tinta" -> new int[] {a.c.tinta, 0x2A2030}; case "tela" -> new int[] {0xF0F0F0, 0xC8C8D0}; case "frasco" -> new int[] {0x90C060, 0xD8F0A0}; default -> new int[] {0xFFFFFF, 0xFFE0A0, a.c.tinta}; };
        boolean gr = a.ser.mayor || a.c.alto * a.grande > 2.6F || q.tiro.equals("bola") || a.c.id.equals("m_creeper"); g.estalla(q.tx, q.ty, q.tz, gr ? 70 : 34, gr ? .32F : .2F, c); g.anillo(q.tx, .08F, q.tz, gr ? .4F : .24F, 22, c); sacude = Math.max(sacude, gr ? .5F : .2F); if (q.a != null) { q.a.empuja = gr ? .7F : .45F; q.a.dano = 5; } suena(gr ? SoundEvents.GENERIC_EXPLODE : SoundEvents.PLAYER_ATTACK_CRIT, gr ? .45F : .9F, gr ? 1.3F : 1);
    }
    private void estela(Tiro t) { if (t.t < 0) return; float k = t.t / t.dura, x = Mth.lerp(k, t.x0, t.x1), z = Mth.lerp(k, t.z0, t.z1), y = altoDe(t, k); int c = switch (t.que) { case "fuego", "bola" -> 0xFF9632; case "nieve", "hielo" -> 0xE8F4FF; case "agua", "tridente" -> 0x7AB8F0; case "espora" -> 0xE8D890; case "tela" -> 0xF0F0F0; case "frasco" -> 0x90C060; case "tinta" -> 0x3A3048; case "perla" -> 0xE8D0F0; default -> t.color; }; for (int i = 0; i < (t.que.equals("flecha") ? 1 : 4); i++) g.pon(t.que.equals("fuego") || t.que.equals("bola") ? Granitos.SUBE : Granitos.CAE, x + g.al() * .12F, y + g.al() * .12F, z + g.al() * .12F, 0, .01F, 0, c, .08F, 12); }
    private static float altoDe(Tiro t, float k) { float arco = switch (t.que) { case "frasco", "nieve", "escupo", "espora", "tinta" -> 1.5F; case "flecha", "hielo", "tridente" -> .5F; default -> .15F; }; return Mth.lerp(k, t.y0, t.y1) + Mth.sin(k * Mth.PI) * arco; }

    // ------------------------------------------------------------------ dibujar

    private static float sua(float x) { x = Mth.clamp(x, 0, 1); return x * x * (3 - 2 * x); }
    private void camara() {
        long a = System.nanoTime(); float dt = ultimo == 0 ? .016F : Math.min(.1F, (a - ultimo) / 1e9F); ultimo = a; float t = edad * .05F, px = Mth.sin(t * .5F) * .25F, py = 7.3F, pz = 10.4F, qx = 0, qy = .1F, qz = -.35F;
        if (entra < 80) { float k = sua((entra - 20) / 60F); float r = (1 - k) * 2.2F; px = Mth.sin(r) * 13; pz = Mth.lerp(k, Mth.cos(r) * 13, pz); py = Mth.lerp(k, 5, py); } else if (fin != null && quieta()) { float r = edad * .012F; px = Mth.sin(r) * 11.5F; pz = Mth.cos(r) * 11.5F; py = 5.6F; qy = 1; } else if (escena.cambia < 1) { py = 8.6F; pz = 12.2F; }
        else if (foco > 0) { float k = bk, s = bx >= 0 ? -1 : 1; px = Mth.lerp(k, px, bx + s * 2.6F); py = Mth.lerp(k, py, by + 2.3F); pz = Mth.lerp(k, pz, bz + 5.4F); qx = Mth.lerp(k, qx, bx); qy = Mth.lerp(k, qy, by); qz = Mth.lerp(k, qz, bz); }
        float v = 1 - (float) Math.exp(-dt * (entra < 80 ? 9 : 4.6F)); cx += (px - cx) * v; cy += (py - cy) * v; cz += (pz - cz) * v; lx += (qx - lx) * v; ly += (qy - ly) * v; lz += (qz - lz) * v;
    }
    boolean dentro() { return entra >= 14; }
    @SubscribeEvent(priority = EventPriority.LOWEST) public static void alMirar(ViewportEvent.ComputeCameraAngles e) {
        Arena a = VIVA; if (a == null || !a.dentro()) return; a.camara(); float s = a.sacude * .25F, x = a.cx + a.g.al() * s, y = a.cy + a.g.al() * s, z = a.cz; double dx = a.lx - x, dy = a.ly - y, dz = a.lz - z, h = Math.sqrt(dx * dx + dz * dz);
        try { if (MUEVE == null) MUEVE = ObfuscationReflectionHelper.findMethod(Camera.class, "m_90584_", double.class, double.class, double.class); MUEVE.invoke(e.getCamera(), a.centro.x + x, a.centro.y + y, a.centro.z + z); } catch (ReflectiveOperationException | RuntimeException q) { com.mojang.logging.LogUtils.getLogger().error("Code Cinis: no se pudo mover la camara", q); a.cierra(); return; }
        e.setYaw((float) Math.toDegrees(Math.atan2(-dx, dz))); e.setPitch((float) -Math.toDegrees(Math.atan2(dy, h))); e.setRoll(0);
    }
    @SubscribeEvent(priority = EventPriority.LOWEST) public static void alAbrir(ViewportEvent.ComputeFov e) { if (VIVA != null && VIVA.dentro()) e.setFOV(52); }
    @SubscribeEvent(priority = EventPriority.HIGHEST) public static void sinMano(RenderHandEvent e) { if (VIVA != null) e.setCanceled(true); }
    @SubscribeEvent(priority = EventPriority.HIGHEST) public static void sinBarras(RenderGuiEvent.Pre e) { if (VIVA != null) e.setCanceled(true); }
    @SubscribeEvent(priority = EventPriority.HIGHEST) public static void sinNiebla(ViewportEvent.RenderFog e) { if (VIVA != null && VIVA.dentro()) { e.setNearPlaneDistance(200); e.setFarPlaneDistance(400); e.setCanceled(true); } }
    @SubscribeEvent public static void alSalir(ClientPlayerNetworkEvent.LoggingOut e) { if (VIVA != null) VIVA.cierra(); }

    @SubscribeEvent public static void alMundo(RenderLevelStageEvent e) {
        Arena a = VIVA; if (a == null || !a.dentro()) return; PoseStack s = e.getPoseStack(); Vec3 c = e.getCamera().getPosition(); Minecraft mc = Minecraft.getInstance(); float pa = mc.isPaused() ? a.parcial : e.getPartialTick(); a.parcial = pa;
        if (e.getStage() == RenderLevelStageEvent.Stage.AFTER_SKY) { s.pushPose(); s.translate(a.centro.x - c.x, a.centro.y - c.y, a.centro.z - c.z); a.escena.cupula(s, a.fino); s.popPose(); return; }
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) return; s.pushPose(); s.translate(a.centro.x - c.x, a.centro.y - c.y, a.centro.z - c.z); a.todo = new Matrix4f(e.getProjectionMatrix()).mul(s.last().pose()); var b = mc.renderBuffers().bufferSource(); b.endBatch(); a.escena.dibuja(s, e.getProjectionMatrix(), a.fino); a.sobre(s, b, a.fino); b.endBatch(); a.g.dibuja(s, e.getCamera().getUpVector(), e.getCamera().getLeftVector(), a.fino); s.popPose();
    }
    private float parcial; /** Entre tick y tick, aunque el juego este en pausa. Lo pone la pantalla. */ float fino;

    /** Un punto de la arena en la pantalla, en pixeles de la interfaz. Nulo si queda atras. */
    float[] punto(float x, float y, float z) { Vector4f v = todo.transform(new Vector4f(x, y, z, 1)); if (v.w <= .01F) return null; var w = Minecraft.getInstance().getWindow(); return new float[] {(v.x / v.w + 1) / 2 * w.getGuiScaledWidth(), (1 - v.y / v.w) / 2 * w.getGuiScaledHeight()}; }

    private static void losa(PoseStack s, VertexConsumer v, float x, float y, float z, float a, float f, int c) { Figuras.caja(s.last(), v, x - a / 2, y, z - f / 2, a, .03F, f, c, false, false); }
    private void sobre(PoseStack s, MultiBufferSource.BufferSource b, float pa) {
        if (foto == null) return; RenderType tipo = RenderType.entityCutoutNoCull(PIXEL); VertexConsumer v = b.getBuffer(tipo); float t = edad + pa, late = .5F + .5F * Mth.sin(t * .25F);
        for (int p = 0; p < 2; p++) for (int i = 0; i < 3; i++) { boolean m = marcaP == p && marcaZ == i, pu = puede.contains(p * 3 + i); int c = m ? Escena.mezcla(0xFFD070, 0xFFFFFF, late) : pu ? 0xE8C080 : p == yo ? 0x7A8EA8 : 0xA87868; float x = x(i), z = z(p), a = 1.55F, w = m ? .14F : .07F, y = .01F + (m ? .03F : 0); losa(s, v, x, y, z - a * .72F, a * 1.05F, w, c); losa(s, v, x, y, z + a * .72F, a * 1.05F, w, c); losa(s, v, x - a * .52F, y, z, w, a * 1.44F, c); losa(s, v, x + a * .52F, y, z, w, a * 1.44F, c); if (m && edad % 3 == 0 && pa < .2F) g.columna(x, z, .8F, 1, 0xFFD070); }
        for (int p = 0; p < 2; p++) { Lado l = foto.j[p]; float q = p == yo ? 1 : -1; for (int i = 0; i < l.pactos.size(); i++) { boolean nuevo = i >= l.pactos.size() - l.nuevos; tapada(s, v, pactoX(i), .05F + (nuevo ? 0 : Mth.sin(t * .08F + i) * .03F + .03F), FONDO * 1.85F * q, .95F, 1.3F); } for (int i = 0; i < Math.min(12, (l.mazo.size() + 1) / 2); i++) tapada(s, v, 6.9F * q, .03F + i * .07F, 4.3F * q, .95F, 1.3F); for (int i = 0; i < Math.min(8, (l.ceniza.size() + 1) / 2); i++) losa(s, v, 6.9F * q + (i % 3 - 1) * .05F, .03F + i * .06F, 2.6F * q, .95F, 1.3F, i % 2 == 0 ? 0x8A8078 : 0x6E665E); }
        if (!escena.es.equals("cueva") && !escena.es.equals("lava")) { int[] ci = escena.cielo(pa); int c1 = Escena.mezcla(ci[1], 0xFFFFFF, .55F), c2 = Escena.mezcla(ci[1], ci[0], .25F); for (int i = 0; i < 11; i++) { float an = 5 + i * 37 % 6, x = (i * 13.7F + t * (.012F + .004F * (i % 3))) % 84 - 42, y = -4 + i * 29 % 9 * 1.25F, z = -28 - i * 17 % 9; Figuras.caja(s.last(), v, x, y, z, an, .7F, 2, c1, false, true); Figuras.caja(s.last(), v, x + an * .2F, y + .7F, z, an * .5F, .7F, 2, c1, false, true); Figuras.caja(s.last(), v, x + .7F, y - .35F, z + .2F, an - 1.4F, .35F, 1.6F, c2, false, true); } }
        for (Actor a : actores.values()) { if (a.muere < 0) carta(s, b, a); }
        for (Tiro q : tiros) if (q.t + pa >= 0) tiro(s, b, q, pa); for (Actor a : actores.values()) if (a.g != null && a.g.tiro.equals("rayo") && a.g.t > 5 && a.g.t < 18) rayo(s, b.getBuffer(tipo), a);
        b.endBatch(); for (Actor a : actores.values()) actor(s, b, a, pa); b.endBatch(); if (rival == null) libro(s, b, t); else otro(s, b, pa);
    }
    private static void tapada(PoseStack s, VertexConsumer v, float x, float y, float z, float a, float f) { Figuras.caja(s.last(), v, x - a / 2, y, z - f / 2, a, .05F, f, 0x2A2A44, false, false); Figuras.caja(s.last(), v, x - a * .38F, y + .05F, z - f * .4F, a * .76F, .012F, f * .8F, 0x3E4470, false, false); Figuras.caja(s.last(), v, x - a * .12F, y + .062F, z - f * .24F, a * .24F, .012F, f * .48F, 0xFFB040, false, true); }
    /** La carta de la que salio, en el piso. */
    private void carta(PoseStack s, MultiBufferSource b, Actor a) {
        VertexConsumer v = b.getBuffer(RenderType.entityCutoutNoCull(PIXEL)); losa(s, v, a.x, .012F, a.z, 1.36F, 1.9F, 0x2A1C14); int c = tinta(a.ser.t), d = a.ser.t.size() > 1 ? TINTA.get(a.ser.t.get(1)) : c; Figuras.caja(s.last(), v, a.x - .63F, .042F, a.z - .9F, .63F, .008F, 1.8F, c, false, false); Figuras.caja(s.last(), v, a.x, .042F, a.z - .9F, .63F, .008F, 1.8F, d, false, false); Figuras.caja(s.last(), v, a.x - .5F, .05F, a.z - .76F, 1, .008F, 1.52F, 0xEADFC4, false, false);
        if (a.ser.guardia) for (int i = -1; i <= 1; i += 2) Figuras.caja(s.last(), v, a.x + i * .78F - .05F, .02F, a.z - .7F, .1F, .10F, 1.4F, 0x9CC8E8, false, true);
    }
    private void actor(PoseStack s, MultiBufferSource b, Actor a, float pa) {
        Figuras.Pose p = a.pose; float t = a.edad + pa, q = a.g == null ? 0 : a.g.t + pa, x = a.x, y = 0, z = a.z, incl = 0, paso = .0F; p.t = a.uid * 37 + edad + pa; p.vuela = a.c.vuela ? 1 : 0; p.arma = p.arma >= 1 ? 1 : Mth.clamp(t / 20F, 0, 1); p.rompe = a.muere < 0 ? 0 : Mth.clamp((a.muere + pa) / 24F, 0, 1); p.dano = a.dano > 0 && a.muere < 0 ? 1 : 0; p.guardia = a.guardia; float frente = a.z > 0 ? -1 : 1; p.golpe = 0;
        if (a.c.vuela) y = .7F + Mth.sin(p.t * .09F) * .12F;
        if (a.g != null) { Golpe g = a.g; if (g.tiro.isEmpty()) {
                float dx = g.tx - x, dz = g.tz - z, l = Mth.sqrt(dx * dx + dz * dz), k = Math.max(0, 1 - (1.15F + a.c.ancho * a.grande * .5F) / Math.max(.1F, l)), va = q < 5 ? -.07F * sua(q / 5) : q < 13 ? Mth.lerp(sua((q - 5) / 8), -.07F, k) : q < 17 ? k : k * (1 - sua((q - 17) / 11)); x += dx * va; z += dz * va; paso = q < 5 ? 0 : 1; incl = q < 5 ? .22F * sua(q / 5) : q < 15 ? -.28F : 0; if (a.c.vuela) y += q < 13 ? Mth.sin(sua(q / 13) * Mth.PI) * 1.4F : 0; else if (q > 5 && q < 13) y += Math.abs(Mth.sin((q - 5) * .8F)) * .16F; p.golpe = Mth.clamp((q - 10) / 7, 0, 1); if (a.c.id.equals("m_enderman") && q > 4 && q < 11) y = -99; if (q > 20) paso = .7F;
            } else { incl = q < 8 ? .2F * sua(q / 8) : q < 12 ? -.16F : 0; z -= frente * (q >= 8 && q < 13 ? .25F * (1 - (q - 8) / 5) : 0); p.golpe = Mth.clamp((q - 4) / 9, 0, 1); } }
        p.paso += (paso - p.paso) * .4F; p.anda += p.paso * .22F; z -= frente * a.empuja * .5F; if (a.ser.quieta) x += Mth.sin(t * 2.2F) * .02F; float gr = Mth.lerp(pa, a.antes, a.grande) * (1 - a.guardia * .08F);
        s.pushPose(); s.translate(x, y + .06F, z); if (a.z < 0) s.mulPose(Axis.YP.rotationDegrees(180)); if (a.g != null && a.g.tiro.isEmpty()) { float dx = a.g.tx - a.x, dz = a.g.tz - a.z; s.mulPose(Axis.YP.rotation((float) Math.atan2(-dx, -dz) - (a.z < 0 ? Mth.PI : 0))); } if (a.guardia > .02F) { s.mulPose(Axis.YP.rotationDegrees(-32 * a.guardia)); s.scale(1 + .06F * a.guardia, 1 - .12F * a.guardia, 1 + .06F * a.guardia); } if (incl != 0) s.mulPose(Axis.XP.rotation(incl)); if (y > -50) a.c.dibuja(s, b, p, gr); s.popPose();
        if (a.muere < 0 && y > -50) { VertexConsumer v = b.getBuffer(RenderType.entityTranslucent(PIXEL)); float r = a.c.ancho * gr * 1.1F * p.arma; sombra(s, v, x, z, r, a.brilla > 0 ? a.color : 0, a.brilla > 0 ? 150 : 95); }
        if (a.ser.manto && a.muere < 0 && edad % 5 == 0 && pa < .3F) { float r = g.r.nextFloat() * Mth.TWO_PI; g.pon(Granitos.SUBE, x + Mth.cos(r) * a.c.ancho, .1F, z + Mth.sin(r) * a.c.ancho, 0, .05F, 0, 0xFFF0C0, .06F, 22); } if (a.ser.mayor && a.muere < 0 && edad % 3 == 0 && pa < .3F) g.pon(Granitos.SUBE, x + g.al() * a.c.ancho, .1F, z + g.al() * a.c.ancho, 0, .08F, 0, a.c.tinta, .09F, 24);
    }
    private static void sombra(PoseStack s, VertexConsumer v, float x, float z, float r, int c, int al) { var m = s.last(); int R = c >> 16 & 255, G = c >> 8 & 255, B = c & 255; for (int i = 0; i < 2; i++) { float a = i == 0 ? r : r * .7F, f = i == 0 ? r * .7F : r; float y = .066F + i * .002F; float[][] q = {{x - a, z - f}, {x - a, z + f}, {x + a, z + f}, {x + a, z - f}}; for (float[] k : q) v.vertex(m.pose(), k[0], y, k[1]).color(R, G, B, al / 2).uv(.1F, .1F).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(Figuras.LUZ).normal(m.normal(), 0, 1, 0).endVertex(); } }
    private void tiro(PoseStack s, MultiBufferSource b, Tiro t, float pa) {
        float k = Mth.clamp((t.t + pa) / t.dura, 0, 1), x = Mth.lerp(k, t.x0, t.x1), z = Mth.lerp(k, t.z0, t.z1), y = altoDe(t, k), k2 = Math.min(1, k + .05F), dx = (t.x1 - t.x0) * .05F, dz = (t.z1 - t.z0) * .05F, dy = altoDe(t, k2) - y; s.pushPose(); s.translate(x, y, z); s.mulPose(Axis.YP.rotation((float) Math.atan2(dx, dz))); s.mulPose(Axis.XP.rotation(-(float) Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)))); VertexConsumer v = b.getBuffer(RenderType.entityCutoutNoCull(PIXEL)); var m = s.last(); float g = (t.t + pa) * .9F;
        switch (t.que) {
            case "flecha", "hielo" -> { Figuras.caja(m, v, -.035F, -.035F, -.45F, .07F, .07F, .8F, 0x8A6A48, false, false); Figuras.caja(m, v, -.07F, -.07F, .32F, .14F, .14F, .16F, t.que.equals("hielo") ? 0xA8E0FF : 0xC8CCD4, false, false); Figuras.caja(m, v, -.10F, -.02F, -.5F, .2F, .04F, .2F, 0xF0F0F0, false, false); Figuras.caja(m, v, -.02F, -.10F, -.5F, .04F, .2F, .2F, 0xF0F0F0, false, false); }
            case "tridente" -> { Figuras.caja(m, v, -.05F, -.05F, -.7F, .1F, .1F, 1.2F, 0x4A9A90, false, false); for (int i = -1; i < 2; i++) Figuras.caja(m, v, i * .16F - .04F, -.04F, .45F, .08F, .08F, i == 0 ? .5F : .36F, 0x8AE0D0, false, false); Figuras.caja(m, v, -.2F, -.04F, .42F, .4F, .08F, .08F, 0x6AC0B4, false, false); }
            case "carta" -> { s.mulPose(Axis.YP.rotation(g * 1.4F)); m = s.last(); Figuras.caja(m, v, -.16F, -.02F, -.24F, .32F, .03F, .48F, 0xF4E8CC, false, false); Figuras.caja(m, v, -.10F, .01F, -.17F, .2F, .02F, .34F, t.color, false, false); }
            default -> { float l = switch (t.que) { case "bola" -> .34F; case "fuego" -> .17F; case "perla", "agua" -> .16F; case "espora", "tela" -> .22F; default -> .14F; }; int c = switch (t.que) { case "bola", "fuego" -> 0xFFA030; case "nieve" -> 0xFFFFFF; case "agua" -> 0x5AA0E8; case "espora" -> 0xD8C070; case "tela" -> 0xF4F4F4; case "frasco" -> 0x9AD070; case "tinta" -> t.color; case "perla" -> 0xE8D0F0; case "escupo" -> 0xE8F0E0; default -> 0xFFE070; }; s.mulPose(Axis.XP.rotation(g)); s.mulPose(Axis.ZP.rotation(g * .7F)); m = s.last(); Figuras.caja(m, v, -l, -l, -l, l * 2, l * 2, l * 2, c, false, true); Figuras.caja(m, v, -l * 1.2F, -l * .5F, -l * .5F, l * 2.4F, l, l, Escena.mezcla(c, 0xFFFFFF, .4F), false, true); }
        }
        s.popPose();
    }
    private void rayo(PoseStack s, VertexConsumer v, Actor a) { float y0 = alto(a) * .65F; int n = 22; for (int i = 0; i < n; i++) { float k = i / (float) n, o = Mth.sin(i * 1.3F + edad * 1.1F) * .07F, l = .07F + .03F * Mth.sin(edad + i); float x = Mth.lerp(k, a.x, a.g.tx) + o, y = Mth.lerp(k, y0, a.g.ty) + o, z = Mth.lerp(k, a.z, a.g.tz); Figuras.caja(s.last(), v, x - l, y - l, z - l * 2, l * 2, l * 2, l * 4, i % 2 == 0 ? 0x90F0D0 : 0xFFF0A0, false, true); } }
    private void libro(PoseStack s, MultiBufferSource.BufferSource b, float t) {
        s.pushPose(); float g = tiembla1 > 0 ? Mth.sin(t * 3) * .12F : 0; s.translate(g, 2.5F + Mth.sin(t * .07F) * .18F, -7.3F); s.mulPose(Axis.YP.rotationDegrees(-90)); s.mulPose(Axis.ZP.rotationDegrees(62)); s.scale(3.1F, 3.1F, 3.1F); float ab = fin != null && fin == yo ? Math.max(.05F, 1 - cartelEdad * .04F) : 1; libro.setupAnim(t * .4F, Mth.clamp(Mth.frac(t * .01F) * 1.6F - .3F, 0, 1), Mth.clamp(Mth.frac(t * .01F + .5F) * 1.6F - .3F, 0, 1), ab); libro.renderToBuffer(s, b.getBuffer(RenderType.entityCutoutNoCull(LIBRO)), Figuras.LUZ, tiembla1 > 6 ? OverlayTexture.pack(0, true) : OverlayTexture.NO_OVERLAY, 1, 1, 1, 1); b.endBatch(); s.popPose();
    }
    private void otro(PoseStack s, MultiBufferSource.BufferSource b, float pa) {
        AbstractClientPlayer q = rival; if (q.isRemoved()) return; float a = q.yBodyRot, a0 = q.yBodyRotO, h = q.yHeadRot, h0 = q.yHeadRotO, x = q.getXRot(), x0 = q.xRotO; q.yBodyRot = q.yBodyRotO = q.yHeadRot = q.yHeadRotO = 0; q.setXRot(8); q.xRotO = 8; s.pushPose(); s.translate(tiembla1 > 0 ? Mth.sin((edad + pa) * 3) * .1F : 0, .1F, -7.1F); s.scale(1.6F, 1.6F, 1.6F); var d = Minecraft.getInstance().getEntityRenderDispatcher(); d.setRenderShadow(false); try { d.render(q, 0, 0, 0, 0, pa, s, b, Figuras.LUZ); } finally { d.setRenderShadow(true); q.yBodyRot = a; q.yBodyRotO = a0; q.yHeadRot = h; q.yHeadRotO = h0; q.setXRot(x); q.xRotO = x0; } b.endBatch(); s.popPose();
    }
}
