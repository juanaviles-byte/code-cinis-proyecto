package com.codecinis.client.monstruos;

import com.codecinis.CodeCinis;
import com.codecinis.client.vestuario.*;
import com.codecinis.core.monstruos.*;
import com.codecinis.core.monstruos.Pose;
import com.codecinis.core.vestuario.*;
import com.codecinis.monstruos.Monstruos;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.*;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.level.block.*;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.*;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLPaths;

/** Lo que este juego sabe de los monstruos que ve: qué llevan, qué gesto están haciendo y si van a pegar. No decide nada. */
@Mod.EventBusSubscriber(modid = CodeCinis.ID, value = Dist.CLIENT)
public final class VistaMonstruos {
    /** Cuánto se nota el aviso antes de pegar, de 0 a 1. */
    private static final float AVISO = .85F;

    static final class Uno {
        long dato; Estado e; Quien q; Vestido vestido; long cosido = -1; int puestas = -1, inicio = -10000, dura = 50; boolean fama; float aviso, avisoAntes; int avisaHace;
        final Pose pose = new Pose();
    }
    private static final Map<Integer, Uno> SON = new HashMap<>();
    private static int ticks;
    /** Para medir: lo que gasta poner formas y gestos. El dibujo de los trozos lo cuenta {@link CapaVestuario}. */
    public static long nanos;
    /** Armar un cuerpo cuesta cerca de un milésimo de segundo: uno por tick, y el resto espera su turno. */
    private static boolean armoUno;

    private VistaMonstruos() { }

    // ---- ajuste: se guarda aparte ----
    private static Boolean ver;
    private static Path archivo() { return FMLPaths.CONFIGDIR.get().resolve("codecinis-monstruos.properties"); }
    /** Si este jugador quiere verlos vestidos. */
    public static boolean ver() {
        if (ver == null) { ver = true; Properties p = new Properties(); if (Files.exists(archivo())) try (Reader r = Files.newBufferedReader(archivo())) { p.load(r); ver = !p.getProperty("monstruos_de_cada_lugar", "si").trim().equals("no"); } catch (IOException | RuntimeException x) { ver = true; } }
        return ver && Monstruos.ENCENDIDO;
    }
    public static void ponVer(boolean si) { ver = si; Properties p = new Properties(); p.setProperty("monstruos_de_cada_lugar", si ? "si" : "no"); try (Writer w = Files.newBufferedWriter(archivo())) { p.store(w, "Code Cinis: monstruos_de_cada_lugar si o no"); } catch (IOException x) { com.mojang.logging.LogUtils.getLogger().warn("Code Cinis: no se pudo guardar el ajuste de los monstruos", x); } }

    // ---- lo que llega ----
    public static void llega(int id, long dato, boolean fama) {
        Estado e = Estado.abre(dato); if (e == null) { SON.remove(id); return; }
        Uno u = SON.computeIfAbsent(id, k -> new Uno()); Estado antes = u.e; u.dato = dato; u.e = e; u.fama = fama;
        Entity m = Minecraft.getInstance().level == null ? null : Minecraft.getInstance().level.getEntity(id);
        if (antes == null) return; // recién se ve: el gesto que traía ya pasó
        if (antes.turno != e.turno) { u.inicio = ticks; u.dura = dura(e); }
        if (m != null && u.q != null) for (int i = 0; i < u.q.zonas.size(); i++) if (e.zonas[i] > antes.zonas[i]) suelta(m, u, i, e.zonas[i] == Estado.PERDIDA && u.q.zonas.get(i).cae());
    }
    private static int dura(Estado e) { int b = 40 + (e.semilla * 7 + e.turno * 13) % 22; return switch (Verbo.de(e.verbo)) { case ESCUCHA, QUIETO, CUENTA, COSE, AMASA, ABRAZA, SONDEA -> b + 18; case SACUDE, TIRITA -> b - 10; default -> b; }; }

    /** Lo que se suelta o se cae deja unos pedacitos donde estaba, y se acaba. */
    private static void suelta(Entity m, Uno u, int zona, boolean todo) {
        float[] c = u.q.medio(semilla(m, u.e), zona); if (c == null) return; float g = m.getVisualRotationYInDegrees() * Mth.DEG_TO_RAD, k = 1 / 16F * (m instanceof Slime s ? s.getSize() : 1), x = c[0] * k, z = c[2] * k, a = Mth.cos(g), b = Mth.sin(g);
        BlockParticleOption p = new BlockParticleOption(ParticleTypes.BLOCK, rompe(u.q.zonas.get(zona).rompe()).defaultBlockState()); var r = m.level().random;
        for (int i = 0, n = todo ? 9 : 3; i < n; i++) m.level().addParticle(p, m.getX() + x * a + z * b + r.nextGaussian() * .12, m.getY() + c[1] * k + r.nextGaussian() * .1, m.getZ() + x * b - z * a + r.nextGaussian() * .12, 0, .05, 0);
    }
    private static Block rompe(String s) {
        return switch (s) {
            case "harina", "tiza" -> Blocks.WHITE_CONCRETE_POWDER; case "lana" -> Blocks.BROWN_WOOL; case "cuero" -> Blocks.BROWN_TERRACOTTA; case "noche" -> Blocks.BLACK_CONCRETE; case "vaina" -> Blocks.MOSS_BLOCK; case "vaina_seca" -> Blocks.HAY_BLOCK;
            case "hueso" -> Blocks.BONE_BLOCK; case "ahogado" -> Blocks.PRISMARINE; case "trapo" -> Blocks.PACKED_MUD; case "arena" -> Blocks.SANDSTONE; case "tela" -> Blocks.WHITE_WOOL; case "hojas" -> Blocks.OAK_LEAVES; case "lomo" -> Blocks.SPRUCE_LOG;
            case "cuajo" -> Blocks.SLIME_BLOCK; case "cana" -> Blocks.BAMBOO_BLOCK; case "ramita", "raiz" -> Blocks.OAK_LOG; default -> Blocks.GRAVEL;
        };
    }

