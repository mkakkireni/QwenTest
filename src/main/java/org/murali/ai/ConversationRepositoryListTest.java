
package org.murali.ai;

import com.fasterxml.jackson.databind.node.ObjectNode;

import java.sql.SQLException;
import java.util.List;

public class ConversationRepositoryListTest {

    public static void main(String[] args) throws SQLException {

        ConversationRepository repository =
                new ConversationRepository();

        List<ObjectNode> conversations =
                repository.getAllConversations();

        System.out.println("Available Conversations:");
        System.out.println("------------------------");

        for (ObjectNode conversation : conversations) {

            System.out.println(
                    "ID: " + conversation.get("id").asLong()
                            + " | Title: "
                            + conversation.get("title").asText()
                            + " | Model: " + conversation.get("model").asText()
                            + " | Created: "
                            + conversation.get("created_at").asText()
            );
        }

        System.out.println(
                "\nTotal conversations: " + conversations.size()
        );
    }
}
