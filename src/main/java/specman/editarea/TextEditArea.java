package specman.editarea;

import net.atlanticbb.tantlinger.ui.text.CompoundUndoManager;
import net.atlanticbb.tantlinger.ui.text.WysiwygHTMLEditorKit;
import org.apache.commons.lang.StringUtils;
import org.jetbrains.annotations.NotNull;
import specman.ChangeInfo;
import specman.Aenderungsart;
import specman.editarea.image.AbstractImageEditArea;
import specman.visitor.DiagramVisitor;
import specman.visitor.StopTraversalException;

import specman.EditorI;
import specman.Specman;
import static common.UiInputConventions.isMenuShortcutDown;
import static common.UiInputConventions.isPopupTrigger;
import static common.UiInputConventions.menuShortcutKeyCode;
import static specman.ChangeSet.changeset;

import specman.editarea.keylistener.TextEditAreaKeyListener;
import specman.editarea.markups.*;
import specman.editarea.document.LeadingNewlineProtection;
import specman.editarea.document.WrappedDocument;
import specman.editarea.document.WrappedElement;
import specman.editarea.document.WrappedPosition;
import specman.editarea.image.classman.ClassmanImageEditArea;
import specman.editarea.image.classman.LinkedClassmanImageEditArea;
import specman.link.classman.ClassmanLinkResolution;
import specman.editarea.image.plantuml.PlantUmlImageEditArea;
import specman.metatag.stepnumberlabel.BreakCatchScrollMouseAdapter;
import specman.model.v002.Markup_V002;
import specman.model.v002.TableEditAreaModel_V002;
import specman.model.v002.TextEditAreaModel_V002;
import specman.pdf.FormattedShapeText;
import specman.pdf.Shape;
import specman.undo.UndoableStepnumberLinkAdded;
import specman.undo.UndoableStepnumberLinkRemoved;
import specman.undo.manager.UndoRecording;
import specman.undo.props.UDBL;
import specman.view.AbstractSchrittView;
import specman.view.CatchUeberschrift;

import javax.swing.*;
import javax.swing.border.Border;
import javax.swing.border.EmptyBorder;
import javax.swing.text.*;
import javax.swing.text.html.CSS;
import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import static specman.editarea.TextPassageContextMenuOpener.openTextMenu;
import static specman.editarea.document.WrappedDocumentUtil.*;
import specman.editarea.document.ChangemarkDecolorer;
import specman.editarea.document.WrappedDocumentUtil.DeletionRange;
import static specman.editarea.HTMLTags.BODY_INTRO;
import static specman.editarea.HTMLTags.BODY_OUTRO;
import static specman.editarea.HTMLTags.HEAD_INTRO;
import static specman.editarea.HTMLTags.HEAD_OUTRO;
import static specman.editarea.HTMLTags.HTML_INTRO;
import static specman.editarea.HTMLTags.HTML_OUTRO;
import specman.ChangeSet;

import static specman.graphics.Styles.FONTSIZE;
import static specman.graphics.Styles.TEXT_BACKGROUND_COLOR_STANDARD;
import static specman.graphics.Styles.INDIKATOR_GELOESCHT_MARKIERT;
import static specman.graphics.Styles.DEFAULTFONT;
import static specman.graphics.Styles.ganzerSchrittGeloeschtStil;
import static specman.ChangeSet.STEPNUMBER_LINK_COLOR;
import static specman.editarea.markups.MarkupSearchPurpose.All;
import static specman.editarea.markups.MarkupSearchPurpose.FirstChangeOnly;
import static specman.Specman.editor;
import static specman.i18n.Messages.i18n;

public class TextEditArea extends JEditorPane implements EditArea<TextEditAreaModel_V002> {
    private WrappedElement hoveredElement;
    private ChangeInfo changeInfo;
    private TextEditAreaModel_V002 deletionBackup;
    private LeadingNewlineProtection leadingNewlineProtection;

    public TextEditArea(TextEditAreaModel_V002 model, Font font) {
        this.changeInfo = model.changeInfo != null ? model.changeInfo.toChangeInfo() : specman.ChangeInfo.UNTRACKED;
        boolean isEmpty = model.text == null || model.text.isEmpty();
        String initialText = isEmpty ? LeadingNewlineProtection.EMPTY_HTML : model.text;
        editor().instrumentWysEditor(this, initialText, 0);
        leadingNewlineProtection = LeadingNewlineProtection.installOn(this);
        putClientProperty(JEditorPane.HONOR_DISPLAY_PROPERTIES, Boolean.TRUE);
        setFont(font);
        addKeyListener(new TextEditAreaKeyListener(this));
        addMouseListener();
        addMouseMotionListener();
        setBackground(changeInfo.panelColor());
        registerToolTipManager();
        if (model.markups != null && !model.markups.isEmpty()) {
            new MarkupBackgroundStyleInitializer(this, model.markups).styleChangedTextSections();
        }
    }

