package classman.app;

import classman.diagram.common.profile.StereotypeTranslation;
import classman.model.live.AbstractElement_LIMO;
import classman.model.live.AbstractMember_LIMO;
import classman.model.live.AssocLink_LIMO;
import classman.model.live.Classifier_LIMO;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Diagram_LIMO;
import classman.model.live.Relation_LIMO;
import classman.model.live.event.ModelChange;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** What a class diagram editor in the stand-alone application gets from the model: the source of the diagram with what
 * the model says about its classes (see {@link ClassDiagramProjection}) and its stereotypes translated, and the one
 * history of the whole model, see {@link StandaloneHost}. What the editor changes of a class or its members, and the
 * classes it creates, go to the model, in the same step as the source. What the editor deletes with Delete is deleted
 * in the model too, after the user was told what else goes with it, see {@link ModelDeletion}. A class which the editor
 * takes out of the diagram in another way, by hiding it, stays in the model. */
class StandaloneClassHost extends StandaloneHost {
  private final StereotypeTranslation translation;
  private DeletionConfirmer deletionConfirmer = warning -> true;
  private Set<String> confirmedDeletions = Set.of();

  StandaloneClassHost(ClassmanModel_LIMO model, Diagram_LIMO diagram, StereotypeTranslation translation) {
    super(model, diagram);
    this.translation = translation;
  }

  @Override
  protected boolean changesShownElement(ModelChange change) {
    return change.element() instanceof Classifier_LIMO || change.element() instanceof AbstractMember_LIMO
      || change.element() instanceof Relation_LIMO || isDiagramRenamed(change);
  }

  @Override
  public void sourceChanged(String source) {
    ClassDiagramProjection projection = projection();
    String fileSource = translation.fromEditor(source);
    Set<String> placedNow = PlacedElements.idsIn(fileSource);
    List<AbstractElement_LIMO> deleted = deletedTargets(placedNow);
    confirmedDeletions = Set.of();
    model().compose(() -> {
      projection.giveToModel(fileSource, diagram().source.get(), diagram().parent());
      if (!deleted.isEmpty()) {
        new ModelDeletion(model(), deleted, diagram()).perform();
      }
      diagram().source.set(projection.stored(fileSource));
    });
  }

  /** @return the elements which the user confirmed to delete and which the editor took out of the diagram */
  private List<AbstractElement_LIMO> deletedTargets(Set<String> placedNow) {
    List<AbstractElement_LIMO> deleted = new ArrayList<>();
    for (String id : confirmedDeletions) {
      AbstractElement_LIMO element = model().find(id);
      if (!placedNow.contains(id) && isDeletableFromEditor(element)) {
        deleted.add(element);
      }
    }
    return deleted;
  }

  private static boolean isDeletableFromEditor(AbstractElement_LIMO element) {
    return element instanceof Classifier_LIMO || element instanceof Relation_LIMO || element instanceof AssocLink_LIMO;
  }

  /** @param confirmer asks the user before elements are deleted in the model which take other things with them */
  void askBeforeDeleting(DeletionConfirmer confirmer) {
    deletionConfirmer = confirmer;
  }

  @Override
  public boolean confirmDelete(Set<String> ids) {
    confirmedDeletions = Set.of();
    List<AbstractElement_LIMO> targets = ids.stream().map(model()::find)
      .filter(StandaloneClassHost::isDeletableFromEditor).toList();
    if (targets.isEmpty()) {
      return true;
    }
    DeletionWarning warning = new ModelDeletion(model(), targets, diagram()).warning();
    if (warning != null && !deletionConfirmer.confirm(warning)) {
      return false;
    }
    confirmedDeletions = ids;
    return true;
  }

  @Override
  public boolean canHide() {
    return true;
  }

  @Override
  public String source() {
    return translation.toEditor(projection().project(diagram().source.get()));
  }

  private ClassDiagramProjection projection() {
    return new ClassDiagramProjection(model());
  }
}
