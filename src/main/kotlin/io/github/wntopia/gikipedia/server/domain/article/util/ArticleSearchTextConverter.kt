package io.github.wntopia.gikipedia.server.domain.article.util

/**
 * 지원하는 위키 문법만 제거한다. 미완성·중첩·미지원 구문은 텍스트로 남긴다.
 *
 * 취소선(`~~텍스트~~`)은 프론트와 문법이 확정되기 전의 임시 기본값이다. 한 줄 안에서 `~~`가 짝이 맞고, 안에 `~~`가 없으며,
 * 내용이 비어 있지 않을 때만 마커를 제거한다. 여는·닫는 마커 바로 앞뒤에 `~`가 더 붙은 경우(`~~~`)도 미지원이고, 빈 내용(`~~ ~~`)은
 * 매치로 소비하지 않아 뒤따르는 취소선의 여는 마커를 가리지 않는다.
 */
object ArticleSearchTextConverter {
    private val whitespace = Regex("[\\p{javaWhitespace}\\p{Z}]+")
    private val strikethrough = Regex("(?<!~)~~(?!~|\\s*~~)((?:(?!~~).)+?)(?<!~)~~(?!~)")

    fun convert(content: String): String =
        content
            .lineSequence()
            .joinToString(" ") { line ->
                stripStrikethrough(stripLinks(stripHeading(line)))
            }.replace(whitespace, " ")
            .trim()

    private fun stripHeading(line: String): String {
        val trimmed = line.trim()
        if (trimmed.length < 5 ||
            !trimmed.startsWith("==") ||
            !trimmed.endsWith("==") ||
            trimmed.startsWith("===") ||
            trimmed.endsWith("===")
        ) {
            return line
        }
        return trimmed.substring(2, trimmed.length - 2).trim().takeIf { it.isNotEmpty() } ?: line
    }

    private fun stripStrikethrough(line: String): String = strikethrough.replace(line, "$1")

    private fun stripLinks(line: String): String =
        buildString {
            var index = 0
            while (index < line.length) {
                if (!line.startsWith("[[", index)) {
                    append(line[index++])
                    continue
                }
                val start = index
                index += 2
                var depth = 1
                var nested = false
                while (index < line.length && depth > 0) {
                    when {
                        line.startsWith("[[", index) -> {
                            depth++
                            nested = true
                            index += 2
                        }
                        line.startsWith("]]", index) -> {
                            depth--
                            index += 2
                        }
                        else -> index++
                    }
                }
                if (depth != 0) {
                    append(line, start, line.length)
                    break
                }
                val label = line.substring(start + 2, index - 2)
                if (!nested && label.isNotBlank() && label.none { it in "[]|" }) {
                    append(label)
                } else {
                    append(line, start, index)
                }
            }
        }
}
