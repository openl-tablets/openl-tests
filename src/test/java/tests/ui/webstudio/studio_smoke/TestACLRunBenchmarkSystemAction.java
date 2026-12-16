package tests.ui.webstudio.studio_smoke;

import configuration.annotations.Description;
import configuration.annotations.KnownIssue;
import configuration.annotations.TestCaseId;
import configuration.annotations.AppContainerConfig;
import configuration.appcontainer.AppContainerStartParameters;
import configuration.driver.DriverPool;
import domain.serviceclasses.constants.User;
import domain.serviceclasses.models.UserData;
import domain.ui.webstudio.components.admincomponents.UsersPageComponent;
import domain.ui.webstudio.components.common.TabSwitcherComponent;
import domain.ui.webstudio.components.editortabcomponents.EditorToolbarPanelComponent;
import domain.ui.webstudio.pages.mainpages.EditorPage;
import domain.ui.webstudio.pages.mainpages.RepositoryPage;
import helpers.service.LoginService;
import helpers.service.WorkflowService;
import helpers.utils.StringUtil;
import helpers.utils.WaitUtil;
import org.testng.annotations.Test;
import tests.BaseTest;

import static domain.ui.webstudio.components.admincomponents.UsersPageComponent.SAVED_USER_DRAWER_STAYS_OPEN;
import static org.assertj.core.api.Assertions.assertThat;

public class TestACLRunBenchmarkSystemAction extends BaseTest {

    @Test
    @TestCaseId("EPBDS-15712")
    @Description("ACL: Run and Benchmark buttons visible for Viewer — system actions available to all users (BRD TR2)")
    @AppContainerConfig(startParams = AppContainerStartParameters.DEFAULT_STUDIO_PARAMS)
    @KnownIssue(value = "EPBDS-17421", failsWith = SAVED_USER_DRAWER_STAYS_OPEN)
    public void testRunAndBenchmarkVisibleForViewer() {
        LoginService loginService = new LoginService(DriverPool.getPage());

        String projectName = WorkflowService.loginCreateProjectFromTemplate(User.ADMIN, "Example 1 - Bank Rating");

        EditorPage editorPage = new EditorPage();
        UsersPageComponent usersComponent = editorPage.openUserMenu()
                .navigateToAdministration()
                .navigateToUsersPage();

        String username = StringUtil.generateUniqueName("viewer_run");
        usersComponent.clickAddUser()
                .setUsername(username)
                .setPassword(username)
                .saveUser();

        usersComponent.clickEditUser(username)
                .clickAddRoleBtn()
                .setRoleRepository(0, "Design")
                .setRole(0, "Viewer")
                .saveUser();

        editorPage.openUserMenu().signOut();
        editorPage = loginService.login(new UserData(username, username));

        RepositoryPage repositoryPage = editorPage.getTabSwitcherComponent().selectTab(TabSwitcherComponent.TabName.REPOSITORY);

        WaitUtil.waitForCondition(
                () -> repositoryPage.getAllVisibleProjectsInTable().contains(projectName),
                10000, 500, "Waiting for project to appear for viewer"
        );

        repositoryPage.openProject(projectName);
        editorPage = new EditorPage();
        editorPage.getEditorLeftProjectModuleSelectorComponent()
                .selectModule(projectName, "Bank Rating");
        editorPage.getEditorLeftRulesTreeComponent()
                .expandFolderInTree("Algorithm Tests")
                .selectItemInFolder("Algorithm Tests", "BankRatingTest");

        EditorToolbarPanelComponent toolbar = editorPage.getEditorToolbarPanelComponent();

        assertThat(toolbar.isRunButtonVisible())
                .as("Viewer should see Run button — Run is a system action available to ALL users (BRD TR2)")
                .isTrue();
        assertThat(toolbar.isBenchmarkButtonVisible())
                .as("Viewer should see Benchmark button — Benchmark is a system action available to ALL users (BRD TR2)")
                .isTrue();

        assertThat(toolbar.getEditTableBtn().isVisible(1000))
                .as("Viewer should NOT see Edit button — confirms this is a genuine Viewer context")
                .isFalse();
    }

