package tests.ui.webstudio.repository;

import configuration.annotations.Description;
import configuration.annotations.TestCaseId;
import configuration.annotations.AppContainerConfig;
import configuration.appcontainer.AppContainerStartParameters;
import configuration.driver.DriverPool;
import domain.serviceclasses.constants.User;
import domain.ui.webstudio.components.admincomponents.RepositoriesPageComponent;
import domain.ui.webstudio.components.common.CreateNewProjectComponent;
import domain.ui.webstudio.components.common.CreateNewProjectComponent.TabName;
import domain.ui.webstudio.components.common.TabSwitcherComponent;
import domain.ui.webstudio.components.editortabcomponents.EditProjectDialogComponent;
import domain.ui.webstudio.components.repositorytabcomponents.CopyProjectDialogComponent;
import domain.ui.webstudio.components.repositorytabcomponents.DeployModalComponent;
import domain.ui.webstudio.components.repositorytabcomponents.OpenProjectDialogComponent;
import domain.ui.webstudio.pages.mainpages.AdminPage;
import domain.ui.webstudio.pages.mainpages.DeploymentsHomePage;
import domain.ui.webstudio.pages.mainpages.EditorPage;
import domain.ui.webstudio.pages.mainpages.ProjectDetailPage;
import domain.ui.webstudio.pages.mainpages.RepositoryPage;
import helpers.service.DeployInfrastructureService;
import helpers.service.LoginService;
import helpers.service.UserService;
import helpers.utils.DbVerificationUtil;
import helpers.utils.WaitUtil;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testng.ITestResult;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;
import tests.BaseTest;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

public class TestMultipleDesignRepositoriesWithPostgres extends BaseTest {

    private static final String DESIGN = "Design";
    private static final String DESIGN1 = "Design1";
    private static final String DESIGN2 = "Design2";
    private static final String DEPLOYMENT_REPOSITORY = "Deployment";
    private static final String DEPLOYMENT_DATABASE_URL =
            "jdbc:h2:/opt/openl/local/repositories/deployment/db;AUTO_SERVER=TRUE;DB_CLOSE_DELAY=20";
    private static final String NO_CHANGES = "No Changes";
    private static final String IN_EDITING = "In Editing";
    private static final String CLOSED = "Closed";
    private static final String TEMPLATE = "Sample Project";
    private static final String TWIN = "TwinProject";
    private static final String FIRST_WORKBOOK = "TestRepositoryTableActions.Main.xls";
    private static final String SECOND_WORKBOOK = "TestRepositoryTableActions.rules.xls";
    private static final String PROVIDER = "Provider";
    private static final String PROVIDER_ARCHIVE = "DependenciesAcrossBranches_Provider.zip";
    private static final String CONSUMER = "DatabaseConsumer";
    private static final String CONSUMER_ARCHIVE = "DependenciesAcrossBranches_Consumer.zip";
    private static final String SAME_NAME_REFUSAL =
            "Cannot open two projects with the same name. Close the currently opened project and try again.";

    private static final Map<String, String> additionalContainerConfig = new HashMap<>();

    @Override
    protected Map<String, String> additionalContainerConfig() {
        return additionalContainerConfig;
    }
    private static final Map<String, String> additionalContainerFiles = new HashMap<>();

    @Override
    protected Map<String, String> additionalContainerFiles() {
        return additionalContainerFiles;
    }

    private DeployInfrastructureService deployInfra;

    private final String nameProjectDesign = "ProjectDesignRepo";
    private final String nameProjectDesign1 = "ProjectDesign1Repo";

