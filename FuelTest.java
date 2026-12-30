import com.nutri.xcadey.Fuel;
public class FuelTest {
    static void check(boolean ok) { if (!ok) throw new AssertionError(); }
    public static void main(String[] a) {
        Fuel f = new Fuel();
        f.addEnergy(299); check(f.foodLevel() == 0);
        f.addEnergy(1); check(f.foodLevel() == 1);
        f.addEnergy(100); check(f.foodLevel() == 2);
        f.ate(); check(f.sinceFoodKj == 0 && f.totalKj == 400);
        check(Math.abs(Fuel.intervalMin(30) - 42) < 0.01 && Fuel.intervalMin(10) == 75);
        f.addMovingSeconds(3600, 20); check(f.drinkLevel(20) == 2);
        System.out.println("OK");
    }
}
