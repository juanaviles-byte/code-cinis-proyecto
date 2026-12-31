package android.os; public class SystemClock { public static long extra; public static long uptimeMillis() { return System.nanoTime() / 1000000 + extra; } }
