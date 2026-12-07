package com.epam.gym.controller;

import com.epam.gym.dto.AuthDto;
import com.epam.gym.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@Slf4j
@Validated
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Tag(name = "Authentication", description = "Endpoints for user login and password management")
public class AuthController {

    private final AuthService authService;


    @GetMapping("/login")
    @Operation(summary = "User login", description = "Authenticates a trainee or trainer using username and password")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Authentication successful"),
            @ApiResponse(responseCode = "400", description = "Missing or blank username/password"),
            @ApiResponse(responseCode = "401", description = "Invalid username or password")
    })
    public ResponseEntity<Void> login(
            @Parameter(description = "User's unique username", required = true)
            @RequestParam("username") @NotBlank(message = "{validation.user.username.required}") String username,

            @Parameter(description = "User's password", required = true)
            @RequestParam("password") @NotBlank(message = "{validation.user.password.required}") String password) {

        log.info("GET /api/auth/login - Login attempt for username: {}", username);
        authService.login(username, password);
        return ResponseEntity.ok().build();
    }

    @PutMapping("/login")
    @Operation(summary = "Change password", description = "Updates user password after verifying the old password")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Password successfully changed"),
            @ApiResponse(responseCode = "400", description = "Validation error in request body"),
            @ApiResponse(responseCode = "401", description = "Invalid username or old password")
    })
    public ResponseEntity<Void> changeLogin(
            @Valid @RequestBody AuthDto.ChangeLoginRequest request) {

        log.info("PUT /api/auth/login - Password change request for username: {}", request.username());
        authService.changePassword(request);
        return ResponseEntity.ok().build();
    }
}
