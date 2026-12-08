
package org.murali.ai;

import io.github.cdimascio.dotenv.Dotenv;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class DocumentEmbeddingRepository {

    private final String url;
    private final String username;
    private final String password;

    public DocumentEmbeddingRepository() {

        Dotenv dotenv = Dotenv.load();

        this.url = dotenv.get("PG_URL");
        this.username = dotenv.get("PG_USERNAME");
        this.password = dotenv.get("PG_PASSWORD");
    }

    private Connection getConnection() throws SQLException {

        return DriverManager.getConnection(
                url,
                username,
                password
        );
    }

    // Save document chunk and its embedding
    public void saveChunk(
            String documentName,
            int pageNumber,
            int chunkNumber,
            String chunkText,
            List<Float> embedding
    ) throws SQLException {

        if (embedding == null || embedding.size() != 768) {
            throw new IllegalArgumentException(
                    "Expected a 768-dimensional embedding."
            );
        }

        String vector = embedding.stream()
                .map(String::valueOf)
                .collect(Collectors.joining(",", "[", "]"));

        String sql = """
                INSERT INTO document_chunks
                (document_name, page_number, chunk_number,
                 chunk_text, embedding)
                VALUES (?, ?, ?, ?, ?::vector)
                """;

        try (Connection connection = getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setString(1, documentName);
            statement.setInt(2, pageNumber);
            statement.setInt(3, chunkNumber);
            statement.setString(4, chunkText);
            statement.setString(5, vector);

            statement.executeUpdate();

            System.out.println(
                    "Saved chunk " + chunkNumber
                            + " from page " + pageNumber
                            + " of " + documentName
            );
        }
    }

    // Search for semantically similar document chunks
    public List<SearchResult> searchSimilarChunks(
            List<Float> queryEmbedding,
            int limit
    ) throws SQLException {

        if (queryEmbedding == null || queryEmbedding.size() != 768) {
            throw new IllegalArgumentException(
                    "Expected a 768-dimensional query embedding."
            );
        }

        if (limit <= 0) {
            throw new IllegalArgumentException(
                    "Search limit must be greater than zero."
            );
        }

        String vector = queryEmbedding.stream()
                .map(String::valueOf)
                .collect(Collectors.joining(",", "[", "]"));

        String sql = """
                SELECT
                    document_name,
                    page_number,
                    chunk_number,
                    chunk_text,
                    embedding <=> ?::vector AS cosine_distance
                FROM document_chunks
                WHERE embedding IS NOT NULL
                ORDER BY embedding <=> ?::vector
                LIMIT ?
                """;

        List<SearchResult> results = new ArrayList<>();

        try (Connection connection = getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setString(1, vector);
            statement.setString(2, vector);
            statement.setInt(3, limit);

            try (ResultSet resultSet = statement.executeQuery()) {

                while (resultSet.next()) {

                    SearchResult result = new SearchResult(
                            resultSet.getString("document_name"),
                            resultSet.getInt("page_number"),
                            resultSet.getInt("chunk_number"),
                            resultSet.getString("chunk_text"),
                            resultSet.getDouble("cosine_distance")
                    );

                    results.add(result);
                }
            }
        }

        return results;
    }


    public List<SearchResult> searchSimilarChunks(
            List<Float> queryEmbedding,
            int limit,
            String documentName
    ) throws SQLException {

        if (queryEmbedding == null || queryEmbedding.size() != 768) {
            throw new IllegalArgumentException(
                    "Expected a 768-dimensional query embedding."
            );
        }

        if (limit <= 0) {
            throw new IllegalArgumentException(
                    "Search limit must be greater than zero."
            );
        }

        String vector = queryEmbedding.stream()
                .map(String::valueOf)
                .collect(Collectors.joining(",", "[", "]"));

        String sql = """
            SELECT
                document_name,
                page_number,
                chunk_number,
                chunk_text,
                embedding <=> ?::vector AS cosine_distance
            FROM document_chunks
            WHERE embedding IS NOT NULL
              AND document_name = ?
            ORDER BY embedding <=> ?::vector
            LIMIT ?
            """;

        List<SearchResult> results = new java.util.ArrayList<>();

        try (Connection connection = getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setString(1, vector);
            statement.setString(2, documentName);
            statement.setString(3, vector);
            statement.setInt(4, limit);

            try (java.sql.ResultSet resultSet =
                         statement.executeQuery()) {

                while (resultSet.next()) {

                    SearchResult result = new SearchResult(
                            resultSet.getString("document_name"),
                            resultSet.getInt("page_number"),
                            resultSet.getInt("chunk_number"),
                            resultSet.getString("chunk_text"),
                            resultSet.getDouble("cosine_distance")
                    );

                    results.add(result);
                }
            }
        }

        return results;
    }

}
