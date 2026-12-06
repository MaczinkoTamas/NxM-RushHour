package nye.progtech.ui;

import nye.progtech.model.GameSave;
import nye.progtech.model.mainmenu.settings.Difficulty;
import nye.progtech.model.map.Level;
import nye.progtech.model.map.TargetOwner;
import nye.progtech.persistence.GameSaveStore;
import nye.progtech.persistence.highscore.HighScoreStore;
import nye.progtech.persistence.ranking.JdbcPlayerWinRepository;
import nye.progtech.persistence.ranking.PlayerWinRepository;
import nye.progtech.service.GameSession;
import nye.progtech.service.RandomAiPlayer;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import java.util.Scanner;

// Az alkalmazás composition root-ja és a fő ciklus: a konzolos felületet
// itt kapcsoljuk össze a perzisztenciával (mentések, ranglista, highscore,
// játékosgyőzelmek) és a játéklogikával (GameSession, LevelRunner).
// A run() a főmenü loopja; a pálya lejátszását a LevelRunner végzi.
//
// A függőségek injektálhatók a csomagprivát konstruktoron keresztül,
// így a ConsoleGameTest a GameSaveStore/HighScoreStore/RandomAiPlayer/
// PlayerWinRepository mock-olásával teljesen vezérelhető.

public final class ConsoleGame {
    // A "vissza" parancs karaktere a menükben.
    private static final String BACK_COMMAND = "b";

    private final Scanner input;
    private final PrintStream output;
    private final GameSaveStore saveStore;
    private final CampaignHighScore campaignHighScore;
    private final PlayerRankingConsole playerRankingConsole;
    // A pálya lejátszását vezénylő collaborator (körök, parancsok, győzelem).
    private final LevelRunner levelRunner;
    private final List<Level> levels;
    // A főmenü állapota: a beállítások menüben módosított GameSettings itt él.
    private MainMenu mainMenu;

    // A "valódi" konstruktor: a saveFile mellé rendereli a highscore- és
    // a játékosgyőzelmi adatbázis útvonalait, és a RandomAiPlayer-t.
    public ConsoleGame(
            Scanner input,
            PrintStream output,
            Path saveFile,
            List<Level> levels
    ) {
        this(input, output, new GameSaveStore(saveFile),
                new HighScoreStore(saveFile.resolveSibling("highscores.xml")),
                new RandomAiPlayer(), new JdbcPlayerWinRepository(saveFile.resolveSibling("players")),
                levels);
    }

    // A tesztelhető konstruktor: minden külső függőség injektálható.
    ConsoleGame(
            Scanner input,
            PrintStream output,
            GameSaveStore saveStore,
            HighScoreStore highScoreStore,
            RandomAiPlayer aiPlayer,
            PlayerWinRepository playerWinRepository,
            List<Level> levels
    ) {
        this.input = Objects.requireNonNull(input, "input");
        this.output = Objects.requireNonNull(output, "output");
        this.saveStore = Objects.requireNonNull(saveStore, "saveStore");
        this.campaignHighScore = new CampaignHighScore(output,
                Objects.requireNonNull(highScoreStore, "highScoreStore"));
        this.mainMenu = new MainMenu();
        this.playerRankingConsole = new PlayerRankingConsole(
                output, Objects.requireNonNull(playerWinRepository, "playerWinRepository"));
        this.levelRunner = new LevelRunner(input, output, saveStore,
                Objects.requireNonNull(aiPlayer, "aiPlayer"), playerRankingConsole);
        this.levels = List.copyOf(Objects.requireNonNull(levels, "levels"));
    }

    // A főmenü loopja: a menüpontokat sorban kiírja, a választást a
    // readLine()-nal olvassa be, és a megfelelő privát metódusba delegál.
    // Az "5" (Exit) vagy a bemenet elfogyása (EOF) zárja a ciklust.
    public void run() throws IOException {
        output.println("Üdvözöljük a NxM-RushHour játékban!");
        output.println();
        boolean running = true;
        while (running && input.hasNextLine()) {
            printMainMenu();
            String choice = readLine().trim();
            switch (choice) {
                case "1" -> openPlayMenu();
                case "2" -> loadSavedGame();
                case "3" -> openSettingsMenu();
                case "4" -> showRanking();
                case "5" -> running = false;
                default -> output.println("Érvénytelen menüpont.");
            }
        }
        output.println("Viszlát!");
    }

