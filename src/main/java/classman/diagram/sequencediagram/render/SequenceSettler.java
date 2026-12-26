package classman.diagram.sequencediagram.render;

import classman.diagram.sequencediagram.model.v001.EventModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;

import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Function;

/**
 * Turns a diagram into a settled one: every row (message, destroy, top of a fragment) has a {@code y} and stands where it
 * says, in the order of the source. The structure wins: a row which would have to stand lower than its {@code y} because of
 * the order or the text above it is put there, and the rows below it which have a {@code y} move down by the same distance,
 * so that their distances stay. A row without a {@code y} takes the place which the layout gives it: it goes into the gap
 * which is there if it fits, and moves nothing then. The same input gives the same result each time. The layout is the judge
 * of where the least place of a row is, so the settler has no distances of its own.
 */
public final class SequenceSettler {
  private static final double ROUNDING = 0.01;
  private final Function<SequenceDiagramModel_V001, SequenceDiagramLayout> layouter;

  /** @param layouter lays out a model, throws an IllegalArgumentException if it can't */
  public SequenceSettler(Function<SequenceDiagramModel_V001, SequenceDiagramLayout> layouter) {
    this.layouter = layouter;
  }

  /** Settles the model: it has a {@code y} for every row afterwards, and the layout moves none of the rows.
   * @throws IllegalArgumentException if the diagram can't be laid out
   * @throws IllegalStateException if the rows don't settle */
  public void settle(SequenceDiagramModel_V001 model) {
    settle(model, (row, y) -> row.y = y);
  }

  /** Settles the model like {@link #settle(SequenceDiagramModel_V001)}, but every y is written by the writer, so that
   * a caller can record the writes and take them back. */
  public void settle(SequenceDiagramModel_V001 model, BiConsumer<EventModel_V001, Integer> writeY) {
    List<EventModel_V001> rows = model.rows();
    for (int pass = 0; pass <= 2 * rows.size() + 2; pass++) {
      SequenceDiagramLayout layout = layouter.apply(model);
      int displaced = firstDisplaced(rows, layout);
      if (displaced < 0) {
        writePlaces(rows, layout, writeY);
        return;
      }
      pushRows(rows, displaced, (int) Math.ceil(layout.rowYOf(rows.get(displaced))) - rows.get(displaced).y, writeY);
    }
    throw new IllegalStateException("The rows of the diagram don't settle");
  }

  /** @return true if the diagram is settled: every row has a {@code y} and the layout puts none of them lower */
  public boolean isSettled(SequenceDiagramModel_V001 model) {
    List<EventModel_V001> rows = model.rows();
    if (rows.stream().anyMatch(row -> row.y == null)) {
      return false;
    }
    return firstDisplaced(rows, layouter.apply(model)) < 0;
  }

  /** @return the index of the first row which has a {@code y} and stands lower than that, -1 if there is none */
  private static int firstDisplaced(List<EventModel_V001> rows, SequenceDiagramLayout layout) {
    for (int i = 0; i < rows.size(); i++) {
      EventModel_V001 row = rows.get(i);
      if (row.y != null && layout.rowYOf(row) > row.y + ROUNDING) {
        return i;
      }
    }
    return -1;
  }

  /** Moves each row from the index on which has a {@code y} down by the distance. */
  private static void pushRows(List<EventModel_V001> rows, int index, int distance,
                               BiConsumer<EventModel_V001, Integer> writeY) {
    for (int i = index; i < rows.size(); i++) {
      EventModel_V001 row = rows.get(i);
      if (row.y != null) {
        writeY.accept(row, row.y + distance);
      }
    }
  }

  private static void writePlaces(List<EventModel_V001> rows, SequenceDiagramLayout layout,
                                  BiConsumer<EventModel_V001, Integer> writeY) {
    for (EventModel_V001 row : rows) {
      Integer place = (int) Math.ceil(layout.rowYOf(row) - ROUNDING);
      if (!place.equals(row.y)) {
        writeY.accept(row, place);
      }
    }
  }
}
