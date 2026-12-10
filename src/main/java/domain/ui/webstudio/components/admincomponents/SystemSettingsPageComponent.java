package domain.ui.webstudio.components.admincomponents;

import configuration.core.ui.WebElement;
import configuration.driver.DriverPool;
import domain.serviceclasses.constants.User;
import domain.serviceclasses.models.UserData;
import domain.ui.webstudio.components.BaseComponent;
import domain.ui.webstudio.pages.mainpages.EditorPage;
import domain.ui.webstudio.pages.mainpages.LoginPage;
import helpers.service.UserService;

public class SystemSettingsPageComponent extends BaseComponent {

    private static final long RESTART_TIMEOUT_MS = 60000;
    private static final int FIELD_ERROR_SHOWN_MS = 5000;

    private WebElement dispatchingValidationCheckbox;
    private WebElement verifyOnEditCheckbox;
    private WebElement testThreadCountField;
    private WebElement testThreadCountError;
    private WebElement auditRetentionField;
    private WebElement auditRetentionError;
    private WebElement projectHistoryCountField;
    private WebElement detectProjectsByExcelFilesCheckbox;
    private WebElement detectProjectsByExcelFilesInfoIcon;
    private WebElement ignoredPathsField;
    private WebElement infoTooltip;
    private WebElement formatTablesOnSaveCheckbox;
    private WebElement clearAllHistoryBtn;
    private WebElement cancelModalBtn;
    private WebElement applyButton;
    private WebElement restoreDefaultsWarning;

    private WebElement databaseUrlField;
    private WebElement databaseUserField;
    private WebElement databasePasswordField;
    private WebElement databaseMaxPoolSizeField;

    public SystemSettingsPageComponent() {
        super(DriverPool.getPage());
        initializeElements();
    }

    public SystemSettingsPageComponent(WebElement rootLocator) {
        super(rootLocator);
        initializeElements();
    }

    private void initializeElements() {
        dispatchingValidationCheckbox = createScopedElement("xpath=.//*[@id='dispatchingValidationEnabled']", "dispatchingValidationCheckbox");
        verifyOnEditCheckbox = createScopedElement("xpath=.//*[@id='autoCompile']", "verifyOnEditCheckbox");
        testThreadCountField = createScopedElement("xpath=.//*[@id='testRunThreadCount']", "testThreadCountField");
        testThreadCountError = createScopedElement(errorUnder("testRunThreadCount"), "testThreadCountError");
        auditRetentionField = createScopedElement("xpath=.//*[@id='auditRetention']", "auditRetentionField");
        auditRetentionError = createScopedElement(errorUnder("auditRetention"), "auditRetentionError");
        projectHistoryCountField = createScopedElement("xpath=.//*[@id='projectHistoryCount']", "projectHistoryCountField");
        detectProjectsByExcelFilesCheckbox = createScopedElement("xpath=.//*[@id='detectProjectsByExcelFiles']", "detectProjectsByExcelFilesCheckbox");
        detectProjectsByExcelFilesInfoIcon = createScopedElement("xpath=.//label[@for='detectProjectsByExcelFiles']//*[contains(@class,'ant-form-item-tooltip')]", "detectProjectsByExcelFilesInfoIcon");
        ignoredPathsField = createScopedElement("xpath=.//*[@id='ignoredPaths']", "ignoredPathsField");
        infoTooltip = new WebElement(page, "xpath=//div[@role='tooltip'][contains(@class,'ant-tooltip-container')][not(ancestor::div[contains(@class,'ant-tooltip-hidden')])]", "infoTooltip");
        formatTablesOnSaveCheckbox = createScopedElement("xpath=.//*[@id='formatTablesOnSave']", "formatTablesOnSaveCheckbox");
        clearAllHistoryBtn = createScopedElement("xpath=.//button[./span[text()='Clear All History']]", "clearAllHistoryBtn");
        cancelModalBtn = new WebElement(page, "xpath=//div[contains(@class,'ant-modal-container')]//button[./span[contains(text(),'Cancel')]]", "cancelModalBtn");
        restoreDefaultsWarning = createScopedElement("xpath=.//p[.//*[contains(@class,'anticon-warning')]]", "restoreDefaultsWarning");
        applyButton = createScopedElement("xpath=.//button[./span[text()='Apply Changes'] or ./span[text()='Apply']]", "applyButton");

        databaseUrlField = createScopedElement("xpath=.//input[@id='db_url']", "databaseUrlField");
        databaseUserField = createScopedElement("xpath=.//input[@id='db_user']", "databaseUserField");
        databasePasswordField = createScopedElement("xpath=.//input[@id='db_password']", "databasePasswordField");
        databaseMaxPoolSizeField = createScopedElement("xpath=.//input[@id='db_maximumPoolSize']", "databaseMaxPoolSizeField");
    }

