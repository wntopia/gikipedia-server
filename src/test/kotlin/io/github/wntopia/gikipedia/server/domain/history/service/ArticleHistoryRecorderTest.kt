package io.github.wntopia.gikipedia.server.domain.history.service

import io.github.wntopia.gikipedia.server.domain.article.entity.ArticleJpaEntity
import io.github.wntopia.gikipedia.server.domain.history.dto.EditMetadata
import io.github.wntopia.gikipedia.server.domain.history.entity.ArticleHistoryJpaEntity
import io.github.wntopia.gikipedia.server.domain.history.entity.ArticleSnapshotJpaEntity
import io.github.wntopia.gikipedia.server.domain.history.event.ArticleUpdatedEvent
import io.github.wntopia.gikipedia.server.domain.history.repository.ArticleHistoryRepository
import io.github.wntopia.gikipedia.server.domain.history.repository.ArticleSnapshotRepository
import io.github.wntopia.gikipedia.server.domain.user.service.ContributionRecorder
import io.github.wntopia.gikipedia.server.global.diff.ArticleDiff
import io.github.wntopia.gikipedia.server.global.security.session.EditorIdentity
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.argumentCaptor
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import org.springframework.context.ApplicationEventPublisher
import org.springframework.test.util.ReflectionTestUtils
import java.time.Instant

/** 히스토리 기록 로직 검증: 최초 수정 baseline 확정, 스냅샷 주기, 변화 없음 처리, 이벤트 발행. */
class ArticleHistoryRecorderTest {
    private val articleDiff = ArticleDiff()
    private val historyRepository = mock<ArticleHistoryRepository>()
    private val snapshotRepository = mock<ArticleSnapshotRepository>()
    private val eventPublisher = mock<ApplicationEventPublisher>()
    private val contributionRecorder = mock<ContributionRecorder>()

    // snapshotInterval = 3 → 스냅샷 리비전: 1, 4, 7...
    private val recorder =
        ArticleHistoryRecorder(
            historyRepository,
            snapshotRepository,
            articleDiff,
            eventPublisher,
            contributionRecorder,
            3,
        )

    private val article = ArticleJpaEntity(title = "제목", content = "무관")

    @BeforeEach
    fun setUp() {
        ReflectionTestUtils.setField(article, "id", 1L)
        // 이벤트 발행 시 buildEvent()가 createdAt/updatedAt을 requireNotNull로 확인하므로,
        // 실제 영속화 후 JPA 감사가 채우는 값을 테스트에서도 미리 채워둔다.
        ReflectionTestUtils.setField(article, "createdAt", Instant.now())
        ReflectionTestUtils.setField(article, "updatedAt", Instant.now())
    }

    @Test
    @DisplayName("최초 수정 시 생성 시점 내용을 리비전 1 스냅샷으로 확정하고 새 내용을 리비전 2로 쌓는다")
    fun firstEditCreatesBaseline() {
        whenever(historyRepository.findTopByArticleIdOrderByRevisionDesc(1L)).thenReturn(null)

        val newRevision =
            recorder.record(
                article,
                before = "원본",
                after = "수정본",
                editor = EditorIdentity(1L, "2412 홍길동"),
            )

        assertThat(newRevision).isEqualTo(2)

        val historyCaptor = argumentCaptor<ArticleHistoryJpaEntity>()
        verify(historyRepository, org.mockito.kotlin.times(2)).save(historyCaptor.capture())
        assertThat(historyCaptor.allValues.map { it.revision }).containsExactly(1, 2)

        val snapshotCaptor = argumentCaptor<ArticleSnapshotJpaEntity>()
        verify(snapshotRepository).save(snapshotCaptor.capture())
        assertThat(snapshotCaptor.firstValue.revision).isEqualTo(1)
        assertThat(snapshotCaptor.firstValue.content).isEqualTo("원본")
    }

