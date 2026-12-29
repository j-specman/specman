package classman.app;

import classman.app.tree.PendingNode;
import classman.app.tree.ProfileTreeModel;
import classman.model.live.AbstractElement_LIMO;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.ProfilePackage_LIMO;
import classman.model.live.Stereotype_LIMO;

import classman.model.v001.ClassmanModel_V001;

import javax.swing.JTree;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.TreePath;
import java.awt.datatransfer.Clipboard;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.StringSelection;
import java.awt.datatransfer.UnsupportedFlavorException;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/** What the user can do with the tree of the profile: create a stereotype or package, rename the selected one, delete,
 * move, and copy stereotypes and packages and paste them. */
class ProfileTreeActions {
  private final JTree tree;
  private final ProfileTreeModel treeModel;
  private final ClassmanModel_LIMO model;
  private final DeletionConfirmer confirmer;
  private final Function<Stereotype_LIMO, StereotypeProperties> propertiesDialog;
  private final Clipboard clipboard;

  /** @param propertiesDialog lets the user change the properties of a stereotype, gives null if the user gives up
   * @param clipboard where copied stereotypes go to, and where pasted ones come from */
  ProfileTreeActions(JTree tree, ProfileTreeModel treeModel, ClassmanModel_LIMO model, DeletionConfirmer confirmer,
                     Function<Stereotype_LIMO, StereotypeProperties> propertiesDialog, Clipboard clipboard) {
    this.tree = tree;
    this.treeModel = treeModel;
    this.model = model;
    this.confirmer = confirmer;
    this.propertiesDialog = propertiesDialog;
    this.clipboard = clipboard;
  }

  /** Lets the user type the name of a new stereotype into its place at the end of the selected package, or of the package
   * of the selected stereotype, or of the top level, see {@link NewElementTyping}. The new stereotype has its name as
   * label, so that it shows something. */
  void createStereotype() {
    ProfilePackage_LIMO parent = packageForNewElement();
    NewElementTyping.start(tree, treeModel, new PendingNode(parent, name -> select(createLabeled(parent, name))));
  }

  /** Lets the user type the name of a new package into its place, where a new stereotype would go. */
  void createProfilePackage() {
    ProfilePackage_LIMO parent = packageForNewElement();
    NewElementTyping.start(tree, treeModel,
      PendingNode.forProfilePackage(parent, name -> select(model.createProfilePackage(parent, name))));
  }

  /** @return the package which a new element goes into: the selected one, else the one of the selected stereotype, null for
   * the top level */
  private ProfilePackage_LIMO packageForNewElement() {
    ProfilePackage_LIMO selectedPackage = selectedPackage();
    if (selectedPackage != null) {
      return selectedPackage;
    }
    Stereotype_LIMO selected = selectedStereotype();
    return selected == null ? null : selected.profilePackage.get();
  }

  private Stereotype_LIMO createLabeled(ProfilePackage_LIMO parent, String name) {
    Stereotype_LIMO[] created = new Stereotype_LIMO[1];
    model.compose(() -> {
      created[0] = model.createStereotype(name);
      created[0].profilePackage.set(parent);
      created[0].label.set(name);
    });
    return created[0];
  }

  /** @return whether the selected node is a package or a stereotype, the nodes of the profile with a name which can be
   * changed */
  boolean canRename() {
    return selectedStereotype() != null || selectedPackage() != null;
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
    return selectedStereotype() != null || selectedPackage() != null;
  }

