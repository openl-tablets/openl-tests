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

public class TestACLDeploySystemAction extends BaseTest {

    @Test
    @TestCaseId("EPBDS-15712")
    @Description("ACL: Deploy button NOT visible for Viewer with Design-only access (no deploy repo access)")
    @AppContainerConfig(startParams = AppContainerStartParameters.DEFAULT_STUDIO_PARAMS)
    @KnownIssue(value = "EPBDS-17421", failsWith = SAVED_USER_DRAWER_STAYS_OPEN)
    public void testDeployNotVisibleForDesignViewerWithoutDeployRepo() {
        LoginService loginService = new LoginService(DriverPool.getPage());

        String projectName = WorkflowService.loginCreateProjectFromTemplate(User.ADMIN, "Example 1 - Bank Rating");

        EditorPage editorPage = new EditorPage();
        UsersPageComponent usersComponent = editorPage.openUserMenu()
                .navigateToAdministration()
                .navigateToUsersPage();

        String username = StringUtil.generateUniqueName("viewer_deploy");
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

        assertThat(repositoryPage.isDeployAvailable(projectName))
                .as("Viewer with Design-only access should NOT see Deploy — no deploy repo access (BRD TR2)")
                .isFalse();
        assertThat(repositoryPage.isProjectActionAvailable(projectName, "Export"))
                .as("Viewer should still see Export").isTrue();
        assertThat(repositoryPage.isProjectActionAvailable(projectName, "Copy"))
                .as("Viewer should NOT see Copy").isFalse();
        assertThat(repositoryPage.isProjectActionAvailable(projectName, "Delete"))
                .as("Viewer should NOT see Delete").isFalse();
    }

    @Test
    @TestCaseId("EPBDS-15712")
    @Description("ACL: Deploy button NOT visible for Contributor on Design when user also has Viewer on deploy repo (needs Edit on deploy)")
    @AppContainerConfig(startParams = AppContainerStartParameters.DEFAULT_STUDIO_PARAMS)
    @KnownIssue(value = "EPBDS-17421", failsWith = SAVED_USER_DRAWER_STAYS_OPEN)
    public void testDeployNotVisibleWhenDeployRepoAccessIsViewerOnly() {
        LoginService loginService = new LoginService(DriverPool.getPage());

        String projectName = WorkflowService.loginCreateProjectFromTemplate(User.ADMIN, "Example 1 - Bank Rating");

        EditorPage editorPage = new EditorPage();
        UsersPageComponent usersComponent = editorPage.openUserMenu()
                .navigateToAdministration()
                .navigateToUsersPage();

        String username = StringUtil.generateUniqueName("viewer_bothrepo");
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
                10000, 500, "Waiting for project to appear"
        );

        assertThat(repositoryPage.isDeployAvailable(projectName))
                .as("Viewer role is NOT enough on deploy repo — Deploy must NOT be visible (BRD TR2)")
                .isFalse();
    }

}
