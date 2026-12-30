package tests.ui.webstudio.rules_editor;

import configuration.annotations.AppContainerConfig;
import configuration.annotations.Description;
import configuration.annotations.TestCaseId;
import configuration.appcontainer.AppContainerStartParameters;
import configuration.core.ui.WebElement;
import domain.serviceclasses.constants.User;
import domain.ui.webstudio.components.common.TableComponent;
import domain.ui.webstudio.components.common.TableComponent.CellCheckBox;
import domain.ui.webstudio.components.editortabcomponents.leftmenu.EditorLeftRulesTreeComponent;
import domain.ui.webstudio.components.editortabcomponents.toolbar.IRunMenu;
import domain.ui.webstudio.pages.mainpages.EditorPage;
import helpers.service.WorkflowService;
import org.testng.annotations.Test;
import tests.BaseTest;

import java.util.List;

import static domain.ui.webstudio.components.common.TableComponent.CellCheckBox.CLEARED;
import static domain.ui.webstudio.components.common.TableComponent.CellCheckBox.PARTLY_SELECTED;
import static domain.ui.webstudio.components.common.TableComponent.CellCheckBox.SELECTED;
import static domain.ui.webstudio.components.editortabcomponents.leftmenu.TableTypeFolders.DATA;
import static domain.ui.webstudio.components.editortabcomponents.leftmenu.TableTypeFolders.DECISION;
import static domain.ui.webstudio.components.editortabcomponents.leftmenu.TableTypeFolders.TEST;
import static org.assertj.core.api.Assertions.assertThat;

public class TestCellValuesUi extends BaseTest {

    private static final String BIG_INTEGER_WORKBOOK = "BigIntegerValues.xlsx";
    private static final String BIG_INTEGER_MODULE = "BigIntegerValues";
    private static final String AS_WRITTEN_WORKBOOK = "CellValuesAsWritten.xlsx";
    private static final String AS_WRITTEN_MODULE = "CellValuesAsWritten";
    private static final String BEYOND_INT = "2147483648";
    private static final String VOCABULARY_WORKBOOK = "VocabularFail.xlsx";
    private static final String VOCABULARY_MODULE = "VocabularFail";
    private static final String BOOLEAN_WORKBOOK = "BooleanCells.xlsx";
    private static final String BOOLEAN_MODULE = "BooleanCells";
    private static final String PRIORITY_FORMULA = "= urgent";

    @Test
    @TestCaseId({"EPBDS-8391", "EPBDS-8392"})
    @Description("EPBDS-8391: a number beyond the int range, 2147483648, is stored in a BigInteger field of a Data table "
            + "and in a Test table of a rule taking a BigInteger: the module compiles without errors and both tables show "
            + "2147483648. EPBDS-8392: the rule myBigInteger run with bigValue=2147483648 returns value2, the result of "
            + "the row holding that number.")
    @AppContainerConfig(startParams = AppContainerStartParameters.DEFAULT_STUDIO_PARAMS)
    public void numberBeyondTheIntRangeIsStoredAndMatchedAsBigInteger() {
        String projectName = WorkflowService.loginCreateProjectFromExcelFile(User.ADMIN, BIG_INTEGER_WORKBOOK);
        EditorPage editorPage = new EditorPage();
        editorPage.getEditorLeftProjectModuleSelectorComponent().selectModule(projectName, BIG_INTEGER_MODULE);
        editorPage.getProblemsPanelComponent().checkNoProblems();

        selectTable(editorPage, DATA, "holders");
        assertThat(editorPage.getCenterTable().getCellText(4, 1))
                .as("EPBDS-8391: the Data table must show the BigInteger field as written, with no parse error")
                .isEqualTo(BEYOND_INT);

        selectTable(editorPage, TEST, "myBigInteger_Test");
        TableComponent testTable = editorPage.getCenterTable();
        assertThat(testTable.getCellText(4, 1))
                .as("EPBDS-8391: the Test table must show the BigInteger argument as written, with no parse error")
                .isEqualTo(BEYOND_INT);
        editorPage.getProblemsPanelComponent().checkNoProblems();

        selectTable(editorPage, DECISION, "myBigInteger");
        IRunMenu run = editorPage.getEditorToolbarPanelComponent().clickRun();
        run.writeFieldValue("bigValue", BEYOND_INT);
        run.clickRunInsideMenu();
        assertThat(editorPage.getTestResultValidationComponent().getUnfoldedRunCellText("Result"))
                .as("EPBDS-8392: the row holding %s must be the one the rule runs, not the first or the last row", BEYOND_INT)
                .isEqualTo("\"value2\"");
    }

