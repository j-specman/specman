package classman.app;

import classman.app.tree.PendingNode;
import classman.app.tree.ProfileTreeModel;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Stereotype_LIMO;

import javax.swing.JTree;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.TreePath;
import java.util.List;
import java.util.function.Function;

/** What the user can do with the tree of the profile: create a stereotype, rename the selected one, and delete it. */
class ProfileTreeActions {
  private final JTree tree;
  private final ProfileTreeModel treeModel;
  private final ClassmanModel_LIMO model;
  private final DeletionConfirmer confirmer;
  private final Function<Stereotype_LIMO, StereotypeProperties> propertiesDialog;

  /** @param propertiesDialog lets the user change the properties of a stereotype, gives null if the user gives up */
  ProfileTreeActions(JTree tree, ProfileTreeModel treeModel, ClassmanModel_LIMO model, DeletionConfirmer confirmer,
                     Function<Stereotype_LIMO, StereotypeProperties> propertiesDialog) {
    this.tree = tree;
    this.treeModel = treeModel;
    this.model = model;
    this.confirmer = confirmer;
    this.propertiesDialog = propertiesDialog;
  }

  /** Lets the user type the name of a new stereotype into its place at the end of the profile, see
   * {@link NewElementTyping}. The new stereotype has its name as label, so that it shows something. */
  void createStereotype() {
    NewElementTyping.start(tree, treeModel, new PendingNode(name -> select(createLabeled(name))));
  }

  private Stereotype_LIMO createLabeled(String name) {
    Stereotype_LIMO[] created = new Stereotype_LIMO[1];
    model.compose(() -> {
      created[0] = model.createStereotype(name);
      created[0].label.set(name);
    });
    return created[0];
  }

  /** @return whether the selected node is a stereotype, the only node of the profile with a name which can be changed */
  boolean canRename() {
    return selectedStereotype() != null;
  }

  void renameSelected() {
    if (canRename()) {
      tree.startEditingAtPath(tree.getSelectionPath());
    }
  }

  boolean canEdit() {
    return selectedStereotype() != null;
  }

  void editSelected() {
    Stereotype_LIMO selected = selectedStereotype();
    if (selected != null) {
      edit(selected);
    }
  }

  /** Lets the user change the properties of the stereotype in a dialog, and gives it what the user has chosen, as one
   * step for undo. If the user lets it apply to something which some elements which have it are not, they are told which
   * lose it, and may give up: then nothing changes. */
  void edit(Stereotype_LIMO stereotype) {
    StereotypeProperties chosen = propertiesDialog.apply(stereotype);
    if (chosen == null) {
      return;
    }
    if (chosen.appliesTo == stereotype.appliesTo.get()) {
      chosen.applyTo(model, stereotype);
      return;
    }
    StereotypeNarrowing narrowing = new StereotypeNarrowing(model, stereotype, chosen.appliesTo);
    DeletionWarning warning = narrowing.warning();
    if (warning != null && !confirmer.confirm(warning)) {
      return;
    }
    model.compose(() -> {
      narrowing.takeStereotypeAway();
      chosen.applyTo(model, stereotype);
    });
  }

  boolean canDelete() {
    return selectedStereotype() != null;
  }

  /** Deletes the selected stereotype. If somebody has it, the user is told who first and may give up. Afterwards the
   * stereotype which took its place is selected. */
  void deleteSelected() {
    Stereotype_LIMO selected = selectedStereotype();
    if (selected == null) {
      return;
    }
    StereotypeDeletion deletion = new StereotypeDeletion(model, selected);
    DeletionWarning warning = deletion.warning();
    if (warning != null && !confirmer.confirm(warning)) {
      return;
    }
    int index = model.stereotypes().indexOf(selected);
    deletion.perform();
    List<Stereotype_LIMO> remaining = model.stereotypes();
    if (remaining.isEmpty()) {
      tree.setSelectionPath(new TreePath(((DefaultMutableTreeNode) treeModel.getRoot()).getPath()));
    }
    else {
      select(remaining.get(Math.min(index, remaining.size() - 1)));
    }
  }

  private void select(Stereotype_LIMO stereotype) {
    tree.setSelectionPath(new TreePath(treeModel.treeNodeOf(stereotype).getPath()));
  }

  /** Selects the stereotype in the tree and scrolls to it as far as it has to. */
  void show(Stereotype_LIMO stereotype) {
    select(stereotype);
    tree.scrollPathToVisible(tree.getSelectionPath());
  }

  /** @return the selected stereotype, null if the selection is no stereotype */
  Stereotype_LIMO selectedStereotype() {
    TreePath path = tree.getSelectionPath();
    Object selected = path == null ? null : ((DefaultMutableTreeNode) path.getLastPathComponent()).getUserObject();
    return selected instanceof Stereotype_LIMO stereotype ? stereotype : null;
  }
}
