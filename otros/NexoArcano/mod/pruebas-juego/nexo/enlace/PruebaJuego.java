package nexo.enlace;

import java.io.*;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.*;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import nexo.red.*;

/** La prueba del mod chico dentro del juego. No va en el JAR: solo se compila con «-Pjuego=carpeta», y crea su propio mundo en esa carpeta. La tablet es de mentira y vive en el mismo programa, en otra puerta: no toca a la de verdad. */
@Mod.EventBusSubscriber(modid = "nexoarcano_enlace", value = Dist.CLIENT)
public final class PruebaJuego {
    private static final Path DONDE = Paths.get(System.getProperty("nexo.prueba", ".")); private static final List<String> dice = new ArrayList<>(); private static int bien, mal, paso, ciclos, desde; private static boolean creado; private static final long NACE = System.nanoTime();
    private static final Map<String, String> tiene = new ConcurrentHashMap<>(); private static volatile Mensaje respuesta; private static EnlaceTablet tablet; private static Mensajero mod;
    private static void anota(String t) { dice.add(t); System.out.println("PRUEBA " + t); try { Files.write(DONDE.resolve("resultado.txt"), dice, StandardCharsets.UTF_8); } catch (IOException e) { e.printStackTrace(); } }
    private static void ver(String q, boolean si) { if (si) bien++; else mal++; anota((si ? "  bien  " : "  MAL   ") + q); }
    private static Object de(String campo) throws ReflectiveOperationException { Field f = NexoEnlace.Cliente.class.getDeclaredField(campo); f.setAccessible(true); return f.get(null); }
    /** Con «-Dnexo.verdad=si» la tablet es la de verdad: el juego solo prepara el lugar y hace lo que diga «orden.txt». */ private static final boolean VERDAD = Boolean.getBoolean("nexo.verdad"); private static long mundoDesde;
    /** El pedido más corto que vale, todo de hierro. */ private static final byte[] HIERRO = {0, 0, 0, 0, 0x10, 0, 0x10, 0, 0x10, 0};
    private static void pide(int n, byte[] d) { respuesta = null; tablet.enviar(Mensaje.pedido(n, "forjar", d)); }
    private static boolean dijo(int n, String r) { Mensaje m = respuesta; return m != null && m.id() == n && (r.isEmpty() ? m.si() : !m.si() && r.equals(m.razon())); } private static String loDicho() { Mensaje m = respuesta; return m == null ? "nada" : m.si() ? "aceptado" : m.razon(); }
    private static void fogon() { for (String s : new String[] {"setblock ~ ~ ~3 codecinis:pedestal_de_resonancia", "setblock ~2 ~ ~3 minecraft:blast_furnace", "setblock ~-2 ~ ~3 minecraft:anvil", "setblock ~3 ~ ~1 minecraft:water_cauldron[level=3]"}) orden(s); }
    private static long piezas() { return Minecraft.getInstance().player.getInventory().items.stream().filter(s -> s.getTag() != null && s.getTag().toString().contains("pieza")).count(); }
    /** El libro y la Brasa, con lo mismo que usa Code Cinis en sus pruebas y en el servidor del propio juego. */
    private static void pon(String que, int v) {
        MinecraftServer s = Minecraft.getInstance().getSingleplayerServer(); s.execute(() -> { try { ServerPlayer p = s.getPlayerList().getPlayers().get(0); if (que.equals("clase")) Class.forName("com.codecinis.soberano.ClaseDePrueba").getMethod("cambia", ServerPlayer.class, int.class).invoke(null, p, v);
            else { Object d = p.getCapability((net.minecraftforge.common.capabilities.Capability<?>) Class.forName("com.codecinis.core.PlayerDataEvents").getField("DATA").get(null)).orElse(null); d.getClass().getMethod("setEmber", int.class, long.class).invoke(d, v, p.level().getGameTime()); Class.forName("com.codecinis.book.BookSync").getMethod("send", ServerPlayer.class).invoke(null, p); } } catch (ReflectiveOperationException | RuntimeException x) { anota("  no pude poner " + que + ": " + x + " " + x.getCause()); } });
    }
    private static void orden(String c) { Minecraft.getInstance().player.connection.sendCommand(c); }
    /** Espera hasta quince segundos a que algo se cumpla, y pasa al siguiente punto. */
    private static boolean espera(String q, boolean si) { if (si || ciclos - desde > 300) { ver(q + (si ? "" : ": llegó " + new TreeMap<>(tiene)), si); paso++; desde = ciclos; return true; } return false; }

