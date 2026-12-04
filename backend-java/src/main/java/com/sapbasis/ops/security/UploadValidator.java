package com.sapbasis.ops.security;

import com.sapbasis.ops.config.AppProperties;
import com.sapbasis.ops.exception.AppException;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

/**
 * Security validator enforcing allowed log extensions, byte size limits, and safe text decoding.
 */
@Component
public class UploadValidator {

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of(".log", ".txt", ".csv");
    private final AppProperties appProperties;

    public UploadValidator(AppProperties appProperties) {
        this.appProperties = appProperties;
    }

    /**
     * Validate and decode an uploaded log payload without executing or writing raw files to disk.
     */
    public ValidatedUpload validateLogUpload(String rawFilename, byte[] contentBytes) {
        String safeName = sanitizeFilename(rawFilename);
        int dot = safeName.lastIndexOf('.');
        String ext = dot >= 0 ? safeName.substring(dot).toLowerCase(Locale.ROOT) : "";
        if (!ALLOWED_EXTENSIONS.contains(ext)) {
            throw new AppException(
                    HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                    "UNSUPPORTED_MEDIA_TYPE",
                    "Only .log, .txt, and .csv files are allowed."
            );
        }

        if (contentBytes == null || contentBytes.length == 0) {
            throw new AppException(HttpStatus.BAD_REQUEST, "EMPTY_FILE", "Uploaded log file is empty.");
        }

        long maxBytes = appProperties.getMaxLogUploadBytes();
        if (contentBytes.length > maxBytes) {
            long maxMb = Math.max(1L, maxBytes / (1024L * 1024L));
            throw new AppException(
                    HttpStatus.PAYLOAD_TOO_LARGE,
                    "FILE_TOO_LARGE",
                    "Uploaded file exceeds the " + maxMb + " MB limit."
            );
        }

        for (byte b : contentBytes) {
            if (b == 0) {
                throw new AppException(
                        HttpStatus.BAD_REQUEST,
                        "BINARY_FILE_REJECTED",
                        "Binary content is not allowed in log uploads."
                );
            }
        }

        String decoded = decodeText(contentBytes);
        if (decoded.trim().isEmpty()) {
            throw new AppException(
                    HttpStatus.BAD_REQUEST,
                    "EMPTY_FILE",
                    "Uploaded log file contains no readable text."
            );
        }

        return new ValidatedUpload(safeName, decoded);
    }

    public String sanitizeFilename(String rawFilename) {
        String baseName = rawFilename == null ? "" : Path.of(rawFilename.replace('\\', '/')).getFileName().toString().trim();
        if (baseName.isEmpty() || baseName.indexOf('\0') >= 0) {
            throw new AppException(HttpStatus.BAD_REQUEST, "INVALID_FILENAME", "Uploaded filename is invalid.");
        }
        return baseName.replaceAll("[^A-Za-z0-9._-]", "_");
    }

    private String decodeText(byte[] contentBytes) {
        try {
            return StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(contentBytes))
                    .toString();
        } catch (CharacterCodingException utf8Ex) {
            return new String(contentBytes, StandardCharsets.ISO_8859_1);
        }
    }

    public record ValidatedUpload(String safeFilename, String decodedText) {
    }
}
