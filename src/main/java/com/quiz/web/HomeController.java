package com.quiz.web;

import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class HomeController {

    @GetMapping("/")
    public String home(HttpSession session) {
        Object userType = session.getAttribute("userType");
        if (userType != null) {
            if ("ADMIN".equals(userType)) {
                return "redirect:/admin/dashboard";
            }
            return "redirect:/student/dashboard";
        }
        return "redirect:/login";
    }
}
