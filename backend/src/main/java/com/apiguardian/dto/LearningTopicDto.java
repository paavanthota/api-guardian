package com.apiguardian.dto;

import java.util.List;

public class LearningTopicDto {
    private String id;
    private String title;
    private String category;
    private String plainExplanation;
    private String analogy;
    private String practicalExample;
    private String tryItEndpoint;
    private String tryItMethod;
    private List<String> commonMistakes;
    private List<String> interviewQuestions;

    public LearningTopicDto() {}

    public LearningTopicDto(String id, String title, String category, String plainExplanation, String analogy, String practicalExample, String tryItEndpoint, String tryItMethod, List<String> commonMistakes, List<String> interviewQuestions) {
        this.id = id;
        this.title = title;
        this.category = category;
        this.plainExplanation = plainExplanation;
        this.analogy = analogy;
        this.practicalExample = practicalExample;
        this.tryItEndpoint = tryItEndpoint;
        this.tryItMethod = tryItMethod;
        this.commonMistakes = commonMistakes;
        this.interviewQuestions = interviewQuestions;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getPlainExplanation() {
        return plainExplanation;
    }

    public void setPlainExplanation(String plainExplanation) {
        this.plainExplanation = plainExplanation;
    }

    public String getAnalogy() {
        return analogy;
    }

    public void setAnalogy(String analogy) {
        this.analogy = analogy;
    }

    public String getPracticalExample() {
        return practicalExample;
    }

    public void setPracticalExample(String practicalExample) {
        this.practicalExample = practicalExample;
    }

    public String getTryItEndpoint() {
        return tryItEndpoint;
    }

    public void setTryItEndpoint(String tryItEndpoint) {
        this.tryItEndpoint = tryItEndpoint;
    }

    public String getTryItMethod() {
        return tryItMethod;
    }

    public void setTryItMethod(String tryItMethod) {
        this.tryItMethod = tryItMethod;
    }

    public List<String> getCommonMistakes() {
        return commonMistakes;
    }

    public void setCommonMistakes(List<String> commonMistakes) {
        this.commonMistakes = commonMistakes;
    }

    public List<String> getInterviewQuestions() {
        return interviewQuestions;
    }

    public void setInterviewQuestions(List<String> interviewQuestions) {
        this.interviewQuestions = interviewQuestions;
    }
}
