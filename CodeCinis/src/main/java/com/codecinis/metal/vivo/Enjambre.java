package com.codecinis.metal.vivo;

import com.codecinis.metal.core.*;
import com.codecinis.metal.core.Orden.*;
import com.codecinis.metal.cartas.Mazo;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.*;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.*;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.*;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.*;

/** El metal vivo: cuanto queda, que hace y que ordenes cumple solo. Todo lo decide el servidor. */
public final class Enjambre {
    public static final int MAX = 100, CUERPO = 30, HERIDA = 3600, PRESTA = 40, PARTE = 12, TARDA = 90, JAULA = 60, RESPIRO = 50;
    public enum R { SI, SIN_TRAJE, OCUPADO, SIN_ENJAMBRE, NADIE, NO_SABE, NO_CABE, NO_VALE, SIN_CARTA }
    public static final String[] ZONAS = {"brazo_d", "brazo_i", "patas", "espalda"};

    public static final class E {
        public boolean puesto, tiene; public int t, enjambre = MAX, ocupado, respiro, metales = 1, color = 0xE8E4DA, golpe, desde = 99; public final Si[] si = {Si.RODEADO, Si.NADA, Si.NADA}; public final Haz[] haz = {Haz.ESPINAS, Haz.NADA, Haz.NADA};
        public final Map<String, String> partes = new TreeMap<>(); public String receta = "", lee = "", cuerpo = ""; public float filo = 6; int quieto; LivingEntity presa; int jaula; boolean pasa, sucio; Item mano = Items.AIR; UUID doble; void quieto() { quieto = 0; }
        public boolean listo() { return puesto && t >= TARDA; }
        /** Lo que esta afuera o puesto en otra forma no se puede gastar. */
        public int tope() { return MAX - (doble == null ? 0 : PRESTA) - partes.size() * PARTE - (cuerpo.isEmpty() ? 0 : CUERPO); }
        boolean retoma;
        CompoundTag guarda() { CompoundTag n = new CompoundTag(); n.putBoolean("puesto", puesto); n.putBoolean("tiene", tiene); n.putInt("enjambre", enjambre); n.putInt("metales", metales); n.putString("receta", receta); n.putString("lee", lee); n.putFloat("filo", filo); int[] o = new int[6]; for (int i = 0; i < 3; i++) { o[i] = si[i].ordinal(); o[i + 3] = haz[i].ordinal(); } n.putIntArray("ordenes", o); CompoundTag p = new CompoundTag(); partes.forEach(p::putString); n.put("partes", p); return n; }
        static E lee(CompoundTag n) { E e = new E(); e.retoma = true; if (n.isEmpty()) return e; e.puesto = n.getBoolean("puesto"); e.tiene = n.getBoolean("tiene") || e.puesto; e.t = e.puesto ? TARDA : 0; e.enjambre = Math.max(0, Math.min(MAX, n.getInt("enjambre"))); e.metales = n.getInt("metales") | 1; if (Cuerpo6.de(n.getString("receta")) != null) e.receta = n.getString("receta"); e.lee = n.getString("lee"); e.filo = Math.max(6, Math.min(10, n.getFloat("filo"))); int[] o = n.getIntArray("ordenes"); if (o.length == 6) for (int i = 0; i < 3; i++) { e.si[i] = Si.values()[Math.floorMod(o[i], Si.values().length)]; e.haz[i] = Haz.values()[Math.floorMod(o[i + 3], Haz.values().length)]; } CompoundTag p = n.getCompound("partes"); for (String k : p.getAllKeys()) if (List.of(ZONAS).contains(k)) e.partes.put(k, p.getString(k)); return e; }
    }
    private static final Map<UUID, E> DE = new HashMap<>();
    private Enjambre() { }
    /** Quien puede usar el metal. En el banco, cualquiera; en el proyecto, la clase. */
    public static java.util.function.Predicate<Player> PUERTA = p -> true;

    private static CompoundTag caja(Player p) { CompoundTag r = p.getPersistentData(), n = r.getCompound(Player.PERSISTED_NBT_TAG); r.put(Player.PERSISTED_NBT_TAG, n); return n; }
    public static E de(Player p) { return DE.computeIfAbsent(p.getUUID(), u -> E.lee(caja(p).getCompound("azogue"))); }
    static void guarda(Player p, E e) { caja(p).put("azogue", e.guarda()); }
    public static void olvida(UUID u) { DE.remove(u); }

    // ------------------------------------------------------------------ lo que se pide

