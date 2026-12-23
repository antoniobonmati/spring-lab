package springlab.letthedatabasesayno;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Turns the database's "no" into an answer. */
@RestControllerAdvice
public class TakenEmail {

    @ExceptionHandler(
            DuplicateKeyException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    void taken() {}
}
