package classman.app;

import classman.diagram.common.profile.ProfileStereotypes;
import classman.diagram.kind.DiagramKinds;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Diagram_LIMO;
import common.changes.ChangeSetPalette;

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
    String name = model.get().settings().changeSetName.get();
    return name != null ? name : ChangeSetPalette.DEFAULT_NAME;
  }

  void track(boolean enabled) {
    model.get().settings().trackChanges(enabled);
  }

  void choose(String changeSet) {
    model.get().settings().chooseChangeSet(changeSet);
  }

  /** Accepts the marks of the change set in all diagrams, in one step of the history. */
  void accept() {
    resolve(true);
  }

  /** Rejects the marks of the change set in all diagrams, in one step of the history. */
  void reject() {
    resolve(false);
  }

  private void resolve(boolean isAccepting) {
    ClassmanModel_LIMO current = model.get();
    DiagramKinds kinds = new DiagramKinds(new StandaloneClassmanServices(new ProfileStereotypes(current)));
    String changeSet = changeSet();
    current.compose(() -> {
      for (Diagram_LIMO diagram : current.diagrams()) {
        String source = diagram.source.get();
        diagram.source.set(isAccepting ? kinds.accepted(source, changeSet) : kinds.rejected(source, changeSet));
      }
    });
  }
}
