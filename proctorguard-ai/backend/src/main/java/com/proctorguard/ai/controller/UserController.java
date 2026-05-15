package com.proctorguard.ai.controller;

import com.proctorguard.ai.dto.UserMeResponse;
import com.proctorguard.ai.entity.User;
import com.proctorguard.ai.service.CurrentUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {
    private final CurrentUserService currentUserService;

    @GetMapping("/me")
    public UserMeResponse me() {
        User user = currentUserService.getCurrentUser();
        return new UserMeResponse(user.getId(), user.getFullName(), user.getEmail(), user.getRole(), user.getCreatedAt());
    }
}
