package tests.ui.webstudio.studio_smoke;

import configuration.annotations.Description;
import configuration.annotations.KnownIssue;
import configuration.annotations.TestCaseId;
import com.microsoft.playwright.Locator;
import configuration.annotations.AppContainerConfig;
import configuration.appcontainer.AppContainerStartParameters;
import configuration.driver.DriverPool;
import domain.serviceclasses.constants.User;
import domain.serviceclasses.models.UserData;
import domain.ui.webstudio.components.admincomponents.UsersPageComponent;
import domain.ui.webstudio.components.common.TabSwitcherComponent;
import domain.ui.webstudio.components.common.UserSlidingRightMenuComponent;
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

public class TestACLNoAccessWarning extends BaseTest {

    @Test
    @TestCaseId("EPBDS-15712")
    @Description("ACL: User with no roles sees no projects and no Create Project link in Repository")
    @AppContainerConfig(startParams = AppContainerStartParameters.DEFAULT_STUDIO_PARAMS)
    @KnownIssue(value = "EPBDS-17421", failsWith = SAVED_USER_DRAWER_STAYS_OPEN)
    public void testNoAccessUserSeesEmptyRepositoryAndNoCreateLink() {
        LoginService loginService = new LoginService(DriverPool.getPage());

        String projectName = WorkflowService.loginCreateProjectFromTemplate(User.ADMIN, "Example 1 - Bank Rating");

        EditorPage editorPage = new EditorPage();
        UsersPageComponent usersComponent = editorPage.openUserMenu()
                .navigateToAdministration()
                .navigateToUsersPage();

        String username = StringUtil.generateUniqueName("noaccess");
        usersComponent.clickAddUser()
                .setUsername(username)
                .setPassword(username)
                .saveUser();

        editorPage.openUserMenu().signOut();
        editorPage = loginService.login(new UserData(username, username));

        RepositoryPage repositoryPage = editorPage.getTabSwitcherComponent()
                .selectTab(TabSwitcherComponent.TabName.REPOSITORY);

        WaitUtil.sleep(1000, "Allow time for projects to load if any");

        assertThat(repositoryPage.getAllVisibleProjectsInTable())
                .as("User with no roles should see no projects in Repository")
                .isEmpty();

        Locator createProjectLink = DriverPool.getPage().locator("xpath=//*[@data-testid='projects-new']");
        assertThat(createProjectLink.count())
                .as("User with no roles should NOT see 'Create Project' link")
                .isZero();

        Locator emptyWorkspaceMessage = DriverPool.getPage().locator("xpath=//*[@data-testid='projects-empty']");
        assertThat(emptyWorkspaceMessage.isVisible())
                .as("Editor should show the empty-workspace message for a user with no roles")
                .isTrue();

        UserSlidingRightMenuComponent userMenu = editorPage.openUserMenu();
        assertThat(userMenu.isAdministrationMenuItemVisible())
                .as("User with no roles should NOT see Administration menu item")
                .isFalse();
    }

    @Test
    @TestCaseId("EPBDS-15712")
    @Description("ACL: Warning disappears after assigning a role and re-logging in")
    @AppContainerConfig(startParams = AppContainerStartParameters.DEFAULT_STUDIO_PARAMS)
    @KnownIssue(value = "EPBDS-17421", failsWith = SAVED_USER_DRAWER_STAYS_OPEN)
    public void testWarningDisappearsAfterRoleAssignment() {
        LoginService loginService = new LoginService(DriverPool.getPage());

        String projectName = WorkflowService.loginCreateProjectFromTemplate(User.ADMIN, "Example 1 - Bank Rating");

        EditorPage editorPage = new EditorPage();
        UsersPageComponent usersComponent = editorPage.openUserMenu()
                .navigateToAdministration()
                .navigateToUsersPage();

        String username = StringUtil.generateUniqueName("no_then_vw");
        usersComponent.clickAddUser()
                .setUsername(username)
                .setPassword(username)
                .saveUser();

        editorPage.openUserMenu().signOut();
        editorPage = loginService.login(new UserData(username, username));
        RepositoryPage repositoryPage = editorPage.getTabSwitcherComponent()
                .selectTab(TabSwitcherComponent.TabName.REPOSITORY);

        WaitUtil.sleep(1000, "Allow time for projects to load if any");

        assertThat(repositoryPage.getAllVisibleProjectsInTable())
                .as("User with no roles should see no projects initially")
                .isEmpty();

        editorPage.openUserMenu().signOut();
        editorPage = loginService.login(new UserData("admin", "admin"));
        usersComponent = editorPage.openUserMenu()
                .navigateToAdministration()
                .navigateToUsersPage();

        usersComponent.clickEditUser(username)
                .clickAddRoleBtn()
                .setRoleRepository(0, "Design")
                .setRole(0, "Viewer")
                .saveUser();

        editorPage.openUserMenu().signOut();
        editorPage = loginService.login(new UserData(username, username));
        repositoryPage = editorPage.getTabSwitcherComponent()
                .selectTab(TabSwitcherComponent.TabName.REPOSITORY);

        final RepositoryPage repoPageRef = repositoryPage;
        WaitUtil.waitForCondition(
                () -> repoPageRef.getAllVisibleProjectsInTable().contains(projectName),
                10000, 500, "Waiting for project to appear after role assignment"
        );

        assertThat(repositoryPage.getAllVisibleProjectsInTable())
                .as("User with Viewer role should now see the project")
                .contains(projectName);
    }
}
