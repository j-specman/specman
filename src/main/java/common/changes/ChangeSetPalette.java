package common.changes;

import java.awt.Color;
import java.util.List;

/** The change sets which a document can be tracked with, in the order the user chooses from. The colors are shared by
 * Specman and Classman, so that a change set looks the same in both.
 * <p>
 * The colors have been deliberately chosen with color vision deficiency in mind. They hold up well for most anomalous
 * trichromacy cases; full dichromacy (complete red or green blindness) remains challenging. Please don't change them
 * casually. */
public final class ChangeSetPalette {
  public static final List<ChangeSetColor> COLORS = List.of(
    new ChangeSetColor("yellow", Color.yellow, null),
    new ChangeSetColor("lilac", new Color(200, 170, 240), null),
    new ChangeSetColor("blue", new Color(130, 210, 255), Color.GRAY),
    new ChangeSetColor("orange", new Color(255, 220, 150), null),
    new ChangeSetColor("pink", new Color(255, 170, 170), null));

  /** The change set a document is on as long as it has chosen none. */
  public static final String DEFAULT_NAME = COLORS.get(0).name();

  private ChangeSetPalette() {
  }

  public static List<String> names() {
    return COLORS.stream().map(ChangeSetColor::name).toList();
  }

  /** @return the color of the change set with the name, null if there is none */
  public static ChangeSetColor colorOf(String name) {
    return COLORS.stream().filter(each -> each.name().equals(name)).findFirst().orElse(null);
  }
}
