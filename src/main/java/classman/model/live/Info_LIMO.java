package classman.model.live;

import classman.model.v001.shared.ChangeModel_V001;
import classman.model.v001.shared.TextChangeModel_V001;

import java.util.Objects;

/**
 * One item in the brackets of an attribute or method, or one parameter of a method, as the user wrote it. It is a value:
 * the items of a member are changed by giving the member a new list of them.
 */
public final class Info_LIMO {
  private final String text;
  private final ChangeModel_V001 change;
  private final TextChangeModel_V001 textChange;

  public Info_LIMO(String text) {
    this(text, null, null);
  }

  /** @param change null if no change set added or removed the item
   * @param textChange null if no change set changed the text */
  public Info_LIMO(String text, ChangeModel_V001 change, TextChangeModel_V001 textChange) {
    this.text = text;
    this.change = change;
    this.textChange = textChange;
  }

  public String text() {
    return text;
  }

  public ChangeModel_V001 change() {
    return change;
  }

  public TextChangeModel_V001 textChange() {
    return textChange;
  }

  @Override
  public boolean equals(Object other) {
    if (!(other instanceof Info_LIMO info)) {
      return false;
    }
    return text.equals(info.text) && sameChange(change, info.change) && sameTextChange(textChange, info.textChange);
  }

  @Override
  public int hashCode() {
    return Objects.hash(text, change == null ? null : change.changeSet, textChange == null ? null : textChange.changeSet);
  }

  public static boolean sameChange(ChangeModel_V001 a, ChangeModel_V001 b) {
    return a == null ? b == null : b != null && a.type == b.type && a.changeSet.equals(b.changeSet);
  }

  static boolean sameTextChange(TextChangeModel_V001 a, TextChangeModel_V001 b) {
    return a == null ? b == null : b != null && a.changeSet.equals(b.changeSet) && Objects.equals(a.backup, b.backup);
  }
}
