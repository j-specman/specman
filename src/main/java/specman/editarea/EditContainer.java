package specman.editarea;

import com.jgoodies.forms.factories.CC;
import com.jgoodies.forms.layout.FormLayout;
import com.jgoodies.forms.layout.RowSpec;
import net.atlanticbb.tantlinger.shef.HTMLEditorPane;
import specman.Aenderungsart;
import specman.ChangeSet;
import specman.EditorI;
import specman.StepNumber;
import specman.TextInit;
import specman.ChangeInfo;
import static specman.ChangeSet.changeset;
import specman.editarea.document.WrappedDocument;
import specman.editarea.document.WrappedPosition;
import specman.editarea.image.AbstractImageEditArea;
import specman.editarea.image.ImageEditArea;
import specman.editarea.image.plantuml.PlantUmlImageEditArea;
import specman.editarea.image.SvgImageEditArea;
import specman.editarea.image.classman.ClassmanImageEditArea;
import specman.editarea.image.classman.LinkedClassmanImageEditArea;
import specman.link.classman.ClassmanLinkResolution;
import specman.metatag.stepnumberlabel.StepnumberLabel;
import specman.metatag.MetaTagPanel;
import specman.metatag.TagMoveDirection;
import specman.metatag.generic.GenericMetaTag;
import specman.metatag.generic.config.MetaTagConfig;
import specman.model.v002.AbstractEditAreaModel_V002;
import specman.model.v002.EditorContentModel_V002;
import specman.model.v002.ImageEditAreaModel_V002;
import specman.model.v002.ClassmanImageEditAreaModel_V002;
import specman.model.v002.LinkedClassmanImageEditAreaModel_V002;
import specman.model.v002.PlantUmlImageEditAreaModel_V002;
import specman.model.v002.SvgImageEditAreaModel_V002;
import specman.model.v002.ListItemEditAreaModel_V002;
import specman.model.v002.TableEditAreaModel_V002;
import specman.model.v002.TextEditAreaModel_V002;
import specman.undo.UndoableListItemDissolved;
import specman.undo.props.UDBL;
import specman.pdf.Shape;
import specman.undo.UndoableEditAreaRemoved;
import specman.undo.UndoableEditAreaAdded;
import specman.undo.manager.UndoRecording;
import specman.view.AbstractSchrittView;
import specman.visitor.DiagramScaler;
import specman.visitor.DiagramVisitor;
import specman.visitor.StopTraversalException;
import specman.visitor.TextAreaCollector;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ComponentListener;
import java.awt.event.FocusListener;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import specman.graphics.Styles;
import static specman.graphics.Styles.BACKGROUND_COLOR_STANDARD;
import static specman.Specman.editor;

/** Zentrales grafisches Containerpanel für einen zusammenhängenden Text mit einem Nummernlabel
 * für Schrittbeschreibungen. Normalerweise besteht diese Beschreibung aus einem einzelnen HTML
 * Text-Editorbereich (siehe Klasse {@link TextEditArea}). Sollen aber in einer Beschreibung auch
 * Bilder oder Tabellen auftauchen, dann werden diese als separate grafische Elemente in den Container
 * aufgenommen. Im Prinzip können Bilder und Tabellen auch in dem HTML enthalten sein (siehe Klasse
 * {@link HTMLEditorPane}), aber das hat einige entscheidende Limitierungen.
 * <ul>
 *   <li>Bilder werden innerhalb des HTMLs von HTMLEditorPane ziemlich pixelig skaliert</li>
 *   <li>Bilder werden im HTML außerdem ausschließlich im Sinne von Referenzen auf separate
 *    Dateien integriert. Die selbstgebaute Komponente {@link ImageEditArea} sorgt für eine schönere
 *    Skalierung und kann die Grafiken auch ins Diagramm <i>eingebettet</i> verwalten, wie man das
 *    von Microsoft Word kennt. Das ist meistens sinnvoller, weil sich ja sonst Inhalte der Beschreibung
 *    verändern können, ohne dass der User an dem Dokument gearbeitet hat.</li>
 *   <li>Tabellen direkt im HTMLEditorPane geben dem User zu wenig Bearbeitungskomfort.</li>
 * </ul>
 * Außerdem lässt der direkte Support von Bildern und Tabellen im HTMLEditorPane keine vernünftige
 * Integration mit dem Änderungsmodus zu, um Veränderungen für den User zu visualisieren. Und
 * schließlich passt das auch nicht mit dem PDF-Export zusammen, der für eine pixelgenaue
 * Platzierung von Texten die Inhalte von Textfeldern Zeile für Zeile rendered. Das hat zur Folge,
 * dass das Textrendering ausschließlich auf Texten operieren kann. Grafische Bestandteile müssen
 * also grundsätzlich separate Bereiche bilden.
 * <p>
 * Der Container kümmert sich auch um die abgesetzte Darstellung von Schritten und um ein damit
 * zusammenhängendes ärgerliches Grafikproblem in Swing:
 * Wenn sich ein Textfeld im Randbereich eines Schritts mit abgerundeten Ecken befinden, dann
 * muss es ein wenig eingerückt werden, damit der editierbare Bereich nicht unter der Abrundung
 * liegt. Das würde man normalerweise mit einer Border oder einem Margin für das Textfeld lösen.
 * Leider entsteht dann aber eine Unschönheit: sobald man das Textfeld anklickt und darin editiert,
 * legt Swing das Feld samt seiner Umrandung zeitweise in den Vordergrund. Die Abrundung wird also
 * für die Dauer des Editierens mit der Hintergrundfarbe der Border überdeckt. Die Klasse hier
 * löst dieses Problem. Sie ist selbst ein Panel, in dem das Textfeld über ein FormLayout auf
 * Abstand zum Rand gehalten wird. Auf diese Weise tritt der Effekt nicht auf.
 * <p>
 * Mit dem gleichen Kniff löst die Klasse das Problem, wenn sich das Textfeld am oberen oder unteren
 * Rand einer abgerundeten Umrahmung befindet. Die Rahmenlinie wird nämlich mit Antialiazing gezeichnet
 * (siehe Klasse {@link specman.view.RoundedBorderDecorator}, was zu einem leichten "Verschwimmen" der
 * Horizontallinien führt. In dem Fall muss das äußerste Pixel des oberen bzw. unteren Randabstands
 * des Textfeldes von dem Abstandspanel hier kommen und nicht von einer Border, weil sonst die Rahmenlinien
 * während des Editierens leicht angeknabbert aussehen.
 * <p>
 * Kann man dann nicht <i>alles</i> über die Klasse hier machen, statt dem Textfeld überhaupt noch
 * eine Border zu geben? Leider Nein, denn das Textfeld besitzt ja auch noch sein Schrittnummer-Label,
 * und dieses muss am Rand seiner eigenen Border platziert werden, um bündig mit den umgebenden
 * Rahmenlinien des Schrittes platziert zu werden, zu dem das Textfeld gehört. Wir müssen also
 * situationsbedingt beide Techniken mischen.
 */
