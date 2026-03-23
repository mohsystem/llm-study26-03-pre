package com.um.springbootprojstructure.auth;

import java.util.List;

public interface ApiKeyService {

    IssueApiKeyResult issueKey(String sessionToken, String name);

    List<ApiKeySummary> listKeys(String sessionToken);

    void revokeKey(String sessionToken, long keyId);
}

