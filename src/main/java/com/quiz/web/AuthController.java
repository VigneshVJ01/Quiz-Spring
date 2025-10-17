package com.quiz.web;

import com.quiz.quizsystem.dao.UserDAO;
import com.quiz.quizsystem.model.User;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class AuthController {

    private final UserDAO userDAO = new UserDAO();

    @GetMapping("/login")
    public String loginForm() {
        return "views/login"; // templates/views/login.html
    }

    @PostMapping("/login")
    public String doLogin(@RequestParam String username,
                          @RequestParam String password,
                          HttpSession session,
                          Model model,
                          RedirectAttributes ra) {
        if (username == null || username.trim().isEmpty() || password == null || password.trim().isEmpty()) {
            model.addAttribute("error", "Username and password are required");
            return "views/login";
        }

        User user = userDAO.authenticateUser(username.trim(), password);
        if (user == null) {
            model.addAttribute("error", "Invalid username or password");
            return "views/login";
        }

        session.setAttribute("user", user);
        session.setAttribute("userId", user.getUserId());
        session.setAttribute("userType", user.getUserType().name());
        session.setAttribute("fullName", user.getFullName());

        if (user.getUserType() == User.UserType.ADMIN) {
            return "redirect:/admin/dashboard";
        }
        return "redirect:/student/dashboard";
    }

    @GetMapping("/logout")
    public String logout(HttpSession session, RedirectAttributes ra) {
        session.invalidate();
        ra.addFlashAttribute("message", "Logged out successfully");
        return "redirect:/login";
    }
}
