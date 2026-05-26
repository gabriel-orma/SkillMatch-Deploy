package com.example.skillmatchproject.services;

import com.example.skillmatchproject.dtos.*;
import com.example.skillmatchproject.entities.Company;
import com.example.skillmatchproject.entities.User;
import com.example.skillmatchproject.exceptions.EmailAlreadyExistsException;
import com.example.skillmatchproject.exceptions.InvalidCredentialsException;
import com.example.skillmatchproject.repositories.CompanyRepository;
import com.example.skillmatchproject.repositories.UserRepository;
import com.example.skillmatchproject.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.modelmapper.ModelMapper;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("AuthService Tests")
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private CompanyRepository companyRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @Mock
    private ModelMapper modelMapper;

    @InjectMocks
    private AuthService authService;

    private UserRegisterDTO userRegisterDTO;
    private CompanyRegisterDTO companyRegisterDTO;
    private LoginRequestDTO loginRequestDTO;
    private User testUser;
    private Company testCompany;

    @BeforeEach
    void setUp() {
        userRegisterDTO = new UserRegisterDTO();
        userRegisterDTO.setFirstName("Maria");
        userRegisterDTO.setLastName("Garcia");
        userRegisterDTO.setEmail("maria.garcia@uni.edu");
        userRegisterDTO.setPassword("Maria123!");
        userRegisterDTO.setGithubUser("mariagarcia");

        companyRegisterDTO = new CompanyRegisterDTO();
        companyRegisterDTO.setName("Acme Corp");
        companyRegisterDTO.setEmail("recruiter@acme.com");
        companyRegisterDTO.setPassword("Acme12345!");
        companyRegisterDTO.setDescription("A leading software company");

        loginRequestDTO = new LoginRequestDTO();
        loginRequestDTO.setEmail("maria.garcia@uni.edu");
        loginRequestDTO.setPassword("Maria123!");
        loginRequestDTO.setAccountType("USER");

        testUser = User.builder()
                .id(1L)
                .firstName("Maria")
                .lastName("Garcia")
                .email("maria.garcia@uni.edu")
                .password("encoded_password")
                .githubUser("mariagarcia")
                .build();

        testCompany = Company.builder()
                .id(1L)
                .name("Acme Corp")
                .email("recruiter@acme.com")
                .password("encoded_password")
                .description("A leading software company")
                .build();
    }

    @Test
    @DisplayName("Should register user successfully when email is unique")
    void shouldRegisterUserSuccessfullyWhenEmailIsUnique() {
        when(userRepository.existsByEmail(anyString())).thenReturn(false);
        when(companyRepository.existsByEmail(anyString())).thenReturn(false);
        when(modelMapper.map(any(UserRegisterDTO.class), eq(User.class))).thenReturn(testUser);
        when(passwordEncoder.encode(anyString())).thenReturn("encoded_password");
        when(userRepository.save(any(User.class))).thenReturn(testUser);
        when(jwtService.generateToken(anyString(), any(), anyString())).thenReturn("jwt_token_123");

        AuthResponseDTO response = authService.registerUser(userRegisterDTO);

        assertThat(response).isNotNull();
        assertThat(response.getToken()).isEqualTo("jwt_token_123");
        assertThat(response.getId()).isEqualTo(1L);
        assertThat(response.getRole()).isEqualTo("ROLE_USER");
        verify(userRepository).save(any(User.class));
    }

    @Test
    @DisplayName("Should throw EmailAlreadyExistsException when registering user with duplicate email")
    void shouldThrowEmailAlreadyExistsExceptionWhenRegisteringUserWithDuplicateEmail() {
        when(userRepository.existsByEmail("maria.garcia@uni.edu")).thenReturn(true);

        assertThatThrownBy(() -> authService.registerUser(userRegisterDTO))
                .isInstanceOf(EmailAlreadyExistsException.class)
                .hasMessageContaining("email ya está registrado");

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    @DisplayName("Should throw EmailAlreadyExistsException when registering user with company email")
    void shouldThrowEmailAlreadyExistsExceptionWhenRegisteringUserWithCompanyEmail() {
        when(userRepository.existsByEmail(anyString())).thenReturn(false);
        when(companyRepository.existsByEmail(anyString())).thenReturn(true);

        assertThatThrownBy(() -> authService.registerUser(userRegisterDTO))
                .isInstanceOf(EmailAlreadyExistsException.class);
    }

    @Test
    @DisplayName("Should register company successfully when email is unique")
    void shouldRegisterCompanySuccessfullyWhenEmailIsUnique() {
        when(userRepository.existsByEmail(anyString())).thenReturn(false);
        when(companyRepository.existsByEmail(anyString())).thenReturn(false);
        when(modelMapper.map(any(CompanyRegisterDTO.class), eq(Company.class))).thenReturn(testCompany);
        when(passwordEncoder.encode(anyString())).thenReturn("encoded_password");
        when(companyRepository.save(any(Company.class))).thenReturn(testCompany);
        when(jwtService.generateToken(anyString(), any(), anyString())).thenReturn("jwt_token_456");

        AuthResponseDTO response = authService.registerCompany(companyRegisterDTO);

        assertThat(response).isNotNull();
        assertThat(response.getToken()).isEqualTo("jwt_token_456");
        assertThat(response.getRole()).isEqualTo("ROLE_COMPANY");
        verify(companyRepository).save(any(Company.class));
    }

    @Test
    @DisplayName("Should throw EmailAlreadyExistsException when registering company with duplicate email")
    void shouldThrowEmailAlreadyExistsExceptionWhenRegisteringCompanyWithDuplicateEmail() {
        when(companyRepository.existsByEmail("recruiter@acme.com")).thenReturn(true);

        assertThatThrownBy(() -> authService.registerCompany(companyRegisterDTO))
                .isInstanceOf(EmailAlreadyExistsException.class);

        verify(companyRepository, never()).save(any(Company.class));
    }

    @Test
    @DisplayName("Should login user successfully with valid credentials")
    void shouldLoginUserSuccessfullyWithValidCredentials() {
        when(userRepository.findByEmail("maria.garcia@uni.edu")).thenReturn(Optional.of(testUser));
        when(passwordEncoder.matches("Maria123!", "encoded_password")).thenReturn(true);
        when(jwtService.generateToken(anyString(), any(), anyString())).thenReturn("jwt_token_789");

        AuthResponseDTO response = authService.login(loginRequestDTO);

        assertThat(response).isNotNull();
        assertThat(response.getToken()).isEqualTo("jwt_token_789");
        assertThat(response.getRole()).isEqualTo("ROLE_USER");
    }

    @Test
    @DisplayName("Should throw InvalidCredentialsException when login with wrong password")
    void shouldThrowInvalidCredentialsExceptionWhenLoginWithWrongPassword() {
        when(userRepository.findByEmail("maria.garcia@uni.edu")).thenReturn(Optional.of(testUser));
        when(passwordEncoder.matches("Maria123!", "encoded_password")).thenReturn(false);

        assertThatThrownBy(() -> authService.login(loginRequestDTO))
                .isInstanceOf(InvalidCredentialsException.class)
                .hasMessageContaining("Credenciales incorrectas");
    }

    @Test
    @DisplayName("Should throw InvalidCredentialsException when login with non-existent email")
    void shouldThrowInvalidCredentialsExceptionWhenLoginWithNonExistentEmail() {
        when(userRepository.findByEmail("maria.garcia@uni.edu")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.login(loginRequestDTO))
                .isInstanceOf(InvalidCredentialsException.class);
    }

    @Test
    @DisplayName("Should login company successfully with valid credentials")
    void shouldLoginCompanySuccessfullyWithValidCredentials() {
        loginRequestDTO.setEmail("recruiter@acme.com");
        loginRequestDTO.setPassword("Acme12345!");
        loginRequestDTO.setAccountType("COMPANY");

        when(companyRepository.findByEmail("recruiter@acme.com")).thenReturn(Optional.of(testCompany));
        when(passwordEncoder.matches("Acme12345!", "encoded_password")).thenReturn(true);
        when(jwtService.generateToken(anyString(), any(), anyString())).thenReturn("jwt_token_company");

        AuthResponseDTO response = authService.login(loginRequestDTO);

        assertThat(response).isNotNull();
        assertThat(response.getRole()).isEqualTo("ROLE_COMPANY");
    }

    @Test
    @DisplayName("Should throw IllegalArgumentException when account type is invalid")
    void shouldThrowIllegalArgumentExceptionWhenAccountTypeIsInvalid() {
        loginRequestDTO.setAccountType("INVALID_TYPE");

        assertThatThrownBy(() -> authService.login(loginRequestDTO))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("accountType debe ser USER o COMPANY");
    }

    @Test
    @DisplayName("Should encode password during user registration")
    void shouldEncodePasswordDuringUserRegistration() {
        when(userRepository.existsByEmail(anyString())).thenReturn(false);
        when(companyRepository.existsByEmail(anyString())).thenReturn(false);
        when(modelMapper.map(any(UserRegisterDTO.class), eq(User.class))).thenReturn(testUser);
        when(passwordEncoder.encode("Maria123!")).thenReturn("encoded_password");
        when(userRepository.save(any(User.class))).thenReturn(testUser);
        when(jwtService.generateToken(anyString(), any(), anyString())).thenReturn("token");

        authService.registerUser(userRegisterDTO);

        verify(passwordEncoder).encode("Maria123!");
    }
}
