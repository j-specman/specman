package classman.model.v001;

import classman.model.v001.shared.ElementStyleModel_V001;
import classman.model.v001.shared.Metaclass_V001;
import java.util.ArrayList;
import java.util.List;

/** A stereotype of the profile, the counterpart of a meta tag configuration of Specman. Classes refer to it by its ID. */
public class StereotypeModel_V001 {
    public String name;
    public String id;
    /** The ID of the profile package which the stereotype lies in, null for the top level. */
    public String parentId;
    /** Null if the stereotype has no label, so that it shows only its icon. One of label and icon is there. */
    public String label;
    /** The markup of the SVG which stands for the stereotype, null if it has no icon. */
    public String iconSvg;
    /** The metaclass the stereotype applies to, never null. */
    public Metaclass_V001 appliesTo = Metaclass_V001.ELEMENT;
    /** Never null, the standard look is a style without any part. */
    public ElementStyleModel_V001 style = new ElementStyleModel_V001();
    /** The keys of the tagged values which a class with this stereotype can have. */
    public final List<String> tagKeys = new ArrayList<>();

    public StereotypeModel_V001(String name, String id) {
        this.name = name;
        this.id = id;
    }
}
