package domain.ui.webstudio.components.editortabcomponents;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Mouse;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.BoundingBox;
import configuration.core.ui.WebElement;
import domain.ui.webstudio.components.BaseComponent;
import helpers.utils.WaitUtil;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class TableDependenciesGraphComponent extends BaseComponent {

    private static final String WINDOW = "//div[contains(@class,'ant-modal')][.//*[@data-testid='table-graph']]";
    private static final String USED_BY_LINKS = WINDOW
            + "//strong[normalize-space()='Used by']/ancestor::span[contains(@class,'ant-typography')][1]"
            + "/following-sibling::div[contains(@class,'ant-space')][1]//a";
    private static final String RESIZE_HANDLES = WINDOW + "//button[starts-with(@data-testid,'table-graph-resize-')]";
    private static final int DRAG_STEPS = 10;
    private static final int MAX_TABS_TO_HANDLE = 30;
    private static final String READ_DRAWN_BOX = """
            (graph, name) => {
                const cy = [graph, ...graph.querySelectorAll('div')].map(element => element._cyreg).find(Boolean).cy;
                const matches = cy.nodes().filter(candidate => candidate.data('label').split('\\n')[0] === name);
                if (matches.length !== 1) {
                    throw new Error('The graph draws ' + matches.length + ' boxes named ' + name + ', not one');
                }
                const node = matches[0];
                const frame = node.parent();
                const box = node.renderedBoundingBox({ includeLabels: false, includeOverlays: false });
                const links = node.incomers('edge');
                const linksEndOnBox = links.nonempty() && links.every(edge => {
                    const end = edge.renderedTargetEndpoint();
                    return end.x >= box.x1 - 1 && end.x <= box.x2 + 1 && end.y >= box.y1 - 1 && end.y <= box.y2 + 1;
                });
                const lines = node.data('label').split('\\n');
                return {
                    width: node.outerWidth(),
                    height: node.outerHeight(),
                    lastLine: lines[lines.length - 1].trim(),
                    nameWraps: node.style('text-wrap') === 'wrap',
                    frameWidth: frame.nonempty() ? frame.outerWidth() : 0,
                    frameHeight: frame.nonempty() ? frame.outerHeight() : 0,
                    linksEndOnBox: linksEndOnBox
                };
            }""";

    private final WebElement title;
    private final WebElement search;
    private final WebElement searchInput;
    private final WebElement optionTemplate;
    private final WebElement graph;
    private final WebElement resizeHandleTemplate;
    private final WebElement resetSize;
    private final WebElement scopeTemplate;
    private final WebElement legendResizeHint;
    private final WebElement closeButton;
    private final Locator handles;
    private final WebElement selectedTitle;
    private final WebElement selectedKind;
    private final WebElement selectedScopeTemplate;

    public TableDependenciesGraphComponent(Page page) {
        super(page);
        title = new WebElement(page, "xpath=" + WINDOW + "//div[contains(@class,'ant-modal-title')]", "graphTitle");
        search = new WebElement(page, "xpath=" + WINDOW + "//div[@data-testid='table-graph-search']", "graphSearch");
        searchInput = new WebElement(page, "xpath=" + WINDOW + "//div[@data-testid='table-graph-search']//input",
                "graphSearchInput");
        optionTemplate = new WebElement(page,
                "xpath=//div[contains(@class,'ant-select-dropdown')][not(contains(@class,'ant-select-dropdown-hidden'))]"
                        + "//div[contains(@class,'ant-select-item-option-content') and normalize-space(.)='%s']",
                "graphSearchOption");
        graph = new WebElement(page, "xpath=" + WINDOW + "//*[@data-testid='table-graph']", "graph");
        resizeHandleTemplate = new WebElement(page, "xpath=" + RESIZE_HANDLES + "[@aria-label='%s']", "resizeHandle");
        resetSize = new WebElement(page, "xpath=" + WINDOW + "//*[@data-testid='table-graph-reset-size']",
                "resetSize");
        scopeTemplate = new WebElement(page,
                "xpath=" + WINDOW + "//*[@data-testid='table-graph-scope']//*[normalize-space(text())='%s']",
                "graphScope");
        legendResizeHint = new WebElement(page,
                "xpath=" + WINDOW + "//*[starts-with(normalize-space(text()),'Drag the handles')]", "legendResizeHint");
        closeButton = new WebElement(page, "xpath=" + WINDOW + "//button[contains(@class,'ant-modal-close')]",
                "graphClose");
        handles = page.locator("xpath=" + RESIZE_HANDLES);
        selectedTitle = new WebElement(page, "xpath=" + WINDOW + "//*[@data-testid='table-graph-panel']/h5",
                "selectedTitle");
        selectedKind = new WebElement(page,
                "xpath=(" + WINDOW + "//*[@data-testid='table-graph-panel']//span[contains(@class,'ant-tag')])[1]",
                "selectedKind");
        selectedScopeTemplate = new WebElement(page, "xpath=" + WINDOW + "//*[@data-testid='table-graph-scope']"
                + "//*[contains(@class,'ant-segmented-item-selected')][normalize-space()='%s']", "selectedScope");
    }

    public String getSummary() {
        title.waitForVisible(DEFAULT_TIMEOUT_MS);
        WaitUtil.requireCondition(() -> title.getInnerText().contains("dependenc"), DEFAULT_TIMEOUT_MS, 250,
                "Waiting for the graph to count its tables and dependencies");
        return title.getInnerText().replaceAll("\\s+", " ").trim();
    }

    public void selectTable(String tableName) {
        search.waitForVisible(DEFAULT_TIMEOUT_MS);
        search.click();
        searchInput.fill(tableName);
        optionTemplate.format(tableName).click();
        WaitUtil.requireCondition(() -> selectedTitle.isVisible()
                        && tableName.equals(selectedTitle.getInnerText().trim()), DEFAULT_TIMEOUT_MS, 250,
                "Waiting for the side panel to show the picked table " + tableName);
        waitForHandlesToSettle();
    }

    public String getSelectedKind() {
        return selectedKind.getInnerText().trim();
    }

    public List<String> getUsedBy() {
        Locator links = page.locator("xpath=" + USED_BY_LINKS);
        WaitUtil.waitForCondition(() -> links.count() > 0, DEFAULT_TIMEOUT_MS, 250,
                "Waiting for the tables that use the picked one");
        return links.allInnerTexts().stream().map(String::trim).toList();
    }

    public List<String> getResizeHandles() {
        WaitUtil.waitForCondition(() -> handles.count() > 0, DEFAULT_TIMEOUT_MS, 250,
                "Waiting for the selected box to show its resize handles");
        waitForHandlesToSettle();
        @SuppressWarnings("unchecked")
        List<String> labels = (List<String>) handles.evaluateAll(
                "handles => handles.map(handle => handle.getAttribute('aria-label'))");
        return labels;
    }

    public HandlePosition getHandlePosition(String handle) {
        WebElement target = resizeHandleTemplate.format(handle);
        target.waitForVisible(DEFAULT_TIMEOUT_MS);
        BoundingBox box = Objects.requireNonNull(target.getLocator().boundingBox(),
                "The resize handle '" + handle + "' is not drawn");
        return new HandlePosition(box.x + box.width / 2, box.y + box.height / 2);
    }

    public void dragHandle(String handle, double byX, double byY) {
        HandlePosition from = getHandlePosition(handle);
        page.mouse().move(from.x(), from.y());
        page.mouse().down();
        page.mouse().move(from.x() + byX, from.y() + byY, new Mouse.MoveOptions().setSteps(DRAG_STEPS));
        page.mouse().up();
        waitForHandlesToSettle();
    }

    public void tabToHandle(String handle) {
        WebElement target = resizeHandleTemplate.format(handle);
        target.waitForVisible(DEFAULT_TIMEOUT_MS);
        for (int tab = 0; tab <= MAX_TABS_TO_HANDLE; tab++) {
            if (isFocused(target)) {
                return;
            }
            page.keyboard().press("Tab");
        }
        throw new IllegalStateException("Tab does not reach the resize handle '" + handle + "'");
    }

    public void pressOnFocusedHandle(String key) {
        page.keyboard().press(key);
        waitForHandlesToSettle();
    }

    public boolean isResetSizeOffered() {
        return resetSize.isVisible(1000);
    }

    public void resetSize() {
        resetSize.click();
        WaitUtil.requireCondition(() -> !resetSize.isVisible(), DEFAULT_TIMEOUT_MS, 250,
                "Waiting for Reset Size to give the box its own size back");
        waitForHandlesToSettle();
    }

    public void switchScope(String scope) {
        boolean boxSelected = handles.count() > 0;
        scopeTemplate.format(scope).click();
        selectedScopeTemplate.format(scope).waitForVisible(DEFAULT_TIMEOUT_MS);
        if (boxSelected) {
            WaitUtil.requireCondition(() -> handles.count() == 0, DEFAULT_TIMEOUT_MS, 250,
                    "Waiting for the graph of " + scope + " to be drawn anew, with no box selected");
        }
        waitForGraph();
    }

    public void waitForGraph() {
        getSummary();
    }

    public String getLegendResizeHint() {
        legendResizeHint.waitForVisible(DEFAULT_TIMEOUT_MS);
        return legendResizeHint.getInnerText().replaceAll("\\s+", " ").trim();
    }

    public DrawnBox getDrawnBox(String name) {
        @SuppressWarnings("unchecked")
        Map<String, Object> box = (Map<String, Object>) graph.getLocator().evaluate(READ_DRAWN_BOX, name);
        return new DrawnBox(number(box, "width"), number(box, "height"), (String) box.get("lastLine"),
                (Boolean) box.get("nameWraps"), number(box, "frameWidth"), number(box, "frameHeight"),
                (Boolean) box.get("linksEndOnBox"));
    }

    public void close() {
        closeButton.click();
        title.waitForHidden(DEFAULT_TIMEOUT_MS);
    }

    private static double number(Map<String, Object> values, String key) {
        return ((Number) values.get(key)).doubleValue();
    }

    private void waitForHandlesToSettle() {
        AtomicReference<Object> last = new AtomicReference<>();
        WaitUtil.requireCondition(() -> {
            Object now = handles.evaluateAll("handles => handles.map(handle => {"
                    + " const box = handle.getBoundingClientRect(); return Math.round(box.x) + ':' + Math.round(box.y); }).join()");
            return !"".equals(now) && now.equals(last.getAndSet(now));
        }, DEFAULT_TIMEOUT_MS, 300, "Waiting for the graph to stop moving the resize handles");
    }

    private boolean isFocused(WebElement element) {
        return Boolean.TRUE.equals(element.getLocator().evaluate("handle => handle === document.activeElement"));
    }

    public record HandlePosition(double x, double y) {
    }

    public record DrawnBox(double width, double height, String lastLine, boolean nameWraps, double frameWidth,
                           double frameHeight, boolean linksEndOnBox) {

        private static final Pattern MORE_LINE = Pattern.compile("… \\+(\\d+) more");

        public int countedAsMore() {
            Matcher more = MORE_LINE.matcher(lastLine);
            return more.matches() ? Integer.parseInt(more.group(1)) : 0;
        }
    }
}
