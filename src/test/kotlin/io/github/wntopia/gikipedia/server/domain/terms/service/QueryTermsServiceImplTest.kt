package io.github.wntopia.gikipedia.server.domain.terms.service

import io.github.wntopia.gikipedia.server.domain.terms.service.impl.QueryTermsServiceImpl
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

class QueryTermsServiceImplTest {
    @Test
    @DisplayName("클래스패스 약관 파일의 첫 줄을 버전으로, 나머지를 본문으로 읽는다")
    fun readsVersionAndContent() {
        val terms = QueryTermsServiceImpl().execute()

        assertThat(terms.version).isNotBlank().doesNotContain("\n")
        assertThat(terms.content).isNotBlank().doesNotStartWith(terms.version)
    }
}
