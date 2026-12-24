package tr.astrafarm.app;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

final class RouteStep {
    final List<Point> path;
    final long durationMs, delayMs;
    RouteStep(List<Point> path, long durationMs, long delayMs) {
        this.path = Collections.unmodifiableList(new ArrayList<>(path));
        this.durationMs = Math.max(50, Math.min(12000, durationMs));
        this.delayMs = Math.max(0, Math.min(60000, delayMs));
    }
    boolean valid() {
        if (path.isEmpty() || path.size() > 900) return false;
        for (Point p : path) if (!p.valid()) return false;
        return true;
    }
}
