package com.quiz.web;

import com.quiz.quizsystem.model.Quiz;
import com.quiz.quizsystem.model.QuizAttempt;
import com.quiz.quizsystem.model.User;
import com.quiz.quizsystem.repository.QuizAttemptRepository;
import com.quiz.quizsystem.repository.QuizRepository;
import com.quiz.quizsystem.repository.UserRepository;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Controller
public class LeaderboardController {

    @Autowired
    private QuizRepository quizRepository;
    @Autowired
    private QuizAttemptRepository quizAttemptRepository;
    @Autowired
    private UserRepository userRepository;

    @GetMapping("/leaderboard")
    public String leaderboard(@RequestParam(value = "quizId", required = false) Integer quizId,
                              HttpSession session,
                              Model model) {
        // Provide list of quizzes for filter dropdown in both modes
        model.addAttribute("availableQuizzes", quizRepository.findByIsActiveTrueOrderByCreatedAtDesc());

        if (quizId != null) {
            Quiz quiz = quizRepository.findById(quizId).orElse(null);
            List<QuizAttempt> leaderboard = quizAttemptRepository.findTopLeaderboard(quizId);
            // enrich with user data for display
            Set<Integer> userIds = leaderboard.stream().map(QuizAttempt::getUserId).collect(Collectors.toSet());
            var usersById = userRepository.findAllById(userIds).stream().collect(Collectors.toMap(User::getUserId, u -> u));
            leaderboard.forEach(a -> a.setUser(usersById.get(a.getUserId())));
            model.addAttribute("isQuizSpecific", true);
            model.addAttribute("quiz", quiz);
            model.addAttribute("leaderboard", leaderboard);

            // Compute average score for the quiz-specific view
            double avgScore = 0.0;
            if (leaderboard != null && !leaderboard.isEmpty()) {
                avgScore = leaderboard.stream().mapToDouble(QuizAttempt::getScore).average().orElse(0.0);
            }
            model.addAttribute("avgScore", avgScore);
        } else {
            List<Object[]> overallLeaderboard = quizAttemptRepository.findOverallLeaderboard();
            model.addAttribute("isQuizSpecific", false);
            model.addAttribute("overallLeaderboard", overallLeaderboard);
        }
        return "views/leaderboard";
    }

    @GetMapping("/leaderboard/quiz/{quizId}")
    public String leaderboardByPath(@PathVariable int quizId, Model model) {
        // Provide list of quizzes for filter dropdown in both modes
        model.addAttribute("availableQuizzes", quizRepository.findByIsActiveTrueOrderByCreatedAtDesc());

        Quiz quiz = quizRepository.findById(quizId).orElse(null);
        List<QuizAttempt> leaderboard = quizAttemptRepository.findTopLeaderboard(quizId);
        // enrich with user data for display
        Set<Integer> userIds = leaderboard.stream().map(QuizAttempt::getUserId).collect(Collectors.toSet());
        var usersById = userRepository.findAllById(userIds).stream().collect(Collectors.toMap(User::getUserId, u -> u));
        leaderboard.forEach(a -> a.setUser(usersById.get(a.getUserId())));
        model.addAttribute("isQuizSpecific", true);
        model.addAttribute("quiz", quiz);
        model.addAttribute("leaderboard", leaderboard);

        double avgScore = 0.0;
        if (leaderboard != null && !leaderboard.isEmpty()) {
            avgScore = leaderboard.stream().mapToDouble(QuizAttempt::getScore).average().orElse(0.0);
        }
        model.addAttribute("avgScore", avgScore);
        return "views/leaderboard";
    }
}
