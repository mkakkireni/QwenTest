
package org.murali.ai;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import io.github.cdimascio.dotenv.Dotenv;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class ConversationRepository {

    private static final Dotenv dotenv = Dotenv.load();

    private static final String URL =
            dotenv.get("DB_URL");

    private static final String USER =
            dotenv.get("DB_USERNAME");

    private static final String PASSWORD =
            dotenv.get("DB_PASSWORD");

    private final ObjectMapper objectMapper = new ObjectMapper();

    private Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }

    // Create a conversation with its selected Ollama model
    public long createConversation(String title, String model)
            throws SQLException {

        String sql = """
                INSERT INTO conversations (title, model)
                VALUES (?, ?)
                """;

        try (Connection connection = getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(
                             sql,
                             PreparedStatement.RETURN_GENERATED_KEYS
                     )) {

            statement.setString(1, title);
            statement.setString(2, model);

            statement.executeUpdate();

            try (ResultSet resultSet = statement.getGeneratedKeys()) {
                if (resultSet.next()) {
                    return resultSet.getLong(1);
                }
            }
        }

        throw new SQLException("Failed to create conversation.");
    }


    // Save a message in an existing conversation
    public void saveMessage(
            long conversationId,
            String role,
            String content) throws SQLException {

        String sql = """
                INSERT INTO messages (conversation_id, role, content)
                VALUES (?, ?, ?)
                """;

        try (Connection connection = getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setLong(1, conversationId);
            statement.setString(2, role);
            statement.setString(3, content);

            statement.executeUpdate();
        }
    }

    // Retrieve conversation history in chronological order
    public List<ObjectNode> getMessages(long conversationId)
            throws SQLException {

        String sql = """
                SELECT role, content
                FROM messages
                WHERE conversation_id = ?
                ORDER BY id ASC
                """;

        List<ObjectNode> messages = new ArrayList<>();

        try (Connection connection = getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setLong(1, conversationId);

            try (ResultSet resultSet = statement.executeQuery()) {

                while (resultSet.next()) {

                    ObjectNode message = objectMapper.createObjectNode();

                    message.put("role", resultSet.getString("role"));
                    message.put("content", resultSet.getString("content"));

                    messages.add(message);
                }
            }
        }

        return messages;
    }


    // Retrieve all conversations, newest first
    public List<ObjectNode> getAllConversations()
            throws SQLException {

        String sql = """
                SELECT id, title, model, created_at
                FROM conversations
                ORDER BY updated_at DESC, id DESC
                """;

        List<ObjectNode> conversations = new ArrayList<>();

        try (Connection connection = getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {

            while (resultSet.next()) {

                ObjectNode conversation =
                        objectMapper.createObjectNode();

                conversation.put("id", resultSet.getLong("id"));
                conversation.put("title", resultSet.getString("title"));
                conversation.put("model", resultSet.getString("model"));
                conversation.put(
                        "created_at",
                        resultSet.getTimestamp("created_at").toString()
                );

                conversations.add(conversation);
            }
        }

        return conversations;
    }


    // Check whether a conversation exists
    public boolean conversationExists(long conversationId)
            throws SQLException {

        String sql = """
                SELECT COUNT(*)
                FROM conversations
                WHERE id = ?
                """;

        try (Connection connection = getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setLong(1, conversationId);

            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() && resultSet.getInt(1) > 0;
            }
        }
    }


    // Retrieve the Ollama model associated with a conversation
    public String getConversationModel(long conversationId)
            throws SQLException {

        String sql = """
                SELECT model
                FROM conversations
                WHERE id = ?
                """;

        try (Connection connection = getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setLong(1, conversationId);

            try (ResultSet resultSet = statement.executeQuery()) {

                if (resultSet.next()) {
                    return resultSet.getString("model");
                }
            }
        }

        throw new SQLException(
                "Conversation not found: " + conversationId
        );
    }


    // Save a complete user-assistant turn atomically
    public void saveConversationTurn(
            long conversationId,
            String userMessage,
            String assistantMessage) throws SQLException {

        String sql = """
                INSERT INTO messages (conversation_id, role, content)
                VALUES (?, ?, ?)
                """;

        try (Connection connection = getConnection()) {

            connection.setAutoCommit(false);

            try (PreparedStatement statement =
                         connection.prepareStatement(sql)) {

                // Save user message
                statement.setLong(1, conversationId);
                statement.setString(2, "user");
                statement.setString(3, userMessage);
                statement.executeUpdate();

                // Save assistant response
                statement.setLong(1, conversationId);
                statement.setString(2, "assistant");
                statement.setString(3, assistantMessage);
                statement.executeUpdate();

                // Commit both messages together
                connection.commit();

            } catch (SQLException e) {

                // Roll back both inserts if either fails
                connection.rollback();
                throw e;
            }
        }
    }

    // Save the latest successful RAG topic
    public void saveRagContext(
            long conversationId,
            String ragContext) throws SQLException {

        String sql = """
            UPDATE conversations
            SET rag_context = ?
            WHERE id = ?
            """;

        try (Connection connection = getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setString(1, ragContext);
            statement.setLong(2, conversationId);

            statement.executeUpdate();
        }
    }


    // Retrieve the latest successful RAG topic
    public String getRagContext(long conversationId)
            throws SQLException {

        String sql = """
            SELECT rag_context
            FROM conversations
            WHERE id = ?
            """;

        try (Connection connection = getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setLong(1, conversationId);

            try (ResultSet resultSet = statement.executeQuery()) {

                if (resultSet.next()) {
                    return resultSet.getString("rag_context");
                }
            }
        }

        return null;
    }

}
