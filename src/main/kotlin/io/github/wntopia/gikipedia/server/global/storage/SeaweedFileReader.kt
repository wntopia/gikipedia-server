package io.github.wntopia.gikipedia.server.global.storage

import jakarta.servlet.http.HttpServletResponse
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.stereotype.Component
import org.springframework.web.client.RestClient
import org.springframework.web.client.RestClientException
import team.themoment.sdk.exception.ExpectedException

/**
 * filer는 내부망에만 있고 인증·TLS가 없으므로, 브라우저 요청을 받아 filer에서 읽은 파일을 그대로 흘려보낸다.
 *
 * 응답 본문을 [HttpServletResponse]에 직접 쓰는 이유: the-sdk의 ResponseBodyAdvice가 컨트롤러 반환값을
 * CommonApiResponse JSON으로 감싸 버리기 때문이다.
 */
@Component
class SeaweedFileReader(
    private val filerClient: RestClient,
) {
    fun copyTo(
        keyPrefix: String,
        filename: String,
        response: HttpServletResponse,
    ) {
        try {
            filerClient
                .get()
                .uri("/{prefix}/{filename}", keyPrefix, filename)
                .exchange { _, filerResponse ->
                    if (filerResponse.statusCode.isSameCodeAs(HttpStatus.NOT_FOUND)) {
                        throw ExpectedException("존재하지 않는 파일입니다.", HttpStatus.NOT_FOUND)
                    }
                    if (!filerResponse.statusCode.is2xxSuccessful) {
                        throw ExpectedException("파일을 불러오지 못했습니다.", HttpStatus.BAD_GATEWAY)
                    }
                    response.contentType =
                        filerResponse.headers.contentType?.toString() ?: MediaType.APPLICATION_OCTET_STREAM_VALUE
                    filerResponse.headers.contentLength
                        .takeIf { it >= 0 }
                        ?.let { response.setContentLengthLong(it) }
                    // 키가 업로드마다 새 UUID라 같은 URL의 내용이 바뀌지 않는다.
                    response.setHeader(HttpHeaders.CACHE_CONTROL, "public, max-age=31536000, immutable")
                    // 업로드 시 content-type을 검증하지 않으므로, HTML/SVG가 올라와도 우리 origin에서 스크립트가 돌지 않게 막는다.
                    response.setHeader("Content-Security-Policy", "default-src 'none'; sandbox")
                    response.setHeader("X-Content-Type-Options", "nosniff")
                    filerResponse.body.use { it.transferTo(response.outputStream) }
                }
        } catch (exception: RestClientException) {
            throw ExpectedException("파일을 불러오지 못했습니다.", HttpStatus.BAD_GATEWAY)
        }
    }
}
