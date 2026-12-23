package springlab.arealdatabaseinatest.buildit;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;

@Entity
public class Member {

    @Id
    @GeneratedValue
    private Long id;

    @Column(unique = true)
    private String email;

    protected Member() {}

    public Member(String email) {
        this.email = email;
    }
}
