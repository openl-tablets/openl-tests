package tests.ui.webstudio.rules_editor;

import configuration.annotations.AppContainerConfig;
import configuration.annotations.Description;
import configuration.annotations.TestCaseId;
import configuration.appcontainer.AppContainerStartParameters;
import domain.serviceclasses.constants.User;
import domain.ui.webstudio.components.editortabcomponents.ChangesDialogComponent;
import domain.ui.webstudio.components.editortabcomponents.CompareLocalChangesDialogComponent;
import domain.ui.webstudio.components.editortabcomponents.leftmenu.EditorLeftRulesTreeComponent;
import domain.ui.webstudio.components.repositorytabcomponents.SaveProjectDialogComponent;
import domain.ui.webstudio.pages.mainpages.EditorPage;
import helpers.service.WorkflowService;
import org.testng.annotations.Test;
import tests.BaseTest;

import java.util.List;
import java.util.Map;

import static domain.ui.webstudio.components.editortabcomponents.CompareLocalChangesDialogComponent.COMBINED;
import static org.assertj.core.api.Assertions.assertThat;
import static tests.ui.webstudio.rules_editor.CompareRowTexts.ADDED_MARK;
import static tests.ui.webstudio.rules_editor.CompareRowTexts.CHANGED_MARK;
import static tests.ui.webstudio.rules_editor.CompareRowTexts.LEFT_OUT_MARK;
import static tests.ui.webstudio.rules_editor.CompareRowTexts.REMOVED_MARK;
import static tests.ui.webstudio.rules_editor.CompareRowTexts.changed;
import static tests.ui.webstudio.rules_editor.CompareRowTexts.leftOut;
import static tests.ui.webstudio.rules_editor.CompareRowTexts.marked;
import static tests.ui.webstudio.rules_editor.CompareRowTexts.openTable;

public class TestCompareTableChanges extends BaseTest {

    private static final String CORE = "Compare_core.xlsx";
    private static final String MODULE = "Compare_core";

    private static final String RATE = "SmartRules Double Rate(String kind)";
    private static final String DISCOUNT = "SmartRules Double Discount(String tier)";
    private static final String COVERAGE = "SmartRules Integer Coverage(String plan, String benefit)";
    private static final String PRICE = "SmartRules Double Price(String product)";
    private static final String PRICE_BY_REGION = "SmartRules Double Price(String product, String region)";
    private static final String RATE_TEST = "Test Rate RateTest";

    private static final String ADDED = "Added";
    private static final String CHANGED = "Changed";

