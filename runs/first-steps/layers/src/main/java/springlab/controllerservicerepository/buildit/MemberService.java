package springlab.controllerservicerepository.buildit;

import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class MemberService {

    private final MemberRepository members;

    MemberService(MemberRepository members) {
        this.members = members;
    }

    public Member add(String name) {
        return members.save(new Member(name.strip()));
    }

    public List<Member> all() {
        return members.findAll();
    }
}
