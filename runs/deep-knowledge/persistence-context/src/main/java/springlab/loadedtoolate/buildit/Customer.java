package springlab.loadedtoolate.buildit;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import java.util.Objects;

@Entity
public class Customer {

    @Id
    private Long id;

    private String email;

    protected Customer() {}

    public Customer(Long id, String email) {
        this.id = id;
        this.email = email;
    }

    public Long getId() {
        return id;
    }

    public String getEmail() {
        return email;
    }

    // instanceof accepts Hibernate's stand-in, and the getter reads the real object behind it.
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        return o instanceof Customer other && Objects.equals(email, other.getEmail());
    }

    @Override
    public int hashCode() {
        return Objects.hash(email);
    }
}
