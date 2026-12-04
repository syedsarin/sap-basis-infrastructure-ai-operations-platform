package com.sapbasis.ops.domain.converter;

import java.time.Instant;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Unit tests verifying {@link SqliteTimestampConverter} compatibility with SQLAlchemy SQLite timestamps.
 */
class SqliteTimestampConverterTest {

    private final SqliteTimestampConverter converter = new SqliteTimestampConverter();

    @Test
    void convertsInstantToSqlAlchemyMicrosecondFormatAndBack() {
        Instant expected = Instant.parse("2026-12-03T17:37:01.471848Z");

        String dbValue = converter.convertToDatabaseColumn(expected);
        assertThat(dbValue).isEqualTo("2026-12-03 17:37:01.471848");

        Instant parsed = converter.convertToEntityAttribute(dbValue);
        assertThat(parsed).isEqualTo(expected);
    }

    @Test
    void parsesVariableSubsecondAndIsoTimestampFormats() {
        assertThat(converter.convertToEntityAttribute("2026-12-03 18:03:16"))
                .isEqualTo(Instant.parse("2026-12-03T18:03:16Z"));
        assertThat(converter.convertToEntityAttribute("2026-12-03 18:03:16.5"))
                .isEqualTo(Instant.parse("2026-12-03T18:03:16.500Z"));
        assertThat(converter.convertToEntityAttribute("2026-12-03T18:03:16.123456Z"))
                .isEqualTo(Instant.parse("2026-12-03T18:03:16.123456Z"));
        assertThat(converter.convertToEntityAttribute("2026-12-03T18:03:16.123456+00:00"))
                .isEqualTo(Instant.parse("2026-12-03T18:03:16.123456Z"));
    }

    @Test
    void handlesNullBlankAndInvalidValuesSafely() {
        assertThat(converter.convertToDatabaseColumn(null)).isNull();
        assertThat(converter.convertToEntityAttribute(null)).isNull();
        assertThat(converter.convertToEntityAttribute("   ")).isNull();

        assertThatThrownBy(() -> converter.convertToEntityAttribute("not-a-timestamp"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Unable to parse SQLite timestamp value");
    }
}
