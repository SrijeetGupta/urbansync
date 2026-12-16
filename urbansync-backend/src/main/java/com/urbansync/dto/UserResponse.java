package com.urbansync.dto;

import com.urbansync.entity.Role;
import com.urbansync.entity.User;

public record UserResponse(
        String id,
        Role role,
        String name,
        String email,
        String contact,
        String address,
        String departmentId
) {
    public static UserResponse from(User user) {
        return new UserResponse(
                user.getId(),
                user.getRole(),
                user.getName(),
                user.getEmail(),
                user.getContact(),
                user.getAddress(),
                user.getDepartmentId()
        );
    }
}