    @Test
    @TestCaseId({"IPBQA-33102", "IPBQA-33104", "EPBDS-12415"})
    @Description("Compare lines up the rows and columns of a table: an inserted row stands against an empty row, "
            + "a removed row and the changed row after it are Removed and Changed, a removed column is shown the same way; "
            + "a parameter added with its column is one table with a Changed header and an Added column (IPBQA-33104).")
    @AppContainerConfig(startParams = AppContainerStartParameters.DEFAULT_STUDIO_PARAMS)
    public void testInsertedAndRemovedRowsAndColumnsLineUp() {
        EditorPage editorPage = openCoreModule();

        selectTable(editorPage, "Rules", "Rate");
        editorPage.getEditorToolbarPanelComponent().getEditTableBtn().click();
        insertRowAfter(editorPage, 4, "lorry", "3");
        editorPage.getEditorTableActionsPanelComponent().clickSaveChanges();

        selectTable(editorPage, "Rules", "Discount");
        editorPage.getEditorToolbarPanelComponent().getEditTableBtn().click();
        editorPage.getCenterTable().clickCell(4, 1);
        editorPage.getEditorTableActionsPanelComponent().clickRemoveRow();
        editorPage.getCenterTable().waitForCellText(4, 1, "Gold");
        editorPage.getCenterTable().editCell(4, 2, "0.18");
        editorPage.getEditorTableActionsPanelComponent().clickSaveChanges();

        CompareLocalChangesDialogComponent compareDialog = compareWithRevision(editorPage);
        assertThat(compareDialog.getSelectedView())
                .as("The comparison opens in the Combined view")
                .isEqualTo("Combined");
        assertThat(compareDialog.isShowEqualRowsSelected())
                .as("Show equal rows is not selected when the comparison opens")
                .isFalse();
        assertThat(compareDialog.getTreeStatuses())
                .as("The tree lists the two edited tables of the sheet Rules as Changed and names no moved place")
                .containsExactly(Map.entry("Rules", CHANGED), Map.entry(RATE, CHANGED), Map.entry(DISCOUNT, CHANGED));

        openTable(compareDialog, RATE);
        assertThat(compareDialog.getRowTexts(COMBINED))
                .as("Combined: the inserted row is Added among one equal row on either side, the rest is counted")
                .containsExactly(RATE, leftOut(2), "truck | 2", marked(ADDED_MARK, "lorry | 3"), "bus | 2.5", leftOut(2));
        assertThat(compareDialog.isCellAdded(COMBINED, "lorry"))
                .as("Combined: the inserted row is painted as added")
                .isTrue();
        assertThat(compareDialog.getLegend())
                .as("The legend tells what the mark of the inserted row means")
                .containsExactly(ADDED_MARK + " " + ADDED);

        compareDialog.showSideBySide();
        assertThat(compareDialog.getRowTexts(1))
                .as("Side by side: the earlier version holds an empty row against the inserted one")
                .containsExactly(RATE, leftOut(2), "truck | 2", "", "bus | 2.5", leftOut(2));
        assertThat(compareDialog.getRowTexts(2))
                .as("Side by side: the later version holds the inserted row between truck and bus")
                .containsExactly(RATE, leftOut(2), "truck | 2", "lorry | 3", "bus | 2.5", leftOut(2));

        compareDialog.setShowEqualRows(true);
        assertThat(compareDialog.getRowTexts(1))
                .as("Side by side with equal rows: the earlier version reads every row and an empty one against lorry")
                .containsExactly(RATE, "Kind | Rate", "car | 1.5", "truck | 2", "", "bus | 2.5", "van | 1.8", "bike | 0.5");
        assertThat(compareDialog.getRowTexts(2))
                .as("Side by side with equal rows: the later version reads every row with lorry after truck")
                .containsExactly(RATE, "Kind | Rate", "car | 1.5", "truck | 2", "lorry | 3", "bus | 2.5", "van | 1.8",
                        "bike | 0.5");

        compareDialog.showCombined();
        assertThat(compareDialog.getRowTexts(COMBINED))
                .as("Combined with equal rows: one table with all rows, lorry marked Added")
                .containsExactly(RATE, "Kind | Rate", "car | 1.5", "truck | 2", marked(ADDED_MARK, "lorry | 3"),
                        "bus | 2.5", "van | 1.8", "bike | 0.5");

        openTable(compareDialog, DISCOUNT);
        List<String> discountRows = List.of(DISCOUNT, "Tier | Discount", "Bronze | 0.05",
                marked(REMOVED_MARK, "Silver | 0.1"), marked(CHANGED_MARK, "Gold | " + changed("0.15", "0.18")), "Platinum | 0.2");
        for (boolean equalRows : List.of(true, false)) {
            compareDialog.setShowEqualRows(equalRows);
            compareDialog.showCombined();
            assertThat(compareDialog.getRowTexts(COMBINED))
                    .as("Combined (equal rows %s): Silver is Removed and Gold Changed in place, not removed and added",
                            equalRows)
                    .containsExactlyElementsOf(discountRows);
            assertThat(compareDialog.isCellRemoved(COMBINED, "Silver"))
                    .as("Combined (equal rows %s): the removed row is painted as removed", equalRows)
                    .isTrue();
            assertThat(compareDialog.isCellFramedAsChanged(COMBINED, changed("0.15", "0.18")))
                    .as("Combined (equal rows %s): the changed Gold cell is framed as changed", equalRows)
                    .isTrue();
            compareDialog.showSideBySide();
            assertThat(compareDialog.getRowTexts(2))
                    .as("Side by side (equal rows %s): the later version holds an empty row against Silver", equalRows)
                    .containsExactly(DISCOUNT, "Tier | Discount", "Bronze | 0.05", "", "Gold | 0.18", "Platinum | 0.2");
            assertThat(compareDialog.isCellFramedAsChanged(1, "0.15"))
                    .as("Side by side (equal rows %s): the Gold cell is framed in the earlier version", equalRows)
                    .isTrue();
            assertThat(compareDialog.isCellFramedAsChanged(2, "0.18"))
                    .as("Side by side (equal rows %s): the Gold cell is framed in the later version", equalRows)
                    .isTrue();
        }
        compareDialog.close();

        selectTable(editorPage, "Prices", "Price");
        editorPage.getEditorToolbarPanelComponent().getEditTableBtn().click();
        addRegionColumn(editorPage);
        editorPage.getEditorTableActionsPanelComponent().clickSaveChanges();
        assertThat(editorPage.getCenterTable().getCellText(1, 1))
                .as("The header names the added parameter")
                .isEqualTo(PRICE_BY_REGION);

        compareDialog = compareWithRevision(editorPage);
        assertThat(compareDialog.getTreeStatuses())
                .as("The tree lists one Changed table under Prices, no table removed or added")
                .containsExactly(Map.entry("Rules", CHANGED), Map.entry(RATE, CHANGED), Map.entry(DISCOUNT, CHANGED),
                        Map.entry("Prices", CHANGED), Map.entry(PRICE_BY_REGION, CHANGED));

        openTable(compareDialog, PRICE_BY_REGION);
        for (boolean equalRows : List.of(false, true)) {
            compareDialog.setShowEqualRows(equalRows);
            compareDialog.showCombined();
            assertThat(compareDialog.getColumnMarks(COMBINED))
                    .as("Combined (equal rows %s): the Region column is marked Added above the table", equalRows)
                    .containsExactly("", ADDED_MARK, "");
            assertThat(List.of(compareDialog.isCellAdded(COMBINED, "Region"), compareDialog.isCellAdded(COMBINED, "US")))
                    .as("Combined (equal rows %s): the title and a value of the Region column are painted as added",
                            equalRows)
                    .containsExactly(true, true);
            assertThat(compareDialog.getRowTexts(COMBINED))
                    .as("Combined (equal rows %s): one table, its header Changed, Product and Price kept", equalRows)
                    .containsExactly(marked(CHANGED_MARK, changed(PRICE, PRICE_BY_REGION)), "Product | Region | Price",
                            "Auto | EU | 100", "Home | US | 200", "Life | EU | 300");
            compareDialog.showSideBySide();
            assertThat(compareDialog.getRowTexts(1))
                    .as("Side by side (equal rows %s): the earlier version holds an empty column against Region", equalRows)
                    .containsExactly(PRICE, "Product |  | Price", "Auto |  | 100", "Home |  | 200", "Life |  | 300");
        }
        compareDialog.close();

        editorPage.getEditorToolbarPanelComponent().clickSave();
        new SaveProjectDialogComponent().waitForVisible().clickSubmit();
        editorPage.waitUntilSpinnerLoaded();

        editorPage.getEditorToolbarPanelComponent().getEditTableBtn().click();
        editorPage.getCenterTable().clickCell(2, 2);
        editorPage.getEditorTableActionsPanelComponent().clickRemoveColumn();
        editorPage.getCenterTable().waitForCellText(2, 2, "Price");
        editorPage.getCenterTable().editCell(1, 1, PRICE);
        editorPage.getEditorTableActionsPanelComponent().clickSaveChanges();

        compareDialog = compareWithRevision(editorPage);
        openTable(compareDialog, PRICE);
        for (boolean equalRows : List.of(false, true)) {
            compareDialog.setShowEqualRows(equalRows);
            compareDialog.showCombined();
            assertThat(compareDialog.getColumnMarks(COMBINED))
                    .as("Combined (equal rows %s): the Region column is marked Removed above the table", equalRows)
                    .containsExactly("", REMOVED_MARK, "");
            assertThat(List.of(compareDialog.isCellRemoved(COMBINED, "Region"), compareDialog.isCellRemoved(COMBINED, "US")))
                    .as("Combined (equal rows %s): the title and a value of the Region column are painted as removed",
                            equalRows)
                    .containsExactly(true, true);
            assertThat(compareDialog.getRowTexts(COMBINED).getFirst())
                    .as("Combined (equal rows %s): the header is Changed from the two parameters to one", equalRows)
                    .isEqualTo(marked(CHANGED_MARK, changed(PRICE_BY_REGION, PRICE)));
            compareDialog.showSideBySide();
            assertThat(compareDialog.getRowTexts(2))
                    .as("Side by side (equal rows %s): the later version holds an empty column against Region", equalRows)
                    .containsExactly(PRICE, "Product |  | Price", "Auto |  | 100", "Home |  | 200", "Life |  | 300");
        }
        compareDialog.close();
    }

