package classman.diagram.common.model.v001.change;

import classman.model.v001.shared.ChangeType_V001;
import classman.model.v001.shared.Metaclass_V001;
import classman.model.v001.shared.StereotypeReference_V001;
import classman.model.v001.shared.TaggedValueModel_V001;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Predicate;

/** The configurations of the host which the stereotypes of a diagram source refer to, for the host which protects
 * them against removal and takes the stereotypes away when a configuration goes. Only the stereotype itself counts,
 * not the old text of a change mark: its reference may be dangling, which a rejected change copes with. The form of
 * diagram says which of its elements have stereotypes. */
public abstract class AbstractStereotypeReferences_V001<M> {
    private final AbstractSourceRewriter_V001<M> rewriter;
    private final TaggedValueChanger_V001 taggedValueChanger = new TaggedValueChanger_V001();

    protected AbstractStereotypeReferences_V001(AbstractSourceRewriter_V001<M> rewriter) {
        this.rewriter = rewriter;
    }

    /** @return the elements of the diagram which can have a stereotype, in the order of the source */
    protected abstract List<StereotypeBearer_V001> bearersIn(M model);

    /** @return what the user calls the elements which have stereotypes in this form, like class */
    public abstract String elementWord();

    /** @return whether an element whose ID names no stereotype of the profile loses the ID on its way to the editor, which
     * is so where the element stays when its stereotype is deleted and only a name can bring the stereotype back; the
     * default is that the ID stays, which the sanitizer reports as a dangling reference */
    public boolean dropsIdOfUnknownStereotype() {
        return false;
    }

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
        return describedUsersOfId(source, stereotypeId, metaclass -> true);
    }

    /** Like {@link #describedUsersOfId(String, String)}, and also the elements which show the stereotype by its name only,
     * because they have no ID: an element which stays when its stereotype is deleted gets the ID of a stereotype created
     * again under its name only when the diagram is saved the next time. */
    public List<String> describedUsersOfIdOrName(String source, String stereotypeId, String stereotypeName) {
        List<String> descriptions = new ArrayList<>();
        for (StereotypeBearer_V001 bearer : bearersOf(source)) {
            boolean isNameOnly = bearer.stereotype.id() == null && refersTo(bearer, stereotypeName);
            if (isNameOnly || isUserOfId(bearer, stereotypeId, metaclass -> true)) {
                descriptions.add(describe(bearer));
            }
        }
        return descriptions;
    }

    /** Like {@link #describedUsersOfId(String, String)}, but only the elements whose metaclass the predicate selects. */
    public List<String> describedUsersOfId(String source, String stereotypeId, Predicate<Metaclass_V001> isSelected) {
        List<String> descriptions = new ArrayList<>();
        for (StereotypeBearer_V001 bearer : bearersOf(source)) {
            if (isUserOfId(bearer, stereotypeId, isSelected)) {
                descriptions.add(describe(bearer));
            }
        }
        return descriptions;
    }

    /** Takes the stereotype of the profile with the ID away from every element which has it, with its marks, and with it the
     * tagged values of the element whose key is one of the keys which the stereotype defines. A tagged value which a change
     * set has removed already is left alone.
     * @return the source without them, the given source itself if no element has the stereotype */
    public String withoutId(String source, String stereotypeId, Collection<String> tagKeys) {
        return withoutId(source, stereotypeId, tagKeys, metaclass -> true);
    }

    /** Like {@link #withoutId(String, String, Collection)}, but only from the elements whose metaclass the predicate
     * selects. */
    public String withoutId(String source, String stereotypeId, Collection<String> tagKeys,
                            Predicate<Metaclass_V001> isSelected) {
        return rewriter.rewritten(source, model -> {
            for (StereotypeBearer_V001 bearer : bearersIn(model)) {
                if (isUserOfId(bearer, stereotypeId, isSelected)) {
                    for (TaggedValueModel_V001 tag : List.copyOf(bearer.taggedValues)) {
                        if (isDefinedBy(tag, tagKeys)) {
                            taggedValueChanger.delete(bearer.taggedValues, tag, null);
                        }
                    }
                    bearer.stereotype.clear();
                }
            }
        });
    }

    /** Takes only the ID of the stereotype of the profile away from every element which has it and leaves the text of the
     * stereotype, for the elements which stay when their stereotype is deleted and which only the name can bring back.
     * @return the source without the ID, the given source itself if no element has it */
    public String withoutIdKeepingText(String source, String stereotypeId) {
        return rewriter.rewritten(source, model -> {
            for (StereotypeBearer_V001 bearer : bearersIn(model)) {
                if (isUserOfId(bearer, stereotypeId, metaclass -> true)) {
                    bearer.stereotype.setId(null);
                }
            }
        });
    }

    /** @param place what is said between the element and the tagged value, like  in diagram "Ablauf", empty for nothing
     * @return the tagged values which {@link #withoutId} takes away, as the user would say them, like lifeline 'A':
     * TABLENAME=kunde, in the order of the source, none for a source which can't be read */
    public List<String> describedTaggedValuesOfId(String source, String stereotypeId, Collection<String> tagKeys,
                                                  String place) {
        return describedTaggedValuesOfId(source, stereotypeId, tagKeys, place, metaclass -> true);
    }

    /** Like {@link #describedTaggedValuesOfId(String, String, Collection, String)}, but only of the elements whose
     * metaclass the predicate selects. */
    public List<String> describedTaggedValuesOfId(String source, String stereotypeId, Collection<String> tagKeys,
                                                  String place, Predicate<Metaclass_V001> isSelected) {
        List<String> descriptions = new ArrayList<>();
        for (StereotypeBearer_V001 bearer : bearersOf(source)) {
            if (isUserOfId(bearer, stereotypeId, isSelected)) {
                for (TaggedValueModel_V001 tag : bearer.taggedValues) {
                    if (isDefinedBy(tag, tagKeys)) {
                        descriptions.add(describe(bearer) + place + ": " + new TaggedValueFormat_V001().textOf(tag));
                    }
                }
            }
        }
        return descriptions;
    }

    private static boolean isUserOfId(StereotypeBearer_V001 bearer, String stereotypeId,
                                      Predicate<Metaclass_V001> isSelected) {
        return stereotypeId.equals(bearer.stereotype.id()) && isSelected.test(bearer.metaclass);
    }

    private static boolean isDefinedBy(TaggedValueModel_V001 tag, Collection<String> tagKeys) {
        boolean isRemovedAlready = tag.change != null && tag.change.type == ChangeType_V001.REMOVED;
        return !isRemovedAlready && tagKeys.contains(tag.key);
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

    /** @return the elements of the diagram which can have a stereotype, in the order of the source, none for a source which
     * can't be read */
    public List<StereotypeBearer_V001> bearersOf(String source) {
        M model = rewriter.read(source);
        return model == null ? List.of() : bearersIn(model);
    }

    private static boolean refersTo(StereotypeBearer_V001 bearer, String configName) {
        String stereotype = bearer.stereotype.text();
        return StereotypeReference_V001.isReference(stereotype)
            && StereotypeReference_V001.nameOf(stereotype).equals(configName);
    }
}
