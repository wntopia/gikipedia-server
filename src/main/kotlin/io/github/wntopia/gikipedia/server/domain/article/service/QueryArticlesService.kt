package io.github.wntopia.gikipedia.server.domain.article.service

import io.github.wntopia.gikipedia.server.domain.article.dto.response.ArticleListItemResDto
import io.github.wntopia.gikipedia.server.global.dto.PageResDto

interface QueryArticlesService {
    fun execute(
        page: Int,
        size: Int,
    ): PageResDto<ArticleListItemResDto>
}
