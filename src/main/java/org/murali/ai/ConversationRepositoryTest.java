
package org.murali.ai;

import com.fasterxml.jackson.databind.node.ObjectNode;

import java.sql.SQLException;
import java.util.List;

public class ConversationRepositoryTest {

    public static void main(String[] args) throws SQLException {

        ConversationRepository repository =
                new ConversationRepository();

        // 1. Create a conversation
        long conversationId =
                repository.createConversation(
                        "Version 4 Database Test",
                        "qwen3.5:9b");

        System.out.println(
                "Created conversation ID: " + conversationId);

        // 2. Save messages
        repository.saveMessage(
                conversationId,
                "user",
                "My name is Alex. I am a Java developer.");

        repository.saveMessage(
                conversationId,
                "assistant",
                "Hello Alex! Nice to meet you.");

        System.out.println("Messages saved successfully.");

        // 3. Retrieve conversation history
        List<ObjectNode> messages =
                repository.getMessages(conversationId);

        System.out.println("\nRetrieved conversation history:");

        for (ObjectNode message : messages) {
            System.out.println(
                    message.get("role").asText()
                            + ": "
                            + message.get("content").asText());
        }
    }
}
