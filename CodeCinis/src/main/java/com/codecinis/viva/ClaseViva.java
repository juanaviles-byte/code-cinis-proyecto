package com.codecinis.viva;

import com.codecinis.core.viva.Hecho;
import com.codecinis.core.viva.Receta;
import com.codecinis.core.viva.Reglas;
import java.util.EnumSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

/**
 * Una clase jugable. Hay un solo objeto por clase, compartido por todos: <b>nada de un jugador se guarda aquí</b>, va en su
 * {@link Portador}. Todo corre en el servidor, salvo {@link #suArma} y {@link #taller}, que también las pregunta el cliente.
 *
 * <p>Los botones devuelven si hicieron algo. Con {@code false} la base contesta sola con un gesto y un sonido: ninguno queda mudo.
 */
public abstract class ClaseViva {
    public final int numero;
    /** El nombre interno: {@code monarca_del_abismo}. */
    public final String nombre;
    private Reglas reglas;

    protected ClaseViva(int numero, String nombre) {
        this.numero = numero;
        this.nombre = nombre;
    }

    // ---------------------------------------------------------------- lo que la clase es

    /** Para apagarla: {@code return ENCENDIDA;} con una constante. Apagada no se entra, y quien la llevaba no pierde nada. */
    public boolean encendida() { return true; }

    /** Se llama una vez. */
    protected abstract Reglas comoEs();

    public final Reglas reglas() { return reglas == null ? reglas = comoEs() : reglas; }

    /** Sus dos conjuros: el de pelear y el que responde al mundo. Se llama una vez. */
    protected Conjuro[] conjuros() { return new Conjuro[0]; }

    private Conjuro[] suyos;
    public final Conjuro[] suyos() { return suyos == null ? suyos = conjuros() : suyos; }

    /** Los dos estados que completa entero. Los demás, a un 80 %. */
    public Set<Estado> completaMejor() { return EnumSet.noneOf(Estado.class); }

    /** Cuántos modos cambia la cruceta izquierda. Con 1, la cruceta contesta con el gesto de siempre. */
    public int modos() { return 1; }

    /** Con esto en la mano responden sus botones: nada, o su instrumento ({@code codecinis:<nombre>}). En los dos lados. */
    public boolean suArma(ItemStack s) {
        if (com.codecinis.manos.Manos.libre(s)) return true;
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(s.getItem());
        return id != null && id.getNamespace().equals("codecinis") && id.getPath().equals(nombre);
    }

    /** El bloque donde hace su oficio. Se empieza agachado, con L2. En los dos lados. */
    public boolean taller(BlockState s) { return false; }

    /** Solo si trae objetos, bloques o seres propios. Se llama siempre, también apagada: así un mundo guardado no pierde nada. */
    public void registra(IEventBus modBus) { }

    // ---------------------------------------------------------------- los botones

    /** Toque de R2, sin mirar un bloque. */
    public boolean golpe(Portador j) {
        LivingEntity q = j.enemigoEnMira(3.3);
        return q != null && j.hiere(q, j.n("golpe", 6));
    }

    /** R2 mantenido medio segundo. Una vez. La espera entre uno y otro es {@code n("descansa", 60)}. */
    public boolean especial(Portador j) { return false; }

    /** R2 sigue apretado después del especial: cada cuarto de segundo. */
    public void sostiene(Portador j, int ticks) { }

    /** Soltó R2 después de mantenerlo. {@code ticks}: cuánto aguantó. */
    public void suelta(Portador j, int ticks) { }

    /** L2 mirando a un enemigo, hasta 16 bloques. */
    public boolean alEnemigo(Portador j, LivingEntity q) { return false; }

    /** L2 mirando a otro jugador, un animal o un aldeano, hasta 5 bloques. A los que se usan (comerciar, montar), agachado. */
    public boolean alAliado(Portador j, LivingEntity q) { return false; }