public class EditContainer extends JPanel {
	private final static RowSpec EDITAREA_LAYOUT_ROWSPEC = RowSpec.decode("fill:pref");
	// Row 2 reserved for the meta-label header strip (step number et al.), always present but
	// only given actual height (scaled with zoom, see updateMetaLabelStripHeight()) when this
	// container has a step number. The overlay panel spans this strip plus the first edit area's
	// row, so the label starts in the strip and overlaps down into the text below it.
	private static final int META_STRIP_PANEL_HEIGHT = 5;

	// ACHTUNG: Das ist hier noch auf halbem Wege. Später wird es eine Liste von EditAreas geben
	private final List<EditArea> editAreas = new ArrayList<>();
	private final List<FocusListener> editAreasFocusListeners = new ArrayList<>();
	private final List<ComponentListener> editAreasComponentListeners = new ArrayList<>();
	private final StepnumberLabel schrittNummer;
	private final MetaTagPanel metaPanel = new MetaTagPanel();
	private FormLayout layout;
	private Indentions indentions;

	public EditContainer(TextEditArea initialContent, StepNumber stepNumber) {
		this(new EditorContentModel_V002(), stepNumber);
		addEditArea(initialContent, 0);
    DiagramScaler.scale(this::traverse, editor().getZoomFactor(), 0);
	}

	public EditContainer(EditorContentModel_V002 initialContent, StepNumber stepNumber) {
		if (stepNumber != null) {
			schrittNummer = new StepnumberLabel(stepNumber);
			setEnabled(false);
		} else {
			schrittNummer = null;
		}

		initLayoutAndEditAreas(initialContent);
		updateDecorationIndentions(new Indentions());

		DiagramScaler.scale(this::traverse, editor().getZoomFactor(), 0);

		addEditAreasFocusListener(editor());
	}

	private void initLayout() {
		layout = new FormLayout("0px,10px:grow,0px", "0px,0px,0px");
		setLayout(layout);
	}

	private void initLayoutAndEditAreas(EditorContentModel_V002 content) {
		editAreas.stream().forEach(ea -> remove(ea.asComponent()));
		editAreas.clear();
		initLayout();
		int index = 0;
		for (AbstractEditAreaModel_V002 editAreaModel : content.areas) {
			EditArea editArea;
			if (editAreaModel instanceof TextEditAreaModel_V002) {
				editArea = new TextEditArea((TextEditAreaModel_V002) editAreaModel, Styles.DEFAULTFONT);
			}
			else if (editAreaModel instanceof ImageEditAreaModel_V002) {
				editArea = new ImageEditArea((ImageEditAreaModel_V002) editAreaModel);
			}
			else if (editAreaModel instanceof PlantUmlImageEditAreaModel_V002) {
				editArea = new PlantUmlImageEditArea((PlantUmlImageEditAreaModel_V002) editAreaModel);
			}
			else if (editAreaModel instanceof SvgImageEditAreaModel_V002) {
				editArea = new SvgImageEditArea((SvgImageEditAreaModel_V002) editAreaModel);
			}
			else if (editAreaModel instanceof ClassmanImageEditAreaModel_V002) {
				editArea = new ClassmanImageEditArea((ClassmanImageEditAreaModel_V002) editAreaModel);
			}
			else if (editAreaModel instanceof LinkedClassmanImageEditAreaModel_V002) {
				editArea = new LinkedClassmanImageEditArea((LinkedClassmanImageEditAreaModel_V002) editAreaModel);
			}
			else if (editAreaModel instanceof TableEditAreaModel_V002) {
				editArea = new TableEditArea((TableEditAreaModel_V002) editAreaModel);
			}
			else if (editAreaModel instanceof ListItemEditAreaModel_V002) {
				ListItemEditAreaModel_V002 listItem = (ListItemEditAreaModel_V002) editAreaModel;
				editArea = listItem.ordered
					? new OrderedListItemEditArea(listItem)
					: new UnorderedListItemEditArea(listItem);
			}
			else {
				throw new RuntimeException("Unknown V002 edit area type: " + editAreaModel);
			}
			addEditArea(editArea, index++);
		}
		if (schrittNummer != null) {
			if (editAreas.isEmpty()) {
				System.err.println("Can't set step number in " + schrittNummer);
			}
			else {
				// The metaPanel spans row 2 - the header strip - and row 3 - the first edit area's row.
				// This causes the label to start in the header strip and overlap down into the first edit
				// area, which is what we want to avoid too much height loss. Text edit areas have plenty of
				// unused top margin, so the label doesn't overlap the text itself.
				metaPanel.add(schrittNummer);
				add(metaPanel, CC.xywh(2, 2, 1, 2, CC.FILL, CC.FILL), 0);
					// getBackground() is overridden below to mirror the first edit area's own (changeset-
					// derived) background, since this container's own background field is otherwise never
					// explicitly set at construction - but metaPanel.setBackground() (which KlappButton reads
					// via its parent) is only kept in sync from the *setter* override, which nothing calls at
					// construction time. Push the already-correct getBackground() value into metaPanel
					// directly here, without going through the full setBackground(Color) override, which
					// would also force every edit area to this single color - only metaPanel needs updating,
					// not the (possibly per-area-varied) edit areas themselves.
					metaPanel.setBackground(getBackground());
			}
		}
		DiagramScaler.scale(this::traverse, editor().getZoomFactor(), 0);
	}

