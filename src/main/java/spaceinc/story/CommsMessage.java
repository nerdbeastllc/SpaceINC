package spaceinc.story;

import spaceinc.config.CommsRules;

/**
 * A line said on comms.
 *
 * @param speaker the speaker's key
 * @param at      the play time it was said
 */
public record CommsMessage(String speaker, String text, String resource, double at) {
    static CommsMessage of(CommsRules.Line line, double at) {
        return new CommsMessage(line.speaker(), line.text(), line.resource(), at);
    }
}
