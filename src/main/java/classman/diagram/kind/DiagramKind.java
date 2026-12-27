package classman.diagram.kind;

import classman.diagram.common.editor.EditorHost;
import classman.model.v001.shared.ElementId_V001;
import classman.diagram.common.model.v001.change.AbstractSourceMarks_V001;
import classman.diagram.common.model.v001.change.AbstractStereotypeReferences_V001;
import classman.diagram.common.render.Scene;

import java.awt.Component;
import java.util.Random;

/** What the application can do with the source of one kind of diagram, whatever the kind. */
public interface DiagramKind {
  /** @return the word which a source of this kind begins with */
  String keyword();

  /** @return a message telling the user what is wrong with the source, or null if it is fine */
  String problemOf(String source);

  /** @return the source repaired as far as the kind can: what it can derive and an author who writes by hand or an agent
   * left out is added (a sequence diagram completes its activations); the given source itself if nothing is to be
   * repaired or the source can't be read */
  String sanitized(String source);

  /** @return the scene of the diagram, or a picture of the problem if the source can't be drawn */
  Scene render(String source);

  AbstractSourceMarks_V001<?> sourceMarks();

  /** @return which configurations of the host the stereotypes of the diagrams of this kind refer to */
  AbstractStereotypeReferences_V001<?> stereotypeReferences();

  /** @return the ID and the name of the diagram
   * @throws IllegalArgumentException if the source can't be read, the message tells why */
  DiagramHeader headerOf(String source);

  /** @param name the name the diagram gets, null to leave the name of the source as it is
   * @return the source with the ID and the name of the diagram which the envelope in a model file says, which are the ones
   * that count; the given source itself if it says them already or can't be read */
  String withHeader(String source, String id, String name);

  /** Opens the editor in a window of its own. It is modal, so this returns when the user has left it.
   * @return false if the source can't be drawn, so the editor didn't open */
  boolean openEditor(Component owner, String source, EditorHost host);

  /** @return the source of a new diagram of this kind without any content, which has an ID from the start so that it can
   * be referred to. Another one every time. */
  String emptySource();

  /** @return the source of an empty diagram of the kind with the keyword: {@code keyword} then an ID in parentheses and
   * an empty body */
  static String emptySourceOf(String keyword) {
    return keyword + " (" + ElementId_V001.random(new Random()) + ") {\n\n}";
  }
}
