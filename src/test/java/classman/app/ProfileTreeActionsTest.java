package classman.app;

import classman.app.tree.ElementTree;
import classman.app.tree.PendingNode;
import classman.app.tree.ProfileTreeModel;
import classman.model.live.AbstractElement_LIMO;
import classman.model.live.Classifier_LIMO;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.ProfilePackage_LIMO;
import classman.model.live.Stereotype_LIMO;
import classman.model.v001.shared.Metaclass_V001;
import classman.model.v001.shared.ElementStyleModel_V001;
import classman.model.v001.shared.ClassKind_V001;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeCellEditor;
import javax.swing.tree.TreePath;
import java.awt.Component;
import java.awt.Container;
import java.awt.datatransfer.Clipboard;
import java.awt.datatransfer.StringSelection;
import java.lang.reflect.InvocationTargetException;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Creating, renaming and deleting stereotypes through the tree of the profile. */
class ProfileTreeActionsTest {
  private ClassmanModel_LIMO model;
  private ElementTree tree;
  private ProfileTreeModel treeModel;
  private ProfileTreeActions actions;
  private Stereotype_LIMO entity;
  private Stereotype_LIMO service;
  private Classifier_LIMO kunde;
  private DeletionWarning asked;
  private boolean answer = true;
  private java.util.function.Function<Stereotype_LIMO, StereotypeProperties> dialog = stereotype -> null;
  private final List<String> problems = new ArrayList<>();
  private final Clipboard clipboard = new Clipboard("test");

  @BeforeEach
  void setUp() {
    model = new ClassmanModel_LIMO("Bank", new Random(3));
    entity = model.createStereotype("7b2f90c1", "Entity");
    service = model.createStereotype("7b2f90c2", "Service");
    kunde = model.createClassifier(model.root(), ClassKind_V001.CLASS, "Kunde");
    kunde.stereotypeId.set(entity.id());
    treeModel = new ProfileTreeModel(model, "Profile");
    tree = new ElementTree(true);
    tree.setModel(treeModel);
    tree.setNameCheck(new StereotypeNameCheck(model), problems::add);
    actions = new ProfileTreeActions(tree, treeModel, model, warning -> {
      asked = warning;
      return answer;
    }, stereotype -> dialog.apply(stereotype), clipboard);
  }

  /** A new stereotype is only a place in the tree where the name is typed: nothing is in the profile yet. */
  @Test
  void creationWaitsForTheName() {
    actions.createStereotype();
    flush();

    assertTrue(tree.isEditing());
    assertEquals(2, model.stereotypes().size());
    assertTrue(selectedObject() instanceof PendingNode);
    assertEquals(3, treeModel.getChildCount(treeModel.getRoot()));
  }

  /** Once it has a name the stereotype is in the profile and selected, with its name as label, and it is one step for
   * undo. */
  @Test
  void typedNameMakesTheStereotype() {
    model.discardHistory();
    actions.createStereotype();

    typeAndStop("Boundary");

    assertEquals(3, model.stereotypes().size());
    Stereotype_LIMO created = model.stereotypes().get(2);
    assertEquals("Boundary", created.name.get());
    assertEquals("Boundary", created.label.get());
    assertEquals(created, selectedObject());
    assertEquals(3, treeModel.getChildCount(treeModel.getRoot()));
    model.undo();
    assertEquals(2, model.stereotypes().size());
    assertFalse(model.canUndo());
  }

  @Test
  void emptyNameMakesNothing() {
    model.discardHistory();
    actions.createStereotype();

    typeAndStop("  ");

    assertEquals(2, model.stereotypes().size());
    assertEquals(2, treeModel.getChildCount(treeModel.getRoot()));
    assertFalse(tree.isEditing());
    assertFalse(model.canUndo());
  }

  /** A name which another stereotype has is refused, with the reason, and the user goes on typing. */
  @Test
  void takenNameIsRefused() {
    actions.createStereotype();

    typeAndStop("Entity");

    assertEquals(List.of(AppTexts.stereotypeNameTaken("Entity")), problems);
    assertTrue(tree.isEditing());
    assertEquals(2, model.stereotypes().size());
  }

  /** The editors write a stereotype as <<:Name>>, which has room for letters, digits and underscores only. */
  @Test
  void nameWithOtherCharactersIsRefused() {
    Stereotype_LIMO handWritten = model.createStereotype("7b2f90c3", "Two Words");
    select(handWritten);
    actions.renameSelected();

    typeAndStop("Two Words");

    assertEquals(List.of(AppTexts.stereotypeNameInvalid("Two Words")), problems);
    assertTrue(tree.isEditing());
  }

