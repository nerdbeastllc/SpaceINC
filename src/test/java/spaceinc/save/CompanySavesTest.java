package spaceinc.save;

import spaceinc.company.Company;
import spaceinc.company.Contract;
import spaceinc.company.ContractTerms;
import spaceinc.config.CompanyRules;
import spaceinc.proto.ContractState;
import spaceinc.proto.SaveGame;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/** The company and its contracts in a save. */
class CompanySavesTest {
    private static final ContractTerms TERMS = new ContractTerms(7, "fed_bounty_small", "FEDERATION",
        CompanyRules.Type.BOUNTY, CompanyRules.Size.SMALL, "SCAVENGERS", 4, "SOL_MARKET", "SOL", 14_000, 3.0, 40.0, "Pests.");

    @Test
    void theCompanyAndItsContractsRoundTrip() {
        Contract contract = Company.contract(TERMS, 1234.5, 2, true);
        Company.Saved saved = new Company.Saved(3, "ACME", 4, true, 11, 42, List.of(contract));

        SaveGame save = SaveGame.newBuilder().setCompany(CompanySaves.toProto(saved)).build();
        Company.Saved loaded = CompanySaves.fromProto(save);

        assertEquals(3, loaded.rank());
        assertEquals("ACME", loaded.name());
        assertEquals(4, loaded.livery());
        assertEquals(11, loaded.completed());
        assertEquals(42, loaded.nextId());
        Contract back = loaded.contracts().get(0);
        assertEquals(TERMS, back.terms);
        assertEquals(2, back.progress());
        assertEquals(1234.5, back.deadline());
        assertEquals(true, back.warned());
    }

    @Test
    void anOldSaveHasNoCompany() {
        assertEquals(Company.Saved.NONE, CompanySaves.fromProto(SaveGame.getDefaultInstance()));
    }

    @Test
    void aContractThisGameNoLongerKnowsIsDropped() {
        assertNull(CompanySaves.contract(ContractState.newBuilder().setPoster("NOBODY").setType("BOUNTY").setSize("SMALL").build()));
        assertNull(CompanySaves.contract(ContractState.newBuilder().setPoster("FEDERATION").setType("ESCORT").setSize("SMALL").build()));
    }
}
