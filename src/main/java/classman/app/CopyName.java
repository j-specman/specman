package classman.app;

import java.util.Collection;

/** The name which a copy of a stereotype or package gets: the name itself if it is free, else the name without the number
 * which a copy has, and the first number from 1 on which is free. {@code Save} gives {@code Save_1}, and a copy of that
 * {@code Save_2}. The name rule of stereotypes allows no brackets, so the number hangs on with an underscore. */
final class CopyName {
  private CopyName() {
  }

  /** @param taken the names which are not free */
  static String of(String name, Collection<String> taken) {
    if (!taken.contains(name)) {
      return name;
    }
    String base = name.replaceFirst("_\\d+$", "");
    int number = 1;
    while (taken.contains(base + "_" + number)) {
      number++;
    }
    return base + "_" + number;
  }
}
