package specman.cli.sanitize;

import specman.model.v002.AbstractEditAreaModel_V002;
import specman.model.v002.ClassmanImageEditAreaModel_V002;
import specman.model.v002.DiagramModel_V002;
import specman.model.v002.io.TextAreaTraversal_V002;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/** Sanitizes the embedded Classman diagrams of a model: each kind repairs its sources as far as it can, e.g. a sequence
 * diagram completes the activations which an agent which writes the
 * source leaves out. A diagram which needs nothing stays as it is. The
 * diagrams of linked files are not touched: their content belongs to the other document. */
public final class DiagramSourceSanitizer {
  private DiagramSourceSanitizer() {
  }

  /** @return how many diagrams were changed */
  public static int sanitize(DiagramModel_V002 model) {
    AtomicInteger changed = new AtomicInteger();
    TextAreaTraversal_V002.forEachContent(model, (content, site) -> {
      List<AbstractEditAreaModel_V002> areas = content.areas;
      for (int i = 0; i < areas.size(); i++) {
        if (areas.get(i) instanceof ClassmanImageEditAreaModel_V002 diagram) {
          String source = HeadlessClassmanServices.kinds().sanitized(diagram.source);
          if (!source.equals(diagram.source)) {
            areas.set(i, withSource(diagram, source));
            changed.incrementAndGet();
          }
        }
      }
    });
    return changed.get();
  }

  private static ClassmanImageEditAreaModel_V002 withSource(ClassmanImageEditAreaModel_V002 diagram, String source) {
    ClassmanImageEditAreaModel_V002 replacement =
      new ClassmanImageEditAreaModel_V002(source, diagram.individualScalePercent, null);
    replacement.changeInfo = diagram.changeInfo;
    return replacement;
  }
}
