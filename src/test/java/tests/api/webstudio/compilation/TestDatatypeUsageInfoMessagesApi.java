package tests.api.webstudio.compilation;

import configuration.annotations.AppContainerConfig;
import configuration.annotations.Description;
import configuration.annotations.TestCaseId;
import configuration.appcontainer.AppContainerStartParameters;
import domain.api.ProjectModulesMethod;
import domain.api.ProjectStatusMethod;
import domain.api.ProjectTestsMethod;
import domain.api.ProjectsMethod;
import domain.api.RepositoryProjectsMethod;
import helpers.utils.TestDataUtil;
import helpers.utils.WaitUtil;
import io.restassured.path.json.JsonPath;
import io.restassured.response.Response;
import org.testng.annotations.Test;
import tests.BaseTest;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

public class TestDatatypeUsageInfoMessagesApi extends BaseTest {

    private static final String PROJECT = "EPBDS-17338-info-only";
    private static final String ARCHIVE = "EPBDS-17338-info-only.zip";
    private static final String DESIGN_REPO = "design";
    private static final String RULES_MODULE = "Rating";
    private static final long TIMEOUT_MS = 120_000;
    private static final long POLL_MS = 500;
    private static final String UNUSED_AGENT_CODE =
            "INFO B4 Field 'agentCode' of datatype 'Policy' is not used in the current project.";
    private static final String UNUSED_STICKER_BEFORE =
            "INFO B5 Field 'sticker' of datatype 'Policy' is not used in the current project.";
    private static final String UNUSED_STICKER_AFTER =
            "INFO B4 Field 'sticker' of datatype 'Policy' is not used in the current project.";

    @Test
    @TestCaseId("EPBDS-17338")
    @Description("EPBDS-17338: A project whose only messages are the information messages about datatype fields no "
            + "table uses compiles with no problem and its tests pass; after a row of the Datatype table is removed, "
            + "the message points at the cell the name of the field moved to.")
    @AppContainerConfig(startParams = AppContainerStartParameters.DEFAULT_STUDIO_PARAMS)
    public void informationMessagesAloneLeaveTheProjectCompiledAndFollowAMovedRow() {
        String projectId = uploadAndOpenProject();
        String policyId = policyTableId(projectId);

        compile(projectId);
        JsonPath status = awaitStatusWith(projectId, List.of(UNUSED_AGENT_CODE, UNUSED_STICKER_BEFORE));
        assertThat(status.getString("compileState"))
                .as("A project whose only messages are information messages is compiled with no problem")
                .isEqualTo("ok");
        assertThat(status.getInt("compilation.messages.errors")).as("The project has no error").isZero();
        assertThat(status.getInt("compilation.messages.warnings"))
                .as("The information messages count as no warning").isZero();
        assertThat(messagesOf(status.getList("compilation.messages.items")))
                .as("Each field no table uses is told on the cell of its name")
                .containsExactly(UNUSED_AGENT_CODE, UNUSED_STICKER_BEFORE);
        assertThat(status.getList("compilation.messages.items.location.id", String.class))
                .as("Both messages point at the Datatype table Policy")
                .containsExactly(policyId, policyId);

        JsonPath tests = runTests(projectId);
        assertThat(tests.getInt("numberOfTests")).as("Every test case of the project runs").isEqualTo(2);
        assertThat(tests.getInt("numberOfFailures")).as("The information messages fail no test").isZero();

        Response removed = new ProjectsMethod().updateTable(projectId, policyId, Map.of(
                "tableType", "Datatype",
                "kind", "Datatype",
                "name", "Policy",
                "fields", List.of(Map.of("name", "state", "type", "String"),
                        Map.of("name", "sticker", "type", "String"))));
        assertThat(removed.getStatusCode()).as("The field agentCode is removed from Policy").isEqualTo(204);

        compile(projectId);
        awaitStatusWith(projectId, List.of(UNUSED_STICKER_AFTER));
        JsonPath table = new ProjectsMethod().getRawTable(projectId, policyId).jsonPath();
        assertThat(messagesOf(table.getList("messages")))
                .as("The message about sticker points at the cell its name moved to")
                .containsExactly(UNUSED_STICKER_AFTER);
        assertThat(cellValue(table, "B4"))
                .as("The cell the message points at holds the name of the field")
                .isEqualTo("sticker");
    }

    private static String uploadAndOpenProject() {
        Response uploaded = new RepositoryProjectsMethod()
                .uploadProject(DESIGN_REPO, PROJECT, TestDataUtil.getFile(ARCHIVE));
        assertThat(uploaded.getStatusCode()).as("The project archive is uploaded").isEqualTo(200);
        String projectId = uploaded.jsonPath().getString("id");
        assertThat(new ProjectsMethod().openProject(projectId).getStatusCode())
                .as("The project is opened").isEqualTo(204);
        return projectId;
    }

    private static String policyTableId(String projectId) {
        Response tables = new ProjectsMethod().getProjectTables(projectId, "Policy");
        assertThat(tables.getStatusCode()).as("The tables of the project are listed").isEqualTo(200);
        String policyId = tables.jsonPath().getString("content.find { it.kind == 'Datatype' }.id");
        assertThat(policyId).as("The project has the Datatype table Policy").isNotNull();
        return policyId;
    }

    private static void compile(String projectId) {
        assertThat(new ProjectModulesMethod(projectId).compileModule(RULES_MODULE).getStatusCode())
                .as("The compilation of the module, and with it of the project, starts").isEqualTo(202);
    }

    private static JsonPath awaitStatusWith(String projectId, List<String> expectedMessages) {
        ProjectStatusMethod statusApi = new ProjectStatusMethod();
        Optional<JsonPath> reached = WaitUtil.waitForResult(() -> {
            JsonPath status = statusApi.getStatus(projectId, false).jsonPath().setRootPath("compileStatus");
            String state = status.getString("compileState");
            boolean ended = state != null && !"compiling".equals(state) && !"idle".equals(state);
            return ended && expectedMessages.equals(messagesOf(status.getList("compilation.messages.items")))
                    ? Optional.of(status)
                    : Optional.empty();
        }, TIMEOUT_MS, POLL_MS, "the compilation tells " + expectedMessages);
        return reached.orElseGet(() -> statusApi.getStatus(projectId).jsonPath().setRootPath("compileStatus"));
    }

    private static JsonPath runTests(String projectId) {
        ProjectTestsMethod testsApi = new ProjectTestsMethod();
        assertThat(testsApi.runAllTests(projectId).getStatusCode()).as("The tests of the project start").isEqualTo(202);
        Optional<JsonPath> summary = WaitUtil.waitForResult(() -> {
            Response response = testsApi.getTestsSummary(projectId, false, 1, false);
            return response.getStatusCode() == 200 ? Optional.of(response.jsonPath()) : Optional.empty();
        }, TIMEOUT_MS, POLL_MS, "the tests of the project end");
        assertThat(summary).as("The tests of the project end").isPresent();
        return summary.get();
    }

    private static List<String> messagesOf(List<Map<String, Object>> items) {
        if (items == null) {
            return List.of();
        }
        return items.stream()
                .map(item -> item.get("severity") + " " + ((Map<?, ?>) item.get("location")).get("cell") + " "
                        + item.get("summary"))
                .toList();
    }

    private static String cellValue(JsonPath table, String cell) {
        List<List<Map<String, Object>>> rows = table.getList("source");
        return rows.stream()
                .flatMap(List::stream)
                .filter(source -> cell.equals(source.get("cell")))
                .map(source -> String.valueOf(source.get("value")))
                .findFirst()
                .orElse(null);
    }
}
