package com.codecinis.sonido;

import com.codecinis.viva.Boton;
import com.codecinis.viva.Portador;
import java.util.function.BooleanSupplier;
import javax.annotation.Nullable;
import net.minecraft.sounds.SoundEvents;

/** Une los botones de una clase viva con sus sonidos. La clase no hace nada: basta con que exista {@code clase.<nombre>.<momento>}. */
public final class Momentos {
    private static final String[] RANGOS = {"ascua", "llama", "fragua", "corona", "ceniza_eterna"};
    /** El jugador cuyo momento está sonando ahora. El servidor atiende un botón a la vez. */
    @Nullable private static Portador suena;

    private Momentos() { }

    private static String clave(Portador j, String momento) { return "clase." + j.clase.nombre + "." + momento; }

    /** Hace lo del botón y, si resultó, lo hace sonar una vez. Lo que la clase pida entremedio queda debajo. */
    public static boolean de(Portador j, String momento, BooleanSupplier hace) {
        String k = clave(j, momento);
        if (!Sonidos.hay(k)) return hace.getAsBoolean();
        Portador antes = suena;
        suena = j;
        boolean hizo;
        try {
            hizo = hace.getAsBoolean();
        } finally {
            suena = antes;
        }
        if (hizo) Sonidos.suena(j.p, k);
        return hizo;
    }

    /** Con cuánto suena un sonido de Minecraft pedido por la clase: entero, o debajo del nuestro. */
    public static float fuerza(Portador j) { return suena == j ? Sonidos.DEBAJO : 1; }

    /** No se pudo. Lo oye solo quien apretó: dos toques, aún no; se deshace, falta Brasa; hueco, falta algo. */
    public static void falta(Portador j, @Nullable Boton b, @Nullable Boton.Puede puede) {
        String k = b == null || puede == null ? "barra.nada" : clave(j, switch (puede) {
            case ESPERA -> "espera";
            case BRASA -> "brasa";
            default -> "objeto";
        });
        if (!Sonidos.solo(j.p, k) && !Sonidos.solo(j.p, "barra.nada")) j.suena(SoundEvents.DISPENSER_FAIL, .35F, 1.5F);
    }

    /** Verdadero si sonó el nuestro. */
    public static boolean suyo(Portador j, String momento) { return Sonidos.suena(j.p, clave(j, momento)); }
    public static boolean aviso(Portador j, String momento) { return Sonidos.solo(j.p, clave(j, momento)); }
    public static boolean rango(Portador j, int r) { return r >= 0 && r < RANGOS.length && Sonidos.suena(j.p, "rango." + RANGOS[r]); }
}
