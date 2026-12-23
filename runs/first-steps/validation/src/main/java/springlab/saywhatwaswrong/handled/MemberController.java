package springlab.saywhatwaswrong.handled;

import jakarta.validation.Valid;
import java.util.Map;
import java.util.TreeMap;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import springlab.saywhatwaswrong.Member;

@RestController
public class MemberController {

    @PostMapping("/members")
    String join(@Valid @RequestBody Member member) {
        return "Welcome, " + member.name() + "!";
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ProblemDetail explain(MethodArgumentNotValidException exception) {
        Map<String, String> errors = new TreeMap<>();
        for (FieldError error : exception.getFieldErrors()) {
            errors.put(error.getField(), error.getDefaultMessage());
        }
        var problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Some values are not allowed.");
        problem.setProperty("errors", errors);
        return problem;
    }
}
