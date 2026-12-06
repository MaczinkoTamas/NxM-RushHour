package nye.progtech.ui;

import nye.progtech.model.mainmenu.settings.GameMode;

import java.io.PrintStream;

// A „help"/„súgó" parancs kimenetét állítja elő: a GameCommandHandler
// a handle() switch-jéből hívja meg a GameMode-dal együtt, így a
// kétszemélyes mód extra magyarázata is megjelenhet.

final class GameHelp {
    private GameHelp() {
    }

    // Kiírja a parancsok és a tábla-jelölések magyarázatát; a
    // TWO_PLAYER módban a játékosváltás szabályát is kiegészíti.
    static void print(GameMode gameMode, PrintStream output) {
        output.println("Mozgatás: mozgat <autóazonosító> <célkoordináta>; például: mozgat RR A5");
        output.println("Egyéb parancsok: visszavon [lépések], "
                + "mentés <név>, következő (pályaválasztó), kilépés (vissza).");
        output.println("A táblán a sorok száma és az oszlopok betűjele látható.");
        if (gameMode == GameMode.TWO_PLAYER) {
            output.println("Kétszemélyes módban sikeres lépésenként felváltva következnek a játékosok.");
        }
    }
}
