package com.quiz.quizsystem.model;

import java.time.LocalDateTime;
import java.util.List;
import jakarta.persistence.*;

/**
 * Quiz attempt model class
 */
@Entity
@Table(name = "quiz_attempts")
public class QuizAttempt {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "attempt_id")
    private int attemptId;

    @Column(name = "quiz_id")
    private int quizId;

    @Column(name = "user_id")
    private int userId;

    @Transient
    private String quizTitle; // populated when joined with quizzes

    @Transient
    private int attemptNumber;

    @Column(name = "start_time")
    private LocalDateTime startTime;

    @Column(name = "end_time")
    private LocalDateTime endTime;

    @Column(name = "score")
    private double score;

    @Column(name = "total_points")
    private int totalPoints;

    @Column(name = "earned_points")
    private int earnedPoints;

    @Enumerated(EnumType.STRING)
    @Column(name = "status")
    private AttemptStatus status;

    @Column(name = "time_taken")
    private int timeTaken; // in seconds

    @Transient
    private List<StudentAnswer> studentAnswers;

    @Transient
    private User user; // User object for leaderboard display
    
    public enum AttemptStatus {
        IN_PROGRESS, COMPLETED, ABANDONED
    }
    
    // Default constructor
    public QuizAttempt() {}
    
    // Constructor with essential fields
    public QuizAttempt(int quizId, int userId) {
        this.quizId = quizId;
        this.userId = userId;
        this.startTime = LocalDateTime.now();
        this.status = AttemptStatus.IN_PROGRESS;
        this.score = 0.0;
        this.totalPoints = 0;
        this.earnedPoints = 0;
        this.timeTaken = 0;
    }
    
    // Getters and Setters
    public int getAttemptId() {
        return attemptId;
    }
    
    public void setAttemptId(int attemptId) {
        this.attemptId = attemptId;
    }
    
    public int getQuizId() {
        return quizId;
    }
    
    public void setQuizId(int quizId) {
        this.quizId = quizId;
    }
    
    public int getUserId() {
        return userId;
    }
    
    public void setUserId(int userId) {
        this.userId = userId;
    }

    public String getQuizTitle() {
        return quizTitle;
    }

    public void setQuizTitle(String quizTitle) {
        this.quizTitle = quizTitle;
    }
    
    public int getAttemptNumber() {
        return attemptNumber;
    }
    
    public void setAttemptNumber(int attemptNumber) {
        this.attemptNumber = attemptNumber;
    }
    
    public LocalDateTime getStartTime() {
        return startTime;
    }
    
    public void setStartTime(LocalDateTime startTime) {
        this.startTime = startTime;
    }
    
    public LocalDateTime getEndTime() {
        return endTime;
    }
    
    public void setEndTime(LocalDateTime endTime) {
        this.endTime = endTime;
    }
    
    public double getScore() {
        return score;
    }
    
    public void setScore(double score) {
        this.score = score;
    }
    
    public int getTotalPoints() {
        return totalPoints;
    }
    
    public void setTotalPoints(int totalPoints) {
        this.totalPoints = totalPoints;
    }
    
    public int getEarnedPoints() {
        return earnedPoints;
    }
    
    public void setEarnedPoints(int earnedPoints) {
        this.earnedPoints = earnedPoints;
    }
    
    public AttemptStatus getStatus() {
        return status;
    }
    
    public void setStatus(AttemptStatus status) {
        this.status = status;
    }
    
    public int getTimeTaken() {
        return timeTaken;
    }
    
    public void setTimeTaken(int timeTaken) {
        this.timeTaken = timeTaken;
    }
    
    public List<StudentAnswer> getStudentAnswers() {
        return studentAnswers;
    }
    
    public void setStudentAnswers(List<StudentAnswer> studentAnswers) {
        this.studentAnswers = studentAnswers;
    }
    
    public User getUser() {
        return user;
    }
    
    public void setUser(User user) {
        this.user = user;
    }
    
    @Override
    public String toString() {
        return "QuizAttempt{" +
                "attemptId=" + attemptId +
                ", quizId=" + quizId +
                ", userId=" + userId +
                ", score=" + score +
                ", status=" + status +
                ", timeTaken=" + timeTaken +
                '}';
    }
}
