
package com.krikbuzz.backend.dto;

public class AskMatchRequest {

    private String question;

    public AskMatchRequest() {
    }

    public AskMatchRequest(String question) {
        this.question = question;
    }

    public String getQuestion() {
        return question;
    }

    public void setQuestion(String question) {
        this.question = question;
    }
}
