package specman.pdf;

import com.itextpdf.io.image.ImageData;
import com.itextpdf.io.image.ImageDataFactory;
import com.itextpdf.kernel.pdf.canvas.PdfCanvas;
import com.itextpdf.kernel.pdf.xobject.PdfXObject;
import com.itextpdf.layout.Document;
import specman.editarea.image.AbstractImageEditArea;

import javax.imageio.ImageIO;
import java.awt.Point;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;

/** A picture which is available as bitmap only. */
public class ShapeBitmapImage extends ShapeImage {

  private final AbstractImageEditArea content;
  /** Embedded when first drawn, then shared by all pages the picture reaches into. */
  private PdfXObject picture;

  public ShapeBitmapImage(AbstractImageEditArea content) {
    this.content = content;
  }

  @Override
  public void drawToPDF(Point renderOffset, float swing2pdfScaleFactor, PdfCanvas pdfCanvas, Document document) {
    try {
      BufferedImage fullSizeImage = content.getFullSizeImage();
      float totalScale = content.getTotalScalePercent();
      float pdfWidth = fullSizeImage.getWidth() * totalScale * swing2pdfScaleFactor;
      float pdfHeight = fullSizeImage.getHeight() * totalScale * swing2pdfScaleFactor;
      float pdfX = renderOffset.x * swing2pdfScaleFactor;
      float pdfY = (renderOffset.y - fullSizeImage.getHeight() * totalScale) * swing2pdfScaleFactor;
      if (picture == null) {
        picture = pdfCanvas.addImageWithTransformationMatrix(toImageData(fullSizeImage), pdfWidth, 0, 0, pdfHeight, pdfX, pdfY);
      }
      else {
        pdfCanvas.addXObjectWithTransformationMatrix(picture, pdfWidth, 0, 0, pdfHeight, pdfX, pdfY);
      }
    }
    catch(IOException iox) {
      throw new RuntimeException(iox);
    }
  }

  private static ImageData toImageData(BufferedImage image) throws IOException {
    ByteArrayOutputStream bytes = new ByteArrayOutputStream();
    ImageIO.write(image, AbstractImageEditArea.PERSISTED_IMAGETYPE, bytes);
    return ImageDataFactory.create(bytes.toByteArray());
  }

  @Override
  VerticalRange verticalRange() {
    return new VerticalRange(0, content.getFullSizeImage().getHeight() * content.getTotalScalePercent());
  }
}
