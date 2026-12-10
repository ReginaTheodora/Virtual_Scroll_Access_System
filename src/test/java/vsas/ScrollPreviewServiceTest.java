package vsas;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;

import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import java.awt.image.BufferedImage;

import static org.junit.jupiter.api.Assertions.*;

class ScrollPreviewServiceTest {

    @TempDir
    Path tempDir;

    private final ScrollPreviewService service =
            new ScrollPreviewService();

    @Test
    void shouldPreviewTextScrollWithoutDownloading()
            throws IOException {

        Path source = tempDir.resolve("notes.txt");
        Files.writeString(source, "Hello VSAS!");

        Scroll scroll = new Scroll(
                "S001",
                "Lecture Notes",
                "U001",
                LocalDate.now(),
                source
        );

        String content = service.preview(scroll);

        assertEquals("Hello VSAS!", content);
        assertEquals(0, scroll.getDownloadCount());
        assertEquals("Hello VSAS!", Files.readString(source));
    }

    // D4: Missing file should show an appropriate error.
    @Test
    void missingFileShouldFail() {
        Path missing = tempDir.resolve("missing.txt");

        Scroll scroll = new Scroll(
                "S002", "Missing Notes", "U001",
                LocalDate.now(), missing
        );

        IOException exception = assertThrows(
                IOException.class,
                () -> service.preview(scroll)
        );

        assertTrue(exception.getMessage().contains("missing or unreadable"));
    }

    // D4: Unsupported file types should be rejected.
    @Test
    void unsupportedFileTypeShouldFail() throws IOException {
        Path source = tempDir.resolve("image.png");
        Files.write(source, new byte[]{1, 2, 3});

        Scroll scroll = new Scroll(
                "S003", "Image Scroll", "U001",
                LocalDate.now(), source
        );

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> service.preview(scroll)
        );

        assertTrue(exception.getMessage().contains("not supported"));
    }

    // D4: Files larger than 1 MB should be rejected.
    @Test
    void oversizedFileShouldFail() throws IOException {
        Path source = tempDir.resolve("large.txt");
        Files.write(source, new byte[1024 * 1024 + 1]);

        Scroll scroll = new Scroll(
                "S004", "Large Notes", "U001",
                LocalDate.now(), source
        );

        IOException exception = assertThrows(
                IOException.class,
                () -> service.preview(scroll)
        );

        assertTrue(exception.getMessage().contains("too large"));
    }

    // D4: Image preview should load an image correctly.
    @Test
    void shouldPreviewPngImage() throws IOException {

        Path source = tempDir.resolve("image.png");

        BufferedImage original =
                new BufferedImage(
                        100, 100,
                        BufferedImage.TYPE_INT_RGB
                );

        ImageIO.write(original, "png", source.toFile());

        Scroll scroll = new Scroll(
                "S005",
                "Image Scroll",
                "U001",
                LocalDate.now(),
                source
        );

        BufferedImage preview = service.previewImage(scroll);

        assertNotNull(preview);
        assertEquals(100, preview.getWidth());
        assertEquals(100, preview.getHeight());

        // B4: Preview must not count as a download.
        assertEquals(0, scroll.getDownloadCount());
    }

    // D4: Preview PDF pages without downloading.
    @Test
    void shouldPreviewMultiPagePdf() throws IOException {

        Path source = tempDir.resolve("lecture.pdf");

        // Create a two-page PDF for testing.
        try (PDDocument document = new PDDocument()) {
            document.addPage(new PDPage());
            document.addPage(new PDPage());
            document.save(source.toFile());
        }

        Scroll scroll = new Scroll(
                "S006",
                "PDF Lecture Notes",
                "U001",
                LocalDate.now(),
                source
        );

        // Verify number of pages.
        assertEquals(2, service.getPdfPageCount(scroll));

        // Verify both pages can be rendered.
        BufferedImage firstPage =
                service.previewPdfPage(scroll, 0);

        BufferedImage secondPage =
                service.previewPdfPage(scroll, 1);

        assertNotNull(firstPage);
        assertNotNull(secondPage);

        assertTrue(firstPage.getWidth() > 0);
        assertTrue(secondPage.getHeight() > 0);

        // Preview should not count as a download.
        assertEquals(0, scroll.getDownloadCount());

        // The original PDF must remain unchanged.
        assertTrue(Files.exists(source));
    }

    // D4: Corrupted PDF should fail gracefully.
    @Test
    void corruptedPdfShouldFail() throws IOException {
        Path source = tempDir.resolve("broken.pdf");
        Files.writeString(source, "This is not a real PDF");

        Scroll scroll = new Scroll(
                "S007", "Broken PDF", "U001",
                LocalDate.now(), source
        );

        assertThrows(
                IOException.class,
                () -> service.getPdfPageCount(scroll)
        );

        assertEquals(0, scroll.getDownloadCount());
    }

    // D4: Invalid PDF page number should be rejected.
    @Test
    void invalidPdfPageNumberShouldFail() throws IOException {
        Path source = tempDir.resolve("lecture.pdf");

        try (PDDocument document = new PDDocument()) {
            document.addPage(new PDPage());
            document.save(source.toFile());
        }

        Scroll scroll = new Scroll(
                "S008", "PDF Lecture", "U001",
                LocalDate.now(), source
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> service.previewPdfPage(scroll, 5)
        );

        assertEquals(0, scroll.getDownloadCount());
    }

    // D4: Corrupted image should fail gracefully.
    @Test
    void corruptedImageShouldFail() throws IOException {
        Path source = tempDir.resolve("broken.png");
        Files.writeString(source, "Not a valid PNG image");

        Scroll scroll = new Scroll(
                "S009", "Broken Image", "U001",
                LocalDate.now(), source
        );

        assertThrows(
                IOException.class,
                () -> service.previewImage(scroll)
        );

        assertEquals(0, scroll.getDownloadCount());
    }

    @Test
    void unsupportedImageFormatShouldFail() {
        Path source = tempDir.resolve("document.txt");

        Scroll scroll = new Scroll(
                "S010",
                "Unsupported Image",
                "U001",
                LocalDate.now(),
                source
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> service.previewImage(scroll)
        );
    }
}