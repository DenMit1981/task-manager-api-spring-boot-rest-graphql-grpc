package com.example.tasks.config.security;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;

import java.io.IOException;

import static com.example.tasks.util.Constants.Errors.USER_LOGIN_NOT_FOUND;

public class CustomAuthenticationEntryPoint implements AuthenticationEntryPoint {

    @Override
    public void commence(HttpServletRequest req, HttpServletResponse res,
                         AuthenticationException authException) throws IOException, ServletException {
        res.setStatus(403);

        res.getWriter().write(USER_LOGIN_NOT_FOUND);
    }
}

