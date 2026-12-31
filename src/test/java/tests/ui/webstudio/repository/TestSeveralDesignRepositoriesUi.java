package tests.ui.webstudio.repository;

import configuration.annotations.AppContainerConfig;
import configuration.annotations.Description;
import configuration.annotations.TestCaseId;
import configuration.appcontainer.AppContainerStartParameters;
import configuration.driver.DriverPool;
import domain.serviceclasses.constants.User;
import domain.ui.webstudio.components.admincomponents.RepositoriesPageComponent;
import domain.ui.webstudio.components.common.CreateNewProjectComponent;
import domain.ui.webstudio.components.common.CreateNewProjectComponent.TabName;
import domain.ui.webstudio.components.common.TabSwitcherComponent;
import domain.ui.webstudio.components.repositorytabcomponents.DeployModalComponent;
import domain.ui.webstudio.components.repositorytabcomponents.OpenProjectDialogComponent;
import domain.ui.webstudio.pages.mainpages.DeploymentsHomePage;
import domain.ui.webstudio.pages.mainpages.EditorPage;
import domain.ui.webstudio.pages.mainpages.ProjectDetailPage;
import domain.ui.webstudio.pages.mainpages.RepositoryPage;
import helpers.service.DeployInfrastructureService;
import helpers.service.LoginService;
import helpers.service.UserService;
import helpers.utils.WaitUtil;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testng.ITestResult;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;
import tests.BaseTest;

import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

public class TestSeveralDesignRepositoriesUi extends BaseTest {

    private static final String DESIGN = "Design";
    private static final String DESIGN1 = "Design1";
    private static final String DESIGN2 = "Design2";
    private static final String DEPLOYMENT_REPOSITORY = "Deployment";

    private static final String NO_CHANGES = "No Changes";
    private static final String IN_EDITING = "In Editing";
    private static final String CLOSED = "Closed";

    private static final String TEMPLATE = "Sample Project";
    private static final String FIRST_WORKBOOK = "TestRepositoryTableActions.Main.xls";
    private static final String SECOND_WORKBOOK = "TestRepositoryTableActions.rules.xls";
    private static final String PROVIDER = "Provider";
    private static final String PROVIDER_ARCHIVE = "DependenciesAcrossBranches_Provider.zip";
    private static final String CONSUMER_ARCHIVE = "DependenciesAcrossBranches_Consumer.zip";

    private static final String SAME_NAME_REFUSAL =
            "Cannot open two projects with the same name. Close the currently opened project and try again.";

    private static final Map<String, String> additionalContainerFiles = new HashMap<>();

    private DeployInfrastructureService deployInfra;

    @Override
    protected Map<String, String> additionalContainerFiles() {
        return additionalContainerFiles;
    }

    @Override
    @BeforeMethod
    public void beforeMethod(ITestResult result) {
        additionalContainerFiles.clear();
        deployInfra = DeployInfrastructureService.builder().withPostgres().build();
        deployInfra.start();
        additionalContainerFiles.putAll(deployInfra.getFilesToCopy());
        super.beforeMethod(result);
    }

    @Override
    @AfterMethod
    public void afterMethod(ITestResult result) {
        super.afterMethod(result);
        if (deployInfra != null) {
            deployInfra.cleanup();
        }
    }

    @Test
    @TestCaseId({"EPBDS-10985", "IPBQA-30700"})
    @Description("Adding a second design repository keeps the projects of the first one as they were: "
            + "the opened project stays opened and the edited one keeps its unsaved changes.")
    @AppContainerConfig(startParams = AppContainerStartParameters.DEFAULT_STUDIO_PARAMS)
    public void projectsKeepTheirStatusesWhenARepositoryIsAdded() {
        String opened = "OpenedProject";
        String edited = "EditedProject";
        EditorPage editorPage = login();
        RepositoryPage repositoryPage = openRepositoryTab(editorPage);
        repositoryPage.createProject(TabName.TEMPLATE, opened, TEMPLATE);
        repositoryPage.createProject(TabName.TEMPLATE, edited, TEMPLATE);
        repositoryPage.openProjectDetail(edited).editOverviewDescriptionAndSave("Not saved yet").waitForStatus(IN_EDITING);

        addGitRepository(editorPage, DESIGN1);

        repositoryPage = openRepositoryTab(editorPage);
        assertProject(repositoryPage.openProjectsList().openProjectDetail(opened), DESIGN, NO_CHANGES);
        assertProject(repositoryPage.openProjectsList().openProjectDetail(edited), DESIGN, IN_EDITING);
    }

