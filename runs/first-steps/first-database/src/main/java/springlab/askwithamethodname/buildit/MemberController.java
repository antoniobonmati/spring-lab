package springlab.askwithamethodname.buildit;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class MemberController {

    private final MemberRepository members;

    MemberController(MemberRepository members) {
        this.members = members;
    }

    @PostMapping("/members")
    Member add(@RequestBody NewMember newMember) {
        return members.save(new Member(newMember.name()));
    }

    @GetMapping("/members")
    List<Member> startingWith(@RequestParam String start) {
        return members.findByNameStartingWith(start);
    }
}
