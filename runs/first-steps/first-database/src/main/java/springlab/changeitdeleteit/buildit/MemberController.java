package springlab.changeitdeleteit.buildit;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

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
    List<Member> all() {
        return members.findAll();
    }

    @PutMapping("/members/{id}")
    Member rename(@PathVariable long id, @RequestBody NewMember change) {
        Member member = members.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        member.setName(change.name());
        return members.save(member);
    }

    @DeleteMapping("/members/{id}")
    ResponseEntity<Void> delete(@PathVariable long id) {
        if (!members.existsById(id)) {
            return ResponseEntity.notFound().build();
        }
        members.deleteById(id);
        return ResponseEntity.noContent().build();
    }
}
