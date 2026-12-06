package nye.progtech.model.mainmenu.settings;

//A játék nehézségi szintjét reprezentáló enum.

public enum Difficulty {

    // Könnyű — 6 jármű, kezdőknek.
    EASY(6, "Könnyű"),

    // Közepes — 14 jármű, haladóknak.
    MEDIUM(14, "Közepes"),

    // Nehéz — 18 jármű, tapasztalt játékosoknak.
    HARD(18, "Nehéz");

    //Nehézségi szintenkénti pályák száma.

    public static final int LEVELS_PER_DIFFICULTY = 6;

    // A nehézséghez tartozó járműszám (a pályán lévő autók száma).
    private final int vehicleCount;

    // A nehézség magyar nyelvű megjelenítendő neve.
    private final String displayName;

    //Létrehoz egy nehézségi szintet a megadott járműszámmal és megjelenítendő névvel.

    Difficulty(int vehicleCount, String displayName) {
        this.vehicleCount = vehicleCount;
        this.displayName = displayName;
    }

    //Visszaadja a nehézséghez tartozó járműszámot.

    public int vehicleCount() {
        return vehicleCount;
    }

    //Visszaadja a nehézség magyar nyelvű megjelenítendő nevét.

    public String displayName() {
        return displayName;
    }
}
