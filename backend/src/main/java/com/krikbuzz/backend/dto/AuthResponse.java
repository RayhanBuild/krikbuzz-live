
package com.krikbuzz.backend.dto;

import com.krikbuzz.backend.model.Role;

public record AuthResponse(
        String token,
        UserResponse user
) {
    public record UserResponse(
            String id,
            String name,
            String email,
            Role role
    ) {}
}
