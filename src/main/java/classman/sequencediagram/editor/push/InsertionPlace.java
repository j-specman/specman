package classman.sequencediagram.editor.push;

import classman.sequencediagram.model.v001.MessageModel_V001;

import java.util.List;

/** A place in the source where an event goes: an index in the elements of the model, or in the events of an operand. */
final class InsertionPlace {
  final List<? super MessageModel_V001> list;
  final int index;

  InsertionPlace(List<? super MessageModel_V001> list, int index) {
    this.list = list;
    this.index = index;
  }
}
