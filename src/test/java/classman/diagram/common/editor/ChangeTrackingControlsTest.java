package classman.diagram.common.editor;

import classman.diagram.common.render.ChangeColors;
import classman.diagram.common.render.ChangePalette;
import org.junit.jupiter.api.Test;

import javax.swing.AbstractButton;
import javax.swing.JMenuItem;
import java.awt.Component;
import java.awt.Container;
import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The palette controls which switch the tracking of changes and choose the change set for the whole document. */
class ChangeTrackingControlsTest {
  static {
    System.setProperty("java.awt.headless", "true");
  }

  private final DocumentHost host = new DocumentHost();
  private final ChangeTrackingControls controls = new ChangeTrackingControls(new EditorTexts(Locale.ENGLISH), host,
    List.of("yellow", "blue"), new ChangePalette(ChangeColors.NONE), EditorIcons.SIZE);

  private AbstractButton button(String name) {
    return ChangeTrackingControls.TRACK_NAME.equals(name) ? controls.trackButton() : controls.changeSetButton();
  }

  private static Component find(Container parent, String name) {
    for (Component child : parent.getComponents()) {
      if (name.equals(child.getName())) {
        return child;
      }
    }
    throw new IllegalStateException("No component " + name);
  }

  /** The switch asks the host to track and shows what the host says. */
  @Test
  void switchTracksChangesInTheDocument() {
    button(ChangeTrackingControls.TRACK_NAME).doClick();
    assertEquals("yellow", host.trackedChangeSet());

    button(ChangeTrackingControls.TRACK_NAME).doClick();
    assertNull(host.trackedChangeSet());
  }

  /** The change set which the user chooses is the one of the document, tracked or not, and the button shows it. */
  @Test
  void chosenChangeSetIsTheDocumentsOne() {
    JMenuItem blue = (JMenuItem) find(controls.popupMenu(), ChangeTrackingControls.itemNameOf("blue"));

    blue.doClick();

    assertEquals("blue", host.currentChangeSet());
    assertNull(host.trackedChangeSet());
    assertTrue(button(ChangeTrackingControls.CHANGE_SET_NAME).getText().startsWith("blue"));
  }

  /** Choosing while the changes are tracked changes the set of the marks at once. */
  @Test
  void choosingWhileTrackingChangesTheMarks() {
    button(ChangeTrackingControls.TRACK_NAME).doClick();

    ((JMenuItem) find(controls.popupMenu(), ChangeTrackingControls.itemNameOf("blue"))).doClick();

    assertEquals("blue", host.trackedChangeSet());
    assertTrue(button(ChangeTrackingControls.TRACK_NAME).isSelected());
  }

  /** A document which is tracked already is shown as switched on. */
  @Test
  void showsTrackingWhichIsOnAlready() {
    DocumentHost tracked = new DocumentHost();
    tracked.trackChanges(true);

    ChangeTrackingControls shown = new ChangeTrackingControls(new EditorTexts(Locale.ENGLISH), tracked,
      List.of("yellow"), new ChangePalette(ChangeColors.NONE), EditorIcons.SIZE);

    assertTrue(shown.trackButton().isSelected());
  }

  private static class DocumentHost implements EditorHost {
    private String tracked;
    private String current = "yellow";

    @Override
    public void sourceChanged(String source) { }

    @Override
    public String source() { return ""; }

    @Override
    public void undo() { }

    @Override
    public void redo() { }

    @Override
    public String trackedChangeSet() { return tracked; }

    @Override
    public String currentChangeSet() { return current; }

    @Override
    public void trackChanges(boolean enabled) { tracked = enabled ? current : null; }

    @Override
    public void chooseChangeSet(String name) {
      current = name;
      if (tracked != null) {
        tracked = name;
      }
    }

    @Override
    public Locale locale() { return Locale.ENGLISH; }
  }
}
