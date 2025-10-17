package com.quiz.quizsystem.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import com.quiz.quizsystem.model.QuizAttempt;
import com.quiz.quizsystem.model.StudentAnswer;
import com.quiz.quizsystem.model.User;
import com.quizsystem.util.DatabaseConnection;

/**
 * Data Access Object for Quiz Attempt operations
 */
public class QuizAttemptDAO {
    
    /**
     * Start a new quiz attempt
     */
    public boolean startQuizAttempt(QuizAttempt attempt) {
        String sql = "INSERT INTO quiz_attempts (quiz_id, user_id, start_time, status) VALUES (?, ?, ?, ?)";
        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            
            stmt.setInt(1, attempt.getQuizId());
            stmt.setInt(2, attempt.getUserId());
            stmt.setTimestamp(3, Timestamp.valueOf(attempt.getStartTime()));
            stmt.setString(4, attempt.getStatus().name());
            
            int rowsAffected = stmt.executeUpdate();
            
            if (rowsAffected > 0) {
                ResultSet generatedKeys = stmt.getGeneratedKeys();
                if (generatedKeys.next()) {
                    attempt.setAttemptId(generatedKeys.getInt(1));
                }
                return true;
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }
    
    /**
     * Submit student answer
     */
    public boolean submitAnswer(StudentAnswer answer) {
        String sql = "INSERT INTO student_answers (attempt_id, question_id, selected_option_id, is_correct, points_earned) VALUES (?, ?, ?, ?, ?)";
        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setInt(1, answer.getAttemptId());
            stmt.setInt(2, answer.getQuestionId());
            stmt.setInt(3, answer.getSelectedOptionId());
            stmt.setBoolean(4, answer.isCorrect());
            stmt.setInt(5, answer.getPointsEarned());
            
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }
    
    /**
     * Complete quiz attempt
     */
    public boolean completeQuizAttempt(int attemptId, double score, int totalPoints, int earnedPoints, int timeTaken) {
        // Try full update (newer schema)
        String sqlFull = "UPDATE quiz_attempts SET end_time = ?, score = ?, total_points = ?, earned_points = ?, status = ?, time_taken = ? WHERE attempt_id = ?";
        String sqlNoTime = "UPDATE quiz_attempts SET end_time = ?, score = ?, total_points = ?, earned_points = ?, status = ? WHERE attempt_id = ?";
        String sqlMinimal = "UPDATE quiz_attempts SET end_time = ?, score = ?, status = ? WHERE attempt_id = ?";
        String sqlEndScoreOnly = "UPDATE quiz_attempts SET end_time = ?, score = ? WHERE attempt_id = ?";

        try (Connection conn = DatabaseConnection.getConnection()) {
            // Attempt full update
            try (PreparedStatement stmt = conn.prepareStatement(sqlFull)) {
                stmt.setTimestamp(1, Timestamp.valueOf(LocalDateTime.now()));
                stmt.setDouble(2, score);
                stmt.setInt(3, totalPoints);
                stmt.setInt(4, earnedPoints);
                stmt.setString(5, QuizAttempt.AttemptStatus.COMPLETED.name());
                stmt.setInt(6, timeTaken);
                stmt.setInt(7, attemptId);
                int rows = stmt.executeUpdate();
                if (rows > 0) return true;
            } catch (SQLException e1) {
                // Fallback: schema without time_taken
                try (PreparedStatement stmt = conn.prepareStatement(sqlNoTime)) {
                    stmt.setTimestamp(1, Timestamp.valueOf(LocalDateTime.now()));
                    stmt.setDouble(2, score);
                    stmt.setInt(3, totalPoints);
                    stmt.setInt(4, earnedPoints);
                    stmt.setString(5, QuizAttempt.AttemptStatus.COMPLETED.name());
                    stmt.setInt(6, attemptId);
                    int rows = stmt.executeUpdate();
                    if (rows > 0) return true;
                } catch (SQLException e2) {
                    // Fallback: very old schema (only end_time, score, status)
                    try (PreparedStatement stmt = conn.prepareStatement(sqlMinimal)) {
                        stmt.setTimestamp(1, Timestamp.valueOf(LocalDateTime.now()));
                        stmt.setDouble(2, score);
                        stmt.setString(3, QuizAttempt.AttemptStatus.COMPLETED.name());
                        stmt.setInt(4, attemptId);
                        int rows = stmt.executeUpdate();
                        if (rows > 0) return true;
                    } catch (SQLException e3) {
                        // Final fallback: update only end_time and score (no status column available)
                        try (PreparedStatement stmt = conn.prepareStatement(sqlEndScoreOnly)) {
                            stmt.setTimestamp(1, Timestamp.valueOf(LocalDateTime.now()));
                            stmt.setDouble(2, score);
                            stmt.setInt(3, attemptId);
                            int rows = stmt.executeUpdate();
                            if (rows > 0) return true;
                        } catch (SQLException e4) {
                            e4.printStackTrace();
                        }
                    }
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }
    
    /**
     * Get quiz attempt by ID
     */
    public QuizAttempt getQuizAttemptById(int attemptId) {
        String sql = "SELECT * FROM quiz_attempts WHERE attempt_id = ?";
        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setInt(1, attemptId);
            ResultSet rs = stmt.executeQuery();
            
            if (rs.next()) {
                return mapResultSetToQuizAttempt(rs);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }
    
    /**
     * Get user's attempts for a quiz
     */
    public List<QuizAttempt> getUserQuizAttempts(int userId, int quizId) {
        String sql = "SELECT * FROM quiz_attempts WHERE user_id = ? AND quiz_id = ? ORDER BY start_time DESC";
        List<QuizAttempt> attempts = new ArrayList<>();
        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setInt(1, userId);
            stmt.setInt(2, quizId);
            ResultSet rs = stmt.executeQuery();
            
            while (rs.next()) {
                attempts.add(mapResultSetToQuizAttempt(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return attempts;
    }
    
    /**
     * Get all attempts by user
     */
    public List<QuizAttempt> getUserAllAttempts(int userId) {
        String sql = "SELECT qa.*, q.quiz_title FROM quiz_attempts qa " +
                    "JOIN quizzes q ON qa.quiz_id = q.quiz_id " +
                    "WHERE qa.user_id = ? ORDER BY qa.start_time DESC";
        List<QuizAttempt> attempts = new ArrayList<>();
        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setInt(1, userId);
            ResultSet rs = stmt.executeQuery();
            
            while (rs.next()) {
                attempts.add(mapResultSetToQuizAttempt(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return attempts;
    }
    
    /**
     * Get leaderboard data
     */
    public List<QuizAttempt> getLeaderboard(int quizId) {
        // Best-per-user leaderboard for MySQL (no window functions):
        // 1) For each user: highest score
        // 2) If tie on score: lowest time_taken
        // 3) If still tie: lowest attempt_id (deterministic)
        // Then pick that single attempt row per user and order the final 10.
        String sql =
            "SELECT qa.*, u.full_name, u.username " +
            "FROM quiz_attempts qa " +
            "JOIN users u ON qa.user_id = u.user_id " +
            "WHERE qa.quiz_id = ? " +
            "  AND qa.status = 'COMPLETED' " +
            "  AND qa.attempt_id = ( " +
            "      SELECT qa2.attempt_id " +
            "      FROM quiz_attempts qa2 " +
            "      WHERE qa2.quiz_id = qa.quiz_id " +
            "        AND qa2.user_id = qa.user_id " +
            "        AND qa2.status = 'COMPLETED' " +
            "      ORDER BY qa2.score DESC, IFNULL(qa2.time_taken, 2147483647) ASC, qa2.attempt_id ASC " +
            "      LIMIT 1 " +
            "  ) " +
            "ORDER BY qa.score DESC, IFNULL(qa.time_taken, 2147483647) ASC, qa.attempt_id ASC " +
            "LIMIT 10";




        
        List<QuizAttempt> leaderboard = new ArrayList<>();
        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setInt(1, quizId);

            ResultSet rs = stmt.executeQuery();
            
            while (rs.next()) {
                leaderboard.add(mapResultSetToQuizAttempt(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return leaderboard;
    }
    
    /**
     * Get overall leaderboard across all quizzes
     */
    public List<Object[]> getOverallLeaderboard() {
        String sql = "SELECT u.user_id, u.full_name, u.username, " +
                    "COUNT(qa.attempt_id) as total_attempts, " +
                    "AVG(qa.score) as avg_score, " +
                    "MAX(qa.score) as best_score " +
                    "FROM users u " +
                    "JOIN quiz_attempts qa ON u.user_id = qa.user_id " +
                    "WHERE qa.status = 'COMPLETED' AND u.user_type = 'STUDENT' " +
                    "GROUP BY u.user_id, u.full_name, u.username " +
                    "ORDER BY avg_score DESC, best_score DESC LIMIT 10";
        List<Object[]> leaderboard = new ArrayList<>();
        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            
            while (rs.next()) {
                Object[] row = {
                    rs.getInt("user_id"),
                    rs.getString("full_name"),
                    rs.getString("username"),
                    rs.getInt("total_attempts"),
                    rs.getDouble("avg_score"),
                    rs.getDouble("best_score")
                };
                leaderboard.add(row);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return leaderboard;
    }
    
    /**
     * Count user attempts for a quiz
     */
    public int countUserAttempts(int userId, int quizId) {
        // Count only COMPLETED attempts for enforcing max attempts
        String sql = "SELECT COUNT(*) FROM quiz_attempts WHERE user_id = ? AND quiz_id = ? AND status = 'COMPLETED'";
        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setInt(1, userId);
            stmt.setInt(2, quizId);
            ResultSet rs = stmt.executeQuery();
            
            if (rs.next()) {
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return 0;
    }
    
    /**
     * Get student answers for an attempt
     */
    public List<StudentAnswer> getStudentAnswers(int attemptId) {
        String sql = "SELECT sa.*, ao.option_text AS selected_option_text " +
                    "FROM student_answers sa " +
                    "LEFT JOIN answer_options ao ON sa.selected_option_id = ao.option_id " +
                    "WHERE sa.attempt_id = ? ORDER BY sa.question_id";
        List<StudentAnswer> answers = new ArrayList<>();
        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setInt(1, attemptId);
            ResultSet rs = stmt.executeQuery();
            
            while (rs.next()) {
                answers.add(mapResultSetToStudentAnswer(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return answers;
    }
    
    /**
     * Map ResultSet to QuizAttempt object
     */
    private QuizAttempt mapResultSetToQuizAttempt(ResultSet rs) throws SQLException {
        QuizAttempt attempt = new QuizAttempt();
        attempt.setAttemptId(rs.getInt("attempt_id"));
        attempt.setQuizId(rs.getInt("quiz_id"));
        attempt.setUserId(rs.getInt("user_id"));
        attempt.setScore(rs.getDouble("score"));
        attempt.setTotalPoints(rs.getInt("total_points"));
        // earned_points may not exist in older schemas; compute fallback if missing
        int earnedPoints = 0;
        try {
            earnedPoints = rs.getInt("earned_points");
        } catch (SQLException e) {
            // Fallback: compute from score percentage and total points
            double scorePct = attempt.getScore();
            int totalPts = attempt.getTotalPoints();
            earnedPoints = (int) Math.round((scorePct / 100.0) * totalPts);
        }
        attempt.setEarnedPoints(earnedPoints);

        // status may not exist in older schemas; infer COMPLETED if end_time present
        QuizAttempt.AttemptStatus status = QuizAttempt.AttemptStatus.IN_PROGRESS;
        try {
            String statusStr = rs.getString("status");
            if (statusStr != null) {
                status = QuizAttempt.AttemptStatus.valueOf(statusStr);
            }
        } catch (SQLException e) {
            // will infer after reading end_time below
        }
        attempt.setTimeTaken(rs.getInt("time_taken"));
        
        Timestamp startTime = rs.getTimestamp("start_time");
        if (startTime != null) {
            attempt.setStartTime(startTime.toLocalDateTime());
        }
        
        Timestamp endTime = rs.getTimestamp("end_time");
        if (endTime != null) {
            attempt.setEndTime(endTime.toLocalDateTime());
            if (status == QuizAttempt.AttemptStatus.IN_PROGRESS) {
                status = QuizAttempt.AttemptStatus.COMPLETED;
            }
        }
        attempt.setStatus(status);
        
        // Create User object from joined data if available
        try {
            String fullName = rs.getString("full_name");
            String username = rs.getString("username");
            if (fullName != null && username != null) {
                User user = new User();
                user.setUserId(attempt.getUserId());
                user.setFullName(fullName);
                user.setUsername(username);
                attempt.setUser(user);
            }
        } catch (SQLException e) {
            // User data not available in this query, ignore
        }
        // Quiz title if joined in the query
        try {
            String quizTitle = rs.getString("quiz_title");
            if (quizTitle != null) {
                attempt.setQuizTitle(quizTitle);
            }
        } catch (SQLException e) {
            // ignore if not present
        }
        
        return attempt;
    }
    
    /**
     * Map ResultSet to StudentAnswer object
     */
    private StudentAnswer mapResultSetToStudentAnswer(ResultSet rs) throws SQLException {
        StudentAnswer answer = new StudentAnswer();
        answer.setAnswerId(rs.getInt("answer_id"));
        answer.setAttemptId(rs.getInt("attempt_id"));
        answer.setQuestionId(rs.getInt("question_id"));
        answer.setSelectedOptionId(rs.getInt("selected_option_id"));
        answer.setCorrect(rs.getBoolean("is_correct"));
        answer.setPointsEarned(rs.getInt("points_earned"));
        // Option text if joined
        try {
            String optText = rs.getString("selected_option_text");
            if (optText != null) {
                answer.setSelectedOptionText(optText);
            }
        } catch (SQLException e) {
            // ignore if not present
        }
        
        Timestamp answeredAt = rs.getTimestamp("answered_at");
        if (answeredAt != null) {
            answer.setAnsweredAt(answeredAt.toLocalDateTime());
        }
        
        return answer;
    }
    
    /**
     * Get total count of all quiz attempts
     */
    public int getTotalAttemptsCount() {
        String sql = "SELECT COUNT(*) FROM quiz_attempts";
        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        
        return 0;
    }
}
