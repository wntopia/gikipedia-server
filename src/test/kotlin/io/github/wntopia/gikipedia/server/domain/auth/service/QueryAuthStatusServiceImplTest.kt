package io.github.wntopia.gikipedia.server.domain.auth.service

import io.github.wntopia.gikipedia.server.domain.auth.dto.response.DataGsmUserInfoResDto
import io.github.wntopia.gikipedia.server.domain.auth.service.impl.QueryAuthStatusServiceImpl
import io.github.wntopia.gikipedia.server.domain.terms.dto.response.TermsResDto
import io.github.wntopia.gikipedia.server.domain.terms.service.QueryTermsService
import io.github.wntopia.gikipedia.server.domain.user.entity.UserJpaEntity
import io.github.wntopia.gikipedia.server.domain.user.service.UserRegistrar
import io.github.wntopia.gikipedia.server.global.security.session.AuthenticationReader
import jakarta.servlet.http.HttpSession
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever
import java.time.Instant

class QueryAuthStatusServiceImplTest {
    private val authenticationReader = mock<AuthenticationReader>()
    private val userRegistrar = mock<UserRegistrar>()
    private val queryTermsService = mock<QueryTermsService>()
    private val session = mock<HttpSession>()
    private val service = QueryAuthStatusServiceImpl(authenticationReader, userRegistrar, queryTermsService)

    private val userInfo = DataGsmUserInfoResDto(10L, "a@gsm.hs.kr", "USER", true, null)
    private val user = UserJpaEntity(10L, "홍길동", "USER")

    private fun termsAgreed(): Boolean {
        whenever(authenticationReader.getCurrentUser(session)).thenReturn(userInfo)
        whenever(userRegistrar.findOrRegister(userInfo)).thenReturn(user)
        whenever(queryTermsService.execute()).thenReturn(TermsResDto("v2", "본문"))
        return service.execute(session).termsAgreed
    }

    @Test
    @DisplayName("한 번도 동의하지 않은 사용자는 미동의")
    fun neverAgreed() {
        assertThat(termsAgreed()).isFalse()
    }

    @Test
    @DisplayName("현재 버전에 동의한 사용자는 동의")
    fun agreedToCurrent() {
        user.agreeTerms("v2", Instant.now())

        assertThat(termsAgreed()).isTrue()
    }

    @Test
    @DisplayName("이전 버전에 동의한 사용자는 약관이 개정되면 미동의로 보인다")
    fun agreedToOlderVersion() {
        user.agreeTerms("v1", Instant.now())

        assertThat(termsAgreed()).isFalse()
    }
}
