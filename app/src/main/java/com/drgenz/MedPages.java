package com.drgenz;

import java.util.ArrayList;
import java.util.List;

/**
 * Pages of "more medicines" for a medicine-name question: after the best match has been shown, the other matches are listed
 * five at a time. Pure Java (no Android classes) so it can be unit-tested.
 */
public final class MedPages {
    private MedPages() { }

    /**
     * @param entries      one {name, detail to show, detail to read aloud} per match, best match first
     * @param start        index of the first entry to put on the first page (1 = skip the best match, which is already shown)
     * @param footerScreen added under every page; footerSpoken is added after the last page only
     * @return pages of {screen text, text to read aloud}; empty when nothing is left after {@code start}
     */
    public static List<String[]> pages(List<String[]> entries, int start, int pageSize, int maxPages, String footerScreen, String footerSpoken) {
        List<String[]> out = new ArrayList<>();
        int left = Math.max(0, entries.size() - start);
        int pages = Math.min(maxPages, (int) Math.ceil(left / (double) pageSize));
        for (int p = 0; p < pages; p++) {
            int from = start + p * pageSize, to = Math.min(entries.size(), from + pageSize);
            StringBuilder screen = new StringBuilder(), spoken = new StringBuilder();
            for (int i = from; i < to; i++) {
                String[] e = entries.get(i);
                if (screen.length() > 0) screen.append('\n');
                screen.append(i + 1).append(". ").append(e[0]);
                if (!e[1].isEmpty()) screen.append('\n').append("    ").append(e[1]);
                spoken.append(e[0]);
                if (!e[2].isEmpty()) spoken.append(", ").append(e[2]);
                spoken.append(". ");
            }
            if (footerScreen != null && !footerScreen.isEmpty()) screen.append("\n\n").append(footerScreen);
            if (p == pages - 1 && footerSpoken != null && !footerSpoken.isEmpty()) spoken.append(footerSpoken);
            out.add(new String[]{screen.toString().trim(), spoken.toString().trim()});
        }
        return out;
    }
}
