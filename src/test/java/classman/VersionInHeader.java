package classman;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Sample texts are written once and keep the Classman version of that day in their envelope lines. A text written now has
 * the current version, so tests which compare the two pin the version first and a new Classman version breaks nothing. */
public final class VersionInHeader {
  private static final Pattern VERSION = Pattern.compile("\"classmanVersion\":\"[^\"]*\"");
  private static final String PINNED = Matcher.quoteReplacement("\"classmanVersion\":\"0.1\"");

  private VersionInHeader() {}

  /** @return the text with the Classman version of all envelope lines set to 0.1, the version of the sample texts */
  public static String pinned(String text) {
    return VERSION.matcher(text).replaceAll(PINNED);
  }
}
