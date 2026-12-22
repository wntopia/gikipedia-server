package io.github.wntopia.gikipedia.server.domain.terms.service

import io.github.wntopia.gikipedia.server.domain.auth.dto.response.DataGsmUserInfoResDto
import io.github.wntopia.gikipedia.server.domain.terms.dto.request.AgreeTermsReqDto
import io.github.wntopia.gikipedia.server.domain.terms.dto.response.TermsResDto
import io.github.wntopia.gikipedia.server.domain.terms.service.impl.AgreeTermsServiceImpl
import io.github.wntopia.gikipedia.server.domain.user.entity.UserJpaEntity
import io.github.wntopia.gikipedia.server.domain.user.repository.UserRepository
import io.github.wntopia.gikipedia.server.domain.user.service.UserRegistrar
import io.github.wntopia.gikipedia.server.global.security.session.AuthenticationReader
import jakarta.servlet.http.HttpSession
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import org.springframework.http.HttpStatus
import team.themoment.sdk.exception.ExpectedException
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

class AgreeTermsServiceImplTest {
    private val authenticationReader = mock<AuthenticationReader>()
    private val userRegistrar = mock<UserRegistrar>()
    private val userRepository = mock<UserRepository>()
    private val queryTermsService = mock<QueryTermsService>()
    private val session = mock<HttpSession>()

    private val now = Instant.parse("2026-12-22T01:00:00Z")
    private val service =
        AgreeTermsServiceImpl(
            authenticationReader,
            userRegistrar,
            userRepository,
            queryTermsService,
            Clock.fixed(now, ZoneOffset.UTC),
        )

    private val userInfo = DataGsmUserInfoResDto(10L, "a@gsm.hs.kr", "USER", true, null)
    private val user = UserJpaEntity(10L, "홍길동", "USER")

    private fun status(block: () -> Unit) = (runCatching(block).exceptionOrNull() as ExpectedException).statusCode

    private fun ready() {
        whenever(authenticationReader.getCurrentUser(session)).thenReturn(userInfo)
        whenever(queryTermsService.execute()).thenReturn(TermsResDto("v2", "본문"))
        whenever(userRegistrar.findOrRegister(userInfo)).thenReturn(user)
    }

    @Test
    @DisplayName("로그인하지 않았으면 401")
    fun requiresLogin() {
        whenever(authenticationReader.getCurrentUser(session)).thenReturn(null)

        assertThat(status { service.execute(AgreeTermsReqDto("v2"), session) }).isEqualTo(HttpStatus.UNAUTHORIZED)
    }

    @Test
    @DisplayName("현재 버전에 동의하면 버전과 시각을 기록한다")
    fun recordsVersionAndTime() {
        ready()

        service.execute(AgreeTermsReqDto("v2"), session)

        assertThat(user.agreedTermsVersion).isEqualTo("v2")
        assertThat(user.termsAgreedAt).isEqualTo(now)
        verify(userRepository).save(user)
    }

    @Test
    @DisplayName("현재 버전이 아닌 버전에 동의하면 409이고 기록하지 않는다")
    fun rejectsStaleVersion() {
        ready()

        assertThat(status { service.execute(AgreeTermsReqDto("v1"), session) }).isEqualTo(HttpStatus.CONFLICT)
        assertThat(user.agreedTermsVersion).isNull()
        verify(userRepository, never()).save(user)
    }

    @Test
    @DisplayName("이미 같은 버전에 동의했으면 최초 동의 시각을 유지한다")
    fun keepsFirstAgreementTime() {
        ready()
        val first = Instant.parse("2026-12-01T00:00:00Z")
        user.agreeTerms("v2", first)

        service.execute(AgreeTermsReqDto("v2"), session)

        assertThat(user.termsAgreedAt).isEqualTo(first)
        verify(userRepository, never()).save(user)
    }
}
