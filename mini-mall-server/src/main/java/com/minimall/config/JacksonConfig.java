package com.minimall.config;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.deser.std.StdDeserializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateTimeSerializer;
import org.springframework.boot.autoconfigure.jackson.Jackson2ObjectMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.io.IOException;
import java.time.DateTimeException;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;

/**
 * LocalDateTime serialization for a China-localized admin UI.
 * - Serialize as "yyyy-MM-dd HH:mm:ss" (no trailing Z) so the browser shows the
 *   local wall-clock time instead of a UTC string that shifts 8 hours.
 * - Deserialize tolerantly: accepts "yyyy-MM-dd HH:mm:ss", ISO "yyyy-MM-dd'T'HH:mm:ss",
 *   and offset/UTC strings (treated as Instant then converted to the server zone).
 */
@Configuration
public class JacksonConfig {

    private static final DateTimeFormatter LOCAL = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @Bean
    public Jackson2ObjectMapperBuilderCustomizer localDateTimeCustomizer() {
        return builder -> builder
                .serializers(new LocalDateTimeSerializer(LOCAL))
                .deserializers(new FlexibleLocalDateTimeDeserializer());
    }

    static class FlexibleLocalDateTimeDeserializer extends StdDeserializer<LocalDateTime> {
        FlexibleLocalDateTimeDeserializer() {
            super(LocalDateTime.class);
        }

        @Override
        public LocalDateTime deserialize(JsonParser p, DeserializationContext ctx) throws IOException {
            String s = p.getValueAsString();
            if (s == null || s.isBlank()) {
                return null;
            }
            String t = s.trim();
            try {
                return LocalDateTime.parse(t, LOCAL);
            } catch (DateTimeException ignored) {
            }
            try {
                return LocalDateTime.parse(t, DateTimeFormatter.ISO_LOCAL_DATE_TIME);
            } catch (DateTimeException ignored) {
            }
            try {
                return ZonedDateTime.parse(t, DateTimeFormatter.ISO_DATE_TIME)
                        .withZoneSameInstant(ZoneId.systemDefault())
                        .toLocalDateTime();
            } catch (DateTimeException ignored) {
            }
            throw new IOException("无法解析时间: " + s);
        }
    }
}
