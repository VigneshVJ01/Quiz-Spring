package com.quiz.web;

import com.quiz.quizsystem.model.*;
import com.quiz.quizsystem.repository.CategoryRepository;
import com.quiz.quizsystem.repository.QuizAttemptRepository;
import com.quiz.quizsystem.repository.QuizRepository;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

@Controller
public class StudentController {

    private final CategoryRepository categoryRepository;
    private final QuizRepository quizRepository;
    private final QuizAttemptRepository quizAttemptRepository;

    public StudentController(CategoryRepository categoryRepository,
                             QuizRepository quizRepository,
                             QuizAttemptRepository quizAttemptRepository) {
        this.categoryRepository = categoryRepository;
        this.quizRepository = quizRepository;
        this.quizAttemptRepository = quizAttemptRepository;
    }

    @GetMapping("/student/dashboard")
    public String dashboard(@RequestParam(value = "categoryId", required = false) Integer categoryId,
                            HttpSession session,
                            Model model) {
        // Require login session data minimal
        Object userIdObj = session.getAttribute("userId");
        if (userIdObj == null) {
            return "redirect:/login";
        }
        int userId = (userIdObj instanceof Integer) ? (Integer) userIdObj : Integer.parseInt(Objects.toString(userIdObj));

        // Categories and optional selected category
        List<Category> categories = categoryRepository.findAll();
        model.addAttribute("categories", categories);

        Category selectedCategory = null;
        if (categoryId != null) {
            selectedCategory = categoryRepository.findById(categoryId).orElse(null);
        }
        model.addAttribute("selectedCategory", selectedCategory);

        // Quizzes (filtered by category if provided)
        List<Quiz> availableQuizzes = quizRepository.findByIsActiveTrueOrderByCreatedAtDesc();
        if (selectedCategory != null) {
            int catId = selectedCategory.getCategoryId();
            availableQuizzes = availableQuizzes.stream()
                    .filter(q -> q.getCategoryId() == catId)
                    .collect(Collectors.toList());
        }
        model.addAttribute("availableQuizzes", availableQuizzes);

        // Recent attempts for user
        List<QuizAttempt> userAttempts = quizAttemptRepository.findByUserIdOrderByStartTimeDesc(userId);
        model.addAttribute("userAttempts", userAttempts);

        // Compute average score across COMPLETED attempts
        double avgScore = userAttempts.stream()
                .filter(a -> a.getStatus() == QuizAttempt.AttemptStatus.COMPLETED)
                .mapToDouble(QuizAttempt::getScore)
                .average()
                .orElse(0.0);
        model.addAttribute("avgScore", avgScore);

        int completedAttemptsCount = (int) userAttempts.stream()
                .filter(a -> a.getStatus() == QuizAttempt.AttemptStatus.COMPLETED)
                .count();
        model.addAttribute("completedAttemptsCount", completedAttemptsCount);

        return "views/student/dashboard"; // resolves to templates/views/student/dashboard.html
    }
}
