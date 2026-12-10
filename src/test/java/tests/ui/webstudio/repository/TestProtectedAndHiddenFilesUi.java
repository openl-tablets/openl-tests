package tests.ui.webstudio.repository;

import configuration.annotations.AppContainerConfig;
import configuration.annotations.Description;
import configuration.annotations.KnownIssue;
import configuration.annotations.TestCaseId;
import configuration.appcontainer.AppContainerStartParameters;
import configuration.driver.DriverPool;
import domain.api.StudioMcpMethod;
import domain.serviceclasses.constants.User;
import domain.ui.webstudio.components.common.SettingsMenuComponent;
import domain.ui.webstudio.components.common.TabSwitcherComponent;
import domain.ui.webstudio.components.projectdetail.ProjectHistoryTabComponent;
import domain.ui.webstudio.components.repositorytabcomponents.DeployModalComponent;
import domain.ui.webstudio.pages.mainpages.ProjectDetailPage;
import domain.ui.webstudio.pages.mainpages.RepositoryPage;
import helpers.service.AppContainerFileService;
import helpers.service.LoginService;
import helpers.service.UserService;
import helpers.utils.WaitUtil;
import helpers.utils.ZipUtil;
import org.testng.annotations.Test;
import tests.BaseTest;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

public class TestProtectedAndHiddenFilesUi extends BaseTest {

    private static final String PROJECT = "ProtectedAndHiddenFiles";
    private static final String ARCHIVE = "ProtectedAndHiddenFiles.zip";
    private static final String DESIGN = "Design";
    private static final String DEPLOYMENT_REPOSITORY = "Deployment";
    private static final String DEPLOYMENTS_FOLDER = "/opt/openl/local/deployments";
    private static final String DEPLOYMENT = "ProtectedFilesDeployment";
    private static final String POM = "pom.xml";
    private static final String MANIFEST = "META-INF/MANIFEST.MF";
    private static final String ARCHIVE_MANIFEST_MARK = "the archive of TestProtectedAndHiddenFilesUi";
    private static final String POM_SAVED = "Add pom.xml";
    private static final String CREATED = "Project " + PROJECT + " is created.";
    private static final String TOKEN_NAME = "aqa-protected-files";
    private static final String SAVED_VERSION = "1.0.1";
    private static final String MCP_VERSION = "1.0.2";
    private static final int DEPLOY_TIMEOUT_MS = 30000;
    private static final Pattern FILE_VERSION = Pattern.compile("version: (\\S+)");

    private static final String POM_TEXT = """
            <project>
                <modelVersion>4.0.0</modelVersion>
                <groupId>org.openl.tests</groupId>
                <artifactId>protected-and-hidden-files</artifactId>
                <version>%s</version>
            </project>""";

    private static final String DEPLOYMENT_LEAVES_POM_OUT = "The deployment leaves pom.xml out";

    @Override
    protected Map<String, String> additionalContainerConfig() {
        return Map.of(
                "production-repository-configs", "production",
                "repository.production.name", DEPLOYMENT_REPOSITORY,
                "repository.production.factory", "repo-file",
                "repository.production.uri", DEPLOYMENTS_FOLDER
        );
    }

