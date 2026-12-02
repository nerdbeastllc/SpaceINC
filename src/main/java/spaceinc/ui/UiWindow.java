package spaceinc.ui;

import spaceinc.game.GameState;
import spaceinc.ui.fleet.FleetLayout;
import spaceinc.ui.objectlist.ObjectListLayout;

/**
 * The windows the player can move and resize, and how to read and set where each
 * one is. A window added here has its layout remembered between games.
 */
public enum UiWindow {
    SHIP_INVENTORY("shipInventory", 456f, 272f) {
        @Override
        public WindowRect read(GameState s) {
            return new WindowRect(s.invX, s.invY, s.invW, s.invH);
        }

        @Override
        public void apply(GameState s, WindowRect r) {
            s.invX = r.x();
            s.invY = r.y();
            s.invW = r.width();
            s.invH = r.height();
        }
    },
    STATION_HANGAR("stationHangar", 456f, 272f) {
        @Override
        public WindowRect read(GameState s) {
            return new WindowRect(s.stationInvX, s.stationInvY, s.stationInvW, s.stationInvH);
        }

        @Override
        public void apply(GameState s, WindowRect r) {
            s.stationInvX = r.x();
            s.stationInvY = r.y();
            s.stationInvW = r.width();
            s.stationInvH = r.height();
        }
    },
    MARKET("market", 540f, 220f) {
        /** A market window that has never been placed is shown in the middle of the screen. */
        @Override
        public WindowRect read(GameState s) {
            float x = s.marketX >= 0f ? s.marketX : (s.winWidth - s.marketW) * 0.5f;
            float y = s.marketY >= 0f ? s.marketY : (s.winHeight - s.marketH) * 0.5f;
            return new WindowRect(x, y, s.marketW, s.marketH);
        }

        @Override
        public void apply(GameState s, WindowRect r) {
            s.marketX = r.x();
            s.marketY = r.y();
            s.marketW = r.width();
            s.marketH = r.height();
        }
    },
    OBJECT_LIST("objectList", ObjectListLayout.MIN_WIDTH, ObjectListLayout.MIN_HEIGHT) {
        @Override
        public WindowRect read(GameState s) {
            ObjectListLayout at = ObjectListLayout.of(s);
            return new WindowRect(at.x(), at.y(), at.width(), at.height());
        }

        @Override
        public void apply(GameState s, WindowRect r) {
            s.objectList.x = r.x();
            s.objectList.y = r.y();
            s.objectList.width = r.width();
            s.objectList.height = r.height();
        }
    },
    FLEET_COMMAND("fleetCommand", FleetLayout.MIN_WIDTH, FleetLayout.MIN_HEIGHT) {
        @Override
        public WindowRect read(GameState s) {
            return FleetLayout.of(s).bounds();
        }

        @Override
        public void apply(GameState s, WindowRect r) {
            s.fleet.x = r.x();
            s.fleet.y = r.y();
            s.fleet.width = r.width();
            s.fleet.height = r.height();
        }
    },
    SHIP_FITTING("shipFitting", 560f, 360f) {
        @Override
        public WindowRect read(GameState s) {
            return new WindowRect(s.fittingX, s.fittingY, s.fittingW, s.fittingH);
        }

        @Override
        public void apply(GameState s, WindowRect r) {
            s.fittingX = r.x();
            s.fittingY = r.y();
            s.fittingW = r.width();
            s.fittingH = r.height();
        }
    };

    /** Name in the settings file. */
    public final String key;
    public final float minWidth;
    public final float minHeight;

    UiWindow(String key, float minWidth, float minHeight) {
        this.key = key;
        this.minWidth = minWidth;
        this.minHeight = minHeight;
    }

    /** Where the window is on screen. */
    public abstract WindowRect read(GameState s);

    public abstract void apply(GameState s, WindowRect r);
}
