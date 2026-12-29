package classman.app;

import classman.model.live.Stereotype_LIMO;
import classman.model.live.io.LiveModelSaver;
import classman.model.v001.ClassmanModel_V001;
import classman.model.v001.StereotypeModel_V001;
import classman.model.v001.io.ClassmanModelParseException;
import classman.model.v001.io.ClassmanModelParser_V001;
import classman.model.v001.io.ClassmanModelSerializer_V001;

import java.util.List;

/** The text which copying stereotypes puts on the clipboard: a model file which has the stereotypes in its profile and
 * nothing else. They don't say which package they lie in, the place where they are pasted decides. */
final class StereotypeSnippet {
  private StereotypeSnippet() {
  }

  static String write(List<Stereotype_LIMO> stereotypes) {
    ClassmanModel_V001 file = new ClassmanModel_V001();
    for (Stereotype_LIMO stereotype : stereotypes) {
      StereotypeModel_V001 saved = LiveModelSaver.saveStereotype(stereotype);
      saved.parentId = null;
      file.stereotypes.add(saved);
    }
    return new ClassmanModelSerializer_V001().serialize(file);
  }

  /** @return the stereotypes which the text has in its profile, none if the text is no model file or has no stereotype */
  static List<StereotypeModel_V001> read(String text) {
    if (text == null) {
      return List.of();
    }
    try {
      return List.copyOf(new ClassmanModelParser_V001().parse(text).stereotypes);
    }
    catch (ClassmanModelParseException noSnippet) {
      return List.of();
    }
  }
}
