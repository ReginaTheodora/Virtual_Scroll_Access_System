package vsas;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Path;
import java.util.Objects;
import java.util.Scanner;

/**
 * The "Upload scroll" menu option (C1). Asks the user for the scroll details
 * and prints the result. The E2 menu calls {@link #run} when it is chosen.
 */
public class UploadScrollCommand {

    private final ScrollUploadService service;

    public UploadScrollCommand(ScrollUploadService service) {
        this.service = Objects.requireNonNull(service, "service");
    }

    /**
     * @return true if a scroll was uploaded, so the caller knows to save scrolls
     */
    public boolean run(Scanner in, PrintStream out, User currentUser) {
        if (currentUser == null || currentUser.getRole().isGuest()) {
            out.println(ScrollUploadService.GUEST_MESSAGE);
            return false;
        }
        out.print("Scroll ID: ");
        String id = in.nextLine();
        out.print("Scroll name: ");
        String name = in.nextLine();
        out.print("Path to file: ");
        String filePath = in.nextLine().trim();

        try {
            Scroll scroll = service.upload(currentUser, id, name, Path.of(filePath));
            out.println("Uploaded scroll '" + scroll.getName() + "' with ID " + scroll.getId() + ".");
            return true;
        } catch (IllegalArgumentException | IllegalStateException e) {
            out.println("Upload failed: " + e.getMessage());
        } catch (IOException e) {
            out.println("Upload failed: could not save the file.");
        }
        return false;
    }
}
