package tests.ui.webstudio.git;

import configuration.annotations.AppContainerConfig;
import configuration.annotations.Description;
import configuration.annotations.TestCaseId;
import configuration.appcontainer.AppContainerStartParameters;
import configuration.driver.DriverPool;
import domain.serviceclasses.constants.User;
import domain.ui.webstudio.components.common.TabSwitcherComponent;
import domain.ui.webstudio.components.repositorytabcomponents.SyncUpdatesDialogComponent;
import domain.ui.webstudio.pages.mainpages.ProjectDetailPage;
import domain.ui.webstudio.pages.mainpages.RepositoryPage;
import helpers.service.GitContainerService;
import helpers.service.GitRemote;
import helpers.service.LoginService;
import helpers.service.UserService;
import helpers.utils.TestDataUtil;
import org.testng.annotations.Test;
import tests.BaseTest;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

public class TestMergeRefusedByGitServerUi extends BaseTest {

    private static final String GIT_CONTAINER_ALIAS = "git-protected-master";
    private static final String MASTER = "master";
    private static final String BRANCH = "MyBranch";
    private static final String PROJECT = "Empty Project";
    private static final String MASTER_FILE = "Main.xlsx";
    private static final String FIRST_CHANGE = "TestMergeBranchesNoConflicts_Module5.xlsx";
    private static final String SECOND_CHANGE = "TestMergeBranchesNoConflicts_Module6.xlsx";
    private static final String REFUSED_BY_SERVER = "Remote git server rejected your commit";
    private static final String PROTECTED_MASTER = "Not allowed to push to protected branch " + MASTER;

    private GitContainerService gitContainer;
    private GitRemote gitRemote;

    @Override
    protected void startAuxiliaryContainers() {
        gitContainer = new GitContainerService(GIT_CONTAINER_ALIAS).withProtectedBranch(MASTER);
        gitContainer.start();
        gitRemote = gitContainer.asRemote();
    }

    @Override
    protected void stopAuxiliaryContainers() {
        if (gitContainer != null) {
            gitContainer.stop();
            gitContainer = null;
        }
        gitRemote = null;
    }

    @Override
    protected Map<String, String> additionalContainerConfig() {
        return Map.of(
                "repository.design.uri", gitContainer.getInNetworkUrl(),
                "repository.design.login", gitRemote.login(),
                "repository.design.password", gitRemote.password()
        );
    }

    @Test
    @TestCaseId({"EPBDS-9807", "EPBDS-9671"})
    @Description("A branch sent to a master that the Git server protects is refused: the Sync dialog shows the refusal "
            + "of the server; the next change of the branch is still offered to send and is refused too, "
            + "and the project in master in OpenL Studio gets none of the changes of the branch")
    @AppContainerConfig(startParams = AppContainerStartParameters.STUDIO_GIT)
    public void testMergeIntoBranchProtectedByGitServerIsRefused() {
        RepositoryPage repositoryPage = new LoginService(DriverPool.getPage()).login(UserService.getUser(User.ADMIN))
                .getTabSwitcherComponent().selectTab(TabSwitcherComponent.TabName.REPOSITORY);
        repositoryPage.openProjectsList().openProject(PROJECT);
        repositoryPage.openProjectsList().openProjectDetail(PROJECT).createBranch(BRANCH, true);
        addChange(repositoryPage, FIRST_CHANGE, "the first change");
        assertSendIsRefused(repositoryPage, "the first change");

        addChange(repositoryPage, SECOND_CHANGE, "the second change");
        assertSendIsRefused(repositoryPage, "the second change");

        ProjectDetailPage detail = repositoryPage.openProjectsList().openProjectDetail(PROJECT).switchBranch(MASTER);
        assertThat(detail.getListedFilePaths())
                .as("The project in master in OpenL Studio has none of the changes of the refused branch")
                .contains(MASTER_FILE)
                .doesNotContain(FIRST_CHANGE, SECOND_CHANGE);
    }

    private void addChange(RepositoryPage repositoryPage, String fileName, String change) {
        repositoryPage.openProjectsList().openProjectDetail(PROJECT)
                .uploadFile(TestDataUtil.getFilePathFromResources(fileName));
        repositoryPage.openProjectsList().saveProject(PROJECT, BRANCH + ": add " + change);
    }

    private void assertSendIsRefused(RepositoryPage repositoryPage, String change) {
        SyncUpdatesDialogComponent syncDialog = repositoryPage.openProjectsList().openProjectDetail(PROJECT)
                .openMergeDialog(MASTER);
        assertThat(syncDialog.isSendEnabled())
                .as("The branch is offered to send %s, as master has none of the changes of the branch", change)
                .isTrue();
        syncDialog.clickSend();
        assertThat(syncDialog.waitForErrorMessage())
                .as("The Sync dialog tells that the Git server refused %s, as master is protected", change)
                .contains(REFUSED_BY_SERVER)
                .contains(PROTECTED_MASTER);
        syncDialog.close();
    }
}
