package io.github.wntopia.gikipedia.server.domain.article.controller

import io.github.wntopia.gikipedia.server.global.storage.SeaweedFileReader
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.springframework.http.MediaType
import org.springframework.test.web.client.MockRestServiceServer
import org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo
import org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.setup.MockMvcBuilders
import org.springframework.web.client.RestClient
import team.themoment.sdk.config.ResponseProperties
import team.themoment.sdk.response.ApiResponseWrapper

/** the-sdk의 응답 래퍼가 이미지 바이트를 CommonApiResponse JSON으로 감싸지 않는지 확인한다. */
class ArticleImageFileControllerTest {
    @Test
    @DisplayName("응답 래퍼가 있어도 이미지 바이트를 그대로 내려준다")
    fun returnsRawBytesThroughSdkWrapper() {
        val builder = RestClient.builder().baseUrl("http://filer")
        val server = MockRestServiceServer.bindTo(builder).build()
        val bytes = byteArrayOf(1, 2, 3)
        server.expect(requestTo("http://filer/articles/a.png")).andRespond(withSuccess(bytes, MediaType.IMAGE_PNG))
        val mockMvc =
            MockMvcBuilders
                .standaloneSetup(ArticleImageFileController(SeaweedFileReader(builder.build())))
                .setControllerAdvice(ApiResponseWrapper(ResponseProperties()))
                .build()

        mockMvc.get("/api/v1/files/articles/a.png").andExpect {
            status { isOk() }
            content { contentType(MediaType.IMAGE_PNG) }
            content { bytes(bytes) }
        }
    }
}
