package nye.progtech.ui;

import nye.progtech.model.mainmenu.settings.GameSettings;
import nye.progtech.persistence.GameSaveStore;
import nye.progtech.service.AiMove;
import nye.progtech.service.AiPlayer;
import nye.progtech.service.GameSession;
import nye.progtech.service.GameTurnManager;
import nye.progtech.model.map.TargetOwner;

import java.io.IOException;
import java.io.PrintStream;
import java.util.Scanner;

// Egy pálya lejátszását vezényli: a játékos-körök feldolgozását, a
// parancsértelmezést, a botlépéseket, a győzelem-üzenetet és a győzelem
// rögzítését. A ConsoleGame a pálya kiválasztása után delegates ide;
// a végeredményül kapott GameSession-ből a hívó dönti el a campaign
// highscore frissítését.
final class LevelRunner {
    private final Scanner input;
    private final PrintStream output;
    private final GameSaveStore saveStore;
    private final AiPlayer aiPlayer;
    private final PlayerRankingConsole playerRankingConsole;

    LevelRunner(Scanner input, PrintStream output, GameSaveStore saveStore,
            AiPlayer aiPlayer, PlayerRankingConsole playerRankingConsole) {
        this.input = input;
        this.output = output;
        this.saveStore = saveStore;
        this.aiPlayer = aiPlayer;
        this.playerRankingConsole = playerRankingConsole;
    }

    // Lefuttatja a játékot, és az első győzelemkor elmenti az eredményt.
    GameSession play(GameSession session, String playerName, GameSettings settings)
            throws IOException {
        // A körkezelés, a parancsértelmezés és a játékállapot különül el:
        // a GameTurnManager a sorrendet, a GameCommandHandler a parancsokat,
        // a GameLevelState a kör-állapotot (név, győzelem-flag-ek) kezeli.
        GameTurnManager turnManager = new GameTurnManager(settings, aiPlayer);
        GameCommandHandler commandHandler = new GameCommandHandler(
                output, saveStore, settings);
        GameLevelState state = new GameLevelState(playerName);
        // A győzelem rögzítése a kör elején is megtörténhet (pl. a pálya
        // már a kezdőállásban megoldott).
        state.winRecorded = recordWinIfNeeded(session, playerName, state.winRecorded);
        // A kezdőállást a első kör előtt kirajzoljuk, hogy a játékos
        // tábla nélkül ne kelljen parancsot írnia.
        renderBoardAndStatus(session, state);
        while (session.isActive() && input.hasNextLine()) {
            processTurn(session, turnManager, commandHandler, state);
            renderBoardAndStatus(session, state);
        }
        return session;
    }

    // Egyetlen játékos-kört dolgoz fel: kiírja a soros játékost, beolvassa
    // a parancsot, kezeli a győzelem-rögzítést, és a botmódban a bot
    // lépését is.
    private void processTurn(GameSession session, GameTurnManager turnManager,
            GameCommandHandler commandHandler, GameLevelState state) throws IOException {
        output.println(turnManager.currentPlayerLabel() + " következik.");
        printPrompt(gamePrompt(turnManager.currentPlayerLabel()));
        int stepsBeforeCommand = session.steps();
        commandHandler.handle(session, readLine().trim());
        state.winRecorded = recordWinIfNeeded(session, state.playerName, state.winRecorded);
        // A bot csak akkor lép, ha az emberi lépés sikerült (a lépésszám nőtt).
        var aiMove = turnManager.completeHumanTurn(
                session, session.steps() > stepsBeforeCommand);
        if (aiMove.isPresent()) {
            printAiMove(aiMove.orElseThrow());
        }
        if (!session.isWon()) {
            state.winAnnounced = false;
        }
    }

    // A tábla kirajzolása és az állapotüzenet a kör végén.
    private void renderBoardAndStatus(GameSession session, GameLevelState state) {
        BoardRenderer.print(session, output);
        if (session.isWon()) {
            announceWin(session, state);
            output.println("A pályaválasztóhoz: következő; visszavonás: visszavon; kilépés: b.");
        } else {
            output.println("Írd be: segítség — irányítás és parancsok");
        }
    }

    // A győzelmi üzenet csak egyszer hangzik el (a state.winAnnounced-gel).
    private void announceWin(GameSession session, GameLevelState state) {
        if (!state.winAnnounced) {
            output.println(session.winner() == TargetOwner.HUMAN
                    ? "Gratulálok, megoldottad a pályát!"
                    : "Az AI nyerte a játékot.");
            state.winAnnounced = true;
        }
    }

    // Egy játékkör állapotát követő segítő osztály.
    private static class GameLevelState {
        String playerName;
        boolean winAnnounced = false;
        boolean winRecorded = false;

        GameLevelState(String playerName) {
            this.playerName = playerName;
        }
    }

    // Egyszer rögzíti a győzelmet, és jelzi, hogy ez már megtörtént-e.
    private boolean recordWinIfNeeded(
            GameSession session,
            String playerName,
            boolean winAlreadyRecorded
    ) {
        if (!session.isWon() || session.winner() != TargetOwner.HUMAN
                || winAlreadyRecorded) {
            return winAlreadyRecorded;
        }
        if (playerRankingConsole.recordWin(playerName)) {
            output.println("Győzelem rögzítve: " + playerName);
        }
        return true;
    }

    // A bot lépésének kiírása a járműazonosítóval, iránnyal és az eredménnyel.
    private void printAiMove(AiMove aiMove) {
        output.println("AI-lépés (" + aiMove.move().vehicleId() + " "
                + aiMove.move().direction() + "): " + aiMove.result().message());
    }

    // A kör elején megjelenő prompt a soros játékos nevével.
    private String gamePrompt(String currentPlayer) {
        return "Parancs (" + currentPlayer + " / segítség / Enter): ";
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
