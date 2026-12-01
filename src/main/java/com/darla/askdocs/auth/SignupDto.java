package com.darla.askdocs.auth;

import lombok.Data;

@Data
public class SignupDto {
    private String companyName;
    private String username;
    private String password;
}
