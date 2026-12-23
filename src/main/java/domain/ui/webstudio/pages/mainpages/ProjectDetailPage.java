package domain.ui.webstudio.pages.mainpages;

import domain.ui.webstudio.components.common.MessageComponent;
import com.microsoft.playwright.Page;
import configuration.core.ui.WebElement;
import domain.ui.webstudio.components.common.TabSwitcherComponent;
import domain.ui.webstudio.components.editortabcomponents.toolbar.EditorBreadcrumbsComponent;
import domain.ui.webstudio.components.repositorytabcomponents.CompareGitRevisionsDialogComponent;
import domain.ui.webstudio.components.repositorytabcomponents.DeleteBranchModalComponent;
import domain.ui.webstudio.components.repositorytabcomponents.SyncUpdatesDialogComponent;
import domain.ui.webstudio.components.common.ConfigureCommitInfoComponent;
import domain.ui.webstudio.components.projectdetail.ProjectFilesTabComponent;
import domain.ui.webstudio.components.projectdetail.ProjectHeaderActionsComponent;
import domain.ui.webstudio.components.projectdetail.ProjectHistoryTabComponent;
import domain.ui.webstudio.components.projectdetail.ProjectOverviewTabComponent;
import domain.ui.webstudio.components.repositorytabcomponents.CopyProjectDialogComponent;
import domain.ui.webstudio.components.repositorytabcomponents.ExportProjectModalComponent;
import domain.ui.webstudio.pages.BasePage;
import helpers.utils.ProjectLinkUtil;
import helpers.utils.StringUtil;
import helpers.utils.WaitUtil;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import lombok.Getter;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

public class ProjectDetailPage extends BasePage {

    private static final Logger LOGGER = LogManager.getLogger(ProjectDetailPage.class);

    private static final int HEADER_ACTION_PROBE_MS = DEFAULT_TIMEOUT_MS / 5;
    private static final int NOTICE_POLL_MS = 100;
    private static final int COMPARE_WINDOW_WIDTH = 1280;
    private static final int COMPARE_WINDOW_HEIGHT = 800;
    private static final Pattern PROJECT_ADDRESS = Pattern.compile(".*/projects/[^/?]+.*");

    @Getter
    private TabSwitcherComponent tabSwitcherComponent;
    @Getter
    private EditorBreadcrumbsComponent breadcrumbs;
    private WebElement overviewTab;
    private WebElement missingProject;
    private WebElement historyTab;
    private WebElement selectedHistoryTab;
    private WebElement managementTab;
    private WebElement publishTab;
    private WebElement accessPanel;
    private ProjectHeaderActionsComponent headerActions;
    private ProjectOverviewTabComponent overview;
    private ProjectFilesTabComponent files;
    private ProjectHistoryTabComponent history;
    private WebElement openRevisionSelect;
    private WebElement openRevisionOption;
    private WebElement openRevisionSubmit;
    private List<WebElement> openRevisionOptions;
    private ExportProjectModalComponent exportProjectModalComponent;
    private WebElement mergeTargetBranchSelect;
    private List<WebElement> mergeBranchOptions;
    private CopyProjectDialogComponent copyProjectDialogComponent;
    private ConfigureCommitInfoComponent configureCommitInfoComponent;
    private WebElement configureCommitInfoShade;
    private SyncUpdatesDialogComponent syncUpdatesDialogComponent;
    private WebElement accessRefusal;
    private WebElement accessRoles;
    private WebElement notFoundCode;
    private WebElement detailRoot;
    private WebElement errorNotification;
    private WebElement busyVeil;

    public ProjectDetailPage() {
        super();
        initializeComponents();
    }

