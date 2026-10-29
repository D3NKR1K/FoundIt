package com.foundit.backend.report.dto;

import tools.jackson.databind.JsonNode;

public record UpdateReportRequestDto(
        JsonNode title,
        JsonNode description,
        JsonNode category,
        JsonNode city,
        JsonNode location,
        JsonNode occurredAt,
        JsonNode keywords
) {}
