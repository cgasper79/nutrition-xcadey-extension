package com.nutri.xcadey;

import android.widget.RemoteViews;
import com.xcadey.sdk.*;

public final class RideExtension extends XcadeyExtension {
    @Override public void onCreate() { super.onCreate(); Ride.get(this); }

    @Override protected String extensionId() { return "nutricion"; }

    @Override protected FieldValue evaluateField(String id, RideMetrics metrics, FieldViewConfig config) {
        if (!"panel".equals(id)) return null;
        Ride r = Ride.get(this);
        RemoteViews v = new RemoteViews(getPackageName(), R.layout.field);
        boolean night = r.isNight();
        paint(v, R.id.food, r.foodText(), r.fuel.foodLevel(), night);
        paint(v, R.id.drink, r.drinkText(), r.fuel.drinkLevel(r.temperature()), night);
        return FieldValue.graphic(v);
    }

    /** Día: fondo de color y texto negro. Noche: fondo oscuro y texto de color. */
    private static void paint(RemoteViews v, int view, String text, int level, boolean night) {
        v.setTextViewText(view, text);
        v.setInt(view, "setBackgroundColor", night ? 0xff121820 : Ride.color(level));
        v.setTextColor(view, night ? Ride.color(level) : 0xff000000);
    }

    @Override protected void onBonusAction(String action) {
        if ("ate".equals(action)) Ride.get(this).ate();
        if ("drank".equals(action)) Ride.get(this).drank();
    }
}
