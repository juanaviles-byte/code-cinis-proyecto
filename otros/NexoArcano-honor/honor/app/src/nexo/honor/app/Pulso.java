package nexo.honor.app;

import android.content.Context;
import android.media.*;
import android.os.*;
import java.io.*;

/** Golpecitos cortos y sonidos a los dos lados. Ninguno es la única señal: siempre se ve también. */
final class Pulso {
    /** Pausa, golpe, pausa, golpe… En este teléfono se sienten los golpes de 90 ms o menos; los largos, no. */
    static final long[][] FORMA = {{0, 40, 70, 80}, {0, 35, 60, 35, 60, 35}, {0, 85, 90, 85}, {0, 60, 220, 60}, {0, 30, 45, 30, 200, 30, 45, 30}, {0, 25}, {0, 18}};
    private static final float[][] TONO = {{392, 588, .5f}, {262, 247, .3f}, {180, 150, .3f}, {150, 140, .5f}, {330, 262, .4f}, {587, 590, .18f}, {440, 430, .06f}};
    private final Vibrator v; private final SoundPool s; private final int[] voz = new int[7]; boolean vibra = true, suena = true;
    Pulso(Context c) { v = c.getSystemService(Vibrator.class); s = new SoundPool.Builder().setMaxStreams(4).setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()).build(); File d = c.getCacheDir(); new Thread(() -> { for (int i = 0; i < 7; i++) try { File f = new File(d, "voz-" + i + ".wav"); try (OutputStream o = new FileOutputStream(f)) { o.write(onda(TONO[i][0], TONO[i][1], TONO[i][2])); } synchronized (voz) { voz[i] = s.load(f.getPath(), 1); } } catch (IOException | RuntimeException e) { /* sin sonido se sigue igual */ } }, "voces").start(); }
    /** Una cuerda tocada: una nota que se apaga, con su armónico. */
    static byte[] onda(float de, float a, float dura) { int hz = 22050, n = (int) (hz * dura); java.nio.ByteBuffer b = java.nio.ByteBuffer.allocate(44 + n * 2).order(java.nio.ByteOrder.LITTLE_ENDIAN); b.put("RIFF".getBytes()).putInt(36 + n * 2).put("WAVEfmt ".getBytes()).putInt(16).putShort((short) 1).putShort((short) 1).putInt(hz).putInt(hz * 2).putShort((short) 2).putShort((short) 16).put("data".getBytes()).putInt(n * 2); double f = 0; for (int i = 0; i < n; i++) { double t = i / (double) n; f += 2 * Math.PI * (de + (a - de) * t) / hz; double e = Math.min(1, i / 60.0) * Math.exp(-5 * t) * (1 - t); b.putShort((short) (9000 * e * (Math.sin(f) + .35 * Math.sin(2 * f) + .12 * Math.sin(3 * f)))); } return b.array(); }
    void da(int que, float lado) { if (vibra && v != null && v.hasVibrator()) v.vibrate(VibrationEffect.createWaveform(FORMA[que], -1)); int k; synchronized (voz) { k = voz[que]; } if (suena && k != 0) s.play(k, Math.min(1, 1 - lado * .8f) * .5f, Math.min(1, 1 + lado * .8f) * .5f, 1, 0, 1); }
    void cae(float lado, float f) { int k; synchronized (voz) { k = voz[5]; } if (suena && k != 0) s.play(k, (1 - Math.max(0, lado)) * f * .3f, (1 + Math.min(0, lado)) * f * .3f, 0, 0, .8f + .3f * f); }
    void cierra() { s.release(); if (v != null) v.cancel(); }
}
