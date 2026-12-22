package io.github.wntopia.gikipedia.server.domain.terms.dto.response

import io.swagger.v3.oas.annotations.media.Schema

data class TermsResDto(
    @field:Schema(description = "현재 약관 버전. 동의 요청 시 그대로 보낸다.", example = "0-draft")
    val version: String,
    @field:Schema(description = "약관 본문 (마크다운)")
    val content: String,
)
