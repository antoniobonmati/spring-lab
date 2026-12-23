package springlab.finditagain.buildit;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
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

    @GetMapping("/members/{id}")
    ResponseEntity<Member> one(@PathVariable long id) {
        return ResponseEntity.of(members.findById(id));
    }
}
