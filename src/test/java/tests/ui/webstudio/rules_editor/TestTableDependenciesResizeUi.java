package tests.ui.webstudio.rules_editor;

import configuration.annotations.AppContainerConfig;
import configuration.annotations.Description;
import configuration.annotations.TestCaseId;
import configuration.appcontainer.AppContainerStartParameters;
import configuration.driver.DriverPool;
import domain.serviceclasses.constants.User;
import domain.ui.webstudio.components.editortabcomponents.TableDependenciesGraphComponent;
import domain.ui.webstudio.components.editortabcomponents.TableDependenciesGraphComponent.DrawnBox;
import domain.ui.webstudio.components.editortabcomponents.TableDependenciesGraphComponent.HandlePosition;
import domain.ui.webstudio.pages.mainpages.EditorPage;
import helpers.service.WorkflowService;
import org.assertj.core.api.SoftAssertions;
import org.testng.annotations.Test;
import tests.BaseTest;

import static org.assertj.core.api.Assertions.within;

public class TestTableDependenciesResizeUi extends BaseTest {

    private static final String WORKBOOK = "TableDependenciesResize.xlsx";
    private static final String MODULE = "TableDependenciesResize";
    private static final String LONG_TABLE = "calculateLoyaltyDiscountForPremiumSubscriptionHoldersWithLongTenure";
    private static final String DISPATCHER = "taxRate";
    private static final String DATATYPE = "Customer";
    private static final String LEFT = "Left edge: the Left and Right arrow keys move it";
    private static final String RIGHT = "Right edge: the Left and Right arrow keys move it";
    private static final String TOP_LEFT = "Top left corner: the arrow keys move it";
    private static final String BOTTOM_RIGHT = "Bottom right corner: the arrow keys move it";
    private static final String[] BOX_HANDLES = {
            TOP_LEFT,
            "Top edge: the Up and Down arrow keys move it",
            "Top right corner: the arrow keys move it",
            RIGHT,
            BOTTOM_RIGHT,
            "Bottom edge: the Up and Down arrow keys move it",
            "Bottom left corner: the arrow keys move it",
            LEFT};
    private static final String LEGEND_HINT =
            "Drag the handles of the selected box, or press the arrow keys on one, to resize it";
    private static final double ARROW_STEP = 10;
    private static final double PIXEL = 1.5;
    private static final double STEP_TOLERANCE = 0.5;
    private static final String DEFAULT_MORE_LINE = "… +4 more";

    @Test
    @TestCaseId({"IPBQA-33110", "EPBDS-17344"})
    @Description("EPBDS-17344: the boxes of Table Dependencies are resized by the handles of the selected box. A table "
            + "and a dispatcher have handles on their sides, the name of a table wraps in a narrower box, which grows "
            + "taller. A data type box has handles on its corners and edges and lists as "
            + "many fields as fit, counting the rest as '… +N more', and the frame of the data model follows it. The "
            + "arrow keys on a handle reached with Tab move its edge 10 px of the graph at a time. Reset Size, offered "
            + "only for a resized box, restores its default size and place. The sizes are kept over a switch between "
            + "Current module and Whole project and are forgotten when the dialog is opened again.")
    @AppContainerConfig(startParams = AppContainerStartParameters.DEFAULT_STUDIO_PARAMS)
    public void testResizeBoxesOfTableDependencies() {
        String projectName = WorkflowService.loginCreateProjectFromExcelFile(User.ADMIN, WORKBOOK);
        EditorPage editorPage = new EditorPage();
        editorPage.getEditorLeftProjectModuleSelectorComponent().selectModule(projectName, MODULE);
        editorPage.getProblemsPanelComponent().waitForCompilationToComplete();
        editorPage.getEditorToolbarPanelComponent().clickMore().clickTableDependencies();
        TableDependenciesGraphComponent graph = new TableDependenciesGraphComponent(DriverPool.getPage());

        SoftAssertions softly = new SoftAssertions();
        softly.assertThat(graph.getSummary())
                .as("The graph counts the calls of applyDiscount and the versions of the taxRate dispatcher")
                .containsPattern("\\b6 tables\\b")
                .containsPattern("\\b4 dependencies\\b");
        softly.assertThat(graph.getLegendResizeHint())
                .as("The legend says that the handles of the selected box resize it")
                .isEqualTo(LEGEND_HINT);

        checkTableResizeAndReset(graph, softly);
        checkArrowKeysOnTableHandle(graph, softly);
        checkDispatcherHandles(graph, softly);
        DrawnBox resized = checkDatatypeResize(graph, softly);
        checkSizesKeptUntilReopened(editorPage, graph, resized, softly);
        softly.assertAll();
    }

