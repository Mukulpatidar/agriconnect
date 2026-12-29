package com.agriconnect.service;
import com.agriconnect.dto.Dtos.*;
import com.agriconnect.entity.*;
import com.agriconnect.exception.ApiException;
import com.agriconnect.repository.UserRepository;
import com.agriconnect.security.JwtService;
import org.slf4j.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
@Service
public class AuthService {
 private static final Logger log=LoggerFactory.getLogger(AuthService.class);
 private final UserRepository users; private final PasswordEncoder encoder; private final JwtService jwt;
 private final boolean otpDevMode;
 // OTP STUB: in-memory only. Replace with an SMS provider (MSG91/Twilio etc.) before any public launch.
 private final Map<String,String> otpStore=new ConcurrentHashMap<>();
 public AuthService(UserRepository users,PasswordEncoder encoder,JwtService jwt,
   @Value("${app.otp.dev-mode:true}") boolean otpDevMode){
  this.users=users;this.encoder=encoder;this.jwt=jwt;this.otpDevMode=otpDevMode;}
 public AuthResponse register(RegisterRequest r){
  if(r.role()==Role.ADMIN) throw ApiException.badRequest("Admin accounts cannot self-register");
  if(users.existsByEmailIgnoreCase(r.email())) throw ApiException.badRequest("Email already registered");
  User u=new User(); u.setName(r.name()); u.setEmail(r.email().toLowerCase());
  u.setPasswordHash(encoder.encode(r.password())); u.setMobile(r.mobile()); u.setRole(r.role());
  u.setDistrict(r.district()); u.setVillage(r.village());
  u.setPreferredLanguage(r.preferredLanguage()==null?"Hindi":r.preferredLanguage());
  u.setBusinessName(r.businessName()); u.setBusinessLocation(r.businessLocation());
  u.setCropsPurchased(r.cropsPurchased()); u.setServiceAreas(r.serviceAreas());
  users.save(u); log.info("Registered user {} role {}",u.getEmail(),u.getRole());
  return new AuthResponse(jwt.generateToken(u.getEmail(),u.getRole().name()),u.getEmail(),u.getName(),u.getRole());}
 public AuthResponse login(LoginRequest r){
  User u=users.findByEmailIgnoreCase(r.email())
   .orElseThrow(()->ApiException.badRequest("Invalid email or password"));
  if(!encoder.matches(r.password(),u.getPasswordHash())) throw ApiException.badRequest("Invalid email or password");
  return new AuthResponse(jwt.generateToken(u.getEmail(),u.getRole().name()),u.getEmail(),u.getName(),u.getRole());}
 public OtpResponse requestOtp(OtpRequest r){
  String otp=String.valueOf(100000+(int)(Math.random()*900000));
  otpStore.put(r.mobile(),otp);
  // TODO(publish): send via SMS provider; never log/return OTP in production.
  log.info("OTP stub generated for mobile ending {}",r.mobile().substring(6));
  return new OtpResponse("OTP generated (stub - no SMS sent yet)",
    otpDevMode?("DEV ONLY otp="+otp):"OTP sent via SMS provider");}
 public OtpResponse verifyOtp(OtpVerifyRequest r){
  String expected=otpStore.remove(r.mobile());
  if(expected==null||!expected.equals(r.otp())) throw ApiException.badRequest("Invalid or expired OTP");
  users.findAll().stream().filter(u->u.getMobile().equals(r.mobile())).findFirst()
   .ifPresent(u->{u.setPhoneVerified(true);users.save(u);});
  return new OtpResponse("Mobile verified",null);}
}
