package io.github.wntopia.gikipedia.server.global.config

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.DefaultApplicationArguments
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest
import org.springframework.boot.persistence.autoconfigure.EntityScan
import org.springframework.context.annotation.Import
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.transaction.annotation.Propagation
import org.springframework.transaction.annotation.Transactional
import java.sql.Timestamp
import java.time.Instant
import javax.sql.DataSource

/** #47: 본문이 담긴 이벤트(JSON 255자 초과)를 `event_publication`에 기록할 수 있어야 문서 저장이 롤백되지 않는다. */
@DataJpaTest
@Import(JpaAuditingConfig::class)
// 운영과 같이 Hibernate가 Spring Modulith 엔티티로 event_publication을 만들게 한다(serialized_event VARCHAR(255)).
@EntityScan(basePackages = ["io.github.wntopia.gikipedia.server", "org.springframework.modulith.events.jpa"])
// 스키마 변경은 별도 커넥션에서 실행되므로 테스트 트랜잭션으로 감싸지 않는다.
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class EventPublicationSchemaFixTest {
    @Autowired
    private lateinit var dataSource: DataSource

    @Autowired
    private lateinit var jdbcTemplate: JdbcTemplate

    @Test
    fun `기동 시 serialized_event를 넓혀 255자를 넘는 이벤트도 기록된다`() {
        assertThatThrownBy { insertPublication("x".repeat(300)) }
            .isInstanceOf(DataIntegrityViolationException::class.java)

        val fix = EventPublicationSchemaFix(dataSource)
        fix.run(DefaultApplicationArguments())
        fix.run(DefaultApplicationArguments()) // 매 기동마다 실행되므로 이미 넓힌 뒤에도 실패하지 않아야 한다.

        val longEvent = "x".repeat(100_000)
        insertPublication(longEvent)
        assertThat(jdbcTemplate.queryForObject("SELECT serialized_event FROM event_publication", String::class.java))
            .isEqualTo(longEvent)
    }

    private fun insertPublication(serializedEvent: String) {
        jdbcTemplate.update(
            "INSERT INTO event_publication " +
                "(id, event_type, listener_id, publication_date, serialized_event, completion_attempts) " +
                "VALUES (?, ?, ?, ?, ?, 0)",
            ByteArray(16), // 행이 하나뿐이라 고정 id로 충분하다.
            "ArticleUpdatedEvent",
            "listener",
            Timestamp.from(Instant.now()),
            serializedEvent,
        )
    }
}