    /** L2 mirando un bloque a su alcance. A los que se usan (cofres, puertas), agachado. */
    public boolean alBloque(Portador j, BlockPos b, BlockState s, Direction cara) { return false; }

    /**
     * ¿Puede ahora? Se pregunta cuatro veces por segundo <b>sin hacer nada</b>: aquí no se gasta, no suena ni se mueve nada. La espera
     * y la Brasa las cuenta la base. Con {@code false}, la pantalla y el botón dicen {@code <clave>.falta}.
     */
    public boolean puede(Portador j, Boton b, Boton.Mira m) {
        return switch (b) {
            case GOLPE -> j.enemigoEnMira(3.3) != null;
            case CONJURO_A, CONJURO_B -> {
                Conjuro c = b.ordinal() - Boton.CONJURO_A.ordinal() < suyos().length ? suyos()[b.ordinal() - Boton.CONJURO_A.ordinal()] : null;
                yield c == null || c.alcanza() == null || c.alcanza().alcanza(j);
            }
            case CAMBIA -> modos() > 1;
            default -> true;
        };
    }

    /** L2 a la nada. */
    public boolean alAire(Portador j) { return false; }

    /** Cruceta izquierda. De fábrica pasa al modo siguiente. */
    public boolean cambia(Portador j) {
        if (modos() < 2) return false;
        j.vivo.modo((j.vivo.modo() + 1) % modos());
        return true;
    }

    /** Cruceta derecha, si no mira a un animal: ese botón sigue siendo el de hablarle. */
    public boolean ordena(Portador j) { return false; }

    // ---------------------------------------------------------------- lo que pasa

    /** Una vez por segundo, solo para quien la lleva. Aquí no se busca en el mundo sin necesidad. */
    public void segundo(Portador j) { }

    /** Pasó algo de lo que pidió en sus {@link Reglas}. {@code con}: ver cada {@link Hecho}. */
    public void hecho(Portador j, Hecho h, int cuanto, @Nullable Object con) { }

    /** Lo vivo decide solo. La base elige cuándo: casi nunca, y más si pide algo. Devolver si hizo algo. */
    public boolean decide(Portador j) { return false; }

    /** Subió de rango. */
    public void crece(Portador j, int rango) { }

    /**
     * En su oficio, <b>solo si el paso es HECHO:</b> R2 corto ({@code boton} 0), R2 soltado (1, con sus ticks) o L2 (2). Para los pasos
     * que cuenta la clase: mirar qué hizo y avisar {@code PROPIO_A}. Devolver si sirvió.
     */
    public boolean enOficio(Portador j, int boton, int ticks) { return false; }

    /**
     * Va a empezar esa receta, con lo del primer paso en la mano. Falso: no empieza y no se gasta nada; la clase ya dijo por qué. Para
     * lo que perdería algo si se hiciera ahora.
     */
    public boolean empieza(Portador j, Receta r, net.minecraft.core.BlockPos donde) { return true; }

    /** Terminó algo de su oficio. Puede cambiar lo que sale. */
    public ItemStack sale(Portador j, Receta r, int calidad, ItemStack que) { return que; }

    /** Empieza a llevarla: al elegirla o al entrar al mundo. */
    public void entra(Portador j) { }

    /** Deja de llevarla: al cambiar de clase o al salir del mundo. Aquí se recoge todo lo que puso en el mundo. */
    public void sale(Portador j) { }

    /**
     * Alguien está por caer a menos de 24 bloques: un compañero, un aldeano, un animal o un enemigo; nunca el propio jugador. Verdadero
     * si la clase lo salvó: tiene que haberle dejado vida. No se pregunta por lo que nada detiene, como el vacío.
     */
    public boolean salva(Portador j, net.minecraft.world.entity.LivingEntity q) { return false; }

    /** Renació o cambió de dimensión: lo que lo acompañaba quedó atrás. */
    public void muda(Portador j) { }
}
