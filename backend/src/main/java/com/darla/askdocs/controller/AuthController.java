package com.darla.askdocs.controller;

import com.darla.askdocs.dto.common.ApiEndpoint;
import com.darla.askdocs.dto.common.ApiResponse;
import com.darla.askdocs.dto.auth.AuthenticationRequest;
import com.darla.askdocs.dto.auth.SignupDto;
import com.darla.askdocs.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(ApiEndpoint.AUTH)
@RequiredArgsConstructor
@Tag(name = "Authentication", description = "Endpoints for user authentication and registration")
public class AuthController {

    private final AuthService authService;

    @Operation(summary = "Login", description = "Authenticate a user and return a JWT token.")
    @io.swagger.v3.oas.annotations.responses.ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "Successfully logged in"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Invalid credentials")
    })
    @PostMapping(ApiEndpoint.LOGIN)
    public ResponseEntity<?> login(@RequestBody AuthenticationRequest loginRequest) {
        return new ResponseEntity<>(
                ApiResponse.success(authService.authenticate(loginRequest), "Successfully logged in")
                , HttpStatus.CREATED
        );
    }

    @Operation(summary = "Register Company", description = "Register a new company and return its details.")
    @io.swagger.v3.oas.annotations.responses.ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "Successfully registered company"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Invalid registration details")
    })
    @PostMapping(ApiEndpoint.SIGNUP)
    public ResponseEntity<?> register(@RequestBody SignupDto signupDto) {
        return new ResponseEntity<>(
                ApiResponse.success(authService.registerCompany(signupDto), "Successfully registered company"),
                HttpStatus.CREATED
        );
    }


}
