package com.um.springbootprojstructure.admin;

import com.um.springbootprojstructure.api.OperationRejectedException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import javax.naming.Context;
import javax.naming.NamingEnumeration;
import javax.naming.directory.Attribute;
import javax.naming.directory.DirContext;
import javax.naming.directory.InitialDirContext;
import javax.naming.directory.SearchControls;
import javax.naming.directory.SearchResult;
import java.util.ArrayList;
import java.util.Hashtable;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class LdapDirectoryService {

    private final String ldapUrl;
    private final String bindDn;
    private final String bindPassword;

    public LdapDirectoryService(
            @Value("${ldap.url:}") String ldapUrl,
            @Value("${ldap.bind-dn:}") String bindDn,
            @Value("${ldap.bind-password:}") String bindPassword
    ) {
        this.ldapUrl = ldapUrl;
        this.bindDn = bindDn;
        this.bindPassword = bindPassword;
    }

    public Map<String, Object> searchUser(String dc, String username) {
        if (ldapUrl == null || ldapUrl.isBlank()) {
            throw new OperationRejectedException(
                    "DIRECTORY_NOT_CONFIGURED",
                    "LDAP is not configured",
                    HttpStatus.SERVICE_UNAVAILABLE,
                    Map.of("reason", "LDAP_URL_MISSING")
            );
        }

        String baseDn = toBaseDn(dc);
        Hashtable<String, String> env = new Hashtable<>();
        env.put(Context.INITIAL_CONTEXT_FACTORY, "com.sun.jndi.ldap.LdapCtxFactory");
        env.put(Context.PROVIDER_URL, ldapUrl);
        if (bindDn != null && !bindDn.isBlank()) {
            env.put(Context.SECURITY_AUTHENTICATION, "simple");
            env.put(Context.SECURITY_PRINCIPAL, bindDn);
            env.put(Context.SECURITY_CREDENTIALS, bindPassword == null ? "" : bindPassword);
        }

        SearchControls sc = new SearchControls();
        sc.setSearchScope(SearchControls.SUBTREE_SCOPE);
        sc.setReturningAttributes(new String[]{"uid", "cn", "sn", "givenName", "mail"});

        String filter = "(uid={0})";

        DirContext ctx = null;
        try {
            ctx = new InitialDirContext(env);
            NamingEnumeration<SearchResult> results = ctx.search(baseDn, filter, new Object[]{username}, sc);
            List<Map<String, Object>> entries = new ArrayList<>();
            while (results.hasMore()) {
                SearchResult sr = results.next();
                Map<String, Object> entry = new LinkedHashMap<>();
                entry.put("dn", sr.getNameInNamespace());
                entry.put("attributes", extractAttributes(sr));
                entries.add(entry);
            }
            return Map.of(
                    "dc", dc,
                    "username", username,
                    "baseDn", baseDn,
                    "found", !entries.isEmpty(),
                    "entries", entries
            );
        } catch (Exception e) {
            throw new OperationRejectedException(
                    "DIRECTORY_LOOKUP_FAILED",
                    "LDAP lookup failed",
                    HttpStatus.SERVICE_UNAVAILABLE,
                    Map.of("reason", "LDAP_ERROR", "message", e.getMessage())
            );
        } finally {
            if (ctx != null) {
                try {
                    ctx.close();
                } catch (Exception ignored) {
                    // ignore close failures
                }
            }
        }
    }

    private Map<String, Object> extractAttributes(SearchResult sr) throws Exception {
        Map<String, Object> out = new LinkedHashMap<>();
        NamingEnumeration<? extends Attribute> attrs = sr.getAttributes().getAll();
        while (attrs.hasMore()) {
            Attribute a = attrs.next();
            List<Object> values = new ArrayList<>();
            NamingEnumeration<?> ve = a.getAll();
            while (ve.hasMore()) {
                values.add(ve.next());
            }
            out.put(a.getID(), values.size() == 1 ? values.get(0) : values);
        }
        return out;
    }

    private String toBaseDn(String dc) {
        String s = dc.trim();
        if (s.isEmpty()) {
            throw new IllegalArgumentException("dc is required");
        }
        if (s.contains("=")) {
            return s;
        }
        if (s.contains(".")) {
            String[] parts = s.split("\\.");
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < parts.length; i++) {
                if (parts[i].isBlank()) continue;
                if (sb.length() > 0) sb.append(",");
                sb.append("dc=").append(parts[i]);
            }
            return sb.toString();
        }
        return "dc=" + s;
    }
}

