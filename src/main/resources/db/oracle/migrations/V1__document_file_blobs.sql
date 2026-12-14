CREATE TABLE document_files (
    document_id VARCHAR2(40) PRIMARY KEY,
    content_type VARCHAR2(255) NOT NULL,
    file_data BLOB NOT NULL,
    CONSTRAINT fk_document_files_document
        FOREIGN KEY (document_id) REFERENCES documents (firebase_key)
        ON DELETE CASCADE
);
