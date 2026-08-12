package com.piyushmangave.userservice.controllers;

import com.piyushmangave.userservice.dtos.*;
import com.piyushmangave.userservice.services.AuthService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/auth")
public class AuthController {
    private AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/sign_up")
    public ResponseEntity<SignUpResponseDto> signUp(@RequestBody SignUpRequestDto request) {
        System.out.println("SIGNUP HIT");
        SignUpResponseDto response = new SignUpResponseDto();
        try {
            if (authService.signUp(request.getEmail(), request.getPassword())) {
                response.setRequestStatus(RequestStatus.SUCCESS);
            } else {
                response.setRequestStatus(RequestStatus.FAILURE);
            }

            return new ResponseEntity<>(response, HttpStatus.OK);
        } catch (Exception e) {
            response.setRequestStatus(RequestStatus.FAILURE);
            return new ResponseEntity<>(response, HttpStatus.CONFLICT);
        }

    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponseDto> login(@RequestBody LoginRequestDto request) {
        MultiValueMap<String, String> headers = null;
        try {
            String token = authService.login(request.getEmail(), request.getPassword());

            LoginResponseDto loginDto = new LoginResponseDto();
            loginDto.setRequestStatus(RequestStatus.SUCCESS);

            return ResponseEntity
                    .ok()
                    .header("AUTH_TOKEN", token)
                    .body(loginDto);

        } catch (Exception e) {

            LoginResponseDto loginDto = new LoginResponseDto();
            loginDto.setRequestStatus(RequestStatus.FAILURE);

            return ResponseEntity
                    .badRequest()
                    .body(loginDto);
        }
    }

    @GetMapping("/validate")
    public boolean validate(@RequestParam("token") String token) {
        System.out.println("Here I am");
        return authService.validate(token);
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(
            @RequestHeader("Authorization") String authorizationHeader) {

        String token = authorizationHeader;

        authService.logout(token);

        return ResponseEntity.ok().build();
    }

}