    private void initializeComponents() {
        tabSwitcherComponent = createScopedComponent(TabSwitcherComponent.class, "xpath=//ul[@role='menu' and contains(@class,'ant-menu-horizontal')]", "tabSwitcherComponent");
        overviewTab = new WebElement(page, "xpath=//div[@data-node-key='overview']", "overviewTab");
        missingProject = new WebElement(page, "xpath=//*[@data-testid='project-workspace-missing']", "missingProject");
        historyTab = new WebElement(page, "xpath=//div[@data-node-key='history']", "historyTab");
        selectedHistoryTab = new WebElement(page,
                "xpath=//div[@data-node-key='history']//*[@role='tab'][@aria-selected='true']", "selectedHistoryTab");
        managementTab = new WebElement(page, "xpath=//div[@data-node-key='access']", "managementTab");
        publishTab = new WebElement(page, "xpath=//div[@data-node-key='publish']", "publishTab");
        accessPanel = new WebElement(page, "xpath=//*[@data-testid='access-panel']", "accessPanel");
        accessRefusal = new WebElement(page,
                "xpath=//*[@data-testid='access-panel']//div[contains(concat(' ',normalize-space(@class),' '),' ant-alert-error ')]",
                "accessRefusal");
        accessRoles = new WebElement(page,
                "xpath=//*[@data-testid='access-panel']//*[starts-with(@data-testid,'access-role-')]"
                        + " | //*[@data-testid='access-panel']//*[@data-testid='access-empty']",
                "accessRoles");
        notFoundCode = new WebElement(page,
                "xpath=//div[normalize-space(text())='404'][following-sibling::div[contains(.,'Page not found')]]",
                "notFoundCode");
        breadcrumbs = new EditorBreadcrumbsComponent(page);
        headerActions = new ProjectHeaderActionsComponent(page);
        overview = new ProjectOverviewTabComponent(page);
        files = new ProjectFilesTabComponent(page);
        history = new ProjectHistoryTabComponent(page);
        openRevisionSelect = new WebElement(page, "xpath=//*[@data-testid='open-revision-select']", "openRevisionSelect");
        openRevisionOption = new WebElement(page, "xpath=//div[contains(@class,'ant-select-item-option')][@title=%s]", "openRevisionOption");
        openRevisionSubmit = new WebElement(page, "xpath=//*[@data-testid='open-revision-submit']", "openRevisionSubmit");
        openRevisionOptions = createElementList("xpath=//div[contains(@class,'ant-select-item-option')]", "openRevisionOptions");
        exportProjectModalComponent = new ExportProjectModalComponent();
        mergeTargetBranchSelect = new WebElement(page, "xpath=//*[@data-testid='merge-target-branch']", "mergeTargetBranchSelect");
        mergeBranchOptions = createElementList("xpath=//div[contains(@class,'ant-select-item-option')]//div[contains(@class,'ant-select-item-option-content')]", "mergeBranchOptions");
        copyProjectDialogComponent = new CopyProjectDialogComponent();
        configureCommitInfoComponent = createScopedComponent(ConfigureCommitInfoComponent.class, "xpath=//div[@role='dialog'][.//div[contains(@class,'ant-modal-title') and normalize-space()='Configure Git Commit Info']]", "configureCommitInfoComponent");
        configureCommitInfoShade = new WebElement(page, "xpath=//div[@role='dialog'][.//div[contains(@class,'ant-modal-title') and normalize-space()='Configure Git Commit Info']]", "configureCommitInfoShade");
        syncUpdatesDialogComponent = new SyncUpdatesDialogComponent();
        detailRoot = new WebElement(page, "xpath=//*[@data-testid='project-detail']", "detailRoot");
        errorNotification = new WebElement(page, "xpath=(//div[contains(@class,'ant-notification-notice')])[last()]", "errorNotification");
        busyVeil = new WebElement(page, "xpath=//*[@data-testid='project-workspace-overlay']", "busyVeil");
    }

    public ProjectHistoryTabComponent getHistoryTab() {
        openHistoryTab();
        return history;
    }

    public ProjectOverviewTabComponent getOverviewTab() {
        openOverviewTab();
        return overview;
    }

    public ProjectDetailPage writeDeployConfigServiceName(String serviceName) {
        openPublishTab();
        deployConfigEditBtn().waitForVisible(DEFAULT_TIMEOUT_MS).click();
        new WebElement(page, "xpath=//input[@data-testid='deploy-service-name']", "deployServiceName")
                .waitForVisible(DEFAULT_TIMEOUT_MS).fill(serviceName);
        deployConfigSaveBtn().waitForVisible(DEFAULT_TIMEOUT_MS).click();
        waitUntilSpinnerLoaded();
        return this;
    }

    public ProjectDetailPage setProvideRuntimeContext(boolean provided) {
        openPublishTab();
        deployConfigEditBtn().waitForVisible(DEFAULT_TIMEOUT_MS).click();
        WebElement runtimeContext = new WebElement(page, "xpath=//button[@data-testid='deploy-runtime-context']",
                "provideRuntimeContextSwitch");
        runtimeContext.waitForVisible(DEFAULT_TIMEOUT_MS);
        if (Boolean.parseBoolean(runtimeContext.getAttribute("aria-checked")) != provided) {
            runtimeContext.click();
        }
        deployConfigSaveBtn().waitForVisible(DEFAULT_TIMEOUT_MS).click();
        waitUntilSpinnerLoaded();
        deployConfigEditBtn().waitForVisible(DEFAULT_TIMEOUT_MS);
        WaitUtil.requireCondition(() -> Boolean.parseBoolean(runtimeContext.getAttribute("aria-checked")) == provided,
                DEFAULT_TIMEOUT_MS, 250, "Waiting for the saved deploy configuration to say whether it provides "
                        + "the runtime context");
        return this;
    }

