package classman.sequencediagram.editor.push;

import classman.common.model.v001.AbstractElementModel_V001;
import classman.sequencediagram.model.v001.DestroyModel_V001;
import classman.sequencediagram.model.v001.EventModel_V001;
import classman.sequencediagram.model.v001.FragmentModel_V001;
import classman.sequencediagram.model.v001.MessageModel_V001;
import classman.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.sequencediagram.render.SequenceDiagramLayout;

import java.awt.geom.Rectangle2D;
import java.util.List;

/** Where in the top level of the source an event belongs which is to stand at a y: behind the last event or fragment
 * above that y, so that the order of the source stays the order of the diagram from top to bottom. */
final class InsertionSlot {
  private InsertionSlot() {
  }

  /** @param baseline the layout of the model without the new event
   * @return the index in the elements of the model
   * @throws IllegalArgumentException if the y is inside of a fragment, where the event would have to go into an operand */
  static int of(SequenceDiagramModel_V001 model, SequenceDiagramLayout baseline, EventPlaces places, double y) {
    List<AbstractElementModel_V001> elements = model.elements;
    int firstOfTime = elements.size();
    int lastAbove = -1;
    for (int i = 0; i < elements.size(); i++) {
      AbstractElementModel_V001 element = elements.get(i);
      if (element instanceof MessageModel_V001 || element instanceof DestroyModel_V001) {
        firstOfTime = Math.min(firstOfTime, i);
        lastAbove = places.of((EventModel_V001) element) < y ? i : lastAbove;
      }
      else if (element instanceof FragmentModel_V001 fragment) {
        firstOfTime = Math.min(firstOfTime, i);
        Rectangle2D.Double box = baseline.areaOf(fragment).box;
        if (box.getMaxY() < y) {
          lastAbove = i;
        }
        else if (box.y <= y) {
          throw new IllegalArgumentException("The y " + y + " is inside of a fragment");
        }
      }
    }
    return lastAbove >= 0 ? lastAbove + 1 : firstOfTime;
  }
}
