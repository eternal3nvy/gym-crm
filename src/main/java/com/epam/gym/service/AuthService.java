package com.epam.gym.service;

import com.epam.gym.dto.AuthDto;

public interface AuthService {
    void login(String username, String password);
    void changePassword(AuthDto.ChangeLoginRequest request);
    void setActivation(AuthDto.ActivationRequest request);
}