    @Override
    public void setText(String text) {
      if (leadingNewlineProtection == null) {
        super.setText(text);
      }
      else {
        leadingNewlineProtection.setText(text, super::setText);
      }
    }

    public TextEditArea(Font font) {
      this(new TextEditAreaModel_V002(""), font);
    }

    private void addMouseListener() {
        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                if (isPopupTrigger(e)) {
                    openTextMenu(TextEditArea.this, e);
                }
                else if (isMenuShortcutDown(e)) {
                    if (stepnumberLinkStyleSetAt(getWrappedCaretPosition())) {
                        scrollToStepnumber();
                    }
                    else {
                        followHyperlinkAt(e.getPoint());
                    }
                }
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                if (isPopupTrigger(e)) {
                    openTextMenu(TextEditArea.this, e);
                }
            }
        });
    }

    private void followHyperlinkAt(Point point) {
        String target = hyperlinkTarget(getWrappedDocument().getCharacterElement(viewToModel2D(point)));
        if (target != null) {
            editor().followHyperlink(target);
        }
    }

    private void addMouseMotionListener() {
        addMouseMotionListener(new MouseMotionListener() {
            @Override
            public void mouseDragged(MouseEvent e) {
            }

            @Override
            public void mouseMoved(MouseEvent e) {
                setHandCursorWhenHoveringStepnumberLink(e);
            }
        });
    }

    /**
     * Changes the cursor when pressing the CONTROL key and hovering over a StepnumberLink.
     * <p>
     * If the text cursor resides in a different TextEditArea than the mouse cursor it's not possible to
     * correctly check both conditions, since they are processed in two different TextEditAreas.
     * So we query if the CONTROL key is currently pressed via a KeyEventDispatcher from {@link Specman}.
     */
    private void setHandCursorWhenHoveringStepnumberLink(MouseEvent e) {
        Point p = new Point(e.getX(), e.getY());
        int textPosition = viewToModel2D(p);

        hoveredElement = getWrappedDocument().getCharacterElement(textPosition);

        EditorI editor = editor();
        Cursor cursorToUse;
        if (editor.isKeyPressed(menuShortcutKeyCode()) && isFollowableLink(hoveredElement)) {
            cursorToUse = BreakCatchScrollMouseAdapter.SCROLL_CURSOR;
        } else {
            cursorToUse = Cursor.getDefaultCursor();
        }
        editor.setCursor(cursorToUse);
    }

    private void registerToolTipManager() {
        ToolTipManager toolTipManager = ToolTipManager.sharedInstance();
        toolTipManager.registerComponent(this);
    }

    @Override
    public String getToolTipText() {
        if (isFollowableLink(hoveredElement)) {
            return BreakCatchScrollMouseAdapter.scrollTooltip();
        }
        return super.getToolTipText();
    }

    private boolean isFollowableLink(WrappedElement element) {
        return stepnumberLinkStyleSet(element) || hyperlinkTarget(element) != null;
    }

    private void setStyleUDBL(MutableAttributeSet attr, Color backgroundColor, boolean editable) {
        WrappedDocument wd = getWrappedDocument();
        wd.setCharacterAttributes(wd.start(), getPlainText().length(), attr, false);
        setEditableUDBL(editable);
        setBackgroundUDBL(backgroundColor);
    }

    private void setBackgroundUDBL(Color backgroundColor) { UDBL.setBackgroundUDBL(this, backgroundColor); }
    private void setEditableUDBL(boolean editable) { UDBL.setEditable(this, editable); }

    @Override
    public void setQuellStil(ChangeSet changeSet) {
        setStyleUDBL(changeSet.getSourceStyle(), changeSet.panelColor(), false);
    }

    @Override
    public void aenderungsmarkierungenEntfernen() {
        // Nothing to do for text areas - job is completely done in aenderungenVerwerfen/Uebernehmen
    }

    public void mergeChangeSetUDBL(@NotNull ChangeSet target, @NotNull ChangeSet source, boolean withMarkups) {
        if (changeInfo.changedBy(source)) {
            setChangeInfoUDBL(changeInfo.reassign(target));
            setBackgroundUDBL(changeInfo.panelColor());
        }
        if (withMarkups) {
            WrappedDocument doc = getWrappedDocument();
            for (WrappedElement element : doc.getRootElements()) {
                mergeChangeSetMarkups(element, target, source, doc);
            }
        }
    }

    /**
     * Makes the whole text an addition of the given change set, whatever its changes have been before: Text marked
     * as deleted is removed for real, as an added text knows no deletion marks, and all remaining text is marked as
     * changed by the target change set. For the caller to compose the undo.
     */
    @Override
    public void markAsAddedUDBL(@NotNull ChangeSet target) {
        markAsAddedUDBL(new TextPassage(0, getPlainText().length()), target);
        setChangeInfoUDBL(new ChangeInfo(Aenderungsart.Hinzugefuegt, target));
        setBackgroundUDBL(changeInfo.panelColor());
    }

    /**
     * Like {@link #markAsAddedUDBL(ChangeSet)}, but only for the passage. A step number link which the passage covers
     * only partly is added completely. As the text is not added as a whole, its change info stays as it is.
     */
    public void markAsAddedUDBL(TextPassage selectedPassage, @NotNull ChangeSet target) {
        WrappedDocument doc = getWrappedDocument();
        TextPassage passage = selectedPassage.widenedToWholeLinks(findMarkups(All));
        int removedLength = removeDeletionsIn(passage, doc);
        List<Markup_V002> addedMarkups = AddedTextMarkups.of(findMarkups(All), passage.shortenedBy(removedLength), target);
        new MarkupBackgroundStyleInitializer(doc, addedMarkups).styleChangedTextSections();
    }

    /** The passage the user has selected in the text. */
    public TextPassage selectedPassage() {
        return new TextPassage(getWrappedSelectionStart().toModel(), getWrappedSelectionEnd().toModel());
    }

    /**
     * A passage can be marked as added in change mode, unless the text is deleted or can't be edited because it
     * belongs to a move, or the current change set has added the whole passage already. Text marked as deleted
     * doesn't count as added, as marking the passage would remove it.
     */
    public boolean allowsMarkAsAdded(TextPassage passage) {
        return editor().aenderungenVerfolgen()
            && isEditable()
            && !changeInfo.isDeleted()
            && !isCompletelyAddedBy(changeset(), passage);
    }

    private boolean isCompletelyAddedBy(ChangeSet changeSet, TextPassage passage) {
        boolean hasDeletions = !passage.clip(new ChangemarkDecolorer(getWrappedDocument()).findDeletions()).isEmpty();
        return !hasDeletions && AddedTextMarkups.isChangedBy(findMarkups(All), passage, changeSet);
    }

    /** Removes the text marked as deleted within the passage for real, and returns how much text that was. */
    private int removeDeletionsIn(TextPassage passage, WrappedDocument doc) {
        List<DeletionRange> deletions = passage.clip(new ChangemarkDecolorer(doc).findDeletions());
        removeTextAndUnregisterStepnumberLinks(deletions, doc);
        int removedLength = 0;
        for (DeletionRange deletion : deletions) {
            removedLength += deletion.end() - deletion.start();
        }
        return removedLength;
    }

    private void mergeChangeSetMarkups(WrappedElement element, ChangeSet target, ChangeSet source, WrappedDocument doc) {
        if (elementHatAenderungshintergrund(element, source)) {
            AttributeSet attributes = element.getAttributes();
            MutableAttributeSet recolored = new SimpleAttributeSet();
            recolored.addAttributes(attributes);
            Color newBackground = stepnumberLinkChangedStyleSet(element, source)
                ? target.stepnumberLinkColor()
                : target.textColor();
            StyleConstants.setBackground(recolored, newBackground);
            doc.setCharacterAttributes(element.getStartOffset(), element.getEndOffset().distance(element.getStartOffset()), recolored, true);
        }
        for (int i = 0; i < element.getElementCount(); i++) {
            mergeChangeSetMarkups(element.getElement(i), target, source, doc);
        }
    }

    @Override
    public void setGeloeschtMarkiertStilUDBL(ChangeSet triggerSet) {
      aenderungenVerwerfen(triggerSet);
      setChangeInfoUDBL(changeInfo.deleted(triggerSet));
      deletionBackup = getTextWithMarkups(true);
      setStyleUDBL(ganzerSchrittGeloeschtStil, triggerSet.panelColor(), false);
    }

    @Override
    public Component asComponent() { return this; }

    public String getPlainText() {
        return getWrappedDocument().getVisibleText();
    }

    public TextEditAreaModel_V002 getTextWithMarkups(boolean formatierterText) {
        if (formatierterText) {
            return cleanedTextWithMarkups();
        }
        String text = getPlainText().replace("\n", " ").trim();
        return new TextEditAreaModel_V002(text, getPlainText(), null, changeInfo);
    }

    /**
     * Builds the formatted text and its markups on a detached editor pane so that re-parsing the HTML
     * and recovering the markups leaves the live document, caret and undo history untouched.
     */
    private TextEditAreaModel_V002 cleanedTextWithMarkups() {
        JEditorPane cleanEditor = new JEditorPane();
        cleanEditor.setEditorKit(new WysiwygHTMLEditorKit());
        cleanEditor.putClientProperty(JEditorPane.HONOR_DISPLAY_PROPERTIES, Boolean.TRUE);
        cleanEditor.setFont(getFont());
        String currentHtml = getText();
        cleanEditor.setText(currentHtml == null || currentHtml.isEmpty() ? LeadingNewlineProtection.EMPTY_HTML : currentHtml);
        WrappedDocument cleanDoc = new WrappedDocument((StyledDocument) cleanEditor.getDocument());
        List<Markup_V002> recoveredChangemarks = new MarkupRecovery(cleanDoc, findMarkups()).recover();
        new MarkupBackgroundStyleInitializer(cleanDoc, recoveredChangemarks).styleChangedTextSections();
        List<Markup_V002> markups = new ChangemarkDecolorer(cleanDoc).findMarkups(All);
        return new TextEditAreaModel_V002(cleanEditor.getText(), cleanDoc.getVisibleText(), markups, changeInfo);
    }

    /** Resets the complete text content to clean up the UI and recovers the markups.
     * The reset moves the caret to the end of the text, so the selection (and thus
     * the caret position) is restored afterwards. */
    public void cleanupText() {
        MarkedCharSequence marksBackup = findMarkups();
        int selectionStart = getSelectionStart();
        int selectionEnd = getSelectionEnd();
        setText(getText());
        List<Markup_V002> recoveredChangemarks = new MarkupRecovery(getWrappedDocument(), marksBackup).recover();
        new MarkupBackgroundStyleInitializer(this, recoveredChangemarks).styleChangedTextSections();
        select(selectionStart, selectionEnd);
    }

    public java.util.List<Markup_V002> findMarkups(MarkupSearchPurpose searchPurpose) {
        return new ChangemarkDecolorer(getWrappedDocument()).findMarkups(searchPurpose);
    }

    public int aenderungenUebernehmen() {
        WrappedDocument doc = getWrappedDocument();
        int changesMade = changeInfo.numChangesBy(changeset());

        List<DeletionRange> loeschungen = new ArrayList<>();
        changesMade += new ChangemarkDecolorer(doc).decolor(loeschungen, changeset());
        changesMade += removeTextAndUnregisterStepnumberLinks(loeschungen, doc);

        changeInfo = changeInfo.untrack(changeset());
        return changesMade;
    }

    public int aenderungenVerwerfen() {
        return aenderungenVerwerfen(changeset());
    }

    /** The triggerSet is the current change set if the rejection is initiated interactively by the user.
     * Alternatively the method is called when initializing a deleted text on file load. In this case
     * the triggerSet is the change set which text was deleted in. This is relevant because deleting
     * a text also means that any changes are reverted so the deleted text is displayed with its original
     * content. The <i>current</i> content with all potential changes is kept as a backup being persisted
     * on file save. */
    public int aenderungenVerwerfen(ChangeSet triggerSet) {
        int changesRejected = changeInfo.numChangesBy(triggerSet);
        if (changeInfo.addedBy(triggerSet)) {
            if (!areaDetachedByMerge()) {
                getParent().removeEditAreaUDBL(this);
            }
        }
        else if (changeInfo.deletedBy(triggerSet)) {
            if (deletionBackup != null) {
                setText(deletionBackup.text);
                setEditable(true);
            }
            deletionBackup = null;
        }
        else {
            WrappedDocument doc = getWrappedDocument();
            List<DeletionRange> loeschungen = new ArrayList<>();
            for (WrappedElement e : doc.getRootElements()) {
                changesRejected += aenderungsmarkierungenVerwerfen(e, loeschungen, triggerSet);
            }
            changesRejected += removeTextAndUnregisterStepnumberLinks(loeschungen, doc);
        }
        changeInfo = changeInfo.untrack(triggerSet);
        return changesRejected;
    }

    /** If an image edit area is removed while discarding changes, this text area
     * may be the directly following one in the same edit container and may be
     * merged with another text area directly above the image area. We can detect
     * this situation by this text area being no longer attached to its parent. */
    private boolean areaDetachedByMerge() { return getParent() == null; }

    /** TODO JL: Muss mit {@link ChangemarkDecolorer#decolor(List, ChangeSet)} zusammengelegt werden */
    private int aenderungsmarkierungenVerwerfen(WrappedElement e, List<DeletionRange> loeschungen, ChangeSet triggerSet) {
        int changesRejected = 0;

        WrappedDocument doc = getWrappedDocument();
        if (elementHatAenderungshintergrund(e, triggerSet)) {
            if (!elementHatDurchgestrichenenText(e)) {
                loeschungen.add(new DeletionRange(e.getStartOffset().toModel(), e.getEndOffset().toModel()));
            } else {
                AttributeSet attribute = e.getAttributes();
                MutableAttributeSet entfaerbt = new SimpleAttributeSet();
                entfaerbt.addAttributes(attribute);
                StyleConstants.setBackground(entfaerbt, stepnumberLinkChangedStyleSet(e, triggerSet) ? STEPNUMBER_LINK_COLOR.color : TEXT_BACKGROUND_COLOR_STANDARD);
                StyleConstants.setStrikeThrough(entfaerbt, false);
                doc.setCharacterAttributes(e.getStartOffset(), e.getEndOffset().distance(e.getStartOffset()), entfaerbt, true);
                changesRejected++;
            }
        }
        for (int i = 0; i < e.getElementCount(); i++) {
            changesRejected += aenderungsmarkierungenVerwerfen(e.getElement(i), loeschungen, triggerSet);
        }

        return changesRejected;
    }

    public boolean aenderungsStilGesetzt() {
        StyledEditorKit k = (StyledEditorKit) getEditorKit();
        MutableAttributeSet inputAttributes = k.getInputAttributes();
        Object currentTextDecoration = inputAttributes.getAttribute(CSS.Attribute.TEXT_DECORATION);
        if (currentTextDecoration != null && currentTextDecoration.toString().equals(INDIKATOR_GELOESCHT_MARKIERT)) {
            return false;
        }
        Object currentBackgroundColorValue = inputAttributes.getAttribute(CSS.Attribute.BACKGROUND_COLOR);
        return (currentBackgroundColorValue != null && currentBackgroundColorValue.toString().equalsIgnoreCase(changeset().textHtmlColor()));
    }

    public WrappedPosition getWrappedCaretPosition() {
      return getWrappedDocument().fromUI(getCaretPosition());
    }

    public MarkedCharSequence findMarkups() {
        MarkedCharSequence seq = new MarkedCharSequence();
        WrappedDocument doc = getWrappedDocument();
        for (WrappedPosition p = doc.fromModel(0); p.exists(); p = p.inc()) {
            MarkedChar c = new MarkedChar(doc, p);
            seq.add(c);
        }
        return seq;
    }

    /** When pressing backspace at the very beginning of a text area, we check if this indicates that the
     * edit area should be dissolved in the sense that it is removed and its content is merged with the
     * one of a preceding and / or succeeding edit area. The method returns null if the structure of edit
     * areas didn't change. */
    public EditArea dissolveEditArea() {
        return getParent().tryDissolveEditAreaUDBL(this);
    }

    private int removeTextAndUnregisterStepnumberLinks(List<DeletionRange> loeschungen, WrappedDocument doc) {
        int numRemovals = 0;
        for (int i = 0; i < loeschungen.size(); i++) {
            DeletionRange loeschung = loeschungen.get((loeschungen.size()) - 1 - i);
            try {
                WrappedPosition loeschungVon = doc.fromModel(loeschung.start());
                WrappedPosition loeschungBis = doc.fromModel(loeschung.end());
                removeTextAndUnregisterStepnumberLinks(loeschungVon, loeschungBis);
                numRemovals++;
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return numRemovals;
    }

    private void removeTextAndUnregisterStepnumberLinks(WrappedPosition startOffset, WrappedPosition endOffset) {
        if (startOffset.greater(endOffset)) {
            throw new IllegalArgumentException("StartOffSet is greater than EndOffset - Make sure not to set the length as endOffset");
        }

        WrappedDocument doc = getWrappedDocument();

        for (WrappedPosition currentOffset = startOffset; currentOffset.less(endOffset); ) { // The missing currentOffset++ is intended
            WrappedPosition currentEndOffset = getEndOffsetFromPosition(currentOffset);
            int length = currentEndOffset.distance(currentOffset);
            WrappedElement element = doc.getCharacterElement(currentOffset);

            if (stepnumberLinkStyleSet(element)) {
                String stepnumberLinkID = getStepnumberLinkIDFromElement(currentOffset, currentEndOffset);
                if (!StepnumberLink.isStepnumberLinkDefect(stepnumberLinkID)) {
                    AbstractSchrittView step = editor().findStepByStepID(stepnumberLinkID);
                    step.unregisterStepnumberLink(this);
                    editor().addEdit(new UndoableStepnumberLinkRemoved(step, this));
                }
            }

            currentOffset = currentOffset.inc(length); // Skip already processed positions
        }

        doc.remove(startOffset, endOffset.distance(startOffset));
    }

    public boolean skipToStepnumberLinkStart() {
        WrappedPosition selectionEnd = getWrappedSelectionEnd();
        if (stepnumberLinkStyleSetAt(selectionEnd.dec())) {
            setCaretPosition(getStartOffsetFromPosition(selectionEnd.dec()).unwrap());
            return true;
        }
        return false;
    }

    public WrappedPosition getWrappedSelectionEnd() {
        return getWrappedDocument().fromUI(getSelectionEnd());
    }

    public WrappedPosition getWrappedSelectionStart() {
        return getWrappedDocument().fromUI(getSelectionStart());
    }

    @Override
    public EditContainer getParent() {
        return (EditContainer) super.getParent();
    }

    public void addImage(BufferedImage image) {
        getParent().addImageUDBL(image, this);
    }

    public PlantUmlImageEditArea addPlantUmlImage(String plantUmlSource) {
        return getParent().addPlantUmlImageUDBL(plantUmlSource, this);
    }

    public void addSvgImage(String svgSource) {
        getParent().addSvgImageUDBL(svgSource, this);
    }

    public ClassmanImageEditArea addClassmanImage(String classmanSource) {
        return getParent().addClassmanImageUDBL(classmanSource, this);
    }

    public LinkedClassmanImageEditArea addLinkedClassmanImage(String link, ClassmanLinkResolution resolution) {
        return getParent().addLinkedClassmanImageUDBL(link, resolution, this);
    }

    public EditArea addTable(int columns, int rows) {
        return getParent().addTableUDBL(this, columns, rows);
    }

    public EditArea addTable(TableEditAreaModel_V002 model) {
        return getParent().addTableUDBL(this, model);
    }

    public EditArea toggleListItemUDBL(boolean ordered) {
        // TODO JL: Evt. noch schlauer machen. Toggle von Ordered -> Unordered und umgekehrt
        EditContainer editContainer = getParent();
        if (editContainer.getParent() instanceof UnorderedListItemEditArea) {
            UnorderedListItemEditArea unorderedListItemEditArea = (UnorderedListItemEditArea) editContainer.getParent();
            return unorderedListItemEditArea.getParent().dissolveListItemEditAreaUDBL(unorderedListItemEditArea);
        }
        if (editContainer.getParent() instanceof OrderedListItemEditArea) {
            OrderedListItemEditArea orderedListItemEditArea = (OrderedListItemEditArea) editContainer.getParent();
            return orderedListItemEditArea.getParent().dissolveListItemEditAreaUDBL(orderedListItemEditArea);
        }
        else {
            return getParent().addListItemUDBL(this, ordered);
        }
    }

    @Override
    public TextEditAreaModel_V002 toModel(boolean formatierterText) {
      return changeInfo.isDeleted()
        ? deletionBackup
        : getTextWithMarkups(formatierterText);
    }

    public void skalieren(int prozentNeu, int prozentAktuell) {
        setFont(DEFAULTFONT.deriveFont((float) FONTSIZE * prozentNeu / 100));
    }

    public TextEditArea split(WrappedPosition textPosition) {
        WrappedDocument document = getWrappedDocument();
        if (!textPosition.isLast()) {
            TextEditArea splittedArea = copyArea();
            document.removeFrom(textPosition);
            splittedArea.remove(textPosition.toModel());
            WrappedDocument splittedAreaDoc = splittedArea.getWrappedDocument();
            splittedArea.setCaretPosition(splittedAreaDoc.start().unwrap());
            return splittedArea;
        }
        return null;
    }

    public TextEditArea copyArea() {
        TextEditAreaModel_V002 modelCopy = new TextEditAreaModel_V002(getText(), getPlainText(), new ArrayList<>(), changeInfo);
        MarkedCharSequence marksBackup = findMarkups();
        TextEditArea areaCopy = new TextEditArea(modelCopy, this.getFont());
        List<Markup_V002> recoveredChangemarks = new MarkupRecovery(getWrappedDocument(), marksBackup).recover();
        new MarkupBackgroundStyleInitializer(areaCopy, recoveredChangemarks).styleChangedTextSections();
        return areaCopy;
    }

    public TextEditArea copySection(WrappedPosition fromPosition, WrappedPosition toPosition) {
        TextEditArea selectionArea = copyArea();
        selectionArea.shrink(fromPosition, toPosition);
        return selectionArea.hasContent() ? selectionArea : null;
    }

    public void shrink(WrappedPosition fromPosition, WrappedPosition toPosition) {
        WrappedDocument doc = getWrappedDocument();
        WrappedPosition end = doc.end();
        WrappedPosition start = doc.start();
        int textLength = getWrappedDocument().getLength();
        if (toPosition.less(fromPosition)) {
            remove(doc.start(), textLength);
        }
        else {
            if (end.greater(toPosition)) {
                doc.removeFrom(toPosition.inc());
            }
            if (fromPosition.greater(start)) {
                remove(start, fromPosition.distance(start));
            }
        }
    }

    private boolean hasContent() { return getWrappedDocument().hasContent(); }

    public void remove(int len) { getWrappedDocument().remove(len); }

    public void remove(WrappedPosition offset, int len) { getWrappedDocument().remove(offset, len); }

    @Override
    public TextEditArea asTextArea() {
        return this;
    }

    @Override
    public boolean isTextArea() { return true; }

    @Override
    public AbstractImageEditArea asImageArea() {
        return null;
    }

    public void appendText(TextEditArea trailingText) {
        MarkedCharSequence marksBackup = findMarkups();
        marksBackup.append(trailingText.findMarkups());
        int endOfOldText = getDocument().getLength();
        String oldText = getText();
        String newText =
          oldText
            .replace(HTML_OUTRO, "")
            .replace(BODY_OUTRO, "")
            .replace(HEAD_OUTRO, "")
            .replace(HEAD_INTRO, "")
            .trim()
          + trailingText.getText()
            .replace(HTML_INTRO, "")
            .replace(BODY_INTRO, "")
            .replace(HEAD_OUTRO, "")
            .replace(HEAD_INTRO, "")
            .trim();
        setText(newText);
        List<Markup_V002> recoveredChangemarks = new MarkupRecovery(getWrappedDocument(), marksBackup).recover();
        new MarkupBackgroundStyleInitializer(this, recoveredChangemarks).styleChangedTextSections();
        setCaretPosition(endOfOldText);
    }

    public void addStepnumberLink(AbstractSchrittView referencedStep) {
        EditorI editor = editor();
        try (UndoRecording ur = editor.composeUndo()) {
            String stepnumberText = referencedStep.getNumber().toString();

            WrappedDocument doc = getWrappedDocument();
            WrappedPosition caretPos = getWrappedCaretPosition();

            // Add space between two stepnumberlinks to prevent merging them
            if (stepnumberLinkStyleSetAt(caretPos.dec())) {
                doc.insertString(caretPos, " ", null);
                caretPos = caretPos.inc();
            }

            AttributeSet previousAttribute = doc.getCharacterElement(caretPos).getAttributes();
            MutableAttributeSet stepnumberAttribute = new SimpleAttributeSet(previousAttribute);
            stepnumberAttribute.addAttributes(ChangeSet.STEPNUMBER_LINK_COLOR.background);
            StyleConstants.setBackground(stepnumberAttribute,
                    isTrackingChanges() ? changeset().stepnumberLinkColor() : ChangeSet.STEPNUMBER_LINK_COLOR.color);

            doc.insertString(caretPos, stepnumberText, stepnumberAttribute);

            referencedStep.registerStepnumberLink(this);
            editor.addEdit(new UndoableStepnumberLinkAdded(referencedStep, this));
        }
    }

    private boolean stepnumberLinkNormalStyleSetAt(WrappedPosition position) {
        return stepnumberLinkNormalStyleSet(getWrappedDocument().getCharacterElement(position));
    }

    public boolean stepnumberLinkStyleSetAt(WrappedPosition position) {
        return stepnumberLinkStyleSet(getWrappedDocument().getCharacterElement(position));
    }

    public WrappedPosition getStartOffsetFromPosition(WrappedPosition position) {
        return getWrappedDocument().getCharacterElement(position).getStartOffset();
    }

    public WrappedPosition getEndOffsetFromPosition(WrappedPosition position) {
        return getWrappedDocument().getCharacterElement(position).getEndOffset();
    }

    public boolean isTrackingChanges() {
        return editor().aenderungenVerfolgen() && isEditable();
    }

    /** @return the change set of the first change mark in the text, or null if there is none */
    public ChangeSet firstChangeSet() {
        if (changeInfo.isChange()) {
            return changeInfo.changeSet();
        }
        List<Markup_V002> changeMarkups = findMarkups(FirstChangeOnly);
        if (changeMarkups.isEmpty()) {
            return null;
        }
        return ChangeSet.fromName(changeMarkups.get(0).changeset);
    }

    private void scrollToStepnumber() {
        EditorI editor = editor();

        WrappedDocument doc = getWrappedDocument();
        WrappedElement element = doc.getCharacterElement(getCaretPosition());

        String stepnumberLinkID = getStepnumberLinkIDFromElement(element.getStartOffset(), element.getEndOffset());

        if (StepnumberLink.isStepnumberLinkDefect(stepnumberLinkID)) {
            JOptionPane.showMessageDialog(this,
                    i18n("msg.stepnumberlink.defect.message"),
                    i18n("msg.stepnumberlink.defect.title"), JOptionPane.ERROR_MESSAGE);
            return;
        }
        // The user might not have focussed anything in the current edit container before
        // he clicked on a step link to scroll to another step. So in case he wants to
        // scroll back by CTRL+ALT+Left, we explicitly add current edit area's container
        // to the edit history here.
        editor.appendToEditHistory(this.getParent());
        AbstractSchrittView step = editor.findStepByStepID(stepnumberLinkID);
        step.scrollTo();
    }

    /**
     * Marks a StepnumberLink as defect.
     */
    public void markStepnumberLinkAsDefect(String id) {
        updateStepnumberLink(id,id + StepnumberLink.STEPNUMBER_DEFECT_MARK);
    }

    public void updateStepnumberLink(String oldID, String newID) {
        List<WrappedElement> allLinks = findStepnumberLinks();
        List<WrappedElement> matching = allLinks.stream()
            .filter(e -> oldID.equals(getStepnumberLinkIDFromElement(e)))
            .sorted((a, b) -> b.getStartOffset().toModel() - a.getStartOffset().toModel())
            .collect(Collectors.toList());
        if (matching.isEmpty()) {
            throw new RuntimeException("Could not find old StepnumberLink " + oldID + " in TextArea '" + getPlainText() + "'."
                + " This indicates a missing unregisterStepnumberLink() call.");
        }
        matching.forEach(e -> replaceStepnumberLink(e, oldID, newID));
    }

    /** Replaces the text of a specific steplink element by position, not by text-match.
     *  Used during load-time reconciliation to avoid aliasing when multiple links change numbers. */
    public void replaceStepnumberLinkElement(WrappedElement element, String newID) {
        String currentID = getStepnumberLinkIDFromElement(element);
        replaceStepnumberLink(element, currentID, newID);
    }

    private boolean replaceStepnumberLink(WrappedElement e, String oldID, String newID) {
        WrappedDocument doc = getWrappedDocument();
        if (stepnumberLinkStyleSet(e)) {
            String stepnumberLinkID = getStepnumberLinkIDFromElement(e);
            if (stepnumberLinkID.equals(oldID)) {
                CompoundUndoManager.beginCompoundEdit(doc.getCore());

                AttributeSet previousAttribute = doc.getCharacterElement(e.getStartOffset()).getAttributes();
                doc.remove(e.getStartOffset(), e.getEndOffset().distance(e.getStartOffset()));
                doc.insertString(e.getStartOffset(), newID, previousAttribute);

                CompoundUndoManager.endCompoundEdit(doc.getCore());
                return true;
            }
        }
        for (int i = 0; i < e.getElementCount(); i++) {
            if (replaceStepnumberLink(e.getElement(i), oldID, newID)) {
                return true;
            }
        }
        return false;
    }

    public List<WrappedElement> findStepnumberLinks() {
        List<WrappedElement> stepnumberLinks = new ArrayList<>();
        for (WrappedElement e : getWrappedDocument().getRootElements()) {
            stepnumberLinks.addAll(findStepnumberLinks(e));
        }
        return stepnumberLinks;
    }

    private List<WrappedElement> findStepnumberLinks(WrappedElement e) {
        List<WrappedElement> stepnumberLinks = new ArrayList<>();

        if (stepnumberLinkStyleSet(e)) {
            stepnumberLinks.add(e);
        }
        for (int i = 0; i < e.getElementCount(); i++) {
            stepnumberLinks.addAll(findStepnumberLinks(e.getElement(i)));
        }
        return stepnumberLinks;
    }

    /** @return the IDs of the steps linked in this text, in text order */
    public List<String> stepnumberLinkIDs() {
        return findStepnumberLinks()
            .stream()
            .map(this::getStepnumberLinkIDFromElement)
            .collect(Collectors.toList());
    }

    private String getStepnumberLinkIDFromElement(WrappedElement element) {
        return getStepnumberLinkIDFromElement(element.getStartOffset(), element.getEndOffset());
    }

    public String getStepnumberLinkIDFromElement(WrappedPosition startOffset, WrappedPosition endOffset) {
        return getWrappedDocument().getText(startOffset, endOffset.distance(startOffset));
    }

    @Override public void setEditBackgroundUDBL(Color bg) {
        setBackgroundUDBL(bg);
    }

    @Override
    public void setEditDecorationIndentions(Indentions indentions) {
        Border border = new EmptyBorder(
          indentions.topBorder(),
          indentions.leftBorder(),
          indentions.bottomBorder(),
          indentions.rightBorder());
        setBorder(border);
    }

    @Override
    public boolean enthaelt(InteractiveStepFragment fragment) { return this == fragment; }

    @Override public ChangeInfo getChangeInfo() {
        return changeInfo;
    }

    @Override public void setChangeInfo(ChangeInfo changeInfo) {
      this.changeInfo = changeInfo;
      if (!changeInfo.isDeleted()) {
        deletionBackup = null;
      }
    }

    private void setChangeInfoUDBL(ChangeInfo changeInfo) {
        UDBL.setChangeInfo(this, changeInfo);
    }

    public Shape getShape() {
        return new Shape(this).withText(new FormattedShapeText(this));
    }

    public int getLength() { return getDocument().getLength(); }

    public Integer getFirstLineHeight() {
        try {
            return (int)modelToView2D(1).getHeight();
        }
        catch(BadLocationException blc) {
            return null;
        }
    }

    public WrappedDocument getWrappedDocument() {
        return new WrappedDocument((StyledDocument) getDocument());
    }

    @Override
    public String toString() {
      return StringUtils.abbreviate(getPlainText().replace("\n", " "), 20);
    }

  @Override
  public void accept(DiagramVisitor visitor) throws StopTraversalException { visitor.visitTextArea(this); }

  public CatchUeberschrift containingCatchHeading() {
    return getParent().getContainer(CatchUeberschrift.class);
  }

  public void viewsNachinitialisieren() {
    if (changeInfo.isDeleted()) {
      setGeloeschtMarkiertStilUDBL(changeInfo.changeSet());
    }
  }

}