  /** Characters which no name has can't be typed into the field, so the user doesn't have to learn it from a message. */
  @Test
  void charactersOfNoNameCanNotBeTyped() {
    actions.createStereotype();

    JTextField field = textFieldOfEditing();
    field.setText("Domain Value");
    assertEquals("", field.getText());
    field.setText("Domain_Value");
    assertEquals("Domain_Value", field.getText());
    field.setText("Dömain");
    assertEquals("Domain_Value", field.getText());
  }

  /** Enter in the field is no way round the check: the name which another stereotype has is refused then too. */
  @Test
  void enterWithTakenNameIsRefused() {
    actions.createStereotype();
    JTextField field = textFieldOfEditing();
    field.setText("Entity");

    field.postActionEvent();

    assertEquals(List.of(AppTexts.stereotypeNameTaken("Entity")), problems);
    assertTrue(tree.isEditing());
    assertEquals(2, model.stereotypes().size());
  }

  /** Enter with a name which is free makes the stereotype. */
  @Test
  void enterWithFreeNameMakesTheStereotype() {
    actions.createStereotype();
    JTextField field = textFieldOfEditing();
    field.setText("Boundary");

    field.postActionEvent();

    assertTrue(problems.isEmpty());
    assertFalse(tree.isEditing());
    assertEquals(3, model.stereotypes().size());
  }

  /** The name which a stereotype has is shown for renaming as it is, even if it is not one which could be typed. */
  @Test
  void renamingShowsNameWhichCouldNotBeTyped() {
    Stereotype_LIMO handWritten = model.createStereotype("7b2f90c3", "Two Words");
    select(handWritten);

    actions.renameSelected();

    assertEquals("Two Words", textFieldOfEditing().getText());
  }

  @Test
  void renamingChangesTheNameAndKeepsTheUsers() {
    select(service);
    model.discardHistory();

    actions.renameSelected();
    typeAndStop("Dienst");

    assertEquals("Dienst", service.name.get());
    assertEquals(entity.id(), kunde.stereotypeId.get());
    model.undo();
    assertEquals("Service", service.name.get());
  }

  @Test
  void renamingToTakenNameIsRefusedAndToOwnNameIsFine() {
    select(service);
    actions.renameSelected();
    typeAndStop("Entity");
    assertEquals(List.of(AppTexts.stereotypeNameTaken("Entity")), problems);
    assertTrue(tree.isEditing());
    typeAndStop("Service");

    assertFalse(tree.isEditing());
    assertEquals("Service", service.name.get());
  }

  /** What the user changes in the dialog goes to the stereotype in one step for undo, and its users keep it. */
  @Test
  void propertiesFromTheDialogAreApplied() {
    select(entity);
    model.discardHistory();
    dialog = stereotype -> new StereotypeProperties("Aggregate", "Root", "<svg/>", Metaclass_V001.CLASSIFIER,
      stereotype.style.get(), List.of("A", "B"));

    actions.editSelected();

    assertEquals("Aggregate", entity.name.get());
    assertEquals("Root", entity.label.get());
    assertEquals(List.of("A", "B"), entity.tagKeys.get());
    assertEquals("<svg/>", entity.icon.get());
    assertEquals(Metaclass_V001.CLASSIFIER, entity.appliesTo.get());
    assertEquals(entity.id(), kunde.stereotypeId.get());
    model.undo();
    assertEquals("Entity", entity.name.get());
    assertNull(entity.label.get());
    assertEquals(List.of(), entity.tagKeys.get());
    assertNull(entity.icon.get());
    assertEquals(Metaclass_V001.ELEMENT, entity.appliesTo.get());
    assertFalse(model.canUndo());
  }

  /** Letting a stereotype apply to something narrower tells who loses it first. The user who agrees gets it all in one step
   * for undo, the one who gives up gets nothing. */
  @Test
  void narrowedMetaclassWarnsAndTakesTheStereotypeAway() {
    select(entity);
    model.discardHistory();
    dialog = stereotype -> new StereotypeProperties("Entity", null, null, Metaclass_V001.INTERFACE,
      stereotype.style.get(), List.of());

    actions.editSelected();

    assertEquals(AppTexts.CHANGE, asked.confirmLabel());
    assertEquals(List.of("class Kunde"), asked.groups().get(0).shownLines());
    assertEquals(Metaclass_V001.INTERFACE, entity.appliesTo.get());
    assertNull(kunde.stereotypeId.get());
    model.undo();
    assertEquals(Metaclass_V001.ELEMENT, entity.appliesTo.get());
    assertEquals(entity.id(), kunde.stereotypeId.get());
    assertFalse(model.canUndo());
  }

