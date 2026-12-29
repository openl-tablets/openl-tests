package tests.ui.webstudio.rules_editor;

import configuration.annotations.AppContainerConfig;
import configuration.annotations.Description;
import configuration.annotations.TestCaseId;
import configuration.appcontainer.AppContainerStartParameters;
import configuration.driver.DriverPool;
import domain.serviceclasses.constants.User;
import domain.ui.webstudio.components.common.CreateNewProjectComponent;
import domain.ui.webstudio.components.common.TabSwitcherComponent;
import domain.ui.webstudio.components.editortabcomponents.CreateTableDialogComponent;
import domain.ui.webstudio.pages.mainpages.EditorPage;
import domain.ui.webstudio.pages.mainpages.RepositoryPage;
import helpers.service.LoginService;
import helpers.service.UserService;
import org.testng.annotations.Test;
import tests.BaseTest;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

public class TestCreateTableCompiledTypesUi extends BaseTest {

    private static final String MODULE = "Main";
    private static final String PROVIDER = "TypesProvider";
    private static final String CONSUMER = "TypesConsumer";
    private static final String BROKEN = "TypesBroken";
    private static final String PROVIDER_ARCHIVE = "CompiledTypes_Provider.zip";
    private static final String CONSUMER_ARCHIVE = "CompiledTypes_Consumer.zip";
    private static final String BROKEN_ARCHIVE = "CompiledTypes_Broken.zip";
    private static final int TEST_VEHICLES_COLUMN = 4;
    private static final int DATA_ADDRESS_COLUMN = 2;
    private static final int DATA_VEHICLES_COLUMN = 3;
    private static final int DATA_COUNTRY_COLUMN = 4;
    private static final int TECHNICAL_NAMES_ROW = 2;

    @Test
    @TestCaseId({"IPBQA-33101", "EPBDS-16427"})
    @Description("EPBDS-16427 A Test table for a rule taking a datatype opens the argument up into a column per field, "
            + "as deep as the datatypes nest, a datatype of a dependency project included (GitHub issue 2418); "
            + "a collection stays one column.")
    @AppContainerConfig(startParams = AppContainerStartParameters.DEFAULT_STUDIO_PARAMS)
    public void testDependencyDatatypeOpensUpInTestTable() {
        EditorPage editorPage = openConsumer();

        CreateTableDialogComponent dialog = openCreateTableDialog(editorPage)
                .selectType("Test")
                .selectTestedTable("Hello");
        assertThat(dialog.getColumnTitles())
                .as("The Policy argument opens up into its fields, the Address of the dependency project into zip and "
                        + "city, while the Vehicle[] collection stays one column")
                .containsExactly("Policy Id", "Policy Number", "Policy Address Zip", "Policy Address City",
                        "Policy Vehicles", "Policy Country", "Result");
        dialog.setCell(0, TEST_VEHICLES_COLUMN, "").save();
        editorPage.waitUntilSpinnerLoaded();

        editorPage.getProblemsPanelComponent().checkNoProblems();
        assertThat(editorPage.getCenterTable().getCellText(1, 1))
                .as("The created table tests Hello")
                .contains("Test Hello");
        assertThat(technicalNames(editorPage))
                .as("The created Test table names its columns by the paths of the opened-up fields")
                .containsExactly("policy.id", "policy.number", "policy.address.zip", "policy.address.city",
                        "policy.vehicles", "policy.country", "_res_");
    }

    @Test
    @TestCaseId({"IPBQA-33101", "EPBDS-16427"})
    @Description("EPBDS-16427 A Data table can be created for a datatype of a dependency project: the Datatype list "
            + "offers it and the grid has a column per field.")
    @AppContainerConfig(startParams = AppContainerStartParameters.DEFAULT_STUDIO_PARAMS)
    public void testDataTableForDependencyDatatype() {
        EditorPage editorPage = openConsumer();

        CreateTableDialogComponent dialog = openCreateTableDialog(editorPage)
                .selectType("Data")
                .setTechnicalName("QaAddresses");
        assertThat(dialog.getDatatypeOptions())
                .as("The Datatype list offers the datatypes of the project and of the dependency project")
                .contains("Address", "Base", "Vehicle", "Policy");
        dialog.selectDatatype("Address");
        assertThat(dialog.getColumnTitles())
                .as("The Data table for Address of the dependency project has a column per field")
                .containsExactly("Zip", "City");
        dialog.save();
        editorPage.waitUntilSpinnerLoaded();

        editorPage.getProblemsPanelComponent().checkNoProblems();
        assertThat(editorPage.getCenterTable().getCellText(1, 1))
                .as("The created Data table is for Address")
                .contains("Data Address QaAddresses");
        assertThat(technicalNames(editorPage))
                .as("The created Data table names its columns by the fields of Address")
                .containsExactly("zip", "city");
    }

