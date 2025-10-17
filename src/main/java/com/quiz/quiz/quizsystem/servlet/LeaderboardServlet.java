package com.quiz.quiz.quizsystem.servlet;

import com.quiz.quizsystem.dao.QuizAttemptDAO;
import com.quiz.quizsystem.dao.QuizDAO;
import com.quiz.quizsystem.model.Quiz;
import com.quiz.quizsystem.model.QuizAttempt;
import com.quiz.quizsystem.model.User;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.util.List;

/**
 * Servlet for displaying leaderboards
 */
@WebServlet("/leaderboard")
public class LeaderboardServlet extends HttpServlet {
    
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
        
        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("user") == null) {
            response.sendRedirect(request.getContextPath() + "/login");
            return;
        }
        
        String quizIdParam = request.getParameter("quizId");
        
        if (quizIdParam != null && !quizIdParam.isEmpty()) {
            // Show leaderboard for specific quiz
            try {
                int quizId = Integer.parseInt(quizIdParam);
                showQuizLeaderboard(request, response, quizId);
            } catch (NumberFormatException e) {
                response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Invalid quiz ID");
            }
        } else {
            // Show overall leaderboard
            showOverallLeaderboard(request, response);
        }
    }
    
    private void showQuizLeaderboard(HttpServletRequest request, HttpServletResponse response, int quizId) 
            throws ServletException, IOException {
        
        Quiz quiz = quizDAO.getQuizById(quizId);
        if (quiz == null) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND, "Quiz not found");
            return;
        }
        
        List<QuizAttempt> leaderboard = attemptDAO.getLeaderboard(quizId);
        
        request.setAttribute("quiz", quiz);
        request.setAttribute("leaderboard", leaderboard);
        request.setAttribute("isQuizSpecific", true);
        
        request.getRequestDispatcher("/WEB-INF/views/leaderboard.jsp").forward(request, response);
    }
    
    private void showOverallLeaderboard(HttpServletRequest request, HttpServletResponse response) 
            throws ServletException, IOException {
        
        List<Object[]> overallLeaderboard = attemptDAO.getOverallLeaderboard();
        List<Quiz> availableQuizzes = quizDAO.getAllActiveQuizzes();
        
        request.setAttribute("overallLeaderboard", overallLeaderboard);
        request.setAttribute("availableQuizzes", availableQuizzes);
        request.setAttribute("isQuizSpecific", false);
        
        request.getRequestDispatcher("/WEB-INF/views/leaderboard.jsp").forward(request, response);
    }
}
