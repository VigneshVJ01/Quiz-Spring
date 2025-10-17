package com.quiz.web;

import com.quiz.quizsystem.model.*;
import com.quiz.quizsystem.repository.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.time.LocalDateTime;

@Controller
public class AdminQuizCategoryController {

    @Autowired private QuizRepository quizRepository;
    @Autowired private CategoryRepository categoryRepository;
    @Autowired private QuestionRepository questionRepository;
    @Autowired private AnswerOptionRepository answerOptionRepository;
    @Autowired private QuizAttemptRepository quizAttemptRepository;
    @Autowired private UserRepository userRepository;

    // ========== QUIZ LIST ========== //
    @GetMapping("/admin/quiz")
    public String listQuizzes(@RequestParam(value = "categoryId", required = false) Integer categoryId,
                              HttpSession session,
                              Model model) {
        if (session.getAttribute("userType") == null) return "redirect:/login";
        List<Quiz> quizzes;
        boolean filtered = false;
        if (categoryId != null) {
            quizzes = quizRepository.findByIsActiveTrueOrderByCreatedAtDesc();
            Category category = categoryRepository.findById(categoryId).orElse(null);
            model.addAttribute("category", category);
            filtered = true;
        } else {
            quizzes = quizRepository.findByIsActiveTrueOrderByCreatedAtDesc();
        }
        model.addAttribute("quizzes", quizzes);
        model.addAttribute("filteredByCategory", filtered);
        return "views/admin/quiz-list";
    }

    // ========== QUIZ CREATE/EDIT FORMS ========== //
    @GetMapping({"/admin/quiz/create"})
    public String createQuizForm(HttpSession session, Model model) {
        if (session.getAttribute("userType") == null) return "redirect:/login";
        model.addAttribute("categories", categoryRepository.findAll());
        model.addAttribute("quiz", null);
        return "views/admin/quiz-form";
    }

    @PostMapping("/admin/quiz/create")
    public String createQuiz(HttpSession session, HttpServletRequest request, Model model) {
        if (session.getAttribute("userType") == null) return "redirect:/login";
        try {
            Object userIdObj = session.getAttribute("userId");
            Integer createdBy = null;
            if (userIdObj != null) {
                createdBy = (userIdObj instanceof Integer) ? (Integer) userIdObj : Integer.parseInt(String.valueOf(userIdObj));
            }
            if (createdBy == null || !userRepository.findById(createdBy).isPresent()) {
                model.addAttribute("error", "Invalid session: creator user not found. Please log in again.");
                model.addAttribute("categories", categoryRepository.findAll());
                return "views/admin/quiz-form";
            }
            Quiz quiz = new Quiz();
            quiz.setQuizTitle(request.getParameter("title"));
            quiz.setQuizDescription(request.getParameter("description"));
            quiz.setCategoryId(Integer.parseInt(request.getParameter("categoryId")));
            quiz.setDurationMinutes(Integer.parseInt(request.getParameter("duration")));
            quiz.setMaxAttempts(Integer.parseInt(request.getParameter("maxAttempts")));
            quiz.setPassingScore(Double.parseDouble(request.getParameter("passingScore")));
            quiz.setActive(request.getParameter("isActive") != null);
            quiz.setCreatedBy(createdBy);
            quiz.setCreatedAt(LocalDateTime.now());
            quizRepository.save(quiz);
            return "redirect:/admin/quiz/questions/" + quiz.getQuizId();
        } catch (Exception ex) {
            model.addAttribute("error", "Invalid input: " + ex.getMessage());
            model.addAttribute("categories", categoryRepository.findAll());
            return "views/admin/quiz-form";
        }
    }

    @GetMapping("/admin/quiz/edit/{id}")
    public String editQuizForm(@PathVariable("id") int quizId, HttpSession session, Model model) {
        if (session.getAttribute("userType") == null) return "redirect:/login";
        Quiz quiz = quizRepository.findById(quizId).orElse(null);
        if (quiz == null) return "redirect:/admin/quiz";
        model.addAttribute("quiz", quiz);
        model.addAttribute("categories", categoryRepository.findAll());
        return "views/admin/quiz-form";
    }

