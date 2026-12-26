package classman.model.v001;

/** What the application remembers about the model beside its content. Each setting which is null is not in the file and
 * has its default. */
public class ClassmanSettingsModel_V001 {
    /** The name of the model node, which the user can change. */
    public String name;
    public Boolean changeModeEnabled;
    /** The change set whose marks are written. */
    public String changeSetName;

    /** @return true if changes are tracked right now */
    public boolean isChangeModeEnabled() {
        return Boolean.TRUE.equals(changeModeEnabled);
    }

    public boolean isEmpty() {
        return name == null && changeModeEnabled == null && changeSetName == null;
    }
}