	public EditContainer() {
		this(EditorContentModel_V002.empty(), null);
	}

	public EditContainer(ChangeInfo changeInfo) {
		this(new EditorContentModel_V002("", changeInfo), null);
	}

	/** Entfernt im Rahmen der Übernahme oder Rücknahme von Änderungen alle Einfärbungen,
	 * die im Änderungsmodus entstanden und nicht <i>inhaltlicher</i> Natur sind.
	 * <ul>
	 *   <li>Wurde ein Edit Container im Änderungsmodus hinzugefügt, verschoben oder gelöscht,
	 *   hat er einen hellgelben Hintergrund bekommen, der jetzt wieder auf weis geändert werden
	 *   muss</li>
	 *   <li>In einem {@link EditContainer} eines gelöschten Schritts wurde die Schrift
	 *   im Änderungsmodus auf grau mit schwarzem Hintergrund gesetzt, was im Falle einer
	 *   Rücknahme der Löschung wieder geändert werden muss.</li>
	 *   <li>Letzteres gilt auch für eine etwaige, Im {@link EditContainer} enthaltene
	 *   Schrittnummer.</li>
	 * </ul>
	 * Einfärbungen für <i>inhaltliche</i> Änderungen spielen hier keine Rolle. Diese werden
	 * bereits <i>vor</i> dem Aufruf der Methode hier über {@link #aenderungenUebernehmen}
	 * bzw. {@link #aenderungenVerwerfen()} behandelt. */
	public void aenderungsmarkierungenEntfernen(StepNumber id) {
		editAreas.forEach(EditArea::aenderungsmarkierungenEntfernen);
		setBackground(BACKGROUND_COLOR_STANDARD);
		if (schrittNummer != null) {
			schrittNummer.setStandardStyle(id);
		}
	}

	public void setZielschrittStilUDBL(StepNumber quellschrittId, ChangeSet changeSet) {
		schrittNummer.setTargetStyleUDBL(quellschrittId, changeSet);
	}

	public void setQuellStil(StepNumber zielschrittID, ChangeSet changeSet) {
		editAreas.forEach(ea -> ea.setQuellStil(changeSet));
		setBackground(changeSet.panelColor());
		schrittNummer.setSourceStyle(zielschrittID);
	}

	public void setGeloeschtMarkiertStilUDBL(StepNumber id, ChangeSet changeSet) {
		setBackgroundUDBL(changeSet.panelColor());
		modifyableEditAreas().forEach(ea -> ea.setGeloeschtMarkiertStilUDBL(changeSet));
		if (schrittNummer != null) {
			schrittNummer.setDeletedStyleUDBL(id);
		}
	}

	public void setId(StepNumber id) {
		schrittNummer.setStepNumber(id);
	}

	public EditorContentModel_V002 editorContent2Model(boolean formatierterText) {
		List<AbstractEditAreaModel_V002> areaModels = editAreas.stream().map(ea -> ea.toModel(formatierterText)).collect(Collectors.toList());
		return new EditorContentModel_V002(areaModels);
	}

	/** The visible text of all edit areas, each of them starting in a line of its own. */
	public String getPlainText() {
		return editAreas.stream()
			.map(EditArea::getPlainText)
			.filter(plainText -> !plainText.isEmpty())
			.collect(Collectors.joining("\n"));
	}

	public void updateBounds() {
		int maxEditWidth = getMaxEditAreasWidth();
		// The method may be triggered by component resizing events which in certain
		// constellations may find all edit areas having size 0. In these situations
		// we completely omit any size recalculations which otherwize would cause
		// the containers and/or step number label to disappear. We rely on that there
		// will follow additional calls with reasonable initialized components sizes.
		if (maxEditWidth > 0) {
			metaPanel.updateBounds(maxEditWidth, indentions);
		}
	}

	private int getMaxEditAreasWidth() {
		int maxWidth = 0;
		for (EditArea area: editAreas) {
			maxWidth = Math.max(maxWidth, area.getWidth());
		}
		return maxWidth;
	}

	public void skalieren(int prozentNeu, int prozentAktuell) {
		if (schrittNummer != null) {
			schrittNummer.applyZoom(prozentNeu);
		}
		updateMetaPanelHeight(prozentNeu);
		if (indentions != null) {
			updateDecorationIndentions(indentions);
		}
	}

	private void updateMetaPanelHeight(int zoomPercent) {
		int height = schrittNummer != null ? (META_STRIP_PANEL_HEIGHT * zoomPercent) / 100 : 0;
		layout.setRowSpec(2, RowSpec.decode(height + "px"));
	}

	public static EditorContentModel_V002 right(String messageKey, Object... args) {
		return TextInit.initialtextAligned("right", messageKey, args);
	}

	public static EditorContentModel_V002 center(String messageKey, Object... args) {
		return TextInit.initialtextAligned("center", messageKey, args);
	}

	// KlappButton lives in metaPanel too, to the left of the step number - metaPanel's
	// contains() override keeps it mouse-transparent everywhere except its children's actual
	// bounds, so KlappButton's own MouseMotionListener (registered on this parent for its
	// hover-to-reveal behaviour, see KlappButton's constructor) doesn't block clicks elsewhere.
	public Container getKlappButtonParent() { return metaPanel; }

	public void addEditAreasFocusListener(FocusListener focusListener) {
		editAreasFocusListeners.add(focusListener);
		editAreas.forEach(ea -> ea.addFocusListener(focusListener));
	}

	@Override
	public boolean isOptimizedDrawingEnabled() {
		// metaPanel overlaps the first edit area - without this override Swing assumes
		// siblings never overlap and the edit area's own repaints (caret blink, typing) would
		// paint over the label instead of under it.
		return false;
	}

