package com.codecinis.aldeas;

import com.codecinis.core.aldeas.*;
import com.codecinis.memoria.Memoria;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.*;
import net.minecraftforge.event.entity.player.*;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.*;

/**
 * Lo que se hace junto a alguien: subir agua, sembrar, pescar, una ronda, una musica, jugar a esconderse, sentarse al lado. Una por
 * jugador a la vez. Se deja cuando se quiera; irse sin decir nada cuenta como un desaire chico.
 */
final class Faenas {
    static final class Faena { final UUID j, con; final String que; final Pueblo p; int etapa, n, de = 1; long hasta, desde; BlockPos a; final Map<UUID, BlockPos> chicos = new LinkedHashMap<>(); final Set<UUID> hallados = new HashSet<>(); int fallos; List<BlockPos> ruta = List.of(); Faena(UUID j, UUID con, String que, Pueblo p) { this.j = j; this.con = con; this.que = que; this.p = p; } }
    private static final Map<UUID, Faena> SON = new LinkedHashMap<>();
    private Faenas() { }
    static void olvida() { SON.clear(); } static Faena de(ServerPlayer j) { return SON.get(j.getUUID()); }
    static Faena de(Villager v) { if (SON.isEmpty()) return null; UUID u = v.getUUID(); for (Faena f : SON.values()) if (f.con.equals(u) || f.chicos.containsKey(u)) return f; return null; }
    private static void avisa(ServerPlayer j, String c, Object... con) { j.displayClientMessage(Component.translatable("codecinis.aldea.faena." + c, con), true); }
    private static boolean cerca(LivingEntity a, BlockPos b, double r) { return a.distanceToSqr(Vec3.atBottomCenterOf(b)) < r * r; }
    private static Villager vive(ServerLevel l, UUID u) { return l.getEntity(u) instanceof Villager v && v.isAlive() ? v : null; }
    private static void lleva(ServerLevel l, Villager v, BlockPos b, Vec3 mira, double prisa, Item mano) { Vida.manda(v, Vida.ir(b, mira, prisa, mano, l.getGameTime() + 400, "faena")); }

