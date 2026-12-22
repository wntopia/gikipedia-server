package io.github.wntopia.gikipedia.server.domain.terms.controller

import io.github.wntopia.gikipedia.server.domain.terms.dto.response.TermsResDto
import io.github.wntopia.gikipedia.server.domain.terms.service.AgreeTermsService
import io.github.wntopia.gikipedia.server.domain.terms.service.QueryTermsService
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import org.springframework.test.web.servlet.setup.MockMvcBuilders
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean

class TermsControllerValidationTest {
    private val queryTermsService = mock<QueryTermsService>()
    private lateinit var mockMvc: MockMvc

    @BeforeEach
    fun setUp() {
        val validator = LocalValidatorFactoryBean().apply { afterPropertiesSet() }
        mockMvc =
            MockMvcBuilders
                .standaloneSetup(TermsController(queryTermsService, mock<AgreeTermsService>()))
                .setValidator(validator)
                .build()
        whenever(queryTermsService.execute()).thenReturn(TermsResDto("v2", "본문"))
    }

    @Test
    @DisplayName("약관 조회는 버전과 본문을 반환한다")
    fun returnsTerms() {
        mockMvc
            .perform(get("/api/v1/terms"))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.version").value("v2"))
            .andExpect(jsonPath("$.content").value("본문"))
    }

    @Test
    @DisplayName("version이 비어 있으면 400")
    fun rejectsBlankVersion() {
        mockMvc
            .perform(
                put(
                    "/api/v1/users/me/terms-agreement",
                ).contentType(MediaType.APPLICATION_JSON).content("""{"version":" "}"""),
            ).andExpect(status().isBadRequest)
    }
}