    public ProjectDetailPage startEditingDeployConfig() {
        openPublishTab();
        deployConfigEditBtn().waitForVisible(DEFAULT_TIMEOUT_MS).click();
        return this;
    }

    public boolean isDeployConfigXmlEditable() {
        WebElement xml = deployConfigXml().waitForVisible(DEFAULT_TIMEOUT_MS);
        return WaitUtil.waitForCondition(() -> "true".equals(xml.getAttribute("contenteditable")), DEFAULT_TIMEOUT_MS, 250,
                "Waiting for the Configuration (XML) block to take input");
    }

    public ProjectDetailPage typeIntoDeployConfigXml(String text) {
        deployConfigXml().waitForVisible(DEFAULT_TIMEOUT_MS).click();
        deployConfigXml().fillSequentially(text);
        return this;
    }

    public String getDeployConfigXml() {
        openPublishTab();
        return deployConfigXml().waitForVisible(DEFAULT_TIMEOUT_MS).getInnerText().trim();
    }

    public ProjectDetailPage typeDeployPublisherAndConfirm(String publisher) {
        WebElement input = new WebElement(page, "xpath=//*[@data-testid='deploy-publishers']//input",
                "deployPublishersInput");
        input.waitForVisible(DEFAULT_TIMEOUT_MS).fillSequentially(publisher);
        input.press("Enter");
        input.press("Escape");
        return this;
    }

    public String getDeployPublishers() {
        return new WebElement(page, "xpath=//*[@data-testid='deploy-publishers']", "deployPublishers")
                .waitForVisible(DEFAULT_TIMEOUT_MS).getInnerText().trim();
    }

    public ProjectDetailPage saveDeployConfig() {
        deployConfigSaveBtn().waitForVisible(DEFAULT_TIMEOUT_MS).click();
        waitUntilSpinnerLoaded();
        deployConfigEditBtn().waitForVisible(DEFAULT_TIMEOUT_MS);
        return this;
    }

    private WebElement deployConfigXml() {
        return new WebElement(page,
                "xpath=//*[@data-testid='deploy-configuration']//div[contains(@class,'cm-content')]",
                "deployConfigXml");
    }

    private WebElement deployConfigEditBtn() {
        return new WebElement(page, "xpath=//*[@data-testid='deploy-config-edit']", "deployConfigEdit");
    }

    private WebElement deployConfigSaveBtn() {
        return new WebElement(page, "xpath=//*[@data-testid='deploy-config-save']", "deployConfigSave");
    }

    public boolean isDeployConfigMigrateOffered() {
        openPublishTab();
        return new WebElement(page, "xpath=//*[@data-testid='deploy-migrate']", "deployConfigMigrate")
                .isVisible(DEFAULT_TIMEOUT_MS / 2);
    }

    public ProjectDetailPage migrateDeployConfig() {
        openPublishTab();
        new WebElement(page, "xpath=//*[@data-testid='deploy-migrate']", "deployConfigMigrate")
                .waitForVisible(DEFAULT_TIMEOUT_MS).click();
        waitUntilSpinnerLoaded();
        return this;
    }

    private void openPublishTab() {
        publishTab.waitForVisible(DEFAULT_TIMEOUT_MS).click();
        waitUntilSpinnerLoaded();
    }

    public String whyTheManagementTabRefused() {
        openManagementTab();
        return accessRefusal.isVisible(DEFAULT_TIMEOUT_MS / 4)
                ? accessRefusal.getInnerText().trim().replace("\n", " ")
                : "";
    }

    public boolean managementTabListsRoles() {
        openManagementTab();
        return WaitUtil.waitForCondition(() -> accessRoles.getLocator().count() > 0, DEFAULT_TIMEOUT_MS, 250,
                "Waiting for the Management tab to read the roles of the project");
    }

    public String openAddAccessDialogAndGetUsernameHint() {
        openManagementTab();
        new WebElement(page, "xpath=//*[@data-testid='access-add']", "addAccessButton")
                .waitForVisible(DEFAULT_TIMEOUT_MS).click();
        return new WebElement(page,
                "xpath=//*[@data-testid='add-access-sid']//*[contains(concat(' ',normalize-space(@class),' '),' ant-select-placeholder ')]",
                "addAccessUsernameHint").waitForVisible(DEFAULT_TIMEOUT_MS).getInnerText().trim();
    }

