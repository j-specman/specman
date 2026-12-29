package classman.app;

import java.util.Collection;

/** The name which a copy of a stereotype gets: the name without the number which a copy has, then the first number from 1
 * on which no stereotype has yet. {@code Save} gives {@code Save_1}, and a copy of that {@code Save_2}. The name rule of
 * stereotypes allows no brackets, so the number hangs on with an underscore. */
final class StereotypeCopyName {
  private StereotypeCopyName() {
  }

  /** @param taken the names which the stereotypes of the profile have */
  static String of(String name, Collection<String> taken) {
    String base = name.replaceFirst("_\\d+$", "");
    int number = 1;
    while (taken.contains(base + "_" + number)) {
      number++;
    }
    return base + "_" + number;
  }
}
