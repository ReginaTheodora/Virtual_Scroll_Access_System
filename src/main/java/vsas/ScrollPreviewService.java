package vsas;

import java.io.IOException;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.rendering.PDFRenderer;

public class ScrollPreviewService {

    private static final Set<String> SUPPORTED_EXTENSIONS =
            Set.of(".txt", ".md", ".csv", ".json", ".java", ".xml");

    private static final long MAX_PREVIEW_BYTES = 1024 * 1024;

    public String preview(Scroll scroll) throws IOException {
        Objects.requireNonNull(scroll, "scroll");

        Path source = scroll.getStoredFile();

        if (!Files.isRegularFile(source)) {
            throw new IOException("Scroll file is missing or unreadable.");
        }

        String filename = source.getFileName()
                .toString()
                .toLowerCase(Locale.ROOT);

        boolean supported = SUPPORTED_EXTENSIONS.stream()
                .anyMatch(filename::endsWith);

        if (!supported) {
            throw new IllegalArgumentException(
                    "Preview is not supported for this file type."
            );
        }

        if (!Files.isReadable(source)) {
            throw new IOException("Scroll file cannot be read.");
        }

        if (Files.size(source) > MAX_PREVIEW_BYTES) {
            throw new IOException(
                    "File is too large to preview (maximum 1 MB)."
            );
        }

        byte[] bytes = Files.readAllBytes(source);

        try {
            return StandardCharsets.UTF_8.newDecoder()
                    .decode(java.nio.ByteBuffer.wrap(bytes))
                    .toString();
        } catch (CharacterCodingException ex) {
            throw new IOException(
                    "Scroll content is not valid UTF-8 text.", ex
            );
        }
    }

    // D4: Preview image files without downloading.
    public BufferedImage previewImage(Scroll scroll)
            throws IOException {

        Objects.requireNonNull(scroll, "scroll");

        Path source = scroll.getStoredFile();
        String filename = source.getFileName()
                .toString().toLowerCase(Locale.ROOT);

        if (!filename.endsWith(".png")
                && !filename.endsWith(".jpg")
                && !filename.endsWith(".jpeg")
                && !filename.endsWith(".gif")) {
            throw new IllegalArgumentException(
                    "Unsupported image format."
            );
        }

        if (!Files.isRegularFile(source)
                || !Files.isReadable(source)) {
            throw new IOException(
                    "Image file is missing or unreadable."
            );
        }

        if (Files.size(source) > 15L * 1024 * 1024) {
            throw new IOException(
                    "Image is too large to preview."
            );
        }

        BufferedImage image = ImageIO.read(source.toFile());

        if (image == null) {
            throw new IOException(
                    "Unable to read image content."
            );
        }

        return image;
    }


    // D4: Return the number of pages in a PDF.
    public int getPdfPageCount(Scroll scroll)
            throws IOException {

        Path source = validatePdf(scroll);

        try (PDDocument document =
                     Loader.loadPDF(source.toFile())) {
            return document.getNumberOfPages();
        }
    }


    // D4: Render one PDF page for preview.
    public BufferedImage previewPdfPage(
            Scroll scroll,
            int pageIndex
    ) throws IOException {

        Path source = validatePdf(scroll);

        try (PDDocument document =
                     Loader.loadPDF(source.toFile())) {

            if (pageIndex < 0
                    || pageIndex >= document.getNumberOfPages()) {
                throw new IllegalArgumentException(
                        "Invalid PDF page number."
                );
            }

            PDFRenderer renderer = new PDFRenderer(document);
            renderer.setSubsamplingAllowed(true);

            return renderer.renderImageWithDPI(
                    pageIndex, 96
            );
        }
    }


    // D4: Validate PDF before opening it.
    private Path validatePdf(Scroll scroll)
            throws IOException {

        Objects.requireNonNull(scroll, "scroll");

        Path source = scroll.getStoredFile();

        if (!source.getFileName().toString()
                .toLowerCase(Locale.ROOT).endsWith(".pdf")) {
            throw new IllegalArgumentException(
                    "Selected scroll is not a PDF."
            );
        }

        if (!Files.isRegularFile(source)
                || !Files.isReadable(source)) {
            throw new IOException(
                    "PDF file is missing or unreadable."
            );
        }

        if (Files.size(source) > 20L * 1024 * 1024) {
            throw new IOException(
                    "PDF is too large to preview."
            );
        }

        return source;
    }
}