  @Test
  void narrowedMetaclassWhichTheUserRefusesChangesNothing() {
    select(entity);
    model.discardHistory();
    answer = false;
    dialog = stereotype -> new StereotypeProperties("Renamed", null, null, Metaclass_V001.INTERFACE,
      stereotype.style.get(), List.of());

    actions.editSelected();

    assertEquals("Entity", entity.name.get());
    assertEquals(Metaclass_V001.ELEMENT, entity.appliesTo.get());
    assertEquals(entity.id(), kunde.stereotypeId.get());
    assertFalse(model.canUndo());
  }

  /** Nobody is asked when nobody loses it, and not when the metaclass is left as it is. */
  @Test
  void noQuestionWhereNobodyLoses() {
    select(service);
    dialog = stereotype -> new StereotypeProperties("Service", null, null, Metaclass_V001.LIFELINE,
      stereotype.style.get(), List.of());

    actions.editSelected();

    assertNull(asked);
    assertEquals(Metaclass_V001.LIFELINE, service.appliesTo.get());

    select(entity);
    dialog = stereotype -> new StereotypeProperties("Entity", "Root", null, Metaclass_V001.ELEMENT,
      stereotype.style.get(), List.of());
    actions.editSelected();

    assertNull(asked);
    assertEquals("Root", entity.label.get());
  }

  @Test
  void cancelledDialogChangesNothing() {
    select(entity);
    model.discardHistory();

    actions.editSelected();

    assertEquals("Entity", entity.name.get());
    assertFalse(model.canUndo());
  }

  /** The dialog gets the stereotype as it is, and what it hands back unchanged leaves nothing to undo. */
  @Test
  void unchangedPropertiesLeaveNothingToUndo() {
    select(entity);
    model.discardHistory();
    dialog = StereotypeProperties::of;

    actions.editSelected();

    assertFalse(model.canUndo());
  }

  /** The profile node itself has no name which can be changed, and can't be deleted. */
  @Test
  void profileNodeIsFixed() {
    tree.setSelectionPath(new TreePath(((DefaultMutableTreeNode) treeModel.getRoot()).getPath()));

    assertFalse(actions.canRename());
    assertFalse(actions.canDelete());
    assertFalse(actions.canEdit());
  }

  /** A stereotype which somebody has is deleted after the user was told who, and goes from them. */
  @Test
  void usedStereotypeIsDeletedAfterConfirmation() {
    select(entity);

    actions.deleteSelected();

    assertNotNull(asked);
    assertEquals("Delete stereotype \"Entity\"?", asked.question());
    assertFalse(model.stereotypes().contains(entity));
    assertNull(kunde.stereotypeId.get());
    assertEquals(service, selectedObject());
  }

  @Test
  void givingUpKeepsTheStereotype() {
    answer = false;
    select(entity);

    actions.deleteSelected();

    assertTrue(model.stereotypes().contains(entity));
    assertEquals(entity.id(), kunde.stereotypeId.get());
  }

  @Test
  void unusedStereotypeIsDeletedWithoutQuestion() {
    select(service);

    actions.deleteSelected();

    assertNull(asked);
    assertFalse(model.stereotypes().contains(service));
  }

  private void typeAndStop(String text) {
    textFieldOfEditing().setText(text);
    onEventThread(tree::stopEditing);
  }

  private JTextField textFieldOfEditing() {
    flush();
    DefaultTreeCellEditor editor = (DefaultTreeCellEditor) tree.getCellEditor();
    TreePath path = tree.getEditingPath();
    Component container = editor.getTreeCellEditorComponent(tree, path.getLastPathComponent(), true, false, true,
      tree.getRowForPath(path));
    return textFieldIn(container);
  }

  /** Runs the call on the event thread, where the tree and what it starts for later belong together. */
  private static void onEventThread(Runnable call) {
    try {
      SwingUtilities.invokeAndWait(call);
    }
    catch (InterruptedException | InvocationTargetException e) {
      throw new IllegalStateException(e);
    }
  }

