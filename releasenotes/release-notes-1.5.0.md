## Specman 1.5.0
Released: 2026-11-29

### New class diagram editor
Draw UML class diagrams directly in your specification. A new toolbar button (or _Insert_ > _Class diagram_) adds a diagram to a step and opens the editor in a separate window.

- **Change tracking**: In change mode, the editor marks every added, deleted and changed element in the color of the change set. Accepting, rejecting and merging changes work for diagrams like for the rest of the specification. Positions, widths and styles are not changes.

- **Stereotypes from meta tags**: A class can use a meta tag configuration as its stereotype. Label, icon and colors of the class follow the configuration, so classes standing for the same concept are recognizable at a glance. Meta tag configurations got an optional text color for this purpose, and their colors are optional now.

- **Diagrams from files**: A diagram can be stored in a file of its own (`.cld`) and be linked from any number of specifications through a Classman URL (`classman://alias`). Links use the same concept of file aliases as Specman URLs, and broken links are shown with a placeholder which lets you repair the link by a click. The default is still an embedded diagram, which keeps the specification self-contained.

- **Copy and export**: Copy a diagram as a picture for mails, Word documents and tickets, or as a diagram with its source for pasting into another Specman document. Export to PNG, JPEG, SVG or `.cld`. Diagrams are part of the PDF export.

- **AI-friendly format**: The diagram source is plain text in the model file, optimized for reading and editing by AI agents. The new grammar `ClassDiagram_V001.g4` describes it.

- **Sanitizer**: `specman-cli --sanitize` reports broken diagram links and invalid diagram files.

The editor is a preview of the modeling tool Classman, planned for 2027. See the new chapter "Class diagrams with Classman" in the manual.

### Included from 1.4.2
All bug fixes of Specman 1.4.2 are part of this release.

### Delivery
- The grammar `ClassDiagram_V001.g4` for the diagram source is delivered together with `SpecmanModel_V002.g4` and the matching reference model (`specman-reference-v1.5-model-v2.nsd`) in the installation root of both the Windows installer and the portable ZIP.

### Upgrade notes
- The model format is still V002. Files without class diagrams and without the new optional meta tag colors open in 1.4 and 1.3 as before.
- A file which contains a class diagram cannot be opened in Specman 1.4 or earlier. If a team shares specifications, everybody who opens them needs 1.5.
- The Windows installer replaces an existing Setup EXE installation in place.
