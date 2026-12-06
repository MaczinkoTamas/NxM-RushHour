package nye.progtech.model;

import nye.progtech.persistence.GameSaveStore;
import nye.progtech.service.GameSession;
import nye.progtech.persistence.LevelLoader;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GameSaveStoreTest {
    @TempDir
    Path temporaryDirectory;

    // A mentés neve kis- és nagybetűtől független; azonos név mentése felülírja az előzőt.
    @Test
    void replacesFindsDeletesAndLoadsNamedSaves() throws IOException {
        GameSaveStore store = new GameSaveStore(temporaryDirectory.resolve("saves.xml"));

        assertTrue(store.loadAll().isEmpty());
        GameSession session = new GameSession(LevelLoader.loadLevel(1));
        store.saveSession(session, "Első állás");
        GameSave updatedSave = new GameSave(
                "Első állás", 1, 4, session.save("temporary").vehiclePositions());
        store.save(updatedSave);

        assertEquals(1, store.loadAll().size());
        assertEquals(4, store.find("első állás").orElseThrow().steps());
        assertEquals(4, store.loadSession("Első állás").steps());
        assertThrows(IOException.class, () -> store.loadSession("missing"));
        store.delete("ELSŐ ÁLLÁS");
        assertTrue(store.loadAll().isEmpty());
        assertThrows(IOException.class, () -> store.delete("missing"));
    }

    // A gyökérelem csak <saves> lehet.
    @Test
    void rejectsWrongRootElement() throws IOException {
        Path file = temporaryDirectory.resolve("invalid.xml");
        GameSaveStore store = new GameSaveStore(file);

        Files.writeString(file, "<wrong/>");
        assertThrows(IOException.class, store::loadAll);
    }

    // Az azonosító- és lépésszám attribútumoknak egész számnak kell lenniük.
    @Test
    void rejectsInvalidIntegerAttributes() throws IOException {
        GameSaveStore store = storeWithXml(
                "<saves><save name=\"x\" levelId=\"bad\" steps=\"0\"/></saves>");
        assertThrows(IOException.class, store::loadAll);
    }

    // Csak ismert elemek engedélyezettek, járműpozíció csak mentésen belül állhat.
    @Test
    void rejectsUnexpectedElementsAndVehiclesOutsideSaves() throws IOException {
        GameSaveStore unexpected = storeWithXml("<saves><unexpected/></saves>");
        assertThrows(IOException.class, unexpected::loadAll);

        GameSaveStore misplacedVehicle = storeWithXml(
                "<saves><vehicle id=\"RR\" row=\"0\" column=\"0\"/></saves>");
        assertThrows(IOException.class, misplacedVehicle::loadAll);
    }

    // Egy mentés nem tartalmazhat egy másik mentést.
    @Test
    void rejectsNestedSaves() throws IOException {
        GameSaveStore nested = storeWithXml("<saves><save name=\"x\" levelId=\"1\" steps=\"0\">"
                + "<save name=\"nested\" levelId=\"1\" steps=\"0\"/></save></saves>");
        assertThrows(IOException.class, nested::loadAll);
    }

    // A mentésnevek nagybetűzéstől függetlenül egyediek.
    @Test
    void rejectsDuplicateSaveNamesRegardlessOfCase() throws IOException {
        GameSaveStore duplicateNames = storeWithXml(
                "<saves><save name=\"x\" levelId=\"1\" steps=\"0\"/>"
                        + "<save name=\"X\" levelId=\"1\" steps=\"0\"/></saves>");
        assertThrows(IOException.class, duplicateNames::loadAll);
    }

    // A befejezetlen XML-dokumentum nem tölthető be.
    @Test
    void rejectsIncompleteSaveDocuments() throws IOException {
        GameSaveStore incomplete = storeWithXml("<saves>");
        assertThrows(IOException.class, incomplete::loadAll);
    }

    // A mentett járműpozíciók körbeíródnak: a loadAll ugyanazokat a
    // VehiclePosition adatokat adja vissza, mint amiket a GameSession.save
    // a pillanatképpel együtt tárolt.
    @Test
    void roundTripsVehiclePositionsThroughXml() throws IOException {
        GameSaveStore store = new GameSaveStore(temporaryDirectory.resolve("roundtrip.xml"));
        GameSession session = new GameSession(LevelLoader.loadLevel(1));
        GameSave save = session.save("körbeírás");
        store.save(save);

        GameSave loaded = store.loadAll().getFirst();

        assertEquals(save.name(), loaded.name());
        assertEquals(save.levelId(), loaded.levelId());
        assertEquals(save.steps(), loaded.steps());
        assertEquals(save.vehiclePositions(), loaded.vehiclePositions());
        assertEquals(save.vehiclePositions().size(), loaded.vehiclePositions().size());
    }

    // Legfeljebb 6 mentés tárolható; a hetedik új név IOExceptiont vált ki.
    @Test
    void rejectsMoreThanSixSaves() throws IOException {
        GameSaveStore store = new GameSaveStore(temporaryDirectory.resolve("limited.xml"));

        for (int index = 1; index <= 6; index++) {
            store.save(new GameSave("mentés" + index, 1, index, List.of()));
        }
        assertEquals(6, store.loadAll().size());

        assertThrows(IOException.class,
                () -> store.save(new GameSave("hetedik", 1, 7, List.of())));
        // A meglévő mentés felülírása továbbra is engedélyezett a limit mellett is.
        store.save(new GameSave("mentés1", 1, 99, List.of()));
        assertEquals(99, store.find("mentés1").orElseThrow().steps());
    }

    // A kötelező attribútumok (name, levelId, steps) nem maradhatnak ki,
    // és üres sem lehet a nevük.
    @Test
    void rejectsMissingOrBlankRequiredAttributes() throws IOException {
        assertThrows(IOException.class, () -> storeWithXml(
                "<saves><save levelId=\"1\" steps=\"0\"/></saves>").loadAll());
        assertThrows(IOException.class, () -> storeWithXml(
                "<saves><save name=\"\" levelId=\"1\" steps=\"0\"/></saves>").loadAll());
        assertThrows(IOException.class, () -> storeWithXml(
                "<saves><save name=\"x\" steps=\"0\"/></saves>").loadAll());
        assertThrows(IOException.class, () -> storeWithXml(
                "<saves><save name=\"x\" levelId=\"1\"/></saves>").loadAll());
    }

    // A jármű pozíciói is a GameSave szabályai szerint érvényesek kell legyenek:
    // negativ sor/oszlop vagy üres járműazonosító esetén IOException.
    @Test
    void rejectsInvalidVehiclePositionsInXml() throws IOException {
        assertThrows(IOException.class, () -> storeWithXml(
                "<saves><save name=\"x\" levelId=\"1\" steps=\"0\">"
                        + "<vehicle id=\"RR\" row=\"-1\" column=\"0\"/>"
                        + "</save></saves>").loadAll());
        assertThrows(IOException.class, () -> storeWithXml(
                "<saves><save name=\"x\" levelId=\"1\" steps=\"0\">"
                        + "<vehicle id=\"\" row=\"0\" column=\"0\"/>"
                        + "</save></saves>").loadAll());
        assertThrows(IOException.class, () -> storeWithXml(
                "<saves><save name=\"x\" levelId=\"1\" steps=\"0\">"
                        + "<vehicle row=\"0\" column=\"0\"/>"
                        + "</save></saves>").loadAll());
    }

    // A külső entitások (XXE) nem értelmezhetők: a DTD-ben definiált
    // hivatkozás a mentés attribútumában feloldhatatlan marad, így a
    // dokumentum hibásként elutasításra kerül.
    @Test
    void rejectsUnresolvedExternalEntityReferences() throws IOException {
        GameSaveStore store = storeWithXml(
                "<!DOCTYPE saves [<!ENTITY xxe SYSTEM \"file:///etc/passwd\">]>"
                        + "<saves><save name=\"&xxe;\" levelId=\"1\" steps=\"0\"/></saves>");
        assertThrows(IOException.class, store::loadAll);
    }

    // A nem pozitív mezőkkel (levelId, steps) rendelkező mentés betöltése is hibás.
    @Test
    void rejectsNonPositiveLevelIdAndNegativeSteps() throws IOException {
        assertThrows(IOException.class, () -> storeWithXml(
                "<saves><save name=\"x\" levelId=\"0\" steps=\"0\"/></saves>").loadAll());
        assertThrows(IOException.class, () -> storeWithXml(
                "<saves><save name=\"x\" levelId=\"1\" steps=\"-1\"/></saves>").loadAll());
    }

    private GameSaveStore storeWithXml(String xml) throws IOException {
        Path file = temporaryDirectory.resolve("invalid.xml");
        Files.writeString(file, xml);
        return new GameSaveStore(file);
    }
}
