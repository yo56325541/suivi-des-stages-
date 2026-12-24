package com.iit.gestionstages.exception;

import com.iit.gestionstages.dto.ErreurApi;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice(basePackages = "com.iit.gestionstages.api")
public class ApiExceptionHandler {

    @ExceptionHandler(IntrouvableException.class)
    public ResponseEntity<ErreurApi> introuvable(IntrouvableException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(new ErreurApi(ex.getMessage(), null));
    }

    @ExceptionHandler(RegleMetierException.class)
    public ResponseEntity<ErreurApi> regle(RegleMetierException ex) {
        return ResponseEntity.badRequest().body(new ErreurApi(ex.getMessage(), null));
    }

    @ExceptionHandler(AccesRefuseException.class)
    public ResponseEntity<ErreurApi> acces(AccesRefuseException ex) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(new ErreurApi(ex.getMessage(), null));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErreurApi> validation(MethodArgumentNotValidException ex) {
        Map<String, String> champs = new LinkedHashMap<>();
        ex.getBindingResult().getFieldErrors().forEach(err -> champs.put(err.getField(), err.getDefaultMessage()));
        return ResponseEntity.badRequest().body(new ErreurApi("Les données envoyées sont incomplètes ou invalides.", champs));
    }
}
