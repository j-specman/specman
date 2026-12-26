package classman.diagram.common.model.v001.change;

import java.util.function.Consumer;

/** Changes the model of a diagram source and writes it back, for the operations which the host does on a source without
 * the editor. The kind of diagram says how its source is read and written. */
public abstract class AbstractSourceRewriter_V001<M> {

    /** @return the model of the source, null if it can't be read */
    protected abstract M parseOrNull(String source);

    protected abstract String serialize(M model);

    /** @return the model of the source, null if it can't be read */
    public M read(String source) {
        return parseOrNull(source);
    }

    /** The source is only rewritten, in canonical form, if the change actually changes the diagram, so a diagram
     * without such a change keeps the formatting of the user. A source which can't be read stays as it is: the editor
     * only commits sources which were validated.
     * @return the changed source, the given source itself if there is nothing to change */
    public String rewritten(String source, Consumer<M> change) {
        M model = parseOrNull(source);
        if (model == null) {
            return source;
        }
        String before = serialize(model);
        change.accept(model);
        String after = serialize(model);
        return before.equals(after) ? source : after;
    }
}
