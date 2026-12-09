package spaceinc.save;

import spaceinc.drones.Drone;
import spaceinc.drones.OffscreenRound;
import spaceinc.items.MineralRegistry;
import spaceinc.proto.DeployedDroneState;
import spaceinc.proto.OreShare;

import java.util.ArrayList;
import java.util.List;

/**
 * Saves the round of a drone working in a system the player is not in and, for a miner, its
 * target's ore mix, which is only known while the target's system is loaded. Drones in saves
 * from before off-screen work are not working off-screen.
 */
final class OffscreenSaves {
    private OffscreenSaves() {}

    static void write(Drone d, DeployedDroneState.Builder b) {
        if (d.offscreen == null) return;
        b.setOffscreen(true).setOffscreenLegKm(d.offscreen.legKm).setOffscreenKmLeft(d.offscreen.kmLeft());
        for (MineralRegistry.OreDeposit deposit : d.targetDeposits) {
            b.addOffscreenOres(OreShare.newBuilder()
                .setOre(deposit.ore.key)
                .setPercent(deposit.percent)
                .setPurityPercent(deposit.purityPercent));
        }
    }

    /**
     * Ores that config no longer defines are dropped; a miner left with none does not work
     * off-screen. Saves from before builders worked away mark a miner's round by its ores alone.
     */
    static void read(DeployedDroneState ds, Drone d) {
        boolean miner = ds.getOffscreenOresCount() > 0;
        if (!ds.getOffscreen() && !miner) return;
        List<MineralRegistry.OreDeposit> deposits = deposits(ds);
        if (miner && deposits.isEmpty()) return;
        if (miner) d.targetDeposits = deposits;
        d.offscreen = new OffscreenRound(ds.getOffscreenLegKm(), ds.getOffscreenKmLeft());
    }

    private static List<MineralRegistry.OreDeposit> deposits(DeployedDroneState ds) {
        List<MineralRegistry.OreDeposit> deposits = new ArrayList<>();
        for (OreShare share : ds.getOffscreenOresList()) {
            MineralRegistry.OreType ore = MineralRegistry.findOre(share.getOre());
            if (ore != null) deposits.add(new MineralRegistry.OreDeposit(ore, share.getPercent(), share.getPurityPercent()));
        }
        return deposits;
    }
}
