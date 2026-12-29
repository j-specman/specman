package classman.app;

import classman.model.live.AbstractElement_LIMO;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.ProfilePackage_LIMO;
import classman.model.live.Stereotype_LIMO;
import classman.model.live.io.LiveModelSaver;
import classman.model.v001.ClassmanModel_V001;
import classman.model.v001.ProfilePackageModel_V001;
import classman.model.v001.StereotypeModel_V001;
import classman.model.v001.io.ClassmanModelParseException;
import classman.model.v001.io.ClassmanModelParser_V001;
import classman.model.v001.io.ClassmanModelSerializer_V001;

import java.util.ArrayList;
import java.util.List;

/** The text which copying from the profile puts on the clipboard: a model file which has the selected stereotypes and
 * packages in its profile, the packages with everything in them, and nothing else. What is selected and not inside of
 * another selected package doesn't say which package it lies in, the place where it is pasted decides. */
final class ProfileSnippet {
  private ProfileSnippet() {
  }

  static String write(ClassmanModel_LIMO model, List<AbstractElement_LIMO> selected) {
    List<ProfilePackage_LIMO> packages = packagesOf(model, selected);
    ClassmanModel_V001 file = new ClassmanModel_V001();
    for (ProfilePackage_LIMO profilePackage : packages) {
      ProfilePackageModel_V001 saved = new ProfilePackageModel_V001(profilePackage.name.get(), profilePackage.id());
      saved.parentId = idIfIn(packages, profilePackage.parent.get());
      file.profilePackages.add(saved);
    }
    for (Stereotype_LIMO stereotype : model.stereotypes()) {
      if (selected.contains(stereotype) || packages.contains(stereotype.profilePackage.get())) {
        StereotypeModel_V001 saved = LiveModelSaver.saveStereotype(stereotype);
        saved.parentId = idIfIn(packages, stereotype.profilePackage.get());
        file.stereotypes.add(saved);
      }
    }
    return new ClassmanModelSerializer_V001().serialize(file);
  }

  /** @return what the text has in its profile, nothing if the text is no model file */
  static ClassmanModel_V001 read(String text) {
    if (text == null) {
      return new ClassmanModel_V001();
    }
    try {
      return new ClassmanModelParser_V001().parse(text);
    }
    catch (ClassmanModelParseException noSnippet) {
      return new ClassmanModel_V001();
    }
  }

  static boolean isEmpty(ClassmanModel_V001 snippet) {
    return snippet.profilePackages.isEmpty() && snippet.stereotypes.isEmpty();
  }

  /** @return the selected packages and the packages below them, every package before the ones inside of it */
  private static List<ProfilePackage_LIMO> packagesOf(ClassmanModel_LIMO model, List<AbstractElement_LIMO> selected) {
    List<ProfilePackage_LIMO> packages = new ArrayList<>();
    for (AbstractElement_LIMO element : selected) {
      if (element instanceof ProfilePackage_LIMO profilePackage && !packages.contains(profilePackage)) {
        packages.add(profilePackage);
        for (ProfilePackage_LIMO below : new ProfileSubtree(model, profilePackage).packagesBelow()) {
          if (!packages.contains(below)) {
            packages.add(below);
          }
        }
      }
    }
    return packages;
  }

  private static String idIfIn(List<ProfilePackage_LIMO> packages, ProfilePackage_LIMO parent) {
    return packages.contains(parent) ? parent.id() : null;
  }
}
