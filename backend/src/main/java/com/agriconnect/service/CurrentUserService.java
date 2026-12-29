package com.agriconnect.service;
import com.agriconnect.entity.User;
import com.agriconnect.exception.ApiException;
import com.agriconnect.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
@Service
public class CurrentUserService {
 private final UserRepository users;
 public CurrentUserService(UserRepository users){this.users=users;}
 public User require(){
  var auth=SecurityContextHolder.getContext().getAuthentication();
  if(auth==null || auth.getPrincipal()==null || "anonymousUser".equals(auth.getPrincipal()))
   throw new ApiException(HttpStatus.UNAUTHORIZED,"Login required");
  return users.findByEmailIgnoreCase(auth.getPrincipal().toString())
   .orElseThrow(()->new ApiException(HttpStatus.UNAUTHORIZED,"Login required"));}
}
