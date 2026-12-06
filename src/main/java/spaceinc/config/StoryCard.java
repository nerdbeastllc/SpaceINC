package spaceinc.config;

import java.util.List;
import java.util.Set;

/**
 * One card of a short scene shown in turn, such as the prologue or an ending's epilogue: a title, a few
 * lines of text, and one line spoken as it opens.
 */
public record StoryCard(String title, List<String> text, CommsRules.Line said) {
    /** A card from config, whose spoken line must be by one of these speakers. */
    static StoryCard read(YamlSection def, Set<String> speakers) {
        YamlSection said = def.block("said");
        String speaker = said.text("speaker");
        if (!speakers.contains(speaker)) throw said.error("speaker", "is " + speaker + ", which is not a speaker");
        return new StoryCard(def.text("title"), def.texts("text"), CommsConfigLoader.line(speaker, said));
    }
}
