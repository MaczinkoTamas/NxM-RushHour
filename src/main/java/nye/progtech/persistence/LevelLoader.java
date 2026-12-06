package nye.progtech.persistence;

import nye.progtech.model.mainmenu.settings.Difficulty;
import nye.progtech.model.map.ExitSide;
import nye.progtech.model.map.GridCoordinate;
import nye.progtech.model.map.Level;
import nye.progtech.model.map.Obstacles;
import nye.progtech.model.map.Orientation;
import nye.progtech.model.map.TargetOwner;
import nye.progtech.model.map.Vehicle;
import nye.progtech.model.map.VehicleColor;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.SAXException;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

// A pályákat a levels.xml-ből tölti be. A munkakönyvtár levels.xml-jét
// részesíti előnyben, utána a beépített erőforrást (/levels.xml); ha egyik
// sem olvasható, a beépített DefaultLevels tartalék-pályákkal tér vissza,
// hogy a játék hibás vagy hiányzó pályafájl esetén is el tudjon indulni.
//
// A betöltés szigorú: a gyökérelem kötelezően <levels>, minden pálya
// egyedi azonosítóval, névvel és pályakiosztással rendelkezik, és minden
// nehézségi szinthez pontosan Difficulty.LEVELS_PER_DIFFICULTY pálya
// tartozhat. Az XML-parse külső entitások és DTD nélkül fut (XXE védelem).

public final class LevelLoader {
    // A beépített pályafájl osztályútvonala a classpath-on.
    private static final String LEVELS_RESOURCE = "/levels.xml";
    private static final Logger LOGGER = LoggerFactory.getLogger(LevelLoader.class);

    private LevelLoader() {
    }

    // Betölti az összes pályát a szokásos prioritással:
    // 1) a munkakönyvtár levels.xml-je, ha létezik,
    // 2) a beépített /levels.xml erőforrás,
    // 3) bármely hiba esetén a DefaultLevels tartalék-pályái.
    public static List<Level> loadLevels() throws IOException {
        Path externalFile = Path.of("levels.xml");
        if (Files.exists(externalFile)) {
            // A külső fájl felülírhatja a beépített készletet.
            return loadLevelsOrDefault(externalFile);
        }
        try (InputStream input = LevelLoader.class.getResourceAsStream(LEVELS_RESOURCE)) {
            if (input == null) {
                // Az erőforrás hiányzik: ez már a legvégső tartalék.
                LOGGER.warn("Level resource not found; loading built-in default levels.");
                return DefaultLevels.create();
            }
            try {
                List<Level> levels = loadLevels(input);
                LOGGER.info("Loaded " + levels.size() + " levels from " + LEVELS_RESOURCE);
                return levels;
            } catch (IOException exception) {
                // Hibás beépített fájl: csendben a tartalékra váltunk.
                return useDefaultLevels(exception);
            }
        } catch (IOException exception) {
            return useDefaultLevels(exception);
        }
    }

    // Betölti a pályákat a megadott fájlból; olvasási vagy feldolgozási
    // hiba esetén a beépített alapértelmezett pályákkal tér vissza.
    public static List<Level> loadLevels(Path file) {
        return loadLevelsOrDefault(file);
    }

    private static List<Level> loadLevelsOrDefault(Path file) {
        try (InputStream input = Files.newInputStream(file)) {
            List<Level> levels = loadLevels(input);
            LOGGER.info("Loaded " + levels.size() + " levels from " + file);
            return levels;
        } catch (IOException exception) {
            return useDefaultLevels(exception);
        }
    }

    // A tartalék-pályákra vált, a hiba okát naplózva.
    private static List<Level> useDefaultLevels(IOException cause) {
        LOGGER.warn("Could not load level file; loading built-in default levels.", cause);
        return DefaultLevels.create();
    }

