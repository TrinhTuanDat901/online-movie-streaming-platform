package com.movieplatform.dto.common;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.movieplatform.entity.SystemSetting;
import com.movieplatform.exception.AppException;
import com.movieplatform.repository.SystemSettingRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CursorCodecTest {

    @Mock
    private SystemSettingRepository systemSettingRepository;

    private ObjectMapper objectMapper;
    private CursorCodec cursorCodec;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        cursorCodec = new CursorCodec(objectMapper, systemSettingRepository);
    }

    @Test
    void encodeProducesUrlSafeBase64WithoutPaddingAndExactJsonFields() throws Exception {
        UUID id = UUID.fromString("123e4567-e89b-12d3-a456-426614174000");
        LocalDateTime ts = LocalDateTime.of(2026, 12, 23, 10, 30, 45);

        String token = cursorCodec.encode("updated", ts, id);

        assertThat(token).doesNotContain("=", "+", "/");

        String decodedJson = new String(Base64.getUrlDecoder().decode(token), StandardCharsets.UTF_8);
        JsonNode json = objectMapper.readTree(decodedJson);
        assertThat(json.path("s").asText()).isEqualTo("updated");
        assertThat(json.path("v").asText()).isEqualTo(ts.toString());
        assertThat(json.path("id").asText()).isEqualTo(id.toString());

        CursorPayload payload = cursorCodec.decode(token, "updated");
        assertThat(payload).isNotNull();
        assertThat(payload.id()).isEqualTo(id);
        assertThat(cursorCodec.asDateTime(payload)).isEqualTo(ts);
    }

    @Test
    void decodeRejectsMalformedCursorAndSortKeyMismatch() {
        String validViewsCursor = cursorCodec.encode("views", 12345L, UUID.randomUUID());

        assertThatThrownBy(() -> cursorCodec.decode("!!!not-valid-base64!!!", "updated"))
                .isInstanceOf(AppException.class);

        assertThatThrownBy(() -> cursorCodec.decode(validViewsCursor, "updated"))
                .isInstanceOf(AppException.class);
    }

    @Test
    void resolvePageSizeReadsSystemSettingAndClampsToHardCap50() {
        when(systemSettingRepository.findBySettingKey("default_page_size"))
                .thenReturn(Optional.of(SystemSetting.builder()
                        .settingKey("default_page_size")
                        .settingValue("20")
                        .build()));

        assertThat(cursorCodec.resolvePageSize(null, 20)).isEqualTo(20);
        assertThat(cursorCodec.resolvePageSize(0, 20)).isEqualTo(20);
        assertThat(cursorCodec.resolvePageSize(-5, 20)).isEqualTo(20);
        assertThat(cursorCodec.resolvePageSize(12, 20)).isEqualTo(12);
        assertThat(cursorCodec.resolvePageSize(999, 20)).isEqualTo(50);
    }
}
