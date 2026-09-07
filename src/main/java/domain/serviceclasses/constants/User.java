package domain.serviceclasses.constants;

public enum User {
    ADMIN("admin");

    private String value;

    User(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }
}
