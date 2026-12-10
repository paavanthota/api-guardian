package com.apiguardian.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class TestAssertionDto {
    private Long id;

    @NotBlank(message = "Assertion type is required")
    @Size(max = 50)
    private String type; // STATUS_CODE, RESPONSE_TIME, HEADER_EXISTS, HEADER_EQUALS, JSON_EXISTS, JSON_EQUALS

    @Size(max = 255)
    private String targetProperty; // e.g. "$.status" or "Content-Type"

    @NotBlank(message = "Operator is required")
    @Size(max = 50)
    private String operator; // EQUALS, NOT_EQUALS, CONTAINS, LESS_THAN, GREATER_THAN, EXISTS, NOT_EXISTS

    @Size(max = 1000)
    private String expectedValue;

    public TestAssertionDto() {}

    public TestAssertionDto(String type, String targetProperty, String operator, String expectedValue) {
        this.type = type;
        this.targetProperty = targetProperty;
        this.operator = operator;
        this.expectedValue = expectedValue;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getTargetProperty() {
        return targetProperty;
    }

    public void setTargetProperty(String targetProperty) {
        this.targetProperty = targetProperty;
    }

    public String getOperator() {
        return operator;
    }

    public void setOperator(String operator) {
        this.operator = operator;
    }

    public String getExpectedValue() {
        return expectedValue;
    }

    public void setExpectedValue(String expectedValue) {
        this.expectedValue = expectedValue;
    }
}
