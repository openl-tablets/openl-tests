package tests.ui.webstudio.repository;

import configuration.annotations.AppContainerConfig;
import configuration.annotations.Description;
import configuration.annotations.TestCaseId;
import configuration.appcontainer.AppContainerStartParameters;
import configuration.driver.DriverPool;
import domain.api.ProjectBranchesMethod;
import domain.serviceclasses.constants.User;
import domain.ui.webstudio.components.common.CreateNewProjectComponent;
import domain.ui.webstudio.components.common.TabSwitcherComponent;
import domain.ui.webstudio.components.editortabcomponents.toolbar.EditorBreadcrumbsComponent;
import domain.ui.webstudio.components.editortabcomponents.toolbar.EditorBreadcrumbsComponent.SwitcherList;
import domain.ui.webstudio.pages.mainpages.EditorPage;
import domain.ui.webstudio.pages.mainpages.ProjectDetailPage;
import domain.ui.webstudio.pages.mainpages.RepositoryPage;
import helpers.service.LoginService;
import helpers.service.UserService;
import helpers.utils.ProjectLinkUtil;
import helpers.utils.WaitUtil;
import org.testng.annotations.Test;
import tests.BaseTest;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

public class TestRecentProjectsAndBranchesUi extends BaseTest {

    private static final String TEMPLATE = "Sample Project";
    private static final String MODULE = "Main";
    private static final String ALPHA = "Switcher Alpha";
    private static final String BETA = "Switcher Beta";
    private static final String GAMMA = "Switcher Gamma";
    private static final String DELTA = "Switcher Delta";
    private static final String FIRST = "Branches First";
    private static final String SECOND = "Branches Second";
    private static final String MASTER = "master";
    private static final String FEATURE_A = "feature-a";
    private static final String FEATURE_B = "feature-b";
    private static final String PAGE_MARK = "recentSwitcherMark";
    private static final int PAGE_SHOWN_MS = 15000;

    @Test
    @TestCaseId({"IPBQA-33098", "EPBDS-16701"})
    @Description("EPBDS-16701: the project in the trail is a switcher whose list starts with the projects opened most "
            + "recently in this browser, the latest first, the one shown included, and goes on with the others by name "
            + "after a line. Picking the project shown keeps its page and the tab open on it, Find a project narrows the "
            + "list, and a project picked opens its page and leads the list. The switcher of a module screen opens the "
            + "page of the project picked. Switcher Delta, created in another browser, was never opened in this one.")
    @AppContainerConfig(startParams = AppContainerStartParameters.DEFAULT_STUDIO_PARAMS)
    public void testProjectSwitcherListsTheRecentProjectsFirst() {
        RepositoryPage repositoryPage = loginToProjects();
        createProjects(repositoryPage, ALPHA, BETA, GAMMA);
        createProjectInAnotherBrowser(DELTA);

        openProjectPage(repositoryPage, GAMMA);
        openProjectPage(repositoryPage, ALPHA);
        ProjectDetailPage beta = openProjectPage(repositoryPage, BETA);
        EditorBreadcrumbsComponent trail = beta.getBreadcrumbs();

        assertThat(trail.getProjectSwitcherList())
                .as("Opened in the order Gamma, Alpha, Beta, the projects must lead the list from the latest, "
                        + "the one shown first, and Delta, never opened here, must follow them after a line")
                .isEqualTo(new SwitcherList(List.of(BETA, ALPHA, GAMMA), List.of(DELTA)));

        beta.openHistoryTab();
        WaitUtil.requireCondition(() -> DriverPool.getPage().url().contains("tab=history"), PAGE_SHOWN_MS, 250,
                "Precondition: waiting for the History tab of Switcher Beta to open");
        String betaAddress = DriverPool.getPage().url();
        DriverPool.getPage().evaluate("mark => { window[mark] = true; }", PAGE_MARK);
        assertThat(trail.narrowProjectSwitcher(BETA))
                .as("Typing the name of the project shown must find it in the list")
                .containsExactly(BETA);
        trail.chooseInOpenSwitcher(BETA);
        assertThat(DriverPool.getPage().url()).as("Picking the project shown must keep its page and its tab")
                .isEqualTo(betaAddress);
        assertThat(beta.isHistoryTabSelected())
                .as("Picking the project shown must leave the History tab open")
                .isTrue();
        assertThat(DriverPool.getPage().evaluate("mark => window[mark] === true", PAGE_MARK))
                .as("Picking the project shown must not load its page again")
                .isEqualTo(true);

        assertThat(trail.narrowProjectSwitcher("Gam"))
                .as("Typing 'Gam' in Find a project must leave Switcher Gamma alone in the list")
                .containsExactly(GAMMA);
        trail.chooseInOpenSwitcher(GAMMA);
        waitForProjectPage(trail, GAMMA);
        assertThat(new ProjectDetailPage().getProjectId())
                .as("Picking Switcher Gamma must open the page of another project")
                .isNotEqualTo(ProjectLinkUtil.projectIdOf(betaAddress));
        assertThat(trail.getProjectSwitcherList())
                .as("The project picked must lead the list, the others keeping their order")
                .isEqualTo(new SwitcherList(List.of(GAMMA, BETA, ALPHA), List.of(DELTA)));

        EditorPage editorPage = new EditorPage();
        editorPage.getEditorLeftProjectModuleSelectorComponent().selectModule(GAMMA, MODULE);
        editorPage.getEditorToolbarPanelComponent().getBreadcrumbs().selectProjectInDropdown(ALPHA);
        ProjectDetailPage alpha = new ProjectDetailPage();
        waitForProjectPage(alpha.getBreadcrumbs(), ALPHA);
        assertThat(DriverPool.getPage().url())
                .as("Picking Switcher Alpha on a module screen must open the page of the project, not a module")
                .endsWith("/projects/" + alpha.getProjectId());
    }

