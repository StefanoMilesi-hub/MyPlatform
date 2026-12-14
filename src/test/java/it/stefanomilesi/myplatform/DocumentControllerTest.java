package it.stefanomilesi.myplatform;

import it.stefanomilesi.myplatform.controller.DocumentController;
import it.stefanomilesi.myplatform.entity.Document;
import it.stefanomilesi.myplatform.repository.DocumentBlobRepository;
import it.stefanomilesi.myplatform.repository.DocumentRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(DocumentController.class)
class DocumentControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private DocumentRepository documentRepository;

    @MockitoBean
    private DocumentBlobRepository documentBlobRepository;

    @Test
    void uploadsMultipartDocumentAndReturnsFileUrl() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "notes.pdf",
                MediaType.APPLICATION_PDF_VALUE,
                new byte[]{1, 2, 3}
        );
        when(documentRepository.saveAndFlush(any(Document.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        mockMvc.perform(multipart("/api/documents")
                        .file(file)
                        .param("title", "Course notes")
                        .param("description", "PDF notes")
                        .param("category", "front-end"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("Course notes"))
                .andExpect(jsonPath("$.fileName").value("notes.pdf"))
                .andExpect(jsonPath("$.fileUrl").value(org.hamcrest.Matchers.containsString("/api/documents/")))
                .andExpect(header().exists("Location"));

        verify(documentBlobRepository).save(anyString(), eq(MediaType.APPLICATION_PDF_VALUE), any(byte[].class));
    }

    @Test
    void returnsStoredFileWithItsContentType() throws Exception {
        Document document = new Document();
        document.setFirebaseKey("document-1");
        document.setFileName("notes.pdf");
        when(documentRepository.findById("document-1")).thenReturn(Optional.of(document));
        when(documentBlobRepository.findByDocumentId("document-1"))
                .thenReturn(Optional.of(new DocumentBlobRepository.StoredDocumentFile(
                        MediaType.APPLICATION_PDF_VALUE,
                        new byte[]{1, 2, 3}
                )));

        mockMvc.perform(get("/api/documents/document-1/file"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andExpect(content().bytes(new byte[]{1, 2, 3}))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"));
    }
}