    @Test
    @TestCaseId("EPBDS-15712")
    @Description("ACL: Run and Benchmark visible for Contributor — system actions available to all users (BRD TR2)")
    @AppContainerConfig(startParams = AppContainerStartParameters.DEFAULT_STUDIO_PARAMS)
    @KnownIssue(value = "EPBDS-17421", failsWith = SAVED_USER_DRAWER_STAYS_OPEN)
    public void testRunAndBenchmarkVisibleForContributor() {
        LoginService loginService = new LoginService(DriverPool.getPage());

        String projectName = WorkflowService.loginCreateProjectFromTemplate(User.ADMIN, "Example 1 - Bank Rating");

        EditorPage editorPage = new EditorPage();
        UsersPageComponent usersComponent = editorPage.openUserMenu()
                .navigateToAdministration()
                .navigateToUsersPage();

        String username = StringUtil.generateUniqueName("contributor_run");
        usersComponent.clickAddUser()
                .setUsername(username)
                .setPassword(username)
                .saveUser();

        usersComponent.clickEditUser(username)
                .clickAddRoleBtn()
                .setRoleRepository(0, "Design")
                .setRole(0, "Contributor")
                .saveUser();

        editorPage.openUserMenu().signOut();
        editorPage = loginService.login(new UserData(username, username));

        RepositoryPage repositoryPage = editorPage.getTabSwitcherComponent().selectTab(TabSwitcherComponent.TabName.REPOSITORY);

        WaitUtil.waitForCondition(
                () -> repositoryPage.getAllVisibleProjectsInTable().contains(projectName),
                10000, 500, "Waiting for project to appear for contributor"
        );

        repositoryPage.openProject(projectName);
        editorPage = new EditorPage();
        editorPage.getEditorLeftProjectModuleSelectorComponent()
                .selectModule(projectName, "Bank Rating");
        editorPage.getEditorLeftRulesTreeComponent()
                .expandFolderInTree("Algorithm Tests")
                .selectItemInFolder("Algorithm Tests", "BankRatingTest");

        EditorToolbarPanelComponent toolbar = editorPage.getEditorToolbarPanelComponent();

        assertThat(toolbar.isRunButtonVisible())
                .as("Contributor should see Run button (system action, available to all users)")
                .isTrue();
        assertThat(toolbar.isBenchmarkButtonVisible())
                .as("Contributor should see Benchmark button (system action, available to all users)")
                .isTrue();
        assertThat(toolbar.getEditTableBtn().isVisible(2000))
                .as("Contributor should also see Edit button (E permission)")
                .isTrue();
    }

    @Test
    @TestCaseId("EPBDS-15712")
    @Description("ACL: Run and Benchmark visible for Manager — system actions available to all users (BRD TR2)")
    @AppContainerConfig(startParams = AppContainerStartParameters.DEFAULT_STUDIO_PARAMS)
    @KnownIssue(value = "EPBDS-17421", failsWith = SAVED_USER_DRAWER_STAYS_OPEN)
    public void testRunAndBenchmarkVisibleForManager() {
        LoginService loginService = new LoginService(DriverPool.getPage());

        String projectName = WorkflowService.loginCreateProjectFromTemplate(User.ADMIN, "Example 1 - Bank Rating");

        EditorPage editorPage = new EditorPage();
        UsersPageComponent usersComponent = editorPage.openUserMenu()
                .navigateToAdministration()
                .navigateToUsersPage();

        String username = StringUtil.generateUniqueName("manager_run");
        usersComponent.clickAddUser()
                .setUsername(username)
                .setPassword(username)
                .saveUser();

        usersComponent.clickEditUser(username)
                .clickAddRoleBtn()
                .setRoleRepository(0, "Design")
                .setRole(0, "Manager")
                .saveUser();

        editorPage.openUserMenu().signOut();
        editorPage = loginService.login(new UserData(username, username));

        RepositoryPage repositoryPage = editorPage.getTabSwitcherComponent().selectTab(TabSwitcherComponent.TabName.REPOSITORY);

        WaitUtil.waitForCondition(
                () -> repositoryPage.getAllVisibleProjectsInTable().contains(projectName),
                10000, 500, "Waiting for project to appear for manager"
        );

        repositoryPage.openProject(projectName);
        editorPage = new EditorPage();
        editorPage.getEditorLeftProjectModuleSelectorComponent()
                .selectModule(projectName, "Bank Rating");
        editorPage.getEditorLeftRulesTreeComponent()
                .expandFolderInTree("Algorithm Tests")
                .selectItemInFolder("Algorithm Tests", "BankRatingTest");

        EditorToolbarPanelComponent toolbar = editorPage.getEditorToolbarPanelComponent();

        assertThat(toolbar.isRunButtonVisible())
                .as("Manager should see Run button (system action, available to all users)")
                .isTrue();
        assertThat(toolbar.isBenchmarkButtonVisible())
                .as("Manager should see Benchmark button (system action, available to all users)")
                .isTrue();
        assertThat(toolbar.getEditTableBtn().isVisible(2000))
                .as("Manager should also see Edit button (E permission)")
                .isTrue();
    }
}
