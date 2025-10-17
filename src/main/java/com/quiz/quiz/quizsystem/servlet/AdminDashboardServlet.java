package com.quiz.quiz.quizsystem.servlet;

import com.quiz.quizsystem.dao.CategoryDAO;
import com.quiz.quizsystem.dao.QuizAttemptDAO;
import com.quiz.quizsystem.dao.QuizDAO;
import com.quiz.quizsystem.dao.UserDAO;
import com.quiz.quizsystem.model.Category;
import com.quiz.quizsystem.model.Quiz;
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
 * Servlet for admin dashboard
 */
@WebServlet("/admin/dashboard")
public class AdminDashboardServlet extends HttpServlet {
    
    private QuizDAO quizDAO;
    private CategoryDAO categoryDAO;
    private UserDAO userDAO;
    private QuizAttemptDAO attemptDAO;
    
    @Override
    public void init() throws ServletException {              // Initialization Phase
        quizDAO = new QuizDAO();
        categoryDAO = new CategoryDAO();
        userDAO = new UserDAO();
        attemptDAO = new QuizAttemptDAO();
    }
    
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) 
            throws ServletException, IOException {
        
        HttpSession session = request.getSession(false);                     //checking if the admin is signed in     
        if (session == null || session.getAttribute("user") == null) {
            response.sendRedirect(request.getContextPath() + "/login");      // if not sends it to login page
            return;
        }
        
        User user = (User) session.getAttribute("user");
        if (user.getUserType() != User.UserType.ADMIN) {
            response.sendRedirect(request.getContextPath() + "/student/dashboard");  // if it user then sends it to user dashboard
            return;
        }
        
        															// Get all quizzes and categories
        List<Quiz> quizzes = quizDAO.getAllActiveQuizzes();
        List<Category> categories = categoryDAO.getAllCategories();
        
        															// Get student statistics
        List<User> allStudents = userDAO.getAllStudents();
        int totalStudents = allStudents.size();
        int activeStudents = totalStudents; // For now, consider all students as active
        
        															// Get total attempts count
        int totalAttempts = attemptDAO.getTotalAttemptsCount();
        // Overall leaderboard (top students)
        java.util.List<Object[]> overallLeaderboard = attemptDAO.getOverallLeaderboard();
        
        request.setAttribute("quizzes", quizzes);
        request.setAttribute("categories", categories);
        request.setAttribute("totalStudents", totalStudents);
        request.setAttribute("activeStudents", activeStudents);
        request.setAttribute("totalAttempts", totalAttempts);
        request.setAttribute("overallLeaderboard", overallLeaderboard);
        
        request.getRequestDispatcher("/WEB-INF/views/admin/dashboard.jsp").forward(request, response);
    }
}
