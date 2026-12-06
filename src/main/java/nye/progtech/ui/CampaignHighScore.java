package nye.progtech.ui;

import nye.progtech.model.highscore.DifficultyProgress;
import nye.progtech.model.highscore.HighScore;
import nye.progtech.persistence.highscore.HighScoreStore;
import nye.progtech.model.mainmenu.settings.Difficulty;
import nye.progtech.service.GameSession;

import java.io.IOException;
import java.io.PrintStream;
import java.util.Objects;

//A kampány (kategória) high score rendszerért felelős osztály.

final class CampaignHighScore {

    // A kimeneti stream, amelyre a high score üzeneteket írja.
    private final PrintStream output;

    // A high score rekordok fájlalapú tárolója.
    private final HighScoreStore highScoreStore;

    // A játékos kategóriahaladását nyomon követő objektum. Ez a mező a játék elején jön létre
    // és végig él a teljes játékmenet során. Minden teljesített pályát regisztrál ide, és amikor
    // egy nehézségen teljesül a 6 különböző pálya, a DifficultyProgress visszaadja az
    // összpontszámot és visszaállítja a kategória számlálóját.

    private final DifficultyProgress progress = new DifficultyProgress();

    //Létrehoz egy új CampaignHighScore példányt.

    CampaignHighScore(PrintStream output, HighScoreStore highScoreStore) {
        this.output = Objects.requireNonNull(output, "output");
        this.highScoreStore = Objects.requireNonNull(highScoreStore, "highScoreStore");
    }

    //Regisztrál egy teljesített pályát a kategóriahaladásba.
     //Viselkedés:</b></p>
     //Továbbítja a pályát és lépésszámot a DifficultyProgress complete metódusnak.</li>
     //Ha az eredmény java.util.Optional isPresent() jelen van, a kategória lezárult (6 pálya) —
     //elmenti a high score-t és megjeleníti az eredményt.</li>
     //Ha az eredmény isEmpty() üres, a kategória még nincs teljesítve — kiírja az állapotot
     //(pl. "Könnyű kategória: 3/6 pálya teljesítve").</li>
    void registerCompletedLevel(GameSession session, String playerName) throws IOException {
        var completedRun = progress.complete(session.level(), session.steps());
        if (completedRun.isPresent()) {
            // Kategória lezárult — high score mentés és megjelenítés.
            saveHighScore(completedRun.get(), playerName);
            return;
        }
        // Kategória még nincs lezárva — állapot kiírása.
        Difficulty difficulty = session.level().difficulty();
        output.println(difficulty.displayName() + " kategória: "
                + progress.completedCount(difficulty) + "/"
                + Difficulty.LEVELS_PER_DIFFICULTY + " pálya teljesítve.");
    }

     //Elmenti a lezárt kategória eredményét és megjeleníti a high score listát.
     //Kimenet:
     //Fejlécsor: "HIGH SCORE — [nehézség] kategória".</li>
     //Teljesítés üzenete: "6 pálya teljesítve! Pontszám: N".</li>
     //High score eredmény: új rekord vagy megmaradt a korábbi.</li>
     //Rangsor lista: a nehézség legjobb eredményei.</li>

    private void saveHighScore(DifficultyProgress.CompletedRun completedRun, String playerName)
            throws IOException {
        output.println();
        output.println("HIGH SCORE — " + completedRun.difficulty().displayName()
                + " kategória");
        output.println(Difficulty.LEVELS_PER_DIFFICULTY
                + " pálya teljesítve! Pontszám: " + completedRun.score());
        // HighScore rekord létrehozása és mentése/megjelenítése.
        HighScore candidate = new HighScore(completedRun.difficulty(), playerName,
                completedRun.score());
        printHighScoreResult(candidate);
    }

    //Megpróbálja elmenteni a high score-t, és megjeleníti az eredményt.
    //Ha új rekord: "Új kategóriarekord!" + rangsor lista.</li>
    //Ha nem: "A korábbi kategóriarekord megmaradt." + rangsor lista.</li>
    //A rangsor listát mindig megjeleníti, hogy a játékos lássa a korábbi eredményeket is —
    //függetlenül attól, hogy új rekordot ért-e el.
    private void printHighScoreResult(HighScore candidate) throws IOException {
        if (highScoreStore.recordIfBest(candidate)) {
            output.println("Új kategóriarekord!");
        } else {
            output.println("A korábbi kategóriarekord megmaradt.");
        }
        // Rangsor megjelenítése — a játékos látja a korábbi eredményeket is.
        output.println("Legjobb " + candidate.difficulty().displayName() + " eredmények:");
        for (HighScore highScore : highScoreStore.ranking(candidate.difficulty())) {
            output.printf("%s — %d pont%n", highScore.playerName(), highScore.score());
        }
    }
}