  private static void flush() {
    try {
      SwingUtilities.invokeAndWait(() -> { });
    }
    catch (InterruptedException | InvocationTargetException e) {
      throw new IllegalStateException(e);
    }
  }

  private static JTextField textFieldIn(Component component) {
    if (component instanceof JTextField field) {
      return field;
    }
    if (component instanceof Container container) {
      for (Component child : container.getComponents()) {
        JTextField found = textFieldIn(child);
        if (found != null) {
          return found;
        }
      }
    }
    return null;
  }

  private Object selectedObject() {
    return ((DefaultMutableTreeNode) tree.getSelectionPath().getLastPathComponent()).getUserObject();
  }

  private void select(AbstractElement_LIMO element) {
    tree.setSelectionPath(new TreePath(treeModel.treeNodeOf(element).getPath()));
  }

  private List<Object> childrenOf(Object element) {
    List<Object> children = new ArrayList<>();
    DefaultMutableTreeNode node = element == null ? (DefaultMutableTreeNode) treeModel.getRoot()
      : treeModel.treeNodeOf((AbstractElement_LIMO) element);
    for (int index = 0; index < node.getChildCount(); index++) {
      children.add(((DefaultMutableTreeNode) node.getChildAt(index)).getUserObject());
    }
    return children;
  }

  /** A new package is made from the name typed into its place, on the top level if nothing is selected, in one step for
   * undo. */
  @Test
  void typedNameMakesTheProfilePackage() {
    model.discardHistory();
    actions.createProfilePackage();
    assertTrue(selectedObject() instanceof PendingNode);

    typeAndStop("Icons");

    ProfilePackage_LIMO created = model.profilePackages().get(0);
    assertEquals("Icons", created.name.get());
    assertNull(created.parent.get());
    assertEquals(created, selectedObject());
    assertEquals(List.of(created, entity, service), childrenOf(null));
    model.undo();
    assertTrue(model.profilePackages().isEmpty());
    assertEquals(List.of(entity, service), childrenOf(null));
    assertFalse(model.canUndo());
  }

  /** What is created while a package is selected lies in it, a package as well as a stereotype; with a stereotype of a
   * package selected, next to it. */
  @Test
  void newElementsGoIntoTheSelectedPackage() {
    ProfilePackage_LIMO icons = model.createProfilePackage(null, "Icons");
    select(icons);
    actions.createProfilePackage();
    typeAndStop("Arrows");
    ProfilePackage_LIMO arrows = model.profilePackages().get(1);
    assertSame(icons, arrows.parent.get());

    actions.createStereotype();
    typeAndStop("Left");
    Stereotype_LIMO left = model.stereotypes().get(2);
    assertSame(arrows, left.profilePackage.get());
    assertEquals(List.of(left), childrenOf(arrows));

    actions.createStereotype();
    typeAndStop("Right");
    assertSame(arrows, model.stereotypes().get(3).profilePackage.get());
    assertEquals(List.of(arrows), childrenOf(icons));
  }

  /** In every package the packages stand before the stereotypes, each in the order of the model. */
  @Test
  void packagesStandBeforeStereotypes() {
    ProfilePackage_LIMO icons = model.createProfilePackage(null, "Icons");
    Stereotype_LIMO save = model.createStereotype("7b2f90c3", "Save");
    save.profilePackage.set(icons);
    ProfilePackage_LIMO arrows = model.createProfilePackage(icons, "Arrows");
    ProfilePackage_LIMO more = model.createProfilePackage(null, "More");

    assertEquals(List.of(icons, more, entity, service), childrenOf(null));
    assertEquals(List.of(arrows, save), childrenOf(icons));
    ProfileTreeModel rebuilt = new ProfileTreeModel(model, "Profile");
    assertEquals(4, rebuilt.getChildCount(rebuilt.getRoot()));
    assertEquals(2, rebuilt.getChildCount(rebuilt.treeNodeOf(icons)));
  }

  /** A stereotype which is put into another package moves in the tree, and back with undo. */
  @Test
  void stereotypeMovesWithItsPackage() {
    ProfilePackage_LIMO icons = model.createProfilePackage(null, "Icons");

    service.profilePackage.set(icons);

    assertEquals(List.of(icons, entity), childrenOf(null));
    assertEquals(List.of(service), childrenOf(icons));
    model.undo();
    assertEquals(List.of(icons, entity, service), childrenOf(null));
  }

