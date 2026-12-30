package tests.ui.webstudio.rules_editor;

import configuration.annotations.Description;
import configuration.annotations.TestCaseId;
import configuration.annotations.AppContainerConfig;
import configuration.appcontainer.AppContainerStartParameters;
import domain.serviceclasses.constants.User;
import domain.ui.webstudio.components.common.TabSwitcherComponent;
import domain.ui.webstudio.components.editortabcomponents.CompareExcelFilesDialogComponent;
import domain.ui.webstudio.components.repositorytabcomponents.CompareGitRevisionsDialogComponent;
import domain.ui.webstudio.pages.mainpages.EditorPage;
import domain.ui.webstudio.pages.mainpages.ProjectDetailPage;
import domain.ui.webstudio.pages.mainpages.RepositoryPage;
import helpers.service.WorkflowService;
import helpers.utils.TestDataUtil;
import helpers.utils.WaitUtil;
import org.testng.annotations.Test;
import tests.BaseTest;

import java.util.List;
import java.util.Map;

import static domain.ui.webstudio.components.editortabcomponents.CompareLocalChangesDialogComponent.COMBINED;
import static org.assertj.core.api.Assertions.assertThat;
import static tests.ui.webstudio.rules_editor.CompareRowTexts.CHANGED_MARK;
import static tests.ui.webstudio.rules_editor.CompareRowTexts.changed;
import static tests.ui.webstudio.rules_editor.CompareRowTexts.marked;
import static tests.ui.webstudio.rules_editor.CompareRowTexts.openTable;

public class TestCompareExcelFiles extends BaseTest {

    private static final String FILE_1 = "All_tables_type.xlsx";
    private static final String FILE_2 = "All_tables_type2.xlsx";
    private static final String RESIZED_FILE_1 = "Resized_table_first.xlsx";
    private static final String RESIZED_FILE_2 = "Resized_table_second.xlsx";
    private static final String FORMATTING_BASE = "Formatting_base.xlsx";
    private static final String FORMATTING_AND_VALUE = "Formatting_and_value.xlsx";
    private static final String FORMATTING_ONLY = "Formatting_only.xlsx";
    private static final String RATE = "SimpleRules Double Rate(String kind)";
    private static final String LIMIT = "SimpleRules Integer Limit(String kind)";
    private static final String CHANGED = "Changed";
    private static final String ADDED = "Added";
    private static final String REMOVED = "Removed";
    private static final String MOVED = "Moved";
    private static final String EQUAL = "Equal";
    private static final String CORE = "Compare_core.xlsx";
    private static final String CORE_MOVED = "Compare_core_moved.xlsx";
    private static final String CORE_MOVED_CHANGED = "Compare_core_moved_changed.xlsx";
    private static final String PUSH_BASE = "Push_base.xlsx";
    private static final String KINDS_BASE = "Kinds_base.xlsx";
    private static final String KINDS_CHANGED = "Kinds_changed.xlsx";
    private static final String CORE_RATE = "SmartRules Double Rate(String kind)";
    private static final String CORE_DISCOUNT = "SmartRules Double Discount(String tier)";
    private static final String CORE_COVERAGE = "SmartRules Integer Coverage(String plan, String benefit)";
    private static final String CORE_PRICE = "SmartRules Double Price(String product)";
    private static final String CORE_RATE_TEST = "Test Rate RateTest";
    private static final String CORE_LIMIT = "SmartRules Integer Limit(String kind)";
    private static final String KINDS_LABEL = "SmartRules String Label(String code)";
    private static final String MOVED_LINE = "Moved from A1:B4 to D10:E13";

