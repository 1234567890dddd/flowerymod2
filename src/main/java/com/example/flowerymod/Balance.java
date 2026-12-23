package com.example.flowerymod;

/** Все цифры баланса. Поменяй число и пересобери мод. */
public final class Balance {
    private Balance() {}

    // Еда
    public static final int EAT_COOLDOWN = 100;               // тики (5 секунд)

    // Обычный рывок: уровни 0..3
    public static final int DASH_CHARGE_TICKS = 40;           // стоишь на месте перед рывком (2 сек)
    public static final int[] DASH_FLOWERS = {10, 25, 45};    // сколько цветов съесть для уровней 1, 2, 3
    public static final float[] DASH_DAMAGE = {0f, 1f, 3f, 7f};
    public static final double[] DASH_SPEED = {0.9, 1.3, 1.6, 2.0};   // блоков за тик
    public static final int[] DASH_TICKS = {6, 6, 7, 8};
    public static final int[] DASH_COOLDOWN_SEC = {5, 8, 12, 19};

    // Омега-рывок
    public static final float OMEGA_DASH_DAMAGE = 30f;
    public static final int OMEGA_DASH_TICKS = 60;
    public static final double OMEGA_DASH_SPEED = 0.9;
    public static final int OMEGA_DASH_COOLDOWN = 200;        // 10 секунд

    public static int dashTier(int eaten) {
        int t = 0;
        for (int need : DASH_FLOWERS) {
            if (eaten >= need) t++;
        }
        return t;
    }
}
