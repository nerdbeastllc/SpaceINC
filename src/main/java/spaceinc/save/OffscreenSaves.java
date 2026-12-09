package spaceinc.save;

import spaceinc.drones.Drone;
import spaceinc.drones.OffscreenRound;
import spaceinc.items.MineralRegistry;
import spaceinc.proto.DeployedDroneState;
import spaceinc.proto.OreShare;

import java.util.ArrayList;
import java.util.List;

/**
 * Saves the round of a drone working in a system the player is not in, with its target's ore
 * mix, which is only known while the target's system is loaded. A drone saved with no ore mix
 * is not working off-screen, as in saves from before off-screen work.
 */
final class OffscreenSaves {
    private OffscreenSaves() {}

    static void write(Drone d, DeployedDroneState.Builder b) {
        if (d.offscreen == null) return;
        b.setOffscreenLegKm(d.offscreen.legKm).setOffscreenKmLeft(d.offscreen.kmLeft());
        for (MineralRegistry.OreDeposit deposit : d.targetDeposits) {
            b.addOffscreenOres(OreShare.newBuilder()
                .setOre(deposit.ore.key)
                .setPercent(deposit.percent)
                .setPurityPercent(deposit.purityPercent));
        }
    }

    /** Ores that config no longer defines are dropped; with none left the drone does not work off-screen. */
    static void read(DeployedDroneState ds, Drone d) {
        List<MineralRegistry.OreDeposit> deposits = new ArrayList<>();
        for (OreShare share : ds.getOffscreenOresList()) {
            MineralRegistry.OreType ore = MineralRegistry.findOre(share.getOre());
            if (ore != null) deposits.add(new MineralRegistry.OreDeposit(ore, share.getPercent(), share.getPurityPercent()));
        }
        if (deposits.isEmpty()) return;
        d.targetDeposits = deposits;
        d.offscreen = new OffscreenRound(ds.getOffscreenLegKm(), ds.getOffscreenKmLeft());
    }
}
