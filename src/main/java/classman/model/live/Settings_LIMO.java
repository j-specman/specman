package classman.model.live;

/** What the application remembers about the model beside its content, like the settings of a Specman model. */
public class Settings_LIMO extends AbstractElement_LIMO {
  /** The ID of the settings, which is no ID of the file. */
  public static final String ID = "settings";

  /** True if changes are tracked right now. */
  public final ModelProperty<Boolean> changeModeEnabled;
  /** The change set whose marks are written, null if the file names none. */
  public final ModelProperty<String> changeSetName;

  Settings_LIMO(ClassmanModel_LIMO model) {
    super(model, ID);
    this.changeModeEnabled = new ModelProperty<>(this, "changeModeEnabled", false);
    this.changeSetName = new ModelProperty<>(this, "changeSetName", null);
  }
}
