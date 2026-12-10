package domain.ui.webstudio.components.editortabcomponents;

import configuration.core.ui.WebElement;
import configuration.driver.DriverPool;
import domain.ui.webstudio.components.BaseComponent;

import java.util.List;

public class TopProblemsPanelComponent extends BaseComponent {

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
        List<String> errors = getAllErrors();
        return errors.isEmpty() ? "" : errors.getFirst();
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
        if (messageRows.isEmpty()) {
            return List.of();
        }
        String digits = errorsCounter.getText().replaceAll("\\D+", "");
        int errors = digits.isEmpty() ? 0 : Integer.parseInt(digits);
        return CompileMessageReader.textsOf(messageList.getLocator(), 0, errors);
    }
}
