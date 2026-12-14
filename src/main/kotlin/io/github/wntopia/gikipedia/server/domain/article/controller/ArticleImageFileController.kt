package io.github.wntopia.gikipedia.server.domain.article.controller

import io.github.wntopia.gikipedia.server.domain.article.service.ARTICLE_IMAGE_KEY_PREFIX
import io.github.wntopia.gikipedia.server.global.storage.SeaweedFileReader
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.responses.ApiResponses
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.servlet.http.HttpServletResponse
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@Tag(name = "File", description = "업로드된 파일 조회 API. `seaweedfs.public-url`은 이 경로의 상위(`/api/v1/files`)를 가리켜야 한다.")
@RestController
@RequestMapping("/api/v1/files/$ARTICLE_IMAGE_KEY_PREFIX")
class ArticleImageFileController(
    private val seaweedFileReader: SeaweedFileReader,
) {
    @Operation(
        summary = "문서 대표 이미지 조회",
        description = "문서의 `imageUrl`이 가리키는 이미지 파일 바이트를 그대로 반환한다. 로그인 없이 호출할 수 있다.",
    )
    @ApiResponses(
        value = [
            ApiResponse(responseCode = "200", description = "이미지 바이트"),
            ApiResponse(responseCode = "404", description = "존재하지 않는 파일"),
            ApiResponse(responseCode = "502", description = "저장소에서 파일을 읽지 못함"),
        ],
    )
    @GetMapping("/{filename}")
    fun get(
        @Parameter(description = "파일 이름", example = "0691bdc3-0dbe-40b5-9dfd-211cb26a89ca.png")
        @PathVariable filename: String,
        response: HttpServletResponse,
    ) = seaweedFileReader.copyTo(ARTICLE_IMAGE_KEY_PREFIX, filename, response)
}
