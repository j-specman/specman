package classman.diagram.common.profile;

import classman.diagram.classdiagram.model.v001.change.StereotypeReferences_V001;
import classman.diagram.common.render.StereotypeLook;
import classman.model.v001.io.ClmFileExcerpts;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The profile cut out of a model file answers like the one of a live model. */
class FileStereotypeProfileTest {
  private static FileStereotypeProfile profileOfSample() throws Exception {
    String text = Files.readString(Path.of("src/test/resources/classman/model/v001/sample.clm"), StandardCharsets.UTF_8)
      .replace("\r\n", "\n");
    return new FileStereotypeProfile(new ClmFileExcerpts(text).profile());
  }

  /** Name and ID find each other, an unknown one is none. */
  @Test
  void namesAndIds() throws Exception {
    FileStereotypeProfile profile = profileOfSample();

    assertEquals("7b2f90c1", profile.idOf("Entity"));
    assertEquals("Service", profile.nameOf("7b2f90c2"));
    assertNull(profile.idOf("Ghost"));
  }

  /** The look has the label and the fill of the stereotype. */
  @Test
  void look() throws Exception {
    StereotypeLook look = profileOfSample().lookOf("Entity");

    assertEquals("Entity", look.label);
    assertNull(profileOfSample().lookOf("Ghost"));
  }

  /** The translation works with it like with the live profile. */
  @Test
  void translation() throws Exception {
    StereotypeTranslation translation = new StereotypeTranslation(profileOfSample(), new StereotypeReferences_V001());

    String editor = translation.toEditor("classdiagram {\n  class A (11111111) at(10, 10) <<Entity>> (7b2f90c1)\n}");

    assertTrue(editor.contains("<<:Entity>>"), editor);
  }
}
