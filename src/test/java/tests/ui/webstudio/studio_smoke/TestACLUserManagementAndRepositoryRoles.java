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
import helpers.service.UserService;
import helpers.service.WorkflowService;
import org.testng.annotations.Test;
import tests.BaseTest;

import java.util.List;

import static domain.ui.webstudio.components.admincomponents.UsersPageComponent.SAVED_USER_DRAWER_STAYS_OPEN;
import static org.assertj.core.api.Assertions.assertThat;

public class TestACLUserManagementAndRepositoryRoles extends BaseTest {

    @Test
    @TestCaseId("IPBQA-32912")
    @Description("ACL: user management (create/edit/delete) and repository-level role assignment (Manager/Viewer) without external auth system")
    @AppContainerConfig(startParams = AppContainerStartParameters.DEFAULT_STUDIO_PARAMS)
    @KnownIssue(value = "EPBDS-17421", failsWith = SAVED_USER_DRAWER_STAYS_OPEN)
    public void testACLUserManagementAndRepositoryRoles() {
        LoginService loginService = new LoginService(DriverPool.getPage());

        EditorPage editorPage = loginService.login(UserService.getUser(User.ADMIN));
        UsersPageComponent usersComponent = editorPage
                .openUserMenu()
                .navigateToAdministration()
                .navigateToUsersPage();

        assertThat(usersComponent.isUserInList("admin")).as("Admin user should be in the users list").isTrue();
        assertThat(usersComponent.areActionsAvailableForUser("admin")).as("Edit and delete actions should be available for admin user").isTrue();

        int initialUserCount = usersComponent.getUsersCount();
        usersComponent.clickAddUser()
                .setUsername("test")
                .setPassword("test")
                .saveUser();

        assertThat(usersComponent.isUserInList("test")).as("User 'test' should be added to the list").isTrue();
        assertThat(usersComponent.getUsersCount()).as("User count should increase by 1").isEqualTo(initialUserCount + 1);

        List<String> allUsers = usersComponent.getAllUsernames();
        assertThat(allUsers).containsSequence("admin", "test");

        usersComponent.clickEditUser("test")
                .setEmail("test@example.com")
                .saveUser();

        usersComponent.clickEditUser("test");
        assertThat(usersComponent.getEmail()).as("Email should be updated to 'test@example.com'").isEqualTo("test@example.com");
        usersComponent.cancelUser();

        usersComponent.clickDeleteUser("test");
        assertThat(usersComponent.isUserInList("test")).as("User 'test' should be removed from the list").isFalse();
        assertThat(usersComponent.getUsersCount()).as("User count should return to initial value").isEqualTo(initialUserCount);

        usersComponent.clickAddUser()
                .setUsername("admin")
                .setPassword("admin123")
                .saveUser(false);

        usersComponent.closeAllMessages();
        assertThat(usersComponent.getUsersCount()).as("User count should be equal to previous value").isEqualTo(initialUserCount);
        usersComponent.cancelUser();

        usersComponent.clickAddUser()
                .setUsername("test")
                .setPassword("test")
                .saveUser();

        assertThat(usersComponent.isUserInList("test")).as("User 'test' should be created successfully").isTrue();

        editorPage.openUserMenu().signOut();
        UserData testUser = new UserData("test", "test");
        editorPage = loginService.login(testUser);

        RepositoryPage repositoryPage = editorPage.getTabSwitcherComponent().selectTab(TabSwitcherComponent.TabName.REPOSITORY);
        List<String> visibleProjects = repositoryPage.getAllVisibleProjectsInTable();
        assertThat(visibleProjects).isEmpty();
        assertThat(repositoryPage.getCreateProjectLink().isVisible())
                .as("Create Project link should not be visible for user without roles")
                .isFalse();
        editorPage.openUserMenu().signOut();

        String projectName = WorkflowService.loginCreateProjectFromTemplate(User.ADMIN, "Example 1 - Bank Rating");
        usersComponent = editorPage.openUserMenu()
                .navigateToAdministration()
                .navigateToUsersPage();

        usersComponent.clickEditUser("test")
                .clickAddRoleBtn()
                .setRoleRepository(0, "Design")
                .setRole(0, "Manager")
                .saveUser();

        usersComponent.clickEditUser("test");
        assertThat(usersComponent.getRoleRepository(0)).as("Repository should be 'Design'").isEqualTo("Design");
        assertThat(usersComponent.getRole(0)).as("Role should be 'Manager'").isEqualTo("Manager");
        usersComponent.cancelUser();

        editorPage.openUserMenu().signOut();
        editorPage = loginService.login(testUser);
        repositoryPage = editorPage.getTabSwitcherComponent().selectTab(TabSwitcherComponent.TabName.REPOSITORY);

        visibleProjects = repositoryPage.getAllVisibleProjectsInTable();
        assertThat(visibleProjects).as("User 'test' should see the project with Manager role").isNotEmpty().contains(projectName);

        List<String> managerActions = repositoryPage.getProjectActionLabels(projectName);
        assertThat(managerActions)
                .as("Repository Manager: Copy/Delete/Export visible, no Deploy. Actual: %s", managerActions)
                .contains("Copy", "Delete", "Export")
                .doesNotContain("Deploy");

        if (repositoryPage.isProjectActionAvailable(projectName, "Open")) {
            repositoryPage.openProject(projectName);
        }
        editorPage = new EditorPage();
        editorPage.getEditorLeftProjectModuleSelectorComponent()
                .selectModule(projectName, "Bank Rating");
        editorPage.getEditorLeftRulesTreeComponent()
                .expandFolderInTree("Rating Algorithm")
                .selectItemInFolder("Rating Algorithm", "BankRatingCalculation");
        EditorToolbarPanelComponent managerToolbar = editorPage.getEditorToolbarPanelComponent();
        assertThat(managerToolbar.getEditTableBtn().isVisible(2000))
                .as("Manager should see Edit button for tables in Editor")
                .isTrue();

        editorPage.openUserMenu().signOut();

        editorPage = loginService.login(UserService.getUser(User.ADMIN));

        usersComponent = editorPage.openUserMenu()
                .navigateToAdministration()
                .navigateToUsersPage();

        usersComponent.clickEditUser("test")
                .setRole(0, "Viewer")
                .saveUser();

        usersComponent.clickEditUser("test");
        assertThat(usersComponent.getRole(0)).as("Role should be changed to 'Viewer'").isEqualTo("Viewer");
        usersComponent.cancelUser();

        editorPage.openUserMenu().signOut();
        editorPage = loginService.login(testUser);
        repositoryPage = editorPage.getTabSwitcherComponent().selectTab(TabSwitcherComponent.TabName.REPOSITORY);
        visibleProjects = repositoryPage.getAllVisibleProjectsInTable();
        assertThat(visibleProjects).as("User 'test' should still see the project with Viewer role").isNotEmpty().contains(projectName);

        List<String> viewerActions = repositoryPage.getProjectActionLabels(projectName);
        assertThat(viewerActions)
                .as("Repository Viewer: Export visible, no Copy/Delete/Deploy/Save. Actual: %s", viewerActions)
                .contains("Export")
                .doesNotContain("Copy", "Delete", "Deploy", "Save");

        if (repositoryPage.isProjectActionAvailable(projectName, "Open")) {
            repositoryPage.openProject(projectName);
        }
        editorPage = new EditorPage();

        editorPage.getEditorLeftProjectModuleSelectorComponent()
                .selectModule(projectName, "Bank Rating");

        editorPage.getEditorLeftRulesTreeComponent()
                .expandFolderInTree("Rating Algorithm")
                .selectItemInFolder("Rating Algorithm", "BankRatingCalculation");

        EditorToolbarPanelComponent toolbarPanel = editorPage.getEditorToolbarPanelComponent();
        assertThat(toolbarPanel.getEditTableBtn().isVisible(2000))
                .as("Viewer should NOT see Edit button for tables in Editor")
                .isFalse();
    }
}
