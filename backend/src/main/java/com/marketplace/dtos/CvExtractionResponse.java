package com.marketplace.dtos;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;

@JsonInclude(JsonInclude.Include.ALWAYS)
public record CvExtractionResponse(String fullName, String school, String major, List<String> skills) {
}
