package com.quiz.quizsystem.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * Student answer model class
 */
@Entity
@Table(name = "student_answers")
public class StudentAnswer {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "answer_id")
    private int answerId;
    
    @Column(name = "attempt_id")
    private int attemptId;
    
    @Column(name = "question_id")
    private int questionId;
    
    @Column(name = "selected_option_id")
    private int selectedOptionId;
    
    @Transient
    private String selectedOptionText;
    
    @Column(name = "is_correct")
    private boolean isCorrect;
    
    @Column(name = "points_earned")
    private int pointsEarned;
    
    @Column(name = "answered_at")
    private LocalDateTime answeredAt;
    
    // Default constructor
    public StudentAnswer() {}
    
    // Constructor with essential fields
    public StudentAnswer(int attemptId, int questionId, int selectedOptionId) {
        this.attemptId = attemptId;
        this.questionId = questionId;
        this.selectedOptionId = selectedOptionId;
        this.answeredAt = LocalDateTime.now();
        this.isCorrect = false;
        this.pointsEarned = 0;
    }
    
    // Getters and Setters
    public int getAnswerId() {
        return answerId;
    }
    
    public void setAnswerId(int answerId) {
        this.answerId = answerId;
    }
    
    public int getAttemptId() {
        return attemptId;
    }
    
    public void setAttemptId(int attemptId) {
        this.attemptId = attemptId;
    }
    
    public int getQuestionId() {
        return questionId;
    }
    
    public void setQuestionId(int questionId) {
        this.questionId = questionId;
    }
    
    public int getSelectedOptionId() {
        return selectedOptionId;
    }
    
    public void setSelectedOptionId(int selectedOptionId) {
        this.selectedOptionId = selectedOptionId;
    }

    public String getSelectedOptionText() {
        return selectedOptionText;
    }

    public void setSelectedOptionText(String selectedOptionText) {
        this.selectedOptionText = selectedOptionText;
    }
    
    public boolean isCorrect() {
        return isCorrect;
    }
    
    public void setCorrect(boolean correct) {
        isCorrect = correct;
    }
    
    public int getPointsEarned() {
        return pointsEarned;
    }
    
    public void setPointsEarned(int pointsEarned) {
        this.pointsEarned = pointsEarned;
    }
    
    public LocalDateTime getAnsweredAt() {
        return answeredAt;
    }
    
    public void setAnsweredAt(LocalDateTime answeredAt) {
        this.answeredAt = answeredAt;
    }
    
    @Override
    public String toString() {
        return "StudentAnswer{" +
                "answerId=" + answerId +
                ", attemptId=" + attemptId +
                ", questionId=" + questionId +
                ", selectedOptionId=" + selectedOptionId +
                ", isCorrect=" + isCorrect +
                ", pointsEarned=" + pointsEarned +
                '}';
    }
}
