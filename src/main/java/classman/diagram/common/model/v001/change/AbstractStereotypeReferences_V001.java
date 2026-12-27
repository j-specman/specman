package classman.diagram.common.model.v001.change;

import classman.model.v001.shared.StereotypeReference_V001;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

/** The configurations of the host which the stereotypes of a diagram source refer to, for the host which protects
 * them against removal and takes the stereotypes away when a configuration goes. Only the stereotype itself counts,
 * not the old text of a change mark: its reference may be dangling, which a rejected change copes with. The form of
 * diagram says which of its elements have stereotypes. */
public abstract class AbstractStereotypeReferences_V001<M> {
    private final AbstractSourceRewriter_V001<M> rewriter;

    protected AbstractStereotypeReferences_V001(AbstractSourceRewriter_V001<M> rewriter) {
        this.rewriter = rewriter;
    }

    /** @return the elements of the diagram which can have a stereotype, in the order of the source */
    protected abstract List<StereotypeBearer_V001> bearersIn(M model);

    /** @return what the user calls the elements which have stereotypes in this form, like class */
    public abstract String elementWord();

    /** @return the names of the configurations which the stereotypes refer to, none for a source which can't be read */
    public Set<String> configsUsedIn(String source) {
        Set<String> names = new LinkedHashSet<>();
        for (StereotypeBearer_V001 bearer : bearersOf(source)) {
            if (StereotypeReference_V001.isReference(bearer.stereotype.text())) {
                names.add(StereotypeReference_V001.nameOf(bearer.stereotype.text()));
            }
        }
        return names;
    }

    /** @return the names of the elements whose stereotype refers to the configuration, in the order of the source, none
     * for a source which can't be read */
    public List<String> usersOf(String source, String configName) {
        List<String> names = new ArrayList<>();
        for (StereotypeBearer_V001 bearer : bearersOf(source)) {
            if (refersTo(bearer, configName)) {
                names.add(bearer.name);
            }
        }
        return names;
    }

    /** @return the elements whose stereotype names the entry of a profile with the ID, as the user would say it, like
     * lifeline 'A', in the order of the source, none for a source which can't be read. A source of a model file names the
     * stereotypes of the profile by ID, not the configurations of a host by name. */
    public List<String> describedUsersOfId(String source, String stereotypeId) {
        List<String> descriptions = new ArrayList<>();
        for (StereotypeBearer_V001 bearer : bearersOf(source)) {
            if (stereotypeId.equals(bearer.stereotype.id())) {
                descriptions.add(describe(bearer));
            }
        }
        return descriptions;
    }

    /** Takes the stereotype away from every element which names one of the entries of a profile, with its marks.
     * @return the source without them, the given source itself if no element names one of them */
    public String withoutIds(String source, Collection<String> stereotypeIds) {
        return rewriter.rewritten(source, model -> {
            for (StereotypeBearer_V001 bearer : bearersIn(model)) {
                if (bearer.stereotype.id() != null && stereotypeIds.contains(bearer.stereotype.id())) {
                    bearer.stereotype.clear();
                }
            }
        });
    }

    /** @return the elements whose stereotype refers to the configuration as the user would say it, like lifeline 'A', in
     * the order of the source, none for a source which can't be read */
    public List<String> describedUsersOf(String source, String configName) {
        List<String> descriptions = new ArrayList<>();
        for (StereotypeBearer_V001 bearer : bearersOf(source)) {
            if (refersTo(bearer, configName)) {
                descriptions.add(describe(bearer));
            }
        }
        return descriptions;
    }

    private String describe(StereotypeBearer_V001 bearer) {
        return (bearer.word != null ? bearer.word : elementWord()) + " '" + bearer.name + "'";
    }

    /** Takes the stereotype away from every element which refers to one of the configurations, with its marks: a
     * configuration which goes is not a change of the content, so it leaves no change mark.
     * @return the source without them, the given source itself if no element refers to one of them */
    public String withoutConfigs(String source, Collection<String> configNames) {
        return rewriter.rewritten(source, model -> {
            for (StereotypeBearer_V001 bearer : bearersIn(model)) {
                if (configNames.stream().anyMatch(configName -> refersTo(bearer, configName))) {
                    bearer.stereotype.clear();
                }
            }
        });
    }

    /** Lets the change work on the stereotype of every element which can have one. The source is only written anew,
     * in canonical form, if the change changes something.
     * @return the changed source, the given source itself if nothing changed or it can't be read */
    public String withStereotypes(String source, Consumer<StereotypeSlot_V001> change) {
        return rewriter.rewritten(source, model -> {
            for (StereotypeBearer_V001 bearer : bearersIn(model)) {
                change.accept(bearer.stereotype);
            }
        });
    }

    private List<StereotypeBearer_V001> bearersOf(String source) {
        M model = rewriter.read(source);
        return model == null ? List.of() : bearersIn(model);
    }

    private static boolean refersTo(StereotypeBearer_V001 bearer, String configName) {
        String stereotype = bearer.stereotype.text();
        return StereotypeReference_V001.isReference(stereotype)
            && StereotypeReference_V001.nameOf(stereotype).equals(configName);
    }
}