    // ---- lo que lleva ----
    /** El fantasma cambia cada noche; los demás son siempre el mismo. */
    static int semilla(Entity m, Estado e) { return m.getType() == EntityType.PHANTOM ? (int) (e.semilla + m.level().getDayTime() / 24000 * 7919 & 0xffff) : e.semilla; }
    /** Con armadura en el cuerpo se ve como en el juego, para que la armadura calce. El casco solo no estorba. */
    private static boolean conArmadura(LivingEntity m) { return !m.getItemBySlot(EquipmentSlot.CHEST).isEmpty() || !m.getItemBySlot(EquipmentSlot.LEGS).isEmpty() || !m.getItemBySlot(EquipmentSlot.FEET).isEmpty(); }
    /** Cuánto se oscurece por el lugar donde anda y por estar mojado. */
    private static float tono(Estado e) { return switch (e.lugar) { case 1 -> .92F; case 2 -> 1; case 3 -> 1; case 4 -> .86F; case 5 -> .88F; default -> .97F; } * (e.mojado ? .8F : 1); }

    static Vestido de(LivingEntity m) {
        Uno u = SON.get(m.getId()); if (u == null || m.isBaby() || !ver() || conArmadura(m)) return null; int semilla = semilla(m, u.e); long como = u.e.aspecto() << 1 ^ (u.fama ? 1 : 0) ^ (long) semilla << 40;
        if (u.vestido == null || u.cosido != como) {
            if (armoUno) return u.vestido; armoUno = true;
            String ser = Monstruos.ser(m); u.q = ser == null ? null : Quien.de(ser, u.e.historia); if (u.q == null) return null;
            Vestuario v = Vestuario.comun(); Vestuario.Ser s = v.ser(ser); byte[] gasto = new byte[s.partes().size()];
            for (int i = 0; i < u.q.zonas.size(); i++) { float[] c = u.q.medio(semilla, i); if (c == null || u.e.zonas[i] == 0) continue; int n = s.parte((char) c[3]); gasto[n] = (byte) Math.max(gasto[n], u.q.zonas.get(i).cae() ? 1 : u.e.zonas[i] + 1); }
            List<Puesta> l = u.q.viste(semilla, u.e.perdidas()); if (u.fama) l.add(new Puesta("marca_" + ser, "callo", "callo", 0, 0, u.e.recuerdo == Recuerdo.GOLPE_DERECHA.ordinal()));
            Vestido nuevo = new Vestido(Armado.de(v, s, l, semilla, 3, gasto, null), semilla); if (u.vestido != null) System.arraycopy(u.vestido.suyas, 0, nuevo.suyas, 0, 8); u.vestido = nuevo; u.cosido = como;
        }
        u.vestido.tono = tono(u.e) * (u.e.quemado ? .62F : 1); return u.vestido;
    }
    /** Cómo le quedó esa parte del cuerpo; nulo si se ve como en el juego. */
    static Quien.Hueso hueso(LivingEntity m, char parte) { Uno u = SON.get(m.getId()); return u.q.hueso(parte, semilla(m, u.e)); }
    /** Si este cuadro se dibuja con su propia forma. */
    /** Ya lleva encima lo de su lugar. */ public static boolean vestido(LivingEntity m) { return seForma(m); }
    static boolean seForma(LivingEntity m) { Uno u = SON.get(m.getId()); return u != null && u.vestido != null && u.q != null && u.vestido.cabe() && !m.isBaby() && !m.isInvisible() && ver() && !conArmadura(m); }

