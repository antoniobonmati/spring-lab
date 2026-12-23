package springlab.securityindepth;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * The part of a browser the security lessons need: it sends each application the cookies that
 * application gave it, whoever asked for the request, and it can fill in a form of Spring's pages.
 * It follows no redirect by itself.
 */
public final class Browser implements AutoCloseable {

    private static final Pattern CSRF = Pattern.compile("name=\"_csrf\"[^>]*value=\"([^\"]*)\"");

    private final HttpClient http = HttpClient.newHttpClient();
    /** A jar for each port: the applications of a test all run on 127.0.0.1. */
    private final Map<Integer, Map<String, String>> cookies = new HashMap<>();

    public HttpResponse<String> get(String address) throws IOException, InterruptedException {
        return send(HttpRequest.newBuilder(URI.create(address)));
    }

    public HttpResponse<String> send(HttpRequest.Builder request) throws IOException, InterruptedException {
        URI uri = request.build().uri();
        var jar = cookies.computeIfAbsent(uri.getPort(), port -> new HashMap<>());
        request.header("Accept", "text/html,*/*;q=0.8").setHeader("User-Agent", "browser");
        if (!jar.isEmpty()) {
            request.header("Cookie", jar.entrySet().stream()
                    .map(cookie -> cookie.getKey() + "=" + cookie.getValue())
                    .collect(Collectors.joining("; ")));
        }
        var response = http.send(request.build(), HttpResponse.BodyHandlers.ofString());
        for (String cookie : response.headers().allValues("Set-Cookie")) {
            String[] pair = cookie.split(";")[0].split("=", 2);
            if (pair[1].isEmpty()) jar.remove(pair[0]);
            else jar.put(pair[0], pair[1]);
        }
        return response;
    }

    /** Posts a form, as a page on any site can make a browser do. */
    public HttpResponse<String> post(String address, String form) throws IOException, InterruptedException {
        return send(HttpRequest.newBuilder(URI.create(address))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(form)));
    }

    /** Sends the form of one of Spring's own pages back, with its CSRF token if it has one. */
    public HttpResponse<String> submit(HttpResponse<String> page, String fields)
            throws IOException, InterruptedException {
        var token = CSRF.matcher(page.body());
        String csrf = token.find() ? "_csrf=" + encode(token.group(1)) : "_csrf=";
        return post(page.uri().resolve(page.uri().getPath()).toString(), csrf + fields);
    }

    public static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    @Override
    public void close() {
        http.close();
    }
}
