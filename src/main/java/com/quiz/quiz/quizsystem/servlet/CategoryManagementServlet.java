package com.quiz.quiz.quizsystem.servlet;

import com.quiz.quizsystem.dao.CategoryDAO;
import com.quiz.quizsystem.model.Category;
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
 * Servlet for category management (admin functionality)
 */
@WebServlet({"/admin/categories", "/admin/categories/*"})
public class CategoryManagementServlet extends HttpServlet {
    
    private CategoryDAO categoryDAO;
    
    @Override
    public void init() throws ServletException {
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
            												// List all categories
            listCategories(request, response);
        } else if (pathInfo.equals("/create")) {
            												// Show create category form
            showCreateCategoryForm(request, response);
        } else if (pathInfo.startsWith("/edit/")) {
            												// Show edit category form
            String categoryIdStr = pathInfo.substring(6);
            try {
                int categoryId = Integer.parseInt(categoryIdStr);
                showEditCategoryForm(request, response, categoryId);
            } catch (NumberFormatException e) {
                response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Invalid category ID");
            }
        } else if (pathInfo.equals("/api/list")) {
            												// API endpoint to return categories as JSON
            getCategoriesAsJson(request, response);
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
            														// Create new category
            createCategory(request, response);
        } else if (pathInfo.startsWith("/edit/")) {
            // Update category
            String categoryIdStr = pathInfo.substring(6);
            try {
                int categoryId = Integer.parseInt(categoryIdStr);
                updateCategory(request, response, categoryId);
            } catch (NumberFormatException e) {
                response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Invalid category ID");
            }
        } else if (pathInfo.startsWith("/delete/")) {
            // Delete category
            String categoryIdStr = pathInfo.substring(8);
            try {
                int categoryId = Integer.parseInt(categoryIdStr);
                deleteCategory(request, response, categoryId);
            } catch (NumberFormatException e) {
                response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Invalid category ID");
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
    
    private void listCategories(HttpServletRequest request, HttpServletResponse response) 
            throws ServletException, IOException {
        List<Category> categories = categoryDAO.getAllCategories();
        request.setAttribute("categories", categories);
        request.getRequestDispatcher("/WEB-INF/views/admin/category-list.jsp").forward(request, response);
    }
    
    private void showCreateCategoryForm(HttpServletRequest request, HttpServletResponse response) 
            throws ServletException, IOException {
        request.getRequestDispatcher("/WEB-INF/views/admin/category-form.jsp").forward(request, response);
    }
    
    private void showEditCategoryForm(HttpServletRequest request, HttpServletResponse response, int categoryId) 
            throws ServletException, IOException {
        Category category = categoryDAO.getCategoryById(categoryId);
        if (category == null) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND, "Category not found");
            return;
        }
        
        request.setAttribute("category", category);
        request.getRequestDispatcher("/WEB-INF/views/admin/category-form.jsp").forward(request, response);
    }
    
    private void createCategory(HttpServletRequest request, HttpServletResponse response) 
            throws ServletException, IOException {
        
        String categoryName = request.getParameter("categoryName");
        String description = request.getParameter("description");
        
        // Validate input
        if (categoryName == null || categoryName.trim().isEmpty()) {
            request.setAttribute("error", "Category name is required");
            showCreateCategoryForm(request, response);
            return;
        }
        
        // Check if category name already exists
        List<Category> existingCategories = categoryDAO.getAllCategories();
        for (Category cat : existingCategories) {
            if (cat.getCategoryName().equalsIgnoreCase(categoryName.trim())) {
                request.setAttribute("error", "Category name already exists");
                request.setAttribute("categoryName", categoryName);
                request.setAttribute("description", description);
                showCreateCategoryForm(request, response);
                return;
            }
        }
        
        Category category = new Category(categoryName.trim(), description != null ? description.trim() : "");
        
        if (categoryDAO.createCategory(category)) {
            response.sendRedirect(request.getContextPath() + "/admin/categories?success=Category created successfully");
        } else {
            request.setAttribute("error", "Failed to create category");
            request.setAttribute("categoryName", categoryName);
            request.setAttribute("description", description);
            showCreateCategoryForm(request, response);
        }
    }
    
    private void getCategoriesAsJson(HttpServletRequest request, HttpServletResponse response) 
            throws ServletException, IOException {
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        
        List<Category> categories = categoryDAO.getAllCategories();
        StringBuilder json = new StringBuilder();
        json.append("[");
        
        for (int i = 0; i < categories.size(); i++) {
            Category category = categories.get(i);
            json.append("{");
            json.append("\"categoryId\":").append(category.getCategoryId()).append(",");
            json.append("\"categoryName\":\"").append(escapeJson(category.getCategoryName())).append("\"");
            json.append("}");
            
            if (i < categories.size() - 1) {
                json.append(",");
            }
        }
        
        json.append("]");
        response.getWriter().write(json.toString());
    }
    
    private String escapeJson(String str) {
        if (str == null) return "";
        return str.replace("\"", "\\\"").replace("\\", "\\\\");
    }
    
    private void updateCategory(HttpServletRequest request, HttpServletResponse response, int categoryId) 
            throws ServletException, IOException {
        String categoryName = request.getParameter("categoryName");
        String description = request.getParameter("description");

        // Validate input
        if (categoryName == null || categoryName.trim().isEmpty()) {
            request.setAttribute("error", "Category name is required");
            showEditCategoryForm(request, response, categoryId);
            return;
        }

        // Ensure the category exists
        Category existing = categoryDAO.getCategoryById(categoryId);
        if (existing == null) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND, "Category not found");
            return;
        }

        // Check for duplicate name excluding current category
        if (categoryDAO.isCategoryNameExists(categoryName.trim(), categoryId)) {
            request.setAttribute("error", "Another category with this name already exists");
            request.setAttribute("category", existing);
            showEditCategoryForm(request, response, categoryId);
            return;
        }

        existing.setCategoryName(categoryName.trim());
        existing.setDescription(description != null ? description.trim() : "");

        if (categoryDAO.updateCategory(existing)) {
            response.sendRedirect(request.getContextPath() + "/admin/categories?success=Category updated successfully");
        } else {
            request.setAttribute("error", "Failed to update category");
            request.setAttribute("category", existing);
            showEditCategoryForm(request, response, categoryId);
        }
    }
    
    private void deleteCategory(HttpServletRequest request, HttpServletResponse response, int categoryId) 
            throws ServletException, IOException {
        // Optionally: Check referential integrity here if quizzes reference categories.
        boolean deleted = categoryDAO.deleteCategory(categoryId);
        if (deleted) {
            response.sendRedirect(request.getContextPath() + "/admin/categories?success=Category deleted successfully");
        } else {
            response.sendRedirect(request.getContextPath() + "/admin/categories?error=Failed to delete category");
        }
    }
}