    @Test
    @TestCaseId({"EPBDS-10985", "IPBQA-30700", "EPBDS-10973", "EPBDS-10293"})
    @Description("Two Git design repositories hold projects of the same name created from different Excel files: "
            + "each keeps its own path and workbook, the second is created closed, and editing it leaves the first closed.")
    @AppContainerConfig(startParams = AppContainerStartParameters.DEFAULT_STUDIO_PARAMS)
    public void projectsOfTheSameNameLiveInTwoGitRepositories() {
        String twin = "TwinProject";
        EditorPage editorPage = login();
        addGitRepository(editorPage, DESIGN1);
        RepositoryPage repositoryPage = openRepositoryTab(editorPage);

        ProjectDetailPage first = createFromExcel(repositoryPage, FIRST_WORKBOOK, twin, DESIGN, "test");
        assertProject(first, DESIGN, NO_CHANGES);
        assertPath(first, "test/" + twin);
        assertOnlyWorkbook(first, FIRST_WORKBOOK);

        ProjectDetailPage second = createFromExcel(repositoryPage, SECOND_WORKBOOK, twin, DESIGN1, "test");
        assertProject(second, DESIGN1, CLOSED);
        assertPath(second, "test/" + twin);
        assertOnlyWorkbook(second, SECOND_WORKBOOK);

        first = repositoryPage.openProjectsList().openProjectDetailByState(twin, true);
        assertProject(first, DESIGN, NO_CHANGES);
        first.clickHeaderAction("Close").waitForStatus(CLOSED);

        repositoryPage.openProjectsList().ensureRepoFilterChecked(DESIGN1.toLowerCase());
        WaitUtil.requireCondition(() -> repositoryPage.countVisibleProjectsInTable() == 1, 15_000, 250,
                "Waiting for the list to hold only the project of the second repository");
        second = repositoryPage.openProjectDetail(twin);
        assertProject(second, DESIGN1, CLOSED);
        second.clickHeaderAction("Open").waitForStatus(NO_CHANGES);
        second.editOverviewDescriptionAndSave("Edited in the second repository");
        assertProject(second, DESIGN1, IN_EDITING);
        repositoryPage.openProjectsList().ensureRepoFilterChecked(DESIGN.toLowerCase());
        assertProject(repositoryPage.openProjectDetailByState(twin, false), DESIGN, CLOSED);
    }

