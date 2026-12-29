package classman.model.v001;

import classman.model.v001.shared.AbstractElementModel_V001;
import java.util.ArrayList;
import java.util.List;

/** The content of a .clm file, see ClassmanModel_V001.g4: settings, the profile with its packages and stereotypes, the model with its
 * packages, classes, relations and association class links, and the diagrams. */
public class ClassmanModel_V001 {
    public final ClassmanSettingsModel_V001 settings = new ClassmanSettingsModel_V001();
    /** The packages of the profile, which a package lies in before the ones in it is not required. */
    public final List<ProfilePackageModel_V001> profilePackages = new ArrayList<>();
    public final List<StereotypeModel_V001> stereotypes = new ArrayList<>();
    /** Packages, classes, relations and links in the order of the file. */
    public final List<AbstractElementModel_V001> elements = new ArrayList<>();
    public final List<DiagramEnvelopeModel_V001> diagrams = new ArrayList<>();
}