	@Override
	public void setOpaque(boolean isOpaque) {
		super.setOpaque(isOpaque);
		// Null-Check ist notwendig, weil javax.swing.LookAndFeel bereits
		// im Konstruktor einen Aufruf von setBackground vornimmt.
		if (editAreas != null) {
			editAreas.forEach(ea -> ea.setOpaque(isOpaque));
		}
	}

	@Override
	public Color getBackground() {
		// Null and size check as javax.swing.LookAndFeel calls the method already in the constructor.
		// isBackgroundSet() instead of a null check of getBackground(): If the first edit area has no background of its
		// own, Component.getBackground() asks its parent, which is this container - endless recursion.
		if (editAreas != null
			&& editAreas.size() > 0
			&& editAreas.get(0).isBackgroundSet()) {
			return editAreas.get(0).getBackground();
		}
		return super.getBackground();
	}

	@Override
	public void setBackground(Color bg) {
		super.setBackground(bg);
		if (editAreas != null) {
			editAreas.forEach(ea -> ea.setEditBackgroundUDBL(bg));
			// Keeps KlappButton's hintergrundfarbeVonParentUebernehmen() (it reads its parent's
			// background, and its parent is metaPanel since the button moved there) in sync with
			// the step's actual background, even though metaPanel itself stays non-opaque/invisible.
			metaPanel.setBackground(bg);
		}
	}

	public void updateDecorationIndentions(Indentions indentions) {
		this.indentions = indentions.withIndividuals(this.indentions);

		layout.setRowSpec(1, indentions.topInset());
		layout.setRowSpec(editAreas.size()+3, indentions.bottomInset());
		layout.setColumnSpec(1, indentions.leftInset());
		layout.setColumnSpec(3, indentions.rightInset());

		if (schrittNummer != null) {
			// See updateBounds(): the border of an "abgesetzte" step paints over the topmost rows
			// of the label, which the label has to know to keep its text out of them.
			schrittNummer.setOverdrawnTopRows(this.indentions.top ? MetaTagPanel.BORDER_OVERDRAW_COMPENSATION : 0);
		}

		// TODO JL: Das ist hier noch nicht sauber. Der oberste und unterste Editbereich haben
		//  unterschiedliche Top- und Bottom-Insets
		editAreas.forEach(ea -> ea.setEditDecorationIndentions(this.indentions));
	}

	public Rectangle getStepNumberBounds() { return schrittNummer.getBounds(); }

	public boolean isStepNumber(StepnumberLabel label) { return schrittNummer != null && schrittNummer == label; }

	/** Appends the tag. @return the index it got */
	public int addTag(GenericMetaTag tag) {
		int index = metaPanel.addTag(tag);
		updateBounds();
		return index;
	}

	public void addTag(GenericMetaTag tag, int index) {
		metaPanel.addTag(tag, index);
		updateBounds();
	}

	/** @return the index the tag had */
	public int removeTag(GenericMetaTag tag) {
		int index = metaPanel.removeTag(tag);
		updateBounds();
		return index;
	}

	public boolean allowsTagMove(GenericMetaTag tag, TagMoveDirection direction) { return metaPanel.allowsTagMove(tag, direction); }

	public void moveTag(GenericMetaTag tag, TagMoveDirection direction) { metaPanel.moveTag(tag, direction); }

	public boolean hasTag(MetaTagConfig config) { return metaPanel.hasTag(config); }

	public List<GenericMetaTag> getTags() { return metaPanel.getTags(); }

	public void resyncStepnumberAsTargetUDBL(StepNumber quellschrittId) { schrittNummer.resyncSourceSuffixUDBL(quellschrittId); }
	public void resyncStepnumberAsSourceUDBL(StepNumber zielschrittID) { schrittNummer.resyncTargetSuffixUDBL(zielschrittID); }

	/** Required for iterations that may modify the list of edit areas. Working directly on the
	 * list whould cause concurrent operation exceptions in these cases. The usage of this method
	 * is sometimes unintuitive. E.g. removing change marks actually may cause an {@link ImageEditArea}
	 * to be removed from the list. */
	private List<EditArea> modifyableEditAreas() { return new ArrayList<>(editAreas); }

	public int aenderungenUebernehmen() {
        return modifyableEditAreas().stream().mapToInt(EditArea::aenderungenUebernehmen).sum();
	}

	public int aenderungenVerwerfen() {
		int changes = modifyableEditAreas().stream().mapToInt(EditArea::aenderungenVerwerfen).sum();
		if (changes != 0) {
			// This second phase is required for the case that discarding changes caused the removal
			// of edit areas which and in turn may cause the merge of text edit areas. In this case
			// the text from the trailing text area may still have change marks which are removed
			// by this second run.
			changes += aenderungenVerwerfen();
		}
		return changes;
	}

	public boolean enthaelt(InteractiveStepFragment fragment) {
		return editAreas.stream().anyMatch(ea -> ea.enthaelt(fragment))
			|| metaPanel.contains(fragment);
	}

	public InteractiveStepFragment asInteractiveFragment() { return editAreas.get(0); }

	public EditArea addTableUDBL(TextEditArea initiatingTextArea, int columns, int rows) {
		TableEditArea tableEditArea = new TableEditArea(columns, rows, TextInit.initialChangeInfo());
		return addTableUDBL(initiatingTextArea, tableEditArea, false);
	}

	/** Inserts a table pasted from the clipboard (already a fully built model, e.g. with
	 * pre-existing cell content and change markings) at the initiating text area's caret
	 * position - the pasted counterpart to the columns/rows overload above, which always
	 * creates a fresh blank table instead. */
	public EditArea addTableUDBL(TextEditArea initiatingTextArea, TableEditAreaModel_V002 model) {
		TableEditArea tableEditArea = new TableEditArea(model);
		return addTableUDBL(initiatingTextArea, tableEditArea, true);
	}

