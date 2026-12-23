package springlab.rulesthatfitthefield.optional;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class MemberController {

    @PostMapping("/members")
    String join(@Valid @RequestBody Member member) {
        return "Welcome, " + member.name() + "!";
    }
}