    // A főmenü szövegének kiírása a sorszámokkal.
    private void printMainMenu() {
        output.println();
        output.println(mainMenu.title());
        for (int index = 0; index < mainMenu.options().size(); index++) {
            output.printf("%d. %s%n", index + 1, mainMenu.options().get(index));
        }
        printPrompt("Választás (szám + Enter): ");
    }

    // A pályaválasztó: először a nehézséget kérdezi, majd a kiválasztott
    // nehézséghez tartozó pályákat listázza. A "b" a főmenübe visz vissza.
    private void openPlayMenu() throws IOException {
        PlayMenu playMenu = mainMenu.openPlayMenu(levels);
        while (input.hasNextLine()) {
            printDifficulties(playMenu);
            String choice = readLine().trim();
            if (BACK_COMMAND.equalsIgnoreCase(choice)) {
                return;
            }
            Difficulty difficulty = parseDifficulty(choice);
            if (difficulty == null) {
                output.println("Érvénytelen nehézségi szint.");
                continue;
            }
            playMenu = playMenu.selectDifficulty(difficulty);
            chooseLevel(playMenu);
            return;
        }
    }

    // A nehézségi szintek listázása a PlayMenu difficulties() listájából.
    private void printDifficulties(PlayMenu playMenu) {
        output.println("Nehézségi szint:");
        for (int index = 0; index < playMenu.difficulties().size(); index++) {
            Difficulty difficulty = playMenu.difficulties().get(index);
            output.printf("%d. %s%n", index + 1, difficulty.displayName());
        }
        output.println("b. Vissza");
        printPrompt("Választás (szám + Enter): ");
    }

    // A sorszámból Difficulty-t származtat; hibás bemenetre null-t ad.
    private Difficulty parseDifficulty(String choice) {
        try {
            int index = Integer.parseInt(choice) - 1;
            return Difficulty.values()[index];
        } catch (NumberFormatException | IndexOutOfBoundsException exception) {
            return null;
        }
    }

    // Megmutatja a pályákat, bekéri a választást, majd elindítja a játékot.
    private void chooseLevel(PlayMenu playMenu) throws IOException {
        while (input.hasNextLine()) {
            printLevels(playMenu);
            String choice = readLine().trim();
            if (BACK_COMMAND.equalsIgnoreCase(choice)) {
                return;
            }
            try {
                int index = Integer.parseInt(choice) - 1;
                if (index < 0 || index >= playMenu.difficultyLevels().size()) {
                    output.println("Nincs ilyen sorszámú pálya.");
                    continue;
                }
                Level level = playMenu.difficultyLevels().get(index);
                String playerName = askPlayerName();
                GameSession session = levelRunner.play(new GameSession(level),
                        playerName, mainMenu.settings());
                // A campaign highscore-t csak emberi győzelemkor frissítjük.
                if (session.winner() == TargetOwner.HUMAN) {
                    campaignHighScore.registerCompletedLevel(session, playerName);
                }
            } catch (NumberFormatException exception) {
                output.println("Adj meg egy pályasorszámot vagy b-t a visszalépéshez.");
            }
        }
    }

    // A kiválasztott nehézséghez tartozó pályák listázása sorszámokkal.
    private void printLevels(PlayMenu playMenu) {
        output.println();
        output.println(playMenu.selectedDifficulty().displayName() + " pályái:");
        List<Level> levels = playMenu.difficultyLevels();
        for (int index = 0; index < levels.size(); index++) {
            Level level = levels.get(index);
            output.printf("%d. %s%n", index + 1, level.name());
        }
        output.println("b. Vissza");
        printPrompt("Pálya kiválasztása (szám + Enter): ");
    }

