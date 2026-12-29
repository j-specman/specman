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
import static org.junit.jupiter.api.Assertions.assertTrue;

class SequenceLifelineMenuTest {
  static {
    // The scene is measured with the real fonts, which touch AWT and read this property once.
    System.setProperty("java.awt.headless", "true");
  }

  private static final String SOURCE = "sequencediagram {\n"
    + "  lifeline A (11111111) at(100)\n"
    + "  lifeline B (22222222) change(removed, yellow) at(400)\n}";
  private static final Point2D HEAD_OF_A = new Point2D.Double(100, 5);
  private static final Point2D HEAD_OF_B = new Point2D.Double(400, 5);

  private final RecordingSequenceEditorHost host = new RecordingSequenceEditorHost(SOURCE);
  private final EditorTexts texts = new EditorTexts(host.locale());
  private SequenceDiagramEditing editing;

  private LifelineContextMenu menuAt(Point2D at, UnaryOperator<ElementStyleModel_V001> picker)
      throws SequenceDiagramParseException {
    editing = new SequenceDiagramEditing(SOURCE, host);
    editing.selectAt(at, 4);
    return new LifelineContextMenu(editing, editing.selectedLifeline(), null, texts, picker, lifeline -> { }, () -> { });
  }

  private static ElementStyleModel_V001 yellow() {
    ElementStyleModel_V001 style = new ElementStyleModel_V001();
    style.fill = "#ffee00";
    return style;
  }

  private static JMenuItem styleEntry(LifelineContextMenu menu) {
    return (JMenuItem) menu.getComponent(menu.getComponentCount() - 1);
  }

  /** The entry gives the lifeline the style which the user chose in the dialog, as one operation. */
  @Test
  void styleChosen() throws SequenceDiagramParseException {
    List<ElementStyleModel_V001> asked = new ArrayList<>();
    LifelineContextMenu menu = menuAt(HEAD_OF_A, start -> {
      asked.add(start);
      return yellow();
    });

    assertEquals(texts.get("menu.style"), styleEntry(menu).getText());
    styleEntry(menu).doClick(0);

    assertEquals(1, asked.size());
    assertTrue(asked.get(0).isStandard(), "the dialog starts from the style of the lifeline");
    assertEquals("#ffee00",
      new SequenceDiagramParser_V001().parse(editing.source()).lifelines().get(0).style.fill);
    assertEquals(1, host.reportedCount());
  }

  /** Cancelling the dialog changes nothing. */
  @Test
  void styleCancelled() throws SequenceDiagramParseException {
    LifelineContextMenu menu = menuAt(HEAD_OF_A, start -> null);

    styleEntry(menu).doClick(0);

    assertEquals(0, host.reportedCount());
  }

  /** The entry for the type can be chosen, except for a lifeline which a change set has removed. */
  @Test
  void typeEntryOfRemovedLifelineIsDisabled() throws SequenceDiagramParseException {
    JMenuItem live = (JMenuItem) menuAt(HEAD_OF_A, start -> null).getComponent(1);
    JMenuItem removed = (JMenuItem) menuAt(HEAD_OF_B, start -> null).getComponent(1);

    assertEquals(texts.get("menu.lifeline.type"), live.getText());
    assertTrue(live.isEnabled());
    assertFalse(removed.isEnabled());
  }

  /** The entry of a lifeline which a change set has removed can't be chosen, and says why. */
  @Test
  void removedLifelineCantBeStyled() throws SequenceDiagramParseException {
    LifelineContextMenu menu = menuAt(HEAD_OF_B, start -> yellow());

    assertFalse(styleEntry(menu).isEnabled());
    assertEquals(texts.get("reason.lifeline.removed"), styleEntry(menu).getToolTipText());
  }
}
