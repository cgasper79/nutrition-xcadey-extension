package com.nutri.xcadey;

import android.content.Context;
import android.content.SharedPreferences;
import android.hardware.*;
import com.xcadey.sdk.*;
import java.util.EnumSet;

/** Estado compartido por el servicio y la pantalla: datos del GPS, sensor y avisos. */
final class Ride implements XcadeySystem.Listener, LiveRideListener, SensorEventListener {
    private static Ride instance;
    static synchronized Ride get(Context c) {
        if (instance == null) instance = new Ride(c.getApplicationContext());
        return instance;
    }

    final Fuel fuel = new Fuel();
    final SharedPreferences prefs;
    private final XcadeySystem system;
    private RideState state = RideState.IDLE;
    private Double sensorTemp, lastElapsed, lastKj, lastKcal;
    private boolean foodAlerted, drinkAlerted;
    boolean granted;
    private Boolean solarNight;
    private long solarAt;

    /** Noche según amanecer/atardecer del GPS; sin dato reciente, según el reloj. */
    boolean isNight() {
        if (solarNight != null && System.currentTimeMillis() - solarAt < 15 * 60_000) return solarNight;
        int hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY);
        return hour < 7 || hour >= 20;
    }

    private Ride(Context c) {
        prefs = c.getSharedPreferences("nutri", Context.MODE_PRIVATE);
        fuel.sinceFoodKj = prefs.getFloat("since", 0);
        fuel.totalKj = prefs.getFloat("total", 0);
        fuel.bottleFraction = prefs.getFloat("bottle", 0);
        fuel.gels = prefs.getInt("gels", 0);
        fuel.bottles = prefs.getInt("bottles", 0);
        fuel.targetKj = prefs.getInt("target", 400);
        if (prefs.contains("elapsed")) lastElapsed = (double) prefs.getFloat("elapsed", 0);
        if (prefs.contains("kj")) lastKj = (double) prefs.getFloat("kj", 0);
        if (prefs.contains("kcal")) lastKcal = (double) prefs.getFloat("kcal", 0);

        SensorManager sm = c.getSystemService(SensorManager.class);
        Sensor s = sm.getDefaultSensor(Sensor.TYPE_AMBIENT_TEMPERATURE);
        if (s != null) sm.registerListener(this, s, SensorManager.SENSOR_DELAY_NORMAL);

        system = new XcadeySystem(c);
        system.connect(this, this, EnumSet.of(LiveRideListener.Event.METRICS));
    }

    boolean hasSensor() { return sensorTemp != null; }
    double temperature() { return sensorTemp != null ? sensorTemp : prefs.getInt("manualTemp", 20); }

    @Override public void onSensorChanged(SensorEvent e) { sensorTemp = (double) e.values[0]; }
    @Override public void onAccuracyChanged(Sensor s, int a) {}
    @Override public void onStatus(XcadeySystem.Status status) {}
    @Override public void onRideState(RideState s) { state = s; }
    @Override public void onAccess(boolean ok) { granted = ok; }

    @Override public void onMetrics(RideMetrics m) {
        Double elapsed = m.get(RideMetrics.Metric.ELAPSED_SECONDS);
        Double rise = m.get(RideMetrics.Metric.SECONDS_TO_SUNRISE);
        Double set = m.get(RideMetrics.Metric.SECONDS_TO_SUNSET);
        if (rise != null && set != null) {
            solarNight = rise > 0 || set <= 0;
            solarAt = System.currentTimeMillis();
        }
        if (elapsed == null) return;
        if (lastElapsed != null && elapsed + 5 < lastElapsed) reset(); // actividad nueva
        Double kj = m.get(RideMetrics.Metric.POWER_WORK_KILOJOULES);
        Double kcal = m.get(RideMetrics.Metric.ESTIMATED_CALORIES_KCAL);
        if (state == RideState.RECORDING) {
            // Con potenciómetro manda el trabajo mecánico; si no, las calorías estimadas.
            if (kj != null && kj > 0) fuel.addEnergy(lastKj == null ? kj : kj - lastKj);
            else if (kcal != null) fuel.addEnergy(lastKcal == null ? kcal : kcal - lastKcal);

            Double speed = m.get(RideMetrics.Metric.SPEED_METERS_PER_SECOND);
            Double cadence = m.get(RideMetrics.Metric.CADENCE_RPM);
            boolean moving = (speed != null && speed > 0.8) || (cadence != null && cadence > 0);
            double dt = lastElapsed == null ? 0 : Math.min(5, elapsed - lastElapsed);
            if (moving) fuel.addMovingSeconds(dt, temperature());
        }
        lastElapsed = elapsed;
        if (kj != null) lastKj = kj;
        if (kcal != null) lastKcal = kcal;
        alerts();
        save();
    }

    private void alerts() {
        if (state != RideState.RECORDING) return;
        if (fuel.foodLevel() == 2 && !foodAlerted) {
            foodAlerted = true;
            alert("food", "¡COME AHORA!", "1 gel o barrita (30-40 g HC)", 0xffb3261e);
        }
        if (fuel.drinkLevel(temperature()) == 2 && !drinkAlerted) {
            drinkAlerted = true;
            alert("drink", "¡BEBE AHORA!", "1 bidón (500 ml) en este tramo", 0xff0b5cad);
        }
    }

    private void alert(String id, String title, String detail, int color) {
        system.showRideAlert(ExtensionRideAlert.untilDismissed(id, title, detail, null, 0xffffffff, color),
                r -> {
                    if (r.status() == OperationResult.Status.OK) return;
                    if (id.equals("food")) foodAlerted = false; else drinkAlerted = false;
                });
        system.playBeepPattern(new int[] {880, 0, 880}, new int[] {150, 80, 150}, r -> {});
    }

    void ate() {
        fuel.ate(); foodAlerted = false;
        system.clearRideAlert("food", r -> {});
        save();
    }

    void drank() {
        fuel.drank(); drinkAlerted = false;
        system.clearRideAlert("drink", r -> {});
        save();
    }

    private void reset() {
        fuel.sinceFoodKj = fuel.totalKj = fuel.bottleFraction = 0;
        fuel.gels = fuel.bottles = 0;
        lastElapsed = lastKj = lastKcal = null;
        foodAlerted = drinkAlerted = false;
    }

    void save() {
        SharedPreferences.Editor e = prefs.edit()
                .putFloat("since", (float) fuel.sinceFoodKj).putFloat("total", (float) fuel.totalKj)
                .putFloat("bottle", (float) fuel.bottleFraction).putInt("gels", fuel.gels)
                .putInt("bottles", fuel.bottles).putInt("target", fuel.targetKj);
        if (lastElapsed != null) e.putFloat("elapsed", lastElapsed.floatValue());
        if (lastKj != null) e.putFloat("kj", lastKj.floatValue());
        if (lastKcal != null) e.putFloat("kcal", lastKcal.floatValue());
        e.apply();
    }

    static int color(int level) { return level == 2 ? 0xfff44336 : level == 1 ? 0xffffb300 : 0xff43a047; }

    String foodText() {
        String hint = new String[] {"Reserva OK", "Prepara gel", "¡COME AHORA!"}[fuel.foodLevel()];
        return (int) fuel.sinceFoodKj + " / " + fuel.targetKj + " kJ\n" + hint;
    }

    String drinkText() {
        double t = temperature(), min = fuel.drinkMinutes(t);
        String head = min > 0 ? (int) Math.ceil(min) + " min" : "¡BEBE! +" + (int) -min + " min";
        return head + "\n" + Math.round(t) + "°C" + (hasSensor() ? "" : " manual");
    }
}
