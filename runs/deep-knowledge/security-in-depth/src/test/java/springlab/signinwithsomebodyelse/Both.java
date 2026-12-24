package springlab.signinwithsomebodyelse;

import jakarta.servlet.Filter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.URI;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.Ordered;
import springlab.securityindepth.Browser;

/** The shop and its sign-in server, running, and a browser that talks to them. */
final class Both implements AutoCloseable {

    /** One request an application got: which, from whom, its parameters' names, and the answer. */
    record Got(String app, String from, String request, List<String> sent, int status) {}

    /** The application.yaml of the sign-in server. The ${…} values are given at startup. */
    static final String SERVER_YAML = """
            server:
              port: 9000
              # Both run on your machine, and cookies ignore the port: give this one its own name.
              servlet.session.cookie.name: SIGNIN
            spring.security:
              user:
                name: ana
                password: ${ANA_PASSWORD}
              oauth2.authorizationserver.client.shop:
                registration:
                  client-id: shop
                  client-secret: "{noop}${SHOP_SECRET}"
                  client-authentication-methods: client_secret_basic
                  authorization-grant-types: authorization_code
                  redirect-uris: http://127.0.0.1:8080/login/oauth2/code/sign-in
                  post-logout-redirect-uris: http://127.0.0.1:8080/
                  scopes: openid
            """;

    /** The application.yaml of the shop. */
    static final String SHOP_YAML = """
            spring.security.oauth2.client:
              registration.sign-in:
                client-id: shop
                client-secret: ${SHOP_SECRET}
                scope: openid
              provider.sign-in:
                issuer-uri: http://127.0.0.1:9000
            """;

    private final String password = UUID.randomUUID().toString(); // made now, written nowhere
    private final List<Got> got = new CopyOnWriteArrayList<>();
    private final Browser browser = new Browser();
    private final ConfigurableApplicationContext server;
    final ConfigurableApplicationContext shop;
    final String shopAddress;
    private final int serverPort;

    Both(Class<?>... shopClasses) throws IOException {
        this(UUID.randomUUID().toString(), shopClasses);
    }

    /** With no secret, as when SHOP_SECRET is not in the environment. */
    Both(String secret, Class<?>... shopClasses) throws IOException {
        this(secret, List.of(), shopClasses);
    }

    /** With more settings for the sign-in server, which beat its application.yaml. */
    Both(String secret, List<String> serverSettings, Class<?>... shopClasses) throws IOException {
        int shopPort = freePort();
        serverPort = freePort();
        shopAddress = "http://127.0.0.1:" + shopPort;
        var more = new ArrayList<>(serverSettings);
        more.add("--ANA_PASSWORD=" + password);
        server = start("sign-in server", SERVER_YAML, shopPort, secret, new Class<?>[] {SignInServer.class},
                more.toArray(String[]::new));
        var classes = new ArrayList<Class<?>>(List.of(App.class, AccountController.class));
        Collections.addAll(classes, shopClasses);
        try {
            shop = start("shop", SHOP_YAML, shopPort, secret, classes.toArray(Class<?>[]::new));
        } catch (RuntimeException refused) {
            server.close();
            throw refused;
        }
        got.clear(); // the shop asked the server for its addresses as it started
    }

    /** The yaml as written, with this run's two ports in place of 8080 and 9000. */
    private ConfigurableApplicationContext start(
            String name, String yaml, int shopPort, String secret, Class<?>[] classes, String... more)
            throws IOException {
        Path settings = Files.createTempFile("application", ".yaml"); // holds no secret
        settings.toFile().deleteOnExit();
        Files.writeString(settings, yaml.replace("8080", "" + shopPort).replace("9000", "" + serverPort));
        var args = new ArrayList<>(List.of(more));
        args.add("--spring.config.additional-location=file:" + settings);
        if (secret != null) args.add("--SHOP_SECRET=" + secret);
        args.add("--server.address=127.0.0.1");
        args.add("--server.port=" + (name.equals("shop") ? shopPort : serverPort));
        return new SpringApplicationBuilder(classes)
                .initializers(context -> context.getBeanFactory().registerSingleton("seen", seeing(name)))
                .run(args.toArray(String[]::new));
    }

    private FilterRegistrationBean<Filter> seeing(String app) {
        var seeing = new FilterRegistrationBean<Filter>((request, response, chain) -> {
            var asked = (HttpServletRequest) request;
            String from = String.valueOf(asked.getHeader("User-Agent")).equals("browser") ? "browser" : "shop";
            int at = got.size();
            var sent = Collections.list(asked.getParameterNames()).stream().sorted().toList();
            got.add(new Got(app, from, asked.getMethod() + " " + asked.getRequestURI(), sent, 0));
            chain.doFilter(request, response);
            var first = got.get(at);
            got.set(at, new Got(app, from, first.request(), sent, ((HttpServletResponse) response).getStatus()));
        });
        seeing.setOrder(Ordered.HIGHEST_PRECEDENCE);
        return seeing;
    }

    private static int freePort() throws IOException {
        try (var socket = new ServerSocket(0, 0, InetAddress.getByName("127.0.0.1"))) {
            return socket.getLocalPort();
        }
    }

    /** Ana opens a page and follows where she is sent, typing her password if she is asked. */
    String open(String address) throws Exception {
        var response = browser.get(address);
        while (true) {
            if (response.statusCode() == 302) {
                response = browser.get(to(response).toString());
            } else if (response.uri().getPort() == serverPort && response.uri().getPath().equals("/login")) {
                response = browser.submit(response, "&username=ana&password=" + Browser.encode(password));
            } else {
                assertOk(response);
                return response.body();
            }
        }
    }

    /**
     * Ana signs out of the shop: the page that asks "are you sure", then its button. Returns where
     * her browser was sent on the way.
     */
    List<URI> signOut() throws Exception {
        var response = browser.submit(browser.get(shopAddress + "/logout"), "");
        var sentTo = new ArrayList<URI>();
        while (response.statusCode() == 302) {
            var to = to(response);
            sentTo.add(to);
            // Back at the shop. Where it sends her from there is not part of signing out.
            if (to.getPort() != serverPort && !to.getPath().equals("/logout")) return sentTo;
            response = browser.get(to.toString());
        }
        throw new IllegalStateException("not sent on: " + response.statusCode());
    }

    private static URI to(HttpResponse<String> response) {
        return response.uri().resolve(response.headers().firstValue("Location").orElseThrow());
    }

    private static void assertOk(HttpResponse<String> response) {
        if (response.statusCode() != 200) {
            throw new AssertionError(response.statusCode() + " from " + response.uri().getPath());
        }
    }

    /** What both applications got since the last time this was asked. */
    List<Got> taken() {
        var taken = List.copyOf(got);
        got.clear();
        return taken;
    }

    @Override
    public void close() {
        browser.close();
        shop.close();
        server.close();
    }
}
