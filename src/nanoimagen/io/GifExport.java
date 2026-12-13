package nanoimagen.io;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageTypeSpecifier;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.metadata.IIOMetadata;
import javax.imageio.metadata.IIOMetadataNode;
import javax.imageio.stream.ImageOutputStream;

import nanoimagen.model.FrameData;
import nanoimagen.model.Project;

/** Exportar el dibujo como GIF animado. */
public final class GifExport {
    private GifExport() {}

    public static void export(Project p, File f) throws IOException {
        ImageWriter w = ImageIO.getImageWritersByFormatName("gif").next();
        try (ImageOutputStream os = ImageIO.createImageOutputStream(f)) {
            w.setOutput(os);
            ImageWriteParam pr = w.getDefaultWriteParam();
            w.prepareWriteSequence(null);
            String fmt = "javax_imageio_gif_image_1.0";
            for (int i = 0; i < p.frames.size(); i++) {
                FrameData fr = p.frames.get(i);
                BufferedImage img = ImageExport.toImage(FrameData.compose(fr.layers, p), p.w, p.h, false, 0);
                IIOMetadata md = w.getDefaultImageMetadata(ImageTypeSpecifier.createFromRenderedImage(img), pr);
                IIOMetadataNode root = (IIOMetadataNode) md.getAsTree(fmt);
                IIOMetadataNode gce = child(root, "GraphicControlExtension");
                gce.setAttribute("disposalMethod", "restoreToBackgroundColor");
                gce.setAttribute("userInputFlag", "FALSE");
                gce.setAttribute("delayTime", String.valueOf(Math.max(2, fr.delayMs / 10)));
                if (i == 0) {
                    IIOMetadataNode apps = child(root, "ApplicationExtensions");
                    IIOMetadataNode app = new IIOMetadataNode("ApplicationExtension");
                    app.setAttribute("applicationID", "NETSCAPE");
                    app.setAttribute("authenticationCode", "2.0");
                    app.setUserObject(new byte[]{1, 0, 0}); // repetir siempre
                    apps.appendChild(app);
                }
                md.setFromTree(fmt, root);
                w.writeToSequence(new IIOImage(img, null, md), pr);
            }
            w.endWriteSequence();
        } finally {
            w.dispose();
        }
    }

    private static IIOMetadataNode child(IIOMetadataNode root, String name) {
        for (int i = 0; i < root.getLength(); i++) {
            if (root.item(i).getNodeName().equalsIgnoreCase(name)) return (IIOMetadataNode) root.item(i);
        }
        IIOMetadataNode n = new IIOMetadataNode(name);
        root.appendChild(n);
        return n;
    }
}
