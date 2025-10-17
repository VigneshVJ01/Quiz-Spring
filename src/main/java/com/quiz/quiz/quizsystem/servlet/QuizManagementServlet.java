package com.quiz.quiz.quizsystem.servlet;

import com.quiz.quizsystem.dao.CategoryDAO;
import com.quiz.quizsystem.dao.QuizDAO;
import com.quiz.quizsystem.model.AnswerOption;
import com.quiz.quizsystem.model.Category;
import com.quiz.quizsystem.model.Question;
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
 * Servlet for quiz management (admin functionality)
 */
@WebServlet({"/admin/quiz", "/admin/quiz/*"})
public class QuizManagementServlet extends HttpServlet {
    
    private QuizDAO quizDAO;
    private CategoryDAO categoryDAO;
    
    @Override
    public void init() throws ServletException {           // Initialization Phase
        quizDAO = new QuizDAO();
        categoryDAO = new CategoryDAO();
    }
    
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) 
            throws ServletException, IOException {
        
    														// Check admin authentication
        if (!isAdminAuthenticated(request, response)) {
            return;
        }
        
        String pathInfo = request.getPathInfo();
        
        if (pathInfo == null || pathInfo.equals("/")) {
            										// List all quizzes
            listQuizzes(request, response);
        } else if (pathInfo.startsWith("/category/")) {
            // List quizzes by category via path
            String idStr = pathInfo.substring("/category/".length());
            try {
                int categoryId = Integer.parseInt(idStr);
                List<Quiz> quizzes = quizDAO.getActiveQuizzesByCategory(categoryId);
                request.setAttribute("filteredByCategory", true);
                request.setAttribute("category", categoryDAO.getCategoryById(categoryId));
                request.setAttribute("quizzes", quizzes);
                request.getRequestDispatcher("/WEB-INF/views/admin/quiz-list.jsp").forward(request, response);
            } catch (NumberFormatException e) {
                response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Invalid category ID");
            }
        } else if (pathInfo.equals("/create")) {
            										// Show create quiz form
            showCreateQuizForm(request, response);
        } else if (pathInfo.startsWith("/edit/")) {
            												// Show edit quiz form
            String quizIdStr = pathInfo.substring(6);
            try {
                int quizId = Integer.parseInt(quizIdStr);
                showEditQuizForm(request, response, quizId);
            } catch (NumberFormatException e) {
                response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Invalid quiz ID");
            }
        } else if (pathInfo.startsWith("/questions/")) {
            												// Manage questions for a quiz
            String quizIdStr = pathInfo.substring(11);
            try {
                int quizId = Integer.parseInt(quizIdStr);
                manageQuestions(request, response, quizId);
            } catch (NumberFormatException e) {
                response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Invalid quiz ID");
            }
        } else if (pathInfo.startsWith("/question/edit/")) {
            												// Show edit question form
            String questionIdStr = pathInfo.substring(15);
            try {
                int questionId = Integer.parseInt(questionIdStr);
                showEditQuestionForm(request, response, questionId);
            } catch (NumberFormatException e) {
                response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Invalid question ID");
            }
        } else {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
        }
    }
    
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) 
            throws ServletException, IOException {
        
        // Check admin authentication
        if (!isAdminAuthenticated(request, response)) {
            return;
        }
        
        String pathInfo = request.getPathInfo();
        
        if (pathInfo.equals("/create")) {
            // Create new quiz
            createQuiz(request, response);
        } else if (pathInfo.startsWith("/edit/")) {
            // Update quiz
            String quizIdStr = pathInfo.substring(6);
            try {
                int quizId = Integer.parseInt(quizIdStr);
                updateQuiz(request, response, quizId);
            } catch (NumberFormatException e) {
                response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Invalid quiz ID");
            }
        } else if (pathInfo.startsWith("/questions/")) {
            // Add question to quiz
            String quizIdStr = pathInfo.substring(11);
            try {
                int quizId = Integer.parseInt(quizIdStr);
                addQuestion(request, response, quizId);
            } catch (NumberFormatException e) {
                response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Invalid quiz ID");
            }
        } else if (pathInfo.startsWith("/question/edit/")) {
            // Update question
            String questionIdStr = pathInfo.substring(15);
            try {
                int questionId = Integer.parseInt(questionIdStr);
                updateQuestion(request, response, questionId);
            } catch (NumberFormatException e) {
                response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Invalid question ID");
            }
        } else if (pathInfo.startsWith("/question/delete/")) {
            // Delete question
            String questionIdStr = pathInfo.substring(17);
            try {
                int questionId = Integer.parseInt(questionIdStr);
                deleteQuestion(request, response, questionId);
            } catch (NumberFormatException e) {
                response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Invalid question ID");
            }
        } else if (pathInfo.startsWith("/delete/")) {
            // Delete quiz
            String quizIdStr = pathInfo.substring(8);
            try {
                int quizId = Integer.parseInt(quizIdStr);
                deleteQuiz(request, response, quizId);
            } catch (NumberFormatException e) {
                response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Invalid quiz ID");
            }
        } else {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
        }
    }
    
    private boolean isAdminAuthenticated(HttpServletRequest request, HttpServletResponse response) 
            throws IOException {
        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("user") == null) {
            response.sendRedirect(request.getContextPath() + "/login");
            return false;
        }
        
        User user = (User) session.getAttribute("user");
        if (user.getUserType() != User.UserType.ADMIN) {
            response.sendRedirect(request.getContextPath() + "/student/dashboard");
            return false;
        }
        
        return true;
    }
    
    private void listQuizzes(HttpServletRequest request, HttpServletResponse response) 
            throws ServletException, IOException {
        String categoryIdParam = request.getParameter("categoryId");
        List<Quiz> quizzes;
        if (categoryIdParam != null && !categoryIdParam.isEmpty()) {
            try {
                int categoryId = Integer.parseInt(categoryIdParam);
                quizzes = quizDAO.getActiveQuizzesByCategory(categoryId);
                request.setAttribute("filteredByCategory", true);
                request.setAttribute("category", categoryDAO.getCategoryById(categoryId));
            } catch (NumberFormatException e) {
                quizzes = quizDAO.getAllActiveQuizzes();
            }
        } else {
            quizzes = quizDAO.getAllActiveQuizzes();
        }
        request.setAttribute("quizzes", quizzes);
        request.getRequestDispatcher("/WEB-INF/views/admin/quiz-list.jsp").forward(request, response);
    }
    
    private void showCreateQuizForm(HttpServletRequest request, HttpServletResponse response) 
            throws ServletException, IOException {
        List<Category> categories = categoryDAO.getAllCategories();
        request.setAttribute("categories", categories);
        request.getRequestDispatcher("/WEB-INF/views/admin/quiz-form.jsp").forward(request, response);
    }
    
    private void showEditQuizForm(HttpServletRequest request, HttpServletResponse response, int quizId) 
            throws ServletException, IOException {
        Quiz quiz = quizDAO.getQuizById(quizId);
        if (quiz == null) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND, "Quiz not found");
            return;
        }
        
        List<Category> categories = categoryDAO.getAllCategories();
        request.setAttribute("quiz", quiz);
        request.setAttribute("categories", categories);
        request.getRequestDispatcher("/WEB-INF/views/admin/quiz-form.jsp").forward(request, response);
    }
    
    private void createQuiz(HttpServletRequest request, HttpServletResponse response) 
            throws ServletException, IOException {
        													// Reads the form data
        String title = request.getParameter("title");
        String description = request.getParameter("description");
        String categoryIdStr = request.getParameter("categoryId");
        String durationStr = request.getParameter("duration");
        String maxAttemptsStr = request.getParameter("maxAttempts");
        String passingScoreStr = request.getParameter("passingScore");
        
        													// Validate input
        if (title == null || title.trim().isEmpty()) {
            request.setAttribute("error", "Quiz title is required");
            showCreateQuizForm(request, response);
            return;
        }
        
        try {
            int categoryId = Integer.parseInt(categoryIdStr);
            int duration = Integer.parseInt(durationStr);
            int maxAttempts = Integer.parseInt(maxAttemptsStr);
            double passingScore = Double.parseDouble(passingScoreStr);
            
            HttpSession session = request.getSession();          //Finds out which admin is creating the quiz from the session
            User user = (User) session.getAttribute("user");
            
            Quiz quiz = new Quiz(title.trim(), description, categoryId, duration, maxAttempts, passingScore);
            quiz.setCreatedBy(user.getUserId());
            
            if (quizDAO.createQuiz(quiz)) {
                response.sendRedirect(request.getContextPath() + "/admin/quiz/questions/" + quiz.getQuizId());
            } else {
                request.setAttribute("error", "Failed to create quiz");
                showCreateQuizForm(request, response);
            }
        } catch (NumberFormatException e) {
            request.setAttribute("error", "Invalid numeric values");
            showCreateQuizForm(request, response);
        }
    }
    
    private void updateQuiz(HttpServletRequest request, HttpServletResponse response, int quizId) 
            throws ServletException, IOException {
        Quiz existing = quizDAO.getQuizById(quizId);
        if (existing == null) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND, "Quiz not found");
            return;
        }

        String title = request.getParameter("title");
        String description = request.getParameter("description");
        String categoryIdStr = request.getParameter("categoryId");
        String durationStr = request.getParameter("duration");
        String maxAttemptsStr = request.getParameter("maxAttempts");
        String passingScoreStr = request.getParameter("passingScore");
        boolean isActive = request.getParameter("isActive") != null;

        if (title == null || title.trim().isEmpty()) {
            request.setAttribute("error", "Quiz title is required");
            showEditQuizForm(request, response, quizId);
            return;
        }

        try {
            int categoryId = Integer.parseInt(categoryIdStr);
            int duration = Integer.parseInt(durationStr);
            int maxAttempts = Integer.parseInt(maxAttemptsStr);
            double passingScore = Double.parseDouble(passingScoreStr);

            existing.setQuizTitle(title.trim());
            existing.setQuizDescription(description);
            existing.setCategoryId(categoryId);
            existing.setDurationMinutes(duration);
            existing.setMaxAttempts(maxAttempts);
            existing.setPassingScore(passingScore);
            existing.setActive(isActive);

            if (quizDAO.updateQuiz(existing)) {
                response.sendRedirect(request.getContextPath() + "/admin/quiz?success=Quiz updated successfully");
            } else {
                request.setAttribute("error", "Failed to update quiz");
                showEditQuizForm(request, response, quizId);
            }
        } catch (NumberFormatException e) {
            request.setAttribute("error", "Invalid numeric values");
            showEditQuizForm(request, response, quizId);
        }
    }
    
    private void manageQuestions(HttpServletRequest request, HttpServletResponse response, int quizId) 
            throws ServletException, IOException {
        Quiz quiz = quizDAO.getQuizWithQuestions(quizId);
        if (quiz == null) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND, "Quiz not found");
            return;
        }
        
        request.setAttribute("quiz", quiz);
        request.getRequestDispatcher("/WEB-INF/views/admin/question-management.jsp").forward(request, response);
    }
    
    private void addQuestion(HttpServletRequest request, HttpServletResponse response, int quizId) 
            throws ServletException, IOException {
        
        String questionText = request.getParameter("questionText");
        String questionType = request.getParameter("questionType");
        String pointsStr = request.getParameter("points");
        
        if (questionText == null || questionText.trim().isEmpty()) {
            request.setAttribute("error", "Question text is required");
            manageQuestions(request, response, quizId);
            return;
        }
        
        try {
            int points = Integer.parseInt(pointsStr);
            
            Question question = new Question(quizId, questionText.trim(), 
                Question.QuestionType.valueOf(questionType), points);
            
            if (quizDAO.addQuestion(question)) {
                // Add answer options
                if ("MULTIPLE_CHOICE".equals(questionType)) {
                    // Get the index of the correct answer
                    String correctOption = request.getParameter("correctOption");
                    int correctOptionIndex = (correctOption != null) ? Integer.parseInt(correctOption) : -1;
                    
                    for (int i = 1; i <= 4; i++) {
                        String optionText = request.getParameter("option" + i);
                        
                        if (optionText != null && !optionText.trim().isEmpty()) {
                            boolean isCorrect = (i == correctOptionIndex);
                            AnswerOption option = new AnswerOption(question.getQuestionId(), 
                                optionText.trim(), isCorrect, i);
                            quizDAO.addAnswerOption(option);
                        }
                    }
                } else if ("TRUE_FALSE".equals(questionType)) {
                    String correctAnswer = request.getParameter("correctAnswer");
                    
                    AnswerOption trueOption = new AnswerOption(question.getQuestionId(), 
                        "True", "true".equals(correctAnswer), 1);
                    AnswerOption falseOption = new AnswerOption(question.getQuestionId(), 
                        "False", "false".equals(correctAnswer), 2);
                    
                    quizDAO.addAnswerOption(trueOption);
                    quizDAO.addAnswerOption(falseOption);
                }
                
                // Update quiz question count
                quizDAO.updateQuizQuestionCount(quizId);
                
                request.setAttribute("success", "Question added successfully");
            } else {
                request.setAttribute("error", "Failed to add question");
            }
        } catch (NumberFormatException e) {
            request.setAttribute("error", "Invalid points value");
        }
        
        manageQuestions(request, response, quizId);
    }
    
    private void showEditQuestionForm(HttpServletRequest request, HttpServletResponse response, int questionId) 
            throws ServletException, IOException {
        Question question = quizDAO.getQuestionById(questionId);
        if (question == null) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND, "Question not found");
            return;
        }
        
        Quiz quiz = quizDAO.getQuizById(question.getQuizId());
        if (quiz == null) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND, "Quiz not found");
            return;
        }
        
        request.setAttribute("question", question);
        request.setAttribute("quiz", quiz);
        request.getRequestDispatcher("/WEB-INF/views/admin/edit-question.jsp").forward(request, response);
    }
    
    private void updateQuestion(HttpServletRequest request, HttpServletResponse response, int questionId) 
            throws ServletException, IOException {
        
        Question existingQuestion = quizDAO.getQuestionById(questionId);
        if (existingQuestion == null) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND, "Question not found");
            return;
        }
        
        String questionText = request.getParameter("questionText");
        String questionType = request.getParameter("questionType");
        String pointsStr = request.getParameter("points");
        
        if (questionText == null || questionText.trim().isEmpty()) {
            request.setAttribute("error", "Question text is required");
            showEditQuestionForm(request, response, questionId);
            return;
        }
        
        try {
            int points = Integer.parseInt(pointsStr);
            
            // Update question
            existingQuestion.setQuestionText(questionText.trim());
            existingQuestion.setQuestionType(Question.QuestionType.valueOf(questionType));
            existingQuestion.setPoints(points);
            
            if (quizDAO.updateQuestion(existingQuestion)) {
                // Safely upsert answer options without deleting referenced rows
                if ("MULTIPLE_CHOICE".equals(questionType)) {
                    String correctOption = request.getParameter("correctOption");
                    int correctOptionIndex = (correctOption != null) ? Integer.parseInt(correctOption) : -1;

                    for (int i = 1; i <= 4; i++) {
                        String optionText = request.getParameter("option" + i);
                        if (optionText != null && !optionText.trim().isEmpty()) {
                            quizDAO.upsertAnswerOption(questionId, i, optionText.trim(), i == correctOptionIndex);
                        }
                    }
                    // Ensure only one correct answer
                    if (correctOptionIndex >= 1 && correctOptionIndex <= 4) {
                        quizDAO.setCorrectOptionByOrder(questionId, correctOptionIndex);
                    }
                } else if ("TRUE_FALSE".equals(questionType)) {
                    String correctAnswer = request.getParameter("correctAnswer");
                    boolean isTrue = "true".equals(correctAnswer);
                    // Upsert both options
                    quizDAO.upsertAnswerOption(questionId, 1, "True", isTrue);
                    quizDAO.upsertAnswerOption(questionId, 2, "False", !isTrue);
                    // Ensure only one correct
                    quizDAO.setCorrectOptionByOrder(questionId, isTrue ? 1 : 2);
                }

                response.sendRedirect(request.getContextPath() + "/admin/quiz/questions/" + existingQuestion.getQuizId() + "?success=Question updated successfully");
            } else {
                request.setAttribute("error", "Failed to update question");
                showEditQuestionForm(request, response, questionId);
            }
        } catch (NumberFormatException e) {
            request.setAttribute("error", "Invalid points value");
            showEditQuestionForm(request, response, questionId);
        }
    }
    
    private void deleteQuestion(HttpServletRequest request, HttpServletResponse response, int questionId) 
            throws ServletException, IOException {
        
        Question question = quizDAO.getQuestionById(questionId);
        if (question == null) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND, "Question not found");
            return;
        }
        
        int quizId = question.getQuizId();
        
        if (quizDAO.deleteQuestion(questionId)) {
            // Update quiz question count
            quizDAO.updateQuizQuestionCount(quizId);
            response.sendRedirect(request.getContextPath() + "/admin/quiz/questions/" + quizId + "?success=Question deleted successfully");
        } else {
            response.sendRedirect(request.getContextPath() + "/admin/quiz/questions/" + quizId + "?error=Failed to delete question");
        }
    }

    private void deleteQuiz(HttpServletRequest request, HttpServletResponse response, int quizId) 
            throws ServletException, IOException {
        if (quizDAO.deleteQuiz(quizId)) {
            response.sendRedirect(request.getContextPath() + "/admin/dashboard");
        } else {
            response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Failed to delete quiz");
        }
    }
}
