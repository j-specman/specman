package classman.cli.sanitize;

import classman.diagram.common.render.VectorImage;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Stereotype_LIMO;

import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/** What the profile of a model file has to be besides what the loader checks: the icon of a stereotype is an SVG which can
 * be shown. The loader can't check it, because the parts of the model don't know how graphics are drawn. */
final class ProfileChecks {
  /** The graphics library writes the reason into the log of the program when it can't read an SVG. The check reports it
   * itself, so the log would only add a stack trace to what the user is told. */
  private static final Logger SVG_LOG = Logger.getLogger("com.github.weisj.jsvg");

  private ProfileChecks() {
  }

  /** @return what is wrong with the profile, one problem in each entry, with the address of the stereotype */
  static List<String> problemsOf(ClassmanModel_LIMO model) {
    List<String> problems = new ArrayList<>();
    for (Stereotype_LIMO stereotype : model.stereotypes()) {
      if (stereotype.icon.get() != null && !canBeShown(stereotype.icon.get())) {
        problems.add(addressOf(stereotype) + ": the icon is not an SVG which can be shown");
      }
    }
    return problems;
  }

  private static boolean canBeShown(String svg) {
    Level before = SVG_LOG.getLevel();
    SVG_LOG.setLevel(Level.OFF);
    try {
      VectorImage.of(svg);
      return true;
    }
    catch (IllegalArgumentException notShowable) {
      return false;
    }
    finally {
      SVG_LOG.setLevel(before);
    }
  }

  private static String addressOf(Stereotype_LIMO stereotype) {
    return "stereotype \"" + stereotype.name.get() + "\" (" + stereotype.id() + ")";
  }
}