    @Test
    @TestCaseId({"IPBQA-33103", "EPBDS-12415"})
    @Description("A changed row and a row inserted under it inside a merged group are one Changed and one Added row, "
            + "and the merged cell stays one cell.")
    @AppContainerConfig(startParams = AppContainerStartParameters.DEFAULT_STUDIO_PARAMS)
    public void testChangedAndInsertedRowsInsideMergedGroup() {
        EditorPage editorPage = openCoreModule();

        selectTable(editorPage, "Plans", "Coverage");
        editorPage.getEditorToolbarPanelComponent().getEditTableBtn().click();
        editorPage.getCenterTable().editCell(3, 3, "1200");
        editorPage.getCenterTable().clickCell(3, 2);
        editorPage.getEditorTableActionsPanelComponent().clickInsertRowAfter();
        editorPage.getCenterTable().waitForCellText(4, 1, "");
        editorPage.getCenterTable().editCell(4, 1, "Vision");
        editorPage.getCenterTable().editCell(4, 2, "300");
        editorPage.getEditorTableActionsPanelComponent().clickSaveChanges();

        CompareLocalChangesDialogComponent compareDialog = compareWithRevision(editorPage);
        openTable(compareDialog, COVERAGE);
        assertThat(compareDialog.getRowTexts(COMBINED))
                .as("Combined: Basic Illness is Changed, Vision Added, Dental not marked, the Premium rows counted")
                .containsExactly(COVERAGE, "Plan | Benefit | Limit",
                        marked(CHANGED_MARK, "Basic | Illness | " + changed("1000", "1200")), marked(ADDED_MARK, "Vision | 300"),
                        "Dental | 500", leftOut(3));
        assertThat(compareDialog.isCellFramedAsChanged(COMBINED, changed("1000", "1200")))
                .as("Combined: the changed limit is framed as changed")
                .isTrue();
        assertThat(compareDialog.isCellAdded(COMBINED, "Vision"))
                .as("Combined: the inserted row is painted as added")
                .isTrue();
        assertThat(List.of(compareDialog.isCellFramedAsChanged(COMBINED, "Basic"), compareDialog.isCellAdded(COMBINED, "Basic")))
                .as("Combined: the merged Basic cell is neither framed as changed nor painted as added")
                .containsExactly(false, false);
        assertThat(compareDialog.getRowSpanOf(COMBINED, "Basic"))
                .as("Combined: Basic stays one cell over Illness, Vision and Dental")
                .isEqualTo(3);
        assertThat(compareDialog.getLegend())
                .as("The legend tells what the marks of the changed and the inserted row mean")
                .containsExactly(CHANGED_MARK + " " + CHANGED, ADDED_MARK + " " + ADDED);

        compareDialog.showSideBySide();
        assertThat(compareDialog.getRowTexts(1))
                .as("Side by side: the earlier version holds an empty row against Vision")
                .containsExactly(COVERAGE, "Plan | Benefit | Limit", "Basic | Illness | 1000", "", "Dental | 500",
                        leftOut(3));
        assertThat(List.of(compareDialog.getRowSpanOf(1, "Basic"), compareDialog.getRowSpanOf(2, "Basic")))
                .as("Side by side: Basic is one cell over three rows in both versions")
                .containsExactly(3, 3);

        compareDialog.setShowEqualRows(true);
        assertThat(compareDialog.getRowTexts(2))
                .as("Side by side with equal rows: the Premium rows are shown")
                .containsExactly(COVERAGE, "Plan | Benefit | Limit", "Basic | Illness | 1200", "Vision | 300",
                        "Dental | 500", "Premium | Illness | 5000", "Dental | 2000", "Vision | 800");
        compareDialog.showCombined();
        assertThat(compareDialog.getRowTexts(COMBINED))
                .as("Combined with equal rows: the same marks, the Premium rows shown and not marked")
                .containsExactly(COVERAGE, "Plan | Benefit | Limit",
                        marked(CHANGED_MARK, "Basic | Illness | " + changed("1000", "1200")), marked(ADDED_MARK, "Vision | 300"),
                        "Dental | 500", "Premium | Illness | 5000", "Dental | 2000", "Vision | 800");
        compareDialog.close();
    }

