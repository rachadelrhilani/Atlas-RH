package com.wegrow.hr_management.controller;

import com.wegrow.hr_management.dto.response.AuthResponse;
import com.wegrow.hr_management.dto.request.LoginRequest;
import com.wegrow.hr_management.model.Employee;
import com.wegrow.hr_management.repository.EmployeeRepository;
import com.wegrow.hr_management.service.impl.JwtService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/auth")
@Tag(name = "Authentification", description = "Connexion et génération du token JWT")
@SecurityRequirements
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final EmployeeRepository employeeRepository;

    public AuthController(AuthenticationManager authenticationManager,
                          JwtService jwtService,
                          EmployeeRepository employeeRepository) {
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.employeeRepository = employeeRepository;
    }

    @PostMapping("/login")
    @Operation(summary = "Connexion", description = "Authentifie l'employé et retourne un token JWT à utiliser dans le bouton Authorize.")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.email(), request.password())
        );

        UserDetails userDetails = (UserDetails) authentication.getPrincipal();
        Employee employee = employeeRepository.findByEmail(userDetails.getUsername())
                .orElseThrow();

        String jwtToken = jwtService.generateToken(userDetails, employee.getRole().name());

        AuthResponse response = new AuthResponse(
                jwtToken,
                "Bearer",
                jwtService.getExpirationTime(),
                employee.getRole().name()
        );

        return ResponseEntity.ok(response);
    }
}