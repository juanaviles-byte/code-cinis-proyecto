package com.codecinis.client.xp;

import nexo.materia.Materia;
import nexo.materia.Materiales;

/**
 * Los granos que van cayendo en la barra de experiencia. No es una simulación propia: es {@code nexo.materia}, la misma
 * arena que cae de Nexo, puesta de lado. Su «abajo» es la izquierda de la barra cuando se gana experiencia y la derecha
 * cuando se pierde; un gas, que sube, va al revés para llegar al mismo lado.
 *
 * <p>Aquí solo se lleva la cuenta: cuántos granos se sueltan, cuándo una columna ya juntó lo suyo y pasa a ser dibujo, y
 * que nunca haya más de sesenta a la vez. Lo que ya llegó no se simula: es pared para los granos y dibujo para la pantalla.
 */
public final class XpGrains {
    private static final int COLUMNS = XpMath.COLUMNS;
    private static final int ROWS = XpMath.ROWS;
    /** Cuántos granos entran por paso, como máximo: así llegan como un hilo y no como un bloque. */
    private static final int PER_STEP = 3;
    /** Al perder experiencia, la materia se retira en unos veinte pasos. */
    private static final int LOSS_STEPS = 20;

    private final Materia sim;
    private final byte grain;
    private final boolean rises;
    private final int[] raw = new int[ROWS * COLUMNS];
    private boolean losing;
    private boolean moving;
    private int front;
    private int goal;
    /** Por cuántas celdas vale cada grano, y las celdas ya entregadas que todavía no completan una columna. */
    private int value = 1;
    private int credit;
    private int alive;
    private int pace = 1;
    private int steps;
    private int most;
    /** Para que los granos no entren en fila: por dónde y cuántos cada vez. No decide nada del juego. */
    private int dice = 0x2545F491;

    /** {@code material} es el renglón del dibujo, tal cual; {@code columns}, lo que ya está destapado. */
    public XpGrains(String material, int columns) {
        Materiales table = new Materiales(material);
        grain = table.de(XpDrawing.MATERIAL);
        rises = table.familia(grain) == Materiales.GAS;
        sim = new Materia(ROWS, COLUMNS, table);
        sim.abierta = false;
        front = goal = clamp(columns);
        build();
    }

    private static int clamp(int columns) {
        return Math.max(0, Math.min(COLUMNS, columns));
    }

    /** El renglón de la simulación que corresponde a una columna de la barra. */
    private int row(int column) {
        return losing == rises ? COLUMNS - 1 - column : column;
    }

    private void wall(int column, boolean on) {
        int row = row(column);
        sim.llenar(0, row, ROWS - 1, row, on ? Materiales.PARED : Materiales.VACIO);
    }

    private void build() {
        sim.vaciar();
        for (int column = 0; column < front; column++) {
            wall(column, true);
        }
        credit = 0;
        alive = 0;
    }

    /** Cuántas columnas están destapadas ahora. */
    public int front() {
        return front;
    }

    /** Cuántos granos hay en el aire. */
    public int alive() {
        return alive;
    }

    /** Si todavía falta algo por llegar o por irse. Quieta no gasta nada. */
    public boolean moving() {
        return moving;
    }

    /** Pasos dados y el máximo de granos a la vez desde que se creó: para las pruebas. */
    public int steps() {
        return steps;
    }

    public int most() {
        return most;
    }

    /** Cuántos pasos por segundo le sientan: el polvo y el líquido caen solos; el gas sube lento y necesita más. */
    public int stepsPerSecond() {
        return rises ? 180 : 60;
    }

    /** Los granos que la simulación tiene de verdad: las pruebas lo comparan con la cuenta que se lleva aquí. */
    int counted() {
        return sim.contar(grain);
    }

    private int roll(int sides) {
        int d = dice;
        d ^= d << 13;
        d ^= d >>> 17;
        d ^= d << 5;
        dice = d;
        return (d >>> 8) % sides;
    }

    /** La experiencia cambió: estas son las columnas que deben terminar destapadas. */
    public void aim(int columns) {
        int to = clamp(columns);
        if (to == front) {
            goal = to;
            if (moving) {
                finish();
            }
            return;
        }
        boolean lose = to < front;
        if (lose != losing) {
            losing = lose;
            build();
        }
        goal = to;
        moving = true;
        int distance = Math.abs(goal - front);
        value = XpMath.grainValue(distance * ROWS);
        pace = Math.max(1, (distance + LOSS_STEPS - 1) / LOSS_STEPS);
    }

