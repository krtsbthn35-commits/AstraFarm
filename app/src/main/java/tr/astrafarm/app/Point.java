package tr.astrafarm.app;

final class Point {
    final float x, y;
    Point(float x, float y) { this.x = x; this.y = y; }
    boolean valid() { return Float.isFinite(x) && Float.isFinite(y) && x >= 0 && x <= 1 && y >= 0 && y <= 1; }
}
