package specman.editarea.markups;

import specman.editarea.document.WrappedDocumentUtil.DeletionRange;
import specman.model.v002.Markup_V002;

import java.util.ArrayList;
import java.util.List;

/** A passage of a text, given by offsets of the visible characters like the markups have them. The end offset is
 * the one of the first character after the passage. */
public class TextPassage {
  public final int from;
  public final int to;

  public TextPassage(int from, int to) {
    this.from = from;
    this.to = to;
  }

  /** The passage extended by the step number links it only partly covers: A link is a unit, which can't be
   * handled in parts. */
  public TextPassage widenedToWholeLinks(List<Markup_V002> markups) {
    int widenedFrom = from;
    int widenedTo = to;
    for (Markup_V002 markup : markups) {
      if (markup.type.isSteplink() && markup.from < to && markup.to >= from) {
        widenedFrom = Math.min(widenedFrom, markup.from);
        widenedTo = Math.max(widenedTo, markup.to + 1);
      }
    }
    return new TextPassage(widenedFrom, widenedTo);
  }

  /** The passage after text of the given length has been removed from within. */
  public TextPassage shortenedBy(int length) {
    return new TextPassage(from, to - length);
  }

  /** The parts of the ranges which lie within the passage, ranges outside of it are dropped. */
  public List<DeletionRange> clip(List<DeletionRange> ranges) {
    List<DeletionRange> clipped = new ArrayList<>();
    for (DeletionRange range : ranges) {
      int clippedStart = Math.max(range.start(), from);
      int clippedEnd = Math.min(range.end(), to);
      if (clippedEnd > clippedStart) {
        clipped.add(new DeletionRange(clippedStart, clippedEnd));
      }
    }
    return clipped;
  }
}
