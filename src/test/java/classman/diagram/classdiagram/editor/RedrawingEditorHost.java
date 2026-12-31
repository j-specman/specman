package classman.diagram.classdiagram.editor;

/** A host which makes the editor read the diagram anew whenever it is told of a change, as the stand-alone Classman does
 * when a change of the model changes how the diagram looks. */
class RedrawingEditorHost extends RecordingEditorHost {
  DiagramEditing editing;

  @Override
  public void sourceChanged(String source) {
    super.sourceChanged(source);
    editing.redrawFromHost();
  }
}
