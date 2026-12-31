package com.codecinis.client.claro;

import com.codecinis.CodeCinis;
import com.codecinis.client.*;
import com.codecinis.client.libro.Bars;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.*;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.*;
import net.minecraft.util.Mth;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.*;
import net.minecraft.world.entity.npc.*;
import net.minecraft.world.entity.vehicle.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.*;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.gui.overlay.*;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Que hace cada boton sobre lo que se mira, con teclado o con el mando. Tres renglones como mucho, abajo a la derecha. Salen al
 * mirar otra cosa y se van solos; si lo mirado se puede usar, se quedan mientras se mire. No decide nada: solo lo cuenta.
 */
@Mod.EventBusSubscriber(modid = CodeCinis.ID, value = Dist.CLIENT)
public final class Mira {
    private static final int CABEN = 3, SE_VE = 70, SALE = 8, PESA = 60; private static final String T = "codecinis.mira.";
    /** {@code propio}: es de la clase o del mundo de Code Cinis; va con su color. */
    private record Renglon(String boton, boolean agachado, boolean mantiene, String dice, boolean propio) { }
    private static List<Renglon> son = List.of(), antes = List.of(); private static String que = ""; private static int desde = -1000, ticks; private static boolean queda; private static float ve;
    private Mira() { }

    private static String t(String k) { return I18n.get(T + k); }
    private static Renglon r(String boton, String clave) { return new Renglon(boton, false, false, t(clave), false); }

    @SubscribeEvent public static void alPasarMira(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return; Minecraft m = Minecraft.getInstance(); LocalPlayer p = m.player; if (p == null || m.level == null) { son = List.of(); ve = 0; que = ""; return; } if (m.isPaused()) return; ticks++;
        if (ticks % 3 == 0) {
            List<Renglon> l = new ArrayList<>(); boolean usa = false; if (Ajustes.linea() && m.screen == null && !p.isSpectator() && com.codecinis.client.cuerpos.VistaCuerpos.mia() == null) usa = junta(m, p, l);
            StringBuilder b = new StringBuilder(); for (Renglon x : l) b.append(x.boton).append(x.dice); if (!b.toString().equals(que)) { que = b.toString(); if (!son.isEmpty()) antes = son; son = l.isEmpty() ? son : List.copyOf(l); desde = l.isEmpty() ? -1000 : ticks; } queda = usa && !l.isEmpty();
        }
        ve = Mth.clamp(ve + (queda || ticks - desde < SE_VE ? 1F : -1F) / SALE, 0, 1);
    }

    /** @return si lo mirado se puede usar: entonces la ayuda no se va */
    private static boolean junta(Minecraft m, LocalPlayer p, List<Renglon> l) {
        HitResult h = m.hitResult; boolean libro = ClientBook.isActive(), pelea = Claro.enPelea(); ItemStack s = p.getMainHandItem(), o = p.getOffhandItem(); boolean usa = false;
        if (h instanceof EntityHitResult x) usa = ser(p, x.getEntity(), s, l, libro); else if (h instanceof BlockHitResult x && h.getType() == HitResult.Type.BLOCK) usa = bloque(m, p, x, s, l, libro);
        boolean l2 = l.stream().anyMatch(x -> x.boton.equals("L2") && !x.agachado), r2 = l.stream().anyMatch(x -> x.boton.equals("R2"));
        if (libro) { if (!l2 && l.size() < CABEN && h != null && h.getType() == HitResult.Type.MISS) { l.add(r("izquierda", "rueda")); l.add(r("abajo", "guarda")); } return usa; }
        if (!l2 && s.getItem() instanceof com.codecinis.mas.ParteItem) { l.add(r("L2", "guarda_parte")); l2 = true; }
        // Lo de la clase, segun lo que tiene enfrente. Lo dice la misma base que despues lo hace.
        Fichas.Clase c = Claro.suya(); for (Fichas.Boton b : c.cerrado) {
            if (l.size() >= CABEN) break; boolean viva = b.cuando().startsWith("viva:"); if (viva ? !Vivas.sirve(b) : Condicion.falta(p, b.cuando(), 16) != null) continue; if (b.nombre().equals("L2") && !b.agachado() && l2 || b.nombre().equals("R2") && !b.mantiene() && r2 || b.nombre().equals("panel") || b.nombre().equals("abajo")) continue; if (b.agachado() && !p.isShiftKeyDown() && usa) continue;
            String d = viva ? Vivas.dice(b.id() + ".hace") : b.hace(); if (d.isEmpty()) continue; if (b.nombre().equals("L2") && !b.agachado()) l2 = true; l.add(new Renglon(b.nombre(), b.agachado(), b.mantiene(), d, true));
        }
        if (!l2 && l.size() < CABEN) { String d = mano(p, s); if (d.isEmpty()) d = mano(p, o); if (!d.isEmpty()) { l.add(0, r("L2", d)); l2 = true; } }
        // A la nada: con que seguir. En pelea no se explica lo de siempre.
        if (l.size() < CABEN && !pelea && h != null && h.getType() == HitResult.Type.MISS) { l.add(r("abajo", "saca")); if (l.size() < CABEN) l.add(r("panel", "lee")); }
        return usa || pelea && !l.isEmpty() && Condicion.apuntado(p, 6) != null;
    }

