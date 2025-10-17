package com.quiz.quizsystem.repository;

import com.quiz.quizsystem.model.Quiz;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface QuizRepository extends JpaRepository<Quiz, Integer> {
    List<Quiz> findByIsActiveTrueOrderByCreatedAtDesc();
    List<Quiz> findByIsActiveTrueAndCategoryIdOrderByCreatedAtDesc(int categoryId);
}