    public ProjectDetailPage cancelAddAccessDialog() {
        new WebElement(page,
                "xpath=//div[@role='dialog'][.//*[@data-testid='add-access-sid']]//button[normalize-space()='Cancel']",
                "addAccessCancelButton").click();
        new WebElement(page, "xpath=//*[@data-testid='add-access-sid']", "addAccessUsername")
                .waitForHidden(DEFAULT_TIMEOUT_MS);
        return this;
    }

    public ProjectDetailPage grantAccess(String username, String role) {
        openManagementTab();
        new WebElement(page, "xpath=//*[@data-testid='access-add']", "addAccessButton")
                .waitForVisible(DEFAULT_TIMEOUT_MS).click();
        new WebElement(page, "xpath=//*[@data-testid='add-access-sid']//input", "addAccessUsernameInput")
                .waitForVisible(DEFAULT_TIMEOUT_MS).fill(username);
        pickDropdownOption(username);
        new WebElement(page, "xpath=//*[@data-testid='add-access-role']", "addAccessRole")
                .waitForVisible(DEFAULT_TIMEOUT_MS).click();
        pickDropdownOption(role);
        new WebElement(page, "xpath=//*[@data-testid='add-access-submit']", "addAccessSubmit").click();
        new WebElement(page, "xpath=//*[@data-testid='add-access-sid']", "addAccessUsername")
                .waitForHidden(DEFAULT_TIMEOUT_MS);
        return this;
    }

    public String getAccessRole(String username) {
        openManagementTab();
        WebElement select = accessRoleSelect(username);
        return select.isVisible(DEFAULT_TIMEOUT_MS / 2) ? select.getInnerText().trim() : "";
    }

    public ProjectDetailPage changeAccessRole(String username, String role) {
        openManagementTab();
        accessRoleSelect(username).waitForVisible(DEFAULT_TIMEOUT_MS).click();
        pickDropdownOption(role);
        WaitUtil.requireCondition(() -> role.equals(getAccessRole(username)), DEFAULT_TIMEOUT_MS, 250,
                "Waiting for the role of " + username + " to read " + role);
        return this;
    }

    public ProjectDetailPage revokeAccess(String username) {
        openManagementTab();
        new WebElement(page, "xpath=//*[@data-testid='access-remove-project-" + username + "']", "revokeAccessButton")
                .waitForVisible(DEFAULT_TIMEOUT_MS).click();
        new WebElement(page,
                "xpath=//div[contains(concat(' ',normalize-space(@class),' '),' ant-popover ')]//button[contains(@class,'ant-btn-primary')]",
                "revokeAccessConfirm").waitForVisible(DEFAULT_TIMEOUT_MS).click();
        accessRoleSelect(username).waitForHidden(DEFAULT_TIMEOUT_MS);
        return this;
    }

    private WebElement accessRoleSelect(String username) {
        return new WebElement(page, "xpath=//*[@data-testid='access-role-project-" + username + "']", "accessRole");
    }

    private void pickDropdownOption(String title) {
        new WebElement(page,
                "xpath=//div[contains(concat(' ',normalize-space(@class),' '),' ant-select-dropdown ')]"
                        + "//div[contains(@class,'ant-select-item-option')][not(contains(@class,'ant-select-item-option-content'))][@title='" + title + "']",
                "dropdownOption").waitForVisible(DEFAULT_TIMEOUT_MS).click();
    }

    public boolean isManagementTabOffered() {
        return managementTab.isVisible(DEFAULT_TIMEOUT_MS / 2);
    }

    public boolean isHistoryTabOffered() {
        overviewTab.waitForVisible(DEFAULT_TIMEOUT_MS);
        return historyTab.isVisible();
    }

    public boolean isHistoryTabSelected() {
        overviewTab.waitForVisible(DEFAULT_TIMEOUT_MS);
        return selectedHistoryTab.isVisible();
    }

    public boolean isPageNotFound() {
        return notFoundCode.isVisible(DEFAULT_TIMEOUT_MS / 4);
    }

    public ProjectDetailPage openManagementTab() {
        if (!accessPanel.isVisible(DEFAULT_TIMEOUT_MS / 5) && isManagementTabOffered()) {
            managementTab.click();
            waitUntilSpinnerLoaded();
        }
        return this;
    }

    public ProjectDetailPage openOverviewTab() {
        overviewTab.click();
        waitUntilSpinnerLoaded();
        return this;
    }

