package spaceinc.config;

import spaceinc.economy.MarketCatalog;
import spaceinc.items.ModSpec;
import spaceinc.structures.StructureType;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class QuickFixValuesTest {
    private static ModSpec mod(String id) {
        return ItemCatalog.get().mods.get(id);
    }

    @Test
    void noModSaysPlaceholder() {
        for (ModSpec spec : ItemCatalog.get().mods.values()) {
            assertFalse(spec.summary().contains("PLACEHOLDER"), spec.item().id);
        }
    }

    @Test
    void theMkTwoShieldBeatsTheAegis() {
        ModSpec mk2 = mod("MOD_SHIELD_GEN_MK2");
        ModSpec aegis = mod("MOD_SHIELD_GEN_2");

        assertTrue(mk2.stat("shieldHp") > aegis.stat("shieldHp"));
        assertTrue(mk2.stat("shieldRegen") > aegis.stat("shieldRegen"));
    }

    @Test
    void theRecyclerCostsFourThousand() {
        assertEquals(4000, MarketCatalog.findById("MOD_ATMOSPHERIC_RECYCLER").buyPrice);
    }

    @Test
    void theRecyclerTipComesAtFourThousand() {
        TipRules.Tip tip = TipRules.get().tips().stream().filter(t -> t.id().equals("recycler")).findFirst().orElseThrow();

        assertEquals(4000.0, tip.when().getFirst().amount());
    }

    @Test
    void thePlayerStationNeedsArmoredWindows() {
        assertEquals(16, StructureType.PLAYER_STATION.cost.get("SUB_ARMORED_WINDOW"));
    }
}
