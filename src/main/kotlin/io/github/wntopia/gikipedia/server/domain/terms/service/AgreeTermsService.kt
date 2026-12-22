package io.github.wntopia.gikipedia.server.domain.terms.service

import io.github.wntopia.gikipedia.server.domain.terms.dto.request.AgreeTermsReqDto
import jakarta.servlet.http.HttpSession

interface AgreeTermsService {
    fun execute(
        reqDto: AgreeTermsReqDto,
        session: HttpSession,
    )
}