    // ---- cada tick: a dónde van las señales ----
    @SubscribeEvent public static void alPasar(TickEvent.ClientTickEvent t) {
        Minecraft mc = Minecraft.getInstance(); if (t.phase != TickEvent.Phase.END || mc.level == null || mc.isPaused() || SON.isEmpty()) return; ticks++; armoUno = false;
        for (Map.Entry<Integer, Uno> x : SON.entrySet()) {
            Uno u = x.getValue(); if (u.vestido == null || u.q == null) continue; Estado e = u.e; float g = (ticks - u.inicio) / (float) u.dura; boolean hace = g >= 0 && g < 1 && e.verbo != 0;
            float m = hace ? Mth.sin(g * Mth.PI) : 0; float[] s = u.vestido.suyas; u.avisoAntes = u.aviso; u.aviso = Mth.clamp(u.aviso + (e.avisa ? .25F : -.2F), 0, 1); u.avisaHace = e.avisa ? u.avisaHace + 1 : 0;
            s[0] = hace && e.mana == 1 ? Math.min(1, m * 1.6F) : 0; s[1] = hace && e.mana == 2 ? Math.min(1, m * 1.6F) : 0; s[2] = e.avisa ? 1 : 0; s[3] = hace && (e.verbo == Verbo.ACOMODA.ordinal() || e.verbo == Verbo.SACUDE.ordinal() || e.verbo == Verbo.RASCA.ordinal()) ? m : 0;
            s[4] = e.mojado ? 1 : 0; s[5] = e.quemado ? 1 : 0; s[6] = u.fama ? 1 : 0; s[7] = hace || e.avisa ? 2.4F * Mth.sin(ticks * (e.verbo == Verbo.SACUDE.ordinal() ? .8F : .42F)) : 0;
            if (hace && mc.level.getEntity(x.getKey()) instanceof Slime q && q.onGround()) switch (Verbo.de(e.verbo)) { // no tiene brazos: contesta con todo el cuerpo
                case EMPINA, ACOMODA, MUESTRA -> q.targetSquish = .32F * m; case ENCOGE, INCLINA, QUIETO, TAPA -> q.targetSquish = -.3F * m; default -> q.targetSquish = .2F * m * Mth.sin(ticks * .9F); }
        }
    }

    /** Pone el gesto en las partes del modelo, después de la postura de siempre. Falso: no hay nada que poner. */
    static boolean posa(LivingEntity m, int cuerpo, float[][] h, float parcial, float paso, float anda, boolean manos) {
        Uno u = SON.get(m.getId()); if (u == null || u.q == null || m.isBaby() || !ver()) return false; Pose p = u.pose; Estado e = u.e; float cuerpoY = Mth.rotLerp(parcial, m.yBodyRotO, m.yBodyRot);
        p.reloj = ticks + parcial; boolean forma = seForma(m); p.postura = forma ? u.q.postura : null; p.espejo = u.q.zurdo(e.semilla); p.recuerdo = e.recuerdo; p.porte = u.q.porte(e.semilla); p.paso = paso; p.anda = Math.min(1, anda); p.manosOcupadas = manos || m.getAttackAnim(parcial) > 0;
        float av = Mth.lerp(parcial, u.avisoAntes, u.aviso), g = (p.reloj - u.inicio) / u.dura; p.rumbo = Mth.wrapDegrees(e.rumbo * 11.25F - cuerpoY) * Mth.DEG_TO_RAD; p.altura = e.altura == 0 ? .6F : e.altura == 1 ? 0 : e.altura == 2 ? -.5F : -.85F;
        p.zurdo = p.espejo; p.veces = 1 + (e.semilla / 3 + e.turno * 5) % 3; p.fuerza = .78F + (e.semilla / 7 + e.turno * 11) % 9 * .05F; p.cierre = e.cierre;
        if (av > .01F) { p.verbo = u.q.aviso.ordinal(); p.cierre = 0; p.rumbo = 0; p.altura = -.05F; p.t = .24F + .05F * Mth.sin(p.reloj * .5F); p.peso = av * AVISO; }
        else if (g >= 0 && g < 1) { p.verbo = e.verbo; p.t = g; p.peso = 1; } else { p.verbo = 0; p.peso = 0; }
        p.aplica(cuerpo, h); return true;
    }

    @SubscribeEvent public static void alIrse(EntityLeaveLevelEvent e) { if (e.getLevel().isClientSide()) SON.remove(e.getEntity().getId()); }
    @SubscribeEvent public static void alSalir(ClientPlayerNetworkEvent.LoggingOut e) { SON.clear(); }

    @Mod.EventBusSubscriber(modid = CodeCinis.ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class AlArmar {
        @SubscribeEvent public static void listo(EntityRenderersEvent.RegisterRenderers e) { if (Monstruos.ENCENDIDO) Monstruos.SERES.forEach(AlArmar::uno); }
        @SuppressWarnings("unchecked") private static void uno(EntityType<?> t, String ser) { CapaVestuario.viste((EntityType<LivingEntity>) t, ser, VistaMonstruos::de); }
        @SubscribeEvent(priority = net.minecraftforge.eventbus.api.EventPriority.LOWEST) public static void capas(EntityRenderersEvent.AddLayers e) { if (Monstruos.ENCENDIDO) Monstruos.SERES.keySet().forEach(t -> Cuerpos.cambia(e, t)); }
    }
}
