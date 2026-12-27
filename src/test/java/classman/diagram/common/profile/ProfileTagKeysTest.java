package classman.diagram.common.profile;

import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Stereotype_LIMO;
import classman.model.v001.io.ClmFileExcerpts;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The tag keys which a profile suggests for its stereotypes, from the live model and from the file. */
class ProfileTagKeysTest {
  @Test
  void liveProfileKnowsTheKeysInTheirOrder() {
    ClassmanModel_LIMO model = new ClassmanModel_LIMO("Bank", new Random(3));
    Stereotype_LIMO entity = model.createStereotype("Entity");
    entity.tagKeys.set(List.of("TABLENAME", "OWNER"));
    ProfileStereotypes profile = new ProfileStereotypes(model);

    assertEquals(List.of("TABLENAME", "OWNER"), profile.tagKeysOf("Entity"));
    assertTrue(profile.tagKeysOf("Ghost").isEmpty());
  }

  @Test
  void profileOfTheFileKnowsThem() throws Exception {
    String text = Files.readString(Path.of("src/test/resources/classman/model/v001/sample.clm"), StandardCharsets.UTF_8)
      .replace("\r\n", "\n");
    FileStereotypeProfile profile = new FileStereotypeProfile(new ClmFileExcerpts(text).profile());

    assertEquals(List.of("TABLENAME", "OWNER"), profile.tagKeysOf("Entity"));
    assertTrue(profile.tagKeysOf("Service").isEmpty());
  }
}
