package springlab.arealdatabaseinatest.buildit;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.dao.DataIntegrityViolationException;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@DataJpaTest(properties = "spring.jpa.hibernate.ddl-auto=create")
@Testcontainers
class MemberRepositoryTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres =
            new PostgreSQLContainer("postgres:17.12-alpine");

    @Autowired
    MemberRepository members;

    @Test
    void anEmailCanJoinOnlyOnce() {
        members.saveAndFlush(new Member("ana@example.com"));

        assertThatThrownBy(() -> members.saveAndFlush(new Member("ana@example.com")))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
