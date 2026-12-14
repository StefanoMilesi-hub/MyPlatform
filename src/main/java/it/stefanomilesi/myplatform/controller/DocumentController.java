package it.stefanomilesi.myplatform.controller;

import it.stefanomilesi.myplatform.entity.Document;
import it.stefanomilesi.myplatform.repository.DocumentBlobRepository;
import it.stefanomilesi.myplatform.repository.DocumentRepository;
import jakarta.transaction.Transactional;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

@RestController
@RequestMapping("/api/documents")
public class DocumentController extends CrudRestController<Document> {

    private final DocumentRepository repository;
    private final DocumentBlobRepository fileRepository;

    public DocumentController(DocumentRepository repository, DocumentBlobRepository fileRepository) {
        super(repository);
        this.repository = repository;
        this.fileRepository = fileRepository;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Transactional
    public ResponseEntity<Document> upload(
            @RequestParam String title,
            @RequestParam String description,
            @RequestParam(required = false) String category,
            @RequestParam("file") MultipartFile file) throws IOException {
        if (title.isBlank() || description.isBlank() || file.isEmpty()) {
            return ResponseEntity.badRequest().build();
        }
        byte[] fileData = file.getBytes();

        String contentType = file.getContentType();
        if (contentType == null || contentType.isBlank()) {
            contentType = MediaType.APPLICATION_OCTET_STREAM_VALUE;
        } else {
            try {
                MediaType.parseMediaType(contentType);
            } catch (org.springframework.http.InvalidMediaTypeException exception) {
                return ResponseEntity.badRequest().build();
            }
        }

        String id = UUID.randomUUID().toString();
        Document document = new Document();
        document.setFirebaseKey(id);
        document.setTitle(title);
        document.setDescription(description);
        document.setCategory(category);
        document.setFileName(getSafeFileName(file.getOriginalFilename()));
        document.setFileUrl(ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/api/documents/{id}/file")
                .buildAndExpand(id)
                .toUriString());

        Document savedDocument = repository.saveAndFlush(document);
        fileRepository.save(id, contentType, fileData);

        URI location = ServletUriComponentsBuilder.fromCurrentRequestUri()
                .path("/{id}")
                .buildAndExpand(id)
                .toUri();
        return ResponseEntity.created(location).body(savedDocument);
    }

    @GetMapping("/{id}/file")
    public ResponseEntity<byte[]> download(@PathVariable String id) {
        var storedFile = fileRepository.findByDocumentId(id);
        var document = repository.findById(id);
        if (storedFile.isEmpty() || document.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(storedFile.get().contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename(document.get().getFileName(), StandardCharsets.UTF_8)
                        .build()
                        .toString())
                .header("X-Content-Type-Options", "nosniff")
                .body(storedFile.get().data());
    }

    private String getSafeFileName(String originalFilename) {
        if (originalFilename == null || originalFilename.isBlank()) {
            return "document";
        }
        String normalized = originalFilename.replace('\\', '/');
        String fileName = normalized.substring(normalized.lastIndexOf('/') + 1);
        return fileName.isBlank() ? "document" : fileName;
    }
}
