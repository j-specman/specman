package classman.diagram.sequencediagram.editor;

import classman.diagram.common.editor.EditorTexts;
import classman.diagram.common.editor.HostClass;
import classman.diagram.sequencediagram.model.v001.LifelineModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import classman.diagram.sequencediagram.render.LifelineArea;
import org.junit.jupiter.api.Test;

import javax.swing.JMenuItem;
import java.awt.Component;
import java.awt.geom.Point2D;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A lifeline can have a class of the host as its type, which it refers to by ID: by dropping the class on the
 * diagram, and by choosing it for a lifeline. */
class SequenceHostClassLifelineTest {
  static {
    System.setProperty("java.awt.headless", "true");
  }

  private static final String SOURCE = "sequencediagram {\n  lifeline A (11111111) at(100) : Customer\n"
    + "  lifeline B (22222222) at(300)\n}";
  private static final HostClass CUSTOMER = new HostClass("0a0b0c0d", "Customer");
  private static final HostClass ACCOUNT = new HostClass("1a1b1c1d", "Account");
  private static final Point2D HEAD_OF_A = new Point2D.Double(100, 5);

  private final RecordingSequenceEditorHost host = new RecordingSequenceEditorHost(SOURCE);
  private SequenceDiagramEditing editing;

  private SequenceDiagramEditing opened() throws SequenceDiagramParseException {
    editing = new SequenceDiagramEditing(SOURCE, host);
    return editing;
  }

  private List<LifelineModel_V001> reportedLifelines() throws SequenceDiagramParseException {
    SequenceDiagramModel_V001 model = new SequenceDiagramParser_V001().parse(editing.source());
    return model.lifelines();
  }

  /** A dropped class is a lifeline without a name, which is no operation until the name is typed. */
  @Test
  void droppedClassWaitsForName() throws SequenceDiagramParseException {
    opened().newLifelineOfClass(500, CUSTOMER);

    assertTrue(editing.hasPendingLifeline());
    assertEquals(0, host.reportedCount());

    editing.completeLifeline("alice");

    LifelineModel_V001 added = reportedLifelines().get(2);
    assertEquals("alice", added.name);
    assertEquals("Customer", added.type);
    assertEquals("0a0b0c0d", added.typeId);
    assertEquals(1, host.reportedCount());
  }

  /** Without a name the lifeline of the dropped class goes away again, and nothing is reported. */
  @Test
  void droppedClassWithoutNameVanishes() throws SequenceDiagramParseException {
    opened().newLifelineOfClass(500, CUSTOMER);

    editing.completeLifeline("");

    assertFalse(editing.hasPendingLifeline());
    assertEquals(2, reportedLifelines().size());
    assertEquals(0, host.reportedCount());
  }

  /** The lifeline of the next class starts right of the one before. */
  @Test
  void nextClassStandsRightOfPrevious() throws SequenceDiagramParseException {
    opened();
    LifelineModel_V001 first = editing.newLifelineOfClass(500, CUSTOMER);
    editing.completeLifeline("alice");

    editing.newLifelineOfClass((int) Math.ceil(editing.headRightEdgeOf(first)) + 1, ACCOUNT);
    editing.completeLifeline("main");

    List<LifelineArea> areas = host.renderer().laidOut(new SequenceDiagramParser_V001().parse(editing.source()))
      .lifelineAreas;
    assertTrue(areas.get(3).head.x - areas.get(2).head.getMaxX() >= LifelineArea.MIN_HEAD_DISTANCE - 0.5);
  }

  /** Choosing a class for a lifeline whose free text is the name of the class makes it a reference. */
  @Test
  void chosenClassReplacesFreeText() throws SequenceDiagramParseException {
    opened();
    editing.selectAt(HEAD_OF_A);

    editing.setTypeFromHostClass(editing.selectedLifeline(), CUSTOMER);

    assertEquals("0a0b0c0d", reportedLifelines().get(0).typeId);
    assertEquals(1, host.reportedCount());
  }

  /** Choosing the class which a lifeline has already is no operation. */
  @Test
  void sameClassIsNoOperation() throws SequenceDiagramParseException {
    opened();
    editing.selectAt(HEAD_OF_A);
    editing.setTypeFromHostClass(editing.selectedLifeline(), CUSTOMER);

    editing.setTypeFromHostClass(editing.selectedLifeline(), CUSTOMER);

    assertEquals(1, host.reportedCount());
  }

  /** Typing another text takes the reference away, the text is free again. */
  @Test
  void typedTextIsFree() throws SequenceDiagramParseException {
    opened();
    editing.selectAt(HEAD_OF_A);
    editing.setTypeFromHostClass(editing.selectedLifeline(), CUSTOMER);

    editing.setTypeText(editing.selectedLifeline(), "Client");

    assertNull(reportedLifelines().get(0).typeId);
  }

  /** The menu of a lifeline offers the type from the model only if the host has classes. */
  @Test
  void menuOffersClassesOnlyIfHostHasThem() throws SequenceDiagramParseException {
    EditorTexts texts = new EditorTexts(host.locale());
    opened();
    editing.selectAt(HEAD_OF_A);

    assertFalse(hasEntry(menu(texts), texts.get("menu.lifeline.type.model")));

    host.classes = List.of(CUSTOMER);
    assertTrue(hasEntry(menu(texts), texts.get("menu.lifeline.type.model")));
  }

  private LifelineContextMenu menu(EditorTexts texts) {
    return new LifelineContextMenu(editing, editing.selectedLifeline(), null, texts, start -> null, lifeline -> { },
      () -> { });
  }

  private static boolean hasEntry(LifelineContextMenu menu, String label) {
    for (Component component : menu.getComponents()) {
      if (component instanceof JMenuItem item && label.equals(item.getText())) {
        return true;
      }
    }
    return false;
  }
}
