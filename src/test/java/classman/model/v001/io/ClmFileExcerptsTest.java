package classman.model.v001.io;

import classman.model.v001.DiagramEnvelopeModel_V001;
import classman.model.v001.StereotypeModel_V001;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static classman.diagram.kind.SketchDiagramKind.KIND_SKETCH;
import static classman.diagram.kind.SequenceDiagramKind.KIND_SEQUENCE;
import static classman.diagram.kind.ClassDiagramKind.KIND_CLASS;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Profile and single diagrams come out of the text of a model file without the model being read. */
class ClmFileExcerptsTest {
  private static final String UNREADABLE_MODEL = "class !!! ((( not a model";

  private static String sample() throws IOException {
    return Files.readString(Path.of("src/test/resources/classman/model/v001/sample.clm"), StandardCharsets.UTF_8)
      .replace("\r\n", "\n");
  }

  /** The profile of the sample file has its two stereotypes with their looks. */
  @Test
  void profileOfFile() throws Exception {
    List<StereotypeModel_V001> profile = new ClmFileExcerpts(sample()).profile();

    assertEquals(List.of("Entity", "Service"), profile.stream().map(stereotype -> stereotype.name).toList());
    assertEquals("7b2f90c1", profile.get(0).id);
    assertEquals("#fff2b3", profile.get(0).style.fill);
  }

  /** The diagram comes with its kind, name and the source between the backticks. */
  @Test
  void diagramOfFile() throws Exception {
    DiagramEnvelopeModel_V001 diagram = new ClmFileExcerpts(sample()).diagram("bbbbbbbb");

    assertEquals(KIND_SEQUENCE, diagram.kind);
    assertEquals("Konto eröffnen", diagram.name);
    assertTrue(diagram.source.startsWith("// {\"classmanVersion\""), diagram.source);
    assertTrue(diagram.source.contains("message (a0000001)"), diagram.source);
    assertTrue(!diagram.source.contains("cccccccc"), diagram.source);
  }

  /** The last diagram of the file, which is followed by the appendix marker, is found too. */
  @Test
  void lastDiagram() throws Exception {
    assertEquals("Anmeldemaske", new ClmFileExcerpts(sample()).diagram("cccccccc").name);
  }

  /** The heads of all diagrams come in the order of the file, with kind, name and ID, and without source. */
  @Test
  void headsOfDiagrams() throws Exception {
    List<DiagramEnvelopeModel_V001> heads = new ClmFileExcerpts(sample()).diagramHeads();

    assertEquals(List.of("Kundenübersicht", "Konto eröffnen", "Anmeldemaske"), heads.stream().map(head -> head.name).toList());
    assertEquals(List.of(KIND_CLASS, KIND_SEQUENCE, KIND_SKETCH), heads.stream().map(head -> head.kind).toList());
    assertEquals(List.of("aaaaaaaa", "bbbbbbbb", "cccccccc"), heads.stream().map(head -> head.id).toList());
    assertEquals("", heads.get(0).source.strip());
  }

  /** What the diagrams contain doesn't matter for the heads, not even if it can't be read. */
  @Test
  void headsIgnoreContent() throws Exception {
    String file = sample().replace("message (a0000001) 11111111 -> 22222222 \"eröffnen\"", "diagram (dddddddd) !!! (((");

    assertEquals(3, new ClmFileExcerpts(file).diagramHeads().size());
  }

  @Test
  void modelWithoutDiagramsHasNoHeads() throws Exception {
    String file = "=== PROFILE ===\n=== MODEL ===\n=== DIAGRAMS ===\n";

    assertEquals(List.of(), new ClmFileExcerpts(file).diagramHeads());
  }

  /** A diagram which the file doesn't have is none, not an error. */
  @Test
  void unknownDiagram() throws Exception {
    assertNull(new ClmFileExcerpts(sample()).diagram("deadbeef"));
  }

  /** What is not asked for is never read: a model section which nobody could parse doesn't keep profile and diagram
   * from loading. */
  @Test
  void unreadableModelIsNotRead() throws Exception {
    String file = sample().replaceFirst("(?s)=== MODEL ===\n.*=== DIAGRAMS ===", "=== MODEL ===\n" + UNREADABLE_MODEL
      + "\n=== DIAGRAMS ===");
    ClmFileExcerpts excerpts = new ClmFileExcerpts(file);

    assertEquals(2, excerpts.profile().size());
    assertEquals("Kundenübersicht", excerpts.diagram("aaaaaaaa").name);
  }

  /** An unreadable diagram doesn't keep another one from loading. */
  @Test
  void unreadableOtherDiagramIsNotRead() throws Exception {
    String file = sample().replace("message (a0000001) 11111111 -> 22222222 \"eröffnen\"", "!!! (((");

    assertEquals("Kundenübersicht", new ClmFileExcerpts(file).diagram("aaaaaaaa").name);
  }

  /** A file which isn't a model file has no profile. */
  @Test
  void noModelFile() {
    assertThrows(ClassmanModelParseException.class, () -> new ClmFileExcerpts("hello").profile());
    assertThrows(ClassmanModelParseException.class, () -> new ClmFileExcerpts("hello").diagram("aaaaaaaa"));
  }
}
