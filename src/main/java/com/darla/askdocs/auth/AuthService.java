package com.darla.askdocs.auth;

import com.darla.askdocs.common.AuthenticationRequest;
import com.darla.askdocs.common.AuthenticationResponse;
import com.darla.askdocs.common.ErrorCode;
import com.darla.askdocs.company.Company;
import com.darla.askdocs.company.CompanyService;
import com.darla.askdocs.exception.UnauthorizedException;
import com.darla.askdocs.service.JwtService;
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
        return Map.of(
                "companyId", companyService.registerCompany(signupDto).getId(),
                "username", signupDto.getUsername()
        );
    }

    public AuthenticationResponse authenticate(AuthenticationRequest request) {

        try {
            Authentication authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            request.getUsername(),
                            request.getPassword()
                    )
            );
            UserDetails userDetails = (UserDetails) authentication.getPrincipal();
            String jwtToken = jwtService.generateToken(userDetails);
            return AuthenticationResponse.builder()
                    .token(jwtToken)
                    .username(userDetails.getUsername())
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
