package classman.model.v001;

/** A package of the profile, which groups stereotypes and other packages. It is no part of the model tree. */
public class ProfilePackageModel_V001 {
    public String name;
    public String id;
    /** The ID of the package which this one lies in, null for the top level. */
    public String parentId;

    public ProfilePackageModel_V001(String name, String id) {
        this.name = name;
        this.id = id;
    }
}