    @Override
    @BeforeMethod
    public void beforeMethod(ITestResult result) {
        additionalContainerConfig.clear();
        additionalContainerFiles.clear();
        deployInfra = DeployInfrastructureService.builder().withPostgresAsSecurityDb().build();
        deployInfra.start();
        additionalContainerConfig.putAll(deployInfra.getContainerConfig());
        additionalContainerConfig.put("production-repository-configs", "production");
        additionalContainerConfig.put("repository.production.name", DEPLOYMENT_REPOSITORY);
        additionalContainerConfig.put("repository.production.factory", "repo-jdbc");
        additionalContainerConfig.put("repository.production.uri", DEPLOYMENT_DATABASE_URL);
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
    @TestCaseId({"IPBQA-30859", "EPBDS-10985", "IPBQA-30700", "EPBDS-10973", "EPBDS-10293", "EPBDS-10490"})
    @Description("Multiple Design Repositories: create/copy across Git repos with JDBC security DB. Projects keep their "
            + "statuses when a repository is added, projects of the same name created in Git and database repositories "
            + "stay apart, and a project of a database repository opens its dependency of a Git one.")
    @AppContainerConfig(startParams = AppContainerStartParameters.DEFAULT_STUDIO_PARAMS)
    public void testMultipleDesignRepositoriesWithPostgres() {
        EditorPage editorPage = new LoginService(DriverPool.getPage()).login(UserService.getUser(User.ADMIN));
        verifyPostgresContainsOpenLTables();

        editorPage.getTabSwitcherComponent().selectTab(TabSwitcherComponent.TabName.REPOSITORY);
        RepositoryPage repositoryPage = new RepositoryPage();
        repositoryPage.createProject(CreateNewProjectComponent.TabName.TEMPLATE, nameProjectDesign, "Example 1 - Bank Rating");
        String nameEditedProject = "EditedProject";
        repositoryPage.createProject(TabName.TEMPLATE, nameEditedProject, TEMPLATE);
        repositoryPage.openProjectDetail(nameEditedProject)
                .editOverviewDescriptionAndSave("Not saved yet").waitForStatus(IN_EDITING);

        AdminPage adminPage = editorPage.openUserMenu().navigateToAdministration();
        RepositoriesPageComponent reposPage = adminPage.navigateToRepositoriesPage();
        reposPage.addDesignRepository();
        assertThat(reposPage.getDesignRepositoryNameValue()).isEqualTo("Design1");
        assertThat(reposPage.getDesignRepositoryType()).isEqualTo("Git");
        assertThat(reposPage.getDesignRepositoryLocalPath()).contains("repositories/design1");
        reposPage.applyChangesAndRelogin(User.ADMIN);

        editorPage.getTabSwitcherComponent().selectTab(TabSwitcherComponent.TabName.REPOSITORY);
        repositoryPage = new RepositoryPage();
        assertProject(repositoryPage.openProjectsList().openProjectDetail(nameProjectDesign), DESIGN, NO_CHANGES);
        assertProject(repositoryPage.openProjectsList().openProjectDetail(nameEditedProject), DESIGN, IN_EDITING);
        repositoryPage.openProjectsList();
        repositoryPage.createProject(CreateNewProjectComponent.TabName.TEMPLATE, nameProjectDesign + "_check", "", false);
        CreateNewProjectComponent wizard = repositoryPage.getCreateNewProjectComponent();
        wizard.selectRepository("Design");
        assertThat(wizard.isPathInRepositoryVisible()).as("Path field should be shown for the Design repo").isTrue();
        wizard.selectRepository("Design1");
        assertThat(wizard.isPathInRepositoryVisible()).as("Path field should be shown for the Design1 repo").isTrue();
        repositoryPage.getCreateNewProjectComponent().cancelCreation();

        repositoryPage.createProject(CreateNewProjectComponent.TabName.TEMPLATE, nameProjectDesign1, "Example 2 - Corporate Rating", false);
        wizard = repositoryPage.getCreateNewProjectComponent();
        wizard.selectRepository("Design1").setPathInRepository("new").clickCreate();
        repositoryPage.fillCommitInfo();
        repositoryPage.waitUntilSpinnerLoaded();
        String design1RowName = nameProjectDesign1;
        ProjectDetailPage detail = repositoryPage.openProjectsList().openProjectDetail(design1RowName);
        assertThat(detail.getOverviewPath()).as("ProjectDesign1Repo path").contains("new");
        assertThat(detail.getOverviewRepository()).as("ProjectDesign1Repo repository").isEqualTo("Design1");
        repositoryPage.openProjectsList();

        String nameCopiedProjectToDesign1 = "nameCopiedProjectToDesign1";
        CopyProjectDialogComponent copyDialog = repositoryPage.clickCopyAction(nameProjectDesign);
        copyDialog.setAsNewProject().setNewProjectName(nameCopiedProjectToDesign1).selectRepository("Design1").setProjectFolder("copied").clickCopyButton();
        repositoryPage.fillCommitInfo();
        repositoryPage.waitUntilSpinnerLoaded();
        detail = repositoryPage.openProjectsList().openProjectDetail(nameCopiedProjectToDesign1);
        assertThat(detail.getOverviewRepository()).isEqualTo("Design1");
        repositoryPage.openProjectsList();

        String nameCopiedProjectFromDesign1 = "nameCopiedProjectFromDesign1";
        copyDialog = repositoryPage.clickCopyAction(design1RowName);
        copyDialog.setAsNewProject().setNewProjectName(nameCopiedProjectFromDesign1).selectRepository("Design").clickCopyButton();
        repositoryPage.fillCommitInfo();
        repositoryPage.waitUntilSpinnerLoaded();
        detail = repositoryPage.openProjectsList().openProjectDetail(nameCopiedProjectFromDesign1);
        assertThat(detail.getOverviewRepository()).isEqualTo("Design");
        repositoryPage.openProjectsList();

        copyDialog = repositoryPage.clickCopyAction(nameProjectDesign);
        copyDialog.setAsNewProject().setNewProjectName(nameProjectDesign).selectRepository("Design1").setProjectFolder("step7").clickCopyButton();
        repositoryPage.fillCommitInfo();
        repositoryPage.waitUntilSpinnerLoaded();

        detail = repositoryPage.openProjectsList().openProjectDetailByState(nameProjectDesign, true);
        assertThat(detail.getStatus()).as("Opened original status").isEqualTo("No Changes");
        detail = repositoryPage.openProjectsList().openProjectDetailByState(nameProjectDesign, false);
        assertThat(detail.getOverviewRepository()).isEqualTo("Design1");
        assertThat(detail.getStatus()).isEqualTo("Closed");

        repositoryPage.openProjectsList().openProjectByState(nameProjectDesign, false);
        assertThat(waitForDuplicateNameError())
                .as("Opening a second project with the same name must be blocked").isTrue();
        repositoryPage.closeAllMessages();

        copyDialog = repositoryPage.clickCopyActionByState(nameProjectDesign, true);
        copyDialog.setAsNewProject().setNewProjectName(nameProjectDesign).selectRepository("Design1").setProjectFolder("copied").clickCopyButton(false);
        assertThat(copyDialog.waitForErrors(5000)).anyMatch(e -> e.contains("already exists"));
        copyDialog.clickCancelButton();

        repositoryPage.openProjectsList();
        repositoryPage.deleteProjectByState(nameProjectDesign, true)
                .enterDeletionComment("Removed by automated regression test")
                .acknowledgePermanentDeletion()
                .clickDelete();
        repositoryPage.openProjectsList();

        repositoryPage.deleteProject(design1RowName)
                .enterDeletionComment("Removed by automated regression test")
                .acknowledgePermanentDeletion()
                .clickDelete();
        repositoryPage.openProjectsList();

        checkProjectsOfTheSameNameInGitRepositories(repositoryPage);
        addDatabaseRepository(editorPage);
        repositoryPage = editorPage.getTabSwitcherComponent().selectTab(TabSwitcherComponent.TabName.REPOSITORY);
        checkProjectOfTheSameNameInDatabaseRepository(repositoryPage);
        checkDeploymentNextToACopyOfTheSameName(repositoryPage);
        checkDependencyIsOpenedWithProjectOfDatabaseRepository(repositoryPage);
    }

    private void checkProjectsOfTheSameNameInGitRepositories(RepositoryPage repositoryPage) {
        ProjectDetailPage first = createFromExcel(repositoryPage, FIRST_WORKBOOK, TWIN, DESIGN, "test");
        assertProject(first, DESIGN, NO_CHANGES);
        assertPath(first, "test/" + TWIN);
        assertOnlyWorkbook(first, FIRST_WORKBOOK);

        ProjectDetailPage second = createFromExcel(repositoryPage, SECOND_WORKBOOK, TWIN, DESIGN1, "test");
        assertProject(second, DESIGN1, CLOSED);
        assertPath(second, "test/" + TWIN);
        assertOnlyWorkbook(second, SECOND_WORKBOOK);

        first = repositoryPage.openProjectsList().openProjectDetailByState(TWIN, true);
        assertProject(first, DESIGN, NO_CHANGES);
        first.clickHeaderAction("Close").waitForStatus(CLOSED);

        repositoryPage.openProjectsList().ensureRepoFilterChecked(DESIGN1.toLowerCase());
        WaitUtil.requireCondition(
                () -> repositoryPage.getAllVisibleProjectsInTable().stream().filter(TWIN::equals).count() == 1,
                15_000, 250, "Waiting for the list to hold only the project of the second repository");
        second = repositoryPage.openProjectDetail(TWIN);
        assertProject(second, DESIGN1, CLOSED);
        second.clickHeaderAction("Open").waitForStatus(NO_CHANGES);
        second.editOverviewDescriptionAndSave("Edited in the second repository");
        assertProject(second, DESIGN1, IN_EDITING);

        repositoryPage.openProjectsList().ensureRepoFilterChecked(DESIGN.toLowerCase());
        assertProject(repositoryPage.openProjectDetailByState(TWIN, false), DESIGN, CLOSED);
    }

    private void checkProjectOfTheSameNameInDatabaseRepository(RepositoryPage repositoryPage) {
        repositoryPage.openProjectsList();
        List.of(DESIGN, DESIGN1, DESIGN2).forEach(name -> repositoryPage.ensureRepoFilterChecked(name.toLowerCase()));
        repositoryPage.createProject(TabName.TEMPLATE, TWIN, TEMPLATE, false);
        CreateNewProjectComponent wizard = repositoryPage.getCreateNewProjectComponent().selectRepository(DESIGN2);
        assertThat(wizard.isPathInRepositoryVisible())
                .as("A database repository has no folders, so the wizard does not ask for a path")
                .isFalse();
        ProjectDetailPage inDatabase = submitNewProject(repositoryPage);
        assertProject(inDatabase, DESIGN2, CLOSED);

        repositoryPage.closeAllMessages();
        inDatabase.clickHeaderAction("Open");
        assertThat(inDatabase.getErrorNotification())
                .as("A project is not opened while its namesake of another repository is opened")
                .contains(SAME_NAME_REFUSAL);
        assertProject(inDatabase, DESIGN2, CLOSED);
        assertProject(repositoryPage.openProjectsList().openProjectDetailByState(TWIN, true), DESIGN1, IN_EDITING);
    }

    private void checkDeploymentNextToACopyOfTheSameName(RepositoryPage repositoryPage) {
        String deployed = "DeployedProject";
        repositoryPage.openProjectsList().createProject(TabName.TEMPLATE, deployed, TEMPLATE);
        repositoryPage.openProjectsList().clickCopyAction(deployed)
                .setAsNewProject()
                .setNewProjectName(deployed)
                .selectRepository(DESIGN2)
                .clickCopyButton();
        repositoryPage.fillCommitInfo();
        assertProject(repositoryPage.openProjectsList().openProjectDetailByState(deployed, false), DESIGN2, CLOSED);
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

    private void checkDependencyIsOpenedWithProjectOfDatabaseRepository(RepositoryPage repositoryPage) {
        ProjectDetailPage provider = createFromArchive(repositoryPage, PROVIDER_ARCHIVE, PROVIDER, DESIGN);
        assertProject(provider, DESIGN, NO_CHANGES);
        createFromArchive(repositoryPage, CONSUMER_ARCHIVE, CONSUMER, DESIGN2)
                .clickHeaderAction("Close").waitForStatus(CLOSED);
        repositoryPage.openProjectsList().openProjectDetail(PROVIDER).clickHeaderAction("Close").waitForStatus(CLOSED);

        ProjectDetailPage consumer = repositoryPage.openProjectsList().openProjectDetail(CONSUMER);
        assertProject(consumer, DESIGN2, CLOSED);
        consumer.clickHeaderAction("Open");
        OpenProjectDialogComponent openConsumer = new OpenProjectDialogComponent().waitForVisible();
        assertThat(openConsumer.isOpenDependenciesChecked())
                .as("Opening a project of a database offers, checked by default, to open its dependency of Git")
                .isTrue();
        openConsumer.open();
        assertProject(consumer, DESIGN2, NO_CHANGES);
        assertProject(repositoryPage.openProjectsList().openProjectDetail(PROVIDER), DESIGN, NO_CHANGES);
    }

    private void addDatabaseRepository(EditorPage editorPage) {
        PostgreSQLContainer<?> postgres = deployInfra.getPostgresContainer();
        String jdbcUrl = "jdbc:postgresql://postgres:5432/" + postgres.getDatabaseName();
        RepositoriesPageComponent repositories = editorPage.openUserMenu().navigateToAdministration()
                .navigateToRepositoriesPage();
        repositories.addDesignRepository(DESIGN2);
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

    private boolean waitForDuplicateNameError() {
        return WaitUtil.waitForCondition(
                () -> DriverPool.getPage().locator("xpath=//div[contains(@class,'ant-notification-notice')]"
                        + "[contains(normalize-space(.),'Cannot open two projects with the same name')]").count() > 0,
                10000, 500, "Waiting for the duplicate-name error notification");
    }

    private void verifyPostgresContainsOpenLTables() {
        PostgreSQLContainer<?> pg = deployInfra.getPostgresContainer();
        List<String> tables = DbVerificationUtil.queryTableNames(
                pg.getJdbcUrl(), pg.getUsername(), pg.getPassword(),
                "SELECT table_name FROM information_schema.tables WHERE table_schema = 'public' AND table_name LIKE 'openl_%' ORDER BY table_name");
        assertThat(tables)
                .as("PostgreSQL should contain OpenL security tables")
                .isNotEmpty()
                .anyMatch(t -> t.contains("openl_users"))
                .anyMatch(t -> t.contains("openl_groups"));
    }
}