    @Test
    @TestCaseId({"EPBDS-10985", "IPBQA-30700"})
    @Description("A database design repository takes a project whose name is used in a Git repository: it is created "
            + "without a path and closed, and cannot be opened next to its namesake. A project copied there under "
            + "its own name is still deployed from the Git repository.")
    @AppContainerConfig(startParams = AppContainerStartParameters.DEFAULT_STUDIO_PARAMS)
    public void projectsOfTheSameNameLiveInGitAndDatabaseRepositories() {
        String twin = "TwinProject";
        String deployed = "DeployedProject";
        EditorPage editorPage = login();
        addDatabaseRepository(editorPage, DESIGN1);
        RepositoryPage repositoryPage = openRepositoryTab(editorPage);
        repositoryPage.createProject(TabName.TEMPLATE, twin, TEMPLATE);
        repositoryPage.createProject(TabName.TEMPLATE, deployed, TEMPLATE);

        repositoryPage.openProjectsList().createProject(TabName.TEMPLATE, twin, TEMPLATE, false);
        CreateNewProjectComponent wizard = repositoryPage.getCreateNewProjectComponent().selectRepository(DESIGN1);
        assertThat(wizard.isPathInRepositoryVisible())
                .as("A database repository has no folders, so the wizard does not ask for a path")
                .isFalse();
        ProjectDetailPage inDatabase = submitNewProject(repositoryPage);
        assertProject(inDatabase, DESIGN1, CLOSED);
        repositoryPage.closeAllMessages();
        inDatabase.clickHeaderAction("Open");
        assertThat(inDatabase.getErrorNotification())
                .as("A project is not opened while its namesake of another repository is opened")
                .contains(SAME_NAME_REFUSAL);
        assertProject(inDatabase, DESIGN1, CLOSED);
        assertProject(repositoryPage.openProjectsList().openProjectDetailByState(twin, true), DESIGN, NO_CHANGES);

        repositoryPage.openProjectsList().clickCopyAction(deployed)
                .setAsNewProject()
                .setNewProjectName(deployed)
                .selectRepository(DESIGN1)
                .clickCopyButton();
        repositoryPage.fillCommitInfo();
        assertProject(repositoryPage.openProjectsList().openProjectDetailByState(deployed, false), DESIGN1, CLOSED);
        ProjectDetailPage original = repositoryPage.openProjectsList().openProjectDetailByState(deployed, true);
        assertProject(original, DESIGN, NO_CHANGES);

        original.clickHeaderAction("Deploy");
        DeployModalComponent deployModal = new DeployModalComponent();
        deployModal.deployWithAllFields(DEPLOYMENT_REPOSITORY, deployed, "Deployed next to its copy");
        assertThat(deployModal.getSuccessNotificationText())
                .as("The project with a copy of the same name is deployed")
                .contains("Project \"" + deployed + "\" has been deployed.");
        DeploymentsHomePage deployments = new DeploymentsHomePage();
        assertThat(WaitUtil.waitForCondition(() -> deployments.open().getVisibleDeploymentNames().contains(deployed),
                15_000, 500, "Waiting for the deployment to be listed"))
                .as("The deployment is listed in the deployment repository")
                .isTrue();
    }

    @Test
    @TestCaseId({"EPBDS-10985", "IPBQA-30700", "EPBDS-10490"})
    @Description("Opening a project offers to open its closed dependency of another design repository, checked by "
            + "default, and opens both, whether the project is kept in Git or in a database.")
    @AppContainerConfig(startParams = AppContainerStartParameters.DEFAULT_STUDIO_PARAMS)
    public void openingAProjectOpensItsDependencyOfAnotherRepository() {
        EditorPage editorPage = login();
        addGitRepository(editorPage, DESIGN1);
        addDatabaseRepository(editorPage, DESIGN2);
        RepositoryPage repositoryPage = openRepositoryTab(editorPage);
        assertProject(createFromArchive(repositoryPage, PROVIDER_ARCHIVE, PROVIDER, DESIGN), DESIGN, NO_CHANGES);

        assertDependencyIsOpenedWith(repositoryPage, "GitConsumer", DESIGN1);
        assertDependencyIsOpenedWith(repositoryPage, "DatabaseConsumer", DESIGN2);
    }

    private void assertDependencyIsOpenedWith(RepositoryPage repositoryPage, String consumerName, String consumerRepository) {
        createFromArchive(repositoryPage, CONSUMER_ARCHIVE, consumerName, consumerRepository)
                .clickHeaderAction("Close").waitForStatus(CLOSED);
        ProjectDetailPage provider = repositoryPage.openProjectsList().openProjectDetail(PROVIDER);
        provider.clickHeaderAction("Close").waitForStatus(CLOSED);

        ProjectDetailPage consumer = repositoryPage.openProjectsList().openProjectDetail(consumerName);
        assertProject(consumer, consumerRepository, CLOSED);
        consumer.clickHeaderAction("Open");
        OpenProjectDialogComponent openConsumer = new OpenProjectDialogComponent().waitForVisible();
        assertThat(openConsumer.isOpenDependenciesChecked())
                .as("Opening %s of %s offers, checked by default, to open its dependency of %s",
                        consumerName, consumerRepository, DESIGN)
                .isTrue();
        openConsumer.open();

        assertProject(consumer, consumerRepository, NO_CHANGES);
        assertProject(repositoryPage.openProjectsList().openProjectDetail(PROVIDER), DESIGN, NO_CHANGES);
    }

