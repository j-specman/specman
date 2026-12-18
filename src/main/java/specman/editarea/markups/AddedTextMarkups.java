package specman.editarea.markups;

import specman.ChangeSet;
import specman.model.v002.Markup_V002;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** The markups of a text which is completely added by a change set: Everything is marked as changed, except for
 * step number links, which have their own changed style. */
public class AddedTextMarkups {

  private AddedTextMarkups() {}

  /**
   * @param existing the current markups of the text, of which only the step number links are of interest
   * @param textLength the number of visible characters of the text
   * @return the markups covering the whole text without gaps, none for an empty text
   */
  public static List<Markup_V002> of(List<Markup_V002> existing, int textLength, ChangeSet target) {
    List<Markup_V002> result = new ArrayList<>();
    int nextStart = 0;
    for (Markup_V002 link : stepnumberLinksByPosition(existing)) {
      if (link.from > nextStart) {
        result.add(changed(nextStart, link.from - 1, target));
      }
      result.add(link.assign(target));
      nextStart = link.to + 1;
    }
    if (nextStart < textLength) {
      result.add(changed(nextStart, textLength - 1, target));
    }
    return result;
  }

  private static List<Markup_V002> stepnumberLinksByPosition(List<Markup_V002> markups) {
    return markups.stream()
      .filter(markup -> markup.type.isSteplink())
      .sorted(Comparator.comparingInt(markup -> markup.from))
      .toList();
  }

  private static Markup_V002 changed(int from, int to, ChangeSet target) {
    return new Markup_V002(from, to, MarkupType.Changed, target.name);
  }
}
