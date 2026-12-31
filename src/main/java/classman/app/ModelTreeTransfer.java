package classman.app;

import classman.app.tree.ElementTree;
import classman.model.live.AbstractMember_LIMO;

import javax.swing.DropMode;
import javax.swing.JComponent;
import javax.swing.JTree;
import javax.swing.TransferHandler;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.TreePath;
import java.awt.datatransfer.Transferable;
import java.awt.datatransfer.UnsupportedFlavorException;
import java.io.IOException;

/**
 * Lets the user drag the selected member of a class in the model tree to another place in its block, which is that of the
 * attributes, or of the methods, of the class. A mark shows where it goes. The drop is not accepted anywhere else: not in
 * the other block, not in another class. Nothing is dragged if the selection is no single member, so that the drag of
 * classes into a diagram, which is the business of {@link TreeClassDrag}, isn't touched.
 */
final class ModelTreeTransfer extends TransferHandler {
  private final ElementTree tree;
  private final ModelTreeActions actions;

  /** Makes the tree a drag source and drop target for the members. */
  static void install(ElementTree tree, ModelTreeActions actions) {
    tree.setDragEnabled(true);
    tree.setDropMode(DropMode.INSERT);
    tree.setTransferHandler(new ModelTreeTransfer(tree, actions));
  }

  private ModelTreeTransfer(ElementTree tree, ModelTreeActions actions) {
    this.tree = tree;
    this.actions = actions;
  }

  /** The tree asks when the mouse is pressed, before the press has selected the row, so the row under the mouse says
   * whether a drag may start and not the selection. */
  @Override
  public int getSourceActions(JComponent component) {
    TreePath pressed = tree.pathAtLastPress();
    Object element = pressed == null ? null : ((DefaultMutableTreeNode) pressed.getLastPathComponent()).getUserObject();
    return element instanceof AbstractMember_LIMO member && actions.canReorder(member) ? MOVE : NONE;
  }

  @Override
  protected Transferable createTransferable(JComponent component) {
    AbstractMember_LIMO member = actions.selectedMember();
    return member == null ? null : new MemberTransferable(member);
  }

  @Override
  public boolean canImport(TransferSupport support) {
    if (!support.isDrop() || !support.isDataFlavorSupported(MemberTransferable.FLAVOR)) {
      return false;
    }
    AbstractMember_LIMO member = draggedIn(support);
    return member != null && actions.canReorder(member) && placeOfDrop(support, member) >= 0;
  }

  @Override
  public boolean importData(TransferSupport support) {
    if (!canImport(support)) {
      return false;
    }
    AbstractMember_LIMO member = draggedIn(support);
    actions.moveMember(member, placeOfDrop(support, member));
    return true;
  }

  private static AbstractMember_LIMO draggedIn(TransferSupport support) {
    try {
      return (AbstractMember_LIMO) support.getTransferable().getTransferData(MemberTransferable.FLAVOR);
    }
    catch (UnsupportedFlavorException | IOException notOurs) {
      return null;
    }
  }

  /** @return the place among its kind which the drop means for the member, -1 if the drop is not in its block */
  private static int placeOfDrop(TransferSupport support, AbstractMember_LIMO member) {
    JTree.DropLocation location = (JTree.DropLocation) support.getDropLocation();
    TreePath path = location.getPath();
    if (path == null || location.getChildIndex() < 0) {
      return -1;
    }
    DefaultMutableTreeNode classNode = (DefaultMutableTreeNode) path.getLastPathComponent();
    if (classNode.getUserObject() != member.classifier()) {
      return -1;
    }
    return MemberPlaces.placeOfDrop(classNode, member, location.getChildIndex());
  }
}
