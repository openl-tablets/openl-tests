package tests.ui.webstudio.repository;

import configuration.annotations.AppContainerConfig;
import configuration.annotations.Description;
import configuration.annotations.TestCaseId;
import configuration.appcontainer.AppContainerStartParameters;
import configuration.driver.DriverPool;
import domain.serviceclasses.constants.User;
import domain.ui.webstudio.components.common.CreateNewProjectComponent;
import domain.ui.webstudio.components.common.TabSwitcherComponent;
import domain.ui.webstudio.components.repositorytabcomponents.ProjectsFilterRailComponent;
import domain.ui.webstudio.components.repositorytabcomponents.ProjectsFilterRailComponent.GroupPick;
import domain.ui.webstudio.pages.mainpages.EditorPage;
import domain.ui.webstudio.pages.mainpages.RepositoryPage;
import helpers.service.LoginService;
import helpers.service.UserService;
import helpers.utils.WaitUtil;
import org.testng.annotations.Test;
import tests.BaseTest;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;

import static domain.ui.webstudio.components.repositorytabcomponents.ProjectsFilterRailComponent.REPOSITORY_FILTER_GROUP;
import static domain.ui.webstudio.components.repositorytabcomponents.ProjectsFilterRailComponent.STATUS_FILTER_GROUP;
import static org.assertj.core.api.Assertions.assertThat;

public class TestProjectsFilterGroupPickAllUi extends BaseTest {

    private static final String OPENED_PROJECT = "PickAllOpened";
    private static final String CLOSED_PROJECT = "PickAllClosed";
    private static final String TEMPLATE = "Sample Project";
    private static final String REPOSITORY = "design";
    private static final String OPENED = "OPENED";
    private static final String CLOSED = "CLOSED";
    private static final String SELECT_ALL_STATUSES = "Select all values of Status";
    private static final String DESELECT_ALL_STATUSES = "Deselect all values of Status";
    private static final int SETTLED_MS = 10000;