    @PostMapping("/admin/quiz/edit/{id}")
    public String editQuiz(@PathVariable("id") int quizId, HttpSession session, HttpServletRequest request, Model model) {
        if (session.getAttribute("userType") == null) return "redirect:/login";
        Quiz quiz = quizRepository.findById(quizId).orElse(null);
        if (quiz == null) return "redirect:/admin/quiz";
        try {
            quiz.setQuizTitle(request.getParameter("title"));
            quiz.setQuizDescription(request.getParameter("description"));
            quiz.setCategoryId(Integer.parseInt(request.getParameter("categoryId")));
            quiz.setDurationMinutes(Integer.parseInt(request.getParameter("duration")));
            quiz.setMaxAttempts(Integer.parseInt(request.getParameter("maxAttempts")));
            quiz.setPassingScore(Double.parseDouble(request.getParameter("passingScore")));
            quiz.setActive(request.getParameter("isActive") != null);
            quizRepository.save(quiz);
        } catch (Exception ex) {
            model.addAttribute("error", "Invalid input: " + ex.getMessage());
            model.addAttribute("categories", categoryRepository.findAll());
            model.addAttribute("quiz", quiz);
            return "views/admin/quiz-form";
        }
        return "redirect:/admin/quiz";
    }

    @PostMapping("/admin/quiz/delete/{id}")
    public String deleteQuiz(@PathVariable("id") int quizId, HttpSession session) {
        if (session.getAttribute("userType") == null) return "redirect:/login";
        quizRepository.deleteById(quizId);
        return "redirect:/admin/quiz";
    }

    // ========== QUESTIONS MANAGEMENT ========== //
    @GetMapping("/admin/quiz/questions/{quizId}")
    public String manageQuestions(@PathVariable int quizId, HttpSession session, Model model) {
        if (session.getAttribute("userType") == null) return "redirect:/login";
        Quiz quiz = quizRepository.findById(quizId).orElse(null);
        if (quiz != null) {
            List<Question> questions = questionRepository.findByQuizIdOrderByQuestionIdAsc(quizId);
            for (Question q : questions) {
                q.setAnswerOptions(answerOptionRepository.findByQuestionIdOrderByOptionOrderAsc(q.getQuestionId()));
            }
            quiz.setQuestions(questions);
        }
        if (quiz == null) return "redirect:/admin/quiz";
        model.addAttribute("quiz", quiz);
        return "views/admin/question-management";
    }

    @PostMapping("/admin/quiz/questions/{quizId}")
    public String addQuestion(@PathVariable int quizId, HttpSession session, HttpServletRequest request, Model model) {
        if (session.getAttribute("userType") == null) return "redirect:/login";
        Quiz quiz = quizRepository.findById(quizId).orElse(null);
        if (quiz == null) return "redirect:/admin/quiz";

        String questionText = request.getParameter("questionText");
        String questionType = request.getParameter("questionType");
        int points = parseIntSafe(request.getParameter("points"), 1);

        Question q = new Question();
        q.setQuizId(quizId);
        q.setQuestionText(questionText);
        q.setPoints(points);
        try {
            q.setQuestionType(Question.QuestionType.valueOf(questionType));
        } catch (Exception e) {
            q.setQuestionType(Question.QuestionType.MULTIPLE_CHOICE);
        }
        q = questionRepository.save(q);

        if (q.getQuestionType() == Question.QuestionType.MULTIPLE_CHOICE) {
            // Read 4 options and correct one
            int correctOrder = parseIntSafe(request.getParameter("correctOption"), -1);
            List<AnswerOption> options = new ArrayList<>();
            for (int i = 1; i <= 4; i++) {
                String text = request.getParameter("option" + i);
                if (text != null && !text.trim().isEmpty()) {
                    AnswerOption opt = new AnswerOption();
                    opt.setQuestionId(q.getQuestionId());
                    opt.setOptionText(text.trim());
                    opt.setCorrect(i == correctOrder);
                    opt.setOptionOrder(i);
                    answerOptionRepository.save(opt);
                }
            }
            // In JPA, correctness is stored on options; we already set the correct one above
        } else if (q.getQuestionType() == Question.QuestionType.TRUE_FALSE) {
            String correct = request.getParameter("correctAnswer");
            boolean trueCorrect = "true".equalsIgnoreCase(correct);
            // Create two options
            AnswerOption t = new AnswerOption();
            t.setQuestionId(q.getQuestionId());
            t.setOptionText("True");
            t.setCorrect(trueCorrect);
            t.setOptionOrder(1);
            answerOptionRepository.save(t);

            AnswerOption f = new AnswerOption();
            f.setQuestionId(q.getQuestionId());
            f.setOptionText("False");
            f.setCorrect(!trueCorrect);
            f.setOptionOrder(2);
            answerOptionRepository.save(f);
        }
        // If you maintain total_questions, compute and update it
        int count = questionRepository.findByQuizIdOrderByQuestionIdAsc(quizId).size();
        quiz.setTotalQuestions(count);
        quizRepository.save(quiz);
        return redirectBackToQuestions(quizId, null);
    }

