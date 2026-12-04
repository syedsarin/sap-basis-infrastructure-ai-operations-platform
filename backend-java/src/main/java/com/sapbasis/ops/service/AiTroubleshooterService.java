package com.sapbasis.ops.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sapbasis.ops.config.AppProperties;
import com.sapbasis.ops.dto.AiCaseSummary;
import com.sapbasis.ops.dto.AiCasesResponse;
import com.sapbasis.ops.dto.AiTroubleshootResponse;
import com.sapbasis.ops.dto.DetectedIssueItem;
import com.sapbasis.ops.dto.RootCauseItem;
import com.sapbasis.ops.dto.TcodeRecommendation;
import com.sapbasis.ops.service.AiKnowledgeBase.KnowledgeCase;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

/**
 * AI Troubleshooting advisor combining optional OpenAI API calls with a deterministic 9-case
 * rule-based fallback ({@code AI_ADVISORY}). Always marks advice as requiring Basis verification.
 */
@Service
public class AiTroubleshooterService {

    public static final String DATA_SOURCE = "AI_ADVISORY";

    private final AppProperties appProperties;
    private final ObjectMapper objectMapper;
    private final RestClient restClient;

    @Autowired
    public AiTroubleshooterService(AppProperties appProperties, ObjectMapper objectMapper) {
        this(appProperties, objectMapper, buildDefaultRestClient(RestClient.builder()));
    }

    public AiTroubleshooterService(AppProperties appProperties, ObjectMapper objectMapper, RestClient restClient) {
        this.appProperties = appProperties;
        this.objectMapper = objectMapper;
        this.restClient = restClient;
    }

