package spaceinc.save;

import spaceinc.proto.SaveGame;
import spaceinc.story.Mission;
import spaceinc.story.Missions;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Story missions and the choices made in them, through a save and back. */
class MissionSavesTest {
    @Test
    void missionsComeBackAsTheyWere() {
        Missions.Saved saved = new Missions.Saved(Map.of(
            "THE_CODES", new Mission.Saved(Mission.Status.DONE, 2, 0, -1.0),
            "CLAIMS", new Mission.Saved(Mission.Status.RUNNING, 1, 2, 5400.0)),
            Map.of("CLAIMS.rights", "HOLDOUTS"));

        SaveGame save = SaveGame.newBuilder().setMissions(MissionSaves.toProto(saved)).build();

        assertEquals(saved, MissionSaves.fromProto(save));
    }

    @Test
    void anOlderSaveHasNoMissions() {
        assertEquals(Missions.Saved.NONE, MissionSaves.fromProto(SaveGame.getDefaultInstance()));
    }
}