    @Test
    @TestCaseId({"IPBQA-28380", "EPBDS-16578", "IPBQA-33105", "IPBQA-33106", "EPBDS-12415"})
    @Description("Compare Excel files: the action opens the comparison of two workbooks a reader uploads, "
            + "which lists the sheets that differ and marks the cells that changed, "
            + "including the cells of a table that changed both its width and its height (EPBDS-16578); "
            + "a cell is Changed when the kind of its value, its comment or its merging differs (IPBQA-33105); "
            + "the tree marks sheets and tables Added, Removed, Changed, Moved or Equal, names the old and new place "
            + "of a moved table, and can be hidden (IPBQA-33106).")
    @AppContainerConfig(startParams = AppContainerStartParameters.DEFAULT_STUDIO_PARAMS)
    public void testCompareExcelFiles() {
        String projectName = WorkflowService.loginCreateProjectFromTemplate(User.ADMIN, "Sample Project");
        EditorPage editorPage = new EditorPage();
        editorPage.getEditorLeftProjectModuleSelectorComponent().selectModule(projectName, "Main");

        CompareExcelFilesDialogComponent compareDialog = editorPage
                .getEditorToolbarPanelComponent()
                .clickMore()
                .clickCompareExcelFiles();

        assertThat(compareDialog.offersWorkbooksToUpload())
                .as("'Compare Excel files' must open the comparison of two workbooks the reader uploads")
                .isTrue();

        compareDialog.uploadFile(TestDataUtil.getFilePathFromResources(FILE_1));
        compareDialog.uploadFile(TestDataUtil.getFilePathFromResources(FILE_2));
        assertThat(compareDialog.countPickedFiles())
                .as("Both workbooks should be taken for the comparison")
                .isEqualTo(2);

        compareDialog.clearPickedFiles();
        assertThat(compareDialog.countPickedFiles())
                .as("Clearing should leave no workbook picked")
                .isZero();
        compareDialog.uploadFile(TestDataUtil.getFilePathFromResources(FILE_1));
        compareDialog.uploadFile(TestDataUtil.getFilePathFromResources(FILE_2));
        assertThat(compareDialog.isCompareOffered())
                .as("The comparison should be offered once two workbooks are picked")
                .isTrue();
        assertThat(compareDialog.isCompareEnabled())
                .as("The comparison should be ready to be started")
                .isTrue();

        compareDialog.clickCompareExcel();
        compareDialog.setShowEqualRows(true);

        assertThat(compareDialog.isTreeItemPresent("Rules")).as("Rules sheet differs").isTrue();
        assertThat(compareDialog.isTreeItemPresent("Old Sheet")).as("Old Sheet differs").isTrue();
        assertThat(compareDialog.isTreeItemPresent("New test tab")).as("New test tab differs").isTrue();
        assertThat(compareDialog.isTreeItemPresent("Const"))
                .as("A sheet that reads the same on both sides is left out")
                .isFalse();

        compareDialog.openTreeNode("Rules");
        assertThat(compareDialog.isTreeItemPresent("Spreadsheet SpreadsheetResult SpreadsheetTable (ByteValue a_byte)")).isTrue();
        assertThat(compareDialog.isTreeItemPresent("SimpleRules int SimpleRulesTable(Boolean CondValue)")).isTrue();
        assertThat(compareDialog.isTreeItemPresent("SimpleRules BigDecimal SimpleRuleTable(integer e_var)")).isTrue();
        assertThat(compareDialog.isTreeItemPresent("Datatype Vocabulary1 <String[]>")).isTrue();
        assertThat(compareDialog.isTreeItemPresent("SmartLookup DoubleValue SmartLookup1(int intValue, String arg2)")).isTrue();
        assertThat(compareDialog.isTreeItemPresent("Conditions  testConditions")).isTrue();
        assertThat(compareDialog.isTreeItemPresent("Returns")).isTrue();

        compareDialog.clickTreeNode("Spreadsheet SpreadsheetResult SpreadsheetTable (ByteValue a_byte)");
        assertThat(compareDialog.isDrawnAsOneTable())
                .as("The comparison opens with the two versions drawn as one table")
                .isTrue();
        assertThat(compareDialog.isCellFramed(COMBINED, 3, 3))
                .as("The changed cell is framed in the one table")
                .isTrue();
        assertThat(compareDialog.getCellContent(COMBINED, 3, 3))
                .as("The changed cell of the one table carries the first value before the second")
                .containsSubsequence("200", "201");
        compareDialog.showSideBySide();
        verifyDifferenceInCells(compareDialog, "Spreadsheet SpreadsheetResult SpreadsheetTable (ByteValue a_byte)", 3, 3, "200", "201");
        verifyDifferenceInCells(compareDialog, "SimpleRules int SimpleRulesTable(Boolean CondValue)", 2, 1, "Val", "Val1");
        verifyDifferenceInCells(compareDialog, "SimpleRules BigDecimal SimpleRuleTable(integer e_var)", 4, 1, "2", "3");
        verifyDifferenceInCells(compareDialog, "Datatype Vocabulary1 <String[]>", 3, 1, "Bla3, Bla4", "Bla3, Bla4. Bla1");
        verifyDifferenceInCells(compareDialog, "SmartLookup DoubleValue SmartLookup1(int intValue, String arg2)", 7, 2, "0.05", "0.005");
        verifyDifferenceInCells(compareDialog, "Conditions  testConditions", 3, 2, "a==d.b", "a==c.b");
        verifyDifferenceInCells(compareDialog, "Conditions  testConditions", 4, 2, "Integer a", "Integer c");
        verifyDifferenceInCells(compareDialog, "Returns", 3, 2, "new Double[] {a, b, c, d}", "new Double[] {a, b, c}");

        compareDialog.openTreeNode("ColumnMatch <MATCH> String ColumnMatchTable(Long RandNumber)");
        compareDialog.clickTreeNode("SmartRules DoubleValue SmartRules1(String stringValue, int integerValue)");
        compareDialog.showSideBySide();
        assertThat(compareDialog.isFirstFragmentPresent()).as("SmartRules1 stands in the first workbook").isTrue();
        assertThat(compareDialog.isSecondFragmentPresent()).as("SmartRules1 is not in the second").isFalse();
        compareDialog.clickTreeNode("Actions");
        assertThat(compareDialog.isFirstFragmentPresent()).as("Actions is not in the first workbook").isFalse();
        assertThat(compareDialog.isSecondFragmentPresent()).as("Actions stands in the second").isTrue();

        compareDialog.openTreeNode("Old Sheet");
        compareDialog.clickTreeNode("SimpleRules BigDecimal SimpleRuleTable2(integer e_var)");
        assertThat(compareDialog.isFirstFragmentPresent()).isTrue();
        assertThat(compareDialog.isSecondFragmentPresent()).isFalse();

        compareDialog.openTreeNode("New test tab");
        compareDialog.clickTreeNode("SmartRules String someRule(Integer a)");
        assertThat(compareDialog.isFirstFragmentPresent()).isFalse();
        assertThat(compareDialog.isSecondFragmentPresent()).isTrue();

        compareDialog.backToFilePicking();
        compareDialog.uploadFile(TestDataUtil.getFilePathFromResources(FILE_1));
        compareDialog.uploadFile(TestDataUtil.getFilePathFromResources(FILE_2));
        compareDialog.setShowEqualElements(true);
        compareDialog.clickCompareExcel();
        assertThat(compareDialog.isTreeItemPresent("Const"))
                .as("A sheet that reads the same is listed once it is asked for")
                .isTrue();
        compareDialog.openTreeNode("Const");
        compareDialog.clickTreeNode("Constants");
        compareDialog.showSideBySide();
        assertThat(compareDialog.isFirstFragmentPresent()).isTrue();
        assertThat(compareDialog.isSecondFragmentPresent()).isTrue();

        compareDialog.backToFilePicking();
        compareDialog.uploadFile(TestDataUtil.getFilePathFromResources(RESIZED_FILE_1));
        compareDialog.uploadFile(TestDataUtil.getFilePathFromResources(RESIZED_FILE_2));
        compareDialog.clickCompareExcel();
        compareDialog.openTreeNode("Types");
        compareDialog.clickTreeNode("Datatype Person");
        compareDialog.showSideBySide();
        assertThat(compareDialog.getCellContent(2, 3, 2))
                .as("The second version of the resized table reads the renamed field")
                .isEqualTo("years");
        WaitUtil.waitForCondition(() -> compareDialog.getHighlightedCellCount(2) > 0, 5000, 250,
                "Waiting for the second version of the resized table to be marked");
        assertThat(compareDialog.isCellFramed(1, 3, 2))
                .as("The renamed field is marked in the first version of a table that changed both its width and its height")
                .isTrue();
        assertThat(compareDialog.isCellFramed(2, 3, 2))
                .as("The renamed field is marked in the second version of a table that changed both its width and its height")
                .isTrue();
        assertThat(compareDialog.getHighlightedCellCount(1))
                .as("The first version marks only the renamed field")
                .isEqualTo(1);
        assertThat(compareDialog.getHighlightedCellCount(2))
                .as("The second version marks the renamed field, the added row and the added column")
                .isEqualTo(7);

        compareDialog.backToFilePicking();
        compareDialog.setShowEqualElements(false);
        compareFiles(compareDialog, KINDS_BASE, KINDS_CHANGED);
        assertThat(compareDialog.getTreeStatuses())
                .as("The tree lists the Label table under Rules as Changed")
                .containsExactly(Map.entry("Rules", CHANGED), Map.entry(KINDS_LABEL, CHANGED));

        openTable(compareDialog, KINDS_LABEL);
        compareDialog.showCombined();
        assertThat(compareDialog.getRowTexts(COMBINED))
                .as("Combined: A changed its value type, B its comment, D and E their merging; C is not marked")
                .containsExactly(KINDS_LABEL, "Code | Label",
                        marked(CHANGED_MARK, "A | " + changed("100", "100") + " Value type: " + changed("text", "number")),
                        marked(CHANGED_MARK, "B | " + changed("Basic", "Basic") + " Comment: " + changed("none", "Checked by the actuary")),
                        "C | Gold", marked(CHANGED_MARK, "D | " + changed("Silver", "Silver")), marked(CHANGED_MARK, "E"));
        assertThat(compareDialog.isCellFramedAsChanged(COMBINED, changed("Silver", "Silver")))
                .as("Combined: the cell of D is framed as changed")
                .isTrue();
        assertThat(compareDialog.isCellFramedAsChanged(COMBINED, "Gold"))
                .as("Combined: the cell of C is not framed")
                .isFalse();

        compareDialog.showSideBySide();
        assertThat(compareDialog.getRowSpanOf(2, "Silver"))
                .as("Side by side: the later version shows Silver as one cell over the rows of D and E")
                .isEqualTo(2);
        assertThat(compareDialog.isCellFramedAsChanged(2, "Silver"))
                .as("Side by side: the merged Silver cell is framed as changed")
                .isTrue();
        assertThat(compareDialog.isCellFramedAsChanged(2, "Gold"))
                .as("Side by side: the row of C is not framed")
                .isFalse();

        compareDialog.backToFilePicking();
        compareFiles(compareDialog, CORE, CORE_MOVED);
        assertThat(compareDialog.getTreeStatuses())
                .as("Only the sheet Limits is listed: Changed, its table Moved with the old and the new place")
                .containsExactly(Map.entry("Limits", CHANGED), Map.entry(CORE_LIMIT, MOVED), Map.entry(MOVED_LINE, MOVED));

        openTable(compareDialog, CORE_LIMIT);
        for (boolean equalRows : List.of(false, true)) {
            compareDialog.setShowEqualRows(equalRows);
            compareDialog.showCombined();
            assertThat(compareDialog.getHighlightedCellCount(COMBINED))
                    .as("Combined (equal rows %s): no cell of the moved table is marked", equalRows)
                    .isZero();
            assertThat(compareDialog.getRowTexts(COMBINED))
                    .as("Combined (equal rows %s): no row of the moved table is marked", equalRows)
                    .containsExactly(CORE_LIMIT, "Kind | Limit", "car | 100", "truck | 200");
            compareDialog.showSideBySide();
            assertThat(compareDialog.getHighlightedCellCount(1) + compareDialog.getHighlightedCellCount(2))
                    .as("Side by side (equal rows %s): no cell of the moved table is marked", equalRows)
                    .isZero();
            assertThat(List.of(compareDialog.getCellAddress(1, CORE_LIMIT), compareDialog.getCellAddress(2, CORE_LIMIT)))
                    .as("Side by side (equal rows %s): the table stands at A1 on the left and at D10 on the right",
                            equalRows)
                    .containsExactly("A1", "D10");
        }

        compareDialog.backToFilePicking();
        compareFiles(compareDialog, CORE, CORE_MOVED_CHANGED);
        assertThat(compareDialog.getTreeStatuses())
                .as("A moved table that also changed is Changed and still names both places")
                .containsExactly(Map.entry("Limits", CHANGED), Map.entry(CORE_LIMIT, CHANGED), Map.entry(MOVED_LINE, MOVED));
        openTable(compareDialog, CORE_LIMIT);
        compareDialog.showCombined();
        assertThat(compareDialog.getRowTexts(COMBINED))
                .as("Combined: the row of car is Changed from 100 to 150")
                .containsExactly(CORE_LIMIT, "Kind | Limit", marked(CHANGED_MARK, "car | " + changed("100", "150")),
                        "truck | 200");

        compareDialog.backToFilePicking();
        compareDialog.setShowEqualElements(true);
        compareFiles(compareDialog, CORE, CORE_MOVED);
        Map<String, String> allElements = compareDialog.getTreeStatuses();
        assertThat(allElements)
                .as("With Show equal elements every sheet and table is listed, the sheet Limits Changed and Limit Moved")
                .containsEntry("Limits", CHANGED)
                .containsEntry(CORE_LIMIT, MOVED)
                .containsKeys("Rules", "Plans", "Prices", "Tests", "Datatype Vehicle", CORE_RATE, CORE_DISCOUNT,
                        CORE_COVERAGE, CORE_PRICE, CORE_RATE_TEST);
        assertThat(allElements.entrySet().stream()
                .filter(element -> !List.of("Limits", CORE_LIMIT, MOVED_LINE).contains(element.getKey()))
                .map(Map.Entry::getValue).distinct().toList())
                .as("With Show equal elements every other sheet and table is Equal")
                .containsExactly(EQUAL);

        compareDialog.backToFilePicking();
        compareDialog.setShowEqualElements(false);
        compareFiles(compareDialog, PUSH_BASE, KINDS_BASE);
        assertThat(compareDialog.getTreeStatuses())
                .as("Tables only in the first workbook are Removed, the table only in the second is Added")
                .containsEntry("Rules", CHANGED)
                .containsEntry("Datatype Vehicle", REMOVED)
                .containsEntry(CORE_RATE, REMOVED)
                .containsEntry(CORE_DISCOUNT, REMOVED)
                .containsEntry(KINDS_LABEL, ADDED)
                .hasSize(5);

        compareDialog.hideTree();
        assertThat(compareDialog.isTreeShown())
                .as("The button at the top right of the tree hides it")
                .isFalse();
        compareDialog.showTree();
        assertThat(compareDialog.isTreeShown())
                .as("The second click shows the tree again")
                .isTrue();

        compareDialog.close();
    }

