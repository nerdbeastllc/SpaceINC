package spaceinc.company;

import spaceinc.config.CompanyRules;

/**
 * What a contract asks and pays, fixed when it is posted.
 *
 * @param id        unique in a game
 * @param template  the template it was made from
 * @param poster    who posted it, a poster key
 * @param target    the item for a delivery, the structure type for a construction, the faction for a bounty
 * @param amount    units to deliver or kills to make; 1 for a construction or an outpost
 * @param stationId where a delivery goes, or the board that posted it
 * @param systemId  where the work is done
 * @param pay       credits paid on completion
 * @param standing  standing with the poster's faction on completion
 * @param minutes   the time limit once accepted
 * @param brief     what the poster wrote, ready to show
 */
public record ContractTerms(int id, String template, String poster, CompanyRules.Type type, CompanyRules.Size size,
                            String target, int amount, String stationId, String systemId, int pay, double standing,
                            double minutes, String brief) {}
