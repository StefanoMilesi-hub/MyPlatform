package it.stefanomilesi.myplatform.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.io.ByteArrayInputStream;
import java.util.Optional;

@Repository
public class DocumentBlobRepository {

    private final JdbcTemplate jdbcTemplate;

    public DocumentBlobRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public void save(String documentId, String contentType, byte[] data) {
        int updatedRows = jdbcTemplate.update(connection -> {
            var statement = connection.prepareStatement(
                    "UPDATE documents SET content_type = ?, file_data = ? WHERE firebase_key = ?"
            );
            statement.setString(1, contentType);
            statement.setBinaryStream(2, new ByteArrayInputStream(data), data.length);
            statement.setString(3, documentId);
            return statement;
        });
        if (updatedRows != 1) {
            throw new IllegalStateException("Document was not found while storing its file");
        }
    }

    public Optional<StoredDocumentFile> findByDocumentId(String documentId) {
        return jdbcTemplate.query(
                "SELECT content_type, file_data FROM documents WHERE firebase_key = ? AND file_data IS NOT NULL",
                resultSet -> resultSet.next()
                        ? Optional.of(new StoredDocumentFile(
                                resultSet.getString("content_type"),
                                resultSet.getBytes("file_data")
                        ))
                        : Optional.empty(),
                documentId
        );
    }

    public record StoredDocumentFile(String contentType, byte[] data) {
    }
}
