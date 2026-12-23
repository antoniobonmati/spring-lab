package springlab.loadedtoolate.shop;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import java.util.Objects;

@Entity
public class Customer {

    @Id
    private Long id;

    private String email;

    public Long getId() {
        return id;
    }

    public String getEmail() {
        return email;
    }

    // As many IDEs write it.
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        return Objects.equals(email, ((Customer) o).email);
    }

    @Override
    public int hashCode() {
        return Objects.hash(email);
    }
}
