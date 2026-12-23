package springlab.afreshobjecteverytime;

import java.util.ArrayList;
import java.util.List;

public class Draft {

    private final Journal journal;
    private final int number;
    private final List<String> lines = new ArrayList<>();

    public Draft(Journal journal) {
        this.journal = journal;
        this.number = journal.newDraft();
    }

    public void add(String line) {
        journal.note(number, "add(\"" + line + "\")");
        lines.add(line);
    }

    public int size() {
        journal.note(number, "size()");
        return lines.size();
    }
}
