package classman.diagram.sequencediagram.editor.session;

import classman.diagram.common.render.FixedTextMeasurer;
import classman.diagram.sequencediagram.model.v001.EventModel_V001;
import classman.diagram.sequencediagram.model.v001.FragmentModel_V001;
import classman.diagram.sequencediagram.model.v001.MessageModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import classman.diagram.sequencediagram.render.OperandArea;
import classman.diagram.sequencediagram.render.SequenceDiagramLayout;
import classman.diagram.sequencediagram.render.SequenceDiagramLayouter;
import classman.diagram.sequencediagram.render.SequenceSettler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The picture of a settled diagram: rows in the order of the source, and what holds a y. */
class SessionGeometryTest {
  private static final String DIAGRAM = "sequencediagram {\n"
      + "lifeline A (11111111)\nlifeline B (22222222)\n"
      + "message 11111111 -> 22222222 \"one\"\n"
      + "fragment alt { operand \"g1\" { message 22222222 -> 11111111 \"two\"\n"
      + "    fragment opt { operand { message 11111111 -> 22222222 \"three\" } } }\n"
      + "  operand \"g2\" { message 22222222 -> 11111111 \"four\" } }\n"
      + "}";

  private SequenceDiagramModel_V001 model;
  private SequenceDiagramLayout layout;
  private SessionGeometry geometry;

  @BeforeEach
  void settledDiagram() throws Exception {
    SequenceDiagramLayouter layouter = new SequenceDiagramLayouter(new FixedTextMeasurer());
    model = new SequenceDiagramParser_V001().parse(DIAGRAM);
    new SequenceSettler(layouter::laidOut).settle(model);
    layout = layouter.laidOut(model);
    geometry = new SessionGeometry(model, layout);
  }

  /** The rows are the messages and the tops of the fragments in the order of the source, with y and frame of the layout. */
  @Test
  void rowsInTheOrderOfTheSource() {
    List<EventModel_V001> events = model.rows();

    assertEquals(6, geometry.rows().size());
    for (int i = 0; i < events.size(); i++) {
      assertSame(events.get(i), geometry.rows().get(i).event);
      assertEquals(layout.rowYOf(events.get(i)), geometry.rows().get(i).y, 0.001);
      assertEquals(layout.rowFrameOf(events.get(i)), geometry.rows().get(i).frame);
    }
  }

  /** The frame of a fragment row is its box, the one of a message holds its text and its arrow. */
  @Test
  void framesOfRows() {
    FragmentModel_V001 alt = (FragmentModel_V001) model.rows().get(1);
    MessageModel_V001 one = (MessageModel_V001) model.rows().get(0);

    assertEquals(layout.areaOf(alt).box, geometry.rowOf(alt).frame);
    assertEquals(layout.areaOf(one).frame(), geometry.rowOf(one).frame);
  }

  /** An event of another diagram has no row. */
  @Test
  void unknownEvent() throws Exception {
    EventModel_V001 foreign = new SequenceDiagramParser_V001().parse(DIAGRAM).rows().get(0);

    assertNull(geometry.rowOf(foreign));
  }

  /** At the top level no operand holds the y. */
  @Test
  void topLevel() {
    assertTrue(geometry.operandsAt(geometry.rowOf(model.rows().get(0)).y).isEmpty());
  }

  /** A y in an inner fragment is held by the operand of it and by the one of the fragment around it, outer one first. */
  @Test
  void nestedOperands() {
    FragmentModel_V001 alt = (FragmentModel_V001) model.rows().get(1);
    FragmentModel_V001 opt = (FragmentModel_V001) model.rows().get(3);

    List<OperandArea> operands = geometry.operandsAt(geometry.rowOf(model.rows().get(4)).y);

    assertEquals(2, operands.size());
    assertSame(alt.operands.get(0), operands.get(0).operand);
    assertSame(opt.operands.get(0), operands.get(1).operand);
  }

  /** At the line between two operands the upper one holds the y. */
  @Test
  void lineBetweenOperands() {
    FragmentModel_V001 alt = (FragmentModel_V001) model.rows().get(1);
    double line = layout.areaOf(alt).operands.get(0).box.getMaxY();

    assertSame(alt.operands.get(0), geometry.operandsAt(line).get(0).operand);
  }

  /** The row of the guard at the top of a fragment takes no event, the content of an operand does. */
  @Test
  void headerRow() {
    FragmentModel_V001 alt = (FragmentModel_V001) model.rows().get(1);

    assertTrue(geometry.isInHeaderRow(layout.areaOf(alt).box.y + 1));
    assertFalse(geometry.isInHeaderRow(geometry.rowOf(model.rows().get(2)).y));
    assertFalse(geometry.isInHeaderRow(geometry.rowOf(model.rows().get(0)).y));
  }
}
