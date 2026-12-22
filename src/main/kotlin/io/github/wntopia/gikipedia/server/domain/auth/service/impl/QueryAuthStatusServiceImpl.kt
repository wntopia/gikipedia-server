package io.github.wntopia.gikipedia.server.domain.auth.service.impl

import io.github.wntopia.gikipedia.server.domain.auth.dto.response.AuthStatusResDto
import io.github.wntopia.gikipedia.server.domain.auth.service.QueryAuthStatusService
import io.github.wntopia.gikipedia.server.domain.terms.service.QueryTermsService
import io.github.wntopia.gikipedia.server.domain.user.service.UserRegistrar
import io.github.wntopia.gikipedia.server.global.security.session.AuthenticationReader
import jakarta.servlet.http.HttpSession
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import team.themoment.sdk.exception.ExpectedException

@Service
class QueryAuthStatusServiceImpl(
    private val authenticationReader: AuthenticationReader,
    private val userRegistrar: UserRegistrar,
    private val queryTermsService: QueryTermsService,
) : QueryAuthStatusService {
    override fun execute(session: HttpSession): AuthStatusResDto {
        val userInfo =
            authenticationReader.getCurrentUser(session)
                ?: throw ExpectedException("인증이 필요합니다.", HttpStatus.UNAUTHORIZED)
        val user = userRegistrar.findOrRegister(userInfo)
        return AuthStatusResDto(
            true,
            userInfo,
            user?.createdAt,
            user?.hasAgreedTo(queryTermsService.execute().version) ?: false,
        )
    }
}
