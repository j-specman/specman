package specman.editarea.document;

import net.atlanticbb.tantlinger.ui.text.WysiwygHTMLEditorKit;

import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.Document;
import javax.swing.text.Element;
import javax.swing.text.StyleConstants;
import javax.swing.text.html.HTML;
import javax.swing.text.html.HTMLDocument;
import javax.swing.text.html.HTMLWriter;
import java.io.IOException;
import java.io.Writer;

/**
 * {@link WysiwygHTMLEditorKit} subclass that works around a JDK {@link HTMLWriter} bug where the last
 * character of a {@code <pre>} element is unconditionally dropped whenever the element does not end
 * with a newline (which happens after {@link specman.editarea.TextEditArea#shrink} removes the trailing
 * newline of a {@code <pre>} block followed by another block element).
 */
public class SpecmanHTMLEditorKit extends WysiwygHTMLEditorKit {

  @Override
  public void write(Writer out, Document doc, int pos, int len) throws IOException, BadLocationException {
    if (doc instanceof HTMLDocument htmlDoc) {
      new PreSafeHTMLWriter(out, htmlDoc, pos, len).write();
    }
    else {
      super.write(out, doc, pos, len);
    }
  }

  private static final class PreSafeHTMLWriter extends HTMLWriter {

    PreSafeHTMLWriter(Writer w, HTMLDocument doc, int pos, int len) {
      super(w, doc, pos, len);
    }

    @Override
    protected void startTag(Element elem) throws IOException, BadLocationException {
      if (isPreWithoutTrailingNewline(elem)) {
        super.startTag(withShiftedEndOffset(elem));
      }
      else {
        super.startTag(elem);
      }
    }

    private boolean isPreWithoutTrailingNewline(Element elem) throws BadLocationException {
      if (elem.getAttributes().getAttribute(StyleConstants.NameAttribute) != HTML.Tag.PRE) {
        return false;
      }
      int start = elem.getStartOffset();
      int end = elem.getEndOffset();
      if (end <= start || end > getDocument().getLength()) {
        return false;
      }
      return !"\n".equals(getDocument().getText(end - 1, 1));
    }

    /**
     * {@link HTMLWriter#startTag(Element)} only reads {@link Element#getEndOffset()} to populate its
     * private {@code preEndOffset} field and never retains the element reference. Shifting the reported
     * end offset by +1 prevents {@code HTMLWriter.text(Element)} from chopping the last character.
     */
    private static Element withShiftedEndOffset(Element delegate) {
      return new Element() {
        @Override
        public Document getDocument() {
          return delegate.getDocument();
        }

        @Override
        public Element getParentElement() {
          return delegate.getParentElement();
        }

        @Override
        public String getName() {
          return delegate.getName();
        }

        @Override
        public AttributeSet getAttributes() {
          return delegate.getAttributes();
        }

        @Override
        public int getStartOffset() {
          return delegate.getStartOffset();
        }

        @Override
        public int getEndOffset() {
          return delegate.getEndOffset() + 1;
        }

        @Override
        public int getElementIndex(int offset) {
          return delegate.getElementIndex(offset);
        }

        @Override
        public int getElementCount() {
          return delegate.getElementCount();
        }

        @Override
        public Element getElement(int index) {
          return delegate.getElement(index);
        }

        @Override
        public boolean isLeaf() {
          return delegate.isLeaf();
        }
      };
    }
  }
}
