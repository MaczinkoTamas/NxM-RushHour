package nye.progtech.service;

import nye.progtech.model.map.MoveResult;
import nye.progtech.model.map.Vehicle;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Random;

// A SINGLE_PLAYER mód automatikus ellenfele: a GameTurnManager az ember
// lépése után hívja meg. Véletlenszerűen választ egy járművet, majd
// a jogszerű lépései közül egyet; ha egyik járműnek sincs lépése, passzol.
// A Random injektálható, így a kiválasztás tesztben determinisztikussá tehető.

public final class RandomAiPlayer implements AiPlayer {
    private final Random random;

    // Alapértelmezett, nem determinisztikus véletlenforrás.
    public RandomAiPlayer() {
        this(new Random());
    }

    // Determinisztikus véletlenforrással (pl. new Random(seed) vagy mock) is
    // létrehozható a tesztelhetőség érdekében.
    public RandomAiPlayer(Random random) {
        this.random = Objects.requireNonNull(random, "random");
    }

    // A bot egy körét játssza le: visszaadja a kiválasztott lépést és az
    // eredményét, vagy üreset, ha a pálya lezárt/megnyert, vagy nincs
    // jogszerű lépés egyetlen járműnél sem.
    public Optional<AiMove> playTurn(GameSession session) {
        Objects.requireNonNull(session, "session");
        if (!session.isActive() || session.isWon()) {
            return Optional.empty();
        }
        // A járműlistát másoljuk, hogy a remove-val kiválasztott járművek
        // véletlenszerű sorrendben, mindegyik egyszer kerüljön sorra.
        List<Vehicle> remainingVehicles = new ArrayList<>(session.vehicles());
        while (!remainingVehicles.isEmpty()) {
            Vehicle vehicle = remainingVehicles.remove(random.nextInt(remainingVehicles.size()));
            List<GameSession.LegalMove> legalMoves = session.legalMoves(vehicle.id());
            if (legalMoves.isEmpty()) {
                // A jármű nem mozgatható; a következőre ugrunk.
                continue;
            }
            GameSession.LegalMove selected = legalMoves.get(random.nextInt(legalMoves.size()));
            return Optional.of(applyMove(session, selected));
        }
        return Optional.empty();
    }

    // A kiválasztott jogszerű lépést végrehajtja; a legalMoves() és a
    // moveSteps() közötti eltérés nem megengedett, ezért hiba esetén
    // IllegalStateException-t dob.
    private AiMove applyMove(GameSession session, GameSession.LegalMove move) {
        MoveResult result = session.moveSteps(move.vehicleId(), move.direction(), move.distance());
        if (!result.successful()) {
            throw new IllegalStateException("AI selected an illegal move: " + result.message());
        }
        return new AiMove(move, result);
    }
}
