package io.github.wntopia.gikipedia.server.domain.terms.service

import io.github.wntopia.gikipedia.server.domain.terms.dto.response.TermsResDto

interface QueryTermsService {
    fun execute(): TermsResDto
}