    private EditorPage login() {
        return new LoginService(DriverPool.getPage()).login(UserService.getUser(User.ADMIN));
    }

    private RepositoryPage openRepositoryTab(EditorPage editorPage) {
        return editorPage.getTabSwitcherComponent().selectTab(TabSwitcherComponent.TabName.REPOSITORY);
    }

    private void addGitRepository(EditorPage editorPage, String expectedName) {
        RepositoriesPageComponent repositories = openRepositoriesPage(editorPage);
        repositories.addDesignRepository(expectedName);
        repositories.applyChangesAndRelogin(User.ADMIN);
    }

    private void addDatabaseRepository(EditorPage editorPage, String expectedName) {
        PostgreSQLContainer<?> postgres = deployInfra.getPostgresContainer();
        String jdbcUrl = "jdbc:postgresql://postgres:5432/" + postgres.getDatabaseName();
        RepositoriesPageComponent repositories = openRepositoriesPage(editorPage);
        repositories.addDesignRepository(expectedName);
        repositories.setDesignRepositoryType("Database JDBC");
        WaitUtil.requireCondition(() -> repositories.getDesignRepositoryUrl().startsWith("jdbc:"), 15_000, 250,
                "Waiting for the form to be filled with the defaults of a database repository");
        repositories.setDesignRepositoryJdbcUrl(jdbcUrl);
        assertThat(repositories.getDesignRepositoryUrl())
                .as("The URL field holds only the address of the database")
                .isEqualTo(jdbcUrl);
        repositories.setSecureConnection(true);
        repositories.setDesignRepositoryLogin(postgres.getUsername());
        repositories.setDesignRepositoryPassword(postgres.getPassword());
        repositories.applyChangesAndRelogin(User.ADMIN);
    }

    private RepositoriesPageComponent openRepositoriesPage(EditorPage editorPage) {
        return editorPage.openUserMenu().navigateToAdministration().navigateToRepositoriesPage();
    }

    private ProjectDetailPage createFromExcel(RepositoryPage repositoryPage, String workbook, String projectName,
                                              String repositoryName, String path) {
        repositoryPage.openProjectsList().getCreateProjectLink().click();
        repositoryPage.getCreateNewProjectComponent()
                .selectMethod(TabName.EXCEL_FILES)
                .uploadExcelFile(workbook)
                .setProjectName(projectName)
                .selectRepository(repositoryName)
                .setPathInRepository(path);
        return submitNewProject(repositoryPage);
    }

    private ProjectDetailPage createFromArchive(RepositoryPage repositoryPage, String archive, String projectName,
                                                String repositoryName) {
        repositoryPage.openProjectsList().getCreateProjectLink().click();
        repositoryPage.getCreateNewProjectComponent().createProjectFromZip(archive, projectName, repositoryName);
        return waitForCreatedProject(repositoryPage);
    }

    private ProjectDetailPage submitNewProject(RepositoryPage repositoryPage) {
        repositoryPage.getCreateNewProjectComponent().clickCreate();
        return waitForCreatedProject(repositoryPage);
    }

    private ProjectDetailPage waitForCreatedProject(RepositoryPage repositoryPage) {
        repositoryPage.fillCommitInfo();
        ProjectDetailPage created = new ProjectDetailPage();
        created.getProjectId();
        repositoryPage.waitUntilSpinnerLoaded();
        return created;
    }

    private void assertProject(ProjectDetailPage project, String repositoryName, String status) {
        assertThat(project.getOverviewRepository())
                .as("The project shown is the one of the repository")
                .isEqualTo(repositoryName);
        assertThat(project.waitForStatus(status))
                .as("Status of the project of %s", repositoryName)
                .isEqualTo(status);
    }

    private void assertPath(ProjectDetailPage project, String path) {
        assertThat(project.getOverviewPath())
                .as("The project is created at the chosen path")
                .isEqualTo(path);
    }

    private void assertOnlyWorkbook(ProjectDetailPage project, String workbook) {
        assertThat(project.getListedFilePaths())
                .as("The project holds only the workbook it was created from, and no file of its namesake")
                .containsExactly("rules/" + workbook);
    }
}