    /** Si ese boton ya se esta explicando abajo a la derecha: lo mismo no se dice dos veces. */
    static boolean dice(Fichas.Boton b) { if (ve <= 0) return false; for (Renglon r : son) if (r.boton.equals(b.nombre()) && r.agachado == b.agachado()) return true; return false; }

    // ---------------------------------------------------------------- un ser

    private static boolean ser(LocalPlayer p, Entity q, ItemStack s, List<Renglon> l, boolean libro) {
        String n = q.getClass().getSimpleName(); boolean vacia = s.isEmpty();
        // Con una carta en blanco en la mano, L2 es de la carta: antes que saludar, montar o lo que sea.
        if (s.is(com.codecinis.mas.Registro.CARTA.get()) && q instanceof LivingEntity v && !(q instanceof net.minecraft.world.entity.player.Player)) { String f = com.codecinis.mas.Cartas.falta(p, v); l.add(new Renglon("L2", false, false, t(f.isEmpty() ? "atrapa" : "atrapa." + f), true)); return true; }
        if (q instanceof com.codecinis.grimorios.Portador v) { l.add(new Renglon("L2", false, false, t(Condicion.enemigo(q) ? "rinde" : "habla"), true)); if (Condicion.enemigo(q)) { l.clear(); return false; } return true; }
        if (q instanceof com.codecinis.mas.Cadaver) { l.add(new Renglon("L2", false, false, t(s.getItem() instanceof ShearsItem ? "corta" : "tijeras"), true)); return true; }
        if (q instanceof com.codecinis.maestro.Esbirro) { l.add(new Renglon("L2", false, false, t("alimenta"), true)); return true; }
        if (q instanceof com.codecinis.mas.Levantado) { l.add(new Renglon("L2", false, false, t("ordena"), true)); return true; }
        if (q instanceof AbstractVillager v) { com.codecinis.core.aldeas.Rol hace = v instanceof Villager x ? com.codecinis.client.aldeas.VistaAldeas.rol(x) : null; if (v.isBaby()) { if (hace != null && !libro && com.codecinis.client.memoria.VistaMemoria.conversa((Villager) v, s)) { l.add(new Renglon("L2", true, false, t("juega_rol"), true)); return true; } } else { if (v instanceof Villager && libro && com.codecinis.client.canciller.VistaCanciller.sella()) { l.add(new Renglon("L2", false, false, t(com.codecinis.client.canciller.VistaCanciller.porSellar() ? "sella" : "conversa"), true)); return true; } l.add(r("L2", v instanceof Villager x && (x.getVillagerData().getProfession() == VillagerProfession.NONE || x.getVillagerData().getProfession() == VillagerProfession.NITWIT) ? "saluda" : "comercia")); if (v instanceof Villager x && !libro && (com.codecinis.client.memoria.VistaMemoria.conversa(x, s) || com.codecinis.client.canciller.VistaCanciller.conversa(s))) l.add(new Renglon("L2", true, false, hace == null ? t("conversa") : I18n.get(T + "habla_rol", I18n.get("codecinis.vecino.rol.a_" + hace.clave)), true)); } return true; }
        if (q instanceof net.minecraft.world.entity.decoration.ItemFrame f) { l.add(r("L2", f.getItem().isEmpty() ? vacia ? "mira" : "cuelga" : "gira")); return true; }
        if (q instanceof Boat || q instanceof Minecart) { l.add(r("L2", "sube")); return true; }
        if (q instanceof Animal a) {
            if (a instanceof net.minecraft.world.entity.animal.horse.AbstractHorse c && !a.isFood(s) && !c.isBaby()) { l.add(r("L2", "monta")); return true; }
            if (a instanceof TamableAnimal d && d.isOwnedBy(p) && !a.isFood(s)) { l.add(r("L2", d.isInSittingPose() ? "para" : "sienta")); return true; }
            if (a.isFood(s)) { l.add(r("L2", "alimenta")); return true; } if (s.getItem() instanceof ShearsItem && a instanceof net.minecraftforge.common.IForgeShearable) { l.add(r("L2", "esquila")); return true; } if (s.is(Items.BUCKET) && (a instanceof Cow || a instanceof net.minecraft.world.entity.animal.goat.Goat)) { l.add(r("L2", "ordena_leche")); return true; }
            return false;
        }
        if (Condicion.enemigo(q)) { if (Vivas.clase() == null && !libro) l.add(r("R2", "golpea")); return false; }
        if (BookClient.isUsable(Minecraft.getInstance().hitResult)) { l.add(r("L2", "usa")); return true; } return false;
    }