    @SubscribeEvent public static void ciclo(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return; Minecraft m = Minecraft.getInstance(); if (m.getOverlay() != null) return; ciclos++;
        try { if (System.nanoTime() - NACE > (VERDAD ? 280 : 200) * 1_000_000_000L) { ver("termina a tiempo", false); fin(m); return; } sigue(m); } catch (Exception | LinkageError x) { ver("sin errores: " + x, false); x.printStackTrace(); fin(m); }
    }
    /** Con la tablet de verdad: cuenta cómo va cada segundo y hace lo que le pidan desde fuera. */
    private static void deVerdad(Minecraft m) throws Exception {
        if (m.level == null || m.player == null) { if (!creado && m.screen != null && ciclos > 20) { creado = true; mundo(m); } return; }
        if (mundoDesde == 0) { mundoDesde = System.nanoTime(); mod = (Mensajero) de("mensajero"); if (mod == null) { ver("el mod encuentra la clase de Code Cinis", false); fin(m); return; } mod.enlace().agregarDireccion("127.0.0.1"); for (String s : new String[] {"gamerule sendCommandFeedback false", "tp @s 0 -60 0", "gamemode survival", "time set 1000", "give @s minecraft:iron_ingot 16"}) orden(s); desde = ciclos; return; }
        if (ciclos - desde == 20) { fogon(); pon("brasa", 60); } if (System.nanoTime() - mundoDesde > 230_000_000_000L) { fin(m); return; }
        Path o = DONDE.resolve("orden.txt"); if (ciclos % 5 == 0 && Files.exists(o)) { List<String> l = Files.readAllLines(o, StandardCharsets.UTF_8); Files.delete(o); for (String s : l) { anota("  " + (System.nanoTime() - mundoDesde) / 1_000_000_000L + " s: " + s); if (s.equals("fin")) { fin(m); return; } else if (s.startsWith("foto")) net.minecraft.client.Screenshot.grab(DONDE.toFile(), s.equals("foto") ? "verdad.png" : s.substring(5) + ".png", m.getMainRenderTarget(), t -> { }); else if (s.startsWith("clase ") || s.startsWith("brasa ")) pon(s.substring(0, 5), Integer.parseInt(s.substring(6))); else if (!s.isEmpty()) orden(s); } }
        if (ciclos % 20 == 0) { Path n = DONDE.resolve("estado.nuevo"); Files.write(n, Arrays.asList("codigo=" + de("codigo"), "conectada=" + mod.enlace().conectado(), "datos=" + new TreeMap<>(((Lector) campo(mod, "lector")).datos()), "piezas=" + piezas()), StandardCharsets.UTF_8); Files.move(n, DONDE.resolve("estado.txt"), StandardCopyOption.REPLACE_EXISTING); }
    }
    private static Object campo(Object de, String n) throws ReflectiveOperationException { Field f = de.getClass().getDeclaredField(n); f.setAccessible(true); return f.get(de); }
    private static void sigue(Minecraft m) throws Exception {
        if (VERDAD) { deVerdad(m); return; }
        if (m.level == null || m.player == null) { if (paso == 19) espera("al salir del mundo, la tablet queda suelta", !tablet.conectado()); else if (paso == 20) fin(m); else if (!creado && m.screen != null && ciclos > 20) { creado = true; mundo(m); } return; }
        switch (paso) {
            case 0: { mod = (Mensajero) de("mensajero"); ver("el mod encuentra la clase de Code Cinis", mod != null); if (mod == null) { fin(m); return; } mod.enlace().agregarDireccion("127.0.0.1"); ClavesArchivo c = new ClavesArchivo(DONDE.resolve("tablet.properties").toFile());
                tablet = new EnlaceTablet(c.id(), "Tablet de prueba", c, new EnlaceTablet.Oyente() { public void conectado(String d) { } public void cortado(String x) { } public void aviso(String x) { } public void llego(Mensaje x) { if (x.tipo == Tipos.ESTADO) for (String l : x.letras().split("\n")) { int i = l.indexOf('='); if (i > 0) tiene.put(l.substring(0, i), l.substring(i + 1)); } else if (x.tipo == Tipos.RESPUESTA_JUEGO) respuesta = x; }
                    public String pedirCodigo() throws IOException { try { for (int i = 0; i < 300; i++) { Object n = de("codigo"); if (n != null) return n.toString(); Thread.sleep(50); } } catch (ReflectiveOperationException | InterruptedException x) { throw new IOException(x); } throw new IOException("sin código"); } }, Integer.getInteger("nexo.udp") - 1, Integer.getInteger("nexo.udp")); tablet.vincular(true); tablet.iniciar(); paso++; desde = ciclos; break; }
            case 1: espera("se vinculan con el código de seis números", tablet.conectado() && mod.enlace().conectado()); break;
            case 2: if (espera("llegan la hora, el clima y el lugar", tiene.containsKey("hora") && "0".equals(tiene.get("clima")) && "0".equals(tiene.get("lugar")) && "si".equals(tiene.get("tiempo")))) { anota("        llegó: " + new TreeMap<>(tiene)); orden("time set 13000"); } break;
            case 3: if (espera("cambia la hora: " + tiene.get("hora"), cerca(13000))) orden("weather thunder"); break;
            case 4: if (espera("cambia el clima a tormenta", "2".equals(tiene.get("clima")))) orden("gamerule doDaylightCycle false"); break;
            case 5: if (espera("el tiempo se detiene", "no".equals(tiene.get("tiempo")))) orden("execute in minecraft:the_nether run tp @s 0 200 0"); break;
            case 6: if (espera("cambia de lugar", "1".equals(tiene.get("lugar")))) orden("execute in minecraft:overworld run tp @s 0 -60 0"); break;
            case 7: if (espera("y vuelve", "0".equals(tiene.get("lugar")))) pide(7, HIERRO); break;
            case 8: if (espera("lejos del Fogón, el juego contesta «lugar»: " + loDicho(), dijo(7, "lugar"))) pon("clase", 42); break;
            case 9: if (espera("llega el libro: " + tiene.get("libro"), "soberano_de_la_sima".equals(tiene.get("libro")))) pon("brasa", 50); break;
            case 10: if (espera("llega la Brasa: " + tiene.get("brasa"), List.of("0.45", "0.50", "0.55").contains(String.valueOf(tiene.get("brasa"))))) { orden("gamemode survival"); fogon(); } break;
            case 11: if (ciclos - desde == 30) pide(8, HIERRO); if (ciclos - desde > 30 && espera("con el Fogón y sin lingotes contesta «materiales»: " + loDicho(), dijo(8, "materiales"))) orden("give @s minecraft:iron_ingot 16"); break;
            case 12: if (espera("llegan los metales: " + tiene.get("metales"), "0:16".equals(tiene.get("metales")))) pide(9, HIERRO); break;
            case 13: espera("con lingotes contesta «aceptado»: " + loDicho(), dijo(9, "")); break;
            case 14: espera("cobra cinco lingotes y entrega una pieza: quedan " + tiene.get("metales") + ", piezas " + piezas(), "0:11".equals(tiene.get("metales")) && piezas() == 1); if (paso == 15) pide(10, new byte[] {0, 0, 0, 0, 0x10, 0, 0x10, 0, 0x10}); break;
            case 15: espera("un pedido dañado contesta «mala» y no hace nada: " + loDicho(), dijo(10, "mala") && piezas() == 1); break;
            case 16: paso++; desde = ciclos; break;
            case 17: { long t = System.nanoTime(); for (int i = 0; i < 2000; i++) mod.pulso(t); double us = (System.nanoTime() - t) / 2e6; ver(String.format(Locale.ROOT, "en reposo cuesta %.2f microsegundos por ciclo", us), us < 50); paso++; desde = ciclos; break; }
            case 18: if (ciclos - desde > 40) { net.minecraft.client.Screenshot.grab(DONDE.toFile(), "mundo.png", m.getMainRenderTarget(), t -> { }); paso++; desde = ciclos; m.level.disconnect(); m.clearLevel(new net.minecraft.client.gui.screens.TitleScreen()); } break;
            default:
        }
    }
    private static boolean cerca(int h) { try { return Math.abs(Integer.parseInt(tiene.getOrDefault("hora", "-9999")) - h) < 300; } catch (NumberFormatException e) { return false; } }
    private static void mundo(Minecraft m) {
        anota("abre su propio mundo, plano y vacío"); m.createWorldOpenFlows().createFreshLevel("prueba-nexo", new LevelSettings("prueba-nexo", GameType.CREATIVE, false, Difficulty.PEACEFUL, true, new GameRules(), WorldDataConfiguration.DEFAULT), new WorldOptions(1, false, false), r -> r.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions());
    }
    private static void fin(Minecraft m) { paso = 99; if (tablet != null) tablet.detener(); anota("Mod en el juego: " + bien + " bien, " + mal + " mal, " + (System.nanoTime() - NACE) / 1_000_000_000L + " s"); m.stop(); }
}
