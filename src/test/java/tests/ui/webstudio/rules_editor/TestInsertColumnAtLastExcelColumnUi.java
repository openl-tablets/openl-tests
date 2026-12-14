package tests.ui.webstudio.rules_editor;

import configuration.annotations.AppContainerConfig;
import configuration.annotations.Description;
import configuration.annotations.TestCaseId;
import configuration.appcontainer.AppContainerStartParameters;
import domain.serviceclasses.constants.User;
import domain.ui.webstudio.components.common.TableComponent;
import domain.ui.webstudio.components.editortabcomponents.EditorTableActionsPanelComponent;
import domain.ui.webstudio.pages.mainpages.EditorPage;
import helpers.service.WorkflowService;
import org.testng.annotations.Test;
import tests.BaseTest;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

public class TestInsertColumnAtLastExcelColumnUi extends BaseTest {

    private static final String PROJECT_ZIP = "InsertColumnAtLastExcelColumn.zip";
    private static final String MODULE = "Main";
    private static final String SHEET = "Rules";
    private static final String TABLE = "ParameterByProduct";
    private static final List<String> HEADER = List.of("Product Id", "Code", "Parameter");
    private static final List<List<String>> ROWS = List.of(HEADER,
            List.of("P1", "A", "Alpha"),
            List.of("P2", "B", "Beta"));

    @Test
    @TestCaseId("EPBDS-8159")
    @Description("EPBDS-8159: a column inserted into a table whose header ends at the last Excel column XFD is "
            + "added on the page without an error, Save is refused with 'Failed to save the table' and the reason "
            + "'Invalid column index (16384)' instead of 'Internal server error', and after Discard the table "
            + "keeps its columns and rules.")
    @AppContainerConfig(startParams = AppContainerStartParameters.DEFAULT_STUDIO_PARAMS)
    public void columnInsertedAtLastExcelColumnIsRefusedOnSaveWithReason() {
        String projectName = WorkflowService.loginCreateProjectFromZip(User.ADMIN, PROJECT_ZIP);
        EditorPage editorPage = new EditorPage();
        editorPage.getEditorLeftProjectModuleSelectorComponent().selectModule(projectName, MODULE);

        TableComponent table = openTable(editorPage);
        int header = table.getRowIndexHolding(HEADER.toArray(String[]::new));
        int lastColumn = HEADER.size();

        editorPage.getEditorToolbarPanelComponent().getEditTableBtn().click();
        table.clickCell(header, lastColumn);
        EditorTableActionsPanelComponent actions = editorPage.getEditorTableActionsPanelComponent();
        actions.clickInsertColumnBefore();

        assertThat(table.getCellText(header, lastColumn + 1))
                .as("The column the insert was made before must move one column to the right")
                .isEqualTo(HEADER.getLast());
        assertThat(table.getRow(header).getCells())
                .as("Insert Column Before at the last Excel column must add the column on the page")
                .hasSize(lastColumn + 1);
        assertThat(editorPage.getShownErrors())
                .as("Insert Column Before at the last Excel column must not show an error")
                .isEmpty();

        table.editCell(header, lastColumn, "Note");
        assertThat(actions.clickSaveChangesAndReadRefusal())
                .as("Save of a column beyond the last Excel column must be refused with the reason")
                .contains("Invalid column index (16384).",
                        "Allowable column range for EXCEL2007 is (0..16383) or ('A'..'XFD')")
                .doesNotContain("Internal server error");

        actions.discardChanges();
        editorPage.reloadPage();
        table = openTable(editorPage);
        for (int offset = 0; offset < ROWS.size(); offset++) {
            assertThat(table.getRow(header + offset).getValue())
                    .as("After the refused Save is discarded, row " + (offset + 1) + " of the table from its header "
                            + "must stay unchanged")
                    .containsExactlyElementsOf(ROWS.get(offset));
        }
    }

    private TableComponent openTable(EditorPage editorPage) {
        editorPage.getEditorLeftRulesTreeComponent()
                .expandFolderInTree(SHEET)
                .selectItemInFolder(SHEET, TABLE);
        return editorPage.getCenterTable();
    }
}