    public String getRestoreDefaultsWarning() {
        return restoreDefaultsWarning.waitForVisible(DEFAULT_TIMEOUT_MS).getText().trim();
    }

    public void setDispatchingValidation(boolean enable) {
        if (enable != dispatchingValidationCheckbox.isChecked()) {
            dispatchingValidationCheckbox.click();
        }
    }

    public void setVerifyOnEdit(boolean enable) {
        if (enable != verifyOnEditCheckbox.isChecked()) {
            verifyOnEditCheckbox.click();
        }
    }

    public void setTestThreadCount(String value) {
        testThreadCountField.fill(value);
    }

    public String getTestThreadCount() {
        return testThreadCountField.getAttribute("value");
    }

    public String getTestThreadCountError() {
        return testThreadCountError.isVisible(FIELD_ERROR_SHOWN_MS) ? testThreadCountError.getText().trim() : "";
    }

    public void waitForTestThreadCountErrorHidden() {
        testThreadCountError.waitForHidden(FIELD_ERROR_SHOWN_MS);
    }

    public String getIgnoredPaths() {
        return ignoredPathsField.waitForVisible(DEFAULT_TIMEOUT_MS).getAttribute("value");
    }

    public void setIgnoredPaths(String value) {
        ignoredPathsField.fill(value);
    }

    public void setAuditRetention(String value) {
        auditRetentionField.fill(value);
    }

    public String getAuditRetentionError() {
        return auditRetentionError.isVisible(FIELD_ERROR_SHOWN_MS) ? auditRetentionError.getText().trim() : "";
    }

    public void waitForAuditRetentionErrorHidden() {
        auditRetentionError.waitForHidden(FIELD_ERROR_SHOWN_MS);
    }

    private static String errorUnder(String fieldId) {
        return "xpath=.//*[@id='" + fieldId + "']/ancestor::div[contains(concat(' ', normalize-space(@class), ' '), "
                + "' ant-form-item ')][1]//div[contains(@class,'ant-form-item-explain-error')]";
    }

    public void clickApplyButton() {
        applyButton.click();
        getModalOkBtn().waitForVisible().click();
    }

    public EditorPage applySettingsAndRelogin(User user) {
        return applySettingsAndRelogin(UserService.getUser(user));
    }

    public EditorPage applySettingsAndRelogin(UserData user) {
        clickApplyButton();
        return new LoginPage().login(user, RESTART_TIMEOUT_MS);
    }

    public String getDatabaseUrl() {
        return databaseUrlField.getAttribute("value");
    }

    public void setDatabaseUrl(String url) {
        databaseUrlField.fill(url);
    }

    public String getDatabaseUser() {
        return databaseUserField.getAttribute("value");
    }

    public void setDatabaseUser(String user) {
        databaseUserField.fill(user);
    }

    public void setDatabasePassword(String password) {
        databasePasswordField.fill(password);
    }

    public int getDatabaseMaxPoolSize() {
        String value = databaseMaxPoolSizeField.getAttribute("value");
        return value != null && !value.isEmpty() ? Integer.parseInt(value) : 50;
    }

    public void setDatabaseMaxPoolSize(int size) {
        databaseMaxPoolSizeField.fill(String.valueOf(size));
    }

    public void setProjectHistoryCount(String value) {
        projectHistoryCountField.clear();
        projectHistoryCountField.fill(value);
    }

    public String getProjectHistoryCount() {
        return projectHistoryCountField.getAttribute("value");
    }

    public void clearAllHistory() {
        clearAllHistoryBtn.click();
        getModalOkBtn().waitForVisible().click();
    }

    public void cancelClearAllHistory() {
        clearAllHistoryBtn.click();
        cancelModalBtn.waitForVisible().click();
    }

    public void setDetectProjectsByExcelFiles(boolean enable) {
        if (enable != detectProjectsByExcelFilesCheckbox.isChecked()) {
            detectProjectsByExcelFilesCheckbox.click();
        }
    }

    public boolean isDetectProjectsByExcelFilesEnabled() {
        return detectProjectsByExcelFilesCheckbox.isChecked();
    }

    public String getDetectProjectsByExcelFilesInfo() {
        detectProjectsByExcelFilesInfoIcon.hover();
        return infoTooltip.waitForVisible().getText().trim();
    }

    public void setFormatTablesOnSave(boolean enable) {
        if (enable != formatTablesOnSaveCheckbox.isChecked()) {
            formatTablesOnSaveCheckbox.click();
        }
    }
}
