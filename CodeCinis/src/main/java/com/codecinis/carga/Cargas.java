package com.codecinis.carga;

import com.codecinis.CodeCinis;
import com.codecinis.core.*;
import com.codecinis.core.carga.*;
import com.codecinis.hilo.Hilo;
import java.nio.charset.StandardCharsets;
import java.util.*;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.registries.*;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.tags.*;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.*;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import net.minecraft.world.phys.*;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.event.entity.player.*;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.registries.*;

/**
 * Lo que carga cada jugador. Es una sola y es suya: la clase decide cómo se ve, cómo se abre y qué ventaja da, nunca lo que hay
 * adentro. No es un objeto, no se pierde al morir y nunca va a la tumba.
 */
public final class Cargas {
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, CodeCinis.ID);
    public static final RegistryObject<MenuType<CargaMenu>> MENU = MENUS.register("carga", () -> IForgeMenuType.create(CargaMenu::new));
    static final int VENTAJA = 2, ORDENA = 3, MARCA = 4, MARCAS = 5;
    private Cargas() { }

    /** Una carga y lo que se sabe de ella. */
    static final class S {
        Carga c = new Carga(new int[] {0}, 0);
        /** Cada cosa distinta que hay dentro, como objeto de verdad, y cuándo y dónde se guardó. */
        final Map<String, CompoundTag> que = new HashMap<>();
        final Set<String> marcas = new LinkedHashSet<>(), condena = new HashSet<>(), cuales = new HashSet<>(); /** El anochecer que ya había pasado al condenar por última vez. */ long cae = Long.MIN_VALUE;
        String forma = "";
        long tienen, caida = -1, golpe = -1000;
        int van, pago = -1, clase = -1, rango, hoy;
        boolean reabrio, recibe = true, danada;

        boolean tiene() { return clase >= 0 && (tienen >> clase & 1) != 0; }
        Datos.Una d() { return Datos.de(tiene() ? clase : -1); }
        boolean ventaja(String v) { return rango >= VENTAJA && tiene() && d().ventaja().equals(v); }
        boolean marca() { return rango >= MARCA && tiene() || ventaja("entrega"); }
        ItemStack cosa(String k, int n) { CompoundTag t = que.get(k); ItemStack s = t == null ? ItemStack.EMPTY : ItemStack.of(t.getCompound("i")); s.setCount(n); return s; }
    }
    private static final Map<UUID, S> DE = new HashMap<>();

    static S de(ServerPlayer p) {
        S s = DE.computeIfAbsent(p.getUUID(), u -> lee(Hilo.lee(p, "carga"))); var d = p.getCapability(PlayerDataEvents.DATA).orElse(null); int clase = d == null || !Datos.hay(d.archetype()) ? -1 : d.archetype();
        s.hoy = dia(p); if (clase != s.clase) { s.clase = clase; s.van = 0; s.cuales.clear(); s.condena.clear(); s.forma = ""; } s.rango = clase < 0 || !s.tiene() ? 0 : Math.max(0, Math.min(4, d.tier())); int[] m = s.d().modos(); String f = Arrays.toString(m) + s.rango; if (!f.equals(s.forma)) { s.forma = f; s.c.cambia(m, s.rango); guarda(p, s); avisa(p, s); if (p.containerMenu instanceof CargaMenu) p.closeContainer(); } return s;
    }
    private static S lee(CompoundTag t) {
        S s = new S(); if (t.isEmpty()) return s; s.tienen = t.getLong("tienen"); s.caida = t.contains("caida") ? t.getLong("caida") : -1; s.reabrio = t.getBoolean("reabrio"); s.van = t.getInt("van"); s.pago = t.contains("pago") ? t.getInt("pago") : -1; s.clase = t.contains("clase") ? t.getInt("clase") : -1; s.forma = t.getString("forma");
        for (Tag x : t.getList("cuales", Tag.TAG_STRING)) s.cuales.add(x.getAsString()); for (Tag x : t.getList("marcas", Tag.TAG_STRING)) s.marcas.add(x.getAsString()); for (Tag x : t.getList("condena", Tag.TAG_STRING)) s.condena.add(x.getAsString()); s.cae = t.contains("cae") ? t.getLong("cae") : Long.MIN_VALUE; CompoundTag q = t.getCompound("que"); for (String k : q.getAllKeys()) s.que.put(k, q.getCompound(k));
        Carga c = Carga.lee(t.getByteArray("c")); if (c == null) { s.danada = true; s.forma = ""; } else s.c = c; return s;
    }
    static void guarda(ServerPlayer p, S s) {
        CompoundTag t = new CompoundTag(); if (s.danada) { CompoundTag a = Hilo.lee(p, "carga"); String k = "carga_danada"; for (int i = 2; !Hilo.lee(p, k).isEmpty(); i++) k = "carga_danada" + i; Hilo.guarda(p, k, a); p.displayClientMessage(Component.translatable("codecinis.carga.danada"), false); s.danada = false; }
        Set<String> hay = new HashSet<>(); for (Seccion x : s.c.secciones()) for (int i = 0; i < x.cuantasFilas(); i++) hay.add(x.cosa(i).clave); for (int i = 0; i < s.c.cuantasPendientes(); i++) hay.add(s.c.cosaPendiente(i).clave); s.que.keySet().retainAll(hay); s.marcas.retainAll(hay); s.condena.retainAll(hay);
        t.putLong("tienen", s.tienen); if (s.caida >= 0) t.putLong("caida", s.caida); t.putBoolean("reabrio", s.reabrio); t.putInt("van", s.van); if (s.pago >= 0) t.putInt("pago", s.pago); t.putInt("clase", s.clase); t.putString("forma", s.forma); t.put("cuales", l(s.cuales)); t.put("marcas", l(s.marcas)); t.put("condena", l(s.condena)); t.putLong("cae", s.cae); CompoundTag q = new CompoundTag(); s.que.forEach(q::put); t.put("que", q); t.putByteArray("c", s.c.guarda()); Hilo.guarda(p, "carga", t);
    }
    private static ListTag l(Collection<String> c) { ListTag l = new ListTag(); c.forEach(x -> l.add(StringTag.valueOf(x))); return l; }

    // ------------------------------------------------------------------ de objeto a cosa

    static String clave(ItemStack s) { String k = BuiltInRegistries.ITEM.getKey(s.getItem()).toString(), t = datos(s); return t.isEmpty() ? k : k + "|" + UUID.nameUUIDFromBytes(t.getBytes(StandardCharsets.UTF_8)); }
    private static String datos(ItemStack s) { CompoundTag g = s.save(new CompoundTag()); return (!s.hasTag() || s.getTag().isEmpty() ? "" : s.getTag().toString()) + (g.contains("ForgeCaps") ? g.getCompound("ForgeCaps").toString() : ""); }
    private static boolean guardaOtras(ItemStack s) { if (s.getItem() instanceof BlockItem b && b.getBlock() instanceof ShulkerBoxBlock || s.getItem() instanceof BundleItem || com.codecinis.manos.Manos.es(s) || s.is(CodeCinis.BOOK.get())) return true; CompoundTag b = BlockItem.getBlockEntityData(s); return b != null && b.contains("Items") || BuiltInRegistries.ITEM.getKey(s.getItem()).getNamespace().equals("sophisticatedbackpacks") || s.getCapability(ForgeCapabilities.ITEM_HANDLER).isPresent(); }
    static Cosa cosa(ItemStack s) { int m = s.getMaxStackSize(), z = datos(s).length(); return new Cosa(clave(s), m >= 64 ? 64 : m >= 16 ? 16 : 1, Math.min(Cosa.BYTES + 1, 48 + z / 2), guardaOtras(s)); }

    /** Mete lo que quepa; lo resta del montón. Con sección −1 elige la que le toca. */
    static int mete(ServerPlayer p, S s, ItemStack i, int seccion, int n) {
        if (i.isEmpty() || !s.recibe) return 0; Cosa c = cosa(i); if (c.guardaOtras) { p.displayClientMessage(Component.translatable("codecinis.carga.no_entra"), true); return 0; } if (!c.entra()) { dice(p, "pesa"); return 0; } n = Math.min(n, i.getCount()); int van = 0, q = seccion >= 0 ? seccion : toca(s, i);
        if (s.que.get(c.clave) == null) s.que.put(c.clave, ficha(p, i)); if (q >= 0) van = s.c.mete(s.c.vuelta(), q, c, n); if (seccion < 0 && van < n) van += s.c.meteDonde(c, n - van); if (van > 0) { com.codecinis.aprende.Aprende.hizo(p, "mete"); s.que.get(c.clave).putInt("u", s.hoy); i.shrink(van); } return van;
    }
    private static CompoundTag ficha(ServerPlayer p, ItemStack i) { CompoundTag t = new CompoundTag(); ItemStack u = i.copyWithCount(1); t.put("i", u.save(new CompoundTag())); t.putInt("d", dia(p)); t.putString("b", p.level().getBiome(p.blockPosition()).unwrapKey().map(k -> k.location().toString()).orElse("")); return t; }
    /** En qué parte va cada cosa cuando la clase la reparte. Con una sola parte, cualquiera. */
    private static int toca(S s, ItemStack i) {
        int n = s.c.secciones().size(); if (n < 2 || s.d().modos()[0] != 0) return -1;
        if (n == 4) return i.is(ItemTags.COALS) || i.is(Items.BLAZE_ROD) || i.is(Items.MAGMA_CREAM) || i.is(Items.TORCH) || i.getItem() instanceof TieredItem ? 0 : i.is(ItemTags.FISHES) || i.getItem() instanceof PotionItem || i.is(Items.KELP) ? 1 : i.is(Items.SNOWBALL) || i.is(Items.ICE) || i.is(Items.FEATHER) || i.is(Items.QUARTZ) ? 2 : 3;
        int k = i.getItem() instanceof TieredItem || i.getItem() instanceof ArmorItem || i.getItem() instanceof ProjectileWeaponItem || i.isDamageableItem() ? 0 : i.isEdible() || i.getItem() instanceof PotionItem ? 1 : 2; return Math.min(k, n - 1);
    }
    static ItemStack saca(S s, int seccion, String clave, int n) { if (s.cosa(clave, 1).isEmpty()) return ItemStack.EMPTY; int van = seccion < 0 ? s.c.sacaPendiente(s.c.vuelta(), clave, n) : s.c.saca(s.c.vuelta(), seccion, clave, n); if (van > 0) s.que.get(clave).putInt("u", s.hoy); return van <= 0 ? ItemStack.EMPTY : s.cosa(clave, van); }
    static Comparator<String> orden(S s) { return Comparator.<String>comparingInt(k -> s.marcas.contains(k) ? 0 : 1).thenComparing(k -> { ItemStack i = s.cosa(k, 1); return i.isDamageableItem() ? 0 : i.isEdible() ? 1 : i.getItem() instanceof BlockItem ? 3 : 2; }).thenComparing(k -> k); }

    private static int dia(ServerPlayer p) { return com.codecinis.memoria.Memoria.dia(p.server); }
    private static long t(ServerPlayer p) { return p.server.overworld().getGameTime(); }

    // ------------------------------------------------------------------ abrir

    public static void conecta(IEventBus bus) { MENUS.register(bus); MinecraftForge.EVENT_BUS.register(Cargas.class); Hilo.atiende("carga", (p, t) -> { if (t.getInt("a") == 1) entrega(p); else abre(p); }); }

    private static void dice(ServerPlayer p, String k, Object... a) { p.displayClientMessage(Component.translatable("codecinis.carga." + k, a), true); }
    /** Si ahora no puede, dice por qué. */
    private static boolean puede(ServerPlayer p, S s) {
        if (!p.isAlive() || p.isSpectator()) return false; int q = Cierre.puede(t(p), s.golpe, s.caida, s.reabrio, true); if (q == Cierre.TRAS_CAER) { if (s.tiene()) dice(p, "cerrada", Component.translatable("codecinis.carga.reabre." + s.clase)); else dice(p, "cerrada.-1"); return false; } if (q == Cierre.EN_PELEA) { dice(p, "pelea"); return false; }
        boolean no = switch (s.d().costo()) { case "luz" -> p.level().getMaxLocalRawBrightness(p.blockPosition()) < 2; case "pared" -> { HitResult h = p.pick(5, 1, false); yield h.getType() != HitResult.Type.BLOCK || !p.level().getBlockState(((BlockHitResult) h).getBlockPos()).isFaceSturdy(p.level(), ((BlockHitResult) h).getBlockPos(), ((BlockHitResult) h).getDirection()); } case "sinmirada" -> !p.level().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(16), x -> x.getTarget() == p).isEmpty(); case "quieto" -> p.getDeltaMovement().horizontalDistanceSqr() > .003 || p.isSprinting(); default -> false; };
        if (no) dice(p, "no." + s.d().costo()); return !no;
    }
    public static void abre(ServerPlayer p) {
        S s = de(p); if (p.containerMenu != p.inventoryMenu || !puede(p, s)) return; com.codecinis.aprende.Aprende.hizo(p, "carga"); s.recibe = paga(p, s); if (s.d().costo().equals("hambre") && !p.isCreative()) p.causeFoodExhaustion(4); if (s.ventaja("orden")) s.c.ordena(orden(s)); if (s.ventaja("junta")) junta(p, s); if (s.ventaja("crece")) crece(p, s); s.c.acomoda(); guarda(p, s);
        NetworkHooks.openScreen(p, new SimpleMenuProvider((id, i, x) -> new CargaMenu(id, i, p, s), Component.translatable("codecinis.carga.nombre." + (s.tiene() ? s.clase : -1))), b -> CargaMenu.escribe(b, s)); if (!s.ventaja("disimulo")) suena(p, s.d().suena(), 1); brilla(p, s);
        if (s.ventaja("cobertura")) p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 60, 1, false, false));
    }
    private static void brilla(ServerPlayer p, S s) { if (s.d().cajas().isEmpty() && s.tiene()) { int c = switch (s.d().suena()) { case "hondo" -> 0x141018; case "papel" -> 0xB0ECFF; case "aire" -> 0xB8C8D0; case "tierra" -> 0x5A4632; default -> 0xC8B890; }; Vec3 v = p.position().add(p.getLookAngle().multiply(1, 0, 1).normalize().scale(s.d().costo().equals("pared") ? 1.2 : .7)); p.serverLevel().sendParticles(new DustParticleOptions(new org.joml.Vector3f((c >> 16 & 255) / 255F, (c >> 8 & 255) / 255F, (c & 255) / 255F), 1.3F), v.x, v.y + (s.d().costo().equals("pared") ? 1.2 : .06), v.z, 26, .45, s.d().costo().equals("pared") ? .6 : .02, .45, 0); } }
    static void suena(ServerPlayer p, String q, float tono) {
        SoundEvent e = switch (q) { case "tela" -> SoundEvents.WOOL_PLACE; case "hondo" -> SoundEvents.SCULK_BLOCK_PLACE; case "vidrio" -> SoundEvents.BOTTLE_FILL; case "papel" -> SoundEvents.BOOK_PAGE_TURN; case "piedra" -> SoundEvents.STONE_PLACE; case "madera" -> SoundEvents.BARREL_OPEN; case "metal" -> SoundEvents.ARMOR_EQUIP_IRON; case "hoja", "hongo" -> SoundEvents.AZALEA_LEAVES_PLACE; case "rayo" -> SoundEvents.COPPER_PLACE; case "moneda" -> SoundEvents.CHAIN_PLACE; case "aire" -> SoundEvents.FIRE_EXTINGUISH; case "hueso" -> SoundEvents.BONE_BLOCK_PLACE; case "tierra" -> SoundEvents.ROOTED_DIRT_BREAK; case "nada" -> null; default -> SoundEvents.ARMOR_EQUIP_LEATHER; }; if (e != null) p.level().playSound(null, p.blockPosition(), e, SoundSource.PLAYERS, .6F, tono);
    }

    /** Su costo, cada tres días: lo toma de la mochila o de la misma carga. Si no hay, no recibe cosas nuevas, pero siempre devuelve. */
    private static boolean paga(ServerPlayer p, S s) {
        String q = s.d().costo(); if (q.equals("agua_no")) return !p.isUnderWater(); if (!q.equals("comida") && !q.contains(":") || p.isCreative()) return true; int d = dia(p); if (s.pago < 0) s.pago = d; if (Cierre.recibe(d - s.pago)) return true;
        java.util.function.Predicate<ItemStack> f = i -> { if (i.isEmpty()) return false; if (q.equals("comida")) return comun(i); if (q.startsWith("#")) return i.is(TagKey.create(Registries.ITEM, new ResourceLocation(q.substring(1)))); for (String x : q.split(",")) if (BuiltInRegistries.ITEM.getKey(i.getItem()).toString().equals(x)) return !x.equals("minecraft:potion") || net.minecraft.world.item.alchemy.PotionUtils.getPotion(i) == net.minecraft.world.item.alchemy.Potions.WATER; return false; };
        Inventory v = p.getInventory(); for (int i = 0; i < 36; i++) if (f.test(v.getItem(i))) { boolean agua = v.getItem(i).is(Items.POTION); v.getItem(i).shrink(1); if (agua) v.placeItemBackInInventory(new ItemStack(Items.GLASS_BOTTLE)); s.pago = d; return true; }
        for (int i = 0; i < s.c.secciones().size(); i++) for (int k = 0; k < s.c.secciones().get(i).cuantasFilas(); k++) { String c = s.c.secciones().get(i).cosa(k).clave; if (f.test(s.cosa(c, 1))) { if (saca(s, i, c, 1).is(Items.POTION)) v.placeItemBackInInventory(new ItemStack(Items.GLASS_BOTTLE)); s.pago = d; return true; } } return false;
    }

    // ------------------------------------------------------------------ las ventajas

    private static final Item[][] METAL = {{Items.IRON_NUGGET, Items.IRON_INGOT, Items.IRON_BLOCK}, {Items.GOLD_NUGGET, Items.GOLD_INGOT, Items.GOLD_BLOCK}, {null, Items.COPPER_INGOT, Items.COPPER_BLOCK}};
    private static void junta(ServerPlayer p, S s) { for (Item[] m : METAL) for (int i = 0; i < 2; i++) { if (m[i] == null) continue; String k = BuiltInRegistries.ITEM.getKey(m[i]).toString(); int n = s.c.hay(k) - s.c.pendiente(k), de = n / 9 * 9; if (de > 0) cambia(p, s, k, de, new ItemStack(m[i + 1], de / 9)); } }
    private static void crece(ServerPlayer p, S s) { int queda = 8; for (Item i : new Item[] {Items.ROTTEN_FLESH, Items.POISONOUS_POTATO, Items.SPIDER_EYE}) { String k = BuiltInRegistries.ITEM.getKey(i).toString(); int n = Math.min(queda, s.c.hay(k) - s.c.pendiente(k)); if (n > 0) { cambia(p, s, k, n, new ItemStack(Items.BONE_MEAL, n)); queda -= n; } } }
    /** Cambia unas por otras adentro. Lo que no cupiera va a la mano: nada se pierde. */
    private static void cambia(ServerPlayer p, S s, String k, int n, ItemStack por) {
        int falta = n; for (int i = 0; i < s.c.secciones().size() && falta > 0; i++) falta -= s.c.saca(s.c.vuelta(), i, k, falta); if (falta > 0) { p.getInventory().placeItemBackInInventory(s.cosa(k, n - falta)); return; }
        while (!por.isEmpty()) { ItemStack x = por.split(por.getMaxStackSize()); boolean r = s.recibe; s.recibe = true; mete(p, s, x, -1, x.getCount()); s.recibe = r; if (!x.isEmpty()) p.getInventory().placeItemBackInInventory(x); }
    }
    /** Agachado: la primera cosa marcada llega a la mano sin abrir. */
    private static void entrega(ServerPlayer p) {
        S s = de(p); if (!s.ventaja("entrega")) { abre(p); return; } if (!puede(p, s)) return; for (String k : s.marcas) for (int i = 0; i < s.c.secciones().size(); i++) if (s.c.secciones().get(i).hay(k) > 0) { ItemStack x = saca(s, i, k, s.cosa(k, 1).getMaxStackSize()); Inventory v = p.getInventory(); if (v.getSelected().isEmpty()) v.setItem(v.selected, x); else v.placeItemBackInInventory(x); suena(p, s.d().suena(), 1.3F); guarda(p, s); return; } dice(p, "nada");
    }
    /** Lo que lleva diez días sin tocarse cae a los pies. */
    static void suelta(ServerPlayer p, S s) { int d = dia(p); Set<String> v = new HashSet<>(s.que.keySet()); v.removeAll(s.marcas); v.removeIf(c -> { CompoundTag t = s.que.get(c); return d - t.getInt(t.contains("u") ? "u" : "d") < 10; });
        for (String c : v) for (int i = 0; i < s.c.secciones().size(); i++) { ItemStack x; while (!(x = saca(s, i, c, s.cosa(c, 1).getMaxStackSize())).isEmpty()) p.drop(x, false); } }
    static boolean maldita(ItemStack i) { return EnchantmentHelper.hasBindingCurse(i) || EnchantmentHelper.hasVanishingCurse(i); }

    // ------------------------------------------------------------------ lo que pasa alrededor

    /** Si su clase todavía no le da su forma, o si está cerrada esperando algo. */
    public static boolean espera(ServerPlayer p) { S s = DE.get(p.getUUID()); return s != null && s.clase >= 0 && (!s.tiene() || s.caida >= 0 && !s.reabrio); }
    public static void pasa(ServerPlayer p, String hecho, Set<String> marcas, String... cuales) {
        if (!espera(p)) return; S s = de(p); if (s.clase < 0) return; Datos.Una d = Datos.de(s.clase);
        if (!s.tiene() && d.gana().vale(hecho, marcas)) { boolean nuevo = !d.gana().distinto(); if (!nuevo) for (String c : cuales) nuevo |= c != null && s.cuales.add(c); if (nuevo && ++s.van >= d.gana().veces()) toma(p, s); else { guarda(p, s); avisa(p, s); } }
        if (s.caida >= 0 && !s.reabrio && d.reabre().vale(hecho, marcas)) { s.reabrio = true; guarda(p, s); }
    }
    private static void toma(ServerPlayer p, S s) { s.tienen |= 1L << s.clase; s.cuales.clear(); de(p); dice(p, "toma", Component.translatable("codecinis.carga.nombre." + s.clase)); suena(p, s.d().suena(), .8F); guarda(p, s); avisa(p, s); }
    /** Para probar y para los libros: la da ya formada. */
    public static void da(ServerPlayer p) { S s = de(p); if (s.clase >= 0 && !s.tiene()) toma(p, s); }

    /** Para probar: cómo está, en una línea. */
    public static String estado(ServerPlayer p) { S s = de(p); StringBuilder b = new StringBuilder("clase " + s.clase + " tiene " + s.tiene() + " van " + s.van + " rango " + s.rango + " espacio " + s.c.espacio() + " recibe " + s.recibe + " caida " + s.caida + " reabrio " + s.reabrio + " ["); for (Seccion x : s.c.secciones()) { b.append(" |"); for (int i = 0; i < x.cuantasFilas(); i++) b.append(' ').append(x.cosa(i).clave.replace("minecraft:", "").split("\\|")[0]).append('=').append(x.cuantas(i)); } return b.append(" ] pendientes ").append(s.c.pendiente(null)).append(" marcas ").append(s.marcas.size()).toString(); }

    private static CompoundTag vista(ServerPlayer p, S s) { CompoundTag t = new CompoundTag(); t.putInt("id", p.getId()); t.putInt("c", s.tiene() ? s.clase : -1); t.putBoolean("v", s.que.size() > 0 || s.tiene()); t.putInt("mia", s.clase); t.putBoolean("si", s.tiene()); t.putInt("van", s.van); return t; }
    /** Cuántos anocheceres van. Se cuenta así para que dormir o saltar la hora no deje nada condenado a medias. */
    static long noches(long hora) { return Math.floorDiv(hora - 13000, 24000L); }
    private static boolean anochecio(S s, long hora) { long n = noches(hora); if (s.cae == Long.MIN_VALUE || n < s.cae) { s.cae = n; return false; } return n > s.cae; }
    private static void avisa(ServerPlayer p, S s) { if (p.connection != null) Hilo.aTodos(p, "carga_vista", vista(p, s)); }
    @SubscribeEvent public static void alSeguir(PlayerEvent.StartTracking e) { if (e.getTarget() instanceof ServerPlayer q && e.getEntity() instanceof ServerPlayer p) Hilo.a(p, "carga_vista", vista(q, de(q))); }
    /** Al cerrar el mundo no queda nada para el siguiente. */
    @SubscribeEvent public static void alCerrar(net.minecraftforge.event.server.ServerStoppedEvent e) { DE.clear(); }
    @SubscribeEvent public static void alEntrar(PlayerEvent.PlayerLoggedInEvent e) { if (e.getEntity() instanceof ServerPlayer p) avisa(p, de(p)); }
    @SubscribeEvent public static void alVolver(PlayerEvent.PlayerRespawnEvent e) { if (e.getEntity() instanceof ServerPlayer p) avisa(p, de(p)); }
    @SubscribeEvent public static void alPasarDeMundo(PlayerEvent.PlayerChangedDimensionEvent e) { if (e.getEntity() instanceof ServerPlayer p) avisa(p, de(p)); }
    @SubscribeEvent public static void alSalir(PlayerEvent.PlayerLoggedOutEvent e) { if (e.getEntity() instanceof ServerPlayer p) { S s = DE.remove(p.getUUID()); if (s != null) guarda(p, s); } }
    @SubscribeEvent(priority = EventPriority.LOWEST) public static void alMorir(LivingDeathEvent e) { if (!e.isCanceled() && e.getEntity() instanceof ServerPlayer p) { S s = de(p); s.caida = t(p); s.reabrio = false; guarda(p, s); } }
    @SubscribeEvent(priority = EventPriority.LOWEST) public static void alPelear(LivingDamageEvent e) {
        if (e.isCanceled() || e.getAmount() <= 0) return; ServerPlayer p = e.getEntity() instanceof ServerPlayer x && e.getSource().getEntity() != null ? x : e.getSource().getEntity() instanceof ServerPlayer x && e.getEntity() instanceof Enemy ? x : null; if (p == null) return; de(p).golpe = t(p); if (p.containerMenu instanceof CargaMenu) { p.closeContainer(); dice(p, "pelea"); }
    }
    /** Tocar o romper su tumba la reabre. */
    @SubscribeEvent public static void alTocar(PlayerInteractEvent.RightClickBlock e) {
        String n = BuiltInRegistries.BLOCK.getKey(e.getLevel().getBlockState(e.getPos()).getBlock()).toString(); if (e.getEntity() instanceof ServerPlayer p && n.startsWith("gravestone:")) reabre(p);
        // Agachado en el Pedestal con una mochila de las antiguas: todo pasa a la carga, o nada.
        if (n.equals("codecinis:pedestal_de_resonancia") && e.getEntity().isShiftKeyDown() && BuiltInRegistries.ITEM.getKey(e.getItemStack().getItem()).getNamespace().equals("sophisticatedbackpacks")) { if (e.getEntity() instanceof ServerPlayer p) vacia(p, e.getItemStack()); e.setCanceled(true); e.setCancellationResult(net.minecraft.world.InteractionResult.SUCCESS); }
    }
    @SubscribeEvent public static void alRomper(net.minecraftforge.event.level.BlockEvent.BreakEvent e) { if (e.getPlayer() instanceof ServerPlayer p && BuiltInRegistries.BLOCK.getKey(e.getState().getBlock()).getNamespace().equals("gravestone")) reabre(p); }
    private static void reabre(ServerPlayer p) { S s = de(p); if (s.caida >= 0 && !s.reabrio) { s.reabrio = true; guarda(p, s); } }
    private static void vacia(ServerPlayer p, ItemStack m) {
        var h = m.getCapability(ForgeCapabilities.ITEM_HANDLER).orElse(null); if (h == null) return; S s = de(p); List<Cosa> l = new ArrayList<>(); List<Integer> n = new ArrayList<>(); List<ItemStack> q = new ArrayList<>(); List<Integer> de = new ArrayList<>(); for (int i = 0; i < h.getSlots(); i++) { ItemStack x = h.getStackInSlot(i); if (x.isEmpty()) continue; if (h.extractItem(i, x.getCount(), true).getCount() != Math.min(x.getCount(), x.getMaxStackSize()) || x.getCount() > x.getMaxStackSize()) { dice(p, "mochila.no"); return; } l.add(cosa(x)); n.add(x.getCount()); q.add(x.copy()); de.add(i); }
        if (!s.c.adopta(l, n.stream().mapToInt(x -> x).toArray())) { dice(p, "mochila.no"); return; } for (ItemStack x : q) s.que.putIfAbsent(clave(x), ficha(p, x)); for (int i = 0; i < q.size(); i++) { ItemStack x = q.get(i), y = h.extractItem(de.get(i), x.getCount(), false); boolean es = ItemStack.isSameItemSameTags(x, y); int falta = x.getCount() - (es ? y.getCount() : 0); for (int k = 0; k < s.c.secciones().size() && falta > 0; k++) falta -= s.c.saca(s.c.vuelta(), k, clave(x), falta); if (falta > 0) s.c.sacaPendiente(s.c.vuelta(), clave(x), falta); if (!es && !y.isEmpty()) p.getInventory().placeItemBackInInventory(y); } guarda(p, s); dice(p, "mochila");
    }
    /** Desde Llama: lo del suelo entra solo si ya se lleva de eso. */
    @SubscribeEvent(priority = EventPriority.LOW) public static void alRecoger(EntityItemPickupEvent e) {
        if (e.isCanceled() || !(e.getEntity() instanceof ServerPlayer p)) return; S s = de(p); ItemStack i = e.getItem().getItem(); if (s.rango < 1 || !s.recibe || i.isEmpty() || s.c.hay(clave(i)) == 0 || Cierre.puede(t(p), -1000, s.caida, s.reabrio, true) != 0) return; Cosa c = cosa(i); int n = s.c.junta(c, i.getCount()); if (n <= 0) return; if (s.que.get(c.clave) != null) s.que.get(c.clave).putInt("u", s.hoy); p.take(e.getItem(), n); i.shrink(n); guarda(p, s); if (p.containerMenu instanceof CargaMenu m) m.refresca(); if (i.isEmpty()) { e.getItem().discard(); e.setCanceled(true); }
    }
    @SubscribeEvent public static void alQuebrar(PlayerDestroyItemEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || !(e.getOriginal().getItem() instanceof TieredItem q)) return; S s = de(p); if (!s.ventaja("restos")) return; ItemStack[] r = q.getTier().getRepairIngredient().getItems(); if (r.length > 0) { mete(p, s, r[0].copyWithCount(1), -1, 1); guarda(p, s); }
    }
    @SubscribeEvent public static void alPasar(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p) || p.tickCount % 10 != 3) return; S s = de(p); ServerLevel l = p.serverLevel(); long t = t(p); if (s.caida >= 0 && (s.reabrio || t - s.caida >= Cierre.UN_DIA)) { s.caida = -1; guarda(p, s); }
        if (s.ventaja("condena") && !s.condena.isEmpty() && !l.dimensionType().hasFixedTime() && anochecio(s, l.getDayTime())) { for (String k : new ArrayList<>(s.condena)) for (int i = 0; i < s.c.secciones().size(); i++) s.c.saca(s.c.vuelta(), i, k, 1 << 20); s.condena.clear(); suena(p, "aire", .7F); guarda(p, s); if (p.containerMenu instanceof CargaMenu m) m.refresca(); }
        if (s.ventaja("repone") && !(p.containerMenu instanceof CargaMenu)) { ItemStack i = p.getMainHandItem(); if (i.isStackable() && i.getCount() * 4 <= i.getMaxStackSize()) { String k = i.isEmpty() ? "" : clave(i); for (int q = 0; q < s.c.secciones().size() && !k.isEmpty(); q++) { int n = s.c.saca(s.c.vuelta(), q, k, i.getMaxStackSize() / 2 - i.getCount()); if (n > 0) { i.grow(n); guarda(p, s); break; } } } }
        if (s.ventaja("recoge") && s.recibe) for (ItemEntity x : l.getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(6), x -> x.isAlive() && !x.hasPickUpDelay() && s.c.hay(clave(x.getItem())) > 0)) { x.setDeltaMovement(p.position().add(0, .5, 0).subtract(x.position()).normalize().scale(.35)); x.hurtMarked = true; }
        if (!(p.containerMenu instanceof CargaMenu m)) return; if (s.d().costo().equals("cierra15") && ++m.abierta >= 30) { p.closeContainer(); return; } if (s.rango < VENTAJA || !s.tiene()) return;
        switch (s.d().ventaja()) {
            case "aviso" -> { LivingEntity q = l.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(10), x -> x instanceof Enemy && x.isAlive()).stream().findFirst().orElse(null); if (q != null && !m.aviso) { m.aviso = true; dice(p, "viene", q.getDisplayName()); p.level().playSound(null, p.blockPosition(), SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, .4F, 1.6F); } if (q == null) m.aviso = false; }
            case "calma" -> { for (Mob x : l.getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(10), x -> x.getTarget() == p && x.getMaxHealth() <= 60)) x.setTarget(null); }
            case "cobertura" -> p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 30, 1, false, false));
            case "luz" -> p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 260, 0, false, false));
            case "socorre" -> { if (p.tickCount % 40 == 3) for (LivingEntity x : l.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(6), x -> !(x instanceof Enemy) && x.getHealth() < x.getMaxHealth() && (x instanceof Player || x instanceof net.minecraft.world.entity.npc.AbstractVillager || x instanceof OwnableEntity o && p.getUUID().equals(o.getOwnerUUID())))) { if (come(s)) { x.heal(4); l.sendParticles(net.minecraft.core.particles.ParticleTypes.HEART, x.getX(), x.getY(1), x.getZ(), 3, .3, .2, .3, 0); m.refresca(); } break; } }
            default -> { }
        }
    }
    private static boolean comun(ItemStack i) { return i.isEdible() && !i.hasTag() && i.getRarity() == Rarity.COMMON; }
    private static boolean come(S s) { for (int i = 0; i < s.c.secciones().size(); i++) for (int k = 0; k < s.c.secciones().get(i).cuantasFilas(); k++) { String c = s.c.secciones().get(i).cosa(k).clave; if (!s.marcas.contains(c) && comun(s.cosa(c, 1))) return s.c.saca(s.c.vuelta(), i, c, 1) > 0; } return false; }
}
