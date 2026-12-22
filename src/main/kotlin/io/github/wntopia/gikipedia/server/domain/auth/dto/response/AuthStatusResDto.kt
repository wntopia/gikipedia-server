package io.github.wntopia.gikipedia.server.domain.auth.dto.response

import io.swagger.v3.oas.annotations.media.Schema
import java.time.Instant

data class AuthStatusResDto(
    @field:Schema(description = "로그인 여부 (이 API가 200이면 항상 true)")
    val authenticated: Boolean,
    @field:Schema(description = "DataGSM 사용자 정보")
    val user: DataGsmUserInfoResDto?,
    @field:Schema(description = "가입일 (첫 로그인 시각, ISO-8601, UTC)")
    val joinedAt: Instant? = null,
    @field:Schema(description = "현재 이용 약관(`GET /api/v1/terms`)에 동의했는지. 약관이 개정되어 버전이 바뀌면 다시 false가 된다.")
    val termsAgreed: Boolean = false,
)
