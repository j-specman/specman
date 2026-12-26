package classman.app;

import classman.diagram.common.editor.EditorIcons;

import javax.swing.JButton;

/** A small button with an icon and no border, for the heads of tabs and windows. */
class SmallIconButton extends JButton {
  private static final int ICON_SIZE = 14;

  SmallIconButton(String iconPath, String toolTip, Runnable action) {
    super(EditorIcons.read(iconPath, ICON_SIZE));
    setToolTipText(toolTip);
    putClientProperty("JButton.buttonType", "toolBarButton");
    setFocusable(false);
    addActionListener(event -> action.run());
  }
}
