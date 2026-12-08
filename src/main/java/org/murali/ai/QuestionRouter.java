
package org.murali.ai;

import com.fasterxml.jackson.databind.node.ObjectNode;

import java.util.List;
import java.util.Locale;

public class QuestionRouter {

    private static final List<String> SAP_COMMERCE_KEYWORDS =
            List.of(
                    "sap commerce",
                    "hybris",
                    "commerce cloud",
                    "occ",
                    "backoffice",
                    "impex",
                    "cart",
                    "product catalog",
                    "product model",
                    "order model",
                    "warranty",
                    "facade",
                    "interceptor",
                    "populator",
                    "calculation strategy"
            );

    private static final List<String> FOLLOW_UP_INDICATORS =
            List.of(
                    "what about",
                    "how about",
                    "what are",
                    "which are",
                    "where is",
                    "how does it",
                    "how is it",
                    "explain that",
                    "explain more",
                    "tell me more",
                    "why is that",
                    "what is its",
                    "what are its",
                    "and the",
                    "also explain",
                    "what about the"
            );

    public boolean requiresRag(
            String question,
            List<ObjectNode> conversation) {

        if (question == null || question.isBlank()) {
            return false;
        }

        String normalizedQuestion =
                question.toLowerCase(Locale.ROOT).trim();

        // Direct SAP Commerce keyword match
        if (containsSapCommerceKeyword(normalizedQuestion)) {
            return true;
        }

        // Check whether this is a follow-up to an SAP Commerce discussion
        if (conversation == null || conversation.isEmpty()) {
            return false;
        }

        boolean previousSapCommerceDiscussion =
                conversation.stream()
                        .filter(message ->
                                "user".equals(
                                        message.path("role").asText()))
                        .anyMatch(message ->
                                containsSapCommerceKeyword(
                                        message.path("content").asText()
                                                .toLowerCase(Locale.ROOT)));

        if (!previousSapCommerceDiscussion) {
            return false;
        }

        // Short contextual questions are likely follow-ups
        boolean hasFollowUpIndicator =
                FOLLOW_UP_INDICATORS.stream()
                        .anyMatch(normalizedQuestion::startsWith);

        return hasFollowUpIndicator;
    }

    private boolean containsSapCommerceKeyword(String question) {

        return SAP_COMMERCE_KEYWORDS.stream()
                .anyMatch(question::contains);
    }
}