    // ---------------------------------------------------------------- un bloque

    private static boolean bloque(Minecraft m, LocalPlayer p, BlockHitResult h, ItemStack s, List<Renglon> l, boolean libro) {
        BlockPos b = h.getBlockPos(); BlockState q = m.level.getBlockState(b); String u = p.isShiftKeyDown() && !s.isEmpty() ? "" : usa(m, p, b, q, s); boolean si = !u.isEmpty(); if (si) l.add(new Renglon("L2", false, false, t(u), BuiltInRegistries.BLOCK.getKey(q.getBlock()).getNamespace().equals(CodeCinis.ID)));
        if (libro) return si; if (!si) { String w = sobre(q, h, s); if (!w.isEmpty()) l.add(r("L2", w)); }
        if (q.getDestroySpeed(m.level, b) >= 0 && !p.getAbilities().instabuild || p.getAbilities().instabuild) { boolean sirve = !q.requiresCorrectToolForDrops() || s.isCorrectToolForDrops(q); if (!si || !sirve && s.getItem() instanceof DiggerItem) { if (Vivas.clase() == null || !(Vivas.sirve(golpe()))) l.add(r("R2", sirve ? q.is(BlockTags.LOGS) ? "tala" : q.getBlock() instanceof BushBlock ? "corta_planta" : "pica" : "pica_mal")); } }
        return si;
    }
    private static final Fichas.Boton NADA = new Fichas.Boton("", "R2", false, false, "", "viva:GOLPE", false, false);
    private static Fichas.Boton golpe() { Fichas.Clase c = Vivas.clase(); if (c != null) for (Fichas.Boton b : c.cerrado) if (b.nombre().equals("R2") && !b.mantiene()) return b; return NADA; }

