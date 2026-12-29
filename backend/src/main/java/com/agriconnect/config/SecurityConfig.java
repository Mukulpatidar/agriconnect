package com.agriconnect.config;
import com.agriconnect.security.JwtAuthFilter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.*;
import java.util.Arrays;
@Configuration
public class SecurityConfig {
 private final JwtAuthFilter jwtFilter;
 @Value("${app.cors.allowed-origins}") private String allowedOrigins;
 public SecurityConfig(JwtAuthFilter jwtFilter){this.jwtFilter=jwtFilter;}
 @Bean PasswordEncoder passwordEncoder(){return new BCryptPasswordEncoder();}
 @Bean CorsConfigurationSource corsConfigurationSource(){
  CorsConfiguration c=new CorsConfiguration();
  c.setAllowedOrigins(Arrays.stream(allowedOrigins.split(",")).map(String::trim).toList());
  c.setAllowedMethods(Arrays.asList("GET","POST","PUT","PATCH","DELETE","OPTIONS"));
  c.setAllowedHeaders(Arrays.asList("Authorization","Content-Type"));
  UrlBasedCorsConfigurationSource s=new UrlBasedCorsConfigurationSource();
  s.registerCorsConfiguration("/**",c); return s;}
 @Bean SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
  http.csrf(csrf->csrf.disable())
   .cors(cors->cors.configurationSource(corsConfigurationSource()))
   .sessionManagement(s->s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
   .authorizeHttpRequests(a->a
     .requestMatchers("/api/auth/**","/actuator/health","/actuator/info").permitAll()
     .requestMatchers("/api/users/me/**").authenticated()
     .requestMatchers("/api/listings/mine","/api/requirements/mine").authenticated()
     .requestMatchers(HttpMethod.GET,"/uploads/**","/api/listings/**","/api/requirements/**","/api/mandi-prices/**","/api/matches/**","/api/crops","/api/transport/vehicles").permitAll()
     .requestMatchers("/api/admin/**").hasRole("ADMIN")
     .anyRequest().authenticated())
   .addFilterBefore(jwtFilter,UsernamePasswordAuthenticationFilter.class);
  return http.build();}
}
