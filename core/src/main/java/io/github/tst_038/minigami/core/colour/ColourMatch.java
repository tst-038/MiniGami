package io.github.tst_038.minigami.core.colour;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

/**
 * Gives each of several wanted colours one of a fixed set of candidate colours, so that no two share
 * one while any is free, and so that together they look as much like what was wanted as they can.
 * Colours are RGB {@code int}s ({@code 0xRRGGBB}).
 */
public final class ColourMatch {

    /** Distances are compared as whole numbers of this many steps per unit, so equal totals are exactly equal. */
    private static final double STEPS = 1e9;

    /** How much a difference in lightness counts against one in hue or chroma; see {@link #distance}. */
    private static final double LIGHTNESS = 0.5;

    private ColourMatch() {
    }

    /**
     * Every wanted colour that is a candidate gets that candidate (the first such wanted colour, if
     * several are). The rest share the free candidates so that their summed {@link #distance} is the
     * least it can be. Among shares that are equally good, the first of them in order gets the nearer
     * candidate, then the second, and so on; of two candidates equally near, the one listed first.
     * Wanted colours past the free candidates, in order, get the nearest of all.
     *
     * <p>So one wanted colour alone gets its nearest candidate: a colour matched later against the
     * candidates still free moves none matched before.
     *
     * @param candidates at least one
     * @return per wanted colour, the index of its candidate
     */
    public static List<Integer> assign(List<Integer> wanted, List<Integer> candidates) {
        if (candidates.isEmpty()) {
            throw new IllegalArgumentException("no candidates");
        }
        var chosen = new Integer[wanted.size()];
        var taken = new boolean[candidates.size()];
        for (int i = 0; i < wanted.size(); i++) {
            int exact = candidates.indexOf(wanted.get(i));
            if (exact >= 0 && !taken[exact]) {
                chosen[i] = exact;
                taken[exact] = true;
            }
        }
        var columns = new ArrayList<Integer>();
        for (int c = 0; c < candidates.size(); c++) {
            if (!taken[c]) {
                columns.add(c);
            }
        }
        var rows = new ArrayList<Integer>();
        for (int i = 0; i < wanted.size(); i++) {
            if (chosen[i] == null && rows.size() < columns.size()) {
                rows.add(i);
            } else if (chosen[i] == null) {
                chosen[i] = nearest(wanted.get(i), candidates);
            }
        }
        var cost = new long[rows.size()][columns.size()];
        for (int r = 0; r < rows.size(); r++) {
            for (int c = 0; c < columns.size(); c++) {
                cost[r][c] = steps(wanted.get(rows.get(r)), candidates.get(columns.get(c)));
            }
        }
        // Fix the rows one by one, each to its nearest column with which the rows after it can still reach the least total.
        var free = new boolean[columns.size()];
        Arrays.fill(free, true);
        long left = least(cost, 0, free);
        for (int r = 0; r < rows.size(); r++) {
            var row = cost[r];
            var order = new ArrayList<Integer>();
            for (int c = 0; c < columns.size(); c++) {
                if (free[c]) {
                    order.add(c);
                }
            }
            order.sort(Comparator.<Integer>comparingLong(c -> row[c]).thenComparingInt(c -> c));
            for (int c : order) {
                free[c] = false;
                long rest = least(cost, r + 1, free);
                if (row[c] + rest == left) {
                    chosen[rows.get(r)] = columns.get(c);
                    left = rest;
                    break;
                }
                free[c] = true;
            }
        }
        return List.of(chosen);
    }

    /**
     * How far apart two colours look, for comparing only. It is the distance in OKLab, a colour space in
     * which equal distances look about equally different, with two changes so a team still knows its
     * colour in the one it is matched to (checked on the 16 dye colours against the 16 legacy text
     * colours, in matches of 2 to 16 dyes):
     * <ul>
     *   <li>Lightness is OKLab's L with Björn Ottosson's "toe" (L<sub>r</sub>, from Okhsl). Plain L puts
     *   very dark colours too far from black: the black dye would be nearer dark gray than black.</li>
     *   <li>A difference in lightness counts half, as in the CMC 2:1 formula for telling whether two
     *   colours pass as one. A team is told by its hue, and the legacy colours come as a light and a
     *   dark one per hue; at full weight the lightness pulls coloured dyes onto a gray of about their
     *   lightness (green and pink in smaller matches, gray onto dark blue when all 16 play).</li>
     * </ul>
     * Brown, a dark orange of little chroma, is still nearest dark gray.
     */
    public static double distance(int a, int b) {
        double[] one = lab(a), other = lab(b);
        double dl = LIGHTNESS * (one[0] - other[0]), da = one[1] - other[1], db = one[2] - other[2];
        return StrictMath.sqrt(dl * dl + da * da + db * db);
    }

