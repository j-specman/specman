package classman.app;

import classman.model.live.AbstractElement_LIMO;
import classman.model.live.ProfilePackage_LIMO;
import classman.model.live.Stereotype_LIMO;

import javax.swing.DropMode;
import javax.swing.JComponent;
import javax.swing.JTree;
import javax.swing.TransferHandler;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.TreePath;
import java.awt.datatransfer.Transferable;
import java.awt.datatransfer.UnsupportedFlavorException;
import java.io.IOException;
import java.util.List;
import java.util.function.Consumer;

/**
 * Lets the user drag the selected stereotypes and packages of the profile tree onto a package, or onto the title of the profile for the
 * top level, to move it there. Dropped on a stereotype it goes where that stereotype is. A move which can't be made is
 * not accepted by the tree, and one which clashes with the name of another package is refused with the reason.
 */
final class ProfileTreeTransfer extends TransferHandler {
  private final ProfileTreeActions actions;
  private final ProfileMove move;
  private final Consumer<String> problemReporter;

  /** Makes the tree a drag source and drop target for the moves.
   * @param problemReporter tells the user why a move is refused */
  static void install(JTree tree, ProfileTreeActions actions, ProfileMove move, Consumer<String> problemReporter) {
    tree.setDragEnabled(true);
    tree.setDropMode(DropMode.ON);
    tree.setTransferHandler(new ProfileTreeTransfer(actions, move, problemReporter));
  }

  private ProfileTreeTransfer(ProfileTreeActions actions, ProfileMove move, Consumer<String> problemReporter) {
    this.actions = actions;
    this.move = move;
    this.problemReporter = problemReporter;
  }

  @Override
  public int getSourceActions(JComponent component) {
    return MOVE;
  }

  @Override
  protected Transferable createTransferable(JComponent component) {
    List<AbstractElement_LIMO> dragged = actions.selectedMovables();
    return dragged.isEmpty() ? null : new ProfileElementTransferable(dragged);
  }

  @Override
  public boolean canImport(TransferSupport support) {
    if (!support.isDrop() || !support.isDataFlavorSupported(ProfileElementTransferable.FLAVOR)) {
      return false;
    }
    List<AbstractElement_LIMO> dragged = draggedIn(support);
    return !dragged.isEmpty() && isTarget(support) && move.isPossible(dragged, targetOf(support));
  }

  @Override
  public boolean importData(TransferSupport support) {
    if (!canImport(support)) {
      return false;
    }
    List<AbstractElement_LIMO> dragged = draggedIn(support);
    ProfilePackage_LIMO target = targetOf(support);
    String problem = move.problemOf(dragged, target);
    if (problem != null) {
      problemReporter.accept(problem);
      return false;
    }
    actions.move(dragged, target);
    return true;
  }

  @SuppressWarnings("unchecked")
  private static List<AbstractElement_LIMO> draggedIn(TransferSupport support) {
    try {
      return (List<AbstractElement_LIMO>) support.getTransferable().getTransferData(ProfileElementTransferable.FLAVOR);
    }
    catch (UnsupportedFlavorException | IOException notOurs) {
      return List.of();
    }
  }

  /** @return whether the drop is on the title, a package or a stereotype, which are the places which name a package */
  private static boolean isTarget(TransferSupport support) {
    Object userObject = userObjectAt(support);
    return userObject instanceof String || userObject instanceof ProfilePackage_LIMO || userObject instanceof Stereotype_LIMO;
  }

  /** @return the package which the drop is on, or which the stereotype it is on lies in, null for the top level */
  private static ProfilePackage_LIMO targetOf(TransferSupport support) {
    Object userObject = userObjectAt(support);
    if (userObject instanceof ProfilePackage_LIMO profilePackage) {
      return profilePackage;
    }
    return userObject instanceof Stereotype_LIMO stereotype ? stereotype.profilePackage.get() : null;
  }

  private static Object userObjectAt(TransferSupport support) {
    TreePath path = ((JTree.DropLocation) support.getDropLocation()).getPath();
    return path == null ? null : ((DefaultMutableTreeNode) path.getLastPathComponent()).getUserObject();
  }
}