    @Test
    @TestCaseId({"EPBDS-16759", "EPBDS-16640"})
    @Description("EPBDS-16759: the Band table, whose Double cells the workbook stores as 1.1500000000000001 and "
            + "1.4500000000000002, shows 1.15 and 1.45 as Excel does. EPBDS-16640: a Double cell holding 1abc, a Date cell "
            + "holding 12/31/2024 and later and an Integer[] cell holding 1,2abc,3 show that text as written, beside the "
            + "message about each, not a number or a date read out of the front of it.")
    @AppContainerConfig(startParams = AppContainerStartParameters.DEFAULT_STUDIO_PARAMS)
    public void tableShowsTheCellValuesAsTheWorkbookHoldsThem() {
        String projectName = WorkflowService.loginCreateProjectFromExcelFile(User.ADMIN, AS_WRITTEN_WORKBOOK);
        EditorPage editorPage = new EditorPage();
        editorPage.getEditorLeftProjectModuleSelectorComponent().selectModule(projectName, AS_WRITTEN_MODULE);

        selectTable(editorPage, DECISION, "Band");
        TableComponent band = editorPage.getCenterTable();
        assertThat(band.getCellText(3, 1))
                .as("EPBDS-16759: 1.1500000000000001 of the workbook must be shown as Excel shows it")
                .isEqualTo("1.15");
        assertThat(band.getCellText(4, 1))
                .as("EPBDS-16759: 1.4500000000000002 of the workbook must be shown as Excel shows it")
                .isEqualTo("1.45");

        assertShownAsWritten(editorPage, "Score", 4, 2, "1abc", "Cannot parse cell value '1abc'");
        assertShownAsWritten(editorPage, "DueDate", 3, 2, "12/31/2024 and later",
                "Cannot parse cell value '12/31/2024 and later'");
        assertShownAsWritten(editorPage, "Codes", 3, 2, "1,2abc,3", "Cannot parse cell value '2abc'");
    }

    @Test
    @TestCaseId("EPBDS-17245")
    @Description("EPBDS-17245: the cells -3, 3 and 4 of the RiskGroup column riskOfWorkWithCorporate, in a table that "
            + "does not compile, open the list of RiskGroup values and not a number field.")
    @AppContainerConfig(startParams = AppContainerStartParameters.DEFAULT_STUDIO_PARAMS)
    public void everyCellOfAVocabularyColumnOpensTheListOfItsValues() {
        String projectName = WorkflowService.loginCreateProjectFromExcelFile(User.ADMIN, VOCABULARY_WORKBOOK);
        EditorPage editorPage = new EditorPage();
        editorPage.getEditorLeftProjectModuleSelectorComponent().selectModule(projectName, VOCABULARY_MODULE);
        selectTable(editorPage, DECISION, "CorporateRating");
        editorPage.getEditorToolbarPanelComponent().getEditTableBtn().click();
        TableComponent table = editorPage.getCenterTable();

        String[][] cells = {{"4", "-3"}, {"7", "3"}, {"8", "4"}};
        for (String[] cell : cells) {
            int row = table.getRowIndexHolding(cell[0], cell[1]);
            WebElement editor = table.openCellEditor(row, 2);
            assertThat(editor.getAttribute("class"))
                    .as("EPBDS-17245: the cell %s of the RiskGroup column must be edited with the list of RiskGroup "
                            + "values", cell[1])
                    .contains("ant-select");
            editor.press("Escape");
        }
    }

