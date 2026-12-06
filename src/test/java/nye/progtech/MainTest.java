package nye.progtech;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertTrue;

class MainTest {
    // A belépési pontot rövid bemenettel futtatja, majd ellenőrzi a főmenü megjelenését.
    @Test
    void printsMainMenuOptions() throws IOException {
        var originalIn = System.in;
        PrintStream originalOut = System.out;
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        System.setIn(new ByteArrayInputStream("4\n".getBytes(StandardCharsets.UTF_8)));
        try (PrintStream capturedOut = new PrintStream(output, true, StandardCharsets.UTF_8)) {
            System.setOut(capturedOut);
            Main.main(new String[0]);
        } finally {
            // A teszt után visszaállítjuk a globális streameket, hogy más teszteket ne befolyásoljunk.
            System.setIn(originalIn);
            System.setOut(originalOut);
        }

        String text = output.toString(StandardCharsets.UTF_8);
        assertTrue(text.contains("Főmenü"));
        assertTrue(Stream.of("Játék", "Mentés betöltése", "Beállítások", "Kilépés")
                .allMatch(text::contains));
    }
}
