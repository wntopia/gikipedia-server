package io.github.wntopia.gikipedia.server.global.storage

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.springframework.http.HttpMethod
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.mock.web.MockHttpServletResponse
import org.springframework.test.web.client.MockRestServiceServer
import org.springframework.test.web.client.match.MockRestRequestMatchers.method
import org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo
import org.springframework.test.web.client.response.MockRestResponseCreators.withServerError
import org.springframework.test.web.client.response.MockRestResponseCreators.withStatus
import org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess
import org.springframework.web.client.RestClient
import team.themoment.sdk.exception.ExpectedException

class SeaweedFileReaderTest {
    private val builder = RestClient.builder().baseUrl("http://filer")
    private val server = MockRestServiceServer.bindTo(builder).build()
    private val reader = SeaweedFileReader(builder.build())

    @Test
    @DisplayName("filer의 파일 바이트와 content-type을 그대로 옮기고 스크립트 실행을 막는 헤더를 붙인다")
    fun copiesFileFromFiler() {
        val bytes = byteArrayOf(1, 2, 3)
        server
            .expect(requestTo("http://filer/articles/a.png"))
            .andExpect(method(HttpMethod.GET))
            .andRespond(withSuccess(bytes, MediaType.IMAGE_PNG))
        val response = MockHttpServletResponse()

        reader.copyTo("articles", "a.png", response)

        assertThat(response.contentAsByteArray).isEqualTo(bytes)
        assertThat(response.contentType).isEqualTo(MediaType.IMAGE_PNG_VALUE)
        assertThat(response.getHeader("Content-Security-Policy")).contains("sandbox")
        assertThat(response.getHeader("X-Content-Type-Options")).isEqualTo("nosniff")
        server.verify()
    }

    @Test
    @DisplayName("filer에 파일이 없으면 404 ExpectedException을 던진다")
    fun notFound() {
        server.expect(requestTo("http://filer/articles/missing.png")).andRespond(withStatus(HttpStatus.NOT_FOUND))

        assertThatThrownBy { reader.copyTo("articles", "missing.png", MockHttpServletResponse()) }
            .isInstanceOf(ExpectedException::class.java)
            .extracting("statusCode")
            .isEqualTo(HttpStatus.NOT_FOUND)
    }

    @Test
    @DisplayName("filer가 실패하면 502 ExpectedException을 던진다")
    fun filerError() {
        server.expect(requestTo("http://filer/articles/a.png")).andRespond(withServerError())

        assertThatThrownBy { reader.copyTo("articles", "a.png", MockHttpServletResponse()) }
            .isInstanceOf(ExpectedException::class.java)
            .extracting("statusCode")
            .isEqualTo(HttpStatus.BAD_GATEWAY)
    }
}
