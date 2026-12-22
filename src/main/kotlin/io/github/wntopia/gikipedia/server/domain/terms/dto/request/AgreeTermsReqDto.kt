package io.github.wntopia.gikipedia.server.domain.terms.dto.request

import io.swagger.v3.oas.annotations.media.Schema
import jakarta.validation.constraints.NotBlank

data class AgreeTermsReqDto(
    @field:Schema(description = "동의하려는 약관 버전 (`GET /api/v1/terms`의 `version`)", example = "0-draft")
    @field:NotBlank
    val version: String,
)