    /** Lo que hace el bloque al usarlo, o vacio si no hace nada. */
    private static String usa(Minecraft m, LocalPlayer p, BlockPos b, BlockState q, ItemStack s) {
        Block x = q.getBlock(); String id = BuiltInRegistries.BLOCK.getKey(x).getPath(); boolean mio = BuiltInRegistries.BLOCK.getKey(x).getNamespace().equals(CodeCinis.ID);
        if (mio) switch (id) { case "pedestal_de_resonancia" -> { return "pedestal"; } case "mesa_de_costura" -> { return "cose"; } case "altar_de_arcanos" -> { return "arcano"; } case "cama_de_siembra" -> { return "siembra"; } case "mortero" -> { return "muele"; } case "atril_de_clases" -> { return "clases"; } default -> { } }
        if (x instanceof DoorBlock || x instanceof TrapDoorBlock || x instanceof FenceGateBlock) return x == Blocks.IRON_DOOR || x == Blocks.IRON_TRAPDOOR ? "" : q.getValue(BlockStateProperties.OPEN) ? "cierra" : "abre";
        if (x instanceof ButtonBlock) return "pulsa"; if (x instanceof LeverBlock) return "mueve"; if (x instanceof BedBlock) return m.level.isNight() || m.level.isThundering() ? "duerme" : "cama"; if (x instanceof CraftingTableBlock) return "fabrica"; if (x instanceof AbstractFurnaceBlock) return "funde"; if (x instanceof AnvilBlock) return "repara"; if (x instanceof EnchantmentTableBlock) return "encanta"; if (x instanceof AbstractCauldronBlock) return "prepara"; if (x instanceof BrewingStandBlock) return "destila"; if (x instanceof GrindstoneBlock) return "desencanta"; if (x instanceof CakeBlock) return "come"; if (x instanceof BellBlock) return "toca"; if (x instanceof LecternBlock) return "lee_atril"; if (x instanceof ComposterBlock) return "composta"; if (x instanceof SweetBerryBushBlock && q.getValue(SweetBerryBushBlock.AGE) > 1) return "cosecha"; if (x instanceof CropBlock c && c.isMaxAge(q)) return "cosecha"; if (x instanceof CampfireBlock) return "cocina"; if (x instanceof NoteBlock || x instanceof JukeboxBlock) return "suena"; if (x instanceof FlowerPotBlock) return "planta"; if (x instanceof RepeaterBlock || x instanceof ComparatorBlock || x instanceof DaylightDetectorBlock) return "ajusta";
        if (m.level.getBlockEntity(b) instanceof MenuProvider || m.level.getBlockEntity(b) instanceof Container || q.getMenuProvider(m.level, b) != null) return "abre"; return BookClient.isUsable(m.hitResult) || mio && m.level.getBlockEntity(b) != null ? "usa" : "";
    }
    /** Lo que lo de la mano hace sobre ese bloque. */
    private static String sobre(BlockState q, BlockHitResult h, ItemStack s) {
        Item i = s.getItem(); if (s.isEmpty()) return ""; boolean arriba = h.getDirection() == net.minecraft.core.Direction.UP;
        if (i instanceof HoeItem && q.is(BlockTags.DIRT) && arriba) return "ara"; if (i instanceof AxeItem && q.is(BlockTags.LOGS) && !BuiltInRegistries.BLOCK.getKey(q.getBlock()).getPath().startsWith("stripped")) return "descorteza"; if (i instanceof ShovelItem && q.is(Blocks.GRASS_BLOCK) && arriba) return "sendero"; if (i instanceof BoneMealItem && q.getBlock() instanceof BonemealableBlock) return "abona"; if (i instanceof FlintAndSteelItem) return "enciende"; if (i instanceof BlockItem b) return b.getBlock() instanceof BushBlock ? "planta" : "pone"; return "";
    }
    /** Lo que lo de la mano hace solo. */
    private static String mano(LocalPlayer p, ItemStack s) {
        if (s.isEmpty() || p.getCooldowns().isOnCooldown(s.getItem())) return ""; if (s.getItem() instanceof com.codecinis.mas.ParteItem) return "guarda_parte"; if (s.isEdible()) return p.canEat(s.getItem().getFoodProperties(s, p) != null && s.getItem().getFoodProperties(s, p).canAlwaysEat()) ? "come" : "";
        return switch (s.getUseAnimation()) { case DRINK -> "bebe"; case BLOCK -> "cubre"; case BOW, CROSSBOW -> "apunta"; case SPEAR -> "lanza"; case SPYGLASS -> "mira_lejos"; default -> s.getItem() instanceof EnderpearlItem || s.getItem() instanceof SnowballItem || s.getItem() instanceof EggItem || s.getItem() instanceof ThrowablePotionItem ? "lanza" : s.getItem() instanceof MapItem || s.getItem() instanceof EmptyMapItem ? "mira" : s.getItem() instanceof FishingRodItem ? "pesca" : ""; };
    }

    // ---------------------------------------------------------------- el dibujo

