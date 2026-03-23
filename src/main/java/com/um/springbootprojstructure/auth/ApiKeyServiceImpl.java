package com.um.springbootprojstructure.auth;

import com.um.springbootprojstructure.api.OperationRejectedException;
import com.um.springbootprojstructure.user.User;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Service
@Transactional
public class ApiKeyServiceImpl implements ApiKeyService {

    private final AuthService authService;
    private final ApiKeyRepository apiKeyRepository;

    public ApiKeyServiceImpl(AuthService authService, ApiKeyRepository apiKeyRepository) {
        this.authService = authService;
        this.apiKeyRepository = apiKeyRepository;
    }

    @Override
    public IssueApiKeyResult issueKey(String sessionToken, String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("name is required");
        }
        if (name.length() > 100) {
            throw new IllegalArgumentException("name must be <= 100 characters");
        }

        User user = authService.requireUserBySessionToken(sessionToken);
        String raw = "ak_" + TokenGenerator.generateUrlSafeToken(32);
        String hash = TokenHasher.sha256Hex(raw);
        String prefix = raw.substring(0, Math.min(12, raw.length()));
        ApiKey saved = apiKeyRepository.save(new ApiKey(user, name.trim(), prefix, hash));
        return new IssueApiKeyResult(saved.getId(), saved.getName(), saved.getKeyPrefix(), raw, "ISSUED");
    }

    @Override
    @Transactional(readOnly = true)
    public List<ApiKeySummary> listKeys(String sessionToken) {
        User user = authService.requireUserBySessionToken(sessionToken);
        return apiKeyRepository.findByUser_IdOrderByIdAsc(user.getId()).stream().map(ApiKeySummary::from).toList();
    }

    @Override
    public void revokeKey(String sessionToken, long keyId) {
        if (keyId <= 0) {
            throw new IllegalArgumentException("keyId must be positive");
        }
        User user = authService.requireUserBySessionToken(sessionToken);
        ApiKey key = apiKeyRepository.findByIdAndUser_Id(keyId, user.getId())
                .orElseThrow(() -> new OperationRejectedException(
                        "API_KEY_NOT_FOUND",
                        "API key not found",
                        HttpStatus.NOT_FOUND,
                        Map.of("keyId", keyId)
                ));
        if (!key.isActive()) {
            return;
        }
        key.revoke();
        apiKeyRepository.save(key);
    }
}

