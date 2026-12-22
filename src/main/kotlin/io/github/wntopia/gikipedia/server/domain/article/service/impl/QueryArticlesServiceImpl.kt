package io.github.wntopia.gikipedia.server.domain.article.service.impl

import io.github.wntopia.gikipedia.server.domain.article.dto.response.ArticleListItemResDto
import io.github.wntopia.gikipedia.server.domain.article.repository.ArticleRepository
import io.github.wntopia.gikipedia.server.domain.article.service.QueryArticlesService
import io.github.wntopia.gikipedia.server.global.dto.PageResDto
import org.springframework.data.domain.PageRequest
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class QueryArticlesServiceImpl(
    private val articleRepository: ArticleRepository,
) : QueryArticlesService {
    @Transactional(readOnly = true)
    override fun execute(
        page: Int,
        size: Int,
    ): PageResDto<ArticleListItemResDto> {
        val result = articleRepository.findAllOrderByTitle(PageRequest.of(page, size))
        return PageResDto(
            result.content.map(ArticleListItemResDto::from),
            page,
            size,
            result.totalElements,
            result.hasNext(),
        )
    }
}
