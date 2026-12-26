package classman.diagram.common.editor;

import classman.model.v001.shared.TaggedValueModel_V001;
import classman.diagram.common.model.v001.change.TaggedValueChanger_V001;
import classman.diagram.common.model.v001.change.TaggedValueFormat_V001;
import classman.diagram.common.model.v001.change.TaggedValueLine_V001;

import java.util.List;
import java.util.Optional;

/**
 * Changes, adds and deletes the tagged values of the elements of a diagram, one row of KEY=value at a time, whatever
 * the form of the diagram. A new tagged value is typed into a blank row which is put after the last one while it is
 * typed: a tagged value without key and value, which is not part of the diagram until the row is committed, and goes
 * away if it is dropped.
 */
public class TaggedValueEditing {
  private final TaggedValueFormat_V001 format = new TaggedValueFormat_V001();
  private final TaggedValueChanger_V001 changer = new TaggedValueChanger_V001();
  private List<TaggedValueModel_V001> pendingOwner;
  private TaggedValueModel_V001 pendingTag;

  /** @return the text which the row of the tagged value is shown as, empty for the blank row of a new tagged value */
  public String textOf(TaggedValueModel_V001 tag) {
    return tag == pendingTag ? "" : format.textOf(tag);
  }

  /** @return false if the text is no tagged value: it needs a key, an equals sign and a value. The empty text is
   * fine, it deletes the tagged value. */
  public boolean accepts(String newText) {
    return newText.isEmpty() || format.parse(newText).isPresent();
  }

  /** Gives the row its new content: the tagged value changes, a new one comes, or it is deleted if the text is empty.
   * @param tags the list of tagged values of the element which has the tagged value
   * @param changeSet the change set which tracks the changes, null if changes are not tracked
   * @return true if the diagram has changed, false if only the blank row has gone away again */
  public boolean setText(List<TaggedValueModel_V001> tags, TaggedValueModel_V001 tag, String newText,
                         String changeSet) {
    if (tag == pendingTag) {
      int index = tags.indexOf(pendingTag);
      discardPending();
      if (newText.isEmpty()) {
        return false;
      }
      tags.add(index, changer.create(parsed(newText), changeSet));
      return true;
    }
    if (newText.isEmpty()) {
      changer.delete(tags, tag, changeSet);
    }
    else {
      changer.apply(tag, parsed(newText), changeSet);
    }
    return true;
  }

  private TaggedValueLine_V001 parsed(String text) {
    Optional<TaggedValueLine_V001> line = format.parse(text);
    return line.orElseThrow(() -> new IllegalArgumentException("Not a tagged value: " + text));
  }

  /** Puts a blank row after the last tagged value of the element, for a new one to be typed into.
   * @param tags the list of tagged values of the element
   * @return the tagged value which stands for the blank row */
  public TaggedValueModel_V001 beginAtEnd(List<TaggedValueModel_V001> tags) {
    discardPending();
    pendingOwner = tags;
    pendingTag = new TaggedValueModel_V001("", "");
    tags.add(pendingTag);
    return pendingTag;
  }

  /** Takes the blank row away again if it is still there.
   * @return true if there was one */
  public boolean discardPending() {
    if (pendingTag == null) {
      return false;
    }
    pendingOwner.remove(pendingTag);
    pendingOwner = null;
    pendingTag = null;
    return true;
  }
}
