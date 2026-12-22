package io.github.wntopia.gikipedia.server.domain.terms.controller

import io.github.wntopia.gikipedia.server.domain.terms.dto.request.AgreeTermsReqDto
import io.github.wntopia.gikipedia.server.domain.terms.dto.response.TermsResDto
import io.github.wntopia.gikipedia.server.domain.terms.service.AgreeTermsService
import io.github.wntopia.gikipedia.server.domain.terms.service.QueryTermsService
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.responses.ApiResponses
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.servlet.http.HttpSession
import jakarta.validation.Valid
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RestController
import team.themoment.sdk.response.CommonApiResponse

@Tag(name = "Terms", description = "이용 약관 조회와 동의 API. 약관 조회는 로그인 없이, 동의는 로그인(세션 쿠키)이 필요하다.")
@RestController
class TermsController(
    private val queryTermsService: QueryTermsService,
    private val agreeTermsService: AgreeTermsService,
) {
    @Operation(
        summary = "현재 이용 약관 조회",
        description =
            "현재 약관의 버전과 본문(마크다운)을 반환한다. 로그인 없이 호출할 수 있다. " +
                "약관이 개정되면 `version`이 바뀌고, 이전 버전에 동의한 사용자는 `GET /api/v1/auth/me`의 `termsAgreed`가 false가 된다.",
    )
    @ApiResponses(value = [ApiResponse(responseCode = "200", description = "조회 성공")])
    @GetMapping("/api/v1/terms")
    fun terms(): TermsResDto = queryTermsService.execute()

    @Operation(
        summary = "이용 약관 동의",
        description =
            "로그인한 사용자가 현재 약관에 동의했음을 기록한다(동의한 버전과 시각). " +
                "`version`은 조회한 약관의 버전이어야 하며 현재 버전과 다르면 409다. " +
                "이미 같은 버전에 동의했다면 아무것도 바꾸지 않고 성공한다. 동의 여부는 `GET /api/v1/auth/me`의 `termsAgreed`로 확인한다.",
    )
    @ApiResponses(
        value = [
            ApiResponse(responseCode = "200", description = "동의 기록 성공"),
            ApiResponse(responseCode = "400", description = "version이 비어 있음"),
            ApiResponse(responseCode = "401", description = "로그인하지 않음"),
            ApiResponse(responseCode = "409", description = "약관이 개정되어 version이 현재 버전과 다름"),
        ],
    )
    @PutMapping("/api/v1/users/me/terms-agreement")
    fun agree(
        @Valid @RequestBody reqDto: AgreeTermsReqDto,
        @Parameter(hidden = true) session: HttpSession,
    ): CommonApiResponse<*> {
        agreeTermsService.execute(reqDto, session)
        return CommonApiResponse.success("이용 약관에 동의했습니다.")
    }
}
