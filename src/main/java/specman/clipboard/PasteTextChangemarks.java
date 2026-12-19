package specman.clipboard;

import specman.editarea.document.ChangemarkDecolorer;
import specman.editarea.document.WrappedDocument;
import specman.editarea.document.WrappedDocumentUtil.DeletionRange;
import specman.editarea.markups.AddedTextMarkups;
import specman.editarea.markups.MarkupBackgroundStyleInitializer;
import specman.editarea.markups.MarkupSearchPurpose;
import specman.editarea.markups.TextPassage;
import specman.model.v002.TextEditAreaModel_V002;
import specman.model.v002.io.HtmlToPlainText;

import javax.swing.JEditorPane;
import javax.swing.text.StyledDocument;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import static specman.ChangeSet.changeset;

/** Updates the text markups of pasted {@link TextEditAreaModel_V002} instances when change tracking is enabled. */
final class PasteTextChangemarks {

  private PasteTextChangemarks() {}

  /** Marks the entire text of the area as added in the current changeset, removing any deleted text runs first
   * and preserving step number links with {@code ChangedSteplink}. */
  static void markTextAsAdded(TextEditAreaModel_V002 area) {
    boolean hasChangeMarkups = area.markups != null && area.markups.stream().anyMatch(m -> m.type.marksChange());
    if (hasChangeMarkups) {
      removeDeletionsIfPresent(area);
    }
    applyAddedMarkups(area);
  }

  /** Replaces the area's markup list with {@code Changed} (and {@code ChangedSteplink} for step number links)
   * covering the entire plain text in the current changeset. Empty texts receive an empty markup list. */
  static void applyAddedMarkups(TextEditAreaModel_V002 area) {
    String plainText = resolvePlainText(area);
    if (plainText.isEmpty()) {
      area.markups = new ArrayList<>();
      return;
    }
    area.markups = AddedTextMarkups.of(
        area.markups != null ? area.markups : List.of(),
        new TextPassage(0, plainText.length()),
        changeset());
  }

  static void removeDeletions(List<DeletionRange> deletions, WrappedDocument doc) {
    deletions.sort(Comparator.comparingInt(DeletionRange::start).reversed());
    for (DeletionRange range : deletions) {
      doc.remove(doc.fromModel(range.start()), range.end() - range.start());
    }
  }

  private static void removeDeletionsIfPresent(TextEditAreaModel_V002 area) {
    JEditorPane ed = HtmlToPlainText.fromHtml(area.text);
    WrappedDocument doc = new WrappedDocument((StyledDocument) ed.getDocument());
    new MarkupBackgroundStyleInitializer(doc, area.markups).styleChangedTextSections();
    ChangemarkDecolorer decolorer = new ChangemarkDecolorer(doc);
    List<DeletionRange> deletions = new ArrayList<>();
    decolorer.decolor(deletions, null);
    if (!deletions.isEmpty()) {
      removeDeletions(deletions, doc);
      area.text = ed.getText();
      area.plainText = doc.getVisibleText();
      area.markups = decolorer.findMarkups(MarkupSearchPurpose.All);
    }
  }

  private static String resolvePlainText(TextEditAreaModel_V002 area) {
    if (area.plainText != null && !area.plainText.isEmpty()) {
      return area.plainText;
    }
    if (area.text == null || area.text.isEmpty()) {
      return "";
    }
    JEditorPane ed = HtmlToPlainText.fromHtml(area.text);
    return new WrappedDocument((StyledDocument) ed.getDocument()).getVisibleText();
  }
}
