package com.quiz.quiz.quizsystem.servlet;

import com.quiz.quizsystem.dao.QuizAttemptDAO;
import com.quiz.quizsystem.dao.QuizDAO;
import com.quiz.quizsystem.model.*;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * Servlet for handling quiz attempts by students
 */
@WebServlet("/student/quiz/*")
public class QuizAttemptServlet extends HttpServlet {
    
    private QuizDAO quizDAO;
    private QuizAttemptDAO attemptDAO;
    
    @Override
    public void init() throws ServletException {
        quizDAO = new QuizDAO();
        attemptDAO = new QuizAttemptDAO();
    }
    
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) 
            throws ServletException, IOException {
        
        // Check student authentication
        if (!isStudentAuthenticated(request, response)) {
            return;
        }
        
        String pathInfo = request.getPathInfo();
        
        if (pathInfo.startsWith("/start/")) {
            // Start quiz attempt
            String quizIdStr = pathInfo.substring(7);
            try {
                int quizId = Integer.parseInt(quizIdStr);
                startQuizAttempt(request, response, quizId);
            } catch (NumberFormatException e) {
                response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Invalid quiz ID");
            }
        } else if (pathInfo.startsWith("/take/")) {
            // Take quiz (show questions)
            String attemptIdStr = pathInfo.substring(6);
            try {
                int attemptId = Integer.parseInt(attemptIdStr);
                takeQuiz(request, response, attemptId);
            } catch (NumberFormatException e) {
                response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Invalid attempt ID");
            }
        } else if (pathInfo.startsWith("/result/")) {
            // Show quiz results
            String attemptIdStr = pathInfo.substring(8);
            try {
                int attemptId = Integer.parseInt(attemptIdStr);
                showQuizResult(request, response, attemptId);
            } catch (NumberFormatException e) {
                response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Invalid attempt ID");
            }
        } else {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
        }
    }
    
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) 
            throws ServletException, IOException {
        
        // Check student authentication
        if (!isStudentAuthenticated(request, response)) {
            return;
        }
        
        String pathInfo = request.getPathInfo();
        
        if (pathInfo.startsWith("/submit/")) {
            // Submit quiz answers
            String attemptIdStr = pathInfo.substring(8);
            try {
                int attemptId = Integer.parseInt(attemptIdStr);
                submitQuizAnswers(request, response, attemptId);
            } catch (NumberFormatException e) {
                response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Invalid attempt ID");
            }
        } else {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
        }
    }
    
    private boolean isStudentAuthenticated(HttpServletRequest request, HttpServletResponse response) 
            throws IOException {
        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("user") == null) {
            response.sendRedirect(request.getContextPath() + "/login");
            return false;
        }
        
        User user = (User) session.getAttribute("user");
        if (user.getUserType() != User.UserType.STUDENT) {
            response.sendRedirect(request.getContextPath() + "/admin/dashboard");
            return false;
        }
        
        return true;
    }
    
    private void startQuizAttempt(HttpServletRequest request, HttpServletResponse response, int quizId) 
            throws ServletException, IOException {
        
        HttpSession session = request.getSession();
        User user = (User) session.getAttribute("user");
        
        // Get quiz details
        Quiz quiz = quizDAO.getQuizById(quizId);
        if (quiz == null || !quiz.isActive()) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND, "Quiz not found or inactive");
            return;
        }
        
        // Check if user has exceeded max attempts
        int attemptCount = attemptDAO.countUserAttempts(user.getUserId(), quizId);
        if (attemptCount >= quiz.getMaxAttempts()) {
            request.setAttribute("error", "You have exceeded the maximum number of attempts for this quiz");
            response.sendRedirect(request.getContextPath() + "/student/dashboard");
            return;
        }
        
        // Create new quiz attempt
        QuizAttempt attempt = new QuizAttempt(quizId, user.getUserId());
        
        if (attemptDAO.startQuizAttempt(attempt)) {
            response.sendRedirect(request.getContextPath() + "/student/quiz/take/" + attempt.getAttemptId());
        } else {
            request.setAttribute("error", "Failed to start quiz attempt");
            response.sendRedirect(request.getContextPath() + "/student/dashboard");
        }
    }
    
    private void takeQuiz(HttpServletRequest request, HttpServletResponse response, int attemptId) 
            throws ServletException, IOException {
        
        HttpSession session = request.getSession();
        User user = (User) session.getAttribute("user");
        
        // Get quiz attempt
        QuizAttempt attempt = attemptDAO.getQuizAttemptById(attemptId);
        if (attempt == null || attempt.getUserId() != user.getUserId()) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND, "Quiz attempt not found");
            return;
        }
        
        // Check if attempt is still in progress
        if (attempt.getStatus() != QuizAttempt.AttemptStatus.IN_PROGRESS) {
            response.sendRedirect(request.getContextPath() + "/student/quiz/result/" + attemptId);
            return;
        }
        
        // Get quiz with questions
        Quiz quiz = quizDAO.getQuizWithQuestions(attempt.getQuizId());
        if (quiz == null) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND, "Quiz not found");
            return;
        }
        
        // Calculate remaining time
        long minutesElapsed = ChronoUnit.MINUTES.between(attempt.getStartTime(), LocalDateTime.now());
        long remainingMinutes = quiz.getDurationMinutes() - minutesElapsed;
        
        if (remainingMinutes <= 0) {
            // Time expired, auto-submit with current answers
            autoSubmitQuiz(attempt, quiz);
            response.sendRedirect(request.getContextPath() + "/student/quiz/result/" + attemptId);
            return;
        }
        
        request.setAttribute("quiz", quiz);
        request.setAttribute("attempt", attempt);
        request.setAttribute("remainingMinutes", remainingMinutes);
        
        request.getRequestDispatcher("/WEB-INF/views/student/take-quiz.jsp").forward(request, response);
    }
    
    private void submitQuizAnswers(HttpServletRequest request, HttpServletResponse response, int attemptId) 
            throws ServletException, IOException {
        
        HttpSession session = request.getSession();
        User user = (User) session.getAttribute("user");
        
        // Get quiz attempt
        QuizAttempt attempt = attemptDAO.getQuizAttemptById(attemptId);
        if (attempt == null || attempt.getUserId() != user.getUserId()) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND, "Quiz attempt not found");
            return;
        }
        
        // Get quiz with questions
        Quiz quiz = quizDAO.getQuizWithQuestions(attempt.getQuizId());
        if (quiz == null) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND, "Quiz not found");
            return;
        }
        
        // Process answers and calculate score
        int totalPoints = 0;
        int earnedPoints = 0;
        
        for (Question question : quiz.getQuestions()) {
            totalPoints += question.getPoints();
            
            String selectedOptionStr = request.getParameter("question_" + question.getQuestionId());
            if (selectedOptionStr != null && !selectedOptionStr.isEmpty()) {
                try {
                    int selectedOptionId = Integer.parseInt(selectedOptionStr);
                    
                    // Check if answer is correct
                    boolean isCorrect = false;
                    int pointsEarned = 0;
                    
                    for (AnswerOption option : question.getAnswerOptions()) {
                        if (option.getOptionId() == selectedOptionId && option.isCorrect()) {
                            isCorrect = true;
                            pointsEarned = question.getPoints();
                            earnedPoints += pointsEarned;
                            break;
                        }
                    }
                    
                    // Save student answer
                    StudentAnswer answer = new StudentAnswer(attemptId, question.getQuestionId(), selectedOptionId);
                    answer.setCorrect(isCorrect);
                    answer.setPointsEarned(pointsEarned);
                    attemptDAO.submitAnswer(answer);
                    
                } catch (NumberFormatException e) {
                    // Invalid option ID, skip this answer
                }
            }
        }
        
        // Calculate score percentage
        double score = totalPoints > 0 ? (double) earnedPoints / totalPoints * 100 : 0;
        
        // Calculate time taken
        long timeTaken = ChronoUnit.SECONDS.between(attempt.getStartTime(), LocalDateTime.now());
        
        // Complete the attempt
        attemptDAO.completeQuizAttempt(attemptId, score, totalPoints, earnedPoints, (int) timeTaken);
        
        response.sendRedirect(request.getContextPath() + "/student/quiz/result/" + attemptId);
    }
    
    private void showQuizResult(HttpServletRequest request, HttpServletResponse response, int attemptId) 
            throws ServletException, IOException {
        
        HttpSession session = request.getSession();
        User user = (User) session.getAttribute("user");
        
        // Get quiz attempt
        QuizAttempt attempt = attemptDAO.getQuizAttemptById(attemptId);
        if (attempt == null || attempt.getUserId() != user.getUserId()) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND, "Quiz attempt not found");
            return;
        }
        
        // Get quiz details
        Quiz quiz = quizDAO.getQuizById(attempt.getQuizId());
        if (quiz == null) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND, "Quiz not found");
            return;
        }
        
        // Get student answers
        List<StudentAnswer> studentAnswers = attemptDAO.getStudentAnswers(attemptId);
        
        request.setAttribute("attempt", attempt);
        request.setAttribute("quiz", quiz);
        request.setAttribute("studentAnswers", studentAnswers);
        request.setAttribute("passed", attempt.getScore() >= quiz.getPassingScore());
        
        request.getRequestDispatcher("/WEB-INF/views/student/quiz-result.jsp").forward(request, response);
    }
    
    private void autoSubmitQuiz(QuizAttempt attempt, Quiz quiz) {
        // Auto-submit quiz when time expires
        // This would submit empty answers for unanswered questions
        int totalPoints = 0;
        for (Question question : quiz.getQuestions()) {
            totalPoints += question.getPoints();
        }
        
        long timeTaken = ChronoUnit.SECONDS.between(attempt.getStartTime(), LocalDateTime.now());
        attemptDAO.completeQuizAttempt(attempt.getAttemptId(), 0.0, totalPoints, 0, (int) timeTaken);
    }
}
