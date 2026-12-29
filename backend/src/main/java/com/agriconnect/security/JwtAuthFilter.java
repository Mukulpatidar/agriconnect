package com.agriconnect.security;
import com.agriconnect.repository.UserRepository;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;
import java.util.List;
@Component
public class JwtAuthFilter extends OncePerRequestFilter {
 private final JwtService jwt; private final UserRepository users;
 public JwtAuthFilter(JwtService jwt,UserRepository users){this.jwt=jwt;this.users=users;}
 @Override protected void doFilterInternal(HttpServletRequest req,HttpServletResponse res,FilterChain chain)
   throws ServletException,IOException {
  String header=req.getHeader("Authorization");
  if(header!=null && header.startsWith("Bearer ")){
   try{
    String email=jwt.extractEmail(header.substring(7));
    users.findByEmailIgnoreCase(email).ifPresent(u->{
     var auth=new UsernamePasswordAuthenticationToken(u.getEmail(),null,
       List.of(new SimpleGrantedAuthority("ROLE_"+u.getRole().name())));
     SecurityContextHolder.getContext().setAuthentication(auth);});
   }catch(Exception ignored){ /* invalid token -> request stays unauthenticated, security returns 401/403 */ }
  }
  chain.doFilter(req,res);
 }
}
