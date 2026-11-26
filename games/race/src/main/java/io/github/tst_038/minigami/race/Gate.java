package io.github.tst_038.minigami.race;

import io.github.tst_038.minigami.api.region.Region;
import java.util.OptionalDouble;

/**
 * The space of a checkpoint or the finish, which a racer passes by entering it. Entering is tested along the way a racer
 * moved in one tick rather than where they ended up, so a fast boat or elytra cannot skip a thin gate.
 *
 * <p>A region's corners are blocks that are part of it, so the gate reaches to the far side of its highest blocks.
 */
record Gate(double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {

    static Gate of(Region region) {
        return new Gate(region.minX(), region.minY(), region.minZ(), region.maxX() + 1, region.maxY() + 1, region.maxZ() + 1);
    }

    boolean contains(Point point) {
        return point.x() >= minX && point.x() < maxX && point.y() >= minY && point.y() < maxY && point.z() >= minZ && point.z() < maxZ;
    }

    /**
     * How far along the move from {@code from} to {@code to} it is entered, from 0 to 1; empty if the move doesn't enter it,
     * which includes a move that started inside.
     */
    OptionalDouble entry(Point from, Point to) {
        if (contains(from)) {
            return OptionalDouble.empty();
        }
        // The slab method: the part of the move inside the gate is where it is between the gate's sides on all three axes.
        double enter = 0;
        double leave = 1;
        double[][] axes = {{from.x(), to.x(), minX, maxX}, {from.y(), to.y(), minY, maxY}, {from.z(), to.z(), minZ, maxZ}};
        for (var axis : axes) {
            double start = axis[0];
            double delta = axis[1] - start;
            if (delta == 0) {
                if (start < axis[2] || start >= axis[3]) {
                    return OptionalDouble.empty();
                }
                continue;
            }
            double near = (axis[2] - start) / delta;
            double far = (axis[3] - start) / delta;
            enter = Math.max(enter, Math.min(near, far));
            leave = Math.min(leave, Math.max(near, far));
        }
        return enter <= leave ? OptionalDouble.of(enter) : OptionalDouble.empty();
    }
}
