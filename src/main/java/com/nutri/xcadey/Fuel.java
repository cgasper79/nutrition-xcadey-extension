package com.nutri.xcadey;

/** Lógica pura (sin Android): comida por kJ y bebida por tiempo ajustado a temperatura. */
public final class Fuel {
    public double sinceFoodKj, totalKj, bottleFraction;
    public int gels, bottles;
    public int targetKj = 400;

    public static double intervalMin(double t) {
        if (t < 15) return 75;
        if (t <= 20) return 60;
        return Math.max(30, 60 * (1 - 0.15 * (t - 20) / 5));
    }

    public void addEnergy(double kj) {
        if (kj > 0) { sinceFoodKj += kj; totalKj += kj; }
    }

    public void addMovingSeconds(double s, double t) {
        if (s > 0) bottleFraction += s / (intervalMin(t) * 60);
    }

    /** 0 verde, 1 amarillo, 2 rojo. */
    public int foodLevel() {
        return sinceFoodKj >= targetKj ? 2 : sinceFoodKj >= targetKj - 100 ? 1 : 0;
    }

    /** Minutos restantes; negativo si vas con retraso. */
    public double drinkMinutes(double t) { return (1 - bottleFraction) * intervalMin(t); }

    public int drinkLevel(double t) {
        double m = drinkMinutes(t);
        return m <= 0 ? 2 : m <= 10 ? 1 : 0;
    }

    public void ate() { sinceFoodKj = 0; gels++; }
    public void drank() { bottleFraction = 0; bottles++; }
}
