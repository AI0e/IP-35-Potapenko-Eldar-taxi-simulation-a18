package taxi;

import java.util.function.Consumer;
import java.util.function.Predicate;

public record Route(
        String description,
        NetworkElement target,
        Predicate<NetState> blocker,
        Consumer<String> onTraverse) {

    public static final Predicate<NetState> UNBLOCKED = s -> false;

    public static Route unblocked(NetworkElement target) {
        return new Route(null, target, UNBLOCKED, null);
    }

    public boolean isBlocked(NetState state) {
        return blocker.test(state);
    }

    public boolean isOpen(NetState state) {
        return !isBlocked(state);
    }

    public void notifyTraversed() {
        if (onTraverse != null && description != null) {
            onTraverse.accept(description);
        }
    }
}