    public static R pide(ServerPlayer p, String q) {
        if (!PUERTA.test(p)) return R.SIN_TRAJE; E e = de(p); String[] s = q.split(" ");
        switch (s[0]) {
            case "pone" -> { if (e.puesto) return R.OCUPADO; pone(p, e); return R.SI; }
            case "llama" -> { if (e.puesto) return R.OCUPADO; Terminal.Percha h = Terminal.lejos(p); if (h == null) { if (!e.tiene) return R.NADIE; pone(p, e); return R.SI; } int c = Math.min(40, (int) Math.sqrt(h.getBlockPos().distToCenterSqr(p.position())) / 8); if (e.enjambre < c) return R.SIN_ENJAMBRE; e.enjambre = Math.min(MAX, e.enjambre + h.descanso()) - c; h.suelta(); pone(p, e); return R.SI; }
            case "saca" -> { if (!e.puesto) return R.SIN_TRAJE; vuelve(p, e, true); suelta(e); e.puesto = false; e.t = 0; e.partes.clear(); e.cuerpo = ""; suena(p, SoundEvents.ARMOR_EQUIP_CHAIN, .8F, .7F); avisa(p, e); return R.SI; }
            case "orden" -> { if (s.length != 4) return R.NO_VALE; int i, a, b; try { i = Integer.parseInt(s[1]); a = Integer.parseInt(s[2]); b = Integer.parseInt(s[3]); } catch (NumberFormatException x) { return R.NO_VALE; } if (i < 0 || i > 2 || a < 0 || b < 0 || a >= Si.values().length || b >= Haz.values().length) return R.NO_VALE; if (!Orden.sabe(e.metales, Si.values()[a]) || !Orden.sabe(e.metales, Haz.values()[b])) return R.NO_SABE; e.si[i] = Si.values()[a]; e.haz[i] = Haz.values()[b]; avisa(p, e); return R.SI; }
            case "receta" -> { Cuerpo6 c = s.length == 2 ? Cuerpo6.de(s[1]) : null; if (c == null || !c.vale()) return R.NO_VALE; if (!Mazo.abre(p, c)) return R.SIN_CARTA; e.receta = c.toString(); if (doble(p, e) != null) doble(p, e).viste(e.receta); avisa(p, e); return R.SI; }
            case "aprende" -> { if (!p.hasPermissions(2)) return R.NO_SABE; e.metales = s.length > 1 && s[1].equals("todo") ? Orden.TODOS : e.metales; avisa(p, e); return R.SI; }
            default -> { }
        }
        if (!e.listo()) return R.SIN_TRAJE; if (e.ocupado > 0 && !s[0].equals("vuelve") && !s[0].equals("parte") && !s[0].equals("cuerpo")) return R.OCUPADO;
        return switch (s[0]) {
            case "hoja" -> hoja(p, e); case "brazos" -> brazos(p, e); case "hilos" -> hilos(p, e); case "jaula" -> jaula(p, e); case "todo" -> todo(p, e); case "gigante" -> gigante(p, e); case "viste" -> viste(p, e); case "come" -> come(p, e); case "aprende_forma" -> forma(p, e);
            case "traje" -> doble(p, e) != null ? vuelve(p, e, false) : sale(p, e, s.length > 1 ? s[1] : ""); case "cuerpo" -> s.length != 2 ? R.NO_VALE : cuerpo(p, e, s[1]); case "vuelve" -> vuelve(p, e, false);
            case "parte" -> s.length != 3 ? R.NO_VALE : parte(p, e, s[1], s[2]); default -> R.NADIE;
        };
    }
    private static void pone(ServerPlayer p, E e) { e.puesto = e.tiene = true; if (!com.codecinis.armadura.Traje.alguna(p, 44)) p.displayClientMessage(net.minecraft.network.chat.Component.translatable("codecinis.traje.sin"), false); e.t = 0; e.desde = 99; suena(p, SoundEvents.LAVA_POP, 1, .6F); suena(p, SoundEvents.BEACON_ACTIVATE, .7F, 1.6F); avisa(p, e); }
    /** Un metal especial entra al enjambre y le enseña su palabra. Devuelve falso si ya la sabia. */
    public static boolean aprende(ServerPlayer p, int metal) { E e = de(p); int m = 1 << metal; if (metal < 0 || metal >= Orden.METALES || (e.metales & m) != 0) return false; e.metales |= m; suena(p, SoundEvents.AMETHYST_BLOCK_CHIME, 1, 1.4F); avisa(p, e); return true; }

