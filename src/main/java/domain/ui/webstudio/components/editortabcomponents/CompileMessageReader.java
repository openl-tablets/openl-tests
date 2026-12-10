package domain.ui.webstudio.components.editortabcomponents;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.PlaywrightException;
import configuration.core.ui.WebElement;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

final class CompileMessageReader {

    private static final String MESSAGE = "xpath=./descendant::*[@data-testid][1]";
    private static final String ROWS = "xpath=./li";
    private static final String ROW_AT = "xpath=./li[@data-index='%d']";
    private static final String INDEXED_ROWS = "xpath=./li[@data-index]";
    private static final String OFFER = "xpath=.//button";
    private static final int MAX_SCREENS = 1000;
    private static final int MAX_PASSES = 3;
    private static final int STILL_DRAWN_MS = 2000;
    private static final Locator.InnerTextOptions DRAWN = new Locator.InnerTextOptions().setTimeout(STILL_DRAWN_MS);
    private static final String INDICES = "rows => rows.map((row, position) => "
            + "row.dataset.index === undefined ? position : Number(row.dataset.index))";
    private static final String SCROLL_TO_TOP = "list => (" + DrawnRows.SCROLL + ")(list.parentElement, 0)";
    private static final String SCROLL_ONE_SCREEN = "list => (" + DrawnRows.SCROLL + ")(list.parentElement, "
            + "list.parentElement.scrollTop + list.parentElement.clientHeight)";

    private CompileMessageReader() {
    }

    static List<String> textsOf(Locator list, int from, int count) {
        if (count <= 0) {
            return List.of();
        }
        Map<Integer, String> read = new TreeMap<>();
        List<PlaywrightException> failures = new ArrayList<>();
        for (int pass = 0; pass < MAX_PASSES && read.size() < count; pass++) {
            readPass(list, from, count, read, failures);
        }
        list.evaluate(SCROLL_TO_TOP);
        if (read.size() < count && !failures.isEmpty()) {
            throw failures.getLast();
        }
        return new ArrayList<>(read.values());
    }

    static int countIn(WebElement counter, int probeMs) {
        if (!counter.isVisible(probeMs)) {
            return 0;
        }
        String digits = counter.getText().replaceAll("\\D+", "");
        return digits.isEmpty() ? 0 : Integer.parseInt(digits);
    }

    private static String textOf(Locator row) {
        return wholeOf(row.locator(MESSAGE));
    }

    private static void readPass(Locator list, int from, int count, Map<Integer, String> read,
            List<PlaywrightException> failures) {
        list.evaluate(SCROLL_TO_TOP);
        boolean moved = true;
        for (int screen = 0; screen < MAX_SCREENS && read.size() < count && moved; screen++) {
            readShownRows(list, from, count, read, failures);
            moved = read.size() < count && Boolean.TRUE.equals(list.evaluate(SCROLL_ONE_SCREEN));
        }
    }

    private static void readShownRows(Locator list, int from, int count, Map<Integer, String> read,
            List<PlaywrightException> failures) {
        Locator rows = list.locator(ROWS);
        List<?> indices = (List<?>) rows.evaluateAll(INDICES);
        boolean virtual = list.locator(INDEXED_ROWS).count() > 0;
        for (int position = 0; position < indices.size(); position++) {
            int index = ((Number) indices.get(position)).intValue();
            Locator row = virtual ? list.locator(ROW_AT.formatted(index)) : rows.nth(position);
            if (index >= from && index < from + count && !read.containsKey(index) && row.count() > 0) {
                readRow(row, index, read, failures);
            }
        }
    }

    private static void readRow(Locator row, int index, Map<Integer, String> read,
            List<PlaywrightException> failures) {
        try {
            read.put(index, textOf(row));
        } catch (PlaywrightException scrolledAway) {
            failures.add(scrolledAway);
        }
    }

    private static String wholeOf(Locator message) {
        Locator offer = message.locator(OFFER);
        if (offer.count() > 0 && !"Show less".equals(offer.first().innerText(DRAWN).trim())) {
            offer.first().click(new Locator.ClickOptions().setTimeout(STILL_DRAWN_MS));
        }
        String read = message.innerText(DRAWN).trim();
        if (offer.count() == 0) {
            return read;
        }
        String word = offer.first().innerText(DRAWN).trim();
        int at = read.lastIndexOf(word);
        return at < 0 ? read : read.substring(0, at).trim();
    }
}
