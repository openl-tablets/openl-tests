package tests.ui.webstudio.rules_editor;

import configuration.annotations.AppContainerConfig;
import configuration.annotations.Description;
import configuration.annotations.TestCaseId;
import configuration.appcontainer.AppContainerStartParameters;
import configuration.driver.DriverPool;
import domain.serviceclasses.constants.User;
import domain.ui.webstudio.components.common.TableComponent;
import domain.ui.webstudio.components.editortabcomponents.EditorMainContentProblemsPanelComponent;
import domain.ui.webstudio.components.editortabcomponents.ProblemsPanelComponent;
import domain.ui.webstudio.components.editortabcomponents.leftmenu.EditorLeftRulesTreeComponent;
import domain.ui.webstudio.pages.mainpages.EditorPage;
import helpers.service.WorkflowService;
import helpers.utils.WaitUtil;
import org.testng.annotations.Test;
import tests.BaseTest;

import java.util.List;
import java.util.function.Supplier;

import static domain.ui.webstudio.components.editortabcomponents.leftmenu.TableTypeFolders.DATATYPE;
import static org.assertj.core.api.Assertions.assertThat;

public class TestDatatypeUsageInfoMessagesUi extends BaseTest {

    private static final String ARCHIVE = "EPBDS-17338-info-only.zip";
    private static final String MODEL = "Model";
    private static final String POLICY = "Policy";
    private static final String AGENT_CODE = "agentCode";
    private static final String STICKER = "sticker";
    private static final String UNUSED_AGENT_CODE =
            "Field 'agentCode' of datatype 'Policy' is not used in the current project.";
    private static final String UNUSED_STICKER =
            "Field 'sticker' of datatype 'Policy' is not used in the current project.";
    private static final String PAGE_MARK = "aqaPageNotReloaded";
    private static final int NAME_COLUMN = 2;
    private static final long SETTLE_MS = 60_000;
    private static final long POLL_MS = 500;

    private record Shown(int errors, int warnings, int infos, List<String> messages, List<String> marked) {
        Shown {
            messages = messages.stream().sorted().toList();
            marked = marked.stream().sorted().toList();
        }
    }

