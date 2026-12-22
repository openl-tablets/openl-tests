package domain.ui.webstudio.components.editortabcomponents.toolbar;

import com.microsoft.playwright.Page;
import configuration.core.ui.WebElement;
import domain.ui.webstudio.components.BaseComponent;
import helpers.utils.WaitUtil;

import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * The breadcrumb strip of the module screen: Projects / repository / project / branch / module.
 *
 * <p>Each of the project, the branch and the module is a switcher: a trigger that opens a list with a search
 * box above it. The lists are rendered into a body-level dropdown, so their items are located at page level.
 */
public class EditorBreadcrumbsComponent extends BaseComponent {

    // The breadcrumbs head both screens a project is read on: the module's, which names its header, and
    // the project's own card, whose header is drawn inside the card and names nothing of its own.
    private static final String HEADER = "xpath=(//div[@data-testid='module-header']"
            + " | //div[@data-testid='project-detail'])[1]";
    private static final String OPEN_DROPDOWN = "xpath=//div[contains(@class,'ant-dropdown')][not(contains(@class,'ant-dropdown-hidden'))]";
    private static final String DIVIDER = "contains(@class,'ant-dropdown-menu-item-divider')";
    private static final String DROPDOWN_ITEMS = OPEN_DROPDOWN + "//li[contains(@class,'ant-dropdown-menu-item')]"
            + "[not(" + DIVIDER + ")]";
    private static final int PROBE_MS = 1000;

    @lombok.Getter
    private final WebElement allProjectsLink;
    private final WebElement projectName;
    private final WebElement projectTrigger;
    private final WebElement projectSearch;
    private final WebElement branchName;
    private final WebElement branchTrigger;
    private final WebElement branchSearch;
    private final WebElement branchSwitchConfirm;
    private final WebElement moduleTrigger;
    private final WebElement moduleSearch;
    private final WebElement dropdownItemTemplate;
    private final WebElement repositoryName;

    public EditorBreadcrumbsComponent(Page page) {
        this(new WebElement(page, HEADER, "moduleHeader"));
    }

    public EditorBreadcrumbsComponent(WebElement rootLocator) {
        super(rootLocator);
        allProjectsLink = new WebElement(page, HEADER + "//a[@href='/projects']", "breadcrumbsAllProjects");
        repositoryName = new WebElement(page, HEADER + "//a[@href='/projects']/following-sibling::span[not(@aria-hidden)][1]", "breadcrumbsRepository");
        projectName = new WebElement(page, HEADER + "//span[@data-testid='crumb-project']", "breadcrumbsProjectName");
        projectTrigger = new WebElement(page, HEADER + "//button[@data-testid='crumb-project-trigger']", "breadcrumbsProjectTrigger");
        projectSearch = new WebElement(page, "xpath=//input[@data-testid='crumb-project-search']", "breadcrumbsProjectSearch");
        branchName = new WebElement(page, HEADER + "//span[@data-testid='crumb-branch']", "breadcrumbsBranchName");
        branchTrigger = new WebElement(page, HEADER + "//button[@data-testid='crumb-branch-trigger']", "breadcrumbsBranchTrigger");
        branchSearch = new WebElement(page, "xpath=//input[@data-testid='crumb-branch-search']", "breadcrumbsBranchSearch");
        branchSwitchConfirm = new WebElement(page, "xpath=//button[@data-testid='crumb-branch-discard-switch-confirm']", "branchSwitchConfirm");
        moduleTrigger = new WebElement(page, HEADER + "//button[@data-testid='module-switcher-trigger']", "breadcrumbsModuleTrigger");
        moduleSearch = new WebElement(page, "xpath=//input[@data-testid='module-switcher-search']", "breadcrumbsModuleSearch");
        // A branch is listed under its name with the marks it carries — Default, Protected — beside it, so
        // the name is read from the part of the entry that holds it rather than from the whole entry.
        dropdownItemTemplate = new WebElement(page, OPEN_DROPDOWN
                + "//li[contains(@class,'ant-dropdown-menu-item')]"
                + "[normalize-space()='%1$s' or .//span[normalize-space()='%1$s']]", "breadcrumbsDropdownItem");
    }

    public void navigateToProjectsList() {
        if (allProjectsLink.isVisible(PROBE_MS)) {
            allProjectsLink.click();
            waitUntilSpinnerLoaded();
        }
    }

    public void navigateToProjectRoot(String projectName) {
        selectProjectInDropdown(projectName);
    }

    public void switchBranch(String branchName) {
        WaitUtil.retryOnException(() -> {
            pickInSwitcher(branchTrigger, branchSearch, branchName);
            confirmBranchSwitchIfAsked();
            waitUntilSpinnerLoaded();
            if (!getCurrentBranch().trim().equals(branchName)) {
                throw new RuntimeException("Branch did not switch to " + branchName + ", current: " + getCurrentBranch().trim());
            }
            return true;
        }, 20000, 500, "Switching branch to " + branchName);
    }

    public void selectBranchInDropdown(String branchName) {
        pickInSwitcher(branchTrigger, branchSearch, branchName);
        confirmBranchSwitchIfAsked();
    }

    /**
     * Confirms losing the working copy's own changes, which the switch asks about before it goes ahead.
     * A project with nothing unsaved is switched without asking, so the absence of the question is normal.
     */
    private void confirmBranchSwitchIfAsked() {
        if (branchSwitchConfirm.isVisible(PROBE_MS)) {
            branchSwitchConfirm.click();
        }
    }

    public String getCurrentBranch() {
        return branchName.isVisible(PROBE_MS) ? branchName.getText().replace("Default", "").trim() : "";
    }