    @GetMapping("/admin/quiz/question/edit/{questionId}")
    public String editQuestionForm(@PathVariable int questionId, HttpSession session, Model model) {
        if (session.getAttribute("userType") == null) return "redirect:/login";
        Question question = questionRepository.findById(questionId).orElse(null);
        if (question == null) return "redirect:/admin/quiz";
        // populate transient answerOptions for template rendering
        List<AnswerOption> options = answerOptionRepository.findByQuestionIdOrderByOptionOrderAsc(questionId);
        question.setAnswerOptions(options);
        Quiz quiz = quizRepository.findById(question.getQuizId()).orElse(null);
        // Simple flags to avoid complex SpEL in template
        boolean isMC = question.getQuestionType() == Question.QuestionType.MULTIPLE_CHOICE;
        boolean isTF = question.getQuestionType() == Question.QuestionType.TRUE_FALSE;
        int optionsCount = options != null ? options.size() : 0;
        boolean tfTrueChecked = false;
        boolean tfFalseChecked = false;
        if (options != null) {
            for (AnswerOption o : options) {
                if ("True".equalsIgnoreCase(o.getOptionText()) && o.isCorrect()) tfTrueChecked = true;
                if ("False".equalsIgnoreCase(o.getOptionText()) && o.isCorrect()) tfFalseChecked = true;
            }
        }
        model.addAttribute("question", question);
        model.addAttribute("quiz", quiz);
        model.addAttribute("isMC", isMC);
        model.addAttribute("isTF", isTF);
        model.addAttribute("optionsCount", optionsCount);
        model.addAttribute("tfTrueChecked", tfTrueChecked);
        model.addAttribute("tfFalseChecked", tfFalseChecked);
        return "views/admin/edit-question";
    }

    @PostMapping("/admin/quiz/question/edit/{questionId}")
    public String updateQuestion(@PathVariable int questionId, HttpSession session, HttpServletRequest request, Model model) {
        if (session.getAttribute("userType") == null) return "redirect:/login";
        Question question = questionRepository.findById(questionId).orElse(null);
        if (question == null) return "redirect:/admin/quiz";

        // Update core fields
        question.setQuestionText(request.getParameter("questionText"));
        int points = parseIntSafe(request.getParameter("points"), 1);
        question.setPoints(points);
        String typeStr = request.getParameter("questionType");
        try { question.setQuestionType(Question.QuestionType.valueOf(typeStr)); } catch (Exception ignored) {}

        questionRepository.save(question);

        // Replace options according to type
        // Delete existing options and recreate per selection
        answerOptionRepository.findByQuestionIdOrderByOptionOrderAsc(questionId)
                .forEach(o -> answerOptionRepository.deleteById(o.getOptionId()));
        if (question.getQuestionType() == Question.QuestionType.MULTIPLE_CHOICE) {
            int correctOrder = parseIntSafe(request.getParameter("correctOption"), -1);
            for (int i = 1; i <= 4; i++) {
                String text = request.getParameter("option" + i);
                if (text != null && !text.trim().isEmpty()) {
                    AnswerOption opt = new AnswerOption();
                    opt.setQuestionId(questionId);
                    opt.setOptionOrder(i);
                    opt.setOptionText(text.trim());
                    opt.setCorrect(i == correctOrder);
                    answerOptionRepository.save(opt);
                }
            }
        } else if (question.getQuestionType() == Question.QuestionType.TRUE_FALSE) {
            boolean trueCorrect = "true".equalsIgnoreCase(request.getParameter("correctAnswer"));
            AnswerOption t = new AnswerOption(); t.setQuestionId(questionId); t.setOptionOrder(1); t.setOptionText("True"); t.setCorrect(trueCorrect);
            AnswerOption f = new AnswerOption(); f.setQuestionId(questionId); f.setOptionOrder(2); f.setOptionText("False"); f.setCorrect(!trueCorrect);
            answerOptionRepository.save(t);
            answerOptionRepository.save(f);
        }

        int count = questionRepository.findByQuizIdOrderByQuestionIdAsc(question.getQuizId()).size();
        Quiz parentQuiz = quizRepository.findById(question.getQuizId()).orElse(null);
        if (parentQuiz != null) {
            parentQuiz.setTotalQuestions(count);
            quizRepository.save(parentQuiz);
        }
        return "redirect:/admin/quiz/questions/" + question.getQuizId();
    }

