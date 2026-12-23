package com.movieplatform.dto.common;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.UUID;

public record CursorPayload(
        @JsonProperty("s") String sortKey,
        @JsonProperty("v") Object sortValue,
        @JsonProperty("id") UUID id
) {}
