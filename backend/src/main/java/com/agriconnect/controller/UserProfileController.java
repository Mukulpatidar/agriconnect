package com.agriconnect.controller;

import com.agriconnect.dto.Dtos.PasswordChangeRequest;
import com.agriconnect.dto.Dtos.ProfileUpdateRequest;
import com.agriconnect.dto.Dtos.UserResponse;
import com.agriconnect.service.UserProfileService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/users/me")
public class UserProfileController {
    private final UserProfileService profiles;

    public UserProfileController(UserProfileService profiles) {
        this.profiles = profiles;
    }

    @GetMapping
    public UserResponse myProfile() {
        return profiles.myProfile();
    }

    @PutMapping
    public UserResponse updateMyProfile(@Valid @RequestBody ProfileUpdateRequest request) {
        return profiles.updateMyProfile(request);
    }

    @PutMapping("/password")
    public ResponseEntity<Void> changePassword(@Valid @RequestBody PasswordChangeRequest request) {
        profiles.changePassword(request);
        return ResponseEntity.noContent().build();
    }
}
