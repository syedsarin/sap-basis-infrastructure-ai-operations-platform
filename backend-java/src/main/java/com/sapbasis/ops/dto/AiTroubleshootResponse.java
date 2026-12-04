package com.sapbasis.ops.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

/**
 * Structured AI or rule-based advisory diagnostic output ({@code AI_ADVISORY}).
 */
public record AiTroubleshootResponse(
        @JsonProperty("data_source") String dataSource,
        @JsonProperty("engine_mode") String engineMode,
        @JsonProperty("confidence_level") String confidenceLevel,
        @JsonProperty("verification_required") boolean verificationRequired,
        @JsonProperty("disclaimer") String disclaimer,
        @JsonProperty("matched_key") String matchedKey,
        @JsonProperty("title") String title,
        @JsonProperty("explanation") String explanation,
        @JsonProperty("detected_facts") List<String> detectedFacts,
        @JsonProperty("possible_root_causes") List<RootCauseItem> possibleRootCauses,
        @JsonProperty("potential_impact") String potentialImpact,
        @JsonProperty("recommended_steps") List<String> recommendedSteps,
        @JsonProperty("safe_corrective_actions") List<String> safeCorrectiveActions,
        @JsonProperty("relevant_tcodes") List<TcodeRecommendation> relevantTcodes,
        @JsonProperty("verification_checklist") List<String> verificationChecklist
) {
}
