package com.um.springbootprojstructure.user;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserIdentityDocumentRepository extends JpaRepository<UserIdentityDocument, Long> {

    Optional<UserIdentityDocument> findByUser_PublicRef(String publicRef);
}

