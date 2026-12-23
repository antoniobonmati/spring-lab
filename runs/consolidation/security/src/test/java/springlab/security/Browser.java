package springlab.security;

import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.springframework.context.ConfigurableApplicationContext;

/**
 * What these tests need of a browser: it asks for pages, keeps the cookies it is given and sends
 * them back, and submits a form with the hidden CSRF token the page had. It follows no redirect.
 */
public final class Browser {

    private final Map<String, String> cookies = new LinkedHashMap<>();

    public HttpResponse<String> get(ConfigurableApplicationContext app, String path)
            throws Exception {
        return send(app, HttpRequest.newBuilder(Client.address(app, path)));
    }

    /** Opens the page that has the form, then submits it with these fields and its token. */
    public HttpResponse<String> submit(
            ConfigurableApplicationContext app, String path, Map<String, String> fields)
            throws Exception {
        Map<String, String> all = new LinkedHashMap<>(fields);
        all.put("_csrf", token(app, path));
        String body = all.entrySet().stream()
                .map(field -> field.getKey() + "="
                        + URLEncoder.encode(field.getValue(), StandardCharsets.UTF_8))
                .collect(Collectors.joining("&"));
        return send(app, HttpRequest.newBuilder(Client.address(app, path))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(body)));
    }

    /** Signs in at the sign-in page. */
    public HttpResponse<String> signIn(
            ConfigurableApplicationContext app, String name, String password) throws Exception {
        return submit(app, "/login", Map.of("username", name, "password", password));
    }

    /** A PUT as a script of the application's own page sends it, with the token in a header. */
    public HttpResponse<String> put(ConfigurableApplicationContext app, String path, String text)
            throws Exception {
        return send(app, HttpRequest.newBuilder(Client.address(app, path))
                .header("Content-Type", "text/plain")
                .header("X-CSRF-TOKEN", token(app, "/login"))
                .PUT(HttpRequest.BodyPublishers.ofString(text)));
    }

    /** The CSRF token in the form of a page. */
    private String token(ConfigurableApplicationContext app, String path) throws Exception {
        var token = Pattern.compile("name=\"_csrf\" type=\"hidden\" value=\"([^\"]+)\"")
                .matcher(get(app, path).body());
        if (!token.find()) {
            throw new AssertionError("No CSRF token in the form at " + path);
        }
        return token.group(1);
    }

    public String cookie(String name) {
        return cookies.get(name);
    }

    private HttpResponse<String> send(
            ConfigurableApplicationContext app, HttpRequest.Builder request) throws Exception {
        request.header("Accept", "text/html");
        if (!cookies.isEmpty()) {
            request.header("Cookie", cookies.entrySet().stream()
                    .map(cookie -> cookie.getKey() + "=" + cookie.getValue())
                    .collect(Collectors.joining("; ")));
        }
        try (var http = HttpClient.newHttpClient()) {
            var response = http.send(request.build(), HttpResponse.BodyHandlers.ofString());
            for (String header : response.headers().allValues("Set-Cookie")) {
                String[] pair = header.split(";", 2)[0].split("=", 2);
                cookies.put(pair[0], pair[1]);
            }
            return response;
        }
    }
}