    public ProjectDetailPage openFilesTab() {
        detailRoot.waitForVisible(DEFAULT_TIMEOUT_MS);
        files.showProjectInTree();
        return this;
    }

    public ProjectDetailPage openHistoryTab() {
        historyTab.click();
        waitUntilSpinnerLoaded();
        return this;
    }

    public ProjectDetailPage clickHeaderAction(String actionLabel) {
        headerActions.clickAction(actionLabel);
        return this;
    }

    public boolean isHeaderActionEnabled(String actionLabel) {
        return headerActions.isActionEnabled(actionLabel);
    }

    public boolean isBusy() {
        return busyVeil.isVisible(HEADER_ACTION_PROBE_MS);
    }

    public boolean isBusyWithBranchSwitch() {
        return overview.isBranchSwitching();
    }

    public ProjectDetailPage startSwitchBranch(String branchName) {
        overview.chooseBranch(branchName);
        return this;
    }

    public boolean isHeaderActionAvailable(String actionLabel) {
        return headerActions.isActionAvailable(actionLabel);
    }

    public DeleteBranchModalComponent openDeleteBranchDialog() {
        clickHeaderAction("Delete Branch");
        return new DeleteBranchModalComponent().waitForVisible();
    }

    public String getErrorNotification() {
        errorNotification.waitForVisible(DEFAULT_TIMEOUT_MS);
        return errorNotification.getText().trim();
    }

    public ProjectDetailPage createBranch(String branchName) {
        return createBranch(branchName, false);
    }

    public ProjectDetailPage createBranch(String branchName, boolean switchAfter) {
        String sourceBranch = getCurrentBranch();
        copyIntoNewBranch(branchName);
        waitUntilLandedOnBranch(branchName);
        if (!switchAfter) {
            switchBranch(sourceBranch);
        }
        return this;
    }

    public ProjectDetailPage copyIntoNewBranch(String branchName) {
        clickHeaderAction("Copy");
        copyProjectDialogComponent.waitForDialogToAppear().setBranchName(branchName);
        copyProjectDialogComponent.clickCopyButton();
        fillCommitInfoIfShown();
        return this;
    }

    public ProjectDetailPage copyIntoNewBranchDiscardingChanges(String branchName) {
        clickHeaderAction("Copy");
        copyProjectDialogComponent.waitForDialogToAppear().setBranchName(branchName);
        copyProjectDialogComponent.clickCopyButton(false);
        fillCommitInfoIfShown();
        copyProjectDialogComponent.confirmDiscardingChanges();
        waitUntilLandedOnBranch(branchName);
        return this;
    }

    private void waitUntilLandedOnBranch(String branchName) {
        waitUntilSpinnerLoaded();
        WaitUtil.waitForCondition(() -> branchName.equals(getCurrentBranch()), DEFAULT_TIMEOUT_MS, 500,
                "Waiting for the project to land on branch " + branchName);
    }

    public MessageComponent.NoticeColors copyIntoNewBranchReadingNotice(String branchName, String noticeText) {
        clickHeaderAction("Copy");
        copyProjectDialogComponent.waitForDialogToAppear().setBranchName(branchName);
        copyProjectDialogComponent.clickCopyButton();
        return WaitUtil.waitForResult(() -> {
                    if (configureCommitInfoShade.isVisible(NOTICE_POLL_MS)) {
                        configureCommitInfoComponent.fillCommitInfoWithRandomData();
                    }
                    return readNoticeColorsMentioning(noticeText);
                }, DEFAULT_TIMEOUT_MS, 100, "Waiting for a notification that mentions " + noticeText)
                .orElseThrow(() -> new AssertionError("No notification mentions " + noticeText));
    }

    private Optional<MessageComponent.NoticeColors> readNoticeColorsMentioning(String text) {
        try {
            for (MessageComponent message : getMessages()) {
                if (message.getFullText().contains(text)) {
                    MessageComponent.NoticeColors colors = message.getColors();
                    return colors.background().isBlank() ? Optional.empty() : Optional.of(colors);
                }
            }
        } catch (RuntimeException e) {
            return Optional.empty();
        }
        return Optional.empty();
    }

    public String createBranchExpectingError(String branchName) {
        clickHeaderAction("Copy");
        copyProjectDialogComponent.waitForDialogToAppear().setBranchName(branchName);
        copyProjectDialogComponent.clickCopyButton(false);
        String errors = String.join(" ", copyProjectDialogComponent.waitForErrors(DEFAULT_TIMEOUT_MS));
        if (errors.isEmpty()) {
            fillCommitInfoIfShown();
            waitUntilSpinnerLoaded();
        }
        return errors;
    }