    private void checkTableResizeAndReset(TableDependenciesGraphComponent graph, SoftAssertions softly) {
        graph.selectTable(LONG_TABLE);
        softly.assertThat(graph.getResizeHandles())
                .as("A table has handles on its left and right sides only")
                .containsExactly(LEFT, RIGHT);
        softly.assertThat(graph.isResetSizeOffered())
                .as("Reset Size is not offered for a box of its default size")
                .isFalse();
        HandlePosition left = graph.getHandlePosition(LEFT);
        HandlePosition right = graph.getHandlePosition(RIGHT);
        DrawnBox original = graph.getDrawnBox(LONG_TABLE);
        softly.assertThat(original.nameWraps())
                .as("The long name is cut short on one line in the default size")
                .isFalse();

        graph.dragHandle(RIGHT, -150, 0);
        softly.assertThat(graph.getHandlePosition(RIGHT).x())
                .as("The right edge follows the dragged handle")
                .isCloseTo(right.x() - 150, within(PIXEL));
        softly.assertThat(graph.isResetSizeOffered())
                .as("Reset Size is offered for a resized box")
                .isTrue();
        DrawnBox narrow = graph.getDrawnBox(LONG_TABLE);
        softly.assertThat(narrow.width())
                .as("The table is narrower than in its default size")
                .isLessThan(original.width());
        softly.assertThat(narrow.nameWraps())
                .as("The long name with no spaces wraps within the narrower table")
                .isTrue();
        softly.assertThat(narrow.height())
                .as("The narrower table grows as tall as its wrapped name")
                .isGreaterThan(original.height() * 2);
        softly.assertThat(graph.getHandlePosition(LEFT).x())
                .as("The left edge stays in place while the right one is dragged")
                .isCloseTo(left.x(), within(PIXEL));

        graph.resetSize();
        DrawnBox reset = graph.getDrawnBox(LONG_TABLE);
        softly.assertThat(reset.width())
                .as("Reset Size gives the table its default width back")
                .isCloseTo(original.width(), within(PIXEL));
        softly.assertThat(reset.height())
                .as("Reset Size gives the table its default height back")
                .isCloseTo(original.height(), within(PIXEL));
        softly.assertThat(reset.nameWraps())
                .as("After Reset Size the long name is cut short on one line again")
                .isFalse();
        softly.assertThat(graph.getHandlePosition(LEFT).x())
                .as("Reset Size puts the left edge of the table where it stood before the resize")
                .isCloseTo(left.x(), within(PIXEL));
        softly.assertThat(graph.getHandlePosition(RIGHT).x())
                .as("Reset Size puts the right edge of the table where it stood before the resize")
                .isCloseTo(right.x(), within(PIXEL));
        softly.assertThat(graph.isResetSizeOffered())
                .as("Reset Size is not offered after the table got its default size back")
                .isFalse();
    }

    private void checkArrowKeysOnTableHandle(TableDependenciesGraphComponent graph, SoftAssertions softly) {
        double width = graph.getDrawnBox(LONG_TABLE).width();

        graph.tabToHandle(RIGHT);
        double leftX = graph.getHandlePosition(LEFT).x();
        graph.pressOnFocusedHandle("ArrowRight");
        softly.assertThat(graph.getDrawnBox(LONG_TABLE).width())
                .as("The Right arrow on the right handle widens the table by one step of 10 px of the graph")
                .isCloseTo(width + ARROW_STEP, within(STEP_TOLERANCE));
        graph.pressOnFocusedHandle("ArrowRight");
        softly.assertThat(graph.getDrawnBox(LONG_TABLE).width())
                .as("A second Right arrow widens the table by one more step")
                .isCloseTo(width + 2 * ARROW_STEP, within(STEP_TOLERANCE));
        graph.pressOnFocusedHandle("ArrowLeft");
        softly.assertThat(graph.getDrawnBox(LONG_TABLE).width())
                .as("The Left arrow on the right handle takes one step back")
                .isCloseTo(width + ARROW_STEP, within(STEP_TOLERANCE));
        softly.assertThat(graph.getHandlePosition(LEFT).x())
                .as("The left edge stays in place while the arrow keys move the right one")
                .isCloseTo(leftX, within(PIXEL));
        graph.resetSize();
    }

    private void checkDispatcherHandles(TableDependenciesGraphComponent graph, SoftAssertions softly) {
        graph.selectTable(DISPATCHER);
        softly.assertThat(graph.getSelectedTags())
                .as("The picked taxRate is the dispatcher that selects a version, not one of the versions")
                .contains("Dispatcher");
        softly.assertThat(graph.getResizeHandles())
                .as("A dispatcher, like a table, has handles on its left and right sides only")
                .containsExactly(LEFT, RIGHT);
    }