    /**
     * Se gastó experiencia sin que cambie lo destapado, como al pagar niveles en una mesa de encantar: unos pocos granos se
     * sueltan del frente y se van por la derecha. Lo destapado no cambia.
     */
    public void shed(int count) {
        if (moving || front >= COLUMNS) {
            return;
        }
        if (!losing) {
            losing = true;
            build();
        }
        int row = row(front);
        for (int i = 0; i < count && alive < XpMath.MAX_GRAINS; i++) {
            if (sim.echar(roll(ROWS), row, grain)) {
                alive++;
            }
        }
        most = Math.max(most, alive);
        moving = alive > 0;
    }

    /** Deja todo como debe terminar, sin esperar a los granos: al cumplirse los tres segundos, o si algo se atasca. */
    public void finish() {
        if (front != goal || alive > 0 || credit != 0) {
            front = goal;
            build();
        }
        moving = false;
    }

    /** Parte desde esa cantidad, sin granos: al aparecer, al cambiar de clase y después del gesto de subir de nivel. */
    public void reset(int columns) {
        front = goal = clamp(columns);
        build();
        moving = false;
    }

    /** Un paso: entran o salen granos, la materia se mueve y se lleva la cuenta. */
    public void step() {
        if (!moving) {
            return;
        }
        steps++;
        if (losing) {
            release();
        } else {
            pour();
        }
        sim.paso();
        if (losing) {
            drain();
        } else {
            settle();
        }
    }

    /** Ganando: entran por la derecha los granos que faltan, sin pasar de sesenta a la vez. */
    private void pour() {
        int owed = (goal - front) * ROWS - credit - alive * value;
        int entry = row(COLUMNS - 1);
        for (int k = roll(PER_STEP + 1); k > 0 && owed > 0 && alive < XpMath.MAX_GRAINS; k--) {
            // Aquí se enchufa «uno de cada doce granos es de la clase anterior»: otro material, cuando el mod guarde ese dato.
            if (sim.echar(roll(ROWS), entry, grain)) {
                owed -= value;
                alive++;
            }
        }
        most = Math.max(most, alive);
    }

    /** Ganando: la columna que ya juntó lo suyo deja de ser granos y pasa a ser dibujo. */
    private void settle() {
        while (front < goal) {
            int row = row(front);
            int landed = sim.contar(grain, 0, row, ROWS - 1, row);
            if (credit + landed * value < ROWS) {
                break;
            }
            credit += landed * value - ROWS;
            alive -= landed;
            wall(front++, true);
        }
        if (front < goal && alive > 0 && (goal - front) * ROWS - credit - alive * value <= 0 && sim.despiertas() == 0) {
            // Ya llegó todo y está quieto, pero el montón quedó disparejo y no completa su última columna: se empareja.
            int total = credit + alive * value;
            sim.cambiar(grain, Materiales.VACIO, 0, 0, ROWS - 1, COLUMNS - 1);
            alive = 0;
            while (front < goal && total >= ROWS) {
                wall(front++, true);
                total -= ROWS;
            }
            credit = total;
        }
        if (front >= goal) {
            if (alive > 0) {
                sim.cambiar(grain, Materiales.VACIO, 0, 0, ROWS - 1, COLUMNS - 1);
                alive = 0;
            }
            credit = 0;
            moving = false;
        }
    }

    /** Perdiendo: el dibujo se retira hacia la izquierda y lo que tapaba se vuelve granos. */
    private void release() {
        for (int k = 0; k < pace && front > goal && alive < XpMath.MAX_GRAINS; k++) {
            front--;
            wall(front, false);
            credit += ROWS;
            int row = row(front);
            int first = roll(ROWS);
            for (int i = 0; i < ROWS && credit >= value && alive < XpMath.MAX_GRAINS; i++) {
                if (sim.echar((first + i) % ROWS, row, grain)) {
                    credit -= value;
                    alive++;
                }
            }
        }
        most = Math.max(most, alive);
    }

    /** Perdiendo: los granos que llegan al extremo derecho se van. */
    private void drain() {
        int end = row(COLUMNS - 1);
        alive -= sim.cambiar(grain, Materiales.VACIO, 0, end, ROWS - 1, end);
        if (front <= goal && alive <= 0) {
            credit = 0;
            alive = 0;
            moving = false;
        }
    }

    /**
     * Pinta los granos en {@code out} (AARRGGBB, 180 por 6, como se ve en pantalla). Solo trabaja si algo cambió, y lo
     * dice. Lo que ya es dibujo queda transparente.
     */
    public boolean paint(int[] out) {
        if (!sim.pintar(raw)) {
            return false;
        }
        for (int column = 0; column < COLUMNS; column++) {
            int from = row(column) * ROWS;
            for (int y = 0; y < ROWS; y++) {
                out[y * COLUMNS + column] = raw[from + y];
            }
        }
        return true;
    }
}
