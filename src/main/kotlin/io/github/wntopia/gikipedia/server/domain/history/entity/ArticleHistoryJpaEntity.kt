package io.github.wntopia.gikipedia.server.domain.history.entity

import io.github.wntopia.gikipedia.server.domain.article.entity.ArticleJpaEntity
import io.github.wntopia.gikipedia.server.global.entity.BaseJpaEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.FetchType
import jakarta.persistence.JoinColumn
import jakarta.persistence.ManyToOne
import jakarta.persistence.Table
import jakarta.persistence.UniqueConstraint

/**
 * 위키 문서의 수정 내역(이벤트)을 append-only로 저장하는 엔티티.
 *
 * 이벤트 소싱의 이벤트 스트림에 해당한다. 문서의 현재 상태는 [ArticleJpaEntity]가 스냅샷으로 유지하고, 이 테이블에는 수정이 일어날 때마다 이전 리비전 대비
 * 변경분(diff)을 한 건씩 쌓기만 한다. 특정 시점의 문서 내용을 복원하려면 대상 리비전 이하에서 가장 가까운 스냅샷에 그 이후의 diff를 순서대로 적용한다. 리비전 1은 스냅샷이 본문을 갖고 있어 diff를 읽지 않는다.
 */
@Entity
@Table(
    name = "article_histories",
    uniqueConstraints = [
        UniqueConstraint(
            name = "uk_history_article_revision",
            columnNames = ["article_id", "revision"],
        ),
    ],
)
class ArticleHistoryJpaEntity(
    @field:ManyToOne(fetch = FetchType.LAZY)
    @field:JoinColumn(name = "article_id", nullable = false, updatable = false)
    val article: ArticleJpaEntity,
    /** 문서별 순차 리비전 번호(1부터 시작). diff 순차 적용 및 버전 지칭에 사용된다. */
    @field:Column(name = "revision", nullable = false, updatable = false) val revision: Int,
    /** 수정자 식별자. "학번 + 이름" 형식의 문자열(예: "2412 홍길동"). 리비전 1은 생성자이며, 알 수 없으면 "알 수 없음". 이 기능 이전에 수정된 문서의 리비전 1은 첫 수정자일 수 있다. */
    @field:Column(name = "editor", nullable = false, updatable = false, length = 255) val editor: String,
    /** 이전 리비전 대비 변경분. unified diff(패치) 문자열. 리비전 1은 스냅샷으로 복원하므로 빈 문자열이다(이전 데이터는 전체 추가 diff). */
    @field:Column(name = "diff", nullable = false, updatable = false, columnDefinition = "TEXT")
    val diff: String,
    /** 수정자의 DataGSM 계정 id. `editor` 문자열은 학년이 바뀌면 달라지므로 기여 집계는 이 값을 쓴다. 이전 데이터는 null. */
    @field:Column(name = "editor_user_id", updatable = false) val editorUserId: Long? = null,
    /** 편집 요약. 입력하지 않았으면 null. */
    @field:Column(name = "summary", updatable = false, length = 500) val summary: String? = null,
    /** 가벼운 수정(오탈자 등) 여부. */
    @field:Column(name = "minor_edit", nullable = false, updatable = false) val minorEdit: Boolean = false,
    /** 직전 리비전 대비 글자 수 변화(추가면 양수, 삭제면 음수). 이 기능 이전 데이터는 null. */
    @field:Column(name = "char_delta", updatable = false) val charDelta: Int? = null,
) : BaseJpaEntity()
