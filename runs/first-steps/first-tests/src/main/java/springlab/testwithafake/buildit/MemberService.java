package springlab.testwithafake.buildit;

import org.springframework.stereotype.Service;

@Service
public class MemberService {

    private final MemberRepository members;

    public MemberService(MemberRepository members) {
        this.members = members;
    }

    public boolean join(String email) {
        if (members.existsByEmail(email)) {
            return false;
        }
        members.save(new Member(email));
        return true;
    }
}
