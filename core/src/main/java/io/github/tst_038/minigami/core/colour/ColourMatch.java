package io.github.tst_038.minigami.core.colour;

import java.util.List;

/**
 * Gives each of several wanted colours one of a fixed set of candidate colours, so that no two share
 * one while any is free. Colours are RGB {@code int}s ({@code 0xRRGGBB}).
 */
public final class ColourMatch {

    private ColourMatch() {
    }

    /**
     * First every wanted colour that is a candidate gets that candidate, in order; then the rest, in
     * order, each the nearest free candidate. Once all are taken, the nearest of all.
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
        for (int i = 0; i < wanted.size(); i++) {
            if (chosen[i] == null) {
                boolean anyFree = false;
                for (boolean t : taken) {
                    anyFree |= !t;
                }
                int best = -1;
                for (int c = 0; c < candidates.size(); c++) {
                    if ((!anyFree || !taken[c]) && (best < 0 || distance(wanted.get(i), candidates.get(c)) < distance(wanted.get(i), candidates.get(best)))) {
                        best = c;
                    }
                }
                chosen[i] = best;
                taken[best] = true;
            }
        }
        return List.of(chosen);
    }

    /** How far apart two colours look, by the "redmean" weighting of RGB; only for comparing. */
    static double distance(int a, int b) {
        int r1 = a >> 16 & 0xFF, g1 = a >> 8 & 0xFF, b1 = a & 0xFF;
        int r2 = b >> 16 & 0xFF, g2 = b >> 8 & 0xFF, b2 = b & 0xFF;
        double mean = (r1 + r2) / 2.0;
        int dr = r1 - r2, dg = g1 - g2, db = b1 - b2;
        return (2 + mean / 256) * dr * dr + 4 * dg * dg + (2 + (255 - mean) / 256) * db * db;
    }
}
