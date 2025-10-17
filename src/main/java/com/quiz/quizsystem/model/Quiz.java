package com.quiz.quizsystem.model;

import java.time.LocalDateTime;
import java.util.List;
import jakarta.persistence.*;

/**
 * Quiz model class
 */
@Entity
@Table(name = "quizzes")
public class Quiz {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "quiz_id")
    private int quizId;

    @Column(name = "quiz_title")
    private String quizTitle;

    @Column(name = "quiz_description")
    private String quizDescription;

    @Column(name = "category_id")
    private int categoryId;

    @Transient
    private String categoryName;

    @Column(name = "duration_minutes")
    private int durationMinutes;

    @Column(name = "total_questions")
    private int totalQuestions;

    @Column(name = "max_attempts")
    private int maxAttempts;

    @Column(name = "passing_score")
    private double passingScore;

    @Column(name = "is_active")
    private boolean isActive;

    @Column(name = "created_by")
    private int createdBy;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Transient
    private List<Question> questions;
    
    // Default constructor
    public Quiz() {}
    
    // Constructor with essential fields
    public Quiz(String quizTitle, String quizDescription, int categoryId, int durationMinutes, int maxAttempts, double passingScore) {
        this.quizTitle = quizTitle;
        this.quizDescription = quizDescription;
        this.categoryId = categoryId;
        this.durationMinutes = durationMinutes;
        this.maxAttempts = maxAttempts;
        this.passingScore = passingScore;
        this.isActive = true;
    }
    
    // Getters and Setters
    public int getQuizId() {
        return quizId;
    }
    
    public void setQuizId(int quizId) {
        this.quizId = quizId;
    }
    
    public String getQuizTitle() {
        return quizTitle;
    }
    
    public void setQuizTitle(String quizTitle) {
        this.quizTitle = quizTitle;
    }
    
    public String getQuizDescription() {
        return quizDescription;
    }
    
    public void setQuizDescription(String quizDescription) {
        this.quizDescription = quizDescription;
    }
    
    public int getCategoryId() {
        return categoryId;
    }
    
    public void setCategoryId(int categoryId) {
        this.categoryId = categoryId;
    }
    
    public String getCategoryName() {
        return categoryName;
    }
    
    public void setCategoryName(String categoryName) {
        this.categoryName = categoryName;
    }
    
    public int getDurationMinutes() {
        return durationMinutes;
    }
    
    public void setDurationMinutes(int durationMinutes) {
        this.durationMinutes = durationMinutes;
    }
    
    public int getTotalQuestions() {
        return totalQuestions;
    }
    
    public void setTotalQuestions(int totalQuestions) {
        this.totalQuestions = totalQuestions;
    }
    
    public int getMaxAttempts() {
        return maxAttempts;
    }
    
    public void setMaxAttempts(int maxAttempts) {
        this.maxAttempts = maxAttempts;
    }
    
    public double getPassingScore() {
        return passingScore;
    }
    
    public void setPassingScore(double passingScore) {
        this.passingScore = passingScore;
    }
    
    public boolean isActive() {
        return isActive;
    }
    
    public void setActive(boolean active) {
        isActive = active;
    }
    
    public int getCreatedBy() {
        return createdBy;
    }
    
    public void setCreatedBy(int createdBy) {
        this.createdBy = createdBy;
    }
    
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
    
    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
    
    public List<Question> getQuestions() {
        return questions;
    }
    
    public void setQuestions(List<Question> questions) {
        this.questions = questions;
    }
    
    // JSP-friendly property aliases
    public String getTitle() {
        return quizTitle;
    }
    
    public String getDescription() {
        return quizDescription;
    }
    
    public int getDuration() {
        return durationMinutes;
    }
    
    public int getQuestionCount() {
        return totalQuestions;
    }
    
    public boolean getActive() {
        return isActive;
    }
    
    @Override
    public String toString() {
        return "Quiz{" +
                "quizId=" + quizId +
                ", quizTitle='" + quizTitle + '\'' +
                ", categoryId=" + categoryId +
                ", durationMinutes=" + durationMinutes +
                ", totalQuestions=" + totalQuestions +
                ", maxAttempts=" + maxAttempts +
                ", passingScore=" + passingScore +
                ", isActive=" + isActive +
                '}';
    }
}
