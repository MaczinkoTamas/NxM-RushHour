package nye.progtech.model.map;

// Egy járműmozgatás kimenetelét leíró immutable értékobjektum.
// A GameSession hozza létre a move/moveSteps hívások eredményeként.

public record MoveResult(
        // Igaz, ha a jármű a kért pozícióig elmozdult.
        boolean successful,
        // A ténylegesen megtett lépések száma; sikertelenség esetén is
        // lehet pozitív, ha a jármű részlegesen mozgott (pl. ütközés előtt megállt).
        int movedSteps,
        // Az eredmény emberi olvasásra szánt magyarázata a konzolüzenethez.
        String message
) {
}