    // Az azonosító alapján keres egyetlen pályát a betöltött készletben.
    // A betöltés minden híváskor újra lefut — a szűrés a friss listán történik.
    public static Level loadLevel(int levelId) throws IOException {
        Level level = loadLevels().stream()
                .filter(candidate -> candidate.id() == levelId)
                .findFirst()
                .orElseThrow(() -> new IOException("Level not found: " + levelId));
        LOGGER.info("Selected level " + level.id() + ": " + level.name());
        return level;
    }

    // A teljes levels.xml dokumentumot feldolgozza. A lépések:
    // 1) biztonságos XML-factory, 2) gyökérelem-ellenőrzés (<levels>),
    // 3) a gyökér alapértelmezett rows/columns/exitSide attribútumai,
    // 4) minden <level> elem parse-ja és egyediség-ellenőrzése,
    // 5) nehézségenkénti pályaszám-ellenőrzés.
    public static List<Level> loadLevels(InputStream input) throws IOException {
        try {
            DocumentBuilderFactory factory = createSecureFactory();
            Document document = factory.newDocumentBuilder().parse(input);
            Element root = document.getDocumentElement();
            if (!"levels".equals(root.getTagName())) {
                throw new IOException("Expected <levels> as the document root");
            }

            // A gyökérattribútumok adják a pályák alapértelmezett méretét és kijáratát.
            int defaultRowCount = positiveInteger(root, "rows");
            int defaultColumnCount = positiveInteger(root, "columns");
            ExitSide defaultExitSide = ExitSide.valueOf(requiredAttribute(root, "exitSide"));
            List<Level> levels = new ArrayList<>();
            // Az ismétlődések kiszűrésére használt halmazok.
            Set<Integer> levelIds = new HashSet<>();
            Set<String> levelNames = new HashSet<>();
            Set<String> obstacleLayouts = new HashSet<>();
            Set<String> mapLayouts = new HashSet<>();
            // Nehézségenkénti pályaszámlálás az utolsó ellenőrzéshez.
            EnumMap<Difficulty, Integer> difficultyCounts = new EnumMap<>(Difficulty.class);

            // Egy fájlban nem lehet ismétlődő azonosító, név vagy pályakiosztás.
            for (Element levelElement : childElements(root, "level")) {
                Level level = parseLevel(
                        levelElement, defaultRowCount, defaultColumnCount, defaultExitSide);
                if (!levelIds.add(level.id())) {
                    throw new IOException("Duplicate level ID: " + level.id());
                }
                if (!levelNames.add(level.name())) {
                    throw new IOException("Duplicate level name: " + level.name());
                }
                // Az akadálykiosztást determinisztikus stringgé alakítjuk,
                // hogy a sorrendtől függetlenül hasonlíthassuk össze.
                String obstacleLayout = level.obstacles().cells().stream()
                        .sorted(java.util.Comparator.comparingInt(Obstacles.Cell::row)
                                .thenComparingInt(Obstacles.Cell::column))
                        .map(cell -> cell.row() + "," + cell.column())
                        .collect(java.util.stream.Collectors.joining(";"));
                if (!obstacleLayouts.add(obstacleLayout)) {
                    throw new IOException("Duplicate obstacle layout in level: " + level.name());
                }
                // A teljes pályakiosztás (járművek + akadályok) sem ismétlődhet.
                String vehicleLayout = level.vehicles().stream()
                        .sorted(java.util.Comparator.comparing(Vehicle::id))
                        .map(vehicle -> vehicle.id() + ":" + vehicle.row() + ","
                                + vehicle.column() + "," + vehicle.length() + ","
                                + vehicle.orientation())
                        .collect(java.util.stream.Collectors.joining(";"));
                if (!mapLayouts.add(vehicleLayout + "|" + obstacleLayout)) {
                    throw new IOException("Duplicate map layout in level: " + level.name());
                }
                difficultyCounts.merge(level.difficulty(), 1, Integer::sum);
                levels.add(level);
            }
            if (levels.isEmpty()) {
                throw new IOException("The levels document contains no levels");
            }

            // Minden nehézségi szinthez pontosan az előírt számú pálya kell.
            for (Difficulty difficulty : Difficulty.values()) {
                int count = difficultyCounts.getOrDefault(difficulty, 0);
                if (count != Difficulty.LEVELS_PER_DIFFICULTY) {
                    throw new IOException("Expected " + Difficulty.LEVELS_PER_DIFFICULTY
                            + " levels for " + difficulty.displayName() + ", found " + count);
                }
            }
            return List.copyOf(levels);
        } catch (IOException exception) {
            // Az IOExceptionokat (hiányzó attribútum, duplikált név stb.) naplózzuk.
            LOGGER.error("Could not read level XML", exception);
            throw exception;
        } catch (ParserConfigurationException | SAXException | IllegalArgumentException exception) {
            // Az XML-parse és a Level-validáció hibáit egységes IOException-né csomagoljuk.
            IOException ioException = new IOException(
                    "Could not read level XML: " + exception.getMessage(), exception);
            LOGGER.error("{}", ioException.getMessage(), ioException);
            throw ioException;
        }
    }

