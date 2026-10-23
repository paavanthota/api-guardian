package com.apiguardian.dto;

import java.util.List;

public class GenerateTestsResponseDto {
    private String suggestedName;
    private List<TestAssertionDto> suggestedAssertions;
    private String rationale;

    public GenerateTestsResponseDto() {}

    public GenerateTestsResponseDto(String suggestedName, List<TestAssertionDto> suggestedAssertions, String rationale) {
        this.suggestedName = suggestedName;
        this.suggestedAssertions = suggestedAssertions;
        this.rationale = rationale;
    }

    public String getSuggestedName() {
        return suggestedName;
    }

    public void setSuggestedName(String suggestedName) {
        this.suggestedName = suggestedName;
    }

    public List<TestAssertionDto> getSuggestedAssertions() {
        return suggestedAssertions;
    }

    public void setSuggestedAssertions(List<TestAssertionDto> suggestedAssertions) {
        this.suggestedAssertions = suggestedAssertions;
    }

    public String getRationale() {
        return rationale;
    }

    public void setRationale(String rationale) {
        this.rationale = rationale;
    }
}
