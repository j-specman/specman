package specman.cli.sanitize;

import specman.model.v002.AbstractEditAreaModel_V002;
import specman.model.v002.DiagramModel_V002;
import specman.model.v002.TextEditAreaModel_V002;
import specman.model.v002.io.ModelSourcePositions;
import specman.model.v002.io.TextAreaTraversal_V002;
import specman.model.v002.io.TextAreaTraversal_V002.Site;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Checks that no text contains HTML lists. Lists are areas of their own in Specman, written as
 * {@code list(ordered=...) { ... }} in the model file. HTML list tags in a text are no list for Specman and
 * show up without bullets or numbers in the PDF. An AI agent writes them out of habit, and turning them into list areas
 * automatically would mean splitting the text and recalculating its markups, so the agent has to do it.
 */
public class HtmlListValidator extends AbstractModelValidator {

  private static final Pattern LIST_TAG = Pattern.compile("</?\\s*(ul|ol|li)\\b", Pattern.CASE_INSENSITIVE);
  private static final String HEADING = "HTML lists in texts. Specman has no HTML lists: "
    + "write each list item as a list(ordered=false|true) { ... } area instead, see the reference model";

  private final DiagramModel_V002 model;
  private final ModelSourcePositions positions;

  public HtmlListValidator(DiagramModel_V002 model, ModelSourcePositions positions) {
    super(HEADING);
    this.model = model;
    this.positions = positions;
  }

  @Override
  protected void collectErrors(List<String> errors) {
    TextAreaTraversal_V002.forEachContent(model, (content, site) -> {
      for (AbstractEditAreaModel_V002 area : content.areas) {
        if (area instanceof TextEditAreaModel_V002 textArea) {
          checkText(textArea, site, errors);
        }
      }
    });
  }

  private void checkText(TextEditAreaModel_V002 area, Site site, List<String> errors) {
    Set<String> tags = listTagsOf(area.text);
    if (!tags.isEmpty()) {
      errors.add(located(positions.of(site.step()), describe(site) + " contains the HTML list tags " + tags));
    }
  }

  private static Set<String> listTagsOf(String html) {
    Set<String> tags = new LinkedHashSet<>();
    if (html != null) {
      Matcher matcher = LIST_TAG.matcher(html);
      while (matcher.find()) {
        tags.add("<" + matcher.group(1).toLowerCase() + ">");
      }
    }
    return tags;
  }
}
