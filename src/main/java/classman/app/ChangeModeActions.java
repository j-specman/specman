package classman.app;

import classman.diagram.common.model.v001.change.ChangeResolution_V001;
import classman.model.live.ClassmanModel_LIMO;

import java.util.function.Supplier;

/** What the user can do with the tracking of changes of the model: switch it, choose the change set, and accept or
 * reject the marks of the change set. The model is the one of the window at the moment, which changes when another
 * model is opened. */
final class ChangeModeActions {
  private final Supplier<ClassmanModel_LIMO> model;

  /** @param model gives the model which the window shows now */
  ChangeModeActions(Supplier<ClassmanModel_LIMO> model) {
    this.model = model;
  }

  boolean isTracking() {
    return model.get().settings().changeModeEnabled.get();
  }

  /** @return the change set the model is on, whether or not changes are tracked */
  String changeSet() {
    return model.get().settings().currentChangeSet();
  }

  void track(boolean enabled) {
    model.get().settings().trackChanges(enabled);
  }

  void choose(String changeSet) {
    model.get().settings().chooseChangeSet(changeSet);
  }

  /** Accepts the marks of the change set in the model and all diagrams, in one step of the history. */
  void accept() {
    new ModelChangeResolution(model.get()).resolve(changeSet(), ChangeResolution_V001.ACCEPT);
  }

  /** Rejects the marks of the change set in the model and all diagrams, in one step of the history. */
  void reject() {
    new ModelChangeResolution(model.get()).resolve(changeSet(), ChangeResolution_V001.REJECT);
  }

  /** Gives the marks of the change set to the chosen change set, in the model and all diagrams, in one step of the history. */
  void merge(String source) {
    new ModelChangeSetMerge(model.get()).merge(source, changeSet());
  }
}