    @Test
    @DisplayName("생성 시 생성자 라벨·계정 id로 리비전 1 히스토리 행과 스냅샷을 기록한다")
    fun recordsCreationAsRevisionOne() {
        val created = ArticleJpaEntity(title = "제목", content = "원본", createdByUserId = 7L)

        recorder.recordCreation(created, EditorIdentity(7L, "2412 홍길동"))

        val historyCaptor = argumentCaptor<ArticleHistoryJpaEntity>()
        verify(historyRepository).save(historyCaptor.capture())
        val history = historyCaptor.firstValue
        assertThat(history.revision).isEqualTo(1)
        assertThat(history.editor).isEqualTo("2412 홍길동")
        assertThat(history.editorUserId).isEqualTo(7L)
        assertThat(history.charDelta).isEqualTo(2)
        // 리비전 1은 스냅샷에서 복원하므로 diff는 비운다(본문이 TEXT 한도에 가까워도 생성이 실패하지 않게).
        assertThat(history.diff).isEmpty()
        val snapshotCaptor = argumentCaptor<ArticleSnapshotJpaEntity>()
        verify(snapshotRepository).save(snapshotCaptor.capture())
        assertThat(snapshotCaptor.firstValue.revision).isEqualTo(1)
        assertThat(snapshotCaptor.firstValue.content).isEqualTo("원본")
        // Mongo baseline 이벤트는 생성 서비스가 따로 발행한다.
        verify(eventPublisher, never()).publishEvent(any<Any>())
    }

    @Test
    @DisplayName("비로그인 생성은 라벨을 '알 수 없음'으로, 계정 id는 없이 기록한다")
    fun recordsAnonymousCreationWithUnknownLabel() {
        recorder.recordCreation(ArticleJpaEntity(title = "제목", content = "원본"), null)

        val captor = argumentCaptor<ArticleHistoryJpaEntity>()
        verify(historyRepository).save(captor.capture())
        assertThat(captor.firstValue.editor).isEqualTo(ArticleHistoryRecorder.UNKNOWN_EDITOR_LABEL)
        assertThat(captor.firstValue.editorUserId).isNull()
    }

    @Test
    @DisplayName("학생이 아닌 계정이 만들면 라벨은 모르지만 계정 id는 articles의 생성자 id로 남긴다")
    fun recordsNonStudentCreatorIdWithUnknownLabel() {
        recorder.recordCreation(ArticleJpaEntity(title = "제목", content = "원본", createdByUserId = 9L), null)

        val captor = argumentCaptor<ArticleHistoryJpaEntity>()
        verify(historyRepository).save(captor.capture())
        assertThat(captor.firstValue.editor).isEqualTo(ArticleHistoryRecorder.UNKNOWN_EDITOR_LABEL)
        assertThat(captor.firstValue.editorUserId).isEqualTo(9L)
    }

    @Test
    @DisplayName("생성 항목이 있는 문서의 첫 수정은 리비전 2만 쌓고 리비전 1은 다시 만들지 않는다")
    fun firstEditAfterCreationEntryOnlyAppendsRevisionTwo() {
        whenever(historyRepository.findTopByArticleIdOrderByRevisionDesc(1L))
            .thenReturn(ArticleHistoryJpaEntity(article, 1, "2412 홍길동", "diff"))

        val newRevision =
            recorder.record(
                article,
                before = "원본",
                after = "수정본",
                editor = EditorIdentity(8L, "2501 김철수"),
            )

        assertThat(newRevision).isEqualTo(2)
        val captor = argumentCaptor<ArticleHistoryJpaEntity>()
        verify(historyRepository).save(captor.capture())
        assertThat(captor.firstValue.revision).isEqualTo(2)
        assertThat(captor.firstValue.editor).isEqualTo("2501 김철수")
        verify(snapshotRepository, never()).save(any())
    }

    @Test
    @DisplayName("생성 항목이 없던 이전 문서의 첫 수정은 리비전 1 생성자를 '알 수 없음'으로 남긴다")
    fun legacyBaselineDoesNotAttributeCreationToFirstEditor() {
        whenever(historyRepository.findTopByArticleIdOrderByRevisionDesc(1L)).thenReturn(null)

        recorder.record(article, before = "원본", after = "수정본", editor = EditorIdentity(1L, "2412 홍길동"))

        val captor = argumentCaptor<ArticleHistoryJpaEntity>()
        verify(historyRepository, org.mockito.kotlin.times(2)).save(captor.capture())
        assertThat(captor.firstValue.revision).isEqualTo(1)
        assertThat(captor.firstValue.editor).isEqualTo(ArticleHistoryRecorder.UNKNOWN_EDITOR_LABEL)
        assertThat(captor.secondValue.editor).isEqualTo("2412 홍길동")
    }