	/** Shared insertion logic for both addTableUDBL overloads above: splits the initiating text
	 * area at the caret and inserts the already-constructed table in between. refreshDiagram is
	 * only needed for the pasted-model case, where the table may bring sizeable pre-existing
	 * content that affects diagram layout - a freshly created blank table never does. */
	private EditArea addTableUDBL(TextEditArea initiatingTextArea, TableEditArea tableEditArea, boolean refreshDiagram) {
		EditorI editor = editor();
		try (UndoRecording ur = editor.composeUndo()) {
			int initiatingTextAreaIndex = indexOf(initiatingTextArea);
			WrappedPosition initiatingCaretPosition = initiatingTextArea.getWrappedCaretPosition();
			addEditArea(tableEditArea, initiatingTextAreaIndex+1);
			TextEditArea cutOffTextArea = initiatingTextArea.split(initiatingCaretPosition);
			if (cutOffTextArea != null) {
				addEditArea(cutOffTextArea, initiatingTextAreaIndex+2);
			}
			editor.addEdit(new UndoableEditAreaAdded(this, initiatingTextArea, tableEditArea, cutOffTextArea));
			if (refreshDiagram) {
				editor.diagrammAktualisieren(initiatingTextArea);
			}
		}
		updateBounds();
		return tableEditArea;
	}


	public void addImageUDBL(BufferedImage image, TextEditArea initiatingTextArea) {
		addImageAreaUDBL(new ImageEditArea(image, TextInit.initialChangeInfo()), initiatingTextArea);
	}

	public PlantUmlImageEditArea addPlantUmlImageUDBL(String plantUmlSource, TextEditArea initiatingTextArea) {
		PlantUmlImageEditArea diagram = new PlantUmlImageEditArea(plantUmlSource, TextInit.initialChangeInfo());
		addImageAreaUDBL(diagram, initiatingTextArea);
		return diagram;
	}

	public void addSvgImageUDBL(String svgSource, TextEditArea initiatingTextArea) {
		addImageAreaUDBL(new SvgImageEditArea(svgSource, TextInit.initialChangeInfo()), initiatingTextArea);
	}

	public ClassmanImageEditArea addClassmanImageUDBL(String classmanSource, TextEditArea initiatingTextArea) {
		ClassmanImageEditArea diagram = new ClassmanImageEditArea(classmanSource, TextInit.initialChangeInfo());
		addImageAreaUDBL(diagram, initiatingTextArea);
		return diagram;
	}

	public LinkedClassmanImageEditArea addLinkedClassmanImageUDBL(String link, ClassmanLinkResolution resolution,
	                                                              TextEditArea initiatingTextArea) {
		LinkedClassmanImageEditArea diagram =
			new LinkedClassmanImageEditArea(link, resolution, TextInit.initialChangeInfo());
		addImageAreaUDBL(diagram, initiatingTextArea);
		return diagram;
	}

	private void addImageAreaUDBL(AbstractImageEditArea imageEditArea, TextEditArea initiatingTextArea) {
		EditorI editor = editor();
		try (UndoRecording ur = editor.composeUndo()) {
			int initiatingTextAreaIndex = indexOf(initiatingTextArea);
			WrappedPosition initiatingCaretPosition = initiatingTextArea.getWrappedCaretPosition();
			addEditArea(imageEditArea, initiatingTextAreaIndex+1);
			TextEditArea cutOffTextArea = initiatingTextArea.split(initiatingCaretPosition);
			if (cutOffTextArea != null) {
				addEditArea(cutOffTextArea, initiatingTextAreaIndex+2);
			}
			editor.addEdit(new UndoableEditAreaAdded(this, initiatingTextArea, imageEditArea, cutOffTextArea));
			editor.diagrammAktualisieren(initiatingTextArea);
		}
		updateBounds();
	}

	public EditArea addListItemUDBL(TextEditArea initiatingTextArea, boolean ordered) {
		EditorI editor = editor();
		AbstractListItemEditArea liEditArea;
		try (UndoRecording ur = editor.composeUndo()) {
			int initiatingTextAreaIndex = indexOf(initiatingTextArea);
			ParagraphCutter cutter = new ParagraphCutter().cutAtCaret(initiatingTextArea);
			liEditArea = ordered
				? new OrderedListItemEditArea(cutter.caretTextArea(), TextInit.initialChangeInfo())
				: new UnorderedListItemEditArea(cutter.caretTextArea(), TextInit.initialChangeInfo());
			addEditArea(liEditArea, initiatingTextAreaIndex+1);
			editor.addEdit(new UndoableEditAreaAdded(this, initiatingTextArea, liEditArea, null));
			if (cutter.trailingTextArea() != null) {
				addEditArea(cutter.trailingTextArea(), initiatingTextAreaIndex+2);
				editor.addEdit(new UndoableEditAreaAdded(this, initiatingTextArea, cutter.trailingTextArea(), null));
			}
		}
		updateBounds();
		return liEditArea;
	}

	public void addListItem(AbstractListItemEditArea initiatingListItemEditArea, AbstractListItemEditArea splitListItemEditArea) {
		int initiatingIndex = indexOf(initiatingListItemEditArea);
		addEditArea(splitListItemEditArea, initiatingIndex+1);
	}

	/** Adds an empty text area directly behind the passed edit area and gives it the focus. */
	public TextEditArea addTextEditAreaUDBL(EditArea initiatingEditArea) {
		EditorI editor = editor();
		try (UndoRecording ur = editor.composeUndo()) {
			int initiatingIndex = indexOf(initiatingEditArea);
			TextEditArea newEditArea = new TextEditArea(new TextEditAreaModel_V002("", "", new ArrayList<>(), TextInit.initialChangeInfo()), getFont());
			addEditArea(newEditArea, initiatingIndex+1);
			editor.addEdit(new UndoableEditAreaAdded(this, initiatingEditArea, newEditArea, null));
			editor.diagrammAktualisieren(newEditArea);
			return newEditArea;
		}
	}

	/** The edit area directly behind the passed one, null if it is the last one. */
	public EditArea getEditAreaAfter(EditArea editArea) {
		int followerIndex = indexOf(editArea) + 1;
		return followerIndex < editAreas.size() ? editAreas.get(followerIndex) : null;
	}

	public void appendTextEditArea(TextEditArea area) {
		addEditArea(area, editAreas.size());
	}

