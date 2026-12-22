package io.github.wntopia.gikipedia.server.domain.terms.service.impl

import io.github.wntopia.gikipedia.server.domain.terms.dto.request.AgreeTermsReqDto
import io.github.wntopia.gikipedia.server.domain.terms.service.AgreeTermsService
import io.github.wntopia.gikipedia.server.domain.terms.service.QueryTermsService
import io.github.wntopia.gikipedia.server.domain.user.repository.UserRepository
import io.github.wntopia.gikipedia.server.domain.user.service.UserRegistrar
import io.github.wntopia.gikipedia.server.global.security.session.AuthenticationReader
import jakarta.servlet.http.HttpSession
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import team.themoment.sdk.exception.ExpectedException
import java.time.Clock
import java.time.Instant

@Service
class AgreeTermsServiceImpl(
    private val authenticationReader: AuthenticationReader,
    private val userRegistrar: UserRegistrar,
    private val userRepository: UserRepository,
    private val queryTermsService: QueryTermsService,
    private val clock: Clock,
) : AgreeTermsService {
    override fun execute(
        reqDto: AgreeTermsReqDto,
        session: HttpSession,
    ) {
        val userInfo =
            authenticationReader.getCurrentUser(session)
                ?: throw ExpectedException("인증이 필요합니다.", HttpStatus.UNAUTHORIZED)
        val currentVersion = queryTermsService.execute().version
        // 사용자가 읽은 버전과 지금 버전이 다르면 읽지 않은 약관에 동의한 것이 되므로 거절한다.
        if (reqDto.version != currentVersion) {
            throw ExpectedException("약관이 개정되었습니다. 현재 약관(버전 $currentVersion)을 다시 확인해 주세요.", HttpStatus.CONFLICT)
        }
        val user =
            userRegistrar.findOrRegister(userInfo) ?: throw ExpectedException("인증이 필요합니다.", HttpStatus.UNAUTHORIZED)
        if (user.hasAgreedTo(currentVersion)) return // 멱등: 최초 동의 시각을 유지한다.
        user.agreeTerms(currentVersion, Instant.now(clock))
        userRepository.save(user)
    }
}