    @Test
    @DisplayName("content 변화가 없으면 리비전을 만들지 않지만, 이미지 등 다른 필드가 바뀌었을 수 있으므로 현재 리비전으로 동기화 이벤트는 다시 발행한다")
    fun noContentChangeStillPublishesEventWithCurrentRevision() {
        whenever(historyRepository.findTopByArticleIdOrderByRevisionDesc(1L))
            .thenReturn(ArticleHistoryJpaEntity(article, 4, "e", "diff"))

        val newRevision = recorder.record(article, before = "같음", after = "같음", editor = EditorIdentity(1L, "e"))

        assertThat(newRevision).isNull()
        verify(historyRepository, never()).save(any())

        val eventCaptor = argumentCaptor<ArticleUpdatedEvent>()
        verify(eventPublisher).publishEvent(eventCaptor.capture())
        assertThat(eventCaptor.firstValue.articleId).isEqualTo(1L)
        assertThat(eventCaptor.firstValue.revision).isEqualTo(4)
    }

    @Test
    @DisplayName("한 번도 수정 안 된 문서에서 content 변화가 없으면 baseline 리비전(1)으로 동기화 이벤트를 발행한다")
    fun noContentChangeOnNeverEditedArticlePublishesBaselineRevision() {
        whenever(historyRepository.findTopByArticleIdOrderByRevisionDesc(1L)).thenReturn(null)

        val newRevision = recorder.record(article, before = "같음", after = "같음", editor = EditorIdentity(1L, "e"))

        assertThat(newRevision).isNull()
        val eventCaptor = argumentCaptor<ArticleUpdatedEvent>()
        verify(eventPublisher).publishEvent(eventCaptor.capture())
        assertThat(eventCaptor.firstValue.revision).isEqualTo(1)
    }

    @Test
    @DisplayName("스냅샷 주기(interval=3)에 해당하는 리비전에서만 스냅샷을 저장한다")
    fun snapshotOnlyAtInterval() {
        // 직전 최신 리비전이 3 → 이번엔 리비전 4 (스냅샷 대상)
        whenever(historyRepository.findTopByArticleIdOrderByRevisionDesc(1L))
            .thenReturn(ArticleHistoryJpaEntity(article, 3, "e", "diff"))

        val newRevision = recorder.record(article, before = "X", after = "Y", editor = EditorIdentity(1L, "e"))

        assertThat(newRevision).isEqualTo(4)
        val snapshotCaptor = argumentCaptor<ArticleSnapshotJpaEntity>()
        verify(snapshotRepository).save(snapshotCaptor.capture())
        assertThat(snapshotCaptor.firstValue.revision).isEqualTo(4)
    }

    @Test
    @DisplayName("스냅샷 주기가 아닌 리비전에서는 diff만 쌓고 스냅샷은 저장하지 않는다")
    fun noSnapshotOffInterval() {
        // 직전 최신 리비전이 4 → 이번엔 리비전 5 (스냅샷 아님)
        whenever(historyRepository.findTopByArticleIdOrderByRevisionDesc(1L))
            .thenReturn(ArticleHistoryJpaEntity(article, 4, "e", "diff"))

        val newRevision = recorder.record(article, before = "X", after = "Y", editor = EditorIdentity(1L, "e"))

        assertThat(newRevision).isEqualTo(5)
        verify(snapshotRepository, never()).save(any())
    }