  /** Deletes the selected stereotype or package. If somebody has the stereotype, or a package has something inside, the user
   * is told first and may give up. Afterwards the stereotype which took the place of a deleted one is selected, or the
   * package which a deleted package was in. */
  void deleteSelected() {
    ProfilePackage_LIMO selectedPackage = selectedPackage();
    if (selectedPackage != null) {
      deletePackage(selectedPackage);
      return;
    }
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

  private void deletePackage(ProfilePackage_LIMO profilePackage) {
    ProfilePackageDeletion deletion = new ProfilePackageDeletion(model, profilePackage);
    DeletionWarning warning = deletion.warning();
    if (warning != null && !confirmer.confirm(warning)) {
      return;
    }
    ProfilePackage_LIMO parent = profilePackage.parent.get();
    deletion.perform();
    if (parent == null) {
      tree.setSelectionPath(new TreePath(((DefaultMutableTreeNode) treeModel.getRoot()).getPath()));
    }
    else {
      select(parent);
    }
  }

  boolean canCopy() {
    return !selectedMovables().isEmpty();
  }

  /** Puts the selected stereotypes and packages, the packages with everything in them, on the clipboard as text, see
   * {@link ProfileSnippet}. */
  void copySelected() {
    List<AbstractElement_LIMO> selected = selectedMovables();
    if (!selected.isEmpty()) {
      clipboard.setContents(new StringSelection(ProfileSnippet.write(model, selected)), null);
    }
  }

  boolean canPaste() {
    return !ProfileSnippet.isEmpty(ProfileSnippet.read(clipboardText()));
  }

  /** Adds copies of the stereotypes and packages on the clipboard where a new stereotype would go, as one step for undo,
   * and selects them. Nothing happens if the clipboard has none. */
  void paste() {
    ClassmanModel_V001 copied = ProfileSnippet.read(clipboardText());
    if (ProfileSnippet.isEmpty(copied)) {
      return;
    }
    List<AbstractElement_LIMO> adopted = new ProfileAdopter(model, copied, packageForNewElement()).adopt();
    if (adopted.isEmpty()) {
      return;
    }
    TreePath[] paths = adopted.stream().map(each -> new TreePath(treeModel.treeNodeOf(each).getPath()))
      .toArray(TreePath[]::new);
    tree.setSelectionPaths(paths);
    expandPasted(adopted);
    tree.scrollPathToVisible(paths[0]);
  }

  /** Opens the pasted packages and the packages inside of them, so that the user sees what has come in and how it is
   * named now. */
  private void expandPasted(List<AbstractElement_LIMO> adopted) {
    for (AbstractElement_LIMO element : adopted) {
      if (element instanceof ProfilePackage_LIMO profilePackage) {
        expand(profilePackage);
        new ProfileSubtree(model, profilePackage).packagesBelow().forEach(this::expand);
      }
    }
  }

  private void expand(ProfilePackage_LIMO profilePackage) {
    tree.expandPath(new TreePath(treeModel.treeNodeOf(profilePackage).getPath()));
  }

  /** @return the text on the clipboard, null if there is none or the clipboard can't be read */
  private String clipboardText() {
    try {
      return clipboard.isDataFlavorAvailable(DataFlavor.stringFlavor)
        ? (String) clipboard.getData(DataFlavor.stringFlavor) : null;
    }
    catch (UnsupportedFlavorException | IOException | IllegalStateException clipboardIsNotAvailable) {
      return null;
    }
  }

  private void select(AbstractElement_LIMO element) {
    TreePath path = new TreePath(treeModel.treeNodeOf(element).getPath());
    tree.setSelectionPath(path);
    tree.scrollPathToVisible(path);
  }

  /** Selects the stereotype in the tree and scrolls to it as far as it has to. */
  void show(Stereotype_LIMO stereotype) {
    select(stereotype);
  }

  /** @return the selected packages and stereotypes, which can be dragged somewhere else, in the order of the selection */
  List<AbstractElement_LIMO> selectedMovables() {
    List<AbstractElement_LIMO> movables = new ArrayList<>();
    TreePath[] paths = tree.getSelectionPaths();
    for (TreePath path : paths == null ? new TreePath[0] : paths) {
      Object selected = ((DefaultMutableTreeNode) path.getLastPathComponent()).getUserObject();
      if (selected instanceof ProfilePackage_LIMO || selected instanceof Stereotype_LIMO) {
        movables.add((AbstractElement_LIMO) selected);
      }
    }
    return movables;
  }

  /** Moves the stereotypes and packages into the package, or to the top level if there is none, and selects what has
   * moved there. */
  void move(List<AbstractElement_LIMO> elements, ProfilePackage_LIMO target) {
    ProfileMove move = new ProfileMove(model);
    List<AbstractElement_LIMO> moved = move.movedBy(elements, target);
    move.perform(elements, target);
    TreePath[] paths = moved.stream().map(element -> new TreePath(treeModel.treeNodeOf(element).getPath()))
      .toArray(TreePath[]::new);
    tree.setSelectionPaths(paths);
    tree.scrollPathToVisible(paths[0]);
  }

  /** @return the selected package of the profile, null if the selection is none */
  ProfilePackage_LIMO selectedPackage() {
    TreePath path = tree.getSelectionPath();
    Object selected = path == null ? null : ((DefaultMutableTreeNode) path.getLastPathComponent()).getUserObject();
    return selected instanceof ProfilePackage_LIMO profilePackage ? profilePackage : null;
  }

  /** @return the selected stereotype, null if the selection is no stereotype */
  Stereotype_LIMO selectedStereotype() {
    TreePath path = tree.getSelectionPath();
    Object selected = path == null ? null : ((DefaultMutableTreeNode) path.getLastPathComponent()).getUserObject();
    return selected instanceof Stereotype_LIMO stereotype ? stereotype : null;
  }
}