    @Test
    @TestCaseId({"IPBQA-33091", "EPBDS-17310"})
    @Description("A project created from an archive keeps neither the protected pom.xml and META-INF/MANIFEST.MF nor "
            + "the system files of the archive; rules.xml, rules-deploy.xml and tags.properties are hidden in the "
            + "projects tree until Show All Files is on, whose tooltip names the hidden and protected files; pom.xml "
            + "added and edited in OpenL Studio is listed with Show All Files on, its save is a technical revision on "
            + "top of the history, the export of the project leaves it out, and the MCP server built into OpenL Studio "
            + "lists, reads and writes pom.xml and rules.xml like any other file")
    @AppContainerConfig(startParams = AppContainerStartParameters.STUDIO_GIT)
    public void testProtectedAndHiddenFilesOfAProject() {
        RepositoryPage repositoryPage = createProjectFromArchive();
        assertListed(repositoryPage, List.of("rules/Main.xlsx"),
                "By default the projects tree lists only the rules of the project");

        SettingsMenuComponent settings = new SettingsMenuComponent();
        assertThat(settings.getShowHiddenFilesTooltipLines())
                .as("The tooltip of Show All Files names the hidden and the protected files, one per line")
                .containsExactly("rules.xml", "rules-deploy.xml", "tags.properties", POM, MANIFEST);
        settings.set(SettingsMenuComponent.Setting.SHOW_HIDDEN_FILES, true);
        assertListed(repositoryPage, List.of("rules-deploy.xml", "rules.xml", "rules/Main.xlsx", "tags.properties"),
                "Show All Files adds the hidden files; the archive brought neither the protected files nor .DS_Store");
        settings.set(SettingsMenuComponent.Setting.SHOW_HIDDEN_FILES, false);
        assertListed(repositoryPage, List.of("rules/Main.xlsx"),
                "Without Show All Files the hidden files are left out again");

        addPom(repositoryPage);
        ProjectDetailPage saved = assertListed(repositoryPage,
                List.of(POM, "rules-deploy.xml", "rules.xml", "rules/Main.xlsx", "tags.properties"),
                "pom.xml added in OpenL Studio is listed with Show All Files on");
        assertThat(saved.readFileText(POM))
                .as("pom.xml keeps the text written in OpenL Studio")
                .contains("<version>" + SAVED_VERSION + "</version>");

        ProjectHistoryTabComponent history = saved.getHistoryTab();
        List<String> expectedRevisions = List.of(POM_SAVED, CREATED);
        WaitUtil.waitForCondition(() -> history.getShownRevisionDescriptions().equals(expectedRevisions), 10000, 300,
                "Waiting for the history to list the save of pom.xml");
        assertThat(history.getShownRevisionDescriptions())
                .as("The save that adds only pom.xml is listed on top of the history")
                .containsExactlyElementsOf(expectedRevisions);
        assertThat(history.getShownTechnicalRevisionDescriptions())
                .as("The save that changes only pom.xml is a technical revision")
                .containsExactly(POM_SAVED);

        assertThat(ZipUtil.listFiles(saved.openExportDialog().clickExportAndDownload()))
                .as("The export carries the hidden files and leaves pom.xml out")
                .containsExactlyInAnyOrder("rules.xml", "rules-deploy.xml", "tags.properties", "rules/Main.xlsx");

        String projectId = saved.getProjectId();
        String token = repositoryPage.openUserMenu().navigateToPersonalAccessTokens()
                .createToken(TOKEN_NAME, "No expiration");
        StudioMcpMethod mcp = new StudioMcpMethod();
        assertThat(mcp.callTool(token, "openl_search_project_files", Map.of("projectId", projectId, "from", "")))
                .as("The MCP server lists pom.xml and rules.xml")
                .contains("| " + POM + " |", "| rules.xml |");
        assertThat(mcp.callTool(token, "openl_search_project_files",
                Map.of("projectId", projectId, "pattern", "META-INF/**", "recursive", true)))
                .as("The archive brought no META-INF/MANIFEST.MF into the project")
                .doesNotContain("MANIFEST.MF");
        assertThat(readFileWithMcp(mcp, token, projectId, "rules.xml"))
                .as("The MCP server reads rules.xml")
                .contains("<name>" + PROJECT + "</name>");
        String pom = readFileWithMcp(mcp, token, projectId, POM);
        assertThat(pom).as("The MCP server reads pom.xml").contains("<version>" + SAVED_VERSION + "</version>");
        mcp.callTool(token, "openl_write_project_file", Map.of("projectId", projectId, "path", POM,
                "content", POM_TEXT.formatted(MCP_VERSION), "version", fileVersion(pom)));
        assertThat(readFileWithMcp(mcp, token, projectId, POM))
                .as("The MCP server writes pom.xml")
                .contains("<version>" + MCP_VERSION + "</version>");
    }

