package classman.diagram.common.editor;

import classman.diagram.common.render.ChangePalette;
import classman.diagram.common.render.SceneColor;

import javax.swing.AbstractButton;
import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;
import javax.swing.JToggleButton;
import java.util.List;

/**
 * The buttons of the palette for the tracking of changes: one which switches it on and off and one which chooses the
 * change set, shown with the color of its marks. Both work on the whole document, not on this editor only, so they ask
 * the host and show what it answers. The palette puts the buttons where it wants them and tells whether they show their
 * texts next to the icons, see {@link #showText(boolean)}.
 */
public class ChangeTrackingControls {
  public static final String TRACK_NAME = "palette.trackchanges";
  public static final String CHANGE_SET_NAME = "palette.changeset";
  private static final String ITEM_NAME_PREFIX = "palette.changeset.";

  private final EditorHost host;
  private final EditorTexts texts;
  private final ChangePalette palette;
  private final int iconSize;
  private final JToggleButton trackButton = new JToggleButton();
  private final ChangeSetDropdown changeSetButton;
  private final JPopupMenu popup = new JPopupMenu();
  private boolean showsText = true;

  /** @param changeSets the names of the change sets the user can choose from
   * @param palette gives the colors of the marks of a change set
   * @param iconSize the size of the icon of the button which switches the tracking */
  public ChangeTrackingControls(EditorTexts texts, EditorHost host, List<String> changeSets, ChangePalette palette,
                                int iconSize) {
    this.host = host;
    this.texts = texts;
    this.palette = palette;
    this.iconSize = iconSize;

    trackButton.setName(TRACK_NAME);
    trackButton.setIcon(EditorIcons.read(EditorIcons.TRACK_CHANGES, iconSize));
    trackButton.setToolTipText(texts.get("palette.create.trackchanges"));
    trackButton.setFocusable(false);
    trackButton.addActionListener(e -> host.trackChanges(trackButton.isSelected()));

    changeSetButton = new ChangeSetDropdown(popup, changeSets);
    changeSetButton.setName(CHANGE_SET_NAME);
    changeSetButton.setFocusable(false);
    for (String name : changeSets) {
      popup.add(itemOf(name));
    }
    host.whenTrackingChanged(this::refresh);
    refresh();
  }

  private JMenuItem itemOf(String name) {
    JMenuItem item = new JMenuItem(name, new ColorSwatchIcon(palette.strong(name)));
    item.setName(itemNameOf(name));
    item.setBackground(SceneColor.parse(palette.pale(name)));
    item.setOpaque(true);
    item.addActionListener(e -> {
      host.chooseChangeSet(name);
      refresh();
    });
    return item;
  }

  /** The name of the item of the popup which chooses the change set with the given name. */
  public static String itemNameOf(String changeSet) {
    return ITEM_NAME_PREFIX + changeSet;
  }

  /** @return the button which switches the tracking of changes on and off */
  public JToggleButton trackButton() {
    return trackButton;
  }

  /** @return the button which opens the popup for choosing the change set */
  public AbstractButton changeSetButton() {
    return changeSetButton;
  }

  /** @return the popup with the change set items, which are not children of the button */
  public JPopupMenu popupMenu() {
    return popup;
  }

  /** Shows the texts of the buttons next to their icons, or the icons only. */
  public void showText(boolean showsText) {
    this.showsText = showsText;
    refresh();
  }

  /** Shows what the host says about the tracking and the change set. */
  private void refresh() {
    String current = host.currentChangeSet();
    trackButton.setSelected(host.trackedChangeSet() != null);
    trackButton.setText(showsText ? texts.get("palette.label.trackchanges") : null);
    changeSetButton.setText(showsText ? current : null);
    changeSetButton.setToolTipText(texts.get("palette.create.changeset") + " (" + current + ")");
    changeSetButton.setIcon(new ColorSwatchIcon(palette.strong(current), iconSize, iconSize * 2 / 3));
    changeSetButton.setBackground(SceneColor.parse(palette.pale(current)));
  }
}
