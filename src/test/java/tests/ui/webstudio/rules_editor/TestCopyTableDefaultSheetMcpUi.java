package tests.ui.webstudio.rules_editor;

import configuration.annotations.AppContainerConfig;
import configuration.annotations.Description;
import configuration.annotations.TestCaseId;
import configuration.appcontainer.AppContainerStartParameters;
import domain.api.StudioMcpMethod;
import domain.serviceclasses.constants.User;
import domain.ui.webstudio.components.editortabcomponents.leftmenu.EditorLeftRulesTreeComponent;
import domain.ui.webstudio.pages.mainpages.EditorPage;
import domain.ui.webstudio.pages.mainpages.ProjectDetailPage;
import domain.ui.webstudio.pages.mainpages.RepositoryPage;
import helpers.service.WorkflowService;
import org.testng.annotations.Test;
import tests.BaseTest;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

public class TestCopyTableDefaultSheetMcpUi extends BaseTest {

    private static final String ARCHIVE = "CopyTableDefaultSheet.zip";
    private static final String TOKEN_NAME = "aqa-copy-table";
    private static final String SOURCE_MODULE = "Rates";
    private static final String OTHER_MODULE = "Discounts";
    private static final String SOURCE_TABLE = "planRate";
    private static final String COPY_IN_SOURCE_MODULE = "planRateNext";
    private static final String COPY_IN_OTHER_MODULE = "planRateDiscounted";

    @Test
    @TestCaseId({"IPBQA-33109", "EPBDS-17335"})
    @Description("EPBDS-17335: openl_copy_table of the MCP server built into OpenL Studio, called without a sheet name, "
            + "puts a copy into the module of its source on the sheet of the source table and adds no sheet, and puts "
            + "a copy into another module on a new sheet named after the copy.")
    @AppContainerConfig(startParams = AppContainerStartParameters.DEFAULT_STUDIO_PARAMS)
    public void copyWithoutSheetNameLandsOnSourceSheetInItsOwnModuleOnly() {
        String projectName = WorkflowService.loginCreateProjectFromZip(User.ADMIN, ARCHIVE);
        ProjectDetailPage projectDetail = new RepositoryPage().openProjectDetail(projectName);
        String projectId = projectDetail.getProjectId();
        String token = projectDetail.openUserMenu()
                .navigateToPersonalAccessTokens()
                .createToken(TOKEN_NAME, "No expiration");

        StudioMcpMethod mcp = new StudioMcpMethod();
        copyWithoutSheetName(mcp, token, projectId, SOURCE_MODULE, COPY_IN_SOURCE_MODULE);
        copyWithoutSheetName(mcp, token, projectId, OTHER_MODULE, COPY_IN_OTHER_MODULE);

        EditorLeftRulesTreeComponent sourceModuleTree = openSheetsOfModule(projectName, SOURCE_MODULE);
        assertThat(sourceModuleTree.getFoldersVisible())
                .as("A copy into the module of its source adds no sheet to the module")
                .containsExactly("Overview", "Rates", "Notes");
        assertThat(sourceModuleTree.getTablesOfFolder("Rates"))
                .as("A copy into the module of its source stands on the sheet of the source table")
                .containsExactly(SOURCE_TABLE, COPY_IN_SOURCE_MODULE);
        assertThat(sourceModuleTree.getTablesOfFolder("Notes"))
                .as("A copy into the module of its source does not land on the last sheet of the module")
                .containsExactly("planNote");

        EditorLeftRulesTreeComponent otherModuleTree = openSheetsOfModule(projectName, OTHER_MODULE);
        assertThat(otherModuleTree.getFoldersVisible())
                .as("A copy into another module lands on a new sheet named after the copy")
                .containsExactly("Discounts", COPY_IN_OTHER_MODULE);
        assertThat(otherModuleTree.getTablesOfFolder(COPY_IN_OTHER_MODULE))
                .as("The sheet named after the copy holds the copy")
                .containsExactly(COPY_IN_OTHER_MODULE);
    }

    private static void copyWithoutSheetName(StudioMcpMethod mcp, String token, String projectId, String module,
                                             String copyName) {
        mcp.callTool(token, "openl_copy_table", Map.of(
                "projectId", projectId,
                "tableId", SOURCE_TABLE,
                "module", module,
                "name", copyName));
    }

    private static EditorLeftRulesTreeComponent openSheetsOfModule(String projectName, String module) {
        EditorPage editorPage = new EditorPage();
        editorPage.getEditorLeftProjectModuleSelectorComponent().selectModule(projectName, module);
        editorPage.getProblemsPanelComponent().checkNoProblems();
        return editorPage.getEditorLeftRulesTreeComponent()
                .setViewFilter(EditorLeftRulesTreeComponent.FilterOptions.BY_EXCEL_SHEET);
    }
}
