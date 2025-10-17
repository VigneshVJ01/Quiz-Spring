package com.quiz.quizsystem.dao;

import com.quiz.quizsystem.model.AnswerOption;
import com.quiz.quizsystem.model.Question;
import com.quiz.quizsystem.model.Quiz;
import com.quizsystem.util.DatabaseConnection;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object for Quiz operations
 */
public class QuizDAO {
    
    /**
     * Create a new quiz
     */
    public boolean createQuiz(Quiz quiz) {      
        String sql = "INSERT INTO quizzes (quiz_title, quiz_description, category_id, duration_minutes, max_attempts, passing_score, created_by) VALUES (?, ?, ?, ?, ?, ?, ?)";
        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            
            stmt.setString(1, quiz.getQuizTitle());
            stmt.setString(2, quiz.getQuizDescription());
            stmt.setInt(3, quiz.getCategoryId());
            stmt.setInt(4, quiz.getDurationMinutes());
            stmt.setInt(5, quiz.getMaxAttempts());
            stmt.setDouble(6, quiz.getPassingScore());
            stmt.setInt(7, quiz.getCreatedBy());
            
            int rowsAffected = stmt.executeUpdate();
            
            if (rowsAffected > 0) {
                ResultSet generatedKeys = stmt.getGeneratedKeys();
                if (generatedKeys.next()) {
                    quiz.setQuizId(generatedKeys.getInt(1));
                }
                return true;
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }
    
    /**
     * Update an existing quiz
     */
    public boolean updateQuiz(Quiz quiz) {
        String sql = "UPDATE quizzes SET quiz_title = ?, quiz_description = ?, category_id = ?, duration_minutes = ?, max_attempts = ?, passing_score = ?, is_active = ? WHERE quiz_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, quiz.getQuizTitle());
            stmt.setString(2, quiz.getQuizDescription());
            stmt.setInt(3, quiz.getCategoryId());
            stmt.setInt(4, quiz.getDurationMinutes());
            stmt.setInt(5, quiz.getMaxAttempts());
            stmt.setDouble(6, quiz.getPassingScore());
            stmt.setBoolean(7, quiz.getActive());
            stmt.setInt(8, quiz.getQuizId());
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }
    
    /**
     * Get all active quizzes
     */
    public List<Quiz> getAllActiveQuizzes() {
        String sql = "SELECT q.*, c.category_name FROM quizzes q " +
                    "LEFT JOIN categories c ON q.category_id = c.category_id " +
                    "WHERE q.is_active = TRUE ORDER BY q.created_at DESC";
        List<Quiz> quizzes = new ArrayList<>();
        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            
            while (rs.next()) {
                quizzes.add(mapResultSetToQuiz(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return quizzes;
    }

    /**
     * Get active quizzes by category ID
     */
    public List<Quiz> getActiveQuizzesByCategory(int categoryId) {
        String sql = "SELECT q.*, c.category_name FROM quizzes q " +
                    "LEFT JOIN categories c ON q.category_id = c.category_id " +
                    "WHERE q.is_active = TRUE AND q.category_id = ? ORDER BY q.created_at DESC";
        List<Quiz> quizzes = new ArrayList<>();

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, categoryId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    quizzes.add(mapResultSetToQuiz(rs));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return quizzes;
    }
    
    /**
     * Get quiz by ID
     */
    public Quiz getQuizById(int quizId) {
        String sql = "SELECT q.*, c.category_name FROM quizzes q " +
                    "LEFT JOIN categories c ON q.category_id = c.category_id " +
                    "WHERE q.quiz_id = ?";
        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setInt(1, quizId);
            ResultSet rs = stmt.executeQuery();
            
            if (rs.next()) {
                return mapResultSetToQuiz(rs);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }
    
    /**
     * Get quiz with questions and options
     */
    public Quiz getQuizWithQuestions(int quizId) {
        Quiz quiz = getQuizById(quizId);
        if (quiz != null) {
            quiz.setQuestions(getQuestionsByQuizId(quizId));
        }
        return quiz;
    }
    
    /**
     * Get questions by quiz ID
     */
    public List<Question> getQuestionsByQuizId(int quizId) {
        String sql = "SELECT * FROM questions WHERE quiz_id = ? ORDER BY question_id";
        List<Question> questions = new ArrayList<>();
        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setInt(1, quizId);
            ResultSet rs = stmt.executeQuery();
            
            while (rs.next()) {
                Question question = mapResultSetToQuestion(rs);
                question.setAnswerOptions(getAnswerOptionsByQuestionId(question.getQuestionId()));
                questions.add(question);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return questions;
    }
    
    /**
     * Get answer options by question ID
     */
    public List<AnswerOption> getAnswerOptionsByQuestionId(int questionId) {
        String sql = "SELECT * FROM answer_options WHERE question_id = ? ORDER BY option_order";
        List<AnswerOption> options = new ArrayList<>();
        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setInt(1, questionId);
            ResultSet rs = stmt.executeQuery();
            
            while (rs.next()) {
                options.add(mapResultSetToAnswerOption(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return options;
    }
    
    /**
     * Add question to quiz
     */
    public boolean addQuestion(Question question) {
        String sql = "INSERT INTO questions (quiz_id, question_text, question_type, points) VALUES (?, ?, ?, ?)";
        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            
            stmt.setInt(1, question.getQuizId());
            stmt.setString(2, question.getQuestionText());
            stmt.setString(3, question.getQuestionType().name());
            stmt.setInt(4, question.getPoints());
            
            int rowsAffected = stmt.executeUpdate();
            
            if (rowsAffected > 0) {
                ResultSet generatedKeys = stmt.getGeneratedKeys();
                if (generatedKeys.next()) {
                    question.setQuestionId(generatedKeys.getInt(1));
                }
                return true;
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }
    
    /**
     * Add answer option to question
     */
    public boolean addAnswerOption(AnswerOption option) {
        String sql = "INSERT INTO answer_options (question_id, option_text, is_correct, option_order) VALUES (?, ?, ?, ?)";
        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            
            stmt.setInt(1, option.getQuestionId());
            stmt.setString(2, option.getOptionText());
            stmt.setBoolean(3, option.isCorrect());
            stmt.setInt(4, option.getOptionOrder());
            
            int rowsAffected = stmt.executeUpdate();
            
            if (rowsAffected > 0) {
                ResultSet generatedKeys = stmt.getGeneratedKeys();
                if (generatedKeys.next()) {
                    option.setOptionId(generatedKeys.getInt(1));
                }
                return true;
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }
    
    /**
     * Update quiz total questions count
     */
    public boolean updateQuizQuestionCount(int quizId) {
        String sql = "UPDATE quizzes SET total_questions = (SELECT COUNT(*) FROM questions WHERE quiz_id = ?) WHERE quiz_id = ?";
        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setInt(1, quizId);
            stmt.setInt(2, quizId);
            
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }
    
    /**
     * Get question by ID
     */
    public Question getQuestionById(int questionId) {
        String sql = "SELECT * FROM questions WHERE question_id = ?";
        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setInt(1, questionId);
            ResultSet rs = stmt.executeQuery();
            
            if (rs.next()) {
                Question question = mapResultSetToQuestion(rs);
                question.setAnswerOptions(getAnswerOptionsByQuestionId(question.getQuestionId()));
                return question;
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }
    
    /**
     * Update question
     */
    public boolean updateQuestion(Question question) {
        String sql = "UPDATE questions SET question_text = ?, question_type = ?, points = ? WHERE question_id = ?";
        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setString(1, question.getQuestionText());
            stmt.setString(2, question.getQuestionType().name());
            stmt.setInt(3, question.getPoints());
            stmt.setInt(4, question.getQuestionId());
            
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }
    
    /**
     * Delete question and its answer options
     */
    public boolean deleteQuestion(int questionId) {
        String deleteOptionsSQL = "DELETE FROM answer_options WHERE question_id = ?";
        String deleteQuestionSQL = "DELETE FROM questions WHERE question_id = ?";
        
        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            
            // First delete answer options
            try (PreparedStatement stmt1 = conn.prepareStatement(deleteOptionsSQL)) {
                stmt1.setInt(1, questionId);
                stmt1.executeUpdate();
            }
            
            // Then delete question
            try (PreparedStatement stmt2 = conn.prepareStatement(deleteQuestionSQL)) {
                stmt2.setInt(1, questionId);
                int rowsAffected = stmt2.executeUpdate();
                
                if (rowsAffected > 0) {
                    conn.commit();
                    return true;
                }
            }
            
            conn.rollback();
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }
    
    /**
     * Delete all answer options for a question
     */
    public boolean deleteAnswerOptionsByQuestionId(int questionId) {
        String sql = "DELETE FROM answer_options WHERE question_id = ?";
        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setInt(1, questionId);
            return stmt.executeUpdate() >= 0; // Return true even if no rows deleted
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    /**
     * Upsert an answer option by (question_id, option_order):
     * - If an option exists for the given order, update its text and correctness.
     * - Otherwise insert a new option.
     */
    public boolean upsertAnswerOption(int questionId, int optionOrder, String optionText, boolean isCorrect) {
        String selectSql = "SELECT option_id FROM answer_options WHERE question_id = ? AND option_order = ?";
        String updateSql = "UPDATE answer_options SET option_text = ?, is_correct = ? WHERE option_id = ?";
        String insertSql = "INSERT INTO answer_options (question_id, option_text, is_correct, option_order) VALUES (?, ?, ?, ?)";
        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement selectStmt = conn.prepareStatement(selectSql)) {
            selectStmt.setInt(1, questionId);
            selectStmt.setInt(2, optionOrder);
            try (ResultSet rs = selectStmt.executeQuery()) {
                if (rs.next()) {
                    int optionId = rs.getInt(1);
                    try (PreparedStatement updateStmt = conn.prepareStatement(updateSql)) {
                        updateStmt.setString(1, optionText);
                        updateStmt.setBoolean(2, isCorrect);
                        updateStmt.setInt(3, optionId);
                        return updateStmt.executeUpdate() > 0;
                    }
                } else {
                    try (PreparedStatement insertStmt = conn.prepareStatement(insertSql)) {
                        insertStmt.setInt(1, questionId);
                        insertStmt.setString(2, optionText);
                        insertStmt.setBoolean(3, isCorrect);
                        insertStmt.setInt(4, optionOrder);
                        return insertStmt.executeUpdate() > 0;
                    }
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    /**
     * Mark exactly one option as correct by its option_order. Ensures others are false.
     */
    public boolean setCorrectOptionByOrder(int questionId, int correctOrder) {
        String unsetSql = "UPDATE answer_options SET is_correct = FALSE WHERE question_id = ?";
        String setSql = "UPDATE answer_options SET is_correct = TRUE WHERE question_id = ? AND option_order = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement unsetStmt = conn.prepareStatement(unsetSql);
             PreparedStatement setStmt = conn.prepareStatement(setSql)) {
            conn.setAutoCommit(false);
            unsetStmt.setInt(1, questionId);
            unsetStmt.executeUpdate();
            setStmt.setInt(1, questionId);
            setStmt.setInt(2, correctOrder);
            int updated = setStmt.executeUpdate();
            conn.commit();
            return updated > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    /**
     * Delete quiz
     */
    public boolean deleteQuiz(int quizId) {
        String sql = "UPDATE quizzes SET is_active = FALSE WHERE quiz_id = ?";
        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setInt(1, quizId);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }
    
    /**
     * Map ResultSet to Quiz object
     */
    private Quiz mapResultSetToQuiz(ResultSet rs) throws SQLException {
        Quiz quiz = new Quiz();
        quiz.setQuizId(rs.getInt("quiz_id"));
        quiz.setQuizTitle(rs.getString("quiz_title"));
        quiz.setQuizDescription(rs.getString("quiz_description"));
        quiz.setCategoryId(rs.getInt("category_id"));
        quiz.setCategoryName(rs.getString("category_name"));
        quiz.setDurationMinutes(rs.getInt("duration_minutes"));
        quiz.setTotalQuestions(rs.getInt("total_questions"));
        quiz.setMaxAttempts(rs.getInt("max_attempts"));
        quiz.setPassingScore(rs.getDouble("passing_score"));
        quiz.setActive(rs.getBoolean("is_active"));
        quiz.setCreatedBy(rs.getInt("created_by"));
        
        Timestamp createdAt = rs.getTimestamp("created_at");
        if (createdAt != null) {
            quiz.setCreatedAt(createdAt.toLocalDateTime());
        }
        
        return quiz;
    }
    
    /**
     * Map ResultSet to Question object
     */
    private Question mapResultSetToQuestion(ResultSet rs) throws SQLException {
        Question question = new Question();
        question.setQuestionId(rs.getInt("question_id"));
        question.setQuizId(rs.getInt("quiz_id"));
        question.setQuestionText(rs.getString("question_text"));
        question.setQuestionType(Question.QuestionType.valueOf(rs.getString("question_type")));
        question.setPoints(rs.getInt("points"));
        
        Timestamp createdAt = rs.getTimestamp("created_at");
        if (createdAt != null) {
            question.setCreatedAt(createdAt.toLocalDateTime());
        }
        
        return question;
    }
    
    /**
     * Map ResultSet to AnswerOption object
     */
    private AnswerOption mapResultSetToAnswerOption(ResultSet rs) throws SQLException {
        AnswerOption option = new AnswerOption();
        option.setOptionId(rs.getInt("option_id"));
        option.setQuestionId(rs.getInt("question_id"));
        option.setOptionText(rs.getString("option_text"));
        option.setCorrect(rs.getBoolean("is_correct"));
        option.setOptionOrder(rs.getInt("option_order"));
        
        return option;
    }
}
