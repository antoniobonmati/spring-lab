package springlab.whatdoestheapishow.buildit;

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
    MemberView add(@RequestBody NewMember newMember) {
        return view(members.save(new Member(newMember.name(), newMember.email())));
    }

    @GetMapping("/members/{id}")
    ResponseEntity<MemberView> one(@PathVariable long id) {
        return ResponseEntity.of(members.findById(id).map(this::view));
    }

    private MemberView view(Member member) {
        return new MemberView(member.getId(), member.getName());
    }
}
