package classman.cli.sanitize;

import java.util.List;

/** The text which a model file gets when it is sanitized, and what was changed in it besides the form: one entry for each
 * change, with the address of the element which it is about. */
public final class ModelSanitizeResult {
  private final String text;
  private final List<String> changes;

  ModelSanitizeResult(String text, List<String> changes) {
    this.text = text;
    this.changes = List.copyOf(changes);
  }

  public String text() { return text; }

  public List<String> changes() { return changes; }
}
