package com.smartbilling.dto;

import com.smartbilling.entity.Role;

public record UserResponse(
        Long id,
        String name,
        String email,
        Role role
) {
}