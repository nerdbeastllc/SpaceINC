package spaceinc.ui.fleet;

import spaceinc.combat.allies.DroneOrder;
import spaceinc.drones.Drone;
import spaceinc.drones.FleetCommand;
import spaceinc.game.GameState;

import java.util.List;
import java.util.function.Predicate;

/**
 * The fleet command window's rows of buttons: which drones to select, what to order
 * them to do, and how combat drones fight.
 */
public final class FleetButton {
    /** Selects the drones here that match. */
    enum Select {
        ALL("ALL", d -> true),
        MINERS("MINERS", d -> d.type.canMine),
        BUILDERS("BUILDERS", d -> d.type.canBuild),
        HAULERS("HAULERS", d -> d.type.canHaul),
        IDLE("IDLE", FleetRoster::isIdle),
        NONE("NONE", d -> false);

        final String label;
        private final Predicate<Drone> matches;

        Select(String label, Predicate<Drone> matches) {
            this.label = label;
            this.matches = matches;
        }

        /**
         * When nothing matches the selection is left alone: emptying it would send the
         * next order to every drone.
         */
        void press(GameState s) {
            if (this == NONE) {
                s.fleet.clearSelection();
                return;
            }
            List<Integer> ids = FleetCommand.commandable(s).stream().filter(matches).map(d -> d.id).toList();
            if (ids.isEmpty()) {
                s.setStatus("NOTHING MATCHES " + label + " - SELECTION UNCHANGED");
            } else {
                s.fleet.select(ids);
            }
        }
    }

    enum Order {
        SET_TARGET("SET TARGET", Order::anyCanTakeTarget) {
            @Override
            void give(GameState s) {
                s.fleet.show(FleetState.Page.TARGETS);
            }
        },
        SET_DROPOFF("SET DROPOFF", s -> !FleetCommand.miners(s).isEmpty()) {
            @Override
            void give(GameState s) {
                s.fleet.show(FleetState.Page.DROPOFFS);
            }
        },
        STOP("STOP", s -> !FleetCommand.ordered(s).isEmpty()) {
            @Override
            void give(GameState s) {
                FleetCommand.stop(s);
            }
        },
        RECALL("RECALL", s -> !FleetCommand.ordered(s).isEmpty()) {
            @Override
            void give(GameState s) {
                FleetCommand.recall(s);
            }
        };

        final String label;
        private final Predicate<GameState> available;

        Order(String label, Predicate<GameState> available) {
            this.label = label;
            this.available = available;
        }

        private static boolean anyCanTakeTarget(GameState s) {
            return !FleetCommand.miners(s).isEmpty() || !FleetCommand.builders(s).isEmpty()
                || !FleetCommand.haulers(s).isEmpty();
        }

        /** False when no drone the order would go to can carry it out. */
        boolean isAvailable(GameState s) {
            return available.test(s);
        }

        abstract void give(GameState s);
    }

    /** The combat drones' orders, in a row above the others. */
    public enum Fight {
        GUARD(DroneOrder.GUARD_SHIP),
        ATTACK(DroneOrder.ATTACK_TARGET),
        DEFEND(DroneOrder.DEFEND_MINERS);

        final DroneOrder order;

        Fight(DroneOrder order) {
            this.order = order;
        }

        String label() {
            return order.label;
        }

        /** False with no combat drone to give it to, or nothing locked to attack. */
        public boolean isAvailable(GameState s) {
            if (FleetCommand.fighters(s).isEmpty()) return false;
            return order != DroneOrder.ATTACK_TARGET || s.combat.lock.target() != null;
        }

        void give(GameState s) {
            FleetCommand.fight(s, order);
        }
    }

    private FleetButton() {}
}
