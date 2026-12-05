package spaceinc.save;

import spaceinc.proto.MissionState;
import spaceinc.proto.MissionsState;
import spaceinc.proto.SaveGame;
import spaceinc.story.Mission;
import spaceinc.story.Missions;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeMap;

/** Turns the story missions, and the choices made in them, to and from a save. */
public final class MissionSaves {
    private MissionSaves() {}

    public static MissionsState toProto(Missions.Saved missions) {
        MissionsState.Builder proto = MissionsState.newBuilder().putAllChoices(new TreeMap<>(missions.choices()));
        new TreeMap<>(missions.missions()).forEach((id, m) -> {
            if (m.status() != Mission.Status.NONE) proto.putMissions(id, mission(m));
        });
        return proto.build();
    }

    private static MissionState mission(Mission.Saved m) {
        return MissionState.newBuilder().setStatus(m.status().name()).setStep(m.step())
            .setProgress(m.progress()).setNextRaidAt(m.nextRaidAt()).build();
    }

    /** A save made before the missions has none offered. */
    public static Missions.Saved fromProto(SaveGame save) {
        if (!save.hasMissions()) return Missions.Saved.NONE;
        MissionsState proto = save.getMissions();
        Map<String, Mission.Saved> missions = new LinkedHashMap<>();
        proto.getMissionsMap().forEach((id, m) -> missions.put(id, mission(m)));
        return new Missions.Saved(missions, Map.copyOf(proto.getChoicesMap()));
    }

    /** A status this game does not know reads as never offered. */
    static Mission.Saved mission(MissionState m) {
        try {
            return new Mission.Saved(Mission.Status.valueOf(m.getStatus()), m.getStep(), m.getProgress(), m.getNextRaidAt());
        } catch (IllegalArgumentException e) {
            return Mission.Saved.NONE;
        }
    }
}