    @Test
    @TestCaseId({"IPBQA-33111", "EPBDS-2254"})
    @Description("EPBDS-2254: an empty Boolean condition of a SmartRules table opens as a partly selected check box, and "
            + "clicks bring it to true, to false and back to empty. A condition emptied after it held true is saved empty, "
            + "and its rule then matches both true and false. In a Rules table an emptied condition matches any value, and an "
            + "emptied return is skipped, so the next matching rule gives the result.")
    @AppContainerConfig(startParams = AppContainerStartParameters.DEFAULT_STUDIO_PARAMS)
    public void emptiedBooleanConditionMatchesAnyValueAndEmptiedReturnIsSkipped() {
        EditorPage editorPage = openBooleanCells();

        selectTable(editorPage, DECISION, "Discount");
        assertThat(runWith(editorPage, "member", "false"))
                .as("Before the edit the rule of members must not match false")
                .isEqualTo("\"Standard\"");
        TableComponent discount = editorPage.getCenterTable();
        WebElement checkBox = discount.openCellEditor(4, 1);
        assertThat(discount.getOpenCheckBox())
                .as("An empty Boolean condition must open as a partly selected check box")
                .isEqualTo(PARTLY_SELECTED);
        for (CellCheckBox next : List.of(SELECTED, CLEARED, PARTLY_SELECTED)) {
            checkBox.click();
            assertThat(discount.getOpenCheckBox())
                    .as("A click must bring the check box from empty to true, to false and back to empty")
                    .isEqualTo(next);
        }
        discount.keepEditedText();

        checkBox = discount.openCellEditor(3, 1);
        assertThat(discount.getOpenCheckBox())
                .as("A Boolean condition holding true must open as a selected check box")
                .isEqualTo(SELECTED);
        checkBox.click();
        checkBox.click();
        discount.keepEditedText();
        editorPage.getEditorTableActionsPanelComponent().clickSaveChanges();
        reloadAndSelectDecision(editorPage, "Discount");
        assertSavedEmpty(editorPage, "the condition of Discount emptied by clicks", 3, 1);
        for (String member : List.of("false", "true")) {
            assertThat(runWith(editorPage, "member", member))
                    .as("A rule whose Boolean condition is emptied must match %s", member)
                    .isEqualTo("\"Gold\"");
        }

        selectTable(editorPage, DECISION, "Approval");
        assertThat(runWith(editorPage, "vip", "true"))
                .as("Before the edit the first rule of Approval must give its own result")
                .isEqualTo("true");
        BooleanCell condition = new BooleanCell("the condition of the Rules table", DECISION, "Approval", 7, 1, CLEARED,
                "Backspace");
        BooleanCell returned = new BooleanCell("the return of the Rules table", DECISION, "Approval", 6, 2, SELECTED,
                "Delete");
        emptyCell(editorPage, condition);
        emptyCell(editorPage, returned);
        reloadAndSelectDecision(editorPage, "Approval");
        assertSavedEmpty(editorPage, condition.area(), condition.row(), condition.column());
        assertSavedEmpty(editorPage, returned.area(), returned.row(), returned.column());
        assertThat(runWith(editorPage, "vip", "true"))
                .as("The rule with the emptied return must be skipped, and the rule with the emptied condition must match")
                .isEqualTo("false");
    }

    @Test
    @TestCaseId({"IPBQA-33111", "EPBDS-2254"})
    @Description("EPBDS-2254: a Boolean cell is a check box that Delete or Backspace empties, and it is saved empty, in "
            + "the condition titled true of a SmartRules table, in the columns of a SmartRules table defined by external "
            + "Conditions and Returns, in a Data table, and in the input and the expected result of a Test table.")
    @AppContainerConfig(startParams = AppContainerStartParameters.DEFAULT_STUDIO_PARAMS)
    public void booleanCellIsEmptiedInEveryKindOfTable() {
        EditorPage editorPage = openBooleanCells();
        List<BooleanCell> cells = List.of(
                new BooleanCell("the condition titled true", DECISION, "Priority", 3, 1, CLEARED, "Delete"),
                new BooleanCell("the external condition", DECISION, "Refund", 3, 1, SELECTED, "Backspace"),
                new BooleanCell("the external return", DECISION, "Refund", 4, 2, CLEARED, "Delete"),
                new BooleanCell("the field of the Data table", DATA, "customers", 5, 2, CLEARED, "Backspace"),
                new BooleanCell("the input of the Test table", TEST, "ApprovalTest", 5, 1, CLEARED, "Delete"),
                new BooleanCell("the expected result of the Test table", TEST, "ApprovalTest", 4, 2, SELECTED, "Backspace"));

        for (BooleanCell cell : cells) {
            selectTable(editorPage, cell.folder(), cell.table());
            emptyCell(editorPage, cell);
        }

        editorPage.reloadPage();
        for (BooleanCell cell : cells) {
            selectTable(editorPage, cell.folder(), cell.table());
            assertSavedEmpty(editorPage, cell.area(), cell.row(), cell.column());
        }
    }

