package springlab.letthedatabasesayno;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class BookingController {

    private final JdbcClient database;

    BookingController(JdbcClient database) {
        this.database = database;
    }

    @PostMapping("/bookings")
    @ResponseStatus(HttpStatus.CREATED)
    void book(@RequestParam String seat) {
        database.sql("insert into booking (seat) values (?)")
                .param(seat)
                .update();
    }

    @ExceptionHandler(DuplicateKeyException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    void taken() {}
}
