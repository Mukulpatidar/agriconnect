package com.agriconnect.exception;
import org.springframework.http.*;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDateTime;
import java.util.stream.Collectors;
@RestControllerAdvice
public class GlobalExceptionHandler {
 public record ApiError(LocalDateTime timestamp,int status,String error,String message){}
 @ExceptionHandler(ApiException.class)
 ResponseEntity<ApiError> handle(ApiException e){return body(e.getStatus(),e.getMessage());}
 @ExceptionHandler(MethodArgumentNotValidException.class)
 ResponseEntity<ApiError> handle(MethodArgumentNotValidException e){
  String msg=e.getBindingResult().getFieldErrors().stream()
   .map(f->f.getField()+": "+f.getDefaultMessage()).collect(Collectors.joining("; "));
  return body(HttpStatus.BAD_REQUEST,msg);}
 @ExceptionHandler(NoResourceFoundException.class)
 ResponseEntity<ApiError> handle(NoResourceFoundException e){return body(HttpStatus.NOT_FOUND,"Resource not found");}
 @ExceptionHandler(Exception.class)
 ResponseEntity<ApiError> handle(Exception e){return body(HttpStatus.INTERNAL_SERVER_ERROR,"Something went wrong");}
 private ResponseEntity<ApiError> body(HttpStatus s,String m){
  return ResponseEntity.status(s).body(new ApiError(LocalDateTime.now(),s.value(),s.getReasonPhrase(),m));}
}
