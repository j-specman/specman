## Specman 1.7.0
Released: 2026-12-20

### New sketch diagram editor
Classman has a third kind of diagram now: sketch diagrams for everything which is not a regular UML diagram, such as wireframes, context pictures or the illustrations of a use case. Draw boxes, ellipses, text fields, lines with arrowheads, closed lines (for example a comment balloon) and icons anywhere on the canvas. Sketches are a structured part of the specification, so they can be searched, copied, tracked in change mode and read and edited by AI agents, unlike a screenshot of a drawing tool.

- Snaps to a grid (switchable, with selectable width), arrow keys nudge the selection, Shift and Ctrl modify resizing.
- Lines glue to shapes by dragging an end into a narrow zone inside the border, and follow the shape when it is moved or resized.
- Groups, stacking order, align and distribute, copy, cut and paste, and the format painter.
- Icons use the configurations of the meta tags, with an adjustable opacity.
- An optional hand-drawn look, per element.
- Change mode marks new and deleted elements and text changes.

The _Empty diagram_ button of the file chooser offers sketch diagrams as _Sketch diagram_. See the new chapter "Sketch diagrams with Classman" in the manual.

### Sequence diagrams and class diagrams
- Sequence diagram: notes can be attached to activations (the bars). The point where the line is attached is freely selectable, and it keeps its relative position when the activation is resized.
- Class diagrams and sequence diagrams remember their zoom when the editor is closed.
- Comic Neue (handwriting) is available as a font in diagrams and in step texts.

### Change mode
- Steps can be marked as added afterwards: choose _Mark as added_ in the context menu of the step number. This affects the step itself (texts, branch headings, images, tables, list items), not the steps it contains.
- Text passages can be marked as added afterwards: select the passage, right click, _Mark as added_.
- Typing or pasting over a selection in change mode now marks the original text as deleted (before, it was lost without a mark), and the first typed or pasted text has the color of the change set.

### Text formatting
Right click on a selected text offers a context menu with bold, italic, underline, size, color and font.

### PlantUML
- PlantUML Salt wireframes (`@startsalt` ... `@endsalt`) are accepted. The source has to start with `@start<kind>` and end with the matching `@end<kind>`, with nothing after it. An empty source or several diagrams in one source are detected for every kind of diagram.
- The source editor shows the keys of the current platform, and invalid text is discarded when you leave the application.

### Fixes
- Exception on undo after auto save or after copying a step fixed.

### Delivery
- The grammar `SketchDiagram_V001.g4` is delivered together with `SpecmanModel_V002.g4`, `ClassDiagram_V001.g4`, `SequenceDiagram_V001.g4` and the matching reference model (`specman-reference-v1.7-model-v2.nsd`) in the installation root of both the Windows installer and the portable ZIP.

### Upgrade notes
- The model format is still V002. Files without sketch diagrams open in 1.6, 1.5, 1.4 and 1.3 as before. A file which contains a sketch diagram cannot be opened in Specman 1.6 or earlier. If a team shares specifications, everybody who opens them needs 1.7.
- Diagram editors remember their zoom factor now. I.e. changing a diagram zoom factor in 1.7 does not allow to open the file with earlier Specman releases afterward.
- The Windows installer replaces an existing Setup EXE installation in place.
