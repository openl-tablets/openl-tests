package domain.ui.webstudio.components.editortabcomponents;

import com.microsoft.playwright.Locator;
import configuration.core.ui.WebElement;
import configuration.driver.DriverPool;
import domain.ui.webstudio.components.BaseComponent;
import helpers.utils.WaitUtil;

import java.util.List;

public class EditorMainContentProblemsPanelComponent extends BaseComponent {

    private static final String PANEL = "xpath=//section[@data-testid='table-problems']";
    private static final String BODY = PANEL + "//div[@data-testid='table-problems-body']";
    private static final int PROBE_MS = 1000;

    private WebElement problemsPanel;
    private WebElement body;
    private WebElement toggle;
    private WebElement markedParts;
    private WebElement errorsCounter;
    private WebElement warningsCounter;
    private WebElement infosCounter;
    private WebElement messageList;
    private List<WebElement> messageRows;

    public EditorMainContentProblemsPanelComponent() {
        super(DriverPool.getPage());
        initializeElements();
    }

    public EditorMainContentProblemsPanelComponent(WebElement rootLocator) {
        super(rootLocator);
        initializeElements();
    }

    private void initializeElements() {
        problemsPanel = new WebElement(page, PANEL, "tableProblemsPanel");
        body = new WebElement(page, BODY, "tableProblemsBody");
        toggle = new WebElement(page, PANEL + "//button[@data-testid='table-problems-toggle']", "tableProblemsToggle");
        errorsCounter = new WebElement(page, PANEL + "//span[@data-testid='table-problems-errors']", "tableProblemsErrors");
        warningsCounter = new WebElement(page, PANEL + "//span[@data-testid='table-problems-warnings']", "tableProblemsWarnings");
        infosCounter = new WebElement(page, PANEL + "//span[@data-testid='table-problems-infos']", "tableProblemsInfos");
        markedParts = new WebElement(page, BODY + "//span[contains(@data-testid,'-code-marked')]", "tableProblemsMarkedParts");
        messageList = new WebElement(page, BODY + "/ul[1]", "tableMessageList");
        messageRows = createElementList(BODY + "/ul[1]/li", "tableMessageRows");
    }

    private void openPanel() {
        if (problemsPanel.isVisible(PROBE_MS) && !"true".equals(toggle.getAttribute("aria-expanded"))) {
            toggle.click();
        }
    }

    public EditorMainContentProblemsPanelComponent clickErrorsTab() {
        openPanel();
        return this;
    }

    public EditorMainContentProblemsPanelComponent clickWarningsTab() {
        openPanel();
        return this;
    }

    public EditorMainContentProblemsPanelComponent closePanel() {
        if (body.isVisible(PROBE_MS)) {
            toggle.click();
        }
        return this;
    }

    public boolean isProblemsPanelVisible() {
        return problemsPanel.isVisible(PROBE_MS);
    }

    public boolean isErrorsTabActive() {
        return errorsCounter.isVisible(PROBE_MS);
    }

    public boolean isWarningsTabActive() {
        return warningsCounter.isVisible(PROBE_MS);
    }

    public EditorMainContentProblemsPanelComponent clickHideProblemsBtn() {
        return closePanel();
    }

    public EditorMainContentProblemsPanelComponent clickShowProblemsBtn() {
        openPanel();
        return this;
    }

    public EditorMainContentProblemsPanelComponent expandProblemDescription(int elementPosition) {
        openPanel();
        WaitUtil.requireCondition(() -> {
            if (messageRows.size() <= elementPosition) {
                return false;
            }
            Locator message = messageRows.get(elementPosition).getLocator();
            if (isStacktraceShown(message)) {
                return true;
            }
            Locator stacktraceToggle = message.locator("xpath=.//button[contains(@data-testid,'-toggle')]");
            if (stacktraceToggle.count() == 0) {
                return false;
            }
            stacktraceToggle.first().click();
            return WaitUtil.waitForCondition(() -> isStacktraceShown(message), DEFAULT_TIMEOUT_MS / 4, 250,
                    "Waiting for the stack trace of the message to be read");
        }, DEFAULT_TIMEOUT_MS, 250, "Opening the description of problem " + elementPosition);
        return this;
    }

    public EditorMainContentProblemsPanelComponent hideProblemDescription(int elementPosition) {
        openPanel();
        WaitUtil.requireCondition(() -> {
            if (messageRows.size() <= elementPosition) {
                return false;
            }
            Locator message = messageRows.get(elementPosition).getLocator();
            if (!isStacktraceShown(message)) {
                return true;
            }
            Locator stacktraceToggle = message.locator("xpath=.//button[contains(@data-testid,'-toggle')]");
            if (stacktraceToggle.count() == 0) {
                return false;
            }
            stacktraceToggle.first().click();
            return !isStacktraceShown(message);
        }, DEFAULT_TIMEOUT_MS, 250, "Closing the description of problem " + elementPosition);
        return this;
    }

    public boolean isProblemDescriptionVisible(int elementPosition) {
        return WaitUtil.waitForCondition(
                () -> elementPosition < messageRows.size()
                        && isStacktraceShown(messageRows.get(elementPosition).getLocator()),
                PROBE_MS, 100, "Checking whether the description of problem " + elementPosition + " is open");
    }

    private boolean isStacktraceShown(Locator message) {
        return message.locator("xpath=.//div[starts-with(@data-testid,'table-message-')]").count() > 0;
    }

    public boolean isErrorMessageListPresent() {
        openPanel();
        return errorsCounter.isVisible(PROBE_MS)
                && WaitUtil.isListNotEmpty(() -> messageRows, DEFAULT_TIMEOUT_MS, 250,
                        "Waiting for the errors of the table to be listed");
    }

    public List<String> getErrorMessages() {
        openPanel();
        if (!errorsCounter.isVisible(PROBE_MS)) {
            throw new AssertionError("The table reports no errors: " + problemsPanel.getText().trim());
        }
        WaitUtil.waitForListNotEmpty(() -> messageRows, DEFAULT_TIMEOUT_MS, 250,
                "Waiting for the errors of the table to be listed");
        return CompileMessageReader.textsOf(messageList.getLocator(), 0, countOf(errorsCounter));
    }

    public List<String> getWarningMessages() {
        openPanel();
        WaitUtil.waitForListNotEmpty(() -> messageRows, DEFAULT_TIMEOUT_MS, 250,
                "Waiting for the warnings of the table to be listed");
        return CompileMessageReader.textsOf(messageList.getLocator(), countOf(errorsCounter),
                countOf(warningsCounter));
    }

    public List<String> getInfoMessages() {
        openPanel();
        return CompileMessageReader.textsOf(messageList.getLocator(), countOf(errorsCounter) + countOf(warningsCounter),
                countOf(infosCounter));
    }

    public int getErrorsCount() {
        return countOf(errorsCounter);
    }

    public int getWarningsCount() {
        return countOf(warningsCounter);
    }

    public int getInfosCount() {
        return countOf(infosCounter);
    }

    public List<String> getMarkedParts() {
        openPanel();
        return markedParts.getLocator().allInnerTexts().stream().map(String::trim).toList();
    }

    private int countOf(WebElement counter) {
        return CompileMessageReader.countIn(counter, PROBE_MS / 4);
    }
}
