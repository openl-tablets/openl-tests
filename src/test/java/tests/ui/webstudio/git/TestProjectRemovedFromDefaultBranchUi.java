package tests.ui.webstudio.git;

import configuration.annotations.AppContainerConfig;
import configuration.annotations.Description;
import configuration.annotations.TestCaseId;
import configuration.appcontainer.AppContainerStartParameters;
import configuration.driver.DriverPool;
import domain.api.ProjectsMethod;
import domain.api.RepositoryProjectsMethod;
import domain.serviceclasses.constants.User;
import domain.ui.webstudio.components.common.TabSwitcherComponent;
import domain.ui.webstudio.components.repositorytabcomponents.ProjectsTableComponent;
import domain.ui.webstudio.components.repositorytabcomponents.ProjectsTreeComponent;
import domain.ui.webstudio.pages.mainpages.ProjectDetailPage;
import domain.ui.webstudio.pages.mainpages.RepositoryPage;
import helpers.service.LoginService;
import helpers.service.UserService;
import helpers.utils.WaitUtil;
import io.restassured.path.json.JsonPath;
import org.testng.annotations.Test;
import tests.BaseTest;

import static domain.ui.webstudio.components.repositorytabcomponents.ProjectsTableComponent.NEW_MARK_COLOUR;
import static domain.ui.webstudio.components.repositorytabcomponents.ProjectsTableComponent.REMOVED_MARK_COLOUR;
import static org.assertj.core.api.Assertions.assertThat;

public class TestProjectRemovedFromDefaultBranchUi extends BaseTest {

    private static final String REPOSITORY = "design";
    private static final String TEMPLATE = "Sample Project";
    private static final String MASTER = "master";
    private static final String RELEASE = "release-2024.1";
    private static final String FEATURE = "feature-pricing";
    private static final String CLAIMS = "Claims";
    private static final String PRICING = "Pricing";
    private static final String RATING = "Rating";

    private static final String REMOVED_EXPLANATION = "Removed from master. master had this project where a branch "
            + "that holds it last parted from it. Since then it was deleted, moved or renamed in master.";
    private static final String NEW_IN_FEATURE_EXPLANATION = "New in feature-pricing. The project was created in a "
            + "branch. master did not have it where the branches that hold it last parted from it.";
    private static final int MARK_SHOWN_TIMEOUT_MS = 30000;
    private static final int POLL_MS = 500;

    @Test
    @TestCaseId({"IPBQA-33112", "EPBDS-16377"})
    @Description("EPBDS-16377: a project deleted from master after a branch was created from master is marked Removed "
            + "from master in that branch: its name is orange in the list and in the tree, the tree puts an orange "
            + "dot on its icon, the tooltip of the name explains the mark, and the REST API tells the same")
    @AppContainerConfig(startParams = AppContainerStartParameters.DEFAULT_STUDIO_PARAMS)
    public void projectDeletedFromMasterIsMarkedRemovedInTheBranchThatKeepsIt() {
        RepositoryPage repositoryPage = loginToProjects();
        createProjectFromTemplate(CLAIMS, MASTER);

        repositoryPage.waitUntilProjectListed(CLAIMS).openProjectDetail(CLAIMS).createBranch(RELEASE);
        repositoryPage.openProjectsList().deleteProject(CLAIMS)
                .enterDeletionComment("Claims is no longer used in master")
                .acknowledgePermanentDeletion()
                .clickDelete();
        assertThat(repositoryPage.getBranchFilterOptions())
                .as("Precondition: the Branch filter offers the release branch that keeps the project")
                .contains(RELEASE);

        repositoryPage.setBranchFilter(RELEASE, true);
        ProjectsTableComponent list = repositoryPage.getProjectsListTable();
        waitUntilMarked(list, CLAIMS);
        assertThat(list.getNameColour(CLAIMS))
                .as("The list writes the name of a project removed from master in orange, as a modified file (EPBDS-16377)")
                .isEqualTo(REMOVED_MARK_COLOUR);
        assertThat(list.getMarkedNameTooltip(CLAIMS))
                .as("The tooltip of the name in the list shows the name, then the Removed mark and what it means, "
                        + "naming the real default branch (EPBDS-16377)")
                .isEqualTo(CLAIMS + "\n" + REMOVED_EXPLANATION);

        ProjectsTreeComponent tree = repositoryPage.getProjectsTree().show().waitUntilProjectShown(CLAIMS);
        assertThat(tree.getNameColour(CLAIMS))
                .as("The tree writes the name of a project removed from master in orange (EPBDS-16377)")
                .isEqualTo(REMOVED_MARK_COLOUR);
        assertThat(tree.hasOriginDot(CLAIMS))
                .as("The tree puts a dot on the icon of a project removed from master (EPBDS-16377)")
                .isTrue();
        assertThat(tree.getOriginDotColour(CLAIMS))
                .as("The dot on the icon has the colour of the Removed mark (EPBDS-16377)")
                .isEqualTo(REMOVED_MARK_COLOUR);
        assertThat(tree.getNameTooltip(CLAIMS))
                .as("The tooltip of the name in the tree shows the name, then the Removed mark and what it means (EPBDS-16377)")
                .isEqualTo(CLAIMS + "\n" + REMOVED_EXPLANATION);

        JsonPath claims = projectByName(CLAIMS);
        assertThat(claims.getString("branch"))
                .as("The REST API lists the project on the release branch that keeps it")
                .isEqualTo(RELEASE);
        assertThat(claims.getString("defaultBranch"))
                .as("The REST API names the real default branch of a project that master lacks (EPBDS-16377)")
                .isEqualTo(MASTER);
        assertThat(claims.getBoolean("removedFromDefaultBranch"))
                .as("The REST API tells that the project was removed from master (EPBDS-16377)")
                .isTrue();
    }