    @Test
    @TestCaseId({"IPBQA-33088", "EPBDS-17236"})
    @Description("Compare: a table that differs in formatting only is left out of the comparison of two workbooks "
            + "and of two revisions, and is listed, marked 'Formatting changed' and framed with a dashed line "
            + "once 'Formatting changes' is selected; a comparison where only the formatting differs says so.")
    @AppContainerConfig(startParams = AppContainerStartParameters.DEFAULT_STUDIO_PARAMS)
    public void testFormattingChangesAreListedOnlyWhenAskedFor() {
        String projectName = WorkflowService.loginCreateProjectFromExcelFile(User.ADMIN, FORMATTING_BASE);
        EditorPage editorPage = new EditorPage();
        editorPage.getEditorLeftProjectModuleSelectorComponent().selectModule(projectName, "Formatting_base");

        CompareExcelFilesDialogComponent compareDialog = editorPage
                .getEditorToolbarPanelComponent()
                .clickMore()
                .clickCompareExcelFiles();
        assertThat(compareDialog.isFormattingChangesOffered())
                .as("'Formatting changes' is offered next to the workbooks to compare")
                .isTrue();
        assertThat(compareDialog.isFormattingChangesShown())
                .as("'Formatting changes' is not selected by default")
                .isFalse();

        compareWithBase(compareDialog, FORMATTING_AND_VALUE);
        compareDialog.openTreeNode("Rules");
        assertThat(compareDialog.isTreeItemPresent(LIMIT))
                .as("The table whose value changed is listed")
                .isTrue();
        assertThat(compareDialog.isTreeItemPresent(RATE))
                .as("The table that differs in formatting only is left out by default")
                .isFalse();
        compareDialog.clickTreeNode(LIMIT);
        assertThat(compareDialog.isMarkedAsFormattingChanged())
                .as("Without 'Formatting changes' a table changed in values and formatting is not marked 'Formatting changed'")
                .isFalse();
        assertThat(compareDialog.isFramedAsFormattingChanged())
                .as("Without 'Formatting changes' a table changed in values and formatting is not framed with a dashed line")
                .isFalse();
        compareDialog.setShowEqualRows(true);
        compareDialog.showSideBySide();
        verifyDifferenceInCells(compareDialog, LIMIT, 3, 2, "100", "250");

        compareDialog.backToFilePicking();
        compareDialog.setShowFormattingChanges(true);
        compareWithBase(compareDialog, FORMATTING_AND_VALUE);
        compareDialog.openTreeNode("Rules");
        assertThat(compareDialog.getTreeItemStatus(RATE))
                .as("With 'Formatting changes' the table that differs in formatting only is listed as changed")
                .isEqualTo(CHANGED);
        compareDialog.clickTreeNode(RATE);
        assertThat(compareDialog.isMarkedAsFormattingChanged())
                .as("The table that differs in formatting only is marked 'Formatting changed'")
                .isTrue();
        assertThat(compareDialog.isFramedAsFormattingChanged())
                .as("The table that differs in formatting only is framed with a dashed line")
                .isTrue();
        compareDialog.clickTreeNode(LIMIT);
        compareDialog.waitForCellReading("250");
        assertThat(compareDialog.isMarkedAsFormattingChanged())
                .as("With 'Formatting changes' a table changed in values and formatting is marked 'Formatting changed'")
                .isTrue();

        compareDialog.backToFilePicking();
        compareDialog.setShowFormattingChanges(false);
        compareDialog.setShowEqualElements(true);
        compareWithBase(compareDialog, FORMATTING_AND_VALUE);
        compareDialog.openTreeNode("Rules");
        assertThat(compareDialog.getTreeItemStatus(RATE))
                .as("With 'Show equal elements' the table that differs in formatting only is listed as equal")
                .isEqualTo("Equal");
        compareDialog.clickTreeNode(RATE);
        assertThat(compareDialog.isMarkedAsFormattingChanged())
                .as("A table listed as equal is not marked 'Formatting changed'")
                .isFalse();

        compareDialog.backToFilePicking();
        compareDialog.setShowEqualElements(false);
        compareWithBase(compareDialog, FORMATTING_ONLY);
        assertThat(compareDialog.getOnlyFormattingNotice())
                .as("When only the formatting differs the list of elements says so")
                .startsWith("Only the formatting differs");
        assertThat(compareDialog.isTreeItemPresent(RATE))
                .as("The table that differs in formatting only is not listed before it is asked for")
                .isFalse();
        compareDialog.clickShowOnlyFormatting();
        compareDialog.openTreeNode("Rules");
        assertThat(compareDialog.getTreeItemStatus(RATE))
                .as("'Show' lists the table that differs in formatting only as changed")
                .isEqualTo(CHANGED);
        compareDialog.clickTreeNode(RATE);
        assertThat(compareDialog.isMarkedAsFormattingChanged())
                .as("The table listed by 'Show' is marked 'Formatting changed'")
                .isTrue();
        compareDialog.backToFilePicking();
        assertThat(compareDialog.isFormattingChangesShown())
                .as("'Show' selects 'Formatting changes'")
                .isTrue();
        compareDialog.close();

        RepositoryPage repositoryPage = editorPage.getTabSwitcherComponent()
                .selectTab(TabSwitcherComponent.TabName.REPOSITORY);
        ProjectDetailPage projectDetail = repositoryPage.openProjectDetail(projectName);
        projectDetail.updateFile(FORMATTING_BASE, TestDataUtil.getFilePathFromResources(FORMATTING_AND_VALUE));
        projectDetail.waitForStatus("In Editing");

        CompareGitRevisionsDialogComponent revisionsDialog = projectDetail.openRevisionCompare();
        revisionsDialog.openChangedFile(FORMATTING_BASE);
        assertThat(revisionsDialog.isFormattingChangesOffered())
                .as("'Formatting changes' heads the list of elements in the comparison of revisions")
                .isTrue();
        revisionsDialog.openTreeNode("Rules");
        assertThat(revisionsDialog.isTreeItemPresent(LIMIT))
                .as("The comparison of revisions lists the table whose value changed")
                .isTrue();
        assertThat(revisionsDialog.isTreeItemPresent(RATE))
                .as("The comparison of revisions leaves out the table that differs in formatting only by default")
                .isFalse();
        revisionsDialog.setShowFormattingChanges(true);
        revisionsDialog.openTreeNode("Rules");
        assertThat(revisionsDialog.getTreeItemStatus(RATE))
                .as("With 'Formatting changes' the comparison of revisions lists the table that differs in formatting only")
                .isEqualTo(CHANGED);
        revisionsDialog.clickTreeNode(RATE);
        assertThat(revisionsDialog.isMarkedAsFormattingChanged())
                .as("The comparison of revisions marks the table 'Formatting changed'")
                .isTrue();
        assertThat(revisionsDialog.isFramedAsFormattingChanged())
                .as("The comparison of revisions frames the table with a dashed line")
                .isTrue();
        revisionsDialog.close();
    }

