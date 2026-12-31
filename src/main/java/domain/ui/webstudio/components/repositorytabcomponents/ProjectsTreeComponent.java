package domain.ui.webstudio.components.repositorytabcomponents;

import com.microsoft.playwright.Page;
import configuration.core.ui.WebElement;
import domain.ui.webstudio.components.BaseComponent;
import helpers.utils.WaitUtil;

public class ProjectsTreeComponent extends BaseComponent {

    private static final int POLL_MS = 200;
    private static final String TREE = ".//*[@data-testid='projects-tree']";
    private static final String PROJECT_NODE = "span[starts-with(@data-testid,'tree-project-')]"
            + "[not(starts-with(@data-testid,'tree-project-origin-'))][normalize-space()='%s']";

    private final ProjectsFilterRailComponent rail;
    private final WebElement closedGroupSwitcher;
    private final WebElement projectName;
    private final WebElement originDot;

    public ProjectsTreeComponent(Page page) {
        this(new WebElement(page, "xpath=//*[@data-testid='projects-rail']", "projectsRail"));
    }

    public ProjectsTreeComponent(WebElement rootLocator) {
        super(rootLocator);
        rail = new ProjectsFilterRailComponent(rootLocator);
        closedGroupSwitcher = createScopedElement("xpath=(" + TREE
                + "//div[contains(@class,'ant-tree-treenode-switcher-close')][.//*[starts-with(@data-testid,'tree-group-')]]"
                + "/span[contains(@class,'ant-tree-switcher')])[1]", "closedProjectsTreeGroupSwitcher");
        projectName = createScopedElement("xpath=(" + TREE + "//" + PROJECT_NODE + "/span)[1]", "projectNameInTree");
        originDot = createScopedElement("xpath=(" + TREE + "//div[contains(@class,'ant-tree-treenode')][.//" + PROJECT_NODE + "]"
                + "//span[starts-with(@data-testid,'tree-project-origin-')])[1]", "projectOriginDotInTree");
    }

    public ProjectsTreeComponent show() {
        rail.showTree();
        return this;
    }

    public ProjectsTreeComponent waitUntilProjectShown(String name) {
        WebElement node = projectName.format(name);
        WaitUtil.requireCondition(() -> {
            if (node.exists()) {
                return true;
            }
            if (closedGroupSwitcher.exists()) {
                closedGroupSwitcher.click();
            }
            return node.exists();
        }, DEFAULT_TIMEOUT_MS * 2, POLL_MS, "Waiting for the projects tree to show the project " + name);
        return this;
    }

    public String getNameColour(String name) {
        return projectName.format(name).getCssValue("color");
    }

    public boolean hasOriginDot(String name) {
        return originDot.format(name).exists();
    }

    public String getOriginDotColour(String name) {
        return originDot.format(name).getCssValue("background-color");
    }

    public String getNameTooltip(String name) {
        return readTooltipOf(projectName.format(name));
    }
}
