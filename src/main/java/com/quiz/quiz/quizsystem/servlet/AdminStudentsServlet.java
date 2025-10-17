package com.quiz.quiz.quizsystem.servlet;

import com.quiz.quizsystem.dao.QuizAttemptDAO;
import com.quiz.quizsystem.dao.UserDAO;
import com.quiz.quizsystem.model.User;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@WebServlet("/admin/students")
public class AdminStudentsServlet extends HttpServlet {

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
        com.quiz.quizsystem.model.User user = (com.quiz.quizsystem.model.User) session.getAttribute("user");
        if (user.getUserType() != com.quiz.quizsystem.model.User.UserType.ADMIN) {
            response.sendRedirect(request.getContextPath() + "/student/dashboard");
            return;
        }

        // Data
        List<User> students = userDAO.getAllStudents();
        List<Object[]> leaderboard = attemptDAO.getOverallLeaderboard(); // [user_id, full_name, username, total_attempts, avg_score, best_score]

        // Build rank map: userId -> rank (1-based)
        Map<Integer, Integer> rankMap = new HashMap<>();
        if (leaderboard != null) {
            for (int i = 0; i < leaderboard.size(); i++) {
                Object[] row = leaderboard.get(i);
                Integer uid = (Integer) row[0];
                rankMap.put(uid, i + 1);
            }
        }

        request.setAttribute("students", students);
        request.setAttribute("rankMap", rankMap);
        request.setAttribute("overallLeaderboard", leaderboard);
        request.getRequestDispatcher("/WEB-INF/views/admin/students.jsp").forward(request, response);
    }
}