    private DrawnBox checkDatatypeResize(TableDependenciesGraphComponent graph, SoftAssertions softly) {
        graph.selectTable(DATATYPE);
        softly.assertThat(graph.getResizeHandles())
                .as("A data type box has handles on its corners and in the middle of its edges")
                .containsExactlyInAnyOrder(BOX_HANDLES);
        DrawnBox original = graph.getDrawnBox(DATATYPE);
        softly.assertThat(original.lastLine())
                .as("In its default size the box of 16 fields lists 12 and counts the other 4 in the last line")
                .isEqualTo(DEFAULT_MORE_LINE);
        HandlePosition topLeft = graph.getHandlePosition(TOP_LEFT);
        HandlePosition bottomRight = graph.getHandlePosition(BOTTOM_RIGHT);

        graph.dragHandle(BOTTOM_RIGHT, 0, 80);
        DrawnBox taller = graph.getDrawnBox(DATATYPE);
        softly.assertThat(graph.getHandlePosition(BOTTOM_RIGHT).y())
                .as("The bottom edge follows the dragged corner")
                .isCloseTo(bottomRight.y() + 80, within(PIXEL));
        softly.assertThat(taller.lastLine())
                .as("The taller box lists every field, the last one included, with no '… +N more' line")
                .startsWith("accountManagerName");
        softly.assertThat(taller.frameHeight())
                .as("The frame of the data model grows around the taller box")
                .isGreaterThan(original.frameHeight());

        graph.resetSize();
        softly.assertThat(graph.getDrawnBox(DATATYPE).lastLine())
                .as("Reset Size gives the data type box its default size back, counting 4 more fields again")
                .isEqualTo(DEFAULT_MORE_LINE);

        graph.dragHandle(BOTTOM_RIGHT, -150, -100);
        DrawnBox smaller = graph.getDrawnBox(DATATYPE);
        HandlePosition topLeftNow = graph.getHandlePosition(TOP_LEFT);
        softly.assertThat(topLeftNow.x())
                .as("The left edge stays in place while the bottom right corner is dragged")
                .isCloseTo(topLeft.x(), within(PIXEL));
        softly.assertThat(topLeftNow.y())
                .as("The top edge stays in place while the bottom right corner is dragged")
                .isCloseTo(topLeft.y(), within(PIXEL));
        softly.assertThat(smaller.countedAsMore())
                .as("The smaller box counts in its last line more fields that do not fit than the default one")
                .isGreaterThan(original.countedAsMore());
        softly.assertThat(smaller.frameWidth())
                .as("The frame of the data model shrinks around the smaller box")
                .isLessThan(original.frameWidth());
        return smaller;
    }

    private void checkSizesKeptUntilReopened(EditorPage editorPage, TableDependenciesGraphComponent graph,
                                             DrawnBox resized, SoftAssertions softly) {
        graph.switchScope("Whole project");
        graph.selectTable(DATATYPE);
        DrawnBox inProject = graph.getDrawnBox(DATATYPE);
        softly.assertThat(inProject.width())
                .as("The resized box keeps its width on Whole project")
                .isCloseTo(resized.width(), within(PIXEL));
        softly.assertThat(inProject.height())
                .as("The resized box keeps its height on Whole project")
                .isCloseTo(resized.height(), within(PIXEL));
        softly.assertThat(inProject.lastLine())
                .as("The resized box lists the same fields on Whole project")
                .isEqualTo(resized.lastLine());

        graph.switchScope("Current module");
        graph.selectTable(DATATYPE);
        DrawnBox inModule = graph.getDrawnBox(DATATYPE);
        softly.assertThat(inModule.width())
                .as("The resized box keeps its width back on Current module")
                .isCloseTo(resized.width(), within(PIXEL));
        softly.assertThat(inModule.height())
                .as("The resized box keeps its height back on Current module")
                .isCloseTo(resized.height(), within(PIXEL));
        softly.assertThat(graph.isResetSizeOffered())
                .as("Reset Size is still offered for the resized box after the switch")
                .isTrue();

        graph.close();
        editorPage.getEditorToolbarPanelComponent().clickMore().clickTableDependencies();
        graph.waitForGraph();
        graph.selectTable(DATATYPE);
        softly.assertThat(graph.getDrawnBox(DATATYPE).lastLine())
                .as("The dialog opened again draws the box in its default size, counting 4 more fields")
                .isEqualTo(DEFAULT_MORE_LINE);
        softly.assertThat(graph.isResetSizeOffered())
                .as("Reset Size is not offered when the dialog is opened again")
                .isFalse();
    }
}
