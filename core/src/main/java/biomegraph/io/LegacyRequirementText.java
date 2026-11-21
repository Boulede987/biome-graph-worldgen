package biomegraph.io;

import java.util.Arrays;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import biomegraph.graph.BiomeId;
import biomegraph.graph.GraphRuleException;
import biomegraph.graph.Requirement;

/**
 * Old requirement text to requirements. Only the forms the new model can say exactly: a pure
 * "or" chain (one requirement) or a pure "and" chain (one per term), every term "biome >= 1".
 * Anything else fails loudly instead of being approximated.
 */
final class LegacyRequirementText {

    private static final String FIELD = "requirement";
    private static final Pattern OR_SPLIT = Pattern.compile("\\s+or\\s+");
    private static final Pattern AND_SPLIT = Pattern.compile("\\s+and\\s+");
    private static final Pattern TERM = Pattern.compile("([a-z0-9_.-]+:[a-z0-9_/.-]+)\\s*>=\\s*(\\d+)");
    private static final int ONLY_SUPPORTED_EDGE_COUNT = 1;

    private LegacyRequirementText() {
    }

    static List<Requirement> parse(String owner, String text) {
        String trimmed = text.strip();
        if (trimmed.isEmpty()) {
            return List.of();
        }
        boolean hasOr = OR_SPLIT.matcher(trimmed).find();
        boolean hasAnd = AND_SPLIT.matcher(trimmed).find();
        if (hasOr && hasAnd) {
            throw new GraphRuleException(owner, FIELD, "mixes 'and' with 'or', which the new model cannot express: " + trimmed);
        }
        if (hasAnd) {
            return splitTerms(AND_SPLIT, trimmed).stream().map(term -> new Requirement(List.of(term(owner, term)))).toList();
        }
        return List.of(new Requirement(splitTerms(OR_SPLIT, trimmed).stream().map(term -> term(owner, term)).toList()));
    }

    private static List<String> splitTerms(Pattern separator, String text) {
        return Arrays.asList(separator.split(text));
    }

    private static BiomeId term(String owner, String term) {
        Matcher matcher = TERM.matcher(term.strip());
        if (!matcher.matches()) {
            throw new GraphRuleException(owner, FIELD, "term '" + term + "' is not 'namespace:path >= count'");
        }
        int edgeCount = Integer.parseInt(matcher.group(2));
        if (edgeCount != ONLY_SUPPORTED_EDGE_COUNT) {
            throw new GraphRuleException(owner, FIELD, "term '" + term + "' asks for " + edgeCount + " shared edges; only 'touches' (>= 1) is supported");
        }
        return BiomeId.parse(matcher.group(1));
    }
}
