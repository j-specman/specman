package specman.editarea.markups;

import specman.ChangeSet;
import specman.model.v002.Markup_V002;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** The markups of a text of which a passage is completely added by a change set: The passage is marked as changed,
 * except for step number links, which have their own changed style. Markups outside of the passage are kept. */
public class AddedTextMarkups {

  private AddedTextMarkups() {}

  /**
   * @param existing the current markups of the text
   * @param passage the passage which is added, widened to whole step number links
   * @return the markups of the whole text, covering the passage without gaps, none for an empty passage
   */
  public static List<Markup_V002> of(List<Markup_V002> existing, TextPassage passage, ChangeSet target) {
    List<Markup_V002> sorted = sortedByPosition(existing);
    List<Markup_V002> result = new ArrayList<>(partsBefore(sorted, passage));
    result.addAll(addedPassage(sorted, passage, target));
    result.addAll(partsAfter(sorted, passage));
    return result;
  }

  /** Whether all of the passage is marked as changed by the change set, without a character left over which is
   * unmarked or marked by another change set. This does not tell about text marked as deleted, which is marked as
   * changed, too. */
  public static boolean isChangedBy(List<Markup_V002> existing, TextPassage passage, ChangeSet changeSet) {
    int nextUncovered = passage.from;
    for (Markup_V002 markup : sortedByPosition(existing)) {
      if (nextUncovered >= passage.to) {
        break;
      }
      if (markup.to >= nextUncovered) {
        if (markup.from > nextUncovered || !isChangeBy(markup, changeSet)) {
          return false;
        }
        nextUncovered = markup.to + 1;
      }
    }
    return nextUncovered >= passage.to;
  }

  private static boolean isChangeBy(Markup_V002 markup, ChangeSet changeSet) {
    return markup.type.marksChange() && changeSet.name.equals(markup.changeset);
  }

  private static List<Markup_V002> sortedByPosition(List<Markup_V002> markups) {
    return markups.stream().sorted(Comparator.comparingInt(markup -> markup.from)).toList();
  }

  private static List<Markup_V002> partsBefore(List<Markup_V002> markups, TextPassage passage) {
    List<Markup_V002> parts = new ArrayList<>();
    for (Markup_V002 markup : markups) {
      if (markup.from < passage.from) {
        parts.add(markup.to < passage.from ? markup : clipped(markup, markup.from, passage.from - 1));
      }
    }
    return parts;
  }

  private static List<Markup_V002> partsAfter(List<Markup_V002> markups, TextPassage passage) {
    List<Markup_V002> parts = new ArrayList<>();
    for (Markup_V002 markup : markups) {
      if (markup.to >= passage.to) {
        parts.add(markup.from >= passage.to ? markup : clipped(markup, passage.to, markup.to));
      }
    }
    return parts;
  }

  private static List<Markup_V002> addedPassage(List<Markup_V002> markups, TextPassage passage, ChangeSet target) {
    List<Markup_V002> result = new ArrayList<>();
    int nextStart = passage.from;
    for (Markup_V002 link : stepnumberLinksIn(markups, passage)) {
      if (link.from > nextStart) {
        result.add(changed(nextStart, link.from - 1, target));
      }
      result.add(link.assign(target));
      nextStart = link.to + 1;
    }
    if (nextStart < passage.to) {
      result.add(changed(nextStart, passage.to - 1, target));
    }
    return result;
  }

  private static List<Markup_V002> stepnumberLinksIn(List<Markup_V002> markups, TextPassage passage) {
    return markups.stream()
      .filter(markup -> markup.type.isSteplink() && markup.from >= passage.from && markup.to < passage.to)
      .toList();
  }

  private static Markup_V002 clipped(Markup_V002 markup, int from, int to) {
    return new Markup_V002(from, to, markup.type, markup.changeset);
  }

  private static Markup_V002 changed(int from, int to, ChangeSet target) {
    return new Markup_V002(from, to, MarkupType.Changed, target.name);
  }
}
