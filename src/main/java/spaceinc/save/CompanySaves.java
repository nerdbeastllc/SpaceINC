package spaceinc.save;

import spaceinc.company.Company;
import spaceinc.company.Contract;
import spaceinc.company.ContractTerms;
import spaceinc.config.CompanyRules;
import spaceinc.proto.CompanyState;
import spaceinc.proto.ContractState;
import spaceinc.proto.SaveGame;

import java.util.ArrayList;
import java.util.List;

/** Turns the company, its rank, livery and contracts, to and from a save. */
public final class CompanySaves {
    private CompanySaves() {}

    public static CompanyState toProto(Company.Saved company) {
        CompanyState.Builder proto = CompanyState.newBuilder()
            .setRank(company.rank()).setName(company.name()).setLivery(company.livery())
            .setLiveryOffered(company.liveryOffered()).setCompleted(company.completed()).setNextId(company.nextId());
        for (Contract c : company.contracts()) proto.addContracts(contract(c));
        return proto.build();
    }

    /** The saved company; an older save has none, and is ranked when it is loaded. */
    public static Company.Saved fromProto(SaveGame save) {
        if (!save.hasCompany()) return Company.Saved.NONE;
        CompanyState proto = save.getCompany();
        List<Contract> contracts = new ArrayList<>();
        for (ContractState c : proto.getContractsList()) {
            Contract read = contract(c);
            if (read != null) contracts.add(read);
        }
        return new Company.Saved(proto.getRank(), proto.getName(), proto.getLivery(), proto.getLiveryOffered(),
            proto.getCompleted(), proto.getNextId(), List.copyOf(contracts));
    }

    private static ContractState contract(Contract c) {
        ContractTerms t = c.terms;
        return ContractState.newBuilder()
            .setId(t.id()).setTemplate(t.template()).setPoster(t.poster()).setType(t.type().name()).setSize(t.size().name())
            .setTarget(t.target()).setAmount(t.amount()).setStationId(t.stationId()).setSystemId(t.systemId())
            .setPay(t.pay()).setStanding(t.standing()).setMinutes(t.minutes()).setBrief(t.brief())
            .setProgress(c.progress()).setDeadline(c.deadline()).setWarned(c.warned()).build();
    }

    /** A saved contract, or null if this game no longer knows its poster, type or size. */
    static Contract contract(ContractState c) {
        if (CompanyRules.get().contracts().poster(c.getPoster()) == null) return null;
        try {
            ContractTerms terms = new ContractTerms(c.getId(), c.getTemplate(), c.getPoster(),
                CompanyRules.Type.valueOf(c.getType()), CompanyRules.Size.valueOf(c.getSize()), c.getTarget(), c.getAmount(),
                c.getStationId(), c.getSystemId(), c.getPay(), c.getStanding(), c.getMinutes(), c.getBrief());
            return Company.contract(terms, c.getDeadline(), c.getProgress(), c.getWarned());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
