package io.github.rovshandev.azaddress.normalize;

import java.util.Objects;

/**
 * Levenshtein (edit) distance: the minimum number of single-letter insertions, deletions or
 * substitutions needed to turn one word into another. "agcebedi" -> "agcabedi" is 1.
 *
 * <p>Dynamic programming, O(n*m) time and O(m) memory: only two rows of the table are kept.
 */
public final class Levenshtein {

    private Levenshtein() {
        // utility class: no instances
    }

    public static int distance(String a, String b) {
        Objects.requireNonNull(a, "a must not be null");
        Objects.requireNonNull(b, "b must not be null");

        int[] previous = new int[b.length() + 1];
        int[] current = new int[b.length() + 1];

        // Row 0: turning "" into the first j letters of b needs j insertions.
        for (int j = 0; j <= b.length(); j++) {
            previous[j] = j;
        }

        for (int i = 1; i <= a.length(); i++) {
            current[0] = i; // turning the first i letters of a into "" needs i deletions
            for (int j = 1; j <= b.length(); j++) {
                int substitution = previous[j - 1] + (a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1);
                int insertion = current[j - 1] + 1;
                int deletion = previous[j] + 1;
                current[j] = Math.min(substitution, Math.min(insertion, deletion));
            }
            int[] swap = previous; // the current row becomes the previous one; reuse the old array
            previous = current;
            current = swap;
        }
        return previous[b.length()];
    }
}
