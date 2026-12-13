package com.epam.gym.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public final class AuthDto {
    private AuthDto() {}

    public record RegistrationResponse(
            String username,
            String password
    ) {}

    public record ChangeLoginRequest(
            @NotBlank(message = "{validation.user.username.required}")
            String username,

            @NotBlank(message = "{validation.user.oldPassword.required}")
            String oldPassword,

            @NotBlank(message = "{validation.user.newPassword.required}")
            String newPassword
    ) {}

    public record ActivationRequest(
            String username, // not blank, because take username from pathvar in controller and validate it there

            @NotNull(message = "{validation.user.isActive.required}")
            Boolean isActive
    ) {}
}