    @Test
    @TestCaseId("EPBDS-17338")
    @Description("EPBDS-17338: the Problems block of a Datatype table and the Problems panel of the project count the "
            + "information messages about the fields no table uses, tell no error or warning for them, and mark the name "
            + "of each field; after a row of the table is removed and saved, both tell only the remaining field, on the "
            + "cell its name moved to, without a refresh of the page.")
    @AppContainerConfig(startParams = AppContainerStartParameters.DEFAULT_STUDIO_PARAMS)
    public void testInfoMessagesAboutUnusedFieldsFollowARemovedRow() {
        String projectName = WorkflowService.loginCreateProjectFromZip(User.ADMIN, ARCHIVE);
        EditorPage editorPage = new EditorPage();
        editorPage.getEditorLeftProjectModuleSelectorComponent().selectModule(projectName, MODEL);
        editorPage.getEditorLeftRulesTreeComponent()
                .setViewFilter(EditorLeftRulesTreeComponent.FilterOptions.BY_TYPE)
                .expandFolderInTree(DATATYPE)
                .selectItemInFolder(DATATYPE, POLICY);
        EditorMainContentProblemsPanelComponent tableProblems = editorPage.getEditorMainContentProblemsPanelComponent();
        ProblemsPanelComponent projectProblems = editorPage.getProblemsPanelComponent();

        Shown table = awaitShown(() -> tableShows(tableProblems),
                new Shown(0, 0, 2, List.of(UNUSED_AGENT_CODE, UNUSED_STICKER), List.of(AGENT_CODE, STICKER)),
                "Waiting for the Problems block of Policy to tell the two unused fields");
        assertThat(table.infos()).as("The Problems block of Policy counts two information messages").isEqualTo(2);
        assertThat(table.errors()).as("The Problems block of Policy tells no error").isZero();
        assertThat(table.warnings()).as("The Problems block of Policy tells no warning").isZero();
        assertThat(table.messages()).as("Each field no table uses is told once, the used field state is not")
                .containsExactlyInAnyOrder(UNUSED_AGENT_CODE, UNUSED_STICKER);
        assertThat(table.marked()).as("Each message marks the name of its field in its cell")
                .containsExactlyInAnyOrder(AGENT_CODE, STICKER);

        Shown project = awaitShown(() -> panelShows(projectProblems),
                new Shown(0, 0, 2, List.of(UNUSED_AGENT_CODE, UNUSED_STICKER), List.of()),
                "Waiting for the Problems panel of the project to tell the two unused fields");
        assertThat(project.infos()).as("The Problems panel of the project counts two information messages")
                .isEqualTo(2);
        assertThat(project.errors()).as("The Problems panel of the project tells no error").isZero();
        assertThat(project.warnings()).as("The Problems panel of the project tells no warning").isZero();
        assertThat(project.messages()).as("The Problems panel of the project lists both information messages")
                .containsExactlyInAnyOrder(UNUSED_AGENT_CODE, UNUSED_STICKER);

        DriverPool.getPage().evaluate("mark => { window[mark] = true; }", PAGE_MARK);
        editorPage.getEditorToolbarPanelComponent().getEditTableBtn().click();
        TableComponent policy = editorPage.getCenterTable();
        policy.clickCell(policy.getRowIndexHolding(AGENT_CODE), NAME_COLUMN);
        editorPage.getEditorTableActionsPanelComponent().clickRemoveRow();
        editorPage.getEditorTableActionsPanelComponent().clickSaveChanges();

        Shown tableAfter = awaitShown(() -> tableShows(tableProblems),
                new Shown(0, 0, 1, List.of(UNUSED_STICKER), List.of(STICKER)),
                "Waiting for the Problems block of Policy to follow the removed row");
        assertThat(tableAfter.messages()).as("After agentCode is removed only sticker is told on Policy")
                .containsExactly(UNUSED_STICKER);
        assertThat(tableAfter.infos()).as("The Problems block of Policy counts one information message")
                .isEqualTo(1);
        assertThat(tableAfter.errors()).as("After the edit the Problems block of Policy tells no error").isZero();
        assertThat(tableAfter.warnings()).as("After the edit the Problems block of Policy tells no warning").isZero();
        assertThat(tableAfter.marked()).as("The message about sticker marks the cell its name moved to")
                .containsExactly(STICKER);

        Shown projectAfter = awaitShown(() -> panelShows(projectProblems),
                new Shown(0, 0, 1, List.of(UNUSED_STICKER), List.of()),
                "Waiting for the Problems panel of the project to follow the removed row");
        assertThat(projectAfter.messages()).as("After agentCode is removed the Problems panel lists only sticker")
                .containsExactly(UNUSED_STICKER);
        assertThat(projectAfter.infos()).as("The Problems panel of the project counts one information message")
                .isEqualTo(1);
        assertThat(projectAfter.errors()).as("After the edit the Problems panel of the project tells no error")
                .isZero();
        assertThat(projectAfter.warnings()).as("After the edit the Problems panel of the project tells no warning")
                .isZero();
        assertThat(DriverPool.getPage().evaluate("mark => window[mark] === true", PAGE_MARK))
                .as("The messages follow the removed row without a refresh of the page").isEqualTo(true);

        projectProblems.selectProblemByText(UNUSED_STICKER);
        WaitUtil.waitForCondition(() -> List.of(STICKER).equals(editorPage.getCenterTable().getRaisedCellTexts()),
                SETTLE_MS, POLL_MS, "Waiting for the message about sticker to mark its cell");
        assertThat(editorPage.getCenterTable().getRaisedCellTexts())
                .as("The message about sticker marks the cell holding the name sticker")
                .containsExactly(STICKER);
    }

    private static Shown tableShows(EditorMainContentProblemsPanelComponent block) {
        return new Shown(block.getErrorsCount(), block.getWarningsCount(), block.getInfosCount(),
                block.getInfoMessages(), block.getMarkedParts());
    }

    private static Shown panelShows(ProblemsPanelComponent panel) {
        return new Shown(panel.getErrorsCount(), panel.getWarningsCount(), panel.getInfosCount(),
                panel.getAllInfos(), List.of());
    }

    private static Shown awaitShown(Supplier<Shown> read, Shown expected, String waitingFor) {
        Shown[] last = {null};
        WaitUtil.waitForCondition(() -> {
            try {
                last[0] = read.get();
            } catch (RuntimeException beingRedrawn) {
                return false;
            }
            return expected.equals(last[0]);
        }, SETTLE_MS, POLL_MS, waitingFor);
        return last[0] != null ? last[0] : read.get();
    }
}