    // A beállítások menü: nehézség és játékmód váltása. A változtatások
    // a mainMenu.withSettings() úton keresztül érvényesülnek, így a
    // playLevel() mindig az aktuális beállításokkal indul.
    private void openSettingsMenu() throws IOException {
        SettingsMenu settingsMenu = mainMenu.openSettingsMenu(levels);
        while (input.hasNextLine()) {
            output.println("Nehézségi szint beállítása:");
            for (int index = 0; index < settingsMenu.difficulties().size(); index++) {
                Difficulty difficulty = settingsMenu.difficulties().get(index);
                String selected = difficulty == settingsMenu.selectedDifficulty() ? " (aktuális)" : "";
                output.printf("%d. %s%s%n", index + 1, difficulty.displayName(), selected);
            }
            printSettingsLevels(settingsMenu);
            output.println("Játékmód: " + settingsMenu.settings().gameMode().displayName());
            output.println("m. Egyszemélyes / kétszemélyes váltása");
            output.println("b. Vissza");
            printPrompt("Választás (szám + Enter): ");

            String choice = readLine().trim();
            if (BACK_COMMAND.equalsIgnoreCase(choice)) {
                return;
            }
            if ("m".equalsIgnoreCase(choice)) {
                settingsMenu = settingsMenu.toggleGameMode();
                mainMenu = mainMenu.withSettings(settingsMenu);
                output.println("Játékmód beállítva: "
                        + settingsMenu.settings().gameMode().displayName());
                continue;
            }
            Difficulty difficulty = parseDifficulty(choice);
            if (difficulty == null) {
                output.println("Érvénytelen nehézségi szint.");
                continue;
            }
            settingsMenu = settingsMenu.selectDifficulty(difficulty);
            mainMenu = mainMenu.withSettings(settingsMenu);
            output.println("Beállítás mentve.");
        }
    }

    // A kiválasztott nehézséghez tartozó pályák listázása a beállításokban.
    private void printSettingsLevels(SettingsMenu settingsMenu) {
        output.println(settingsMenu.selectedDifficulty().displayName() + " pályái:");
        for (int index = 0; index < settingsMenu.levelNames().size(); index++) {
            output.printf("%d. %s%n", index + 1, settingsMenu.levelNames().get(index));
        }
    }

    // A mentések listázása és betöltése: a kiválasztott mentéshez tartozó
    // GameSession-t a GameSaveStore.loadSession() állítja vissza.
    private void loadSavedGame() throws IOException {
        List<GameSave> saves = saveStore.loadAll();
        if (saves.isEmpty()) {
            output.println("Nincs betölthető mentés.");
            return;
        }
        output.println("Mentések:");
        for (int index = 0; index < saves.size(); index++) {
            output.printf("%d. %s%n", index + 1, saves.get(index).name());
        }
        output.println("b. Vissza");
        printPrompt("Betöltendő mentés (szám + Enter): ");
        if (!input.hasNextLine()) {
            return;
        }
        String choice = readLine().trim();
        if (BACK_COMMAND.equalsIgnoreCase(choice)) {
            return;
        }
        try {
            int index = Integer.parseInt(choice) - 1;
            if (index < 0 || index >= saves.size()) {
                output.println("Nincs ilyen sorszámú mentés.");
                return;
            }
            String playerName = askPlayerName();
            GameSession session = levelRunner.play(
                    saveStore.loadSession(saves.get(index).name()), playerName,
                    mainMenu.settings());
            // A campaign highscore-t itt is csak emberi győzelemkor frissítjük.
            if (session.winner() == TargetOwner.HUMAN) {
                campaignHighScore.registerCompletedLevel(session, playerName);
            }
        } catch (NumberFormatException exception) {
            output.println("Érvénytelen mentéssorszám.");
        }
    }

    // Nevet kér a játékhoz; üres válasz esetén alapértelmezett nevet használ.
    private String askPlayerName() {
        while (input.hasNextLine()) {
            output.print("J\u00E1t\u00E9kos neve (legfeljebb 255 karakter): ");
            output.flush();
            String name = readLine().trim();
            if (name.isBlank()) {
                return "J\u00E1t\u00E9kos";
            }
            if (name.length() <= 255) {
                return name;
            }
            output.println("A név legfeljebb 255 karakter lehet.");
        }
        return "J\u00E1t\u00E9kos";
    }

    // Megjeleníti az adatbázisban tárolt játékosokat győzelmeik száma szerint.
    private void showRanking() {
        playerRankingConsole.showRanking();
    }

    // A prompt kiírása azonnali flush-sal, hogy a bekérés előtt megjelenjen.
    private void printPrompt(String prompt) {
        output.print(prompt);
        output.flush();
    }

    // A bemeneti sor beolvasása és a vissza-visszaírás a konzolra.
    private String readLine() {
        String line = input.nextLine();
        output.println();
        return line;
    }
}