  /** A move through the actions shows in the tree, selects the moved element, and is one step for undo. */
  @Test
  void movedElementShowsInItsNewPackage() {
    ProfilePackage_LIMO icons = model.createProfilePackage(null, "Icons");
    model.discardHistory();

    actions.move(List.of(service), icons);

    assertEquals(List.of(icons, entity), childrenOf(null));
    assertEquals(List.of(service), childrenOf(icons));
    assertEquals(service, selectedObject());
    assertEquals(List.of(service), actions.selectedMovables());
    model.undo();
    assertEquals(List.of(icons, entity, service), childrenOf(null));
    assertFalse(model.canUndo());
  }

  /** Several selected elements are moved together and stay selected in their new place, as one step for undo. */
  @Test
  void selectedElementsAreMovedTogether() {
    ProfilePackage_LIMO icons = model.createProfilePackage(null, "Icons");
    model.discardHistory();
    tree.setSelectionPaths(new TreePath[] {new TreePath(treeModel.treeNodeOf(entity).getPath()),
      new TreePath(treeModel.treeNodeOf(service).getPath())});

    List<AbstractElement_LIMO> dragged = actions.selectedMovables();
    actions.move(dragged, icons);

    assertEquals(List.of(entity, service), dragged);
    assertEquals(List.of(entity, service), childrenOf(icons));
    assertEquals(2, tree.getSelectionCount());
    model.undo();
    assertEquals(List.of(icons, entity, service), childrenOf(null));
    assertFalse(model.canUndo());
  }

  /** A package with something inside is deleted after the user has been told, with all it holds, and the package it was
   * in is selected. Undo brings it all back as one step. */
  @Test
  void packageIsDeletedWithItsContentAfterAsking() {
    ProfilePackage_LIMO icons = model.createProfilePackage(null, "Icons");
    ProfilePackage_LIMO arrows = model.createProfilePackage(icons, "Arrows");
    service.profilePackage.set(arrows);
    model.discardHistory();
    select(arrows);

    actions.deleteSelected();

    assertEquals("Delete package \"Arrows\"?", asked.question());
    assertEquals(List.of(icons), model.profilePackages());
    assertEquals(List.of(entity), model.stereotypes());
    assertEquals(icons, selectedObject());
    assertEquals(List.of(), childrenOf(icons));
    model.undo();
    assertEquals(List.of(arrows), childrenOf(icons));
    assertEquals(List.of(service), childrenOf(arrows));
    assertFalse(model.canUndo());
  }

  /** The user can give up, then nothing is deleted. An empty package goes without a question. */
  @Test
  void deletingPackageCanBeGivenUpAndEmptyOneNeedsNoQuestion() {
    ProfilePackage_LIMO icons = model.createProfilePackage(null, "Icons");
    service.profilePackage.set(icons);
    select(icons);
    answer = false;

    actions.deleteSelected();

    assertEquals(List.of(icons), model.profilePackages());
    assertEquals(2, model.stereotypes().size());
    ProfilePackage_LIMO empty = model.createProfilePackage(null, "Empty");
    select(empty);
    asked = null;
    answer = false;

    actions.deleteSelected();

    assertNull(asked);
    assertEquals(List.of(icons), model.profilePackages());
  }

  /** A package is renamed in the tree like a stereotype. */
  @Test
  void packageIsRenamedInTheTree() {
    ProfilePackage_LIMO icons = model.createProfilePackage(null, "Icons");
    select(icons);

    actions.renameSelected();
    typeAndStop("Pictures");

    assertEquals("Pictures", icons.name.get());
  }

  /** Packages need different names only next to each other, and every character is allowed in them. */
  @Test
  void packageNamesAreCheckedAmongSiblings() {
    ProfilePackage_LIMO icons = model.createProfilePackage(null, "Icons");
    model.createProfilePackage(icons, "Arrows");
    tree.setNameCheck(new ProfileNameCheck(model), problems::add);

    actions.createProfilePackage();
    typeAndStop("Icons");
    assertTrue(tree.isEditing());
    assertEquals(List.of(AppTexts.profilePackageNameTaken("Icons")), problems);

    typeAndStop("My icons & more");
    assertEquals("My icons & more", model.profilePackages().get(2).name.get());

    select(icons);
    actions.createProfilePackage();
    typeAndStop("Arrows");
    assertTrue(tree.isEditing());
    onEventThread(tree::cancelEditing);
    flush();

    select(model.profilePackages().get(2));
    actions.createProfilePackage();
    typeAndStop("Arrows");
    assertEquals(4, model.profilePackages().size());
  }

