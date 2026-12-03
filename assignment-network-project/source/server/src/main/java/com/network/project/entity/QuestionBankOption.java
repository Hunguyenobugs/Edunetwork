package com.network.project.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "question_bank_options")
public class QuestionBankOption {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "question_id", nullable = false)
    private QuestionBankQuestion question;

    @Column(name = "option_label", nullable = false, length = 5)
    private String optionLabel;

    @Column(columnDefinition = "TEXT", nullable = false)
    private String content;

    @Column(name = "is_correct", nullable = false)
    private boolean isCorrect = false;

    public QuestionBankOption() {}

    public QuestionBankOption(QuestionBankQuestion question, String optionLabel, String content, boolean isCorrect) {
        this.question = question;
        this.optionLabel = optionLabel;
        this.content = content;
        this.isCorrect = isCorrect;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public QuestionBankQuestion getQuestion() { return question; }
    public void setQuestion(QuestionBankQuestion question) { this.question = question; }
    public String getOptionLabel() { return optionLabel; }
    public void setOptionLabel(String optionLabel) { this.optionLabel = optionLabel; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public boolean isCorrect() { return isCorrect; }
    public void setCorrect(boolean correct) { isCorrect = correct; }
}
