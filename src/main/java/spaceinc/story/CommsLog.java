package spaceinc.story;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/** The messages said on comms, newest first, keeping only the latest few. */
public final class CommsLog {
    private final int size;
    private final Deque<CommsMessage> messages = new ArrayDeque<>();

    public CommsLog(int size) {
        this.size = size;
    }

    public void add(CommsMessage message) {
        messages.addFirst(message);
        while (messages.size() > size) messages.removeLast();
    }

    /** The messages, newest first. */
    public List<CommsMessage> newestFirst() {
        return new ArrayList<>(messages);
    }

    /** Replaces the log with these messages, newest first. */
    public void restore(List<CommsMessage> newestFirst) {
        messages.clear();
        for (int i = newestFirst.size() - 1; i >= 0; i--) add(newestFirst.get(i));
    }

    public boolean isEmpty() {
        return messages.isEmpty();
    }
}
