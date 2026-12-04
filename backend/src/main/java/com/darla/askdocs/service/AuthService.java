package com.darla.askdocs.service;

import com.darla.askdocs.dto.auth.AuthenticationRequest;
import com.darla.askdocs.dto.auth.AuthenticationResponse;
import com.darla.askdocs.enums.ErrorCode;
import com.darla.askdocs.dto.auth.SignupDto;
import com.darla.askdocs.exception.UnauthorizedException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final CompanyService companyService;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;

    public Map<String, Object> registerCompany(SignupDto signupDto) {
        var company = companyService.registerCompany(signupDto);
        return Map.of(
                "companyId", company.getCompanyId(),
                "email", company.getEmail(),
                "username", company.getUsername()
        );
    }

    public AuthenticationResponse authenticate(AuthenticationRequest request) {

        try {
            Authentication authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            request.getEmail(),
                            request.getPassword()
                    )
            );
            UserDetails userDetails = (UserDetails) authentication.getPrincipal();
            String jwtToken = jwtService.generateToken(userDetails);
            return AuthenticationResponse.builder()
                    .token(jwtToken)
                    .email(((CompanyPrincipal) userDetails).getEmail())
                    .username(((CompanyPrincipal) userDetails).getAdminUsername())
                    .role(userDetails.getAuthorities().toString())
                    .build();
        } catch (AuthenticationException e) {
            throw new UnauthorizedException(
                    "Invalid email or password",
                    ErrorCode.INVALID_CREDENTIALS
            );
        }
    }



}
