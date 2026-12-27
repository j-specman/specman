package classman.model.v001.shared;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A metaclass covers itself and everything below it in the hierarchy of UML. */
class Metaclass_V001Test {

  @Test
  void elementCoversAll() {
    for (Metaclass_V001 metaclass : Metaclass_V001.values()) {
      assertTrue(Metaclass_V001.ELEMENT.covers(metaclass), metaclass.umlName);
    }
  }

  @Test
  void classifierCoversItsKindsOnly() {
    assertTrue(Metaclass_V001.CLASSIFIER.covers(Metaclass_V001.CLASSIFIER));
    assertTrue(Metaclass_V001.CLASSIFIER.covers(Metaclass_V001.CLASS));
    assertTrue(Metaclass_V001.CLASSIFIER.covers(Metaclass_V001.INTERFACE));
    assertTrue(Metaclass_V001.CLASSIFIER.covers(Metaclass_V001.ENUMERATION));
    assertFalse(Metaclass_V001.CLASSIFIER.covers(Metaclass_V001.LIFELINE));
    assertFalse(Metaclass_V001.CLASSIFIER.covers(Metaclass_V001.ELEMENT));
  }

  @Test
  void leafCoversOnlyItself() {
    assertTrue(Metaclass_V001.LIFELINE.covers(Metaclass_V001.LIFELINE));
    assertFalse(Metaclass_V001.CLASS.covers(Metaclass_V001.INTERFACE));
    assertFalse(Metaclass_V001.CLASS.covers(Metaclass_V001.CLASSIFIER));
  }

  @Test
  void foundByItsUmlName() {
    assertSame(Metaclass_V001.COMBINED_FRAGMENT, Metaclass_V001.ofUmlName("CombinedFragment"));
    assertNull(Metaclass_V001.ofUmlName("combinedfragment"));
  }
}
