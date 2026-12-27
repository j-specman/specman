package specman.ops;

import specman.EditException;
import specman.clipboard.SpecmanClipboardContent;
import specman.clipboard.SpecmanStepsTransferable;
import specman.clipboard.ExternalPasteChangemarksAdjuster;
import specman.clipboard.InternalPasteChangemarksAdjuster;
import specman.clipboard.PasteChangemarksAdjusterI;
import specman.editarea.image.classman.LinkedClassmanDuplicates;
import specman.editarea.image.classman.LinkedClassmanImageEditArea;
import specman.model.v002.AbstractStepModel_V002;
import specman.model.v002.MetaTagModel_V002;
import specman.model.v002.io.ModelParser_V002;
import specman.model.v002.io.ModelParseException;
import specman.model.v002.io.StepIdRemapper_V002;
import specman.view.AbstractSchrittView;
import specman.view.SchrittSequenzView;

import java.awt.datatransfer.Clipboard;
import java.awt.datatransfer.DataFlavor;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static specman.Specman.editor;
import static specman.view.RelativeStepPosition.After;
import static specman.i18n.Messages.i18n;
import specman.visitor.DiagramPostInitializer;
import specman.visitor.LinkedClassmanAreaCollector;

public class PasteStepsOp extends AbstractADBLSpecmanOp {

  private final AbstractSchrittView referenceStep;

  public PasteStepsOp(SpecmanOpContext context, AbstractSchrittView referenceStep) {
    super(context);
    this.referenceStep = referenceStep;
  }

  @Override
  void execute() throws EditException {
    try {
      SpecmanClipboardContent content = readClipboard();
      if (content != null) {
        List<AbstractStepModel_V002> stepModels = new ModelParser_V002().parseSteps(content.serializedSteps);
        ensureUniqueStepIds(stepModels);
        boolean sameInstance = editor().instanceId().equals(content.instanceId);
        PasteChangemarksAdjusterI adjuster = sameInstance
            ? new InternalPasteChangemarksAdjuster()
            : new ExternalPasteChangemarksAdjuster();
        stepModels = adjuster.adjust(stepModels, aenderungenVerfolgen());
        addSteps(stepModels);
        toastSkippedMetaTags(stepModels);
      }
    }
    catch (ModelParseException ex) {
      throw new EditException("msg.paste.step.failed", ex.getMessage());
    }
  }

  private void addSteps(List<AbstractStepModel_V002> stepModels) {
    if (stepModels.isEmpty()) {
      return;
    }
    dropWelcomeMessage();
    SchrittSequenzView parent = (referenceStep != null) ? referenceStep.getParent() : getHauptSequenz();
    AbstractSchrittView reference = (referenceStep != null) ? referenceStep
        : (parent.getSchritte().isEmpty() ? null : parent.getLastStep());
    for (AbstractStepModel_V002 stepModel : stepModels) {
      AbstractSchrittView newStep = AbstractSchrittView.baueSchrittViewFrom(parent, stepModel);
      if (reference != null) {
        parent.insertStep(newStep, After, reference);
        parent.renumberFollowingSteps(reference);
      }
      else {
        parent.appendStep(newStep);
        parent.renummerieren();
      }
      DiagramPostInitializer.initialize(newStep::traverse);
      markDuplicateLinks(newStep);
      newStepPostInit(newStep);
      reference = newStep;
    }
  }

  /** A pasted diagram which links a file that the diagram has linked already is the duplicate, wherever it was pasted. */
  private void markDuplicateLinks(AbstractSchrittView newStep) {
    List<LinkedClassmanImageEditArea> pasted = LinkedClassmanAreaCollector.areasOf(newStep::traverse);
    List<LinkedClassmanImageEditArea> established = new ArrayList<>(LinkedClassmanAreaCollector.areasOf(context()::traverseDiagram));
    established.removeAll(pasted);
    LinkedClassmanDuplicates.markDuplicates(established, pasted);
  }

  /** Tags whose meta tag configuration doesn't exist in this diagram are not pasted. Tells the user which
   * configurations were missing, nested steps included. */
  private void toastSkippedMetaTags(List<AbstractStepModel_V002> stepModels) {
    Set<String> unknownConfigNames = new LinkedHashSet<>();
    List<AbstractStepModel_V002> allSteps = new ArrayList<>();
    for (AbstractStepModel_V002 stepModel : stepModels) {
      stepModel.addStepRecursively(allSteps);
    }
    for (AbstractStepModel_V002 step : allSteps) {
      for (MetaTagModel_V002 tag : step.tags) {
        if (editor().findMetaTagConfig(tag.configName) == null) {
          unknownConfigNames.add(tag.configName);
        }
      }
    }
    toastSkippedMetaTags(unknownConfigNames);
  }

  private void ensureUniqueStepIds(List<AbstractStepModel_V002> models) {
    Set<String> existingIds = editor().listAllSteps().stream()
      .map(AbstractSchrittView::getId)
      .collect(Collectors.toSet());
    StepIdRemapper_V002.remapIfNeeded(models, existingIds);
  }

  private SpecmanClipboardContent readClipboard() {
    try {
      Clipboard clipboard = editor().clipboard();
      if (clipboard.isDataFlavorAvailable(SpecmanStepsTransferable.SPECMAN_STEPS_FLAVOR)) {
        return (SpecmanClipboardContent) clipboard.getData(SpecmanStepsTransferable.SPECMAN_STEPS_FLAVOR);
      }
      String text = (String) clipboard.getData(DataFlavor.stringFlavor);
      return (text != null && !text.isBlank()) ? new SpecmanClipboardContent(null, text) : null;
    }
    catch (Exception ex) {
      return null;
    }
  }
}