    @Test
    @TestCaseId({"IPBQA-33101", "EPBDS-16427"})
    @Description("EPBDS-16427 A Data table for a datatype that extends a datatype of a dependency project has "
            + "the inherited fields first, then its own, and a field typed with a vocabulary of the dependency "
            + "project offers exactly the values of that vocabulary.")
    @AppContainerConfig(startParams = AppContainerStartParameters.DEFAULT_STUDIO_PARAMS)
    public void testDataTableHasInheritedFieldsFirst() {
        EditorPage editorPage = openConsumer();

        CreateTableDialogComponent dialog = openCreateTableDialog(editorPage)
                .selectType("Data")
                .setTechnicalName("QaPolicies")
                .selectDatatype("Policy");
        assertThat(dialog.getColumnTitles())
                .as("The id inherited from Base of the dependency project comes before the own fields of Policy")
                .containsExactly("Id", "Number", "Address", "Vehicles", "Country");
        assertThat(dialog.getCellOptions(0, DATA_COUNTRY_COLUMN))
                .as("The country cell offers the values of the Country vocabulary of the dependency project")
                .containsExactly("US", "CA");
        dialog.setCell(0, DATA_COUNTRY_COLUMN, "CA")
                .setCell(0, DATA_ADDRESS_COLUMN, "")
                .setCell(0, DATA_VEHICLES_COLUMN, "")
                .save();
        editorPage.waitUntilSpinnerLoaded();

        editorPage.getProblemsPanelComponent().checkNoProblems();
        assertThat(technicalNames(editorPage))
                .as("The created Data table starts with the inherited id")
                .containsExactly("id", "number", "address", "vehicles", "country");
        assertThat(editorPage.getCenterTable().getCellTexts())
                .as("The created Data table holds the picked vocabulary value")
                .contains("CA");
    }

    @Test
    @TestCaseId({"IPBQA-33101", "EPBDS-16427"})
    @Description("EPBDS-16427 A transposed datatype, its fields running across the sheet, is read upright: "
            + "a Data table for it has exactly its fields.")
    @AppContainerConfig(startParams = AppContainerStartParameters.DEFAULT_STUDIO_PARAMS)
    public void testDataTableForTransposedDatatype() {
        EditorPage editorPage = openConsumer();

        CreateTableDialogComponent dialog = openCreateTableDialog(editorPage)
                .selectType("Data")
                .setTechnicalName("QaVehicles")
                .selectDatatype("Vehicle");
        assertThat(dialog.getColumnTitles())
                .as("The transposed Vehicle of the dependency project gives its fields make and year, "
                        + "not its types as names")
                .containsExactly("Make", "Year");
        dialog.save();
        editorPage.waitUntilSpinnerLoaded();

        editorPage.getProblemsPanelComponent().checkNoProblems();
        assertThat(technicalNames(editorPage))
                .as("The created Data table has the fields of Vehicle")
                .containsExactly("make", "year");
    }

