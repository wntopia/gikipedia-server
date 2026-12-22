package io.github.wntopia.gikipedia.server.domain.terms.service

import io.github.wntopia.gikipedia.server.domain.terms.service.impl.QueryTermsServiceImpl
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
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

    @Test
    @DisplayName("버전과 본문을 분리한다")
    fun parsesVersionAndBody() {
        val terms = QueryTermsServiceImpl.parse("v1.2-a_b\n\n본문\n")

        assertThat(terms.version).isEqualTo("v1.2-a_b")
        assertThat(terms.content).isEqualTo("본문")
    }

    @Test
    @DisplayName("첫 줄이 버전 형식이 아니면(제목, 50자 초과, 빈 줄) 실패한다")
    fun rejectsInvalidVersionLine() {
        listOf("# 기키피디아 이용 약관\n본문", "a".repeat(51) + "\n본문", "\n본문", "").forEach {
            assertThatThrownBy { QueryTermsServiceImpl.parse(it) }.isInstanceOf(IllegalArgumentException::class.java)
        }
        assertThat(QueryTermsServiceImpl.parse("a".repeat(50) + "\n본문").version).hasSize(50)
    }
}
