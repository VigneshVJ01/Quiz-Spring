package com.quiz.quiz.quizsystem.servlet;

import com.quiz.quizsystem.dao.QuizAttemptDAO;
import com.quiz.quizsystem.dao.UserDAO;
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

@WebServlet("/admin/students/view/*")
public class AdminStudentDetailServlet extends HttpServlet {

    private UserDAO userDAO;
    private QuizAttemptDAO attemptDAO;

    @Override
    public void init() throws ServletException {
        userDAO = new UserDAO();
        attemptDAO = new QuizAttemptDAO();
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        // Auth check (same pattern as AdminDashboardServlet)
        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("user") == null) {
            response.sendRedirect(request.getContextPath() + "/login");
            return;
        }
        User user = (User) session.getAttribute("user");
        if (user.getUserType() != User.UserType.ADMIN) {
            response.sendRedirect(request.getContextPath() + "/student/dashboard");
            return;
        }

        String pathInfo = request.getPathInfo(); // expected: /{userId}
        if (pathInfo == null || pathInfo.equals("/")) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Missing user ID");
            return;
        }

        String idStr = pathInfo.substring(1);
        int studentId;
        try {
            studentId = Integer.parseInt(idStr);
        } catch (NumberFormatException e) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Invalid user ID");
            return;
        }

        User student = userDAO.getUserById(studentId);
        if (student == null || student.getUserType() != User.UserType.STUDENT) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND, "Student not found");
            return;
        }

        List<QuizAttempt> attempts = attemptDAO.getUserAllAttempts(studentId);
        request.setAttribute("student", student);
        request.setAttribute("attempts", attempts);

        request.getRequestDispatcher("/WEB-INF/views/admin/student-detail.jsp").forward(request, response);
    }
}
