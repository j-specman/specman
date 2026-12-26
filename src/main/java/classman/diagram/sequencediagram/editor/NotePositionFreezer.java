package classman.diagram.sequencediagram.editor;

import classman.diagram.common.model.v001.PositionModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceNoteModel_V001;
import classman.diagram.sequencediagram.render.NoteArea;
import classman.diagram.sequencediagram.render.SequenceDiagramLayout;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Fixes the places of the notes of a diagram while one of them is changed by dragging. A note without a position stands
 * in the column of the layout, depending on the notes before it which have none either: so on the first change all of
 * them get the position they have, and only the changed note moves after that. Everything can be put back.
 */
class NotePositionFreezer {
  private final SequenceDiagramLayout startLayout;
  private final List<SequenceNoteModel_V001> notes;
  private Map<SequenceNoteModel_V001, PositionModel_V001> positionsBefore;

  /** @param startLayout the diagram as it is before the first change
   * @param notes the notes of the diagram */
  NotePositionFreezer(SequenceDiagramLayout startLayout, List<SequenceNoteModel_V001> notes) {
    this.startLayout = startLayout;
    this.notes = notes;
  }

  boolean isFrozen() { return positionsBefore != null; }

  /** Remembers all positions and gives each note without one the position it has in the start layout. Does nothing if
   * that was done already. */
  void freeze() {
    if (positionsBefore != null) {
      return;
    }
    positionsBefore = new LinkedHashMap<>();
    for (SequenceNoteModel_V001 note : notes) {
      positionsBefore.put(note, note.position);
      NoteArea area = startLayout.areaOf(note);
      if (note.position == null && area != null) {
        note.position = new PositionModel_V001((int) Math.round(area.frame.x), (int) Math.round(area.frame.y));
      }
    }
  }

  /** Puts all positions back as they were before {@link #freeze}. */
  void restore() {
    if (positionsBefore != null) {
      positionsBefore.forEach((note, position) -> note.position = position);
      positionsBefore = null;
    }
  }
}
