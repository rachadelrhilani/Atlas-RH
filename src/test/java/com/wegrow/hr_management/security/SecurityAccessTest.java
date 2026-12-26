package com.wegrow.hr_management.security;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.wegrow.hr_management.dto.request.LoginRequest;
import com.wegrow.hr_management.model.Employee;
import com.wegrow.hr_management.model.Role;
import com.wegrow.hr_management.repository.EmployeeRepository;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:securitydb;DB_CLOSE_DELAY=-1;MODE=MySQL;DATABASE_TO_UPPER=false",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.generate-ddl=true",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect",
        "spring.liquibase.enabled=false",
        "jwt.secret=security-test-secret-key-at-least-32-characters-long",
        "jwt.expiration=86400000"
})
@Transactional
class SecurityAccessTest {

    private static final String PASSWORD = "Password@123";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private EmployeeRepository employeeRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Value("${jwt.secret}")
    private String jwtSecret;

    private Employee rh;
    private Employee manager;
    private Employee employe;

    @BeforeEach
    void setUp() {
        rh = employeeRepository.save(Employee.builder()
                .matricule("SEC-RH-01")
                .firstName("Admin")
                .lastName("RH")
                .email("rh.security@wegrow.com")
                .position("Responsable RH")
                .hireDate(LocalDate.of(2022, 1, 1))
                .role(Role.RH)
                .password(passwordEncoder.encode(PASSWORD))
                .build());

        manager = employeeRepository.save(Employee.builder()
                .matricule("SEC-MGR-01")
                .firstName("Karim")
                .lastName("Manager")
                .email("manager.security@wegrow.com")
                .position("Manager")
                .hireDate(LocalDate.of(2022, 1, 1))
                .role(Role.MANAGER)
                .password(passwordEncoder.encode(PASSWORD))
                .build());

        employe = employeeRepository.save(Employee.builder()
                .matricule("SEC-EMP-01")
                .firstName("Youssef")
                .lastName("Employe")
                .email("employe.security@wegrow.com")
                .position("Développeur")
                .hireDate(LocalDate.of(2023, 1, 1))
                .role(Role.EMPLOYE)
                .password(passwordEncoder.encode(PASSWORD))
                .build());
    }

    private String login(String email, String password) throws Exception {
        LoginRequest request = new LoginRequest(email, password);
        MvcResult result = mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.get("token").asText();
    }

    @Test
    @DisplayName("POST /auth/login - Retourne un token JWT et le rôle pour des identifiants valides")
    void login_WithValidCredentials_ReturnsJwtToken() throws Exception {
        LoginRequest request = new LoginRequest(rh.getEmail(), PASSWORD);

        MvcResult result = mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.type").value("Bearer"))
                .andExpect(jsonPath("$.role").value("RH"))
                .andReturn();

        String token = objectMapper.readTree(result.getResponse().getContentAsString()).get("token").asText();
        assertThat(token.split("\\.")).hasSize(3);
    }

