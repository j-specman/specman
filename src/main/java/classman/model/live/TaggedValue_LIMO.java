package classman.model.live;

import classman.model.v001.shared.ChangeModel_V001;
import classman.model.v001.shared.TextChangeModel_V001;

import java.util.Objects;

/** A tagged value of a class, like TABLENAME=kunde. It is a value: the tags of a class are changed by giving it a new list. */
public final class TaggedValue_LIMO {
  private final String key;
  private final String value;
  private final ChangeModel_V001 change;
  private final TextChangeModel_V001 keyChange;
  private final TextChangeModel_V001 valueChange;

  public TaggedValue_LIMO(String key, String value) {
    this(key, value, null, null, null);
  }

  /** @param value null or empty for a tag which only has a key
   * @param change null if no change set added or removed the tag
   * @param keyChange null if no change set changed the key
   * @param valueChange null if no change set changed the value */
  public TaggedValue_LIMO(String key, String value, ChangeModel_V001 change, TextChangeModel_V001 keyChange,
                          TextChangeModel_V001 valueChange) {
    this.key = key;
    this.value = value;
    this.change = change;
    this.keyChange = keyChange;
    this.valueChange = valueChange;
  }

  public String key() {
    return key;
  }

  public String value() {
    return value;
  }

  public ChangeModel_V001 change() {
    return change;
  }

  public TextChangeModel_V001 keyChange() {
    return keyChange;
  }

  public TextChangeModel_V001 valueChange() {
    return valueChange;
  }

  @Override
  public boolean equals(Object other) {
    if (!(other instanceof TaggedValue_LIMO tag)) {
      return false;
    }
    return key.equals(tag.key) && Objects.equals(value, tag.value) && Info_LIMO.sameChange(change, tag.change)
      && Info_LIMO.sameTextChange(keyChange, tag.keyChange) && Info_LIMO.sameTextChange(valueChange, tag.valueChange);
  }

  @Override
  public int hashCode() {
    return Objects.hash(key, value, change == null ? null : change.changeSet);
  }
}