    @PostMapping("/admin/quiz/question/delete/{questionId}")
    public String deleteQuestion(@PathVariable int questionId, HttpSession session) {
        if (session.getAttribute("userType") == null) return "redirect:/login";
        Question q = questionRepository.findById(questionId).orElse(null);
        if (q != null) {
            // delete options first
            answerOptionRepository.findByQuestionIdOrderByOptionOrderAsc(questionId)
                    .forEach(o -> answerOptionRepository.deleteById(o.getOptionId()));
            questionRepository.deleteById(questionId);
            int count = questionRepository.findByQuizIdOrderByQuestionIdAsc(q.getQuizId()).size();
            Quiz parentQuiz = quizRepository.findById(q.getQuizId()).orElse(null);
            if (parentQuiz != null) {
                parentQuiz.setTotalQuestions(count);
                quizRepository.save(parentQuiz);
            }
            return "redirect:/admin/quiz/questions/" + q.getQuizId();
        }
        return "redirect:/admin/quiz";
    }

    // ========== CATEGORIES CRUD ========== //
    @GetMapping("/admin/categories")
    public String listCategories(HttpSession session, Model model, @RequestParam(required = false) String success,
                                 @RequestParam(required = false) String error) {
        if (session.getAttribute("userType") == null) return "redirect:/login";
        model.addAttribute("categories", categoryRepository.findAll());
        if (success != null) model.addAttribute("success", success);
        if (error != null) model.addAttribute("error", error);
        return "views/admin/category-list";
    }

    @GetMapping("/admin/categories/create")
    public String categoryCreateForm(HttpSession session, Model model) {
        if (session.getAttribute("userType") == null) return "redirect:/login";
        return "views/admin/category-form";
    }

    @PostMapping("/admin/categories/create")
    public String categoryCreate(HttpSession session, HttpServletRequest request, Model model) {
        if (session.getAttribute("userType") == null) return "redirect:/login";
        String name = request.getParameter("categoryName");
        String description = request.getParameter("description");
        if (name == null || name.trim().length() < 2) {
            model.addAttribute("error", "Category name must be at least 2 characters");
            return "views/admin/category-form";
        }
        Category c = new Category();
        c.setCategoryName(name.trim());
        c.setDescription(description);
        categoryRepository.save(c);
        return "redirect:/admin/categories?success=Category created";
    }

    @GetMapping("/admin/categories/edit/{id}")
    public String categoryEditForm(@PathVariable int id, HttpSession session, Model model) {
        if (session.getAttribute("userType") == null) return "redirect:/login";
        Category c = categoryRepository.findById(id).orElse(null);
        if (c == null) return "redirect:/admin/categories";
        model.addAttribute("category", c);
        return "views/admin/category-form";
    }

    @PostMapping("/admin/categories/edit/{id}")
    public String categoryEdit(@PathVariable int id, HttpSession session, HttpServletRequest request, Model model) {
        if (session.getAttribute("userType") == null) return "redirect:/login";
        Category c = categoryRepository.findById(id).orElse(null);
        if (c == null) return "redirect:/admin/categories";
        String name = request.getParameter("categoryName");
        String description = request.getParameter("description");
        if (name == null || name.trim().length() < 2) {
            model.addAttribute("error", "Category name must be at least 2 characters");
            model.addAttribute("category", c);
            return "views/admin/category-form";
        }
        c.setCategoryName(name.trim());
        c.setDescription(description);
        categoryRepository.save(c);
        return "redirect:/admin/categories?success=Category updated";
    }

    @PostMapping("/admin/categories/delete/{id}")
    public String categoryDelete(@PathVariable int id, HttpSession session) {
        if (session.getAttribute("userType") == null) return "redirect:/login";
        categoryRepository.deleteById(id);
        return "redirect:/admin/categories?success=Category deleted";
    }

    // API for category refresh in quiz-form
    @GetMapping(value = "/admin/categories/api/list", produces = MediaType.APPLICATION_JSON_VALUE)
    @ResponseBody
    public List<Category> apiListCategories(HttpSession session) {
        if (session.getAttribute("userType") == null) return List.of();
        return categoryRepository.findAll();
    }

    private String redirectBackToQuestions(int quizId, String query) {
        if (query != null && !query.isEmpty()) {
            return "redirect:/admin/quiz/questions/" + quizId + "?" + query;
        }
        return "redirect:/admin/quiz/questions/" + quizId;
    }

    private int parseIntSafe(String s, int def) {
        try { return Integer.parseInt(s); } catch (Exception e) { return def; }
    }
}
