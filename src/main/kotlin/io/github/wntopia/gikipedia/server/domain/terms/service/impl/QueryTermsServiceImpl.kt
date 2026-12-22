package io.github.wntopia.gikipedia.server.domain.terms.service.impl

import io.github.wntopia.gikipedia.server.domain.terms.dto.response.TermsResDto
import io.github.wntopia.gikipedia.server.domain.terms.service.QueryTermsService
import org.springframework.core.io.ClassPathResource
import org.springframework.stereotype.Service

/**
 * 약관을 클래스패스 `terms/current.md`에서 읽는다. 첫 줄이 버전, 나머지가 본문이다.
 * 파일이 없거나 첫 줄이 버전 형식(영문·숫자·`._-` 50자 이내)이 아니면 기동 시점에 실패한다.
 *
 * shortcut: 약관 수정은 파일 교체 + 재배포뿐이다. 관리자 화면에서 고치거나 과거 버전을 보존해야 하면 DB로 옮긴다.
 */
@Service
class QueryTermsServiceImpl : QueryTermsService {
    private val terms: TermsResDto =
        parse(ClassPathResource("terms/current.md").inputStream.use { it.readBytes().decodeToString() })

    override fun execute(): TermsResDto = terms

    companion object {
        // 50자는 users.agreed_terms_version 컬럼 길이. 제목 줄을 버전으로 착각한 파일을 걸러낸다.
        private val VERSION_FORMAT = Regex("[0-9A-Za-z._-]{1,50}")

        internal fun parse(raw: String): TermsResDto {
            val version = raw.substringBefore('\n').trim()
            require(version.matches(VERSION_FORMAT)) {
                "terms/current.md 첫 줄은 약관 버전이어야 합니다(영문·숫자·._- 50자 이내): $version"
            }
            return TermsResDto(version, raw.substringAfter('\n', "").trim())
        }
    }
}
