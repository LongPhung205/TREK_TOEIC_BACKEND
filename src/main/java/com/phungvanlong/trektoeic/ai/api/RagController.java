package com.phungvanlong.trektoeic.ai.api;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.phungvanlong.trektoeic.ai.ingestion.DocumentIndexer;
import com.phungvanlong.trektoeic.ai.ingestion.DocumentParser;
import com.phungvanlong.trektoeic.ai.exception.RagUnavailableException;

import jakarta.validation.Valid;
import com.phungvanlong.trektoeic.ai.infrastructure.vectorstore.VectorStore;
import com.phungvanlong.trektoeic.ai.api.dto.request.RagChatRequest;
import com.phungvanlong.trektoeic.ai.api.dto.request.DocumentUpdateRequest;
import com.phungvanlong.trektoeic.ai.api.dto.response.DocumentPageResponse;
import com.phungvanlong.trektoeic.ai.api.dto.response.DocumentResultResponse;
import com.phungvanlong.trektoeic.ai.api.dto.response.RagChatResponse;
import com.phungvanlong.trektoeic.ai.service.ConversationService;
import com.phungvanlong.trektoeic.ai.service.RagService;
import java.io.IOException;
import java.util.Map;
import java.util.UUID;
import java.util.Set;
import com.phungvanlong.trektoeic.common.util.SecurityUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@RestController
@ConditionalOnProperty(name = "rag.enabled", havingValue = "true")
public class RagController {
    private static final Set<String> CATEGORIES = Set.of("GRAMMAR", "VOCABULARY", "LISTENING",
            "READING", "TEST_STRATEGY", "OTHER");

    private final RagService ragService;
    private final DocumentIndexer indexer;
    private final VectorStore store;

    private final ConversationService conversations;
    private final boolean advanced;

    RagController(RagService ragService, DocumentIndexer indexer, VectorStore store,
                  ConversationService conversations,
                  @Value("${rag.generation.advanced-enabled:false}") boolean advanced) {
        this.conversations = conversations;
        this.advanced = advanced;
        this.ragService = ragService;
        this.indexer = indexer;
        this.store = store;
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping(path = "/admin/rag/documents", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    DocumentResultResponse ingest(@RequestParam("file") MultipartFile file) throws IOException {
        if (file.isEmpty() || file.getSize() > DocumentParser.MAX_BYTES) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Expected a nonempty file up to 10 MiB");
        }
        String supplied = file.getOriginalFilename();
        String filename = supplied == null ? "" : supplied.replace('\\', '/');
        filename = filename.substring(filename.lastIndexOf('/') + 1).strip();
        if (filename.isEmpty() || filename.length() > 255 || filename.chars().anyMatch(Character::isISOControl)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid filename");
        }
        return new DocumentResultResponse(indexer.ingest(filename, file.getBytes()));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/admin/rag/documents")
    DocumentPageResponse documents(@RequestParam(defaultValue = "0") int page,
                           @RequestParam(defaultValue = "20") int size) {
        if (page < 0 || size < 1 || size > 100 || (long) page * size > Integer.MAX_VALUE) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid pagination");
        }
        return new DocumentPageResponse(store.documents(page, size), store.documentCount(), page, size);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PatchMapping("/admin/rag/documents/{id}")
    VectorStore.DocumentSummary updateDocument(@PathVariable long id, @Valid @RequestBody DocumentUpdateRequest request) {
        String name = request.getSourceName().strip();
        if (id < 1 || name.isEmpty() || name.chars().anyMatch(Character::isISOControl)
                || !CATEGORIES.contains(request.getCategory())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid document metadata");
        }
        if (!store.updateDocument(id, name, request.getCategory())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Document not found");
        }
        return store.document(id);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/admin/rag/documents/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deleteDocument(@PathVariable long id) {
        if (id < 1 || !store.deleteDocument(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Document not found");
        }
    }

    @PreAuthorize("isAuthenticated()")
    @PostMapping("/rag/query")
    RagChatResponse query(@Valid @RequestBody RagChatRequest request) throws JsonProcessingException {
        String question = request.getQuestion().strip();
        if (!advanced) {
            if (request.getConversationId() != null) throw new RagUnavailableException();
            return ragService.chat(question, request.getFilters());
        }

        long account = owner();
        return conversations.chat(account, request.getConversationId(), question, request.getFilters());
    }

    @PreAuthorize("isAuthenticated()")
    @DeleteMapping("/rag/conversations/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deleteConversation(@PathVariable UUID id) {
        conversations.delete(owner(), id);
    }

    private static long owner() {
        Long id = SecurityUtils.getCurrentUserId();
        if (id == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication required");
        return id;
    }

    @ExceptionHandler(RagUnavailableException.class)
    @ResponseStatus(HttpStatus.SERVICE_UNAVAILABLE)
    Map<String, String> unavailable() {
        return Map.of("message", "Dịch vụ RAG tạm thời không khả dụng. Vui lòng thử lại.");
    }

    @ExceptionHandler(ResponseStatusException.class)
    ResponseEntity<Map<String, String>> invalid(ResponseStatusException ex) {
        return ResponseEntity.status(ex.getStatusCode())
                .body(Map.of("message", ex.getReason()));
    }
}