    @Test
    @DisplayName("새 리비전 커밋 후 Mongo 동기화 이벤트를 발행한다")
    fun publishesEvent() {
        whenever(historyRepository.findTopByArticleIdOrderByRevisionDesc(1L))
            .thenReturn(ArticleHistoryJpaEntity(article, 4, "e", "diff"))

        recorder.record(article, before = "X", after = "Y", editor = EditorIdentity(1L, "e"))

        val eventCaptor = argumentCaptor<ArticleUpdatedEvent>()
        verify(eventPublisher).publishEvent(eventCaptor.capture())
        assertThat(eventCaptor.firstValue.articleId).isEqualTo(1L)
        assertThat(eventCaptor.firstValue.revision).isEqualTo(5)
    }

    @Test
    @DisplayName("새 리비전이 생기면 편집자의 수정 기여를 기록한다")
    fun recordsContributionOnNewRevision() {
        whenever(historyRepository.findTopByArticleIdOrderByRevisionDesc(1L)).thenReturn(null)

        recorder.record(article, before = "원본", after = "수정본", editor = EditorIdentity(7L, "2412 홍길동"))

        verify(contributionRecorder).recordEdit(7L, 1L, 2)
    }

    @Test
    @DisplayName("내용이 같아 리비전이 생기지 않으면 기여를 기록하지 않는다")
    fun skipsContributionWithoutNewRevision() {
        whenever(historyRepository.findTopByArticleIdOrderByRevisionDesc(1L)).thenReturn(null)

        recorder.record(article, before = "같음", after = "같음", editor = EditorIdentity(7L, "2412 홍길동"))

        verify(contributionRecorder, never()).recordEdit(any(), any(), any())
    }

    @Test
    @DisplayName("편집 요약·가벼운 수정 여부·글자 수 변화를 리비전에 저장하고, 요약은 다듬어서 저장한다")
    fun storesEditMetadataAndCharDelta() {
        whenever(historyRepository.findTopByArticleIdOrderByRevisionDesc(1L)).thenReturn(null)

        recorder.record(
            article,
            before = "가나다라",
            after = "가나",
            editor = EditorIdentity(7L, "2412 홍길동"),
            metadata = EditMetadata("  오탈자 수정  ", true),
        )

        val captor = argumentCaptor<ArticleHistoryJpaEntity>()
        verify(historyRepository, org.mockito.kotlin.times(2)).save(captor.capture())
        val baseline = captor.firstValue
        val edit = captor.secondValue
        assertThat(baseline.charDelta).isEqualTo(4) // 생성 시점 4글자
        assertThat(baseline.diff).isEmpty()
        assertThat(baseline.summary).isNull()
        assertThat(edit.summary).isEqualTo("오탈자 수정")
        assertThat(edit.minorEdit).isTrue()
        assertThat(edit.charDelta).isEqualTo(-2)
        assertThat(edit.editorUserId).isEqualTo(7L)
    }

    @Test
    @DisplayName("요약을 보내지 않으면 null, 가벼운 수정은 false로 저장한다")
    fun defaultsWhenMetadataOmitted() {
        whenever(historyRepository.findTopByArticleIdOrderByRevisionDesc(1L)).thenReturn(null)

        recorder.record(article, before = "원본", after = "수정본", editor = EditorIdentity(7L, "2412 홍길동"))

        val captor = argumentCaptor<ArticleHistoryJpaEntity>()
        verify(historyRepository, org.mockito.kotlin.times(2)).save(captor.capture())
        assertThat(captor.secondValue.summary).isNull()
        assertThat(captor.secondValue.minorEdit).isFalse()
    }

    @Test
    @DisplayName("글자 수 변화는 UTF-16 길이가 아니라 코드포인트 기준으로 센다")
    fun countsCodePointsForCharDelta() {
        whenever(historyRepository.findTopByArticleIdOrderByRevisionDesc(1L)).thenReturn(null)

        recorder.record(article, before = "가", after = "가😀", editor = EditorIdentity(7L, "2412 홍길동"))

        val captor = argumentCaptor<ArticleHistoryJpaEntity>()
        verify(historyRepository, org.mockito.kotlin.times(2)).save(captor.capture())
        assertThat(captor.secondValue.charDelta).isEqualTo(1) // 이모지 한 글자 = +1 (UTF-16이면 +2)
    }
}
