package specman.link.classman;

import java.text.Collator;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** Which of the diagrams of a model the user sees in the list to choose from: those of one kind and those with a text in
 * the name, in the order of the model file or alphabetically. */
public final class ClassmanDiagramFilter {
  private ClassmanDiagramFilter() {}

  /** @param kind the keyword of the kind the diagrams have to be of, null for all kinds
   * @param text what the name has to contain, upper and lower case don't matter; blank for any name
   * @param sorted true for the names in alphabetical order, false for the order of the entries
   * @return the entries which pass, the given ones are not changed */
  public static List<ClassmanDiagramEntry> apply(List<ClassmanDiagramEntry> entries, String kind, String text,
                                                 boolean sorted) {
    String wanted = text.strip().toLowerCase(Locale.ROOT);
    List<ClassmanDiagramEntry> passed = new ArrayList<>();
    for (ClassmanDiagramEntry entry : entries) {
      boolean kindFits = kind == null || kind.equals(entry.kind());
      if (kindFits && entry.name().toLowerCase(Locale.ROOT).contains(wanted)) {
        passed.add(entry);
      }
    }
    if (sorted) {
      Collator collator = Collator.getInstance();
      passed.sort(Comparator.comparing(ClassmanDiagramEntry::name, collator));
    }
    return passed;
  }
}
