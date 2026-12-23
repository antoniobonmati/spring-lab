package springlab.onlytheownermayedit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;
import springlab.security.Client;

/** Proves what the lesson's "In depth" says, on a service: no web request is involved. */
class InDepthTest {

    static class Editor {

        private final Notes notes;

        Editor(Notes notes) {
            this.notes = notes;
        }

        @PreAuthorize("hasRole('ADMIN') or @notes.isOwner(#id, authentication.name)")
        public void edit(long id, String text) {
            notes.edit(id, text);
        }

        public void editFromHere(long id, String text) {
            edit(id, text);
        }
    }

    @AfterEach
    void signOut() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void theAnnotationAlsoGuardsAServiceWhoeverCallsIt() {
        try (var app = start()) {
            signIn("ben", "ROLE_USER");

            assertThatThrownBy(() -> app.getBean(Editor.class).edit(1, "Ben was here"))
                    .isInstanceOf(AccessDeniedException.class);
        }
    }

    @Test
    void aCallFromTheSameClassSkipsTheCheck() {
        try (var app = start()) {
            signIn("ben", "ROLE_USER");

            app.getBean(Editor.class).editFromHere(1, "Ben was here");

            assertThat(app.getBean(Notes.class).text(1)).isEqualTo("Ben was here");
        }
    }

    @Test
    void theExpressionCanAlsoLetAnAdministratorIn() {
        try (var app = start()) {
            signIn("root", "ROLE_ADMIN");

            app.getBean(Editor.class).edit(1, "Fixed a typo");

            assertThat(app.getBean(Notes.class).text(1)).isEqualTo("Fixed a typo");
        }
    }

    private static org.springframework.context.ConfigurableApplicationContext start() {
        return Client.start(ShopApp.class, MethodSecurity.class, Editor.class);
    }

    private static void signIn(String name, String role) {
        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(
                        name, null, AuthorityUtils.createAuthorityList(role)));
    }
}