    @Test
    @TestCaseId("EPBDS-17312")
    @Description("EPBDS-17312: the check box before the title of a filter group of the Projects page selects all "
            + "values of the group and, once all are selected, deselects them, keeping the picks of the other groups; "
            + "a dash shows that only some values are selected, also while the group is folded.")
    @AppContainerConfig(startParams = AppContainerStartParameters.DEFAULT_STUDIO_PARAMS)
    public void groupCheckBoxSelectsAndDeselectsAllValuesOfItsGroup() {
        EditorPage editorPage = new LoginService(DriverPool.getPage()).login(UserService.getUser(User.ADMIN));
        RepositoryPage repositoryPage = editorPage.getTabSwitcherComponent()
                .selectTab(TabSwitcherComponent.TabName.REPOSITORY);
        repositoryPage.createProject(CreateNewProjectComponent.TabName.TEMPLATE, OPENED_PROJECT, TEMPLATE);
        repositoryPage.createProject(CreateNewProjectComponent.TabName.TEMPLATE, CLOSED_PROJECT, TEMPLATE);
        repositoryPage.closeProject(CLOSED_PROJECT);
        repositoryPage.openProjectsList();
        ProjectsFilterRailComponent rail = repositoryPage.getFilterRail();

        assertEventually(() -> rail.getGroupPick(STATUS_FILTER_GROUP), GroupPick.EMPTY,
                "Precondition: no status is selected");
        assertEventually(() -> rail.getGroupPick(REPOSITORY_FILTER_GROUP), GroupPick.EMPTY,
                "Precondition: no repository is selected");
        assertEventually(() -> rail.getGroupPickLabel(STATUS_FILTER_GROUP), SELECT_ALL_STATUSES,
                "The check box of an unselected group offers to select all its values");

        rail.setStatusFilter(CLOSED, true);
        assertListedProjects(repositoryPage, List.of(CLOSED_PROJECT),
                "Precondition: the Closed status shows only the closed project");
        assertEventually(() -> rail.getGroupPick(STATUS_FILTER_GROUP), GroupPick.PARTIAL,
                "EPBDS-17312: a dash in the check box of the Status group shows that only some statuses are selected");

        rail.clickGroupPickBox(STATUS_FILTER_GROUP);
        assertStatusesChecked(rail, true,
                "EPBDS-17312: the check box of a partly selected group selects the rest of its values");
        assertEventually(() -> rail.getGroupPick(STATUS_FILTER_GROUP), GroupPick.CHECKED,
                "EPBDS-17312: the check box of a group with all values selected is checked, without a dash");
        assertEventually(() -> rail.getGroupPickLabel(STATUS_FILTER_GROUP), DESELECT_ALL_STATUSES,
                "EPBDS-17312: once all values are selected the check box offers to deselect them");
        assertListedProjects(repositoryPage, List.of(CLOSED_PROJECT, OPENED_PROJECT),
                "All statuses selected show the projects of every status");

        rail.clickGroupPickBox(REPOSITORY_FILTER_GROUP);
        assertEventually(() -> rail.isRepoFilterChecked(REPOSITORY), true,
                "EPBDS-17312: the check box of the Repository group selects its repository");
        assertEventually(() -> rail.getGroupPick(REPOSITORY_FILTER_GROUP), GroupPick.CHECKED,
                "EPBDS-17312: the check box of the Repository group is checked once its value is selected");

        rail.clickGroupPickBox(STATUS_FILTER_GROUP);
        assertStatusesChecked(rail, false,
                "EPBDS-17312: the check box of a group with all values selected deselects them");
        assertEventually(() -> rail.getGroupPick(STATUS_FILTER_GROUP), GroupPick.EMPTY,
                "EPBDS-17312: the check box of a group with no value selected is empty");
        assertEventually(() -> rail.getGroupPickLabel(STATUS_FILTER_GROUP), SELECT_ALL_STATUSES,
                "EPBDS-17312: once the values are deselected the check box offers to select them again");
        assertEventually(() -> rail.isRepoFilterChecked(REPOSITORY), true,
                "EPBDS-17312: deselecting the statuses keeps the pick of the Repository group");
        assertEventually(rail::isClearFiltersShown, true,
                "EPBDS-17312: the kept repository pick still filters the list, so Clear filters stays");

        rail.clickGroupPickBox(STATUS_FILTER_GROUP);
        assertStatusesChecked(rail, true,
                "EPBDS-17312: the check box of a group with no value selected selects all its values");
        assertEventually(() -> rail.getGroupPick(STATUS_FILTER_GROUP), GroupPick.CHECKED,
                "EPBDS-17312: the check box is checked once all values are selected from an empty group");

        rail.setStatusFilter(OPENED, false);
        assertEventually(() -> rail.getGroupPick(STATUS_FILTER_GROUP), GroupPick.PARTIAL,
                "Precondition: only the Closed status stays selected");
        rail.collapseFilterGroup(STATUS_FILTER_GROUP);
        assertEventually(() -> rail.isFilterGroupExpanded(STATUS_FILTER_GROUP), false,
                "Precondition: the Status group is folded");
        assertThat(rail.countFilterValuesOf(STATUS_FILTER_GROUP))
                .as("Precondition: the folded Status group lists none of its values")
                .isZero();
        assertEventually(() -> rail.getGroupPick(STATUS_FILTER_GROUP), GroupPick.PARTIAL,
                "EPBDS-17312: the folded Status group keeps the dash of its partly selected values");
        assertListedProjects(repositoryPage, List.of(CLOSED_PROJECT),
                "The folded Status group keeps filtering the list by the Closed status");
    }

    private void assertStatusesChecked(ProjectsFilterRailComponent rail, boolean checked, String expectation) {
        assertEventually(() -> List.of(rail.isStatusFilterChecked(OPENED), rail.isStatusFilterChecked(CLOSED)),
                List.of(checked, checked), expectation);
    }

    private void assertListedProjects(RepositoryPage repositoryPage, List<String> expected, String expectation) {
        assertEventually(() -> Set.copyOf(repositoryPage.getAllVisibleProjectsInTable()), Set.copyOf(expected),
                expectation);
    }

    private <T> void assertEventually(Supplier<T> read, T expected, String expectation) {
        List<T> reads = new ArrayList<>();
        WaitUtil.waitForCondition(() -> {
            reads.add(read.get());
            return expected.equals(reads.getLast());
        }, SETTLED_MS, 250, "Waiting for: " + expectation);
        assertThat(reads.getLast())
                .as(expectation)
                .isEqualTo(expected);
    }
}
