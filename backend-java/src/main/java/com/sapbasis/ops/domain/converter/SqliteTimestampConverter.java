package com.sapbasis.ops.domain.converter;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.time.temporal.ChronoField;
import java.util.Locale;

/**
 * Converts between UTC {@link Instant} and SQLite {@code TEXT}/{@code DATETIME} strings
 * written by SQLAlchemy (for example, {@code 2026-12-03 17:37:01.471848}).
 */
@Converter
public class SqliteTimestampConverter implements AttributeConverter<Instant, String> {

    private static final DateTimeFormatter SQLITE_MICROSECOND_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSSSSS", Locale.ROOT).withZone(ZoneOffset.UTC);

    private static final DateTimeFormatter FLEXIBLE_UTC_PARSER = new DateTimeFormatterBuilder()
            .appendPattern("yyyy-MM-dd")
            .optionalStart().appendLiteral(' ').optionalEnd()
            .optionalStart().appendLiteral('T').optionalEnd()
            .appendPattern("HH:mm:ss")
            .optionalStart().appendFraction(ChronoField.NANO_OF_SECOND, 1, 9, true).optionalEnd()
            .toFormatter(Locale.ROOT)
            .withZone(ZoneOffset.UTC);

    @Override
    public String convertToDatabaseColumn(Instant attribute) {
        if (attribute == null) {
            return null;
        }
        return SQLITE_MICROSECOND_FORMATTER.format(attribute);
    }

    @Override
    public Instant convertToEntityAttribute(String dbData) {
        if (dbData == null || dbData.isBlank()) {
            return null;
        }
        String trimmed = dbData.trim();
        try {
            if (trimmed.endsWith("Z") || trimmed.matches(".*[+-]\\d{2}:?\\d{2}$")) {
                return OffsetDateTime.parse(trimmed).toInstant();
            }
            if (trimmed.matches("^\\d+$")) {
                return Instant.ofEpochMilli(Long.parseLong(trimmed));
            }
            return Instant.from(FLEXIBLE_UTC_PARSER.parse(trimmed));
        } catch (RuntimeException ex) {
            throw new IllegalArgumentException("Unable to parse SQLite timestamp value: '" + dbData + "'", ex);
        }
    }
}
