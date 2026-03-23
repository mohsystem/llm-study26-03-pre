package com.um.springbootprojstructure.user;

import com.um.springbootprojstructure.api.ApiResponse;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserQueryService userQueryService;
    private final UserDocumentService userDocumentService;

    public UserController(UserQueryService userQueryService, UserDocumentService userDocumentService) {
        this.userQueryService = userQueryService;
        this.userDocumentService = userDocumentService;
    }

    @GetMapping
    public ApiResponse<Page<UserSummary>> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String role,
            @RequestParam(required = false) String status
    ) {
        if (page < 0) throw new IllegalArgumentException("page must be >= 0");
        if (size < 1 || size > 200) throw new IllegalArgumentException("size must be between 1 and 200");

        UserRole roleEnum = role == null ? null : UserRole.valueOf(role.trim().toUpperCase());
        AccountStatus statusEnum = status == null ? null : AccountStatus.valueOf(status.trim().toUpperCase());

        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "id"));
        Page<UserSummary> result = userQueryService.listUsers(roleEnum, statusEnum, pageable);
        return ApiResponse.ok("USERS_LISTED", "Users listed", result);
    }

    @GetMapping("/{publicRef}/document")
    public ResponseEntity<ByteArrayResource> getDocument(@PathVariable String publicRef) {
        UserIdentityDocument doc = userDocumentService.getDocument(publicRef);
        ByteArrayResource body = new ByteArrayResource(doc.getContent());

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(doc.getContentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + doc.getFilename() + "\"")
                .body(body);
    }

    @PutMapping(path = "/{publicRef}/document", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<Map<String, Object>> putDocument(
            @PathVariable String publicRef,
            @RequestParam("file") MultipartFile file
    ) throws Exception {
        if (file.isEmpty()) {
            throw new IllegalArgumentException("file is required");
        }
        String filename = file.getOriginalFilename() == null ? "document" : file.getOriginalFilename();
        String contentType = file.getContentType() == null ? MediaType.APPLICATION_OCTET_STREAM_VALUE : file.getContentType();
        userDocumentService.upsertDocument(publicRef, filename, contentType, file.getBytes());
        return ApiResponse.ok("DOCUMENT_UPDATED", "Identity document updated", Map.of("status", "DOCUMENT_UPDATED"));
    }
}