    @Test
    @TestCaseId({"IPBQA-33098", "EPBDS-16701"})
    @Description("EPBDS-16701: a branch counts as used in its repository once any project of it is read on the branch "
            + "or switched to it. After Branches First is switched to feature-b, the branch switcher of Branches Second, "
            + "read on master, starts with master and feature-b, the latest first, and goes on with feature-a after a "
            + "line. Both branches are created through the REST API, so no browser has used them before.")
    @AppContainerConfig(startParams = AppContainerStartParameters.DEFAULT_STUDIO_PARAMS)
    public void testBranchSwitcherListsTheRecentBranchesOfTheRepositoryFirst() {
        RepositoryPage repositoryPage = loginToProjects();
        createProjects(repositoryPage, FIRST, SECOND);
        ProjectDetailPage first = openProjectPage(repositoryPage, FIRST);
        String firstId = first.getProjectId();
        ProjectBranchesMethod branches = new ProjectBranchesMethod();
        for (String branch : List.of(FEATURE_A, FEATURE_B)) {
            assertThat(branches.createBranch(firstId, branch).getStatusCode())
                    .as("Precondition: the branch " + branch + " is created").isLessThan(300);
        }

        first.getBreadcrumbs().switchBranch(FEATURE_B);

        ProjectDetailPage second = openProjectPage(repositoryPage, SECOND);
        assertThat(second.getCurrentBranch()).as("Precondition: Branches Second stands on " + MASTER).isEqualTo(MASTER);
        assertThat(second.getBreadcrumbs().getBranchSwitcherList())
                .as("The branches used in the repository must lead the list of Branches Second from the latest, "
                        + "and feature-a, never used, must follow them after a line")
                .isEqualTo(new SwitcherList(List.of(MASTER, FEATURE_B), List.of(FEATURE_A)));
    }

    private RepositoryPage loginToProjects() {
        EditorPage editorPage = new LoginService(DriverPool.getPage()).login(UserService.getUser(User.ADMIN));
        return editorPage.getTabSwitcherComponent().selectTab(TabSwitcherComponent.TabName.REPOSITORY);
    }

    private ProjectDetailPage openProjectPage(RepositoryPage repositoryPage, String project) {
        ProjectDetailPage detail = repositoryPage.openProjectsList().openProjectDetail(project);
        waitForProjectPage(detail.getBreadcrumbs(), project);
        return detail;
    }

    private void waitForProjectPage(EditorBreadcrumbsComponent trail, String project) {
        WaitUtil.requireCondition(() -> project.equals(trail.getProjectName()), PAGE_SHOWN_MS, 250,
                "Waiting for the page of " + project);
    }

    private void createProjects(RepositoryPage repositoryPage, String... projects) {
        for (String project : projects) {
            repositoryPage.createProject(CreateNewProjectComponent.TabName.TEMPLATE, project, TEMPLATE);
        }
    }

    private void createProjectInAnotherBrowser(String project) {
        DriverPool.BrowserSession anotherBrowser = DriverPool.openAnotherSession();
        try {
            DriverPool.actIn(anotherBrowser, () -> loginToProjects()
                    .createProject(CreateNewProjectComponent.TabName.TEMPLATE, project, TEMPLATE));
        } finally {
            anotherBrowser.close();
        }
    }
}
