package nye.progtech.ui;

import nye.progtech.model.mainmenu.settings.GameSettings;
import nye.progtech.model.map.MoveResult;
import nye.progtech.persistence.GameSaveStore;
import nye.progtech.service.GameSession;

import java.io.IOException;
import java.io.PrintStream;
import java.util.Locale;
import java.util.Objects;

// A beírt parancsokat a GameSession hívásaira fordítja: a ConsoleGame
// minden körben a processTurn-on keresztül a handle()-t hívja meg.
// A parancsnév angol és magyar változatban is elfogadott; a súgó
// (GameHelp) a játékmódot is figyelembe veszi.

final class GameCommandHandler implements CommandHandler {
    private final PrintStream output;
    private final GameSaveStore saveStore;
    private final GameSettings settings;

    GameCommandHandler(PrintStream output, GameSaveStore saveStore, GameSettings settings) {
        this.output = Objects.requireNonNull(output, "output");
        this.saveStore = Objects.requireNonNull(saveStore, "saveStore");
        this.settings = Objects.requireNonNull(settings, "settings");
    }

    // A beírt parancs feldolgozása: üres bemenetre semmit nem csinál,
    // a parancsnevet kisbetűsre hozza, és a switch-cel irányítja a
    // megfelelő privát metódushoz.
    public void handle(GameSession session, String command) throws IOException {
        if (command.isBlank()) {
            // Az üres Enter a körben „üres lépés" — a ConsoleGame ettől
            // függetlenül folytatja a játékmenetet.
            return;
        }
        // A parancsot legfeljebb 3 részre daraboljuk: név + 2 argumentum.
        String[] parts = command.split("\\s+", 3);
        switch (parts[0].toLowerCase(Locale.ROOT)) {
            case "b", "back", "exit", "next", "kilépés", "következő" -> session.leaveLevel();
            case "help", "h", "?", "segítség", "súgó" -> GameHelp.print(settings.gameMode(), output);
            case "move", "mozgat" -> moveVehicle(session, parts);
            case "undo", "visszavon" -> undoMoves(session, parts);
            case "save", "mentés" -> saveGame(session, command);
            default -> output.println("Ismeretlen parancs.");
        }
    }

    // A move <autóazonosító> <célkoordináta> parancs feldolgozása;
    // a rossz argumentumszám esetén használati útmutatást ad.
    private void moveVehicle(GameSession session, String[] parts) {
        if (parts.length != 3) {
            output.println("Használat: mozgat <autóazonosító> <célkoordináta>");
            return;
        }
        printMoveResult(session.move(parts[1], parts[2]));
    }

    // A MoveResult üzenetének kiírása a konzolra.
    private void printMoveResult(MoveResult result) {
        output.println(result.message());
    }

    // Az undo [n] parancs: alapértelmezés szerint 1 mezőlépést von vissza;
    // a hibákat (túl sok, győzelem után, érvénytelen szám) elkapja és kiírja.
    private void undoMoves(GameSession session, String[] parts) {
        try {
            int count = parts.length == 1 ? 1 : Integer.parseInt(parts[1]);
            session.undo(count);
            output.println(count + " lépés visszavonva.");
        } catch (IllegalArgumentException | IllegalStateException exception) {
            output.println(exception.getMessage());
        }
    }

    // A mentés <név> parancs: a teljes command-ot kapja (nem a parts-ot),
    // mert a mentés neve szóközöket is tartalmazhat — a név a parancsszó
    // utáni substring-ből jön, így bármelyik aliasz hossza működik.
    // A pillanatképet a GameSaveStore menti.
    private void saveGame(GameSession session, String command) throws IOException {
        String name = command.replaceFirst("^\\S+\\s*", "").trim();
        if (name.isBlank()) {
            output.println("Használat: mentés <név>");
            return;
        }
        saveStore.saveSession(session, name);
        output.println("Játékállás elmentve: " + name);
    }
}