    @Test
    @DisplayName("POST /auth/login - Retourne 401 avec un mauvais mot de passe")
    void login_WithWrongPassword_Returns401() throws Exception {
        LoginRequest request = new LoginRequest(rh.getEmail(), "WrongPassword");

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value("UNAUTHORIZED"));
    }

    @Test
    @DisplayName("POST /auth/login - Retourne 401 avec un email inconnu")
    void login_WithUnknownEmail_Returns401() throws Exception {
        LoginRequest request = new LoginRequest("inconnu@wegrow.com", PASSWORD);

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value("UNAUTHORIZED"));
    }

    @Test
    @DisplayName("POST /auth/login - Retourne 400 si les champs sont manquants")
    void login_WithInvalidPayload_Returns400() throws Exception {
        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"\",\"password\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.email").exists())
                .andExpect(jsonPath("$.password").exists());
    }

    @Test
    @DisplayName("POST /auth/login - Retourne le bon rôle pour MANAGER et EMPLOYE")
    void login_WithManagerAndEmployeeAccounts_ReturnsMatchingRoles() throws Exception {
        LoginRequest managerRequest = new LoginRequest(manager.getEmail(), PASSWORD);
        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(managerRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("MANAGER"))
                .andExpect(jsonPath("$.token").isNotEmpty());

        LoginRequest employeeRequest = new LoginRequest(employe.getEmail(), PASSWORD);
        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(employeeRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("EMPLOYE"))
                .andExpect(jsonPath("$.token").isNotEmpty());
    }

    @Test
    @DisplayName("401 - Accès à un endpoint protégé sans token")
    void protectedEndpoint_WithoutToken_Returns401() throws Exception {
        mockMvc.perform(get("/api/v1/departments"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value("UNAUTHORIZED"));
    }

    @Test
    @DisplayName("401 - Accès avec un token JWT invalide")
    void protectedEndpoint_WithInvalidToken_Returns401() throws Exception {
        mockMvc.perform(get("/api/v1/departments")
                        .header("Authorization", "Bearer token.invalide.signature"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("401 - Accès avec un token signé par une autre clé (signature invalide)")
    void protectedEndpoint_WithWrongSignatureToken_Returns401() throws Exception {
        SecretKey otherKey = Keys.hmacShaKeyFor(
                "another-security-test-secret-key-at-least-32-characters".getBytes(StandardCharsets.UTF_8));
        String forgedToken = Jwts.builder()
                .subject(rh.getEmail())
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + 3600000))
                .signWith(otherKey)
                .compact();

        mockMvc.perform(get("/api/v1/departments")
                        .header("Authorization", "Bearer " + forgedToken))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("401 - Accès avec un token JWT expiré")
    void protectedEndpoint_WithExpiredToken_Returns401() throws Exception {
        SecretKey key = Keys.hmacShaKeyFor(jwtSecret.getBytes(StandardCharsets.UTF_8));
        String expiredToken = Jwts.builder()
                .subject(rh.getEmail())
                .issuedAt(new Date(System.currentTimeMillis() - 7200000))
                .expiration(new Date(System.currentTimeMillis() - 3600000))
                .signWith(key)
                .compact();

        mockMvc.perform(get("/api/v1/departments")
                        .header("Authorization", "Bearer " + expiredToken))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("401 - Token valide mais utilisateur inexistant")
    void protectedEndpoint_WithUnknownUserToken_Returns401() throws Exception {
        SecretKey key = Keys.hmacShaKeyFor(jwtSecret.getBytes(StandardCharsets.UTF_8));
        String token = Jwts.builder()
                .subject("inconnu@wegrow.com")
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + 3600000))
                .signWith(key)
                .compact();

        mockMvc.perform(get("/api/v1/departments")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("200 - Le rôle RH accède aux endpoints RH")
    void rhToken_CanAccessRhEndpoints_Returns200() throws Exception {
        String token = login(rh.getEmail(), PASSWORD);

        mockMvc.perform(get("/api/v1/departments")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("403 - Le rôle EMPLOYE ne peut pas accéder aux endpoints RH")
    void employeeToken_CannotAccessRhEndpoints_Returns403() throws Exception {
        String token = login(employe.getEmail(), PASSWORD);

        mockMvc.perform(get("/api/v1/departments")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value("FORBIDDEN"));
    }

    @Test
    @DisplayName("403 - Le rôle MANAGER ne peut pas accéder aux endpoints RH")
    void managerToken_CannotAccessRhEndpoints_Returns403() throws Exception {
        String token = login(manager.getEmail(), PASSWORD);

        mockMvc.perform(get("/api/v1/employees")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("200 - Le rôle MANAGER accède aux endpoints Manager")
    void managerToken_CanAccessManagerEndpoints_Returns200() throws Exception {
        String token = login(manager.getEmail(), PASSWORD);

        mockMvc.perform(get("/api/v1/manager/" + manager.getId() + "/pending-requests")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("403 - Le rôle RH ne peut pas accéder aux endpoints Manager")
    void rhToken_CannotAccessManagerEndpoints_Returns403() throws Exception {
        String token = login(rh.getEmail(), PASSWORD);

        mockMvc.perform(get("/api/v1/manager/" + manager.getId() + "/pending-requests")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("403 - Le rôle EMPLOYE ne peut pas accéder aux endpoints Manager")
    void employeeToken_CannotAccessManagerEndpoints_Returns403() throws Exception {
        String token = login(employe.getEmail(), PASSWORD);

        mockMvc.perform(get("/api/v1/manager/" + manager.getId() + "/pending-requests")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("200 - Le rôle EMPLOYE accède à son espace employé")
    void employeeToken_CanAccessEmployeePortalEndpoints_Returns200() throws Exception {
        String token = login(employe.getEmail(), PASSWORD);

        mockMvc.perform(get("/api/v1/employee-portal/" + employe.getId() + "/seniority")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("403 - Le rôle RH ne peut pas accéder à l'espace employé")
    void rhToken_CannotAccessEmployeePortalEndpoints_Returns403() throws Exception {
        String token = login(rh.getEmail(), PASSWORD);

        mockMvc.perform(get("/api/v1/employee-portal/" + employe.getId() + "/seniority")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("403 - Le rôle MANAGER ne peut pas accéder à l'espace employé")
    void managerToken_CannotAccessEmployeePortalEndpoints_Returns403() throws Exception {
        String token = login(manager.getEmail(), PASSWORD);

        mockMvc.perform(get("/api/v1/employee-portal/" + employe.getId() + "/seniority")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }
}