	private void addEditArea(EditArea editArea, int index) {
		editAreasFocusListeners.forEach(fl -> editArea.asComponent().addFocusListener(fl));
		editAreasComponentListeners.forEach(cl -> editArea.asComponent().addComponentListener(cl));
		editAreas.add(index, editArea);
		layout.setRowSpec(index+3, EDITAREA_LAYOUT_ROWSPEC);
		add(editArea.asComponent(), CC.xy(2, index+3));
		for (int followerIndex = index+1; followerIndex < editAreas.size(); followerIndex++) {
			EditArea followerArea = editAreas.get(followerIndex);
			layout.setRowSpec(followerIndex+3, EDITAREA_LAYOUT_ROWSPEC);
			layout.setConstraints(followerArea.asComponent(), CC.xy(2, followerIndex + 3));
		}
		layout.appendRow(RowSpec.decode("0px"));
	}

	public void removeEditAreaUDBL(EditArea editarea) {
		EditorI editor = editor();
		try (UndoRecording ur = editor.composeUndo()) {
			TextEditArea leadingTextArea = null;
			TextEditArea trailingTextArea = null;
			EditArea precedingArea = null;
			int editAreaIndex = removeEditAreaComponent(editarea);
			if (editAreaIndex > 0) {
				precedingArea = editAreas.get(editAreaIndex-1);
				leadingTextArea = precedingArea.asTextArea();
				if (editAreas.size() > editAreaIndex) {
					trailingTextArea = editAreas.get(editAreaIndex).asTextArea();
					if (leadingTextArea != null && trailingTextArea != null) {
						removeEditAreaComponent(trailingTextArea);
						leadingTextArea.appendText(trailingTextArea);
						leadingTextArea.requestFocus();
					}
				}
			}
			editor.addEdit(new UndoableEditAreaRemoved(this, precedingArea, editarea, trailingTextArea));
		}
		updateBounds();
	}

	@Override
	public void requestFocus() {
		EditArea firstArea = getFirstEditArea();
		if (firstArea != null) {
			firstArea.requestFocus();
		}
		else {
			super.requestFocus();
		}
	}

	public void removeEditAreaByUndoRedo(EditArea editArea, TextEditArea cutOffTextArea) {
		try (UndoRecording ur = editor().pauseUndo()) {
			removeEditAreaComponent(editArea);
			if (cutOffTextArea != null) {
				removeEditAreaComponent(cutOffTextArea);
			}
		}
		updateBounds();
	}

	int removeEditAreaComponent(EditArea area) {
		int index = indexOf(area);
		editAreas.remove(area);
		remove(area.asComponent());
		for (int followerIndex = index; followerIndex < editAreas.size(); followerIndex++) {
			EditArea followerArea = editAreas.get(followerIndex);
			layout.setConstraints(followerArea.asComponent(), CC.xy(2, followerIndex + 3));
		}
		layout.removeRow(editAreas.size()+4);
		return index;
	}

	public void setEditorContent(EditorContentModel_V002 content) {
		initLayoutAndEditAreas(content);
	}

	public void addEditComponentListener(ComponentListener componentListener) {
		editAreasComponentListeners.add(componentListener);
		editAreas.forEach(ea -> addComponentListener(componentListener));
	}

	public specman.pdf.Shape getShape() {
		Shape shape = new Shape(this);
		editAreas.forEach(ea -> shape.add(ea.getShape()));
		if (schrittNummer != null) {
			// schrittNummer's real Swing parent is metaPanel, a sibling of the edit areas
			// (not nested inside the first one) - its shape must nest the same way, via a shape
			// for metaPanel itself, or its position would be off by metaPanel's own
			// offset within EditContainer (most visibly the header strip height from step 2).
			// Using new Shape(metaPanel) (the Component-based constructor) would also make this
			// a hasForm()==true rectangle filled with metaPanel's own background - PDFRenderer
			// draws subshapes of this very shape list in order, so that fill would be painted
			// *after* (on top of) the first edit area's own shape above, since metaPanel visually
			// overlaps down into that edit area's row. metaPanel is only ever meant to establish
			// a coordinate offset here, not to paint anything itself (it's non-opaque on screen
			// too) - a position-only Shape(int,int) has no form, so nothing gets filled/painted.
			Shape metaShape = new Shape(metaPanel.getX(), metaPanel.getY()).add(schrittNummer.getShape());
			metaPanel.getTags().forEach(tag -> metaShape.add(tag.getShape()));
			shape.add(metaShape);
		}
		return shape;
	}

	public void setBackgroundUDBL(Color bg) {
		UDBL.setBackgroundUDBL(this, bg);
		if (editAreas != null) {
			editAreas.forEach(ea -> ea.setEditBackgroundUDBL(bg));
			metaPanel.setBackground(bg);
		}
	}

	public boolean isMarkedAs(Aenderungsart aenderungsart) {
		return editAreas.stream().allMatch(ea -> {
			ChangeInfo ci = ea.getChangeInfo();
			return ci.art() == aenderungsart && ci.changeSet() == changeset();
		});
	}

	/** Whether all areas are marked as deleted, no matter by which change set. */
	public boolean isMarkedAsDeleted() {
		return editAreas.stream().allMatch(ea -> ea.getChangeInfo().isDeleted());
	}

	public void traverse(DiagramVisitor visitor) {
		DiagramVisitor.traverse(() -> accept(visitor));
	}

	public void accept(DiagramVisitor visitor) throws StopTraversalException {
		if (!DiagramVisitor.mayDescend(() -> visitor.visitEditContainer(this))) {
			return;
		}
		for (EditArea<?> editArea : editAreas) {
			editArea.accept(visitor);
		}
	}

	public int indexOf(EditArea initiatingEditArea) {
		return editAreas.indexOf(initiatingEditArea);
	}

	public List<EditArea> removeEditAreaComponents(int fromIndex) {
		List<EditArea> removedAreas = new ArrayList<>();
		while(editAreas.size() > fromIndex) {
			EditArea area = editAreas.get(fromIndex);
			removeEditAreaComponent(area);
			removedAreas.add(area);
		}
		return removedAreas;
	}

	public void addEditAreas(List<EditArea> areas) {
		int addIndex = editAreas.size();
		for(EditArea area: areas) {
			addEditArea(area, addIndex++);
		}
	}

