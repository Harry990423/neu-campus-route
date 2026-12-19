import java.util.ArrayList;
import java.util.List;

public class MinHeap {
    record Entry(String location, int meters) {}

    private final List<Entry> entries = new ArrayList<>();

    void add(String location, int meters) {
        entries.add(new Entry(location, meters));
        int child = entries.size() - 1;

        while (child > 0) {
            int parent = (child - 1) / 2;

            if (entries.get(parent).meters() <= entries.get(child).meters()) {
                break;
            }

            Entry parentEntry = entries.get(parent);
            entries.set(parent, entries.get(child));
            entries.set(child, parentEntry);

            child = parent;
        }
    }

    Entry peek() {
        return entries.isEmpty() ? null : entries.get(0);
    }

    Entry poll() {
    if (entries.isEmpty()) {
        return null;
    }

    Entry minimum = entries.get(0);
    Entry last = entries.remove(entries.size() - 1);

    if (entries.isEmpty()) {
        return minimum;
    }

    entries.set(0, last);
    int parent = 0;

    while (true) {
        int left = 2 * parent + 1;
        int right = left + 1;

        if (left >= entries.size()) {
            break;
        }

        int smallerChild = left;
        if (right < entries.size()
                && entries.get(right).meters() < entries.get(left).meters()) {
            smallerChild = right;
        }

        if (entries.get(parent).meters() <= entries.get(smallerChild).meters()) {
            break;
        }

        Entry parentEntry = entries.get(parent);
        entries.set(parent, entries.get(smallerChild));
        entries.set(smallerChild, parentEntry);
        parent = smallerChild;
    }

    return minimum;
}
}