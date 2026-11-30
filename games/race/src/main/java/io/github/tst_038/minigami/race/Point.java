package io.github.tst_038.minigami.race;

/** A place in a world, in blocks; where a racer is on one tick. */
record Point(double x, double y, double z) {

    double distanceTo(Point other) {
        return Math.sqrt(Math.pow(other.x - x, 2) + Math.pow(other.y - y, 2) + Math.pow(other.z - z, 2));
    }
}
