package classman.diagram.common.editor;

/** What the menu of a selected link asks of the editor of the diagram which holds it. */
public interface LinkMenuActions {
  /** @return whether the selected link leads to a diagram which the host can show */
  boolean canOpenSelectedLink();

  /** Shows the diagram which the selected link leads to. */
  void openSelectedLink();

  /** @return whether the selected link has a name which the user can change */
  boolean canRenameSelectedLink();

  /** @return whether the diagram which the selected link leads to can be shown where the host keeps it */
  boolean canShowSelectedLinkTargetInModel();

  /** Shows the diagram which the selected link leads to where the host keeps it. */
  void showSelectedLinkTargetInModel();
}