	public Integer getFirstLineHeight() {
		TextEditArea firstArea = editAreas.get(0).asTextArea();
		return firstArea.getFirstLineHeight();
	}

	public int getItemNumber(OrderedListItemEditArea item) {
		int itemIndex = indexOf(item);
		int itemNumber = 1;
		while(editAreas.get(itemIndex-itemNumber).isOrderedListItemArea()) {
			itemNumber++;
		}
		return itemNumber;
	}

	private boolean hasAreas() { return editAreas != null && !editAreas.isEmpty(); }

	public int getBaseline() {
		FontMetrics metrics = getFontMetrics(getFont());
		return metrics.getHeight() - metrics.getDescent() + getTopMargin();
	}

	@Override
	public Font getFont() { return hasAreas() ? getFirstEditArea().asComponent().getFont() : super.getFont(); }

	public int getTopMargin() {
		return hasAreas() ? getFirstEditArea().asTextArea().getMargin().top : 0;
	}

	public EditArea getFirstEditArea() {
		return getEditAreaAt(0);
	}

	public EditArea getLastEditArea() {
		return hasAreas() ? editAreas.get(editAreas.size()-1) : null;
	}

	public EditArea getEditAreaAt(int index) {
		return hasAreas() ? editAreas.get(index) : null;
	}

	public void addEditAreaByUndoRedo(EditArea initiatingTextArea, EditArea imageEditArea, TextEditArea cutOffTextArea) {
		try (UndoRecording ur = editor().pauseUndo()) {
			int initiatingTextAreaIndex = indexOf(initiatingTextArea);
			addEditArea(imageEditArea, initiatingTextAreaIndex+1);
			if (cutOffTextArea != null) {
				addEditArea(cutOffTextArea, initiatingTextAreaIndex+2);
			}
		}
		updateBounds();
	}

	public void mergeListItemAreasByUndoRedo(AbstractListItemEditArea initiatingArea, AbstractListItemEditArea splitArea) {
		try (UndoRecording ur = editor().pauseUndo()) {
			// The very first edit content in the split list item is ignored. It was created by
			// splitting the last text area of the initiating list item which is already restored
			// by undo of its text modification.
			List<EditArea> areasToMerge = splitArea.content.removeEditAreaComponents(1);
			initiatingArea.content.addEditAreas(areasToMerge);
			initiatingArea.getParent().removeEditAreaByUndoRedo(splitArea, null);
		}
		updateBounds();
	}

	public EditArea tryDissolveEditAreaUDBL(TextEditArea initiatingTextEditArea) {
		if (isRemovableEmptyText(initiatingTextEditArea)) {
			return removeEmptyTextUDBL(initiatingTextEditArea);
		}
		// The text is the leading one in a list item
		if (getParent() instanceof AbstractListItemEditArea) {
			// Dissolve the list item by merging its content into the upper edit container
			AbstractListItemEditArea liEditArea = (AbstractListItemEditArea)getParent();
			EditArea lastLiftUp = liEditArea.getParent().dissolveListItemEditAreaUDBL(liEditArea);
			editor().diagrammAktualisieren(lastLiftUp);
      return lastLiftUp;
		}
		// The preceeding edit area is a list item
		else {
			int areaIndex = indexOf(initiatingTextEditArea);
			if (areaIndex > 0) {
				EditArea preceedingArea = editAreas.get(areaIndex-1);
				if (preceedingArea.isListItemArea()) {
					TextEditArea nextToFocus = mergeTextIntoListItem(preceedingArea.asListItemArea(), initiatingTextEditArea);
					editor().diagrammAktualisieren(nextToFocus);
          return nextToFocus;
				}
			}
		}
    return null;
	}

	/** The first text of a container is mandatory, any later text without content only exists as a place to type. */
	private boolean isRemovableEmptyText(TextEditArea text) {
		return indexOf(text) > 0 && text.getPlainText().isEmpty();
	}

	/** Removes the empty text and moves the caret to the very end of the area above it, which is what the user
	 * would expect from BACKSPACE: for a table this is its last cell. @return the area which got the focus. */
	private EditArea removeEmptyTextUDBL(TextEditArea emptyText) {
		EditArea precedingArea = editAreas.get(indexOf(emptyText) - 1);
		EditArea focusTarget = precedingArea.getInnermostLastArea();
		if (focusTarget.isTextArea()) {
			TextEditArea targetText = focusTarget.asTextArea();
			targetText.setCaretPosition(targetText.getWrappedDocument().end().unwrap());
		}
		editor().focus(focusTarget);
		removeEditAreaUDBL(emptyText);
		editor().diagrammAktualisieren(focusTarget);
		return focusTarget;
	}

	private TextEditArea mergeTextIntoListItem(AbstractListItemEditArea target, TextEditArea initiatingTextEditArea) {
		EditorI editor = editor();
		try (UndoRecording ur = editor.composeUndo()) {
			TextEditArea nextToFocus = target.appendText(initiatingTextEditArea);
			removeEditAreaComponent(initiatingTextEditArea);
			// TODO JL: Undo recording!
			return nextToFocus;
		}
	}

