package domain.ui.webstudio.components.editortabcomponents;

import com.microsoft.playwright.Locator;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

final class CompileMessageReader {

    private static final String MESSAGE = "xpath=./descendant::*[@data-testid][1]";
    private static final String ROWS = "xpath=./li";
    private static final String ROW_AT = "xpath=./li[@data-index='%d']";
    private static final String OFFER = "xpath=.//button";
    private static final int MAX_SCREENS = 1000;
    private static final int MAX_PASSES = 3;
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
        for (int pass = 0; pass < MAX_PASSES && read.size() < count; pass++) {
            readPass(list, from, count, read);
        }
        list.evaluate(SCROLL_TO_TOP);
        return new ArrayList<>(read.values());
    }

    static String textOf(Locator row) {
        return wholeOf(row.locator(MESSAGE));
    }

    private static void readPass(Locator list, int from, int count, Map<Integer, String> read) {
        list.evaluate(SCROLL_TO_TOP);
        boolean moved = true;
        for (int screen = 0; screen < MAX_SCREENS && read.size() < count && moved; screen++) {
            readShownRows(list, from, count, read);
            moved = read.size() < count && Boolean.TRUE.equals(list.evaluate(SCROLL_ONE_SCREEN));
        }
    }

    private static void readShownRows(Locator list, int from, int count, Map<Integer, String> read) {
        Locator rows = list.locator(ROWS);
        List<?> indices = (List<?>) rows.evaluateAll(INDICES);
        boolean virtual = list.locator("xpath=./li[@data-index]").count() > 0;
        for (int position = 0; position < indices.size(); position++) {
            int index = ((Number) indices.get(position)).intValue();
            Locator row = virtual ? list.locator(ROW_AT.formatted(index)) : rows.nth(position);
            if (index >= from && index < from + count && !read.containsKey(index) && row.count() > 0) {
                read.put(index, textOf(row));
            }
        }
    }

    private static String wholeOf(Locator message) {
        Locator offer = message.locator(OFFER);
        if (offer.count() > 0 && !"Show less".equals(offer.first().innerText().trim())) {
            offer.first().click();
        }
        String read = message.innerText().trim();
        if (offer.count() == 0) {
            return read;
        }
        String word = offer.first().innerText().trim();
        int at = read.lastIndexOf(word);
        return at < 0 ? read : read.substring(0, at).trim();
    }
}
