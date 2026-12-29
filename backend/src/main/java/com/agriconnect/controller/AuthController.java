package com.agriconnect.controller;
import com.agriconnect.dto.Dtos.*;
import com.agriconnect.service.*;
import jakarta.validation.Valid;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/auth")
public class AuthController {
 private final AuthService auth; private final CurrentUserService current;
 public AuthController(AuthService a,CurrentUserService c){auth=a;current=c;}
 @PostMapping("/register") ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest r){
  return ResponseEntity.status(HttpStatus.CREATED).body(auth.register(r));}
 @PostMapping("/login") AuthResponse login(@Valid @RequestBody LoginRequest r){return auth.login(r);}
 @GetMapping("/me") UserResponse me(){return UserResponse.from(current.require());}
 @PostMapping("/otp/request") OtpResponse requestOtp(@Valid @RequestBody OtpRequest r){return auth.requestOtp(r);}
 @PostMapping("/otp/verify") OtpResponse verifyOtp(@Valid @RequestBody OtpVerifyRequest r){return auth.verifyOtp(r);}
}
