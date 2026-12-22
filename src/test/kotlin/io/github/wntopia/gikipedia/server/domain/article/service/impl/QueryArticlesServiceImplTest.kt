package io.github.wntopia.gikipedia.server.domain.article.service.impl

import io.github.wntopia.gikipedia.server.domain.article.entity.ArticleJpaEntity
import io.github.wntopia.gikipedia.server.domain.article.repository.ArticleRepository
import io.github.wntopia.gikipedia.server.global.config.JpaAuditingConfig
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest
import org.springframework.context.annotation.Import

@DataJpaTest
@Import(JpaAuditingConfig::class, QueryArticlesServiceImpl::class)
class QueryArticlesServiceImplTest {
    @Autowired
    private lateinit var articleRepository: ArticleRepository

    @Autowired
    private lateinit var service: QueryArticlesServiceImpl

    @Test
    fun `모든 문서를 제목 순으로 페이지를 나눠 돌려준다`() {
        listOf("다", "가", "나").forEach {
            articleRepository.saveAndFlush(ArticleJpaEntity(title = it, content = "본문"))
        }

        val first = service.execute(0, 2)
        val second = service.execute(1, 2)

        assertThat(first.items.map { it.title }).containsExactly("가", "나")
        assertThat(first.totalElements).isEqualTo(3)
        assertThat(first.hasNext).isTrue()
        assertThat(second.items.map { it.title }).containsExactly("다")
        assertThat(second.hasNext).isFalse()
    }

    @Test
    fun `문서가 없으면 빈 목록이다`() {
        val result = service.execute(0, 20)

        assertThat(result.items).isEmpty()
        assertThat(result.totalElements).isZero()
        assertThat(result.hasNext).isFalse()
    }
}