    private static void compareFiles(CompareExcelFilesDialogComponent dialog, String first, String second) {
        dialog.compare(TestDataUtil.getFilePathFromResources(first), TestDataUtil.getFilePathFromResources(second));
    }

    private void compareWithBase(CompareExcelFilesDialogComponent dialog, String secondFile) {
        dialog.uploadFile(TestDataUtil.getFilePathFromResources(FORMATTING_BASE));
        dialog.uploadFile(TestDataUtil.getFilePathFromResources(secondFile));
        dialog.clickCompareExcel();
    }

    private void verifyDifferenceInCells(CompareExcelFilesDialogComponent dialog,
                                         String nodeName, int row, int col,
                                         String expectedValue1, String expectedValue2) {
        dialog.clickTreeNode(nodeName);
        dialog.showSideBySide();
        assertThat(dialog.isFirstFragmentPresent()).as(nodeName + " should have first fragment").isTrue();
        assertThat(dialog.isSecondFragmentPresent()).as(nodeName + " should have second fragment").isTrue();
        assertThat(dialog.getCellContent(1, row, col))
                .as(nodeName + " cell[" + row + "," + col + "] in first file")
                .isEqualTo(expectedValue1);
        assertThat(dialog.getCellContent(2, row, col))
                .as(nodeName + " cell[" + row + "," + col + "] in second file")
                .isEqualTo(expectedValue2);
        assertThat(dialog.isCellFramed(1, row, col))
                .as(nodeName + " cell[" + row + "," + col + "] is framed as changed in the first file")
                .isTrue();
        assertThat(dialog.isCellFramed(2, row, col))
                .as(nodeName + " cell[" + row + "," + col + "] is framed as changed in the second file")
                .isTrue();
    }
}
