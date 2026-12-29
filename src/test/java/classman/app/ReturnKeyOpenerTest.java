package classman.app;

import classman.app.tree.ElementTree;
import classman.app.tree.ProfileTreeModel;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Stereotype_LIMO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.swing.JComponent;
import javax.swing.KeyStroke;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.TreePath;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Return on the selected stereotype of the profile shows its properties. */
class ReturnKeyOpenerTest {
  private ElementTree tree;
  private ProfileTreeModel treeModel;
  private Stereotype_LIMO entity;
  private final List<Stereotype_LIMO> opened = new ArrayList<>();

  @BeforeEach
  void setUp() {
    ClassmanModel_LIMO model = new ClassmanModel_LIMO("Bank", new Random(3));
    entity = model.createStereotype("7b2f90c1", "Entity");
    treeModel = new ProfileTreeModel(model, "Profile");
    tree = new ElementTree(true);
    tree.setModel(treeModel);
    ReturnKeyOpener.install(tree, Stereotype_LIMO.class, opened::add);
  }

  @Test
  void returnOnStereotypeOpensIt() {
    tree.setSelectionPath(new TreePath(treeModel.treeNodeOf(entity).getPath()));

    pressReturn();

    assertEquals(List.of(entity), opened);
    assertFalse(tree.isEditing());
  }

  /** The title of the profile is no stereotype: Return does nothing with it here. */
  @Test
  void returnOnOtherNodeOpensNothing() {
    TreePath root = new TreePath(((DefaultMutableTreeNode) treeModel.getRoot()).getPath());
    tree.setSelectionPath(root);

    pressReturn();

    assertTrue(opened.isEmpty());
  }

  private void pressReturn() {
    Object actionName = tree.getInputMap(JComponent.WHEN_FOCUSED).get(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0));
    tree.getActionMap().get(actionName).actionPerformed(new ActionEvent(tree, ActionEvent.ACTION_PERFORMED, ""));
  }
}
