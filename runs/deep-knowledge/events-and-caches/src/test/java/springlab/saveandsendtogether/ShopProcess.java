package springlab.saveandsendtogether;

import java.util.Arrays;
import org.springframework.boot.builder.SpringApplicationBuilder;

/**
 * The shop in a JVM of its own. The first argument names the classes it is made of; with
 * DieAfterCommit among them, it is ended by its first commit.
 */
final class ShopProcess {

    public static void main(String[] args) throws ClassNotFoundException {
        String[] names = args[0].split(",");
        var app = new SpringApplicationBuilder(Class.forName(names[0]));
        for (int i = 1; i < names.length; i++) {
            if (names[i].equals(DieAfterCommit.class.getName())) {
                DieAfterCommit.install(app);
            } else {
                app.sources(Class.forName(names[i]));
            }
        }
        app.run(Arrays.copyOfRange(args, 1, args.length));
    }
}
