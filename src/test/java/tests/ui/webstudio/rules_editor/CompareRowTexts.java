package tests.ui.webstudio.rules_editor;

import domain.ui.webstudio.components.editortabcomponents.CompareLocalChangesDialogComponent;

final class CompareRowTexts {

    static final String ADDED_MARK = "+";
    static final String REMOVED_MARK = "\u2212";
    static final String CHANGED_MARK = "\u2192";
    static final String LEFT_OUT_MARK = "\u22ef";

    private CompareRowTexts() {
    }

    static void openTable(CompareLocalChangesDialogComponent compareDialog, String table) {
        compareDialog.clickTreeNode(table);
        compareDialog.waitForCellReading(table);
    }

    static String marked(String mark, String row) {
        return mark + " " + row;
    }

    static String changed(String from, String to) {
        return from + " " + CHANGED_MARK + " " + to;
    }

    static String leftOut(int rows) {
        return LEFT_OUT_MARK + " " + rows + " equal rows";
    }
}
