package com.quiz.web;

import com.quiz.quizsystem.model.*;
import com.quiz.quizsystem.repository.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

@Controller
public class StudentQuizController {

    @Autowired private QuizRepository quizRepository;
    @Autowired private QuestionRepository questionRepository;
    @Autowired private AnswerOptionRepository answerOptionRepository;
    @Autowired private QuizAttemptRepository quizAttemptRepository;
    @Autowired private StudentAnswerRepository studentAnswerRepository;

    @GetMapping("/student/quiz/start/{quizId}")
    public String startQuiz(@PathVariable int quizId, HttpSession session, Model model) {
        Object userIdObj = session.getAttribute("userId");
        if (userIdObj == null) return "redirect:/login";
        int userId = (userIdObj instanceof Integer) ? (Integer) userIdObj : Integer.parseInt(Objects.toString(userIdObj));

        Quiz quiz = quizRepository.findById(quizId).orElse(null);
        if (quiz == null || !Boolean.TRUE.equals(quiz.getActive())) {
            return "redirect:/student/dashboard";
        }
        // assemble questions and options
        List<Question> questions = questionRepository.findByQuizIdOrderByQuestionIdAsc(quizId);
        for (Question q : questions) {
            q.setAnswerOptions(answerOptionRepository.findByQuestionIdOrderByOptionOrderAsc(q.getQuestionId()));
        }
        quiz.setQuestions(questions);

        // Enforce max attempts if configured (> 0)
        int maxAttempts = quiz.getMaxAttempts();
        if (maxAttempts > 0) {
            int used = quizAttemptRepository.countByUserIdAndQuizIdAndStatus(userId, quizId, QuizAttempt.AttemptStatus.COMPLETED);
            if (used >= maxAttempts) {
                return "redirect:/student/dashboard?error=You have reached the maximum number of attempts for this quiz.";
            }
        }

        QuizAttempt attempt = new QuizAttempt();
        attempt.setQuizId(quizId);
        attempt.setUserId(userId);
        attempt.setStartTime(LocalDateTime.now());
        attempt.setStatus(QuizAttempt.AttemptStatus.IN_PROGRESS);
        attempt = quizAttemptRepository.save(attempt);

        int remainingMinutes = quiz.getDurationMinutes();
        int initialTimeInSeconds = remainingMinutes * 60;

        model.addAttribute("quiz", quiz);
        model.addAttribute("attempt", attempt);
        model.addAttribute("remainingMinutes", remainingMinutes);
        model.addAttribute("initialTimeInSeconds", initialTimeInSeconds);
        return "views/student/take-quiz";
    }

    @PostMapping("/student/quiz/submit/{attemptId}")
    public String submitQuiz(@PathVariable int attemptId, HttpServletRequest request, HttpSession session) {
        Object userIdObj = session.getAttribute("userId");
        if (userIdObj == null) return "redirect:/login";

        QuizAttempt attempt = quizAttemptRepository.findById(attemptId).orElse(null);
        if (attempt == null) return "redirect:/student/dashboard";

        Quiz quiz = quizRepository.findById(attempt.getQuizId()).orElse(null);
        if (quiz == null) return "redirect:/student/dashboard";
        List<Question> questions = questionRepository.findByQuizIdOrderByQuestionIdAsc(quiz.getQuizId());
        for (Question q : questions) {
            q.setAnswerOptions(answerOptionRepository.findByQuestionIdOrderByOptionOrderAsc(q.getQuestionId()));
        }
        quiz.setQuestions(questions);

        int totalPoints = 0;
        int earnedPoints = 0;

        List<Question> questionsForEval = quiz.getQuestions();
        for (Question q : questionsForEval) {
            totalPoints += q.getPoints();
            String paramName = "question_" + q.getQuestionId();
            String selected = request.getParameter(paramName);
            int selectedOptionId = 0;
            boolean isCorrect = false;
            if (selected != null && !selected.isBlank()) {
                try { selectedOptionId = Integer.parseInt(selected); } catch (NumberFormatException ignored) {}
                for (AnswerOption opt : q.getAnswerOptions()) {
                    if (opt.getOptionId() == selectedOptionId) {
                        isCorrect = opt.isCorrect();
                        break;
                    }
                }
            }
            int pointsEarned = isCorrect ? q.getPoints() : 0;
            earnedPoints += pointsEarned;

            // persist student answer
            StudentAnswer sa = new StudentAnswer();
            sa.setAttemptId(attemptId);
            sa.setQuestionId(q.getQuestionId());
            sa.setSelectedOptionId(selectedOptionId);
            sa.setCorrect(isCorrect);
            sa.setPointsEarned(pointsEarned);
            sa.setAnsweredAt(LocalDateTime.now());
            studentAnswerRepository.save(sa);
        }

        double scorePct = (totalPoints > 0) ? (earnedPoints * 100.0) / totalPoints : 0.0;
        int timeTaken = 0;
        if (attempt.getStartTime() != null) {
            timeTaken = (int) Duration.between(attempt.getStartTime(), LocalDateTime.now()).getSeconds();
        }
        attempt.setEndTime(LocalDateTime.now());
        attempt.setScore(scorePct);
        attempt.setTotalPoints(totalPoints);
        attempt.setEarnedPoints(earnedPoints);
        attempt.setStatus(QuizAttempt.AttemptStatus.COMPLETED);
        attempt.setTimeTaken(timeTaken);
        quizAttemptRepository.save(attempt);

        return "redirect:/student/quiz/result/" + attemptId;
    }

    @GetMapping("/student/quiz/result/{attemptId}")
    public String quizResult(@PathVariable int attemptId, HttpSession session, Model model) {
        Object userIdObj = session.getAttribute("userId");
        if (userIdObj == null) return "redirect:/login";

        QuizAttempt attempt = quizAttemptRepository.findById(attemptId).orElse(null);
        if (attempt == null) return "redirect:/student/dashboard";
        Quiz quiz = quizRepository.findById(attempt.getQuizId()).orElse(null);
        if (quiz == null) return "redirect:/student/dashboard";
        List<StudentAnswer> studentAnswers = studentAnswerRepository.findByAttemptIdOrderByQuestionIdAsc(attemptId);
        boolean passed = attempt.getScore() >= quiz.getPassingScore();

        model.addAttribute("attempt", attempt);
        model.addAttribute("quiz", quiz);
        model.addAttribute("studentAnswers", studentAnswers);
        model.addAttribute("passed", passed);
        return "views/student/quiz-result";
    }
}