    // Az XML-parse-ot hajtja végre külső entitások és DTD nélkül (XXE védelem).
    // Enélkül egy rosszindulatú pályafájl külső fájlokat is beolvashatna.
    private static DocumentBuilderFactory createSecureFactory()
            throws ParserConfigurationException {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        // Ne engedje, hogy a pályafájl külső entitásokat vagy DTD-ket töltsön be.
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
        factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
        factory.setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false);
        factory.setXIncludeAware(false);
        factory.setExpandEntityReferences(false);
        factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
        factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
        return factory;
    }

    // Egy <level> XML-elemet alakít Level objektummá. A gyökér alapértelmezéseit
    // (rows/columns/exitSide) a pálya saját attribútumai felülírhatják.
    // A Level konstruktor további szabályokat is ellenőriz (járműszám,
    // átfedések, kijárat-pozíció).
    private static Level parseLevel(
            Element element,
            int defaultRowCount,
            int defaultColumnCount,
            ExitSide defaultExitSide
    ) throws IOException {
        int id = positiveInteger(element, "id");
        // A rows/columns/exitSide attribútumok opcionálisak: ha nincsenek,
        // a gyökérelem alapértelmezett értékei érvényesek.
        int rowCount = element.hasAttribute("rows")
                ? positiveInteger(element, "rows") : defaultRowCount;
        int columnCount = element.hasAttribute("columns")
                ? positiveInteger(element, "columns") : defaultColumnCount;
        String name = requiredAttribute(element, "name");
        Difficulty difficulty = Difficulty.valueOf(requiredAttribute(element, "difficulty"));
        ExitSide exitSide = element.hasAttribute("exitSide")
                ? ExitSide.valueOf(requiredAttribute(element, "exitSide")) : defaultExitSide;
        // A kijárat a kötelező <exit> elem coordinate attribútumából jön.
        GridCoordinate exitCoordinate = GridCoordinate.parse(
                requiredAttribute(requiredChild(element, "exit"), "coordinate"));

        // A járművek a kötelező <vehicles> elemből jönnek; a koordináta-jelölés
        // (pl. "F7") a GridCoordinate.parse-dal alakul a belső rács-indexekké.
        List<Vehicle> vehicles = new ArrayList<>();
        Element vehiclesElement = requiredChild(element, "vehicles");
        for (Element vehicleElement : childElements(vehiclesElement, "vehicle")) {
            GridCoordinate coordinate = GridCoordinate.parse(
                    requiredAttribute(vehicleElement, "coordinate"));
            String vehicleId = requiredAttribute(vehicleElement, "id");
            vehicles.add(new Vehicle(
                    vehicleId,
                    VehicleColor.fromMarker(vehicleId),
                    coordinate.rowIndex(rowCount),
                    coordinate.columnIndex(columnCount),
                    positiveInteger(vehicleElement, "length"),
                    Orientation.valueOf(requiredAttribute(vehicleElement, "orientation")),
                    parseTargetOwner(vehicleElement)
            ));
        }

        // Az akadályok a kötelező <obstacles> elemből jönnek, ugyanúgy
        // koordináta-jelölésen keresztül.
        List<Obstacles.Cell> obstacleCells = new ArrayList<>();
        Element obstaclesElement = requiredChild(element, "obstacles");
        for (Element obstacleElement : childElements(obstaclesElement, "obstacle")) {
            GridCoordinate coordinate = GridCoordinate.parse(
                    requiredAttribute(obstacleElement, "coordinate"));
            obstacleCells.add(new Obstacles.Cell(
                    coordinate.rowIndex(rowCount),
                    coordinate.columnIndex(columnCount)
            ));
        }

        // A Level konstruktor itt futtatja le az összes üzleti szabályt:
        // járműszám a nehézséghez, egyedi ID-k, céljárművek, átfedések,
        // kijárat-pozíció és akadályok érvényessége.
        return new Level(id, name, rowCount, columnCount, exitSide, exitCoordinate,
                difficulty, vehicles, new Obstacles(obstacleCells));
    }

    // Pontosan egy gyerek-elemet vár a szülőn belül, különben hibát jelez.
    private static Element requiredChild(Element parent, String name) throws IOException {
        List<Element> children = childElements(parent, name);
        if (children.size() != 1) {
            throw new IOException("Expected exactly one <" + name + "> element");
        }
        return children.get(0);
    }

    // Összegyűjti a szülő közvetlen gyerek-elemeit a megadott név alapján.
    // A nem-Element csomópontokat (szöveg, whitespace) kihagyja.
    private static List<Element> childElements(Element parent, String name) {
        List<Element> elements = new ArrayList<>();
        NodeList children = parent.getChildNodes();
        for (int index = 0; index < children.getLength(); index++) {
            Node child = children.item(index);
            if (child instanceof Element element && name.equals(element.getTagName())) {
                elements.add(element);
            }
        }
        return elements;
    }

    // Pozitív egész attribútumot olvas; a 0 és a negatív érték hibás.
    private static int positiveInteger(Element element, String attribute) throws IOException {
        int value = integer(element, attribute);
        if (value < 1) {
            throw new IOException("Attribute " + attribute + " must be positive");
        }
        return value;
    }

    // Egész számot olvas az attribútumból; hibás értéknél IOExceptiont jelez.
    private static int integer(Element element, String attribute) throws IOException {
        String value = requiredAttribute(element, attribute);
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException exception) {
            throw new IOException("Attribute " + attribute + " must be an integer", exception);
        }
    }

    // Kötelező, nem üres attribútumot olvas; hiányában IOExceptiont jelez.
    private static String requiredAttribute(Element element, String attribute) throws IOException {
        String value = element.getAttribute(attribute);
        if (value.isBlank()) {
            throw new IOException("Missing required attribute: " + attribute);
        }
        return value;
    }

    // A jármű target attribútumát TargetOwner-é alakítja:
    // hiányzó vagy "false" -> sima jármű (null),
    // "true" -> HUMAN, egyébként az enum neve (pl. "AI").
    private static TargetOwner parseTargetOwner(Element vehicleElement) throws IOException {
        String owner = vehicleElement.getAttribute("target");
        if (owner.isBlank() || "false".equalsIgnoreCase(owner)) {
            return null;
        }
        if ("true".equalsIgnoreCase(owner)) {
            return TargetOwner.HUMAN;
        }
        try {
            return TargetOwner.valueOf(owner.toUpperCase(java.util.Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            throw new IOException("Invalid target owner: " + owner, exception);
        }
    }
}
