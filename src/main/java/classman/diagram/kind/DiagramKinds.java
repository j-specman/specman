package classman.diagram.kind;

import classman.diagram.common.editor.EditorHost;
import classman.diagram.common.render.AwtTextMeasurer;
import classman.diagram.common.render.ProblemScene;
import classman.diagram.common.render.Scene;

import java.awt.Component;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** The kinds of diagram which Classman knows. The first word of a source tells its kind: blanks and comments in front
 * of it, the JSON envelope on the first line among them, don't count. A source whose first word is no kind's keyword is
 * refused, and the picture, the problem message and the marks tell so, without a kind. */
public final class DiagramKinds {
  private static final Pattern FIRST_WORD =
    Pattern.compile("^(?:\\s++|//[^\\n]*+)*+([\\p{L}_][\\p{L}\\p{N}_]*)");

  public final ClassDiagramKind classDiagram;
  public final SequenceDiagramKind sequenceDiagram;
  public final SketchDiagramKind sketchDiagram;
  private final List<DiagramKind> kinds;
  private final ClassmanServices services;

  public DiagramKinds(ClassmanServices services) {
    this.services = services;
    classDiagram = new ClassDiagramKind(services);
    sequenceDiagram = new SequenceDiagramKind(services);
    sketchDiagram = new SketchDiagramKind(services);
    kinds = List.of(classDiagram, sequenceDiagram, sketchDiagram);
  }

  /** @return the kind whose keyword the source begins with. A source which has no word at all is taken for a class
   * diagram, so that its parser reports the syntax error.
   * @throws IllegalArgumentException if the source begins with a word which is no diagram keyword */
  public DiagramKind kindOf(String source) {
    Matcher first = FIRST_WORD.matcher(source);
    if (!first.find()) {
      return classDiagram;
    }
    for (DiagramKind kind : kinds) {
      if (kind.keyword().equals(first.group(1))) {
        return kind;
      }
    }
    throw new IllegalArgumentException("Unknown diagram type " + first.group(1) + ", a diagram begins with "
      + String.join(" or ", kinds.stream().map(DiagramKind::keyword).toList()) + ".");
  }

  /** @return the kind with the keyword, the class diagram if there is none: a choice of the user which no kind answers
   * to can only be an old one */
  public DiagramKind kindWithKeyword(String keyword) {
    for (DiagramKind kind : kinds) {
      if (kind.keyword().equals(keyword)) {
        return kind;
      }
    }
    return classDiagram;
  }

  /** @return the scene of the diagram, or a picture of the problem if the source can't be drawn */
  public Scene render(String source) {
    try {
      return kindOf(source).render(source);
    }
    catch (IllegalArgumentException unknownKind) {
      return new ProblemScene(new AwtTextMeasurer()).of(services.text(ClassmanServices.CLASS_RENDER_ERROR_KEY),
        unknownKind.getMessage());
    }
  }

  /** @return a message telling the user what is wrong with the source, or null if it is fine */
  public String problemOf(String source) {
    try {
      return kindOf(source).problemOf(source);
    }
    catch (IllegalArgumentException unknownKind) {
      return unknownKind.getMessage();
    }
  }

  /** @return the source repaired as far as its kind can, see {@link DiagramKind#sanitized}; the given source
   * itself if nothing is to be repaired or its kind is not known */
  public String sanitized(String source) {
    DiagramKind kind = knownKindOf(source);
    return kind != null ? kind.sanitized(source) : source;
  }

  /** @return the ID and the name of the diagram
   * @throws IllegalArgumentException if the kind is not known or the source can't be read, the message tells why */
  public DiagramHeader headerOf(String source) {
    return kindOf(source).headerOf(source);
  }

  /** @return the source with the ID and the name which the envelope of a model file says, see {@link DiagramKind#withHeader};
   * the given source itself if its kind is not known */
  public String withHeader(String source, String id, String name) {
    DiagramKind kind = knownKindOf(source);
    return kind != null ? kind.withHeader(source, id, name) : source;
  }

  /** @return the scene which stands for a linked diagram that can't be shown */
  public Scene linkPlaceholder(String link, String problem) {
    return classDiagram.renderer().renderLinkPlaceholder(link, problem);
  }

  /** @return the source with the marks of the change set accepted, the given source itself if there is nothing to
   * accept or its kind is not known */
  public String accepted(String source, String changeSet) {
    DiagramKind kind = knownKindOf(source);
    return kind != null ? kind.sourceMarks().accepted(source, changeSet) : source;
  }

  /** @return the source with the marks of the change set rejected, the given source itself if there is nothing to
   * reject or its kind is not known */
  public String rejected(String source, String changeSet) {
    DiagramKind kind = knownKindOf(source);
    return kind != null ? kind.sourceMarks().rejected(source, changeSet) : source;
  }

  /** @return the source with the marks of one change set given to another, the given source itself if there are none
   * or its kind is not known */
  public String renamed(String source, String from, String to) {
    DiagramKind kind = knownKindOf(source);
    return kind != null ? kind.sourceMarks().renamed(source, from, to) : source;
  }

  /** @return the names of the configurations of the host which the stereotypes of the diagram refer to, none if its
   * kind is not known or it can't be read */
  public Set<String> configsUsedIn(String source) {
    DiagramKind kind = knownKindOf(source);
    return kind != null ? kind.stereotypeReferences().configsUsedIn(source) : Set.of();
  }

  /** @return the names of the elements of the diagram whose stereotype refers to the configuration, none if its kind
   * is not known or it can't be read */
  public List<String> usersOf(String source, String configName) {
    DiagramKind kind = knownKindOf(source);
    return kind != null ? kind.stereotypeReferences().usersOf(source, configName) : List.of();
  }

  /** @return the elements of the diagram whose stereotype refers to the configuration as the user would say it, like
   * class 'A', none if its kind is not known or it can't be read */
  public List<String> describedUsersOf(String source, String configName) {
    DiagramKind kind = knownKindOf(source);
    return kind != null ? kind.stereotypeReferences().describedUsersOf(source, configName) : List.of();
  }

  /** @return the source without the stereotypes which refer to one of the configurations and without their marks, the
   * given source itself if there are none or its kind is not known */
  public String withoutConfigs(String source, Collection<String> configNames) {
    DiagramKind kind = knownKindOf(source);
    return kind != null ? kind.stereotypeReferences().withoutConfigs(source, configNames) : source;
  }

  /** @return false if the source can't be drawn, or its kind is not known, so the editor didn't open */
  public boolean openEditor(Component owner, String source, EditorHost host) {
    DiagramKind kind = knownKindOf(source);
    return kind != null && kind.openEditor(owner, source, host);
  }

  private DiagramKind knownKindOf(String source) {
    try {
      return kindOf(source);
    }
    catch (IllegalArgumentException unknownKind) {
      return null;
    }
  }
}
