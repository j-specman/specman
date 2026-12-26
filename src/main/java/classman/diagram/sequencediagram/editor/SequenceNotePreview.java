package classman.diagram.sequencediagram.editor;

import classman.diagram.common.editor.FramedScene;
import classman.diagram.common.editor.StylePreview;
import classman.model.v001.shared.ElementStyleModel_V001;
import classman.model.v001.shared.TextChangeModel_V001;
import classman.diagram.common.render.NoteLayouter;
import classman.diagram.common.render.Scene;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceNoteModel_V001;
import classman.diagram.sequencediagram.render.SequenceDiagramLayout;
import classman.diagram.sequencediagram.render.SequenceDiagramRenderer;

import java.awt.geom.Rectangle2D;

/** The diagram which the style dialog of a note shows: one note. With a change set, the end of its text is changed. */
final class SequenceNotePreview {

  private SequenceNotePreview() {
  }

  /** @return the picture of the note in the style. With a change set it has the frame of an added note, and a part of
   * its text is marked, as in the preview of a note of the class diagram. */
  static Scene scene(SequenceDiagramRenderer renderer, ElementStyleModel_V001 style, String changeSet) {
    SequenceDiagramLayout laidOut = renderer.laidOut(of(style, changeSet));
    if (changeSet == null) {
      return laidOut.scene;
    }
    Rectangle2D area = laidOut.noteAreas.get(0).frame;
    return FramedScene.of(laidOut.scene,
      NoteLayouter.frameOf(area.getWidth(), area.getHeight(), renderer.changePalette().strong(changeSet)),
      new Rectangle2D.Double(area.getX(), area.getY(), area.getWidth(), area.getHeight()));
  }

  /** @param changeSet the change set which marks the text, null for no mark
   * @return a diagram with a note which has a copy of the style */
  private static SequenceDiagramModel_V001 of(ElementStyleModel_V001 style, String changeSet) {
    SequenceNoteModel_V001 note = new SequenceNoteModel_V001(StylePreview.NOTE_TEXT);
    note.style = style.copy();
    if (changeSet != null) {
      note.textChange = new TextChangeModel_V001(changeSet, StylePreview.NOTE_TEXT_BEFORE);
    }
    SequenceDiagramModel_V001 diagram = new SequenceDiagramModel_V001(null);
    diagram.elements.add(note);
    return diagram;
  }
}