    public ProjectDetailPage cancelCopyDialog() {
        copyProjectDialogComponent.clickCancelButton();
        return this;
    }

    public ProjectDetailPage switchBranch(String branchName) {
        openOverviewTab();
        overview.switchBranch(branchName);
        return this;
    }

    public boolean isBranchPresent(String branchName) {
        openOverviewTab();
        return overview.isBranchPresent(branchName);
    }

    public String getCurrentBranch() {
        openOverviewTab();
        return overview.getCurrentBranch();
    }

    public String getShownBranch() {
        return overview.getCurrentBranch();
    }

    private void fillCommitInfoIfShown() {
        if (configureCommitInfoShade.isVisible(HEADER_ACTION_PROBE_MS)) {
            configureCommitInfoComponent.fillCommitInfoWithRandomData();
        }
    }

    public SyncUpdatesDialogComponent openMergeDialog(String targetBranch) {
        clickHeaderAction("Sync");
        mergeTargetBranchSelect.waitForVisible(DEFAULT_TIMEOUT_MS).click();
        selectMergeBranch(targetBranch);
        return syncUpdatesDialogComponent.waitForVisible();
    }

    private void selectMergeBranch(String targetBranch) {
        WaitUtil.waitForCondition(() -> !mergeBranchOptions.isEmpty(), DEFAULT_TIMEOUT_MS, 200,
                "Waiting for the merge branch options to appear");
        for (WebElement option : mergeBranchOptions) {
            String optionText = option.getText().trim();
            if (optionText.equals(targetBranch) || optionText.startsWith(targetBranch)) {
                option.click();
                return;
            }
        }
        throw new IllegalStateException("Branch '" + targetBranch + "' is not offered by the merge select");
    }

    public String getTagValueForType(String tagType) {
        openOverviewTab();
        return overview.getTagValueForType(tagType);
    }

    public ProjectDetailPage startEditingTags() {
        openOverviewTab();
        overview.startEditingTags();
        return this;
    }

    public int addTagRow() {
        return overview.addTagRow();
    }

    public ProjectDetailPage saveTags() {
        overview.saveTags();
        return this;
    }

    public List<String> getTagKeySuggestions(int row) {
        return overview.getTagKeySuggestions(row);
    }

    public List<String> getTagValueSuggestions(int row) {
        return overview.getTagValueSuggestions(row);
    }

    public List<String> typeTagKey(int row, String text) {
        return overview.typeTagKey(row, text);
    }

    public List<String> typeTagValue(int row, String text) {
        return overview.typeTagValue(row, text);
    }

    public ProjectDetailPage pickTagSuggestion(String text) {
        overview.pickTagSuggestion(text);
        return this;
    }

    public ProjectDetailPage closeTagSuggestions(int row) {
        overview.closeTagSuggestions(row);
        return this;
    }

    public String getTagNotAllowedWarning(String tagType) {
        return tagWarning("tag-not-allowed-" + tagType);
    }

    public String getMandatoryTagsWarning() {
        return tagWarning("tags-mandatory");
    }

    private String tagWarning(String testId) {
        openOverviewTab();
        return new WebElement(page, "xpath=//*[@data-testid='" + testId + "']", testId)
                .waitForVisible(DEFAULT_TIMEOUT_MS).getInnerText().trim();
    }

    public boolean isShownAsMissing() {
        return missingProject.isVisible(DEFAULT_TIMEOUT_MS);
    }

    public String getStatus() {
        return extractOverviewField("Status", "Repository");
    }

    public String waitForStatus(String status) {
        WaitUtil.requireCondition(() -> status.equals(getStatus()), DEFAULT_TIMEOUT_MS, 250,
                "Waiting for the project status " + status);
        return getStatus();
    }

    private String extractOverviewField(String label, String... nextLabels) {
        openOverviewTab();
        return Arrays.stream(nextLabels)
                .map(nextLabel -> overview.extractField(label, nextLabel))
                .min(Comparator.comparingInt(String::length))
                .orElse("");
    }

    public List<String> getOverviewModuleNames() {
        openOverviewTab();
        return overview.getModuleNames();
    }

    public List<String> getOverviewMatchedModuleNames() {
        openOverviewTab();
        return overview.getMatchedModuleNames();
    }

    public ProjectDetailPage migrateOverviewDescriptor() {
        openOverviewTab();
        overview.migrateAndWaitUntilEditable();
        return this;
    }

