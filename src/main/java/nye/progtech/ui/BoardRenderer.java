package nye.progtech.ui;

import nye.progtech.service.GameSession;
import nye.progtech.model.map.Level;
import nye.progtech.model.map.Obstacles;
import nye.progtech.model.map.ExitSide;
import nye.progtech.model.map.Orientation;
import nye.progtech.model.map.TargetGoal;
import nye.progtech.model.map.TargetOwner;
import nye.progtech.model.map.Vehicle;

import java.io.PrintStream;
import java.util.List;

// A GameSession aktuális állapotát szöveges, ASCII-táblázatos formában
// írja ki a konzolra: a pálya, a járművek, az akadályok és a célkijáratok
// pozícióit. Csomagprivát — csak a ui csomag (GameCommandHandler,
// ConsoleGame) hívhatja a körprinteléshez.

final class BoardRenderer {
    private BoardRenderer() {
    }

    // Kinyomtatja a teljes pályaábrázolást: fejléc (név, nehézség, lépésszám,
    // céljárművek), oszlopcímkék, a tábla sorai, a kijáratok és a jelmagyarázat.
    static void print(GameSession session, PrintStream output) {
        Level level = session.level();
        List<Vehicle> vehicles = session.vehicles();
        List<Obstacles.Cell> obstacles = level.obstacles().cells();
        // Mindkét játékos célját lekérjük a kijárat-pozíciók megjelenítéséhez.
        TargetGoal humanGoal = level.targetGoal(TargetOwner.HUMAN);
        TargetGoal aiGoal = level.targetGoal(TargetOwner.AI);
        output.println();
        output.println(level.name() + " — " + level.difficulty().displayName()
                + " — lépések: " + session.steps());
        output.println("Céljárművek: emberi " + level.targetFor(TargetOwner.HUMAN).marker()
                + ", AI " + level.targetFor(TargetOwner.AI).marker());
        printColumnLabels(level, output);
        // A vízszintes elválasztóvonal a tábla tetején és minden sor után.
        String border = "        +" + "---+".repeat(level.columnCount());
        output.println("         U (fel)");
        output.println(border);
        for (int row = 0; row < level.rowCount(); row++) {
            // A felhasználói rank lentől felfelé számol, a sorindex felülről.
            int rank = level.rowCount() - row;
            // A soron van-e emberi vagy AI kijárat a bal, illetve a jobb oldalon.
            boolean leftExit = isExitOnRow(humanGoal, ExitSide.LEFT, row, level.rowCount())
                    || isExitOnRow(aiGoal, ExitSide.LEFT, row, level.rowCount());
            boolean rightExit = isExitOnRow(humanGoal, ExitSide.RIGHT, row, level.rowCount())
                    || isExitOnRow(aiGoal, ExitSide.RIGHT, row, level.rowCount());
            // A középső sorban jelenik meg az L/R irányjelző a parancsokhoz.
            boolean directionRow = row == level.rowCount() / 2;
            output.print(directionRow ? "L " : "  ");
            output.printf("%2d ", rank);
            // A bal oldali kijárat cellája a tábla bal szélén "nyílik ki".
            output.print(leftExit ? "<-  " : "   |");
            for (int column = 0; column < level.columnCount(); column++) {
                output.printf(" %s ", cellAt(vehicles, obstacles, row, column));
                // A kijárat-cellában nincs függőleges elválasztóvonal: a
                // nyíl jelzi, hogy a jármű "kinyújthat" a táblán kívülre.
                boolean exitOpening = (rightExit && column == level.columnCount() - 1)
                        || (leftExit && column == 0);
                if (!exitOpening) {
                    output.print("|");
                }
            }
            // A sor végi részek: bal oldali nyíl+felirat, irányjelző, jobb oldali.
            if (leftExit) {
                output.print("  <- " + exitLabel(humanGoal, aiGoal, ExitSide.LEFT,
                        row, level.rowCount()));
            } else {
                output.print("   ");
            }
            if (directionRow) {
                output.print(" R");
            }
            if (rightExit) {
                output.print("  -> " + exitLabel(humanGoal, aiGoal, ExitSide.RIGHT,
                        row, level.rowCount()));
            }
            output.println();
            output.println(border);
        }
        output.println("         D (le)");
        printColumnLabels(level, output);
        output.println("Jelmagyarázat: színbetű = autó, # = akadály, nyilak = célkijáratok");
    }

    // Az oszlopok betűcímkéit (A, B, C, ...) nyomtatja a tábla fölé és alá.
    private static void printColumnLabels(Level level, PrintStream output) {
        output.print("          ");
        for (int column = 0; column < level.columnCount(); column++) {
            output.printf("%c   ", 'A' + column);
        }
        output.println();
    }

    // Megmondja, hogy az adott soron van-e a célkijárat a megadott oldalon.
    private static boolean isExitOnRow(
            TargetGoal goal, ExitSide side, int row, int rowCount
    ) {
        return goal.exitSide() == side
                && goal.exitCoordinate().rowIndex(rowCount) == row;
    }

    // A kijárat-feliratot választja ki: ha mindkét cél ugyanazon a soron
    // és oldalon van, közös feliratot ad; ha csak az AI-é, azt jelzi.
    private static String exitLabel(
            TargetGoal humanGoal,
            TargetGoal aiGoal,
            ExitSide side,
            int row,
            int rowCount
    ) {
        boolean humanExit = isExitOnRow(humanGoal, side, row, rowCount);
        boolean aiExit = isExitOnRow(aiGoal, side, row, rowCount);
        if (humanExit && aiExit) {
            return "kijárat (ember/AI)";
        }
        return aiExit ? "AI-kijárat" : "kijárat";
    }

    // Egyetlen cella tartalmát adja vissza: a jármű szín-markere, az
    // akadály "#" jele, vagy szóköz, ha üres.
    private static String cellAt(
            List<Vehicle> vehicles,
            List<Obstacles.Cell> obstacles,
            int row,
            int column
    ) {
        // A járművek azonosítása a marker-betűn keresztül történik.
        for (Vehicle vehicle : vehicles) {
            if (vehicle.occupies(row, column)) {
                return vehicle.marker();
            }
        }
        if (obstacles.contains(new Obstacles.Cell(row, column))) {
            return "#";
        }
        return " ";
    }
}