    @Test
    @TestCaseId({"IPBQA-33091", "EPBDS-17310"})
    @Description("A deployment to a file system repository leaves out the pom.xml of a project kept in the Git design "
            + "repository and carries the manifest the deployment writes. Fails on EPBDS-17397: the deployment of a "
            + "Git design repository with mapped folders carries pom.xml.")
    @AppContainerConfig(startParams = AppContainerStartParameters.STUDIO_GIT)
    @KnownIssue(value = "EPBDS-17397", failsWith = DEPLOYMENT_LEAVES_POM_OUT)
    public void testDeploymentLeavesTheProtectedFilesOut() throws IOException, InterruptedException {
        RepositoryPage repositoryPage = createProjectFromArchive();
        addPom(repositoryPage);

        DeployModalComponent deploy = repositoryPage.openProjectsList().clickDeploy(PROJECT);
        deploy.waitForModal().selectRepository(DEPLOYMENT_REPOSITORY).fillDeploymentName(DEPLOYMENT).clickDeploy();
        assertThat(deploy.waitForSuccessNotificationText(DEPLOY_TIMEOUT_MS)).as("The project is deployed").isNotBlank();

        String projectFolder = deployedProjectFolder();
        assertThat(AppContainerFileService.execInContainer("cat", projectFolder + MANIFEST))
                .as("The deployment carries the manifest it writes, not the one of the archive")
                .contains("Implementation-Title: " + PROJECT)
                .doesNotContain(ARCHIVE_MANIFEST_MARK);
        assertThat(listDeployedFiles(projectFolder))
                .as(DEPLOYMENT_LEAVES_POM_OUT)
                .containsExactlyInAnyOrder(MANIFEST, "rules.xml", "rules-deploy.xml", "tags.properties",
                        "rules/Main.xlsx");
    }

    private RepositoryPage createProjectFromArchive() {
        RepositoryPage repositoryPage = new LoginService(DriverPool.getPage()).login(UserService.getUser(User.ADMIN))
                .getTabSwitcherComponent().selectTab(TabSwitcherComponent.TabName.REPOSITORY);
        repositoryPage.createProjectFromZipWithSelectRepo(PROJECT, ARCHIVE, DESIGN);
        return repositoryPage;
    }

    private static ProjectDetailPage openDetail(RepositoryPage repositoryPage) {
        return repositoryPage.openProjectsList().openProjectDetail(PROJECT);
    }

    private static ProjectDetailPage assertListed(RepositoryPage repositoryPage, List<String> expected, String because) {
        ProjectDetailPage detail = openDetail(repositoryPage);
        WaitUtil.waitForCondition(() -> detail.getListedFilePaths().equals(expected), 10000, 300,
                "Waiting until " + because);
        assertThat(detail.getListedFilePaths()).as(because).containsExactlyElementsOf(expected);
        return detail;
    }

    private static void addPom(RepositoryPage repositoryPage) {
        new SettingsMenuComponent().set(SettingsMenuComponent.Setting.SHOW_HIDDEN_FILES, true);
        openDetail(repositoryPage)
                .createTextFile(POM)
                .writeFileText(POM, POM_TEXT.formatted(SAVED_VERSION));
        repositoryPage.openProjectsList().saveProject(PROJECT, POM_SAVED);
    }

    private static String deployedProjectFolder() throws IOException, InterruptedException {
        List<String> found = AppContainerFileService.execInContainer("find", DEPLOYMENTS_FOLDER, "-type", "d",
                "-path", "*/" + DEPLOYMENT + "/" + PROJECT).lines().filter(path -> !path.isBlank()).toList();
        assertThat(found).as("The deployment repository holds one folder of the deployed project").hasSize(1);
        return found.getFirst() + "/";
    }

    private static List<String> listDeployedFiles(String projectFolder) throws IOException, InterruptedException {
        return AppContainerFileService.execInContainer("find", projectFolder, "-type", "f").lines()
                .filter(path -> !path.isBlank())
                .map(path -> path.substring(projectFolder.length()))
                .toList();
    }

    private static String readFileWithMcp(StudioMcpMethod mcp, String token, String projectId, String path) {
        return mcp.callTool(token, "openl_read_project_file", Map.of("projectId", projectId, "path", path));
    }

    private static String fileVersion(String readAnswer) {
        Matcher matcher = FILE_VERSION.matcher(readAnswer);
        if (!matcher.find()) {
            throw new IllegalStateException("The MCP server answered no file version: " + readAnswer);
        }
        return matcher.group(1);
    }
}
