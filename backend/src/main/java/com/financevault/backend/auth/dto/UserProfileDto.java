package com.financevault.backend.auth.dto;

import com.financevault.backend.auth.User;

public record UserProfileDto(String id, String email, String displayName) {

    public static UserProfileDto from(User user) {
        return new UserProfileDto(user.getId().toString(), user.getEmail(), user.getDisplayName());
    }
}
