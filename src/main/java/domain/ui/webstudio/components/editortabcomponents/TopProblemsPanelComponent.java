package domain.ui.webstudio.components.editortabcomponents;

import configuration.core.ui.WebElement;
import configuration.driver.DriverPool;
import domain.ui.webstudio.components.BaseComponent;

import java.util.List;

public class TopProblemsPanelComponent extends BaseComponent {

    private static final int PROBE_MS = 250;
    private static final String PANEL_WITH_ERRORS = "xpath=//section[@data-testid='compile-problems']"
            + "[.//span[@data-testid='compile-problems-errors']]";
    private static final String MESSAGE_LIST = PANEL_WITH_ERRORS + "//div[@data-testid='compile-problems-body']/ul[1]";

    private WebElement errorsCounter;
    private WebElement messageList;
    private List<WebElement> messageRows;

    public TopProblemsPanelComponent() {
        super(DriverPool.getPage());
        initializeElements();
    }

    public TopProblemsPanelComponent(WebElement rootLocator) {
        super(rootLocator);
        initializeElements();
    }

    private void initializeElements() {
        errorsCounter = new WebElement(page, PANEL_WITH_ERRORS + "//span[@data-testid='compile-problems-errors']",
                "errorsCounter");
        messageList = new WebElement(page, MESSAGE_LIST, "messageList");
        messageRows = createElementList(MESSAGE_LIST + "/li", "messageRows");
    }

    public String getText() {
        List<String> first = readErrors(1);
        return first.isEmpty() ? "" : first.getFirst();
    }

    public boolean isVisible() {
        return !messageRows.isEmpty();
    }

    public boolean isAbsent() {
        return messageRows.isEmpty();
    }

    public boolean containsError(String errorText) {
        return getAllErrors().stream().anyMatch(error -> error.contains(errorText));
    }

    public List<String> getAllErrors() {
        return readErrors(Integer.MAX_VALUE);
    }

    private List<String> readErrors(int limit) {
        if (messageRows.isEmpty()) {
            return List.of();
        }
        int errors = Math.min(limit, CompileMessageReader.countIn(errorsCounter, PROBE_MS));
        return CompileMessageReader.textsOf(messageList.getLocator(), 0, errors);
    }
}