    @Test
    @TestCaseId({"IPBQA-33111", "EPBDS-2254"})
    @Description("EPBDS-2254: a Boolean condition cell is switched from its check box to Formula Editor, the formula "
            + "written there is saved, and the cell is switched back to True/False and saved empty.")
    @AppContainerConfig(startParams = AppContainerStartParameters.DEFAULT_STUDIO_PARAMS)
    public void booleanCellIsSwitchedToFormulaEditorAndBack() {
        EditorPage editorPage = openBooleanCells();
        selectTable(editorPage, DECISION, "Priority");
        TableComponent priority = editorPage.getCenterTable();
        priority.openCellEditor(4, 1);
        assertThat(priority.getOpenCheckBox())
                .as("The Boolean cell must open as a check box before it is switched")
                .isEqualTo(SELECTED);
        priority.editCellIn(4, 1, "Formula Editor", PRIORITY_FORMULA);
        editorPage.getEditorTableActionsPanelComponent().clickSaveChanges();

        reloadAndSelectDecision(editorPage, "Priority");
        priority = editorPage.getCenterTable();
        assertThat(priority.getCellText(4, 1))
                .as("The formula written into the Boolean cell must be saved")
                .isEqualTo(PRIORITY_FORMULA);

        priority.openCellEditorIn(4, 1, "True/False").press("Delete");
        assertThat(priority.getOpenCheckBox())
                .as("The cell switched back to True/False must be a check box that Delete empties")
                .isEqualTo(PARTLY_SELECTED);
        priority.keepEditedText();
        editorPage.getEditorTableActionsPanelComponent().clickSaveChanges();
        reloadAndSelectDecision(editorPage, "Priority");
        assertSavedEmpty(editorPage, "the cell that held a formula", 4, 1);
    }

    private EditorPage openBooleanCells() {
        String projectName = WorkflowService.loginCreateProjectFromExcelFile(User.ADMIN, BOOLEAN_WORKBOOK);
        EditorPage editorPage = new EditorPage();
        editorPage.getEditorLeftProjectModuleSelectorComponent().selectModule(projectName, BOOLEAN_MODULE);
        return editorPage;
    }

    private String runWith(EditorPage editorPage, String parameter, String value) {
        editorPage.getEditorToolbarPanelComponent().clickRun()
                .chooseFieldValue(parameter, value)
                .clickRunInsideMenu();
        String result = editorPage.getTestResultValidationComponent().getUnfoldedRunCellText("Result");
        editorPage.getTestResultValidationComponent().closeResults();
        return result;
    }

    private void reloadAndSelectDecision(EditorPage editorPage, String table) {
        editorPage.reloadPage();
        selectTable(editorPage, DECISION, table);
    }

    private void emptyCell(EditorPage editorPage, BooleanCell cell) {
        TableComponent table = editorPage.getCenterTable();
        WebElement checkBox = table.openCellEditor(cell.row(), cell.column());
        assertThat(table.getOpenCheckBox())
                .as("The check box of %s must show the value the cell holds", cell.area())
                .isEqualTo(cell.held());
        checkBox.press(cell.key());
        assertThat(table.getOpenCheckBox())
                .as("%s must empty %s at once", cell.key(), cell.area())
                .isEqualTo(PARTLY_SELECTED);
        table.keepEditedText();
        editorPage.getEditorTableActionsPanelComponent().clickSaveChanges();
    }

    private void assertSavedEmpty(EditorPage editorPage, String area, int row, int column) {
        TableComponent table = editorPage.getCenterTable();
        assertThat(table.getCellText(row, column))
                .as("After a reload %s must be empty", area)
                .isEmpty();
        WebElement checkBox = table.openCellEditor(row, column);
        assertThat(table.getOpenCheckBox())
                .as("After a reload %s must open as a partly selected check box", area)
                .isEqualTo(PARTLY_SELECTED);
        checkBox.press("Escape");
        editorPage.getEditorTableActionsPanelComponent().closeTableEditor();
    }

    private void assertShownAsWritten(EditorPage editorPage, String tableName, int row, int column, String written,
                                      String message) {
        selectTable(editorPage, DECISION, tableName);
        assertThat(editorPage.getCenterTable().getCellText(row, column))
                .as("EPBDS-16640: the cell of %s must show the text %s as written, not a value read out of the front of it",
                        tableName, written)
                .isEqualTo(written);
        assertThat(editorPage.getProblemsPanelComponent().errorsSaying(message))
                .as("EPBDS-16640: the cell that shows %s is the one the engine refuses", written)
                .isNotEmpty();
    }

    private void selectTable(EditorPage editorPage, String folder, String table) {
        editorPage.getEditorLeftRulesTreeComponent()
                .setViewFilter(EditorLeftRulesTreeComponent.FilterOptions.BY_TYPE)
                .expandFolderInTree(folder)
                .selectItemInFolder(folder, table);
    }

    private record BooleanCell(String area, String folder, String table, int row, int column, CellCheckBox held,
                               String key) {
    }
}
