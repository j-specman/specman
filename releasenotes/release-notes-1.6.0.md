## Specman 1.6.0
Released: 2026-12-10

### New sequence diagram editor
Draw UML sequence diagrams directly in your specification, in the same integrated editor as class diagrams. The _Empty diagram_ button of the file chooser offers both kinds. Embedding, linked `.cld` files, copy and export, _Style..._, the format painter, stereotypes from meta tag configurations and change mode work as for class diagrams.

See the new chapter "Sequence diagrams with Classman" in the manual.

### Keyboard and mouse on macOS
Keyboard shortcuts and mouse gestures follow the macOS conventions now, for example the Command key instead of Ctrl and the platform's way to open context menus.

### Smaller improvements
- The drag marker is shown at the correct position while dragging steps.

### Delivery
- The grammar `SequenceDiagram_V001.g4` is delivered together with `SpecmanModel_V002.g4`, `ClassDiagram_V001.g4` and the matching reference model (`specman-reference-v1.6-model-v2.nsd`) in the installation root of both the Windows installer and the portable ZIP.

### Upgrade notes
- The model format is still V002. Files without sequence diagrams open in 1.5, 1.4 and 1.3 as before.
- A file which contains a sequence diagram cannot be opened in Specman 1.5 or earlier. If a team shares specifications, everybody who opens them needs 1.6.
- The Windows installer replaces an existing Setup EXE installation in place.
