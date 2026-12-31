package com.codecinis.client;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.chat.Component;

/**
 * Lo que el libro le dice a quien juega, visto desde su pantalla. El servidor decide qué dice y cuándo; aquí solo se muestra:
 * la línea breve sobre la barra de objetos, el gesto del libro flotante y la lista de la cinta Hoy.
 */
public final class ClientVoice {
    /** Etapas de la confianza, como las manda el servidor: 0 Cerrado, 1 Atento, 2 A regañadientes y 3 Te acepta. */
    public static final int CERRADO = 0;
    public static final int ATENTO = 1;
    public static final int A_REGANADIENTES = 2;
    public static final int ACEPTA = 3;
    private static final int TODAY = 12;

    /** Hasta que el servidor diga otra cosa, el libro se porta como siempre. */
    private static int stage = ACEPTA;
    private static int talk = 1;
    private static boolean away;
    /** Lo que dijo hoy, lo más nuevo primero. */
    private static final List<String> today = new ArrayList<>();

    private ClientVoice() {
    }

    /** El libro dice algo, hace un gesto, o las dos cosas. */
    public static void said(String text, int gesture) {
        if (!text.isEmpty()) {
            today.remove(text);
            today.add(0, text);
            while (today.size() > TODAY) {
                today.remove(today.size() - 1);
            }
            BookLine.speak(Component.literal(text));
        }
        LiveBook.gesture(gesture);
    }

    public static void accept(int newStage, int newTalk, boolean newAway, List<String> said) {
        stage = newStage;
        talk = newTalk;
        away = newAway;
        // Manda el servidor: lo que ya no es de hoy sale. Lo dicho en esta sesión conserva su orden; lo demás va al final.
        today.retainAll(said);
        for (String line : said) {
            if (!today.contains(line) && today.size() < TODAY) {
                today.add(line);
            }
        }
    }

    public static int stage() {
        return stage;
    }

    public static int talk() {
        return talk;
    }

    static void setTalk(int value) {
        talk = value;
    }

    public static boolean away() {
        return away;
    }

    public static List<String> today() {
        return today;
    }

    static void forget() {
        stage = ACEPTA;
        talk = 1;
        away = false;
        today.clear();
    }
}
