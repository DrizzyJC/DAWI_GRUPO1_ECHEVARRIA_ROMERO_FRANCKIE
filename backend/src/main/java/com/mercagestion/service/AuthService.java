package com.mercagestion.service;

import com.mercagestion.dto.CambioPasswordRequest;
import com.mercagestion.dto.LoginRequest;
import com.mercagestion.dto.LoginResponse;

public interface AuthService {

    LoginResponse login(LoginRequest request);

    void cambiarPassword(CambioPasswordRequest request);
}
