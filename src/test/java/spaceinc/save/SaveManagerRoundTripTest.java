package spaceinc.save;

import spaceinc.game.GameLoader;
import spaceinc.game.GameState;
import spaceinc.testsupport.PersistenceFiles;
import spaceinc.testsupport.TestGames;
import spaceinc.testsupport.TestSandbox;

import com.google.protobuf.Descriptors.Descriptor;
import com.google.protobuf.Descriptors.FieldDescriptor;
import com.google.protobuf.Message;
import org.joml.Vector3f;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import spaceinc.proto.SaveGame;

import java.io.IOException;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

/**
 * Everything that is saved comes back when the save is loaded.
 */
class SaveManagerRoundTripTest {
    /** Fields only older saves have, which are read but no longer written. */
    private static final Set<String> NO_LONGER_WRITTEN = Set.of("cargo_ore", "cargo_count");

    private GameState original;
    private GameState loaded;

    @BeforeEach
    void saveAndLoad() throws IOException {
        TestSandbox.empty();
        original = PersistenceSavedGame.create();
        SaveManager.saveGame("FULL", original);
        loaded = TestGames.sol();
        GameLoader.load(loaded, "FULL");
    }

    @ParameterizedTest
    @EnumSource(PersistenceSavedPart.class)
    void loadingRestoresEachSavedPart(PersistenceSavedPart part) {
        assertEquals(part.of(original), part.of(loaded));
    }

    @ParameterizedTest
    @EnumSource(PersistenceSavedPart.class)
    void theSavedPartsDifferFromANewGame(PersistenceSavedPart part) {
        assertNotEquals(part.of(TestGames.sol()), part.of(original));
    }

    @Test
    void theTestGameFillsEveryFieldOfTheSaveFormat() {
        Set<String> filled = new HashSet<>();
        collectFilled(PersistenceFiles.readProto("FULL"), filled);

        Set<String> missing = new TreeSet<>();
        collectDeclared(SaveGame.getDescriptor(), missing);
        missing.removeAll(filled);

        assertEquals(NO_LONGER_WRITTEN, missing);
    }

    @Test
    void savingALoadedGameWritesTheSameSave() throws IOException {
        SaveManager.saveGame("AGAIN", loaded);

        assertEquals(inOrder(PersistenceFiles.readProto("FULL")), inOrder(PersistenceFiles.readProto("AGAIN")));
    }

    @Test
    void theSaveCarriesTheCurrentSchemaVersion() throws IOException {
        assertEquals(SaveManager.CURRENT_SCHEMA_VERSION, SaveManager.loadGame("FULL").schemaVersion);
    }

    @Test
    void bodiesAreWhereTheyWereWhenTheGameWasSaved() {
        assertEquals(planetPositions(original), planetPositions(loaded));
    }

    private static List<Vector3f> planetPositions(GameState s) {
        return s.starSystem.planets.stream().map(p -> new Vector3f(p.position)).toList();
    }

    /** Market entries are saved in no particular order. */
    private static SaveGame inOrder(SaveGame save) {
        return save.toBuilder().clearMarketGluts()
            .addAllMarketGluts(save.getMarketGlutsList().stream()
                .sorted(Comparator.comparing(g -> g.getStationId() + g.getItemId())).toList())
            .build();
    }

    private static void collectDeclared(Descriptor type, Set<String> names) {
        for (FieldDescriptor field : type.getFields()) {
            // A map's own entry type holds only its key and value.
            if (!type.getOptions().getMapEntry()) names.add(field.getName());
            if (field.getJavaType() == FieldDescriptor.JavaType.MESSAGE) {
                collectDeclared(field.getMessageType(), names);
            }
        }
    }

    private static void collectFilled(Message message, Set<String> names) {
        for (Map.Entry<FieldDescriptor, Object> field : message.getAllFields().entrySet()) {
            if (!message.getDescriptorForType().getOptions().getMapEntry()) names.add(field.getKey().getName());
            List<?> values = field.getValue() instanceof List<?> many ? many : List.of(field.getValue());
            for (Object value : values) {
                if (value instanceof Message inner) collectFilled(inner, names);
            }
        }
    }
}