  /** A copy of a stereotype takes over what it looks like and lands next to the original with the next number, as one
   * step for undo, and is selected. */
  @Test
  void pastedStereotypeIsACountedCopy() {
    entity.label.set("Entity!");
    entity.icon.set("<svg/>");
    entity.appliesTo.set(Metaclass_V001.CLASS);
    entity.tagKeys.set(List.of("OWNER"));
    ElementStyleModel_V001 red = new ElementStyleModel_V001();
    red.fill = "#ff0000";
    entity.style.set(red);
    model.discardHistory();
    select(entity);

    actions.copySelected();
    actions.paste();

    Stereotype_LIMO copy = model.stereotypes().get(2);
    assertEquals("Entity_1", copy.name.get());
    assertEquals("Entity!", copy.label.get());
    assertEquals("<svg/>", copy.icon.get());
    assertEquals(Metaclass_V001.CLASS, copy.appliesTo.get());
    assertEquals(List.of("OWNER"), copy.tagKeys.get());
    assertEquals(red, copy.style.get());
    assertNotEquals(copy.id(), entity.id());
    assertSame(copy, selectedObject());
    model.undo();
    assertEquals(2, model.stereotypes().size());
    assertFalse(model.canUndo());
  }

  /** What is pasted again counts on, and goes where a new stereotype would go: into the selected package. */
  @Test
  void pastingAgainCountsOnInTheSelectedPackage() {
    ProfilePackage_LIMO icons = model.createProfilePackage(null, "Icons");
    select(service);
    actions.copySelected();
    select(icons);

    actions.paste();
    actions.paste();

    assertEquals("Service_1", model.stereotypes().get(2).name.get());
    assertEquals("Service_2", model.stereotypes().get(3).name.get());
    assertSame(icons, model.stereotypes().get(3).profilePackage.get());
    assertEquals(List.of(model.stereotypes().get(2), model.stereotypes().get(3)), childrenOf(icons));
  }

  /** A package is copied with everything in it, also when something inside is selected as well. The copy is selected, open
   * down to its inner packages, and is one step for undo. */
  @Test
  void packageIsCopiedWithItsContent() {
    ProfilePackage_LIMO icons = model.createProfilePackage(null, "Icons");
    ProfilePackage_LIMO arrows = model.createProfilePackage(icons, "Arrows");
    service.profilePackage.set(arrows);
    model.discardHistory();
    tree.setSelectionPaths(new TreePath[] {new TreePath(treeModel.treeNodeOf(icons).getPath()),
      new TreePath(treeModel.treeNodeOf(service).getPath())});
    actions.copySelected();
    tree.setSelectionPath(new TreePath(((DefaultMutableTreeNode) treeModel.getRoot()).getPath()));

    actions.paste();

    ProfilePackage_LIMO copy = model.profilePackages().get(2);
    ProfilePackage_LIMO copyOfArrows = model.profilePackages().get(3);
    assertEquals("Icons_1", copy.name.get());
    assertEquals(3, model.stereotypes().size());
    Stereotype_LIMO copiedService = model.stereotypes().get(2);
    assertEquals("Service_1", copiedService.name.get());
    assertSame(copyOfArrows, copiedService.profilePackage.get());
    assertSame(copy, selectedObject());
    assertTrue(tree.isExpanded(new TreePath(treeModel.treeNodeOf(copy).getPath())));
    assertTrue(tree.isExpanded(new TreePath(treeModel.treeNodeOf(copyOfArrows).getPath())));
    model.undo();
    assertEquals(List.of(icons, arrows), model.profilePackages());
    assertEquals(2, model.stereotypes().size());
  }

  /** Several selected stereotypes travel together, and a clipboard with something else gives nothing to paste. */
  @Test
  void severalStereotypesAreCopiedTogether() {
    tree.setSelectionPaths(new TreePath[] {new TreePath(treeModel.treeNodeOf(entity).getPath()),
      new TreePath(treeModel.treeNodeOf(service).getPath())});
    actions.copySelected();

    actions.paste();

    assertEquals(4, model.stereotypes().size());
    assertEquals(List.of("Entity_1", "Service_1"),
      List.of(model.stereotypes().get(2).name.get(), model.stereotypes().get(3).name.get()));
    clipboard.setContents(new StringSelection("just text"), null);
    assertFalse(actions.canPaste());
  }
}
