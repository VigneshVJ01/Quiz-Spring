package com.quiz.quizsystem.repository;

import com.quiz.quizsystem.model.StudentAnswer;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface StudentAnswerRepository extends JpaRepository<StudentAnswer, Integer> {
    List<StudentAnswer> findByAttemptIdOrderByQuestionIdAsc(int attemptId);
}
