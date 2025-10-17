package com.quiz.quizsystem.repository;

import com.quiz.quizsystem.model.QuizAttempt;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface QuizAttemptRepository extends JpaRepository<QuizAttempt, Integer> {
    List<QuizAttempt> findByUserIdAndQuizIdOrderByStartTimeDesc(int userId, int quizId);
    List<QuizAttempt> findByUserIdOrderByStartTimeDesc(int userId);
    int countByUserIdAndQuizIdAndStatus(int userId, int quizId, QuizAttempt.AttemptStatus status);

    @Query(value = "SELECT qa1.*\n" +
            "FROM quiz_attempts qa1\n" +
            "WHERE qa1.quiz_id = ?1 AND qa1.status = 'COMPLETED'\n" +
            "AND NOT EXISTS (\n" +
            "  SELECT 1 FROM quiz_attempts qa2\n" +
            "  WHERE qa2.quiz_id = qa1.quiz_id\n" +
            "    AND qa2.user_id = qa1.user_id\n" +
            "    AND qa2.status = 'COMPLETED'\n" +
            "    AND (\n" +
            "         qa2.score > qa1.score\n" +
            "      OR (qa2.score = qa1.score AND IFNULL(qa2.time_taken, 2147483647) < IFNULL(qa1.time_taken, 2147483647))\n" +
            "      OR (qa2.score = qa1.score AND IFNULL(qa2.time_taken, 2147483647) = IFNULL(qa1.time_taken, 2147483647) AND qa2.attempt_id < qa1.attempt_id)\n" +
            "    )\n" +
            ")\n" +
            "ORDER BY qa1.score DESC, IFNULL(qa1.time_taken, 2147483647) ASC, qa1.attempt_id ASC\n" +
            "LIMIT 10", nativeQuery = true)
    List<QuizAttempt> findTopLeaderboard(int quizId);

    @Query(value = "SELECT u.user_id, u.full_name, u.username, COUNT(qa.attempt_id) AS attempts, AVG(qa.score) AS avg_score, MAX(qa.score) AS best_score " +
            "FROM users u JOIN quiz_attempts qa ON u.user_id = qa.user_id " +
            "WHERE qa.status = 'COMPLETED' " +
            "GROUP BY u.user_id, u.full_name, u.username " +
            "ORDER BY avg_score DESC, best_score DESC", nativeQuery = true)
    List<Object[]> findOverallLeaderboard();
}
