package com.sapbasis.ops.security;

import com.sapbasis.ops.exception.AppException;
import java.util.Locale;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

/**
 * Enforces strict automation allowlist IDs so arbitrary shell commands are always rejected.
 */
@Component
public class ScriptAllowlistValidator {

    public String validateScriptId(String scriptId, Set<String> allowedIds) {
        String cleaned = scriptId == null ? "" : scriptId.trim().toUpperCase(Locale.ROOT);
        if (!allowedIds.contains(cleaned)) {
            throw new AppException(
                    HttpStatus.BAD_REQUEST,
                    "DISALLOWED_SCRIPT_ID",
                    "Script '" + scriptId + "' is not in the predefined automation allowlist."
            );
        }
        return cleaned;
    }
}