    @Test
    @TestCaseId({"IPBQA-33101", "EPBDS-16427"})
    @Description("EPBDS-16427 The Type and Extends lists of a new Datatype offer the datatypes and vocabularies "
            + "of a dependency project.")
    @AppContainerConfig(startParams = AppContainerStartParameters.DEFAULT_STUDIO_PARAMS)
    public void testDatatypeListsOfferDependencyTypes() {
        EditorPage editorPage = openConsumer();

        CreateTableDialogComponent dialog = openCreateTableDialog(editorPage)
                .selectType("Datatype")
                .setTechnicalName("QaHolder");
        assertThat(dialog.getExtendsOptions())
                .as("Extends offers the datatypes of the dependency project")
                .contains("Base", "Address", "Vehicle");
        assertThat(dialog.getCellSuggestions(0, 0, "Addr"))
                .as("Type offers Address of the dependency project")
                .contains("Address");
        assertThat(dialog.getCellSuggestions(0, 0, "Countr"))
                .as("Type offers the Country vocabulary of the dependency project")
                .contains("Country");
        dialog.setCell(0, 0, "Country")
                .setCell(0, 1, "homeCountry")
                .save();
        editorPage.waitUntilSpinnerLoaded();

        editorPage.getProblemsPanelComponent().checkNoProblems();
        assertThat(editorPage.getCenterTable().getCellText(1, 1))
                .as("The created datatype is QaHolder")
                .contains("Datatype QaHolder");
        assertThat(editorPage.getCenterTable().getCellTexts())
                .as("The created datatype declares the homeCountry field of the Country vocabulary")
                .contains("Country", "homeCountry");
    }

    @Test
    @TestCaseId({"IPBQA-33101", "EPBDS-16427"})
    @Description("EPBDS-16427 A datatype whose own table does not compile is not offered, and an argument of it "
            + "stays one column, while a datatype that compiles in the same project is offered and opened up.")
    @AppContainerConfig(startParams = AppContainerStartParameters.DEFAULT_STUDIO_PARAMS)
    public void testBrokenDatatypeIsNotOffered() {
        RepositoryPage repositoryPage = loginToRepository();
        repositoryPage.createProject(CreateNewProjectComponent.TabName.ZIP_ARCHIVE, BROKEN, BROKEN_ARCHIVE);
        EditorPage editorPage = new EditorPage();
        editorPage.getEditorLeftProjectModuleSelectorComponent().selectModule(BROKEN, MODULE);
        assertThat(editorPage.getProblemsPanelComponent().getAllErrors())
                .as("The Broken datatype does not compile because its field type does not exist")
                .anyMatch(error -> error.contains("UnknownQaType"));

        CreateTableDialogComponent dialog = openCreateTableDialog(editorPage).selectType("Datatype");
        assertThat(dialog.getExtendsOptions())
                .as("Extends offers Good and not Broken")
                .contains("Good")
                .doesNotContain("Broken");

        dialog.selectType("Data");
        assertThat(dialog.getDatatypeOptions())
                .as("The Datatype list of a Data table offers Good and not Broken")
                .contains("Good")
                .doesNotContain("Broken");

        dialog.selectType("Test").selectTestedTable("UseBroken");
        assertThat(dialog.getColumnTitles())
                .as("An argument of the Broken datatype stays one column")
                .containsExactly("Broken", "Result");

        dialog.selectTestedTable("UseGood");
        assertThat(dialog.getColumnTitles())
                .as("An argument of the Good datatype opens up into its field")
                .containsExactly("Good Name", "Result");
    }

    private EditorPage openConsumer() {
        RepositoryPage repositoryPage = loginToRepository();
        repositoryPage.createProject(CreateNewProjectComponent.TabName.ZIP_ARCHIVE, PROVIDER, PROVIDER_ARCHIVE);
        repositoryPage.openProjectsList()
                .createProject(CreateNewProjectComponent.TabName.ZIP_ARCHIVE, CONSUMER, CONSUMER_ARCHIVE);
        EditorPage editorPage = new EditorPage();
        editorPage.getEditorLeftProjectModuleSelectorComponent().selectModule(CONSUMER, MODULE);
        return editorPage;
    }

    private RepositoryPage loginToRepository() {
        EditorPage editorPage = new LoginService(DriverPool.getPage()).login(UserService.getUser(User.ADMIN));
        return editorPage.getTabSwitcherComponent().selectTab(TabSwitcherComponent.TabName.REPOSITORY);
    }

    private CreateTableDialogComponent openCreateTableDialog(EditorPage editorPage) {
        editorPage.getEditorToolbarPanelComponent().clickCreateTable();
        return editorPage.getCreateTableDialogComponent().waitForDialogToAppear();
    }

    private List<String> technicalNames(EditorPage editorPage) {
        return editorPage.getCenterTable().getRow(TECHNICAL_NAMES_ROW).getValue().stream()
                .filter(text -> !text.isEmpty())
                .toList();
    }
}
