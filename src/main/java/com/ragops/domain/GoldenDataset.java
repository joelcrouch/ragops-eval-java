package com.ragops.domain;

import jakarta.persistence.*;
import java.util.UUID;

@Entity
@Table(name = "golden_dataset")
public class GoldenDataset {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String prompt;

    @Column(name = "expected_source")
    private String expectedSource;

    @Column(name = "expected_answer", columnDefinition = "TEXT")
    private String expectedAnswer;

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public String getPrompt() { return prompt; }
    public void setPrompt(String prompt) { this.prompt = prompt; }

    public String getExpectedSource() { return expectedSource; }
    public void setExpectedSource(String expectedSource) { this.expectedSource = expectedSource; }

    public String getExpectedAnswer() { return expectedAnswer; }
    public void setExpectedAnswer(String expectedAnswer) { this.expectedAnswer = expectedAnswer; }
}
