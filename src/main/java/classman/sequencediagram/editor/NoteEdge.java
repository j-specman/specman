package classman.sequencediagram.editor;

import classman.common.editor.ResizeSide;
import classman.sequencediagram.model.v001.SequenceNoteModel_V001;

/** A side of the box of a note which the mouse is at, where dragging changes the width of the note. */
class NoteEdge {
  final SequenceNoteModel_V001 note;
  final ResizeSide side;

  NoteEdge(SequenceNoteModel_V001 note, ResizeSide side) {
    this.note = note;
    this.side = side;
  }
}
