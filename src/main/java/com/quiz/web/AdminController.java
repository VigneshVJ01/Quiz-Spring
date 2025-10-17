package com.quiz.web;

import com.quiz.quizsystem.dao.CategoryDAO;
import com.quiz.quizsystem.dao.QuizAttemptDAO;
import com.quiz.quizsystem.dao.QuizDAO;
import com.quiz.quizsystem.dao.UserDAO;
import com.quiz.quizsystem.model.Quiz;
import com.quiz.quizsystem.model.QuizAttempt;
import com.quiz.quizsystem.model.User;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Controller
public class AdminController {

    private final QuizDAO quizDAO = new QuizDAO();
    private final CategoryDAO categoryDAO = new CategoryDAO();
    private final UserDAO userDAO = new UserDAO();
    private final QuizAttemptDAO attemptDAO = new QuizAttemptDAO();

    @GetMapping("/admin/dashboard")
    public String dashboard(HttpSession session, Model model) {
        // Simple session check; no security layer per requirements
        if (session.getAttribute("userType") == null) {
            return "redirect:/login";
        }

        List<Quiz> quizzes = quizDAO.getAllActiveQuizzes();
        model.addAttribute("quizzes", quizzes);
        model.addAttribute("categories", categoryDAO.getAllCategories());
        model.addAttribute("activeStudents", userDAO.getAllStudents().size());
        model.addAttribute("totalAttempts", attemptDAO.getTotalAttemptsCount());
        return "views/admin/dashboard";
    }

    @GetMapping("/admin/students")
    public String students(Model model, HttpSession session) {
        if (session.getAttribute("userType") == null) {
            return "redirect:/login";
        }
        List<User> students = userDAO.getAllStudents();
        model.addAttribute("students", students);

        // Build rank map from overall leaderboard (sorted by avg score, best score)
        List<Object[]> overall = attemptDAO.getOverallLeaderboard();
        Map<Integer, Integer> rankMap = new HashMap<>();
        for (int i = 0; i < overall.size(); i++) {
            Object[] row = overall.get(i);
            Integer userId = (Integer) row[0];
            rankMap.put(userId, i + 1);
        }
        model.addAttribute("rankMap", rankMap);
        return "views/admin/students";
    }

    @GetMapping("/admin/students/{id}")
    public String studentDetail(@PathVariable("id") int userId, Model model, HttpSession session) {
        if (session.getAttribute("userType") == null) {
            return "redirect:/login";
        }
        User student = userDAO.getUserById(userId);
        if (student == null) {
            return "redirect:/admin/students";
        }
        List<QuizAttempt> attempts = attemptDAO.getUserAllAttempts(userId);
        model.addAttribute("student", student);
        model.addAttribute("attempts", attempts);
        return "views/admin/student-detail";
    }
}
