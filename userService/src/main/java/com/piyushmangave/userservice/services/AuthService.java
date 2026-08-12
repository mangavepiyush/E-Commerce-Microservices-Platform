package com.piyushmangave.userservice.services;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.piyushmangave.userservice.clients.KafkaProducerClient;
import com.piyushmangave.userservice.dtos.EmailDto;
import com.piyushmangave.userservice.exceptions.UserAlreadyExistsException;
import com.piyushmangave.userservice.exceptions.UserNotFoundException;
import com.piyushmangave.userservice.exceptions.WrongPasswordException;
import com.piyushmangave.userservice.models.Role;
import com.piyushmangave.userservice.models.Session;
import com.piyushmangave.userservice.models.User;
import com.piyushmangave.userservice.repositories.RoleRepository;
import com.piyushmangave.userservice.repositories.SessionRepository;
import com.piyushmangave.userservice.repositories.UserRepository;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jws;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.oauth2.server.authorization.OAuth2Authorization;
import org.springframework.security.oauth2.server.authorization.OAuth2TokenType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.stream.Collectors;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.*;

@Service
public class AuthService {
    private UserRepository userRepository;
    private final RoleRepository roleRepository;
    private BCryptPasswordEncoder bCryptPasswordEncoder;
    private SecretKey key = Keys.hmacShaKeyFor("secretKeyforKeepingSecretKeySCRT".getBytes(StandardCharsets.UTF_8));
    private SessionRepository sessionRepository;

    @Value("${spring.mail.username}")
    private String fromEmail;

    @Autowired
    private KafkaProducerClient kafkaProducerClient;

    @Autowired
    private ObjectMapper objectMapper;

    public AuthService(UserRepository userRepository, RoleRepository roleRepository,
                       BCryptPasswordEncoder bCryptPasswordEncoder,
                       SessionRepository sessionRepository) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.bCryptPasswordEncoder = bCryptPasswordEncoder;
        this.sessionRepository = sessionRepository;
    }

    public boolean signUp(String email, String password)
            throws UserAlreadyExistsException {

        if (userRepository.findByEmail(email).isPresent()) {
            throw new UserAlreadyExistsException(
                    "User with email: " + email + " already exists"
            );
        }

        User user = new User();

        user.setEmail(email);
        user.setPassword(bCryptPasswordEncoder.encode(password));

        // Assign USER role by default
        Role userRole = roleRepository
                .findByRole("ROLE_USER")
                .orElseThrow(() ->
                        new RuntimeException("ROLE_USER not found"));

        user.getRoles().add(userRole);

        userRepository.save(user);

        try {
            EmailDto emailDto = new EmailDto();
            emailDto.setTo(email);
            emailDto.setSubject("Welcome to Scaler");
            emailDto.setBody("Have a pleasant learning experience.");
            emailDto.setFrom(fromEmail);

            kafkaProducerClient.sendMessage(
                    "user_signedin",
                    objectMapper.writeValueAsString(emailDto)
            );

        } catch (JacksonException exception) {
            throw new RuntimeException(exception.getMessage());
        }

        return true;
    }

    public String login(String email, String password) throws UserNotFoundException, WrongPasswordException {
        Optional<User> userOptional = userRepository.findByEmail(email);

        if (userOptional.isEmpty()) {
            throw new UserNotFoundException("User with email: " + email + " not found.");
        }

        boolean matches = bCryptPasswordEncoder.matches(
                password,
                userOptional.get().getPassword()
        );

        if (matches) {
            List<String> roles = userOptional.get().getRoles().stream()
                    .map(Role::getRole)
                    .collect(Collectors.toList());

            String token =  createJwtToken(userOptional.get().getId(),
                    roles,
                    userOptional.get().getEmail());

            Session session = new Session();
            session.setToken(token);
            session.setUser(userOptional.get());

            Calendar calendar = Calendar.getInstance();
            Date currentDate = calendar.getTime();

            calendar.add(Calendar.DAY_OF_MONTH, 30);
            Date datePlus30Days = calendar.getTime();
            session.setExpiringAt(datePlus30Days);

            sessionRepository.save(session);

            return token;
        } else {
            throw new WrongPasswordException("Wrong password.");
        }
    }

    public boolean validate(String token) {

        try {

            Jws<Claims> claims = Jwts.parser()
                    .verifyWith(key)
                    .build()
                    .parseSignedClaims(token);

            Optional<Session> session = sessionRepository.findByToken(token);

            if (session.isEmpty()) {
                return false;
            }

            if (session.get().getExpiringAt().before(new Date())) {
                return false;
            }

            return true;

        } catch (Exception e) {
            return false;
        }
    }

    @Transactional
    public void logout(String token) {

        System.out.println("Token received = " + token);

        Optional<Session> sessionOptional = sessionRepository.findByToken(token);

        System.out.println("Found session = " + sessionOptional.isPresent());

        if (sessionOptional.isPresent()) {
            System.out.println("Deleting session id = " + sessionOptional.get().getId());
            sessionRepository.delete(sessionOptional.get());
        }
    }

    private String createJwtToken(Long userId, List<String> roles, String email) {
        Map<String, Object> dataInJwt = new HashMap<>();
        dataInJwt.put("user_id", userId);
        dataInJwt.put("roles", roles);
        dataInJwt.put("email", email);

        Calendar calendar = Calendar.getInstance();
        Date currentDate = calendar.getTime();

        calendar.add(Calendar.DAY_OF_MONTH, 30);
        Date datePlus30Days = calendar.getTime();

        String token = Jwts.builder()
                .claims(dataInJwt)
                .expiration(datePlus30Days)
                .issuedAt(new Date())
                .signWith(key)
                .compact();

        return token;
    }
}
