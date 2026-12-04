package com.darla.askdocs.dto.auth;

import lombok.Data;

@Data
public class SignupDto {
    private String companyName;
    private String username;
    private String password;
}
