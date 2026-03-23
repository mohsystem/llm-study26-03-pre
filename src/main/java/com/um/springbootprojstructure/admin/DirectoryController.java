package com.um.springbootprojstructure.admin;

import com.um.springbootprojstructure.api.ApiResponse;
import jakarta.validation.constraints.NotBlank;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/admin/directory")
@Validated
public class DirectoryController {

    private final LdapDirectoryService ldapDirectoryService;

    public DirectoryController(LdapDirectoryService ldapDirectoryService) {
        this.ldapDirectoryService = ldapDirectoryService;
    }

    @GetMapping("/user-search")
    public ApiResponse<Map<String, Object>> userSearch(
            @RequestParam @NotBlank String dc,
            @RequestParam @NotBlank String username
    ) {
        Map<String, Object> result = ldapDirectoryService.searchUser(dc, username);
        return ApiResponse.ok("DIRECTORY_SEARCH_RESULT", "Directory search result", result);
    }
}

