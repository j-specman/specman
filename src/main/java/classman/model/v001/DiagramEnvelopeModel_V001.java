package classman.model.v001;

import classman.common.model.v001.TextChangeModel_V001;

/** A diagram of the model: the envelope around its source. The source is read by the parser of its kind, which this
 * model does not know. */
public class DiagramEnvelopeModel_V001 extends AbstractNodeModel_V001 {
    /** The first word of the diagram source, like classdiagram. */
    public String kind;
    /** Null if the head names none. */
    public String name;
    /** Null if no change set changed the name. */
    public TextChangeModel_V001 nameChange;
    /** The source between the backticks, without the line break after the first one. A source ends with a line break,
     * the serializer adds it if it is missing. */
    public String source;

    public DiagramEnvelopeModel_V001(String kind, String name, String source) {
        this.kind = kind;
        this.name = name;
        this.source = source;
    }
}
