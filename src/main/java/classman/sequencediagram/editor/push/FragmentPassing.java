package classman.sequencediagram.editor.push;

import classman.sequencediagram.model.v001.DestroyModel_V001;
import classman.sequencediagram.model.v001.EventModel_V001;
import classman.sequencediagram.model.v001.FragmentModel_V001;
import classman.sequencediagram.model.v001.MessageModel_V001;
import classman.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.sequencediagram.render.DestroyArea;
import classman.sequencediagram.render.FragmentArea;
import classman.sequencediagram.render.SequenceDiagramLayout;

import java.awt.geom.Rectangle2D;
import java.util.List;

/**
 * Puts a fragment which is pulled up in front of the messages above it which stand beside its box: they don't reach under
 * it, so they may stand at the height of the box, and the order of the source, which is the order of the time, says the
 * fragment comes first. A message which reaches under the box stops the fragment, as does anything which is no message or
 * destroy. The messages which are passed stay where they are, with the y which they have.
 */
final class FragmentPassing {
  private final SequenceDiagramModel_V001 model;
  private final SequenceDiagramLayout baseline;
  private final FragmentModel_V001 fragment;

  /** @param baseline the layout before the push, which tells where the box and the messages are */
  FragmentPassing(SequenceDiagramModel_V001 model, SequenceDiagramLayout baseline, FragmentModel_V001 fragment) {
    this.model = model;
    this.baseline = baseline;
    this.fragment = fragment;
  }

  /** Puts the fragment before the events right above it, as long as they are messages or destroys beside the box whose
   * arrow stands no higher than the wanted top.
   * @param wantedTop where the top of the box is to stand, negative infinity for as far as it can go
   * @return true if the fragment has been put before at least one event */
  boolean pass(PushRun run, double wantedTop) {
    SourceNesting nesting = new SourceNesting(model);
    List<?> list = nesting.listOf(fragment);
    int index = SourceNesting.indexIn(list, fragment);
    boolean hasPassed = false;
    while (index > 0 && list.get(index - 1) instanceof EventModel_V001 event && isPassable(run, event, wantedTop)) {
      run.edits.swap(list, index - 1, index);
      run.markPassed(event);
      if (event.y == null) {
        run.place(event, run.baseline.of(event));
      }
      index--;
      hasPassed = true;
    }
    return hasPassed;
  }

  private boolean isPassable(PushRun run, EventModel_V001 event, double wantedTop) {
    Rectangle2D frame = frameOf(event);
    return frame != null && run.baseline.of(event) + FragmentArea.PASSING_MARGIN >= wantedTop
      && baseline.areaOf(fragment).isBeside(frame);
  }

  /** @return what the message or destroy takes up, null for any other event */
  private Rectangle2D frameOf(EventModel_V001 event) {
    if (event instanceof MessageModel_V001 message) {
      return baseline.areaOf(message).frame();
    }
    if (event instanceof DestroyModel_V001 destroy) {
      DestroyArea area = baseline.areaOf(destroy);
      return new Rectangle2D.Double(area.x, area.y, 0, 0);
    }
    return null;
  }
}