    @Test
    @TestCaseId({"IPBQA-33112", "EPBDS-16377"})
    @Description("EPBDS-16377: a project created in a feature branch is marked New in that branch, loses the mark "
            + "once the branch is merged into master with Sync, and is marked Removed from master in the feature "
            + "branch after it is deleted from master")
    @AppContainerConfig(startParams = AppContainerStartParameters.DEFAULT_STUDIO_PARAMS)
    public void projectMergedIntoMasterAndDeletedThereIsMarkedRemovedInItsBranch() {
        RepositoryPage repositoryPage = loginToProjects();
        createProjectFromTemplate(RATING, MASTER);
        createProjectFromTemplate(PRICING, FEATURE);

        ProjectsTableComponent list = repositoryPage.waitUntilProjectListed(PRICING).getProjectsListTable();
        waitUntilMarked(list, PRICING);
        assertThat(list.getNameColour(PRICING))
                .as("The list writes the name of a project new in its branch in green, as an added file (EPBDS-16377)")
                .isEqualTo(NEW_MARK_COLOUR);
        assertThat(list.getMarkedNameTooltip(PRICING))
                .as("The tooltip of the name shows the name, then the New mark with the branch of the project and "
                        + "what it means (EPBDS-16377)")
                .isEqualTo(PRICING + "\n" + NEW_IN_FEATURE_EXPLANATION);
        JsonPath created = projectByName(PRICING);
        assertThat(created.getString("defaultBranch"))
                .as("The REST API names the default branch of a project new in its branch (EPBDS-16377)")
                .isEqualTo(MASTER);
        assertThat(created.getString("removedFromDefaultBranch"))
                .as("The REST API leaves out removedFromDefaultBranch for a project new in its branch (EPBDS-16377)")
                .isNull();

        ProjectDetailPage detail = repositoryPage.openProjectDetail(PRICING);
        detail.openMergeDialog(MASTER).clickSend();
        repositoryPage.fillCommitInfo();
        assertThat(repositoryPage.getMergeSummaryResult())
                .as("Precondition: the feature branch is merged into master")
                .contains("Merged \"" + FEATURE + "\" into \"" + MASTER + "\"");
        repositoryPage.closeMergeSummary();

        WaitUtil.waitForCondition(() -> projectByName(PRICING).getString("defaultBranch") == null,
                MARK_SHOWN_TIMEOUT_MS, POLL_MS, "Waiting for the REST API to stop naming a default branch the project lacks");
        assertThat(projectByName(PRICING).getString("defaultBranch"))
                .as("The REST API names no default branch for a project that master holds after the merge (EPBDS-16377)")
                .isNull();
        repositoryPage.waitUntilProjectListed(PRICING);
        assertThat(list.isNameMarked(PRICING))
                .as("A project that master holds after the merge carries no mark (EPBDS-16377)")
                .isFalse();

        detail = repositoryPage.openProjectDetail(PRICING).switchBranch(MASTER);
        assertThat(detail.getCurrentBranch())
                .as("Precondition: the project is switched to master")
                .isEqualTo(MASTER);
        repositoryPage.openProjectsList().deleteProject(PRICING)
                .enterDeletionComment("Pricing is no longer used in master")
                .acknowledgePermanentDeletion()
                .clickDelete();

        repositoryPage.setBranchFilter(FEATURE, true);
        waitUntilMarked(list, PRICING);
        assertThat(list.getNameColour(PRICING))
                .as("A project merged into master and deleted there is written in orange in its branch: master "
                        + "had it where the branch was last merged into it (EPBDS-16377)")
                .isEqualTo(REMOVED_MARK_COLOUR);
        assertThat(list.getMarkedNameTooltip(PRICING))
                .as("The tooltip tells that the merged project was removed from master (EPBDS-16377)")
                .isEqualTo(PRICING + "\n" + REMOVED_EXPLANATION);
        assertThat(projectByName(PRICING).getBoolean("removedFromDefaultBranch"))
                .as("The REST API tells that the merged project was removed from master (EPBDS-16377)")
                .isTrue();
    }

    private RepositoryPage loginToProjects() {
        return new LoginService(DriverPool.getPage()).login(UserService.getUser(User.ADMIN))
                .getTabSwitcherComponent()
                .selectTab(TabSwitcherComponent.TabName.REPOSITORY);
    }

    private static void createProjectFromTemplate(String projectName, String branch) {
        assertThat(new RepositoryProjectsMethod()
                .createProjectFromTemplate(REPOSITORY, projectName, TEMPLATE, branch).getStatusCode())
                .as("Precondition: the project %s is created in the branch %s", projectName, branch)
                .isEqualTo(200);
    }

    private static void waitUntilMarked(ProjectsTableComponent list, String projectName) {
        WaitUtil.requireCondition(() -> list.isNameMarked(projectName), MARK_SHOWN_TIMEOUT_MS, POLL_MS,
                "Waiting for the project " + projectName + " to be marked in the list");
    }

    private static JsonPath projectByName(String projectName) {
        JsonPath projects = new ProjectsMethod().getProjects(projectName).jsonPath();
        assertThat(projects.getList("content.name"))
                .as("Precondition: the REST API lists the project %s once", projectName)
                .containsExactly(projectName);
        return new JsonPath(projects.prettify()).setRootPath("content[0]");
    }
}