    @Test
    @TestCaseId({"IPBQA-33107", "EPBDS-12415"})
    @Description("Without Show equal rows, each of three inserts into a Test table stands with one equal row "
            + "on either side, and the rows left out are counted.")
    @AppContainerConfig(startParams = AppContainerStartParameters.DEFAULT_STUDIO_PARAMS)
    public void testInsertsIntoTestTableStandAmongEqualRows() {
        EditorPage editorPage = openCoreModule();

        selectTable(editorPage, "Tests", "RateTest");
        editorPage.getEditorToolbarPanelComponent().getEditTableBtn().click();
        insertRowAfter(editorPage, 19, "bus", "2.5");
        insertRowAfter(editorPage, 12, "van", "1.8");
        insertRowAfter(editorPage, 4, "car", "1.5");
        editorPage.getEditorTableActionsPanelComponent().clickSaveChanges();

        CompareLocalChangesDialogComponent compareDialog = compareWithRevision(editorPage);
        openTable(compareDialog, RATE_TEST);
        assertThat(compareDialog.getRowTexts(COMBINED))
                .as("Combined: each insert stands among one equal row on either side, not as one block")
                .containsExactly(RATE_TEST, leftOut(2), "truck | 2", marked(ADDED_MARK, "car | 1.5"), "bus | 2.5",
                        leftOut(6), "bike | 0.5", marked(ADDED_MARK, "van | 1.8"), "car | 1.5",
                        leftOut(5), "truck | 2", marked(ADDED_MARK, "bus | 2.5"), "bus | 2.5", leftOut(2));

        compareDialog.showSideBySide();
        assertThat(compareDialog.getRowTexts(1))
                .as("Side by side: the earlier version holds an empty row against each insert")
                .containsExactly(RATE_TEST, leftOut(2), "truck | 2", "", "bus | 2.5", leftOut(6), "bike | 0.5", "",
                        "car | 1.5", leftOut(5), "truck | 2", "", "bus | 2.5", leftOut(2));
        assertThat(compareDialog.getRowTexts(2))
                .as("Side by side: the later version holds each insert against an empty row, the counted rows at the same places")
                .containsExactly(RATE_TEST, leftOut(2), "truck | 2", "car | 1.5", "bus | 2.5", leftOut(6), "bike | 0.5",
                        "van | 1.8", "car | 1.5", leftOut(5), "truck | 2", "bus | 2.5", "bus | 2.5", leftOut(2));

        compareDialog.setShowEqualRows(true);
        List<String> earlier = compareDialog.getRowTexts(1);
        assertThat(earlier)
                .as("Side by side with equal rows: no row is left out")
                .noneMatch(row -> row.startsWith(LEFT_OUT_MARK))
                .hasSize(25);
        assertThat(earlier.stream().filter(String::isEmpty).count())
                .as("Side by side with equal rows: the three inserts stand against empty rows")
                .isEqualTo(3);
        compareDialog.showCombined();
        List<String> combined = compareDialog.getRowTexts(COMBINED);
        assertThat(combined)
                .as("Combined with equal rows: all rows are shown, no row is left out")
                .noneMatch(row -> row.startsWith(LEFT_OUT_MARK))
                .hasSize(25);
        assertThat(combined.stream().filter(row -> row.startsWith(ADDED_MARK + " ")).toList())
                .as("Combined with equal rows: the three inserts are marked Added")
                .containsExactly(marked(ADDED_MARK, "car | 1.5"), marked(ADDED_MARK, "van | 1.8"),
                        marked(ADDED_MARK, "bus | 2.5"));
        compareDialog.close();
    }

