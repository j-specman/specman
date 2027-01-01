package classman.diagram.sequencediagram.editor;

import classman.diagram.common.editor.EditorTexts;
import classman.model.v001.shared.ElementStyleModel_V001;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import org.junit.jupiter.api.Test;

import javax.swing.JMenuItem;
import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.List;
import java.util.function.UnaryOperator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SequenceNoteMenuTest {
  static {
    // The scene is measured with the real fonts, which touch AWT and read this property once.
    System.setProperty("java.awt.headless", "true");
  }

  private static final String SOURCE = "sequencediagram {\n"
    + "  note (aaaaaaa1) at(100, 100) width=100 \"plain\"\n"
    + "  note (aaaaaaa2) change(removed, yellow) at(300, 100) width=100 \"removed\"\n}";
  private static final Point2D IN_PLAIN = new Point2D.Double(110, 110);
  private static final Point2D IN_REMOVED = new Point2D.Double(310, 110);

  private final RecordingSequenceEditorHost host = new RecordingSequenceEditorHost(SOURCE);
  private final EditorTexts texts = new EditorTexts(host.locale());
  private SequenceDiagramEditing editing;

  private NoteContextMenu menuAt(Point2D at, UnaryOperator<ElementStyleModel_V001> picker)
      throws SequenceDiagramParseException {
    editing = new SequenceDiagramEditing(SOURCE, host);
    editing.selectAt(at, 4);
    return new NoteContextMenu(editing, editing.selectedNote(), texts, picker, () -> { });
  }

  private static ElementStyleModel_V001 yellow() {
    ElementStyleModel_V001 style = new ElementStyleModel_V001();
    style.fill = "#ffee00";
    return style;
  }

  private static JMenuItem styleEntry(NoteContextMenu menu) {
    return (JMenuItem) menu.getComponent(0);
  }

  /** The entry gives the note the style which the user chose in the dialog, as one operation. */
  @Test
  void styleChosen() throws SequenceDiagramParseException {
    List<ElementStyleModel_V001> asked = new ArrayList<>();
    NoteContextMenu menu = menuAt(IN_PLAIN, start -> {
      asked.add(start);
      return yellow();
    });

    assertEquals(texts.get("menu.style"), styleEntry(menu).getText());
    styleEntry(menu).doClick(0);

    assertEquals(1, asked.size());
    assertTrue(asked.get(0).isStandard(), "the dialog starts from the style of the note");
    assertEquals("#ffee00", new SequenceDiagramParser_V001().parse(editing.source()).notes().get(0).style.fill);
    assertEquals(1, host.reportedCount());
  }

  /** Cancelling the dialog changes nothing. */
  @Test
  void styleCancelled() throws SequenceDiagramParseException {
    NoteContextMenu menu = menuAt(IN_PLAIN, start -> null);

    styleEntry(menu).doClick(0);

    assertEquals(0, host.reportedCount());
  }

  /** The entry of a note which a change set has removed can't be chosen, and says why. */
  @Test
  void removedNoteCantBeStyled() throws SequenceDiagramParseException {
    NoteContextMenu menu = menuAt(IN_REMOVED, start -> yellow());

    assertFalse(styleEntry(menu).isEnabled());
    assertEquals(texts.get("reason.note.removed"), styleEntry(menu).getToolTipText());
  }

  /** The menu is shown for a note and not for empty space. */
  @Test
  void menuShownForNoteOnly() throws SequenceDiagramParseException {
    editing = new SequenceDiagramEditing(SOURCE, host);
    List<Point2D> shownAt = new ArrayList<>();
    SequencePointerControl control = new SequencePointerControl(editing, () -> { }, () -> { }, message -> { },
      note -> { }, name -> { }, type -> { }, lifeline -> { }, tag -> { }, target -> { }, freeBox -> { }, link -> { }, shownAt::add, pixels -> pixels);

    control.contextMenuRequested(IN_PLAIN);
    control.contextMenuRequested(new Point2D.Double(900, 900));

    assertEquals(List.of(IN_PLAIN), shownAt);
    assertNull(editing.selectedNote(), "empty space selects nothing");
  }
}
