package classman.model.live;

import common.changes.ChangeSetPalette;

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

  /** @return the change set the model is on, whether or not changes are tracked: the one the file names, else the one
   * which every model starts with */
  public String currentChangeSet() {
    String name = changeSetName.get();
    return name != null ? name : ChangeSetPalette.DEFAULT_NAME;
  }

  /** @return the change set whose marks are written now, null if changes are not tracked */
  public String trackedChangeSet() {
    return changeModeEnabled.get() ? currentChangeSet() : null;
  }

  /** Switches the tracking of changes on or off. This is no step of the history: undo takes back what the user did to
   * the model, not the mode they work in. */
  public void trackChanges(boolean enabled) {
    model().runUnrecorded(() -> changeModeEnabled.set(enabled));
  }

  /** Chooses the change set whose marks are written. It is no step of the history, see {@link #trackChanges}. */
  public void chooseChangeSet(String name) {
    model().runUnrecorded(() -> changeSetName.set(name));
  }
}
