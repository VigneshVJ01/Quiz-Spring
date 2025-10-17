package com.quiz.quiz.quizsystem.servlet;

import com.quiz.quizsystem.dao.CategoryDAO;
import com.quiz.quizsystem.dao.QuizAttemptDAO;
import com.quiz.quizsystem.dao.QuizDAO;
import com.quiz.quizsystem.model.Category;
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
 * Servlet for student dashboard
 */
@WebServlet("/student/dashboard")
public class StudentDashboardServlet extends HttpServlet {
    
    private QuizDAO quizDAO;
    private QuizAttemptDAO attemptDAO;
    private CategoryDAO categoryDAO;
    
    @Override
    public void init() throws ServletException {
        quizDAO = new QuizDAO();
        attemptDAO = new QuizAttemptDAO();
        categoryDAO = new CategoryDAO();
    }
    
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) 
            throws ServletException, IOException {
        
        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("user") == null) {
            response.sendRedirect(request.getContextPath() + "/login");
            return;
        }
        
        User user = (User) session.getAttribute("user");
        if (user.getUserType() != User.UserType.STUDENT) {
            response.sendRedirect(request.getContextPath() + "/admin/dashboard");
            return;
        }
        
        // Get available quizzes, optionally filtered by category
        String categoryIdParam = request.getParameter("categoryId");
        List<Quiz> availableQuizzes;
        if (categoryIdParam != null && !categoryIdParam.isEmpty()) {
            try {
                int categoryId = Integer.parseInt(categoryIdParam);
                availableQuizzes = quizDAO.getActiveQuizzesByCategory(categoryId);
                request.setAttribute("selectedCategory", categoryDAO.getCategoryById(categoryId));
            } catch (NumberFormatException e) {
                availableQuizzes = quizDAO.getAllActiveQuizzes();
            }
        } else {
            availableQuizzes = quizDAO.getAllActiveQuizzes();
        }
        
        // Get user's quiz history
        List<QuizAttempt> userAttempts = attemptDAO.getUserAllAttempts(user.getUserId());

        // Get categories for category dropdown
        List<Category> categories = categoryDAO.getAllCategories();
        
        request.setAttribute("availableQuizzes", availableQuizzes);
        request.setAttribute("userAttempts", userAttempts);
        request.setAttribute("categories", categories);
        
        request.getRequestDispatcher("/WEB-INF/views/student/dashboard.jsp").forward(request, response);
    }
}
