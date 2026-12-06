package nye.progtech.model.mainmenu.settings;

//A játék módját reprezentáló enum.

public enum GameMode {

    // Egyszemélyes mód — AI bot automatikusan lép a játékos után.
    SINGLE_PLAYER("Egyszemélyes"),

    // Kétszemélyes mód — két emberi játékos felváltva lép.
    TWO_PLAYER("Kétszemélyes");

    // A játékmód magyar nyelvű megjelenítendő neve.
    private final String displayName;

    //Létrehoz egy játékmódot a megadott megjelenítendő névvel.

    GameMode(String displayName) {
        this.displayName = displayName;
    }

    //Visszaadja a játékmód magyar nyelvű megjelenítendő nevét.

    public String displayName() {
        return displayName;
    }

    //Megadja, hogy ez a játékmód tartalmaz-e AI botot.

    public boolean includesBot() {
        return this == SINGLE_PLAYER;
    }
}
