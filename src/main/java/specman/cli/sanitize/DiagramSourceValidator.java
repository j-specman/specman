package specman.cli.sanitize;

import specman.model.v002.ClassmanImageEditAreaModel_V002;
import specman.model.v002.DiagramModel_V002;
import specman.model.v002.io.TextAreaTraversal_V002;
import specman.model.v002.io.TextAreaTraversal_V002.Site;

import java.util.List;

/** Checks the sources of the embedded Classman diagrams of a model, so that an agent which edits the document hears
 * about a broken diagram. The diagrams of linked files are not checked: their content belongs to the other document,
 * which the agent doesn't edit. */
public class DiagramSourceValidator extends AbstractModelValidator {

  private final DiagramModel_V002 model;

  public DiagramSourceValidator(DiagramModel_V002 model) {
    super("Broken Classman diagrams");
    this.model = model;
  }

  @Override
  protected void collectErrors(List<String> errors) {
    TextAreaTraversal_V002.forEachContent(model, (content, site) -> {
      for (ClassmanImageEditAreaModel_V002 diagram : content.areas.stream()
          .filter(ClassmanImageEditAreaModel_V002.class::isInstance)
          .map(ClassmanImageEditAreaModel_V002.class::cast).toList()) {
        String problem = HeadlessClassmanServices.kinds().problemOf(diagram.source);
        if (problem != null) {
          errors.add(describe(site) + ": " + problem);
        }
      }
    });
  }
}