    private static int nearest(int wanted, List<Integer> candidates) {
        int nearest = 0;
        for (int c = 1; c < candidates.size(); c++) {
            if (steps(wanted, candidates.get(c)) < steps(wanted, candidates.get(nearest))) {
                nearest = c;
            }
        }
        return nearest;
    }

    private static long steps(int a, int b) {
        return Math.round(distance(a, b) * STEPS);
    }

    /**
     * OKLab of an sRGB colour, with the lightness given its toe; the constants are Björn Ottosson's.
     * StrictMath, so a match comes out the same on every JVM.
     */
    private static double[] lab(int rgb) {
        double r = linear(rgb >> 16 & 0xFF), g = linear(rgb >> 8 & 0xFF), b = linear(rgb & 0xFF);
        double l = StrictMath.cbrt(0.4122214708 * r + 0.5363325363 * g + 0.0514459929 * b);
        double m = StrictMath.cbrt(0.2119034982 * r + 0.6806995451 * g + 0.1073969566 * b);
        double s = StrictMath.cbrt(0.0883024619 * r + 0.2817188376 * g + 0.6299787005 * b);
        return new double[] {
            toe(0.2104542553 * l + 0.7936177850 * m - 0.0040720468 * s),
            1.9779984951 * l - 2.4285922050 * m + 0.4505937099 * s,
            0.0259040371 * l + 0.7827717662 * m - 0.8086757660 * s,
        };
    }

    private static double linear(int channel) {
        double c = channel / 255.0;
        return c <= 0.04045 ? c / 12.92 : StrictMath.pow((c + 0.055) / 1.055, 2.4);
    }

    private static double toe(double lightness) {
        double k1 = 0.206, k2 = 0.03, k3 = (1 + k1) / (1 + k2);
        double x = k3 * lightness - k1;
        return 0.5 * (x + StrictMath.sqrt(x * x + 4 * k2 * k3 * lightness));
    }

    /**
     * The least total cost of giving each row from {@code first} on a different free column, by the
     * Hungarian algorithm (with potentials, O(rows² · columns)). Needs at least as many free columns as rows.
     */
    private static long least(long[][] cost, int first, boolean[] free) {
        int n = cost.length - first;
        if (n == 0) {
            return 0;
        }
        var cols = new int[free.length];
        int m = 0;
        for (int c = 0; c < free.length; c++) {
            if (free[c]) {
                cols[m++] = c;
            }
        }
        long inf = Long.MAX_VALUE / 4;
        var u = new long[n + 1];
        var v = new long[m + 1];
        var match = new int[m + 1];
        var way = new int[m + 1];
        for (int i = 1; i <= n; i++) {
            match[0] = i;
            int j0 = 0;
            var min = new long[m + 1];
            Arrays.fill(min, inf);
            var used = new boolean[m + 1];
            do {
                used[j0] = true;
                int i0 = match[j0];
                int j1 = 0;
                long delta = inf;
                for (int j = 1; j <= m; j++) {
                    if (!used[j]) {
                        long current = cost[first + i0 - 1][cols[j - 1]] - u[i0] - v[j];
                        if (current < min[j]) {
                            min[j] = current;
                            way[j] = j0;
                        }
                        if (min[j] < delta) {
                            delta = min[j];
                            j1 = j;
                        }
                    }
                }
                for (int j = 0; j <= m; j++) {
                    if (used[j]) {
                        u[match[j]] += delta;
                        v[j] -= delta;
                    } else {
                        min[j] -= delta;
                    }
                }
                j0 = j1;
            } while (match[j0] != 0);
            do {
                int j1 = way[j0];
                match[j0] = match[j1];
                j0 = j1;
            } while (j0 != 0);
        }
        long total = 0;
        for (int j = 1; j <= m; j++) {
            if (match[j] != 0) {
                total += cost[first + match[j] - 1][cols[j - 1]];
            }
        }
        return total;
    }
}
