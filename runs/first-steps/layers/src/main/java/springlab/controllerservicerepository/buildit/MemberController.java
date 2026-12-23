package springlab.controllerservicerepository.buildit;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class MemberController {

    private final MemberService members;

    MemberController(MemberService members) {
        this.members = members;
    }

    @PostMapping("/members")
    Member add(@RequestBody NewMember newMember) {
        return members.add(newMember.name());
    }

    @GetMapping("/members")
    List<Member> all() {
        return members.all();
    }
}
