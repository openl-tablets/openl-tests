package tests.ui.webstudio.repository;

import configuration.annotations.Description;
import configuration.annotations.TestCaseId;
import configuration.annotations.AppContainerConfig;
import configuration.appcontainer.AppContainerStartParameters;
import configuration.driver.DriverPool;
import domain.serviceclasses.constants.User;
import domain.ui.webstudio.pages.mainpages.DeploymentWorkspacePage;
import domain.ui.webstudio.pages.mainpages.DeploymentsHomePage;
import helpers.service.DeployFixtureService;
import helpers.service.LoginService;
import helpers.service.UserService;
import org.testng.annotations.Test;
import tests.BaseTest;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

public class TestDeploymentWorkspaceUi extends BaseTest {

    private static final String UNKNOWN_DEPLOYMENT = DeployFixtureService.PRIMARY_REPOSITORY_ID + ":NeverDeployed";

    private final DeployFixtureService deployFixture = new DeployFixtureService();

    @Override
    protected Map<String, String> additionalContainerFiles() {
        return deployFixture.containerFiles();
    }

    @Override
    protected void startAuxiliaryContainers() {
        deployFixture.start();
    }

    @Override
    protected void stopAuxiliaryContainers() {
        deployFixture.stop();
    }

    @Test
    @TestCaseId("IPBQA-33013")
    @Description("EPBDS-16403: a well-formed deployment id that names no existing deployment must say in place "
            + "that the deployment is not found rather than show a broken detail screen, offer the way back to "
            + "the Deployments list, and the list must keep working afterwards.")
    @AppContainerConfig(startParams = AppContainerStartParameters.DEPLOY_STUDIO_PARAMS)
    public void testUnknownDeploymentIdShowsNotFoundPage() {
        new LoginService(DriverPool.getPage()).login(UserService.getUser(User.ADMIN));
        DeploymentsHomePage deployments = new DeploymentsHomePage().open();
        assertThat(deployments.isEmptyShown(10000))
                .as("Precondition: the deployment repository must be configured and empty")
                .isTrue();

        String unknownId = Base64.getUrlEncoder()
                .encodeToString(UNKNOWN_DEPLOYMENT.getBytes(StandardCharsets.UTF_8));
        DeploymentWorkspacePage workspace = new DeploymentWorkspacePage().openById(unknownId);

        assertThat(workspace.isMissingDeploymentShown(10000))
                .as("An unknown deployment id must say in place that the deployment is not found")
                .isTrue();
        assertThat(workspace.getMissingDeploymentText())
                .as("The message for an unknown deployment id")
                .contains("Deployment not found.");
        assertThat(workspace.isBackToDeploymentsShown(5000))
                .as("The message must offer the way back to the Deployments list")
                .isTrue();

        deployments = workspace.backToDeployments();
        assertThat(deployments.isEmptyShown(10000))
                .as("The Deployments list must keep working after the unknown deployment id")
                .isTrue();
    }
}