    private static RestClient buildDefaultRestClient(RestClient.Builder builder) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(5));
        factory.setReadTimeout(Duration.ofSeconds(12));
        return builder.requestFactory(factory).build();
    }

    public AiCasesResponse listSampleCases() {
        List<AiCaseSummary> cases = AiKnowledgeBase.CASES.stream()
                .map(c -> new AiCaseSummary(c.key(), c.title()))
                .toList();
        return new AiCasesResponse(cases);
    }

    /**
     * Diagnose an SAP error snippet using OpenAI when {@code OPENAI_API_KEY} is set,
     * falling back cleanly to the rule-based engine when unconfigured or on error.
     */
    public AiTroubleshootResponse troubleshootError(String errorText, String context) {
        String safeError = errorText == null ? "" : errorText;
        String safeContext = context == null ? "" : context;

        AiTroubleshootResponse openAiResult = tryOpenAiDiagnose(safeError, safeContext);
        if (openAiResult != null) {
            return openAiResult;
        }
        return ruleBasedDiagnose(safeError, safeContext);
    }

    /**
     * Build advisory root cause suggestions and recommended actions for a parsed log's main issues.
     */
    public LogIssueSummary summarizeIssuesForLog(List<DetectedIssueItem> mainIssues) {
        if (mainIssues == null || mainIssues.isEmpty()) {
            return new LogIssueSummary(
                    List.of(),
                    List.of("No critical/error patterns detected; continue routine monitoring in SM21/SM50."),
                    "rule_based"
            );
        }

        List<Map<String, Object>> rootCauses = new ArrayList<>();
        List<String> actions = new ArrayList<>();
        Set<String> seenCauses = new HashSet<>();
        Set<String> seenActions = new HashSet<>();
        String engineUsed = "rule_based";

        int limit = Math.min(3, mainIssues.size());
        for (int i = 0; i < limit; i++) {
            DetectedIssueItem issue = mainIssues.get(i);
            AiTroubleshootResponse diag = troubleshootError(issue.sampleMessage(), issue.patternCategory());
            engineUsed = diag.engineMode();

            int causeCap = Math.min(2, diag.possibleRootCauses().size());
            for (int c = 0; c < causeCap; c++) {
                RootCauseItem rc = diag.possibleRootCauses().get(c);
                if (seenCauses.add(rc.cause())) {
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("issue", issue.errorCode());
                    item.put("cause", rc.cause());
                    item.put("confidence", rc.confidence());
                    rootCauses.add(item);
                }
            }

            int stepCap = Math.min(2, diag.recommendedSteps().size());
            for (int s = 0; s < stepCap; s++) {
                String step = diag.recommendedSteps().get(s);
                if (seenActions.add(step)) {
                    actions.add(step);
                }
            }
        }

        return new LogIssueSummary(List.copyOf(rootCauses), List.copyOf(actions), engineUsed);
    }

    private AiTroubleshootResponse tryOpenAiDiagnose(String errorText, String context) {
        String apiKey = appProperties.getAi().getOpenAiApiKey();
        if (apiKey == null || apiKey.isBlank()) {
            return null;
        }

        String prompt = "You are a Senior SAP Basis Engineer. Clearly separate observed facts from possible root causes. "
                + "Respond strictly as JSON with keys: title, explanation, confidence_level (High|Medium|Low), "
                + "detected_facts (list of strings), possible_root_causes (list of {cause, confidence}), "
                + "potential_impact (string), recommended_steps (list of strings), safe_corrective_actions (list of strings), "
                + "relevant_tcodes (list of {code, description, relevance}), verification_checklist (list of strings).\n"
                + "Error: " + errorText + "\nContext: " + context;

        Map<String, Object> requestBody = Map.of(
                "model", appProperties.getAi().getOpenAiModel(),
                "messages", List.of(Map.of("role", "user", "content", prompt)),
                "response_format", Map.of("type", "json_object"),
                "temperature", 0.2
        );

        try {
            String rawResponse = restClient.post()
                    .uri(appProperties.getAi().getOpenAiUrl())
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + apiKey.trim())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(requestBody)
                    .retrieve()
                    .body(String.class);

            if (rawResponse == null || rawResponse.isBlank()) {
                return null;
            }
            JsonNode root = objectMapper.readTree(rawResponse);
            JsonNode contentNode = root.path("choices").path(0).path("message").path("content");
            if (contentNode.isMissingNode() || contentNode.asText().isBlank()) {
                return null;
            }

            JsonNode parsed = objectMapper.readTree(contentNode.asText());
            List<String> detectedFacts = parsed.has("detected_facts")
                    ? objectMapper.convertValue(parsed.get("detected_facts"), new TypeReference<>() {})
                    : extractDetectedFacts(errorText, context);

            return new AiTroubleshootResponse(
                    DATA_SOURCE,
                    "openai",
                    textOrDefault(parsed, "confidence_level", "Medium"),
                    true,
                    AiKnowledgeBase.DISCLAIMER,
                    "OPENAI_ANALYSIS",
                    textOrDefault(parsed, "title", "AI Diagnostic Analysis"),
                    textOrDefault(parsed, "explanation", ""),
                    detectedFacts,
                    readListOrDefault(parsed, "possible_root_causes", new TypeReference<>() {}),
                    textOrDefault(parsed, "potential_impact", ""),
                    readListOrDefault(parsed, "recommended_steps", new TypeReference<>() {}),
                    readListOrDefault(parsed, "safe_corrective_actions", new TypeReference<>() {}),
                    readListOrDefault(parsed, "relevant_tcodes", new TypeReference<>() {}),
                    readListOrDefault(parsed, "verification_checklist", new TypeReference<>() {})
            );
        } catch (RuntimeException | java.io.IOException ex) {
            return null;
        }
    }

    private AiTroubleshootResponse ruleBasedDiagnose(String errorText, String context) {
        String combined = (errorText + " " + context).toUpperCase(Locale.ROOT);
        KnowledgeCase bestCase = null;
        int bestScore = 0;

        for (KnowledgeCase kCase : AiKnowledgeBase.CASES) {
            int score = 0;
            for (String kw : kCase.keywords()) {
                if (combined.contains(kw)) {
                    score++;
                }
            }
            if (score > bestScore) {
                bestScore = score;
                bestCase = kCase;
            }
        }

        List<String> detectedFacts = extractDetectedFacts(errorText, context);
        if (bestCase == null) {
            String snippet = errorText.length() > 140 ? errorText.substring(0, 140) : errorText;
            return new AiTroubleshootResponse(
                    DATA_SOURCE,
                    "rule_based",
                    "Low",
                    true,
                    AiKnowledgeBase.DISCLAIMER,
                    "GENERAL_BASIS_TRIAGE",
                    "General SAP Basis Error Triage",
                    "Submitted snippet ('" + snippet + "') did not match a specific known Basis signature. "
                            + "Follow standard correlation across SM21, ST22, SM50, and trace files rather than assuming a single root cause.",
                    detectedFacts,
                    List.of(new RootCauseItem(
                            "Possible ABAP application exception, authorization check, or transient connectivity event.",
                            "Low (Unmatched)"
                    )),
                    "Impact depends on whether the message occurs in a critical dialog, batch, or interface flow.",
                    List.of(
                            "Check SM21 (Online System Log) around the exact timestamp of the message.",
                            "Inspect ST22 for correlated ABAP short dumps.",
                            "Review SM50/SM66 work processes and ST11 traces (dev_w*) for more context."
                    ),
                    List.of("Gather full trace context before restarting processes or altering parameters."),
                    List.of(
                            new TcodeRecommendation("SM21", "Online System Log", "Correlates log messages by timestamp across the instance."),
                            new TcodeRecommendation("ST22", "ABAP Dump Analysis", "Checks if an ABAP runtime dump accompanied this message."),
                            new TcodeRecommendation("ST11", "Developer Trace Files", "Inspects detailed dev_w* or dev_rd OS trace lines."),
                            new TcodeRecommendation("SM50", "Work Process Overview", "Verifies local work process health.")
                    ),
                    List.of(
                            "Confirm exact timestamp, SAP client, and affected user/program.",
                            "Verify whether the message is informational or recurring."
                    )
            );
        }

        return new AiTroubleshootResponse(
                DATA_SOURCE,
                "rule_based",
                bestCase.confidenceLevel(),
                true,
                AiKnowledgeBase.DISCLAIMER,
                bestCase.key(),
                bestCase.title(),
                bestCase.explanation(),
                detectedFacts,
                bestCase.possibleRootCauses(),
                bestCase.potentialImpact(),
                bestCase.recommendedSteps(),
                bestCase.safeCorrectiveActions(),
                bestCase.relevantTcodes(),
                bestCase.verificationChecklist()
        );
    }

    private List<String> extractDetectedFacts(String errorText, String context) {
        List<String> facts = new ArrayList<>();
        facts.add("Submitted text length: " + errorText.length() + " characters.");
        String upper = errorText.toUpperCase(Locale.ROOT);
        for (String token : AiKnowledgeBase.FACT_TOKENS) {
            if (upper.contains(token)) {
                facts.add("Detected error/object signature in input: " + token + ".");
            }
        }
        String trimmedCtx = context.trim();
        if (!trimmedCtx.isEmpty()) {
            String clipped = trimmedCtx.length() > 160 ? trimmedCtx.substring(0, 160) : trimmedCtx;
            facts.add("Additional operator context provided: " + clipped + ".");
        }
        return List.copyOf(facts);
    }

    private String textOrDefault(JsonNode node, String field, String fallback) {
        JsonNode child = node.get(field);
        return (child != null && child.isTextual()) ? child.asText() : fallback;
    }

    private <T> List<T> readListOrDefault(JsonNode node, String field, TypeReference<List<T>> typeRef) {
        JsonNode child = node.get(field);
        if (child == null || !child.isArray()) {
            return List.of();
        }
        return objectMapper.convertValue(child, typeRef);
    }

    public record LogIssueSummary(
            List<Map<String, Object>> rootCauseSuggestions,
            List<String> recommendedActions,
            String aiSource
    ) {
    }
}
