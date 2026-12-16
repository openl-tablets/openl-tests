package domain.ui.webstudio.components.admincomponents;

import domain.serviceclasses.constants.User;
import domain.ui.webstudio.components.BaseComponent;
import configuration.core.ui.WebElement;
import configuration.driver.DriverPool;
import helpers.service.LoginService;
import helpers.service.UserService;
import helpers.utils.WaitUtil;
import lombok.Getter;

import java.util.stream.Stream;

@Getter
public class SecurityPageComponent extends BaseComponent {

    // User Mode Radio Buttons
    private WebElement singleUserModeRadio;
    private WebElement multiUserModeRadio;
    private WebElement activeDirectoryModeRadio;
    private WebElement samlModeRadio;
    private WebElement oauth2ModeRadio;

    // Multi-User Mode Fields
    private WebElement administratorsField;
    private WebElement defaultGroupDropdown;
    private WebElement defaultGroupInput;

    // EPBDS-15960 G: Allow Managers to bypass protected branches checkbox + info tooltip icon.
    private WebElement allowBypassCheckbox;
    private WebElement allowBypassTooltipIcon;
    private WebElement allowProjectCreateDeleteCheckbox;

    // Buttons
    private WebElement applyBtn;

    public SecurityPageComponent() {
        super(DriverPool.getPage());
        initializeElements();
    }

    public SecurityPageComponent(WebElement rootLocator) {
        super(rootLocator);
        initializeElements();
    }

    private void initializeElements() {
        // User Mode Radio Buttons
        singleUserModeRadio = createScopedElement("xpath=.//input[@type='radio' and @value='single']", "singleUserModeRadio");
        multiUserModeRadio = createScopedElement("xpath=.//input[@type='radio' and @value='multi']", "multiUserModeRadio");
        activeDirectoryModeRadio = createScopedElement("xpath=.//input[@type='radio' and @value='ad']", "activeDirectoryModeRadio");
        samlModeRadio = createScopedElement("xpath=.//input[@type='radio' and @value='saml']", "samlModeRadio");
        oauth2ModeRadio = createScopedElement("xpath=.//input[@type='radio' and @value='oauth2']", "oauth2ModeRadio");

        // Multi-User Mode Fields (visible when multi-user mode is selected)
        administratorsField = createScopedElement("xpath=.//input[@id='administrators']", "administratorsField");
        defaultGroupDropdown = createScopedElement("xpath=.//div[./label[@title='Default Group']]/following-sibling::div//div[@class='ant-form-item-control-input-content']", "defaultGroupDropdown");
        defaultGroupInput = createScopedElement("xpath=.//div[./label[@title='Default Group']]/following-sibling::div//input[contains(@class,'ant-select-input')]", "defaultGroupInput");

        allowBypassCheckbox = createScopedElement("xpath=.//input[@id='allowBypassProtectedBranches']", "allowBypassCheckbox");
        allowBypassTooltipIcon = createScopedElement("xpath=.//label[@for='allowBypassProtectedBranches']//span[@aria-label='info-circle']", "allowBypassTooltipIcon");
        allowProjectCreateDeleteCheckbox = createScopedElement("xpath=.//input[@id='allowProjectCreateDelete']", "allowProjectCreateDeleteCheckbox");

        // Buttons
        applyBtn = createScopedElement("xpath=.//button[./span[text()='Apply']]", "applyBtn");
    }

    public boolean isAllowBypassVisible() {
        return allowBypassCheckbox.isVisible(DEFAULT_TIMEOUT_MS);
    }

    public boolean isAllowBypassChecked() {
        allowBypassCheckbox.waitForVisible();
        return allowBypassCheckbox.isChecked();
    }

    public boolean isAllowBypassTooltipIconVisible() {
        return allowBypassTooltipIcon.isVisible(DEFAULT_TIMEOUT_MS);
    }

    public SecurityPageComponent toggleAllowBypass() {
        allowBypassCheckbox.click();
        return this;
    }

    public boolean isAllowProjectCreateDeleteChecked() {
        allowProjectCreateDeleteCheckbox.waitForVisible();
        waitForSettingsLoaded();
        return allowProjectCreateDeleteCheckbox.isChecked();
    }

    private void waitForSettingsLoaded() {
        WaitUtil.requireCondition(() -> Stream.of(singleUserModeRadio, multiUserModeRadio, activeDirectoryModeRadio,
                        samlModeRadio, oauth2ModeRadio).anyMatch(WebElement::isCheckedEvenIfHidden),
                DEFAULT_TIMEOUT_MS, 250, "Waiting for the security settings to load");
    }

    public SecurityPageComponent setAllowProjectCreateDelete(boolean allow) {
        if (allow != isAllowProjectCreateDeleteChecked()) {
            allowProjectCreateDeleteCheckbox.click();
        }
        return this;
    }

    public void clickApply() {
        applyBtn.click();
        getModalOkBtn().click();
        WaitUtil.sleep(1000, "Waiting for security settings to be applied");
    }

    /** Click Apply, confirm modal, wait for the auth restart, reload and re-login. */
    public void clickApplyAndRelogin(User user) {
        applyBtn.click();
        getModalOkBtn().click();
        WaitUtil.sleep(2000, "Wait for auth context to restart after Apply");
        WaitUtil.retryAction(() -> DriverPool.getPage().reload(), 10000, 1000,
                "Reload page after applying security changes");
        WaitUtil.sleep(1000, "Wait for the login page to fully render");
        new LoginService(page).login(UserService.getUser(user));
    }

    public enum DefaultGroup {
        NONE("None"),
        ADMINISTRATORS("Administrators"),
        ANALYSTS("Analysts"),
        DEPLOYERS("Deployers"),
        DEVELOPERS("Developers"),
        TESTERS("Testers"),
        VIEWERS("Viewers");

        private final String value;

        DefaultGroup(String value) {
            this.value = value;
        }

        public String getValue() {
            return value;
        }

        public static DefaultGroup fromValue(String value) {
            for (DefaultGroup group : values()) {
                if (group.getValue().equalsIgnoreCase(value)) {
                    return group;
                }
            }
            return null;
        }
    }

    public SecurityPageComponent selectDefaultGroup(String value) {
        pickInSelect(defaultGroupInput, value);
        return this;
    }
}