    private static boolean gasta(E e, int n) { if (e.enjambre < n) return false; e.enjambre -= n; e.quieto = 0; e.sucio = true; return true; }
    private static boolean enemigo(Player p, LivingEntity q) { return q != p && q.isAlive() && !(q instanceof Doble d && p.getUUID().equals(d.dueno())) && !(q instanceof TamableAnimal t && t.isOwnedBy(p)) && !p.isAlliedTo(q); }
    private static boolean hostil(Player p, LivingEntity q) { return enemigo(p, q) && (q instanceof Enemy || q instanceof Mob m && m.getTarget() == p); }
    private static List<LivingEntity> cerca(Player p, double r) { return p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(r), q -> hostil(p, q) && q.distanceTo(p) <= r + q.getBbWidth()); }
    private static LivingEntity mira(Player p, double r, double ancho) { Vec3 o = p.getEyePosition(), m = p.getLookAngle(); return p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(r), q -> enemigo(p, q) && !(q instanceof Player) && q.distanceTo(p) <= r && q.getBoundingBox().getCenter().subtract(o).normalize().dot(m) > ancho && p.hasLineOfSight(q)).stream().max(Comparator.comparingDouble(q -> q.getBoundingBox().getCenter().subtract(o).normalize().dot(m) - q.distanceTo(p) * .004)).orElse(null); }
    private static void hiere(ServerPlayer p, LivingEntity q, float n) { q.invulnerableTime = 0; q.hurt(p.damageSources().playerAttack(p), n); }
    private static void empuja(Entity p, LivingEntity q, double k, double y) { Vec3 v = q.position().subtract(p.position()).multiply(1, 0, 1); v = v.lengthSqr() < 1e-4 ? new Vec3(0, 0, 1) : v.normalize(); double r = 1 - q.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE); q.push(v.x * k * r, y * r, v.z * k * r); q.hurtMarked = true; }
    private static void suena(Entity p, SoundEvent s, float v, float t) { p.level().playSound(null, p.getX(), p.getY(), p.getZ(), s, SoundSource.PLAYERS, v, t); }

    // ------------------------------------------------------------------ pelear

    private static R hoja(ServerPlayer p, E e) {
        String b = e.partes.get("brazo_d"); Cuerpo6 yo = entera(e); float filo = yo == null ? e.filo : 2 + yo.dano() + Mazo.de(p).get(e.cuerpo).nivel; boolean pesado = yo == null ? b != null : yo.dano() >= 8; if (!gasta(e, 2)) return R.SIN_ENJAMBRE; e.golpe = e.desde < 26 ? (e.golpe + 1) % 3 : 0; e.desde = 0; e.ocupado = pesado ? 20 : 11; double largo = pesado ? 3.4 : 4.0; Vec3 m = p.getLookAngle(); int n = 0;
        for (LivingEntity q : p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(largo), w -> enemigo(p, w) && w.distanceTo(p) <= largo && p.hasLineOfSight(w))) { Vec3 v = q.getBoundingBox().getCenter().subtract(p.getEyePosition()).normalize(); if (v.dot(m) < (e.golpe == 2 ? .90 : .45)) continue; hiere(p, q, (pesado && yo == null ? filo + 4 : filo) * (e.golpe == 2 ? 1.4F : 1)); empuja(p, q, pesado ? .9 : .3, pesado ? .25 : .05); if (++n >= (e.golpe == 2 ? 1 : 4)) break; }
        suena(p, n > 0 ? SoundEvents.PLAYER_ATTACK_SWEEP : SoundEvents.PLAYER_ATTACK_WEAK, .8F, pesado ? .6F : 1.3F); Red7.hace(p, "espada", -1, e.golpe); return R.SI;
    }
    private static R brazos(ServerPlayer p, E e) {
        Vec3 m = p.getLookAngle(), o = p.getEyePosition(); List<LivingEntity> l = p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(14), q -> hostil(p, q) && q.distanceTo(p) <= 14 && q.getBoundingBox().getCenter().subtract(o).normalize().dot(m) > .35 && p.hasLineOfSight(q)); if (l.isEmpty()) return R.NADIE; if (!gasta(e, 12)) return R.SIN_ENJAMBRE; e.ocupado = 34; l.sort(Comparator.comparingDouble(q -> q.distanceToSqr(p)));
        // Cuatro tiros, repartidos entre los que haya.
        for (int i = 0; i < 4; i++) { LivingEntity q = l.get(i % l.size()); if (q.isAlive()) hiere(p, q, 4); } suena(p, SoundEvents.FIRECHARGE_USE, .8F, 1.7F); Red7.hace(p, "brazos", l.get(0).getId(), l.size() > 1 ? l.get(1).getId() : -1); return R.SI;
    }
    private static R hilos(ServerPlayer p, E e) { LivingEntity q = mira(p, 12, .94); if (q == null) return R.NADIE; if (!gasta(e, 6)) return R.SIN_ENJAMBRE; e.ocupado = 12; atrae(p, q); com.codecinis.metal.cartas.Baraja.lee(p, q, Mazo.Via.LEIDA); Red7.hace(p, "hilos", q.getId(), 0); return R.SI; }
    private static void atrae(ServerPlayer p, LivingEntity q) { double k = 1 - q.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE), d = Math.max(0, q.distanceTo(p) - 1.8); Vec3 v = p.position().subtract(q.position()).multiply(1, 0, 1).normalize(); q.setDeltaMovement(v.x * d * .24 * k, .28 * k, v.z * d * .24 * k); q.hurtMarked = true; suena(p, SoundEvents.CHAIN_BREAK, .8F, 1.2F); }
    private static R jaula(ServerPlayer p, E e) { LivingEntity q = mira(p, 9, .93); if (q == null) return R.NADIE; if (q.getMaxHealth() > 100 || q.getBbWidth() > 2) return R.NO_CABE; if (!gasta(e, 25)) return R.SIN_ENJAMBRE; e.ocupado = 14; e.presa = q; e.jaula = JAULA; suena(p, SoundEvents.CHAIN_PLACE, 1, .7F); Red7.hace(p, "jaula", q.getId(), 0); return R.SI; }
    private static R todo(ServerPlayer p, E e) { if (e.enjambre < 40) return R.SIN_ENJAMBRE; LivingEntity q = mira(p, 5, .80); if (q == null) return R.NADIE; float n = 6 + e.enjambre / 6F; e.enjambre = 10; e.quieto = 0; e.ocupado = 40; hiere(p, q, n); empuja(p, q, 1.8, .5); suena(p, SoundEvents.ANVIL_LAND, 1, .5F); Red7.hace(p, "espada", q.getId(), 2); avisa(p, e); return R.SI; }

    /** El traje sale y crece. Pide el metal casi lleno, dura veinte segundos y despues vuelve. */
    private static R gigante(ServerPlayer p, E e) { Doble d = doble(p, e); if (d != null) return vuelve(p, e, false); if (e.enjambre < 80) return R.SIN_ENJAMBRE; R r = sale(p, e, ""); if (r != R.SI) return r; d = doble(p, e); if (d != null) d.crece(400); gasta(e, 30); suena(p, SoundEvents.IRON_GOLEM_REPAIR, 1, .5F); avisa(p, e); return R.SI; }
    /** Cubre a otro un minuto: a quien pelea contigo, o a otro jugador. */
    private static R viste(ServerPlayer p, E e) { Vec3 o = p.getEyePosition(), m = p.getLookAngle(); LivingEntity q = p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(8), w -> w != p && w.isAlive() && !hostil(p, w) && !(w instanceof Doble) && w.getBoundingBox().getCenter().subtract(o).normalize().dot(m) > .92).stream().min(Comparator.comparingDouble(w -> w.distanceToSqr(p))).orElse(null); if (q == null) return R.NADIE; if (!gasta(e, 15)) return R.SIN_ENJAMBRE; e.ocupado = 14; q.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 1200, 1, false, false)); q.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 1200, 0, false, false)); suena(q, SoundEvents.ARMOR_EQUIP_NETHERITE, 1, 1.5F); Red7.hace(p, "viste", q.getId(), 1200); return R.SI; }
    public static boolean paga(ServerPlayer p, int n) { return gasta(de(p), n); }
    public static void manda(ServerPlayer p) { avisa(p, de(p)); }
    /** Recupera enjambre desde afuera, por ejemplo de una armadura. */
    public static boolean bebe(ServerPlayer p, int n) { E e = de(p); if (!e.tiene || e.enjambre >= e.tope()) return false; e.enjambre = Math.min(e.tope(), e.enjambre + n); avisa(p, e); return true; }
    public static void quita(ServerPlayer p) { pide(p, "saca"); E e = de(p); if (e.puesto) { e.puesto = false; e.t = 0; avisa(p, e); } }

    // ------------------------------------------------------------------ comer, leer y cambiar

    /** Lo que enseña cada metal. Mientras no existan los metales propios, lo enseñan estas cosas del juego base. El proyecto cambia la lista. */
    public static final Map<Item, Integer> ENSENA = new HashMap<>(Map.of(Items.LIGHTNING_ROD, 1, Items.AMETHYST_SHARD, 2, Items.LODESTONE, 3, Items.EMERALD, 4, Items.PHANTOM_MEMBRANE, 5, Items.ENDER_PEARL, 6, Items.GHAST_TEAR, 7));
    private static R come(ServerPlayer p, E e) { ItemStack i = p.getMainHandItem(); Integer me = ENSENA.get(i.getItem()); if (me != null) { if (!aprende(p, me)) return R.NO_VALE; if (!p.getAbilities().instabuild) i.shrink(1); e.ocupado = 8; Red7.hace(p, "come", -1, 0); return R.SI; } int n = i.is(Items.IRON_NUGGET) || i.is(Items.GOLD_NUGGET) ? 3 : i.is(Items.IRON_INGOT) || i.is(Items.COPPER_INGOT) || i.is(Items.GOLD_INGOT) ? 20 : i.is(Items.NETHERITE_SCRAP) ? 60 : 0; if (n == 0) return R.NADIE; if (e.enjambre >= e.tope()) return R.NO_CABE; if (!p.getAbilities().instabuild) i.shrink(1); e.enjambre = Math.min(e.tope(), e.enjambre + n); e.ocupado = 8; suena(p, SoundEvents.GRINDSTONE_USE, .5F, 1.6F); Red7.hace(p, "come", -1, 0); avisa(p, e); return R.SI; }
    /** Lee el arma que tiene en la mano, sin gastarla. El filo toma lo mejor que haya leido. */
    private static R forma(ServerPlayer p, E e) { ItemStack i = p.getMainHandItem(); if (i.hasTag() && i.getTag().contains("temple", 10)) { com.codecinis.mas.Alquimia.ensena(p, i.getTag().getCompound("temple")); suena(p, SoundEvents.BREWING_STAND_BREW, 1, 1.4F); return R.SI; } double d = i.getAttributeModifiers(EquipmentSlot.MAINHAND).get(Attributes.ATTACK_DAMAGE).stream().mapToDouble(a -> a.getAmount()).sum(); if (d <= 0) return R.NADIE; float f = (float) Math.min(10, 1 + d); if (f <= e.filo) return R.NO_VALE; e.filo = f; e.lee = net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(i.getItem()).toString(); suena(p, SoundEvents.ENCHANTMENT_TABLE_USE, .8F, 1.5F); avisa(p, e); return R.SI; }
    private static final Map<String, Integer> ZONA = Map.of("brazo_d", 2, "brazo_i", 3, "patas", 4, "espalda", 5);
    private static boolean tomaParte(ServerPlayer p, String z, String c) { if (c.equals("zombi")) return true; Mazo.Carta k = Mazo.libre(p, c); return k != null && Mazo.toma(p, k.especie, Mazo.Uso.PARTE, q -> de(q).puesto && c.equals(de(q).partes.get(z))); }
    /** Todo el cuerpo pasa a ser el de una criatura guardada. */
    private static R cuerpo(ServerPlayer p, E e, String especie) {
        if (especie.equals("no")) { if (e.cuerpo.isEmpty()) return R.NADIE; e.cuerpo = ""; e.ocupado = 10; suena(p, SoundEvents.SCULK_BLOCK_BREAK, 1, .8F); avisa(p, e); return R.SI; }
        if (!e.cuerpo.isEmpty()) return R.OCUPADO; if (Mazo.cuerpo(especie) == null) return R.NO_VALE; if (e.enjambre < CUERPO) return R.SIN_ENJAMBRE; if (!Mazo.toma(p, especie, Mazo.Uso.CUERPO, q -> de(q).puesto && de(q).cuerpo.equals(especie))) return R.SIN_CARTA;
        e.partes.clear(); e.cuerpo = especie; e.enjambre = Math.min(e.enjambre, e.tope()); e.ocupado = 14; suena(p, SoundEvents.SCULK_CATALYST_BLOOM, 1, .6F); avisa(p, e); return R.SI;
    }
    private static Cuerpo6 entera(E e) { return e.cuerpo.isEmpty() ? null : Especie.entera(Mazo.cuerpo(e.cuerpo)); }
    private static R parte(ServerPlayer p, E e, String z, String c) { Integer n = ZONA.get(z); if (n == null) return R.NO_VALE; if (c.equals("no")) { if (e.partes.remove(z) == null) return R.NADIE; avisa(p, e); return R.SI; } if (!Cuerpo6.para(n).contains(c) || c.equals("-")) return R.NO_VALE; boolean nueva = !e.partes.containsKey(z); if (nueva && e.partes.size() >= 3) return R.NO_CABE; if (nueva && e.enjambre < PARTE) return R.SIN_ENJAMBRE; if (!e.cuerpo.isEmpty()) return R.NO_CABE; if (!tomaParte(p, z, c)) return R.SIN_CARTA; e.partes.put(z, c); e.enjambre = Math.min(e.enjambre, e.tope()); suena(p, SoundEvents.SLIME_BLOCK_PLACE, .9F, .7F); avisa(p, e); return R.SI; }

    // ------------------------------------------------------------------ el traje que pelea solo

    static Doble doble(ServerPlayer p, E e) { return e.doble == null ? null : p.serverLevel().getEntity(e.doble) instanceof Doble d && d.isAlive() ? d : null; }
    /** Delante y a un lado, donde se vea; si no cabe, mas cerca; si tampoco, encima de su dueno. */
    private static Vec3 sitio(ServerPlayer p, Doble d) {
        double[][] donde = {{30, 3.4}, {-30, 3.4}, {60, 1.6}, {-60, 1.6}};
        for (double[] q : donde) for (double h : new double[] {0, .5, 1, -1}) { Vec3 v = p.position().add(Vec3.directionFromRotation(0, p.getYRot() + (float) q[0]).scale(q[1])).add(0, h, 0); net.minecraft.world.phys.AABB c = d.getDimensions(Pose.STANDING).makeBoundingBox(v); if (p.level().noCollision(d, c) && !p.level().noCollision(d, c.move(0, -.6, 0))) return v; }
        return p.position();
    }
    private static R sale(ServerPlayer p, E e, String especie) { if (e.enjambre < PRESTA) return R.SIN_ENJAMBRE; String forma = especie.isEmpty() ? null : Mazo.cuerpo(especie); if (!especie.isEmpty()) { if (forma == null) return R.NO_VALE; if (!Mazo.toma(p, especie, Mazo.Uso.INVOCADA, q -> doble(q, de(q)) != null || de(q).ocupado > 8)) return R.SIN_CARTA; } Doble d = Terminal.DOBLE.get().create(p.serverLevel()); if (d == null) return R.NADIE; Vec3 v = sitio(p, d); d.moveTo(v.x, v.y, v.z, p.getYRot(), 0); d.especie = especie; if (forma != null) d.nivel = Mazo.de(p).get(especie).nivel; d.nace(p, forma == null ? e.receta : Especie.entera(forma).toString()); p.serverLevel().addFreshEntity(d); e.enjambre -= PRESTA; e.doble = d.getUUID(); e.ocupado = 12; suena(p, SoundEvents.IRON_GOLEM_REPAIR, .8F, 1.4F); Red7.hace(p, "sale", d.getId(), 0); avisa(p, e); return R.SI; }
    private static R vuelve(ServerPlayer p, E e, boolean calla) { Doble d = doble(p, e); if (d == null) { e.doble = null; return R.NADIE; } int n = Math.round(PRESTA * d.getHealth() / d.getMaxHealth()); e.doble = null; d.discard(); e.enjambre = Math.min(e.tope(), e.enjambre + n); if (!calla) { suena(p, SoundEvents.ARMOR_EQUIP_CHAIN, .8F, 1.3F); avisa(p, e); } return R.SI; }
    static void cayo(ServerPlayer p, String especie) { E e = de(p); if (!especie.isEmpty()) Mazo.vuelve(p, especie, HERIDA); e.doble = null; suena(p, SoundEvents.IRON_GOLEM_DEATH, .5F, 1.5F); avisa(p, e); }

    // ------------------------------------------------------------------ las ordenes

    private static boolean cumple(ServerPlayer p, E e, Si s, Entity x) { if (!e.listo() || e.respiro > 0) return false; for (int i = 0; i < 3; i++) if (e.si[i] == s && e.haz[i] != Haz.NADA && actua(p, e, e.haz[i], x)) { e.respiro = RESPIRO; Red7.hace(p, "orden", i, 0); return true; } return false; }
    private static boolean actua(ServerPlayer p, E e, Haz h, Entity x) {
        LivingEntity q = x instanceof LivingEntity l && enemigo(p, l) ? l : cerca(p, 8).stream().min(Comparator.comparingDouble(w -> w.distanceToSqr(p))).orElse(null);
        switch (h) { case PASA -> { if (!(x instanceof Projectile)) return false; } case SALTO, ATRAE, BRAZOS, DEVUELVE -> { if (q == null) return false; } case CIERRA -> { if (p.getHealth() >= p.getMaxHealth()) return false; } case TRAJE -> { if (e.doble != null || e.enjambre < PRESTA) return false; } default -> { } }
        if (!gasta(e, h.cuesta)) return false;
        switch (h) {
            case ESPINAS -> { for (LivingEntity w : cerca(p, 3.2)) { hiere(p, w, 5); empuja(p, w, .8, .25); } suena(p, SoundEvents.TRIDENT_HIT, 1, .7F); Red7.hace(p, "eriza", -1, 0); }
            case SALTO -> { List<LivingEntity> l = cerca(p, 9); int n = 0; for (LivingEntity w : l) { hiere(p, w, 5 - n); if (++n == 3) break; } suena(p, SoundEvents.LIGHTNING_BOLT_IMPACT, .5F, 1.8F); Red7.hace(p, "brazos", q.getId(), -1); }
            case BRAZOS -> { hiere(p, q, 5); Red7.hace(p, "brazos", q.getId(), -1); suena(p, SoundEvents.FIRECHARGE_USE, .7F, 1.7F); }
            case ATRAE -> { atrae(p, q); Red7.hace(p, "hilos", q.getId(), 0); }
            case CIERRA -> { p.heal(5); suena(p, SoundEvents.HONEY_BLOCK_PLACE, 1, 1.4F); Red7.hace(p, "hueco", -1, 0); }
            case SOSTIENE -> { p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 50, 0, true, false)); p.fallDistance = 0; Red7.hace(p, "abre", -1, 0); }
            case PASA -> { x.discard(); suena(p, SoundEvents.AMETHYST_BLOCK_HIT, 1, 1.6F); Red7.hace(p, "hueco", -1, 0); }
            case DEVUELVE -> { hiere(p, q, 6); empuja(p, q, .9, .2); Red7.hace(p, "eriza", q.getId(), 0); }
            case TRAJE -> { return sale(p, e, "") == R.SI; }
            default -> { return false; }
        }
        return true;
    }

    // ------------------------------------------------------------------ lo que pasa solo

    @SubscribeEvent public static void alPasar(TickEvent.PlayerTickEvent x) {
        if (x.phase != TickEvent.Phase.END || !(x.player instanceof ServerPlayer p)) return; E e = DE.get(p.getUUID()); if (e == null || !e.puesto && e.t > 200) return;
        e.t++; e.desde++; e.quieto++; if (e.ocupado > 0) e.ocupado--; if (e.respiro > 0) e.respiro--; if (!e.puesto) return;
        if (e.retoma) { e.retoma = false; for (String z : List.copyOf(e.partes.keySet())) if (!tomaParte(p, z, e.partes.get(z))) e.partes.remove(z); }
        if (e.quieto > 100 && p.tickCount % 15 == 0 && e.enjambre < e.tope()) { e.enjambre++; e.sucio = true; }
        if (e.doble != null && p.tickCount % 20 == 0 && doble(p, e) == null) { e.doble = null; e.sucio = true; }
        if (e.presa != null) { LivingEntity q = e.presa; if (!q.isAlive() || q.level() != p.level() || --e.jaula <= 0) { if (q.isAlive() && q.level() == p.level()) { hiere(p, q, 6); empuja(p, q, .4, .3); } suelta(e); } else { q.setDeltaMovement(Vec3.ZERO); q.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 5, 9, true, false)); q.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 5, 9, true, false)); if (q instanceof Mob m) m.getNavigation().stop(); if (e.jaula % 20 == 0) hiere(p, q, 1); q.setDeltaMovement(Vec3.ZERO); } }
        if (e.listo()) {
            Cuerpo6 yo = entera(e); boolean alas = e.partes.containsKey("espalda") || yo != null && yo.vuela(); if (alas && !p.onGround() && p.getDeltaMovement().y < -.1 && !p.isShiftKeyDown()) { p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 6, 0, true, false)); p.fallDistance = 0; }
            if ((e.partes.containsKey("patas") || yo != null && yo.paso() > .29F) && p.tickCount % 20 == 0) p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 30, 0, true, false));
            Item i = com.codecinis.manos.Manos.libre(p) ? Items.AIR : p.getMainHandItem().getItem(); if (i != e.mano) { boolean antes = e.mano != Items.AIR || i != Items.AIR; e.mano = i; if (antes && p.tickCount > 40) cumple(p, e, Si.CAMBIO, null); }
            if (e.respiro == 0) {
                for (Projectile f : p.level().getEntitiesOfClass(Projectile.class, p.getBoundingBox().inflate(4), f -> f.getOwner() != p && !f.onGround())) { Vec3 v = f.getDeltaMovement(); if (v.lengthSqr() > .01 && p.getBoundingBox().getCenter().subtract(f.position()).normalize().dot(v.normalize()) > .6 && cumple(p, e, Si.DISPARO, f)) break; }
                if (p.fallDistance > 3.5F) cumple(p, e, Si.CAIDA, null); else if (!p.onGround() && p.getDeltaMovement().y > 0 && !p.isInWater()) cumple(p, e, Si.AIRE, null);
                if (p.tickCount % 5 == 0) { List<LivingEntity> l = cerca(p, 4.5); if (l.size() >= 3) cumple(p, e, Si.RODEADO, l.get(0)); if (!l.isEmpty() || !cerca(p, 8).isEmpty()) cumple(p, e, Si.CERCA, null); if (p.getHealth() < p.getMaxHealth() * .4F) cumple(p, e, Si.HERIDO, null); if (p.level().isThundering() && p.level().canSeeSky(p.blockPosition())) cumple(p, e, Si.TORMENTA, null); }
            }
        }
        // El color: lo da el brebaje que lleva encima; si no, el que ponga la clase cercana.
        if (p.tickCount % 10 == 0) { int c = COLOR.applyAsInt(p); for (MobEffectInstance f : p.getActiveEffects()) if (f.isVisible()) { c = f.getEffect().getColor(); break; } if (c != e.color) { e.color = c; e.sucio = true; } }
        if (e.sucio && p.tickCount % 4 == 0 || p.tickCount % 60 == 0) avisa(p, e);
    }
    /** Que color le presta el entorno. El proyecto pone aqui el del pilar del aliado mas cercano. */
    public static java.util.function.ToIntFunction<Player> COLOR = p -> 0xE8E4DA;
    private static void suelta(E e) { e.presa = null; e.jaula = 0; }

    @SubscribeEvent(priority = EventPriority.LOW) public static void alHerir(LivingHurtEvent x) {
        if (!(x.getEntity() instanceof ServerPlayer p)) return; E e = DE.get(p.getUUID()); if (e == null || !e.listo()) return; Entity q = x.getSource().getDirectEntity();
        if (q instanceof LivingEntity) cumple(p, e, Si.GOLPE, q); if (x.getSource().is(net.minecraft.tags.DamageTypeTags.BYPASSES_ARMOR)) return;
        // El rayo desordena el metal: no lo cubre y calla las ordenes un rato.
        if (x.getSource().is(net.minecraft.tags.DamageTypeTags.IS_LIGHTNING)) { e.respiro = 120; e.enjambre = Math.max(0, e.enjambre - 20); avisa(p, e); return; }
        int n = Math.max(1, Math.round(x.getAmount() * 1.5F)); if (e.enjambre < 15) { x.setAmount(x.getAmount() * 1.15F); return; } gasta(e, Math.min(n, e.enjambre)); x.setAmount(x.getAmount() * .60F); Red7.hace(p, "hueco", q == null ? -1 : q.getId(), 0);
    }
    @SubscribeEvent public static void alMorir(LivingDeathEvent x) { if (!(x.getEntity() instanceof ServerPlayer p)) return; E e = DE.get(p.getUUID()); if (e == null) return; vuelve(p, e, true); suelta(e); if (!e.cuerpo.isEmpty()) Mazo.vuelve(p, e.cuerpo, HERIDA); e.cuerpo = ""; e.puesto = false; e.t = 0; e.partes.clear(); e.enjambre = Math.max(e.enjambre, 30); guarda(p, e); }
    @SubscribeEvent public static void alEntrar(PlayerEvent.PlayerLoggedInEvent x) { if (x.getEntity() instanceof ServerPlayer p && caja(p).contains("azogue")) avisa(p, de(p)); }
    /** Al cerrar el mundo no queda nada para el siguiente. */
    @SubscribeEvent public static void alCerrar(net.minecraftforge.event.server.ServerStoppedEvent e) { DE.clear(); }
    @SubscribeEvent public static void alSalir(PlayerEvent.PlayerLoggedOutEvent x) { if (x.getEntity() instanceof ServerPlayer p) { E e = DE.get(p.getUUID()); if (e == null) return; vuelve(p, e, true); suelta(e); guarda(p, e); DE.remove(p.getUUID()); } }
    @SubscribeEvent public static void alCruzar(PlayerEvent.PlayerChangedDimensionEvent x) { if (x.getEntity() instanceof ServerPlayer p) { E e = DE.get(p.getUUID()); if (e == null) return; e.doble = null; suelta(e); avisa(p, e); } }
    @SubscribeEvent public static void alVolver(PlayerEvent.PlayerRespawnEvent x) { if (x.getEntity() instanceof ServerPlayer p) { DE.remove(p.getUUID()); avisa(p, de(p)); } }
    @SubscribeEvent public static void alVer(PlayerEvent.StartTracking x) { if (x.getTarget() instanceof ServerPlayer p && x.getEntity() instanceof ServerPlayer a) { E e = DE.get(p.getUUID()); if (e != null) Red7.avisa(p, e, a); } }
    static void avisa(ServerPlayer p, E e) { e.sucio = false; guarda(p, e); Red7.avisa(p, e, null); }
}
