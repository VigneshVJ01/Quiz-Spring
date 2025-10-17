package com.quiz.quizsystem.repository;

import com.quiz.quizsystem.model.AnswerOption;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AnswerOptionRepository extends JpaRepository<AnswerOption, Integer> {
    List<AnswerOption> findByQuestionIdOrderByOptionOrderAsc(int questionId);
}