    static void empieza(ServerPlayer j, Pueblo p, Alguien a, Villager v, String que) {
        ServerLevel l = j.serverLevel(); int hoy = Memoria.dia(j.server); if (SON.containsKey(j.getUUID())) { Tratos.dice(j, v, "faena.otra"); return; } if (de(v) != null) { Tratos.dice(j, v, "faena.ocupada"); return; } Faena f = new Faena(j.getUUID(), a.id, que, p); f.desde = l.getGameTime(); f.hasta = f.desde + 2400; Sitios s = p.sitios;
        switch (que) {
            case "agua" -> { f.a = Vida.pozo(l, p); f.de = 2; lleva(l, v, f.a, null, .58, Items.BUCKET); }
            case "siembra" -> { f.a = s.cerca(l, p, "huerto", v.blockPosition(), 0); f.de = 6; if (j.getPersistentData().getInt("cc_semilla") != hoy + 1) { j.getPersistentData().putInt("cc_semilla", hoy + 1); Tratos.da(j, new ItemStack(p.t() == Tipo.HONGAL || p.t().hondo() ? Items.BROWN_MUSHROOM : p.t() == Tipo.CERRO || p.t() == Tipo.NIEVE || p.t() == Tipo.CALETA ? Items.POTATO : Items.WHEAT_SEEDS, 6)); } lleva(l, v, f.a, null, .56, Tareas.lleva(p.t(), Rol.SIEMBRA)); }
            case "pesca" -> { f.a = s.cerca(l, p, "agua", v.blockPosition(), 0); f.de = 3; f.hasta = f.desde + 3600; j.addEffect(new MobEffectInstance(MobEffects.LUCK, 3600, 0, false, false)); lleva(l, v, f.a, null, .56, Items.FISHING_ROD); }
            case "musica" -> { f.a = s.uno(l, p, "plaza", hoy); f.hasta = f.desde + 1200; f.de = 25; lleva(l, v, f.a, null, .56, Items.GOAT_HORN); }
            case "ronda" -> { List<BlockPos> r = new ArrayList<>(s.de(l, p, "guardia")); Collections.rotate(r, a.suyo(14, 12) + hoy); f.ruta = r.subList(0, Math.min(4, r.size())); f.de = f.ruta.size(); f.hasta = f.desde + 4200; f.a = f.ruta.get(0); lleva(l, v, f.a, null, .56, Items.TORCH); }
            case "compania" -> { f.a = v.blockPosition(); f.de = 20; Vida.Plan q = Vida.ir(f.a, j.getEyePosition(), .4, Items.AIR, f.desde + 900, "faena"); q.sienta = true; Vida.manda(v, q); }
            case "juega" -> { List<Villager> son = new ArrayList<>(p.estan.stream().filter(x -> x.isBaby() && x.isAlive() && !x.isSleeping() && x.distanceToSqr(j) < 1600 && (x == v || de(x) == null)).sorted(Comparator.comparingDouble(x -> x.distanceToSqr(j))).limit(4).toList()); if (!son.contains(v)) son.add(0, v); f.de = son.size(); f.hasta = f.desde + 2000; f.a = j.blockPosition(); j.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 130, 0, false, false)); for (Villager x : son) { BlockPos b = esconde(l, p, j, x, f.chicos.values()); f.chicos.put(x.getUUID(), b); Vida.Plan q = Vida.ir(b, null, .95, Items.AIR, f.hasta, "faena"); Vida.manda(x, q); } }
            default -> { return; }
        }
        SON.put(j.getUUID(), f); Tratos.dice(j, v, "va." + que); Tratos.suena(v, SoundEvents.VILLAGER_YES);
    }
    /** Un rincon cerca que desde donde cuenta no se ve. */
    private static BlockPos esconde(ServerLevel l, Pueblo p, ServerPlayer j, Villager v, Collection<BlockPos> ya) { BlockPos m = v.blockPosition(); Vec3 ojos = j.getEyePosition(); for (int i = 0; i < 48; i++) { double x = l.random.nextFloat() * 6.283, d = 7 + l.random.nextFloat() * 14; BlockPos b = Sitios.pisa(l, BlockPos.containing(j.getX() + Math.cos(x) * d, j.getY(), j.getZ() + Math.sin(x) * d)); if (b == null || ya.stream().anyMatch(y -> y.closerThan(b, 4))) continue; if (l.clip(new ClipContext(ojos, Vec3.atBottomCenterOf(b).add(0, .5, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, null)).getType() != HitResult.Type.BLOCK) continue; m = b; var c = i < 30 ? v.getNavigation().createPath(b, 1) : null; if (c != null && c.canReach()) return b; } return m; }

    /** Quien esta en una faena no sigue su dia: lo lleva ella. */
    static boolean manda(ServerLevel l, Pueblo p, Villager v, Alguien a, Vida.Plan q) { return de(v) != null; }

    /** A donde se lleva el agua: lo que la necesita y queda mas cerca, distinto en cada viaje. */
    private static BlockPos destino(ServerLevel l, Pueblo p, BlockPos pozo, int cual) { List<BlockPos> r = new ArrayList<>(); for (String u : new String[] {"huerto", "comida", "taberna", "plaza", "curar"}) for (BlockPos b : p.sitios.de(l, p, u)) if (b.distSqr(pozo) > 64 && r.stream().noneMatch(x -> x.closerThan(b, 8))) r.add(b); for (BlockPos b : p.sitios.hay.getOrDefault(Sitios.CULTIVO, List.of())) if (b.distSqr(pozo) > 64 && b.distSqr(pozo) < 1600 && r.stream().noneMatch(x -> x.closerThan(b, 14))) { BlockPos q = Sitios.lado(l, b); if (q != null) r.add(q); } if (r.isEmpty()) return p.campana; r.sort(Comparator.comparingDouble(b -> b.distSqr(pozo))); return r.get(Math.min(cual, r.size() - 1)); }
    static void corta(ServerPlayer j, String por) { Faena f = SON.remove(j.getUUID()); if (f == null) return; suelta(j.serverLevel(), f); if (por.equals("lejos")) { f.p.c.rechazo(f.con, f.j, 1, Memoria.dia(j.server)); avisa(j, "lejos"); } else if (por.equals("tarde")) avisa(j, "tarde"); }
    private static void suelta(ServerLevel l, Faena f) { Villager v = vive(l, f.con); if (v != null) Vida.suelta(v); for (UUID u : f.chicos.keySet()) if (vive(l, u) != null) Vida.suelta(vive(l, u)); }
    private static void termina(ServerPlayer j, Faena f, Cosa c, int cuanto, int gesto) {
        ServerLevel l = j.serverLevel(); int hoy = Memoria.dia(j.server); SON.remove(j.getUUID()); suelta(l, f); f.p.aporta(j, c, cuanto); com.codecinis.magic.Pago.acto(j, com.codecinis.magic.Pago.AYUDA); f.p.c.gesto(f.con, f.j, gesto, "ayuda", hoy); Villager v = vive(l, f.con); if (v != null) { Tratos.dice(j, v, "hecho." + f.que); Tratos.suena(v, SoundEvents.VILLAGER_CELEBRATE); l.sendParticles(ParticleTypes.HAPPY_VILLAGER, v.getX(), v.getY() + 1.6, v.getZ(), 8, .4, .4, .4, .02); } f.p.avisa(l, List.of(new Comunidad.Cambio(f.con, "ayuda"))); com.codecinis.logros.Logros.hecho(j, "aldea_" + f.que); com.codecinis.senales.Senales.emite(l, com.codecinis.senales.Senal.Que.ALEGRIA, com.codecinis.senales.Senal.Medio.GENTE, j.blockPosition(), .4F, "faena", v);
    }

    static void pasa(MinecraftServer s, int t) {
        if (t % 20 == 13) { int hoy = Memoria.dia(s); for (ServerPlayer j : s.getPlayerList().getPlayers()) Tratos.espera(j, hoy); for (Pueblo p : Vida.vivas()) { ServerLevel l = p.mundo(s); if (l != null) Obras.pasa(l, p); } } if (t % 10 != 4 || SON.isEmpty()) return;
        for (Faena f : List.copyOf(SON.values())) { ServerPlayer j = s.getPlayerList().getPlayer(f.j); if (j == null || !j.isAlive()) { SON.remove(f.j); continue; } ServerLevel l = f.p.mundo(s); Villager v = l == null ? null : vive(l, f.con); if (l != j.serverLevel() || v == null || v.distanceToSqr(j) > 48 * 48) { corta(j, "lejos"); continue; } if (l.getGameTime() > f.hasta) { if (f.que.equals("juega")) { SON.remove(f.j); suelta(l, f); f.p.aporta(j, Cosa.ANIMO, 1); Tratos.dice(j, v, "juega.ganan"); } else corta(j, "tarde"); continue; } corre(l, j, v, f, t); }
    }
    private static void corre(ServerLevel l, ServerPlayer j, Villager v, Faena f, int t) {
        Pueblo p = f.p; Alguien a = p.de(v); if (a == null) { corta(j, "tarde"); return; } Vida.Plan q = Vida.plan(f.con); boolean aqui = q != null && q.llego, junto = v.distanceToSqr(j) < 90; if (q == null && !f.que.equals("juega") && ++f.fallos % 2 == 0) otro(l, p, v, a, f);
        switch (f.que) {
            case "agua" -> { if (q == null) { lleva(l, v, f.a, null, .58, f.etapa == 0 ? Items.BUCKET : Items.WATER_BUCKET); return; } if (!aqui || !junto) { if (t % 60 == 4) avisa(j, f.etapa == 0 ? "agua.0" : "agua.1", f.n, f.de); return; } if (f.etapa == 0) { l.playSound(null, f.a, SoundEvents.BUCKET_FILL, SoundSource.NEUTRAL, 1, 1); l.sendParticles(ParticleTypes.SPLASH, v.getX(), v.getY() + .8, v.getZ(), 14, .4, .2, .4, .1); f.etapa = 1; f.a = destino(l, p, f.a, f.n); lleva(l, v, f.a, null, .5, Items.WATER_BUCKET); } else { riega(l, p, f.a); if (++f.n >= f.de) { termina(j, f, Cosa.AGUA, 6, 3); return; } f.etapa = 0; f.a = Vida.pozo(l, p); lleva(l, v, f.a, null, .58, Items.BUCKET); } }
            case "siembra", "pesca" -> { if (q == null) lleva(l, v, f.a, null, .56, f.que.equals("pesca") ? Items.FISHING_ROD : Tareas.lleva(p.t(), Rol.SIEMBRA)); else if (aqui && t % 40 == 4) { v.swing(net.minecraft.world.InteractionHand.MAIN_HAND); l.playSound(null, v.blockPosition(), f.que.equals("pesca") ? SoundEvents.FISHING_BOBBER_SPLASH : SoundEvents.CROP_BREAK, SoundSource.NEUTRAL, .3F, 1); } if (t % 60 == 4) avisa(j, f.que, f.n, f.de); if (f.n >= f.de) { if (f.que.equals("siembra")) Tratos.da(j, new ItemStack(Tareas.come(p.t(), a.suyo(10, 30)), 1)); termina(j, f, Cosa.COMIDA, 6, 3); } }
            case "musica" -> { if (q == null) { lleva(l, v, f.a, null, .56, Items.GOAT_HORN); return; } if (!aqui) return; if (t % 20 == 4) Vida.toca(l, p, v, a); if (f.n == 0 || f.n % 8 == 0) for (Villager x : p.estan) { Alguien b = p.de(x); if (x != v && b != null && b.rol != Rol.GUARDIA && !x.isSleeping() && de(x) == null && x.distanceToSqr(v) < 1600 && (Vida.plan(x.getUUID()) == null || !Vida.plan(x.getUUID()).urgente) && l.random.nextInt(3) > 0) { double w = l.random.nextFloat() * 6.283, d = 2.5 + l.random.nextFloat() * 3; BlockPos z = Sitios.pisa(l, BlockPos.containing(v.getX() + Math.cos(w) * d, v.getY(), v.getZ() + Math.sin(w) * d)); if (z != null) Vida.manda(x, Vida.ir(z, v.getEyePosition(), .6, Items.AIR, l.getGameTime() + 420, "musica")); } } for (Villager x : p.estan) if (x != v && x.distanceToSqr(v) < 60 && x.onGround() && l.random.nextInt(4) == 0 && !x.isSleeping()) x.getJumpControl().jump(); if (t % 20 == 4 && junto) f.n++; if (t % 100 == 4) avisa(j, "musica", f.n, f.de); if (f.n >= f.de) { for (Villager x : p.estan) if (p.de(x) != null && x.distanceToSqr(v) < 200) p.de(x).siente(8); termina(j, f, Cosa.ANIMO, 6, 3); } }
            case "ronda" -> { if (q == null) { lleva(l, v, f.a, null, .56, Items.TORCH); return; } if (t % 60 == 4) avisa(j, "ronda", f.n, f.de); if (t % 20 == 4) for (Mob m : l.getEntitiesOfClass(Mob.class, v.getBoundingBox().inflate(18, 6, 18), x -> x instanceof Enemy && x.isAlive() && v.hasLineOfSight(x))) m.addEffect(new MobEffectInstance(MobEffects.GLOWING, 80, 0, false, false)); if (!aqui || !junto) return; BlockPos b = v.blockPosition(); if (l.getBrightness(LightLayer.BLOCK, b) < 4 && l.getBlockState(b).isAir() && Blocks.TORCH.defaultBlockState().canSurvive(l, b)) { boolean suya = j.getInventory().countItem(Items.TORCH) > 0; if (suya || !f.hallados.contains(f.con)) { if (suya && !j.getAbilities().instabuild) j.getInventory().clearOrCountMatchingItems(x -> x.is(Items.TORCH), 1, j.inventoryMenu.getCraftSlots()); else f.hallados.add(f.con); l.setBlock(b, Blocks.TORCH.defaultBlockState(), 3); l.playSound(null, b, SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, 1, 1); } } if (++f.n >= f.de) { termina(j, f, Cosa.SEGURIDAD, 7, 3); return; } f.a = f.ruta.get(f.n); lleva(l, v, f.a, null, .56, Items.TORCH); }
            case "compania" -> { if (v.distanceToSqr(j) < 25) { if (t % 20 == 4) f.n++; if (t % 100 == 4) avisa(j, "compania"); } if (q != null) q.mira = f.n % 6 < 3 ? j.getEyePosition() : j.getEyePosition().add(0, -1.4, 0); if (f.n >= f.de) { a.siente(18); a.pena = Math.max(0, a.pena - 12); termina(j, f, Cosa.ANIMO, 2, 3); } }
            case "juega" -> juega(l, j, v, f, t);
            default -> corta(j, "tarde");
        }
    }
    /** Dos veces no pudo llegar: prueba con otro lugar, y si no hay, lo hace donde esta. */
    private static void otro(ServerLevel l, Pueblo p, Villager v, Alguien a, Faena f) { int k = f.fallos / 2; switch (f.que) { case "ronda" -> { if (f.n + 1 < f.de) { f.ruta = new ArrayList<>(f.ruta); f.ruta.remove(f.n); f.de = f.ruta.size(); f.a = f.ruta.get(f.n); } else f.a = v.blockPosition(); } case "agua" -> f.a = k > 3 ? v.blockPosition() : f.etapa == 0 ? p.sitios.cerca(l, p, "agua", v.blockPosition(), k) : destino(l, p, Vida.pozo(l, p), f.n + k); default -> f.a = v.blockPosition(); } }
    private static void juega(ServerLevel l, ServerPlayer j, Villager v, Faena f, int t) {
        long va = l.getGameTime() - f.desde; if (f.etapa == 0) { if (va < 130) { if (va % 20 < 10) avisa(j, "juega.cuenta", Math.max(1, 6 - va / 20)); return; } f.etapa = 1; j.playNotifySound(SoundEvents.VILLAGER_YES, SoundSource.PLAYERS, .8F, 1.5F); avisa(j, "juega.ya", f.de); }
        for (UUID u : f.chicos.keySet()) { if (f.hallados.contains(u)) continue; Villager x = vive(l, u); if (x == null) { f.hallados.add(u); continue; } Vida.Plan q = Vida.plan(u); if (q == null) { q = Vida.ir(x.blockPosition(), null, .5, Items.AIR, f.hasta, "faena"); Vida.manda(x, q); } if (va > 260 && !q.llego) { q.a = x.blockPosition(); } if (x.distanceToSqr(j) < 10.5 && (x.hasLineOfSight(j) || x.distanceToSqr(j) < 3.5)) { f.hallados.add(u); Vida.manda(x, Vida.ir(x.blockPosition(), j.getEyePosition(), .6, Items.AIR, f.hasta, "hallado")); x.getJumpControl().jump(); Tratos.suena(x, SoundEvents.VILLAGER_CELEBRATE); l.sendParticles(ParticleTypes.HAPPY_VILLAGER, x.getX(), x.getY() + 1, x.getZ(), 10, .3, .3, .3, .05); f.p.c.gesto(u, f.j, 2, "juego", Memoria.dia(j.server)); if (f.p.c.de(u) != null) f.p.c.de(u).siente(12); avisa(j, "juega.hallado", f.hallados.size(), f.de); } else if ((va + u.hashCode() % 80) % 160 < 10) x.playSound(SoundEvents.VILLAGER_AMBIENT, .9F, x.getVoicePitch() * 1.15F); } if (f.hallados.size() >= f.chicos.size()) termina(j, f, Cosa.ANIMO, 4, 2);
    }
    /** El agua que se subio queda donde hace falta: la tierra se moja, los calderos se llenan y algo crece. */
    static void riega(ServerLevel l, Pueblo p, BlockPos a) {
        l.playSound(null, a, SoundEvents.BUCKET_EMPTY, SoundSource.NEUTRAL, 1, 1); l.sendParticles(ParticleTypes.SPLASH, a.getX() + .5, a.getY() + .4, a.getZ() + .5, 30, 1.6, .2, 1.6, .1); int crece = 0; for (BlockPos b : BlockPos.betweenClosed(a.offset(-5, -2, -5), a.offset(5, 2, 5))) { if (!com.codecinis.mas.Cargado.esta(l, b)) continue; BlockState s = l.getBlockState(b); if (s.getBlock() instanceof FarmBlock) l.setBlock(b, s.setValue(FarmBlock.MOISTURE, 7), 2); else if (s.is(Blocks.CAULDRON) || s.is(Blocks.WATER_CAULDRON)) l.setBlock(b, Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, 3), 3); else if (s.getBlock() instanceof CropBlock c && !c.isMaxAge(s) && crece < 6 && l.random.nextInt(3) == 0) { l.setBlock(b, c.getStateForAge(c.getAge(s) + 1), 2); crece++; } }
    }

    // ------------------------------------------------------------------ lo que el jugador hace mientras tanto

    private static void suma(net.minecraft.world.entity.Entity x, String que, BlockPos b) { if (!(x instanceof ServerPlayer j) || SON.isEmpty()) return; Faena f = de(j); if (f == null || !f.que.equals(que) || Aldeas.lejos(b, f.p.campana) > Aldeas.ALCANZA * Aldeas.ALCANZA) return; f.n++; avisa(j, que, Math.min(f.n, f.de), f.de); }
    @SubscribeEvent(priority = EventPriority.LOWEST) public static void alRomper(BlockEvent.BreakEvent e) { if (!e.isCanceled() && (e.getState().getBlock() instanceof CropBlock c && c.isMaxAge(e.getState()) || e.getState().is(Blocks.MELON) || e.getState().is(Blocks.PUMPKIN))) suma(e.getPlayer(), "siembra", e.getPos()); }
    @SubscribeEvent(priority = EventPriority.LOWEST) public static void alPoner(BlockEvent.EntityPlaceEvent e) { if (!e.isCanceled() && (e.getPlacedBlock().getBlock() instanceof CropBlock || e.getPlacedBlock().getBlock() instanceof MushroomBlock)) suma(e.getEntity(), "siembra", e.getPos()); }
    @SubscribeEvent(priority = EventPriority.LOWEST) public static void alAbonar(BonemealEvent e) { if (!e.isCanceled() && e.getBlock().getBlock() instanceof CropBlock) suma(e.getEntity(), "siembra", e.getPos()); }
    @SubscribeEvent public static void alPescar(ItemFishedEvent e) { suma(e.getEntity(), "pesca", e.getEntity().blockPosition()); }
    @SubscribeEvent public static void alSalir(PlayerEvent.PlayerLoggedOutEvent e) { if (e.getEntity() instanceof ServerPlayer j) corta(j, "sale"); }
}
