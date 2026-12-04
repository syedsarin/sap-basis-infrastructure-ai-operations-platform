package com.sapbasis.ops.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sapbasis.ops.config.AppProperties;
import com.sapbasis.ops.dto.AiTroubleshootResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

/**
 * Unit tests for {@link AiTroubleshooterService} covering all 9 KB cases, OpenAI integration,
 * and automatic rule-based fallback.
 */
class AiTroubleshooterServiceTest {

    private AppProperties appProperties;
    private ObjectMapper objectMapper;
    private RestClient.Builder restClientBuilder;
    private MockRestServiceServer mockServer;
    private AiTroubleshooterService service;

    @BeforeEach
    void setUp() {
        appProperties = new AppProperties();
        appProperties.getAi().setOpenAiApiKey("");
        appProperties.getAi().setOpenAiUrl("https://api.openai.com/v1/chat/completions");
        objectMapper = new ObjectMapper();
        restClientBuilder = RestClient.builder();
        mockServer = MockRestServiceServer.bindTo(restClientBuilder).build();
        service = new AiTroubleshooterService(appProperties, objectMapper, restClientBuilder.build());
    }

    @Test
    void matchesAllNineRuleBasedCasesAndGeneralFallbackWithoutApiKey() {
        assertThat(service.listSampleCases().cases()).hasSize(9);

        record CaseSample(String snippet, String expectedKey) {
        }

        var samples = java.util.List.of(
                new CaseSample("TSV_TNEW_PAGE_ALLOC_FAILED in ZFI_GL_EXTRACT_ALL", "TSV_TNEW_PAGE_ALLOC_FAILED"),
                new CaseSample("RFC_COMMUNICATION_FAILURE CPIC return code 020 on sapgw01", "RFC_COMMUNICATION_FAILURE"),
                new CaseSample("SQLDBC error -10709 connection failed to HANA 30015", "HANA_DB_CONNECTION_FAILURE"),
                new CaseSample("SQL error 129 statement memory limit in ACDOCA", "SQL_ERROR_129_HANA_ALLOC"),
                new CaseSample("Exclusive lock wait on BKPF causing V1 update delay SM12 SM13", "DB_LOCK_CONTENTION"),
                new CaseSample("TIME_OUT exceeded max_wprun_time Stop Workprocess", "WP_TERMINATION_OR_TIMEOUT"),
                new CaseSample("SM37 batch job cancelled in BTC work process", "BACKGROUND_JOB_CANCELLED"),
                new CaseSample("Missing authorization S_RFC and S_TABU_DIS in SU53", "AUTHORIZATION_FAILURE"),
                new CaseSample("ASCS dispatcher startup failed with signal during instance shutdown", "SYSTEM_STARTUP_SHUTDOWN_ERROR")
        );

        for (CaseSample sample : samples) {
            AiTroubleshootResponse resp = service.troubleshootError(sample.snippet(), "");
            assertThat(resp.dataSource()).isEqualTo("AI_ADVISORY");
            assertThat(resp.engineMode()).isEqualTo("rule_based");
            assertThat(resp.verificationRequired()).isTrue();
            assertThat(resp.matchedKey()).isEqualTo(sample.expectedKey());
            assertThat(resp.disclaimer()).containsIgnoringCase("advisory");
        }

        AiTroubleshootResponse generic = service.troubleshootError("UNRECOGNIZED_CUSTOM_MSG_999", "extra context");
        assertThat(generic.matchedKey()).isEqualTo("GENERAL_BASIS_TRIAGE");
        assertThat(generic.confidenceLevel()).isEqualTo("Low");
        assertThat(generic.engineMode()).isEqualTo("rule_based");
    }

    @Test
    void usesOpenAiWhenConfiguredAndFallsBackCleanlyOnHttpErrorOrBadJson() {
        appProperties.getAi().setOpenAiApiKey("test-key-not-real");

        String openAiPayload = """
                {
                  "choices": [{
                    "message": {
                      "content": "{\\"title\\":\\"OpenAI RFC Diagnosis\\",\\"explanation\\":\\"Gateway unreachable.\\",\\"confidence_level\\":\\"High\\",\\"detected_facts\\":[\\"CPIC 020 detected\\"],\\"possible_root_causes\\":[{\\"cause\\":\\"Target down\\",\\"confidence\\":\\"90%\\"}],\\"potential_impact\\":\\"Batch delayed\\",\\"recommended_steps\\":[\\"Check SM59\\"],\\"safe_corrective_actions\\":[\\"Verify target instance\\"],\\"relevant_tcodes\\":[{\\"code\\":\\"SM59\\",\\"description\\":\\"RFC\\",\\"relevance\\":\\"Test link\\"}],\\"verification_checklist\\":[\\"Confirm SM59 ping OK\\"]}"
                    }
                  }]
                }
                """;

        mockServer.expect(requestTo("https://api.openai.com/v1/chat/completions"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess(openAiPayload, MediaType.APPLICATION_JSON));

        AiTroubleshootResponse aiResp = service.troubleshootError("RFC_COMMUNICATION_FAILURE CPIC 020", "");
        mockServer.verify();
        assertThat(aiResp.engineMode()).isEqualTo("openai");
        assertThat(aiResp.matchedKey()).isEqualTo("OPENAI_ANALYSIS");
        assertThat(aiResp.dataSource()).isEqualTo("AI_ADVISORY");
        assertThat(aiResp.verificationRequired()).isTrue();

        // Simulate upstream API failure -> graceful fallback to rule-based
        mockServer.reset();
        mockServer.expect(requestTo("https://api.openai.com/v1/chat/completions"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withServerError());

        AiTroubleshootResponse fallback = service.troubleshootError("TSV_TNEW_PAGE_ALLOC_FAILED dump", "");
        mockServer.verify();
        assertThat(fallback.engineMode()).isEqualTo("rule_based");
        assertThat(fallback.matchedKey()).isEqualTo("TSV_TNEW_PAGE_ALLOC_FAILED");

        // Simulate malformed JSON from OpenAI -> graceful fallback to rule-based
        mockServer.reset();
        mockServer.expect(requestTo("https://api.openai.com/v1/chat/completions"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess("{\"choices\":[{\"message\":{\"content\":\"NOT_JSON\"}}]}", MediaType.APPLICATION_JSON));

        AiTroubleshootResponse badJsonFallback = service.troubleshootError("SQLDBC -10709 HANA error", "");
        mockServer.verify();
        assertThat(badJsonFallback.engineMode()).isEqualTo("rule_based");
        assertThat(badJsonFallback.matchedKey()).isEqualTo("HANA_DB_CONNECTION_FAILURE");
    }
}
