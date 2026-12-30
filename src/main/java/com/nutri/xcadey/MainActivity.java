package com.nutri.xcadey;

import android.app.Activity;
import android.os.*;
import android.view.View;
import android.widget.*;

/** Panel táctil: confirmar ingestas y ajustar objetivo y temperatura manual. */
public final class MainActivity extends Activity {
    private final Handler handler = new Handler(Looper.getMainLooper());
    private Ride ride;
    private TextView title, food, drink, total;
    private LinearLayout root;
    private final Runnable tick = new Runnable() {
        @Override public void run() { render(); handler.postDelayed(this, 1000); }
    };

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        ride = Ride.get(this);
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(24, 24, 24, 24);
        title = text("Nutrición e hidratación", 20);
        food = text("", 30);
        drink = text("", 30);
        total = text("", 16);
        button("+1 GEL", v -> ride.ate());
        button("+1 BIDÓN", v -> ride.drank());
        button("Objetivo de comida (300-500 kJ)", v -> {
            ride.fuel.targetKj = ride.fuel.targetKj >= 500 ? 300 : ride.fuel.targetKj + 50;
            ride.save();
        });
        button("Temperatura manual +5 °C", v -> {
            int t = ride.prefs.getInt("manualTemp", 20);
            ride.prefs.edit().putInt("manualTemp", t >= 40 ? 10 : t + 5).apply();
        });
        ScrollView scroll = new ScrollView(this);
        scroll.addView(root);
        setContentView(scroll);
    }

    private TextView text(String s, int sp) {
        TextView t = new TextView(this);
        t.setText(s); t.setTextSize(sp); t.setPadding(8, 12, 8, 12);
        root.addView(t);
        return t;
    }

    private void button(String label, View.OnClickListener action) {
        Button b = new Button(this);
        b.setText(label); b.setMinHeight(110);
        b.setOnClickListener(v -> { action.onClick(v); render(); });
        root.addView(b);
    }

    private void render() {
        boolean night = ride.isNight();
        root.setBackgroundColor(night ? 0xff121820 : 0xfff5f7fa);
        int ink = night ? 0xffffffff : 0xff111111;
        title.setTextColor(ink);
        total.setTextColor(ink);
        food.setText(ride.foodText());
        food.setTextColor(0xff000000);
        food.setBackgroundColor(Ride.color(ride.fuel.foodLevel()));
        drink.setText(ride.drinkText());
        drink.setTextColor(0xff000000);
        drink.setBackgroundColor(Ride.color(ride.fuel.drinkLevel(ride.temperature())));
        total.setText("Total: " + (int) ride.fuel.totalKj + " kJ · " + ride.fuel.gels + " geles · "
                + ride.fuel.bottles * 0.5 + " L" + (ride.granted ? "" : "\nSin acceso a datos en vivo"));
    }

    @Override protected void onResume() { super.onResume(); tick.run(); }
    @Override protected void onPause() { handler.removeCallbacks(tick); super.onPause(); }
}
