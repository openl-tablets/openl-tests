package tests.ui.webstudio.repository;

import configuration.annotations.AppContainerConfig;
import configuration.annotations.Description;
import configuration.annotations.TestCaseId;
import configuration.appcontainer.AppContainerStartParameters;
import domain.serviceclasses.constants.User;
import domain.ui.webstudio.components.common.SettingsMenuComponent;
import domain.ui.webstudio.components.repositorytabcomponents.SaveProjectDialogComponent;
import domain.ui.webstudio.pages.mainpages.ProjectDetailPage;
import domain.ui.webstudio.pages.mainpages.RepositoryPage;
import helpers.service.WorkflowService;
import org.testng.annotations.Test;
import tests.BaseTest;

import static org.assertj.core.api.Assertions.assertThat;

public class TestProjectKeptByItsFilesUi extends BaseTest {

    private static final String FIXTURE_ZIP = "ProjectKeptByItsFiles.zip";
    private static final String WORKBOOK = "Main.xlsx";
    private static final String WORKBOOK_PATH = "rules/Main.xlsx";
    private static final String DESCRIPTOR = "rules.xml";
    private static final String DELETE_ACTION = "Delete";
    private static final int SAVE_FAILURE_TIMEOUT_MS = 10_000;
    private static final String LAST_FILES_WARNING = "Deleting this leaves the project with no files. "
            + "A project cannot be left empty while deleting it is not permitted.";
    private static final String SAVE_REFUSAL = "Saving would delete the project: its files would no longer make it "
            + "a project, and deleting the project is not permitted. Restore the files or discard your changes.";

    @Test
    @TestCaseId("EPBDS-15618")
    @Description("With Permit creating and deleting projects cleared, deleting every file of an opened project warns "
            + "on the last file, saving the emptied project is refused and stores no revision, and closing the "
            + "project discarding the changes brings its files back (EPBDS-15618).")
    @AppContainerConfig(startParams = AppContainerStartParameters.DEFAULT_STUDIO_PARAMS)
    public void testEmptiedProjectIsNotSavedWhileDeletingProjectsIsForbidden() {
        String projectName = WorkflowService.loginCreateProjectFromZip(User.ADMIN, FIXTURE_ZIP);
        WorkflowService.setDetectProjectsByExcelFiles(User.ADMIN, true);
        RepositoryPage repositoryPage = new RepositoryPage();
        assertThat(repositoryPage.openProjectsList().getProjectActionLabels(projectName))
                .as("While deleting projects is permitted, the project offers Delete")
                .contains(DELETE_ACTION);
        WorkflowService.setAllowProjectCreateDelete(User.ADMIN, false);
        assertThat(repositoryPage.openUserMenu()
                .navigateToAdministration()
                .navigateToSecurityPage()
                .isAllowProjectCreateDeleteChecked())
                .as("Permit creating and deleting projects must stay cleared after Apply and the restart")
                .isFalse();
        new SettingsMenuComponent().set(SettingsMenuComponent.Setting.SHOW_HIDDEN_FILES, true);

        repositoryPage.openProjectsList();
        assertThat(repositoryPage.getProjectActionLabels(projectName))
                .as("With Permit creating and deleting projects cleared, the project offers no Delete")
                .doesNotContain(DELETE_ACTION);
        repositoryPage.openIfClosed(projectName);
        ProjectDetailPage card = repositoryPage.openProjectDetail(projectName);
        int revisions = card.getRevisionsCount();

        assertThat(card.deleteFileReadingWarning(WORKBOOK))
                .as("Deleting the workbook leaves rules.xml in the project, so the confirmation must not warn")
                .isEmpty();
        assertThat(card.deleteFileReadingWarning(DESCRIPTOR))
                .as("Deleting the last file must warn that the project cannot be left empty")
                .isEqualTo(LAST_FILES_WARNING);

        SaveProjectDialogComponent saveDialog = repositoryPage.openProjectsList().openSaveDialog(projectName);
        saveDialog.setComment("Delete every file of the project").clickSubmit();
        assertThat(saveDialog.waitForFailureMessage(SAVE_FAILURE_TIMEOUT_MS))
                .as("Saving a project left without its files must be refused while deleting projects is forbidden")
                .isEqualTo(SAVE_REFUSAL);
        saveDialog.cancel();

        repositoryPage.openProjectsList().closeProject(projectName);
        assertThat(repositoryPage.getAllVisibleProjectsInTable())
                .as("The project must stay in Design repository")
                .contains(projectName);
        card = repositoryPage.openProjectDetail(projectName);
        assertThat(card.getRevisionsCount())
                .as("The refused save must store no revision")
                .isEqualTo(revisions);
        assertThat(card.isFilePresent(DESCRIPTOR))
                .as("Closing the project discarding the changes must bring rules.xml back")
                .isTrue();
        assertThat(card.isFileListedAt(WORKBOOK_PATH))
                .as("Closing the project discarding the changes must bring the workbook back")
                .isTrue();
    }
}