	/** Remove the passed list item edit area from this edit container and add its content areas directly instead.
	 * If the preceeding edit area is a text area, merge the first text edit area of the list item with it.
	 * If the succeeding edit area is a text area and the list item's last edit area es well, merge them. */
	public EditArea dissolveListItemEditAreaUDBL(AbstractListItemEditArea liEditArea) {
		EditorI editor = editor();
		List<EditArea> liftUpAreas = liEditArea.content.modifyableEditAreas();
		EditArea lastLiftUpArea = null;
		TextEditArea followingTextEditArea = null;
		try (UndoRecording ur = editor.composeUndo()) {
			boolean leadingTextMergeRequired = leadingTextMergeOnDissolve(liEditArea);
			boolean trailingTextMergeRequired = trailingTextMergeOnDissolve(liEditArea);
			int liEditAreaIndex = removeEditAreaComponent(liEditArea);
			if (leadingTextMergeRequired) {
				TextEditArea preceedingText = editAreas.get(liEditAreaIndex-1).asTextArea();
				TextEditArea firstLiText = liEditArea.getFirstEditArea().asTextArea();
				preceedingText.appendText(firstLiText);
				liEditArea.removeEditAreaComponent(firstLiText);
				lastLiftUpArea = preceedingText;
			}
			List<EditArea> areas = liEditArea.removeEditAreaComponents(0);
			for (int i = 0; i < areas.size(); i++) {
				lastLiftUpArea = areas.get(i);
				addEditArea(lastLiftUpArea, liEditAreaIndex + i);
			}
			if (trailingTextMergeRequired) {
				int lastLiftUpAreaIndex = indexOf(lastLiftUpArea);
				followingTextEditArea = editAreas.get(lastLiftUpAreaIndex+1).asTextArea();
        TextEditArea lastLiftUpTextArea = lastLiftUpArea.asTextArea();
        lastLiftUpTextArea.appendText(followingTextEditArea);
				removeEditAreaComponent(followingTextEditArea);
        if (!leadingTextMergeRequired) {
          WrappedDocument lastLiftUpAreaDoc = lastLiftUpTextArea.getWrappedDocument();
          lastLiftUpTextArea.setCaretPosition(lastLiftUpAreaDoc.start().unwrap());
        }
			}
			editor.addEdit(new UndoableListItemDissolved(this, liEditArea, liEditAreaIndex, liftUpAreas, followingTextEditArea));
		}
		updateBounds();
		return lastLiftUpArea;
	}

	/** Returns true, if dissolving the passed edit area requires a merge of its
	 * last content edit area with a text area being located directly after the
	 * list item itself. */
	private boolean trailingTextMergeOnDissolve(AbstractListItemEditArea liEditArea) {
		int liEditAreaIndex = indexOf(liEditArea);
		return liEditAreaIndex < editAreas.size() - 1 &&
			editAreas.get(liEditAreaIndex + 1).isTextArea() &&
			liEditArea.getLastEditArea().isTextArea();
	}

	/** Returns true, if dissolving the passed edit area requires a merge of its
	 * first content text area with a text area being located directly before the
	 * list item itself. */
	private boolean leadingTextMergeOnDissolve(AbstractListItemEditArea liEditArea) {
		int liEditAreaIndex = indexOf(liEditArea);
		return liEditAreaIndex > 0 &&
			editAreas.get(liEditAreaIndex - 1).isTextArea() &&
			liEditArea.getFirstEditArea().isTextArea();
	}

	public void undoDissolveListItemEditArea(AbstractListItemEditArea liEditArea, int liEditAreaIndex, List<EditArea> liftUpAreas, TextEditArea followingTextEditArea) {
		try (UndoRecording ur = editor().pauseUndo()) {
			addEditArea(liEditArea, liEditAreaIndex);
			int lastLiftUpIndex = liEditAreaIndex + 1;
			for (EditArea liftUpArea : liftUpAreas) {
				if (indexOf(liftUpArea) != -1) {
					lastLiftUpIndex = indexOf(liftUpArea);
					removeEditAreaComponent(liftUpArea);
				}
			}
			if (followingTextEditArea != null) {
				addEditArea(followingTextEditArea, lastLiftUpIndex);
			}
			liEditArea.content.addEditAreas(liftUpAreas);
		}
	}

	public EditArea redoDissolveListItemEditArea(AbstractListItemEditArea liEditArea, int liEditAreaIndex, List<EditArea> liftUpAreas, TextEditArea followingTextEditArea) {
		try (UndoRecording ur = editor().pauseUndo()) {
			if (leadingTextMergeOnDissolve(liEditArea)) {
				liftUpAreas = liftUpAreas.subList(1, liftUpAreas.size());
			}
			removeEditAreaComponent(liEditArea);
			for (EditArea liftUpArea : liftUpAreas) {
				addEditArea(liftUpArea, liEditAreaIndex++);
			}
			if (followingTextEditArea != null) {
				removeEditAreaComponent(followingTextEditArea);
			}
			return getFirstEditArea();
		}
	}

  public void registerAllExistingStepnumbers() {
    EditorI editor = editor();
    TextAreaCollector textAreaCollector = new TextAreaCollector();
    traverse(textAreaCollector);
    for (TextEditArea referencingTextEditArea : textAreaCollector.textAreas()) {
      for (String stepID : referencingTextEditArea.stepnumberLinkIDs()) {
        if (!StepnumberLink.isStepnumberLinkDefect(stepID)) {
          AbstractSchrittView step = editor.findStepByStepID(stepID);
          if (step == null) {
            // The referenced step no longer exists — mark the link so the user can see it is broken
            referencingTextEditArea.markStepnumberLinkAsDefect(stepID);
          }
          else {
            step.registerStepnumberLink(referencingTextEditArea);
          }
        }
      }
    }

  }

  public void scrollTo() {
    // By Dec. 25, the first edit area is always a text area
    TextEditArea firstArea = getFirstEditArea().asTextArea();
    scrollRectToVisible(firstArea.getBounds());
    // Setting the caret position may already cause scrolling, but only if the position
    // is different from the one which is already set in that text edit area. That's why
    // the scrolling above is also necessary.
    firstArea.setCaretPosition(1);
    // It is important to request the focus as otherwise the viewport may immediately
    // scroll back to the edit area where we came from.
    editor().focus(firstArea);
  }

  public <T> T getContainer(Class<T> containerClass) {
    Container parent = getParent();
    while (parent != null) {
      if (containerClass.isInstance(parent)) {
        return containerClass.cast(parent);
      }
      parent = parent.getParent();
    }
    return null;
  }

  public void viewsNachinitialisieren() {
    // Re-run after construction, not just during it: step numbers can still change later in
    // the same load (e.g. renummerieren() runs after the views are built), and the label's
    // bounds from the original construction-time call may be stale for the final text/width.
    // A plain revalidate()/repaint() does NOT fix this, because nothing in the normal FormLayout
    // cascade calls updateBounds() again - only a real resize event does, via TextEditArea's
    // own componentResized() listener.
    updateBounds();
  }
}