    public List<String> getModuleSwitcherItems() {
        SwitcherList list = readSwitcherList(moduleTrigger, "module");
        return Stream.concat(list.beforeLine().stream(), list.afterLine().stream()).toList();
    }

    public SwitcherList getProjectSwitcherList() {
        return readSwitcherList(projectTrigger, "project");
    }

    public SwitcherList getBranchSwitcherList() {
        return readSwitcherList(branchTrigger, "branch");
    }

    public List<String> narrowProjectSwitcher(String text) {
        if (!projectSearch.isVisible(PROBE_MS)) {
            projectTrigger.clickWhenSettled();
        }
        fillSearch(projectSearch, text);
        String lowerText = text.toLowerCase();
        return WaitUtil.waitForResult(() -> Optional.of(namesIn(DROPDOWN_ITEMS))
                        .filter(names -> !names.isEmpty()
                                && names.stream().allMatch(name -> name.toLowerCase().contains(lowerText))),
                DEFAULT_TIMEOUT_MS, 200, "Waiting for the project switcher to narrow down to '" + text + "'")
                .orElseThrow(() -> new AssertionError("The project switcher did not narrow down to '" + text + "': "
                        + namesIn(DROPDOWN_ITEMS)));
    }

    public void chooseInOpenSwitcher(String name) {
        clickItem(name);
        waitForSwitcherClosed("'" + name + "' picked from the");
        waitUntilSpinnerLoaded();
    }

    private SwitcherList readSwitcherList(WebElement trigger, String switcher) {
        trigger.clickWhenSettled();
        new WebElement(page, DROPDOWN_ITEMS + "[1]", switcher + "SwitcherFirstItem").waitForVisible(DEFAULT_TIMEOUT_MS);
        WaitUtil.waitForStableSize(() -> page.locator(OPEN_DROPDOWN + "//li").count(), DEFAULT_TIMEOUT_MS, 300,
                "Waiting for the " + switcher + " switcher list to settle");
        SwitcherList list = new SwitcherList(namesIn(DROPDOWN_ITEMS + "[not(preceding-sibling::li[" + DIVIDER + "])]"),
                namesIn(DROPDOWN_ITEMS + "[preceding-sibling::li[" + DIVIDER + "]]"));
        closeSwitcher(switcher);
        return list;
    }

    private List<String> namesIn(String items) {
        return page.locator(items).allInnerTexts().stream().map(String::trim).toList();
    }

    private void closeSwitcher(String switcher) {
        page.keyboard().press("Escape");
        waitForSwitcherClosed("the " + switcher);
    }

    private void waitForSwitcherClosed(String switcher) {
        WaitUtil.requireCondition(() -> page.locator(OPEN_DROPDOWN).count() == 0, DEFAULT_TIMEOUT_MS, 200,
                "Waiting for " + switcher + " switcher to close");
    }

    public record SwitcherList(List<String> beforeLine, List<String> afterLine) {
    }

    public void selectModuleInDropdown(String moduleName) {
        WaitUtil.retryOnException(() -> {
            pickInSwitcher(moduleTrigger, moduleSearch, moduleName);
            return true;
        }, 10000, 500, "Selecting module " + moduleName + " from the breadcrumbs");
    }

    /**
     * Goes to the project through the breadcrumb. A reader already on that project's own card is where the
     * breadcrumb would take them, and the card carries no switcher to press.
     */
    public void selectProjectInDropdown(String projectName) {
        if (!projectTrigger.isVisible(PROBE_MS)) {
            return;
        }
        WaitUtil.retryOnException(() -> {
            pickInSwitcher(projectTrigger, projectSearch, projectName);
            return true;
        }, 10000, 500, "Selecting project " + projectName + " from the breadcrumbs");
        waitUntilSpinnerLoaded();
    }

    /** Opens a switcher, narrows its list by the name and picks it, the way a reader does. */
    private void pickInSwitcher(WebElement trigger, WebElement search, String name) {
        trigger.clickWhenSettled();
        fillSearch(search, name);
        clickItem(name);
    }

    private void fillSearch(WebElement search, String text) {
        if (search.isVisible(PROBE_MS)) {
            search.fill(text);
        }
    }

    private void clickItem(String name) {
        WebElement item = dropdownItemTemplate.format(name);
        item.waitForVisible(DEFAULT_TIMEOUT_MS);
        item.click();
    }

    public String getProjectName() {
        return getProjectName(PROBE_MS);
    }

    public String getProjectName(int timeoutInMillis) {
        return projectName.isVisible(timeoutInMillis) ? projectName.getText().trim() : "";
    }

    public String getModuleName() {
        return getModuleName(PROBE_MS);
    }

    public String getModuleName(int timeoutInMillis) {
        return moduleTrigger.isVisible(timeoutInMillis) ? moduleTrigger.getText().trim() : "";
    }

    public void clickCategory() {
        repositoryName.click();
    }

    public void checkBreadcrumbs(String category, String project, String module) {
        if (!category.isEmpty()) {
            WaitUtil.waitForCondition(() -> repositoryName.isVisible(500)
                            && repositoryName.getText().contains(category),
                    5000, 250, "Waiting for the breadcrumb repository to be: " + category);
        }
        if (!project.isEmpty()) {
            WaitUtil.waitForCondition(() -> projectName.isVisible(500)
                            && projectName.getText().trim().equals(project),
                    5000, 250, "Waiting for the breadcrumb project to be: " + project);
        }
        if (!module.isEmpty()) {
            WaitUtil.waitForCondition(() -> moduleTrigger.isVisible(500)
                            && moduleTrigger.getText().trim().equals(module),
                    5000, 250, "Waiting for the breadcrumb module to be: " + module);
        }
    }
}
