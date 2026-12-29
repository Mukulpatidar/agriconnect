package com.agriconnect.service;
import com.agriconnect.dto.Dtos.*;
import com.agriconnect.entity.*;
import com.agriconnect.exception.ApiException;
import com.agriconnect.repository.UserRepository;
import com.agriconnect.security.JwtService;
import org.slf4j.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
@Service
public class AuthService {
 private static final Logger log=LoggerFactory.getLogger(AuthService.class);
 private final UserRepository users; private final PasswordEncoder encoder; private final JwtService jwt;
 private final OtpService otpService;
 public AuthService(UserRepository users,PasswordEncoder encoder,JwtService jwt,OtpService otpService){
  this.users=users;this.encoder=encoder;this.jwt=jwt;this.otpService=otpService;}
 public AuthResponse register(RegisterRequest r){
  if(r.role()==Role.ADMIN) throw ApiException.badRequest("Admin accounts cannot self-register");
  if(users.existsByEmailIgnoreCase(r.email())) throw ApiException.badRequest("Email already registered");
  User u=new User(); u.setName(r.name()); u.setEmail(r.email().toLowerCase());
  u.setPasswordHash(encoder.encode(r.password())); u.setMobile(r.mobile()); u.setRole(r.role());
  u.setDistrict(r.district()); u.setVillage(r.village());
  u.setPreferredLanguage(r.preferredLanguage()==null?"Hindi":r.preferredLanguage());
  u.setBusinessName(r.businessName()); u.setBusinessLocation(r.businessLocation());
  u.setCropsPurchased(r.cropsPurchased()); u.setServiceAreas(r.serviceAreas());
  if(otpService.consumeVerifiedOtpIfPresent(r.mobile())) u.setPhoneVerified(true);
  users.save(u); log.info("Registered user {} role {}",u.getEmail(),u.getRole());
  return new AuthResponse(jwt.generateToken(u.getEmail(),u.getRole().name()),u.getEmail(),u.getName(),u.getRole());}
 public AuthResponse login(LoginRequest r){
  User u=users.findByEmailIgnoreCase(r.email())
   .orElseThrow(()->ApiException.badRequest("Invalid email or password"));
  if(!encoder.matches(r.password(),u.getPasswordHash())) throw ApiException.badRequest("Invalid email or password");
  return new AuthResponse(jwt.generateToken(u.getEmail(),u.getRole().name()),u.getEmail(),u.getName(),u.getRole());}
 public OtpResponse requestOtp(OtpRequest r){
  return otpService.requestOtp(r.mobile());}
 public OtpResponse verifyOtp(OtpVerifyRequest r){
  return otpService.verifyOtp(r.mobile(),r.otp());}
}