    private static void render(ForgeGui gui, GuiGraphics g, float parcial, int ancho, int alto) {
        Minecraft m = Minecraft.getInstance(); if (ve <= 0 || son.isEmpty() || m.options.hideGui || m.screen != null || m.player == null) return; long de = Linea.empieza();
        float k = Mth.clamp(ve + (queda || ticks - desde < SE_VE ? parcial : -parcial) / SALE, 0, 1); int a = (int) (255 * k); if (a < 12) return; float crece = ClientPrefs.television() ? ClientPrefs.TV_LINE_SCALE : 1; Font f = m.font;
        boolean libro = ClientBook.isActive() && Linea.arriba() < alto; float lugar = ancho / 2F - 91 - 6, abajo = libro ? Linea.arriba() - 3 : lugar < 100 ? alto - 54 : alto - 4 - (BrasaBar.shown() > 0 ? Bars.HEIGHT * (ClientPrefs.barBig() ? 1.5F : 1) + 3 : 0); float cabe = Math.max(lugar, ancho * .30F) / crece;
        // Si algo no cabe al lado de los objetos, sube sobre los corazones, donde hay mas ancho. Mejor arriba que cortado.
        boolean sube = !libro && lugar >= 100 && son.stream().limit(CABEN).anyMatch(r -> f.width((r.mantiene ? t("manten") + " " : "") + r.dice) * .72F + Botones.ancho(f, r.boton) + (r.agachado ? Botones.ancho(f, "agachado") + 8 : 0) + 8 > lugar / crece); if (sube) { abajo = alto - 54; cabe = ancho * .46F / crece; } if ((sube || lugar < 100) && BookLine.busy()) abajo -= 24 * crece;
        int n = Math.min(CABEN, son.size()); while (n > 0 && abajo - n * (Botones.ALTO + 3) * crece < alto * .12F) n--; if (n == 0) return; /* nunca arriba, donde van los avisos */ g.pose().pushPose(); g.pose().translate(ancho - 3 + (1 - k) * 6, abajo, 0); g.pose().scale(crece, crece, 1);
        for (int i = 0; i < n; i++) {
            Renglon r = son.get(i); int y = (i - n) * (Botones.ALTO + 3), b = Botones.ancho(f, r.boton) + (r.agachado ? Botones.ancho(f, "agachado") + 8 : 0); String mas = r.mantiene ? t("manten") + " " : ""; int w = f.width(mas + r.dice); float achica = Math.min(1, Math.max(.72F, (cabe - b - 8) / w)); String d = mas + r.dice; if (w * achica > cabe - b - 8) d = f.plainSubstrByWidth(d, (int) ((cabe - b - 8) / achica) - 4) + "…"; int largo = (int) Math.ceil(f.width(d) * achica);
            int x0 = -largo - b - 7; g.fill(x0, y - 1, 1, y + Botones.ALTO + 1, a * 0x88 / 255 << 24 | 0x100E14); if (r.propio) g.fill(0, y - 1, 1, y + Botones.ALTO + 1, a << 24 | 0xFF9A2E);
            RenderSystemColor.pon(k); int x = x0 + 2; if (r.agachado) { x += Botones.dibuja(g, f, "agachado", x, y, true); g.drawString(f, "+", x + 2, y + 2, a << 24 | 0xFFF4DC, true); x += 8; } x += Botones.dibuja(g, f, r.boton, x, y, true) + 3; g.flush(); RenderSystemColor.pon(1);
            g.pose().pushPose(); g.pose().translate(x, y + 2, 0); g.pose().scale(achica, 1, 1); g.drawString(f, d, 0, 0, a << 24 | (r.propio ? 0xFFE2B0 : 0xF0EADC), true); g.pose().popPose();
        }
        g.pose().popPose(); Linea.suma(de);
    }
    private static final class RenderSystemColor { static void pon(float k) { com.mojang.blaze3d.systems.RenderSystem.enableBlend(); com.mojang.blaze3d.systems.RenderSystem.setShaderColor(1, 1, 1, k); } }

    /** Para probar: lo que dice ahora. */ public static String dice() { StringBuilder b = new StringBuilder(); for (Renglon r : son) b.append(r.agachado ? "agachado+" : "").append(r.mantiene ? "manten+" : "").append(r.boton).append(": ").append(r.dice).append(" | "); return b + (queda ? "queda" : "se va") + " " + ve; }

    @Mod.EventBusSubscriber(modid = CodeCinis.ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    static final class ConectaMira { private ConectaMira() { } @SubscribeEvent static void alPonerBotones(RegisterGuiOverlaysEvent e) { e.registerAbove(VanillaGuiOverlay.HOTBAR.id(), "botones_de_lo_que_miras", Mira::render); } }
}
