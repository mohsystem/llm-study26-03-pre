package com.um.springbootprojstructure.auth;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ApiKeyRepository extends JpaRepository<ApiKey, Long> {

    List<ApiKey> findByUser_IdOrderByIdAsc(long userId);

    Optional<ApiKey> findByIdAndUser_Id(long id, long userId);
}