    private static EditorPage openCoreModule() {
        String projectName = WorkflowService.loginCreateProjectFromExcelFile(User.ADMIN, CORE);
        EditorPage editorPage = new EditorPage();
        editorPage.getEditorLeftProjectModuleSelectorComponent().selectModule(projectName, MODULE);
        return editorPage;
    }

    private static void selectTable(EditorPage editorPage, String sheet, String table) {
        editorPage.getEditorLeftRulesTreeComponent()
                .setViewFilter(EditorLeftRulesTreeComponent.FilterOptions.BY_EXCEL_SHEET)
                .expandFolderInTree(sheet)
                .selectItemInFolder(sheet, table);
    }

    private static void insertRowAfter(EditorPage editorPage, int row, String key, String value) {
        editorPage.getCenterTable().clickCell(row, 1);
        editorPage.getEditorTableActionsPanelComponent().clickInsertRowAfter();
        editorPage.getCenterTable().waitForCellText(row + 1, 1, "");
        editorPage.getCenterTable().editCell(row + 1, 1, key);
        editorPage.getCenterTable().editCell(row + 1, 2, value);
    }

    private static void addRegionColumn(EditorPage editorPage) {
        editorPage.getCenterTable().clickCell(2, 2);
        editorPage.getEditorTableActionsPanelComponent().clickInsertColumnBefore();
        editorPage.getCenterTable().waitForCellText(2, 2, "");
        List<String> region = List.of("Region", "EU", "US", "EU");
        for (int row = 2; row <= 5; row++) {
            editorPage.getCenterTable().editCell(row, 2, region.get(row - 2));
        }
        editorPage.getCenterTable().editCell(1, 1, PRICE_BY_REGION);
    }

    private static CompareLocalChangesDialogComponent compareWithRevision(EditorPage editorPage) {
        ChangesDialogComponent changesDialog = editorPage.getEditorToolbarPanelComponent().clickMore().clickChanges();
        CompareLocalChangesDialogComponent compareDialog = changesDialog.compare(1, changesDialog.getRowCount());
        changesDialog.closeIfOpen();
        return compareDialog;
    }
}
