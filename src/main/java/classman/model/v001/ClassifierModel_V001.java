package classman.model.v001;

import classman.classdiagram.model.v001.AttributeModel_V001;
import classman.classdiagram.model.v001.ClassKind_V001;
import classman.classdiagram.model.v001.MethodModel_V001;
import classman.common.model.v001.ChangeModel_V001;
import classman.common.model.v001.ElementStyleModel_V001;
import classman.common.model.v001.TaggedValueModel_V001;
import classman.common.model.v001.TextChangeModel_V001;

import java.util.ArrayList;
import java.util.List;

/** A class, interface or enum of the model: what the diagrams show, without any layout. Its look counts in every diagram
 * unless a placement overrides it. */
public class ClassifierModel_V001 extends AbstractNodeModel_V001 {
    public final ClassKind_V001 kind;
    public String name;
    /** Null if no change set changed the name. */
    public TextChangeModel_V001 nameChange;
    /** Never null, the standard look is a style without any part. */
    public ElementStyleModel_V001 style = new ElementStyleModel_V001();
    /** The text between the angle brackets without them, only informative: the stereotype is the one of the profile with
     * {@link #stereotypeId}. Null if there is no stereotype. */
    public String stereotype;
    /** Null if no change set changed the stereotype text. */
    public TextChangeModel_V001 stereotypeChange;
    /** The ID of the stereotype in the profile, null if the stereotype has none or there is no stereotype. */
    public String stereotypeId;
    /** Null if no change set added or removed the stereotype. */
    public ChangeModel_V001 stereotypeElementChange;
    public final List<TaggedValueModel_V001> taggedValues = new ArrayList<>();
    public final List<AttributeModel_V001> attributes = new ArrayList<>();
    public final List<MethodModel_V001> methods = new ArrayList<>();

    public ClassifierModel_V001(String name, ClassKind_V001 kind) {
        this.name = name;
        this.kind = kind;
    }
}
