package com.darla.askdocs.controller;

import com.darla.askdocs.dto.common.ApiEndpoint;
import com.darla.askdocs.dto.common.ApiResponse;
import com.darla.askdocs.dto.auth.AuthenticationRequest;
import com.darla.askdocs.dto.auth.SignupDto;
import com.darla.askdocs.service.AuthService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(ApiEndpoint.AUTH)
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping(ApiEndpoint.LOGIN)
    public ResponseEntity<?> login(@RequestBody AuthenticationRequest loginRequest) {
        return new ResponseEntity<>(
                ApiResponse.success(authService.authenticate(loginRequest), "Successfully logged in")
                , HttpStatus.CREATED
        );
    }

    @PostMapping(ApiEndpoint.SIGNUP)
    public ResponseEntity<?> register(@RequestBody SignupDto signupDto) {
        return new ResponseEntity<>(
                ApiResponse.success(authService.registerCompany(signupDto), "Successfully registered company"),
                HttpStatus.CREATED
        );
    }


}
