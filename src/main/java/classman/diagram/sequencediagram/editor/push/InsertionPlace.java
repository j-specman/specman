package classman.diagram.sequencediagram.editor.push;

import classman.diagram.sequencediagram.model.v001.EventModel_V001;

import java.util.List;

/** A place in the source where an event goes: an index in the elements of the model, or in the events of an operand. */
final class InsertionPlace {
  final List<? super EventModel_V001> list;
  final int index;

  InsertionPlace(List<? super EventModel_V001> list, int index) {
    this.list = list;
    this.index = index;
  }
}