    public boolean isOverviewMigrateOffered() {
        openOverviewTab();
        return overview.isMigrateOffered();
    }

    public boolean isOverviewEditOffered() {
        openOverviewTab();
        return overview.isEditOffered();
    }

    public boolean isOverviewMigrateEnabled() {
        openOverviewTab();
        return overview.isMigrateEnabled();
    }

    public ProjectDetailPage editOverviewAndSave() {
        openOverviewTab();
        overview.editAndSave();
        return this;
    }

    public ProjectDetailPage editOverviewDescriptionAndSave(String description) {
        openOverviewTab();
        overview.editDescriptionAndSave(description);
        return this;
    }

    public String getOverviewRevision() {
        return extractOverviewField("Revision ID", "Modified");
    }

    public String getOverviewLastChange() {
        return extractOverviewField("Modified", "Comment");
    }

    public String getModifiedBy() {
        openOverviewTab();
        return overview.getModifiedBy();
    }

    public String getModifiedAt() {
        openOverviewTab();
        return overview.getModifiedAt();
    }

    public String getLatestRevisionLabel() {
        return getModifiedBy() + ": " + getModifiedAt();
    }

    public ProjectDetailPage openRevision(String revisionLabel) {
        clickHeaderAction("Open Revision");
        openRevisionSelect.waitForVisible(DEFAULT_TIMEOUT_MS).click();
        openRevisionOption.format(StringUtil.xpathLiteral(revisionLabel)).click();
        openRevisionSubmit.click();
        waitUntilSpinnerLoaded();
        return this;
    }

    public ProjectDetailPage openRevisionByPosition(int position) {
        clickHeaderAction("Open Revision");
        openRevisionSelect.waitForVisible(DEFAULT_TIMEOUT_MS).click();
        WaitUtil.waitForCondition(() -> openRevisionOptions.size() >= position, DEFAULT_TIMEOUT_MS, 250,
                "Waiting for the revision list to hold at least " + position + " entries");
        openRevisionOptions.get(position - 1).click();
        openRevisionSubmit.click();
        waitUntilSpinnerLoaded();
        return this;
    }

    public ExportProjectModalComponent openExportDialog() {
        clickHeaderAction("Export");
        exportProjectModalComponent.waitForDialogToAppear();
        return exportProjectModalComponent;
    }

    public String getProjectId() {
        page.waitForURL(PROJECT_ADDRESS);
        return ProjectLinkUtil.projectIdOf(page.url());
    }

    public String getOverviewPath() {
        return extractOverviewField("Path", "Branch");
    }

    public String getOverviewRepository() {
        return extractOverviewField("Repository", "Path", "Revision ID");
    }

    public List<String> getRevisionDescriptions() {
        openHistoryTab();
        return history.getRevisionDescriptions();
    }

    public boolean isRevisionCommentLinkOffered(String linkText) {
        openHistoryTab();
        return history.isCommentLinkOffered(linkText);
    }

    public ProjectDetailPage clickRevisionCommentLink(String linkText) {
        openHistoryTab();
        history.clickCommentLink(linkText);
        return this;
    }

    public List<String> getRevisionAuthors() {
        openHistoryTab();
        return history.getRevisionAuthors();
    }

    public CompareGitRevisionsDialogComponent openCompareWindow() {
        Page compareWindow = openCompareScreen();
        return new CompareGitRevisionsDialogComponent(compareWindow);
    }

    private Page openCompareScreen() {
        Page compareWindow = page.waitForPopup(() -> clickHeaderAction("Compare"));
        settleCompareWindow(compareWindow);
        return compareWindow;
    }

    private void settleCompareWindow(Page compareWindow) {
        compareWindow.setViewportSize(COMPARE_WINDOW_WIDTH, COMPARE_WINDOW_HEIGHT);
        compareWindow.waitForLoadState();
        LOGGER.info("Compare window: url={}, title={}", compareWindow.url(), compareWindow.title());
        try {
            compareWindow.waitForLoadState(com.microsoft.playwright.options.LoadState.NETWORKIDLE,
                    new Page.WaitForLoadStateOptions().setTimeout(DEFAULT_TIMEOUT_MS));
        } catch (RuntimeException ignored) {
        }
    }

    public CompareGitRevisionsDialogComponent openRevisionCompare() {
        Page compareWindow = openCompareScreen();
        CompareGitRevisionsDialogComponent compare = new CompareGitRevisionsDialogComponent(compareWindow);
        compare.selectRevision(0);
        compare.clickCompareBtn();
        return compare;
    }

