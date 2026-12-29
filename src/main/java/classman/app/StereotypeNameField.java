package classman.app;

import classman.app.tree.TypingFilter;
import classman.model.v001.shared.StereotypeReference_V001;

import javax.swing.JTextField;
import javax.swing.text.AbstractDocument;

/** The text field for the name of a stereotype. It lets only the characters in which a name can have, whether typed or
 * pasted, see {@link StereotypeReference_V001#isValidName}. The text it starts with is shown as it is, so that a name which
 * a file has and which is not valid can be corrected. */
class StereotypeNameField extends JTextField {

  StereotypeNameField(String start, int columns) {
    super(start, columns);
    ((AbstractDocument) getDocument()).setDocumentFilter(new TypingFilter(StereotypeReference_V001::isValidName));
  }
}
