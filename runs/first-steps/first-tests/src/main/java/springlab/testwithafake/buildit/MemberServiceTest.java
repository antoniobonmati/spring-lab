package springlab.testwithafake.buildit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;

class MemberServiceTest {

    private final MemberRepository members = mock(MemberRepository.class);
    private final MemberService service = new MemberService(members);

    @Test
    void refusesAnEmailThatJoined() {
        when(members.existsByEmail("ana@example.org")).thenReturn(true);

        assertThat(service.join("ana@example.org")).isFalse();
        verify(members, never()).save(any(Member.class));
    }
}
