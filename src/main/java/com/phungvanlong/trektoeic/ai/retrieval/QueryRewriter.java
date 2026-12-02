package com.phungvanlong.trektoeic.ai.retrieval;

import com.phungvanlong.trektoeic.ai.generation.MuseAiService;
import com.phungvanlong.trektoeic.ai.generation.StructuredOutputSchema;
import java.text.Normalizer;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

@Service
@ConditionalOnProperty(name = "rag.enabled", havingValue = "true")
public class QueryRewriter {
    private static final Logger log = LoggerFactory.getLogger(QueryRewriter.class);
    private static final Pattern PROTECTED_TEXT =
            Pattern.compile("[\\x22\u201c][^\\x22\u201d]+[\\x22\u201d]|(?m)^\\h*[A-D][.):]\\h*[^\\r\\n]+");
    private static final Pattern EXAM_IDENTIFIER = Pattern.compile(
            "(?iu)\\bETS\\b|\\b20\\d{2}\\b|\\bTEST\\s*\\d+\\b|\\bPART\\s*\\d+\\b"
                    + "|\\bC\\u00E2u\\s*\\d+\\b|\\bQUESTION\\s*\\d+\\b");
    record Analysis(QueryClassifier.Classification classification, String query, boolean fallback) {}

    private final MuseAiService contributor;

    public QueryRewriter(@Qualifier("museContributorAiService") MuseAiService contributor) {
        this.contributor = contributor;
    }

    Analysis analyze(String original, String history) {
        String identifiers = identifierQuery(original);
        try {
            var response = contributor.rewriteQuery(identifiers, history, original,
                    StructuredOutputSchema.parametersForTask("query_rewrite"));
            var classification = QueryClassifier.parse(response);
            String query = response == null ? null : response.getRetrievalQuery();
            if (query != null && !query.isBlank() && query.length() <= 2000) {
                boolean preserved = PROTECTED_TEXT.matcher(original).results()
                        .allMatch(match -> query.contains(match.group().strip()));
                boolean identifiersPreserved = identifiers.isBlank()
                        || normalizeForComparison(query).contains(normalizeForComparison(identifiers));
                boolean examQuestion = original.matches("(?s).*(?:^|\\s)[A-D][.):]\\s+.+");
                if (preserved && identifiersPreserved && (!examQuestion || query.contains(original))) {
                    return new Analysis(classification, query.strip(), false);
                }
            }
        } catch (Exception ex) {
            log.warn("Query rewrite/classification failed; using original query. type={}, message={}",
                    ex.getClass().getSimpleName(), ex.getMessage(), ex);
        }
        return new Analysis(new QueryClassifier.Classification(QueryClassifier.Intent.OTHER, null), original, true);
    }

    static String identifierQuery(String text) {
        String normalized = Normalizer.normalize(text, Normalizer.Form.NFC);
        var identifiers = new LinkedHashMap<String, String>();
        var matcher = EXAM_IDENTIFIER.matcher(normalized);
        while (matcher.find()) {
            String identifier = matcher.group().strip();
            identifiers.putIfAbsent(identifier.toLowerCase(Locale.ROOT), identifier);
        }
        return String.join(" ", identifiers.values());
    }

    private static String normalizeForComparison(String text) {
        return Normalizer.normalize(text, Normalizer.Form.NFC)
                .replaceAll("\\s+", " ").strip().toLowerCase(Locale.ROOT);
    }
}
