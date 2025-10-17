package com.quiz.web;

import com.quiz.quizsystem.dao.UserDAO;
import com.quiz.quizsystem.model.User;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class RegisterController {

    private final UserDAO userDAO = new UserDAO();

    @GetMapping("/register")
    public String registerForm() {
        return "views/register"; // templates/views/register.html
    }

    @PostMapping("/register")
    public String doRegister(@RequestParam String fullName,
                             @RequestParam String username,
                             @RequestParam String email,
                             @RequestParam String password,
                             Model model,
                             HttpSession session) {
        // Basic required
        if (isBlank(fullName) || isBlank(username) || isBlank(email) || isBlank(password)) {
            model.addAttribute("error", "All fields are required");
            return "views/register";
        }
        // Uniqueness
        if (userDAO.usernameExists(username)) {
            model.addAttribute("error", "Username already exists");
            return "views/register";
        }
        if (userDAO.emailExists(email)) {
            model.addAttribute("error", "Email already registered");
            return "views/register";
        }

        // Create user (DAO expects plain text password in password_hash)
        User u = new User();
        u.setFullName(fullName.trim());
        u.setUsername(username.trim());
        u.setEmail(email.trim());
        u.setPasswordHash(password); // NOTE: plaintext per current DAO
        u.setUserType(User.UserType.STUDENT);
        u.setActive(true);

        boolean ok = userDAO.createUser(u);
        if (!ok) {
            model.addAttribute("error", "Failed to create account. Please try again.");
            return "views/register";
        }
        // Redirect to login page instead of auto-login
        return "redirect:/login?success=Account created. Please sign in.";
    }

    private boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }
}