    public String getLatestRevisionId() {
        openHistoryTab();
        return history.getLatestRevisionId();
    }

    public int getRevisionsCount() {
        openHistoryTab();
        return history.getRevisionsCount();
    }

    public ProjectDetailPage deleteFile(String fileName) {
        openFilesTab();
        files.deleteFile(fileName);
        return this;
    }

    public String deleteFileReadingWarning(String fileName) {
        openFilesTab();
        return files.deleteFile(fileName);
    }

    public String deleteFileExpectingRefusal(String fileName) {
        openFilesTab();
        return files.deleteFileExpectingRefusal(fileName);
    }

    public boolean isFileListedAt(String filePath) {
        openFilesTab();
        return files.isFileListedAt(filePath);
    }

    public void openFolderInLocalization(String folderName) {
        openFilesTab();
        files.openFolderInLocalization(folderName);
    }

    public void openFileInLocalization(String filePath) {
        openFilesTab();
        files.openFileInLocalization(filePath);
    }

    public String readFileText(String filePath) {
        openFilesTab();
        return files.readFileText(filePath);
    }

    public boolean isFilePresent(String fileName) {
        openFilesTab();
        return files.isNodePresent(fileName);
    }

    public List<String> getListedFilePaths() {
        openFilesTab();
        return files.getListedFilePaths();
    }

    public ProjectDetailPage copyFile(String fileName, String copyName) {
        openFilesTab();
        files.copyFile(fileName, copyName);
        return this;
    }

    public ProjectDetailPage renameFile(String fileName, String newName) {
        openFilesTab();
        files.renameFile(fileName, newName);
        return this;
    }

    public ProjectDetailPage selectFile(String fileName) {
        openFilesTab();
        files.selectFile(fileName);
        return this;
    }

    public boolean isFilePaneShown() {
        return files.isFilePaneShown();
    }

    public boolean isResourceNotFoundShown() {
        return files.isResourceNotFoundShown();
    }

    public boolean waitForFileSelectionDropped(String fileName) {
        return files.waitForFileSelectionDropped(fileName);
    }

    public long waitForFileTreeToList(String fileName) {
        return files.waitForTreeToList(fileName);
    }

    public String getSelectedFileFromUrl() {
        return files.selectedFileParam();
    }

    public String describeFilePaneState(String expectedFileName) {
        return files.describeFilePaneState(expectedFileName);
    }

    public ProjectDetailPage uploadFile(String filePath) {
        return uploadFileAs(filePath, null);
    }

    public ProjectDetailPage uploadFileAs(String filePath, String targetName) {
        return uploadFileAs(filePath, targetName, null);
    }

    public ProjectDetailPage uploadFileInto(String filePath, String targetFolder) {
        return uploadFileAs(filePath, null, targetFolder);
    }

    public ProjectDetailPage uploadFileAs(String filePath, String targetName, String targetFolder) {
        detailRoot.waitForVisible(DEFAULT_TIMEOUT_MS);
        files.uploadFileAs(filePath, targetName, targetFolder);
        return this;
    }

    public boolean isAddFilesMenuAvailable() {
        detailRoot.waitForVisible(DEFAULT_TIMEOUT_MS);
        return files.isAddMenuAvailable();
    }

    public ProjectDetailPage updateFile(String fileName, String newFilePath) {
        pickUpdateFile(fileName, newFilePath);
        confirmUpdateFile();
        return this;
    }

    public ProjectDetailPage pickUpdateFile(String fileName, String newFilePath) {
        openFilesTab();
        files.pickUpdateFile(fileName, newFilePath);
        return this;
    }

    public ProjectDetailPage confirmUpdateFile() {
        files.confirmUpdateFile();
        return this;
    }

    public boolean isUpdateFileNameWarningShown() {
        return files.isUpdateFileNameWarningShown();
    }

    public ProjectDetailPage createFolder(String folderPath) {
        detailRoot.waitForVisible(DEFAULT_TIMEOUT_MS);
        files.createFolder(folderPath);
        return this;
    }

    public ProjectDetailPage createTextFile(String fileName) {
        openFilesTab();
        files.createTextFile(fileName);
        return this;
    }

    public ProjectDetailPage writeFileText(String filePath, String text) {
        openFilesTab();
        files.writeFileText(filePath, text);
        return this;
    }

    public boolean isFolderPresent(String folderName) {
        openFilesTab();
        return files.isNodePresent(folderName);
    }

    public ProjectDetailPage reloadPage() {
        page.reload();
        waitUntilSpinnerLoaded();
        return this;
    }
}
