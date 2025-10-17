package com.quiz.quizsystem.repository;

import com.quiz.quizsystem.model.Question;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface QuestionRepository extends JpaRepository<Question, Integer> {
    List<Question> findByQuizIdOrderByQuestionIdAsc(int quizId);
}
