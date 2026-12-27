package classman.cli.sanitize;

import java.util.List;

/** What is wrong with a model file, so that it can't be sanitized: one problem in each entry, with the address of the element
 * which it is about. */
public class ModelFileProblems extends Exception {
  private final List<String> problems;

  public ModelFileProblems(List<String> problems) {
    super(String.join("\n", problems));
    this.problems = List.copyOf(problems);
  }

  public List<String> problems() {
    return problems;
  }
}
