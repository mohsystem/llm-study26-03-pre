package com.um.springbootprojstructure.user;

import com.um.springbootprojstructure.api.OperationRejectedException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

@Service
@Transactional
public class UserDocumentService {

    private final UserRepository userRepository;
    private final UserIdentityDocumentRepository documentRepository;

    public UserDocumentService(UserRepository userRepository, UserIdentityDocumentRepository documentRepository) {
        this.userRepository = userRepository;
        this.documentRepository = documentRepository;
    }

    @Transactional(readOnly = true)
    public UserIdentityDocument getDocument(String publicRef) {
        return documentRepository.findByUser_PublicRef(publicRef)
                .orElseThrow(() -> new OperationRejectedException(
                        "DOCUMENT_NOT_FOUND",
                        "Identity document not found",
                        HttpStatus.NOT_FOUND,
                        Map.of("publicRef", publicRef)
                ));
    }

    public void upsertDocument(String publicRef, String filename, String contentType, byte[] content) {
        User user = userRepository.findByPublicRef(publicRef)
                .orElseThrow(() -> new OperationRejectedException(
                        "USER_NOT_FOUND",
                        "User not found",
                        HttpStatus.NOT_FOUND,
                        Map.of("publicRef", publicRef)
                ));

        UserIdentityDocument doc = documentRepository.findByUser_PublicRef(publicRef)
                .orElseGet(() -> new UserIdentityDocument(user, filename, contentType, content));

        doc.setFilename(filename);
        doc.setContentType(contentType);
        doc.setContent(content);
        documentRepository.save(doc);
    }
}

