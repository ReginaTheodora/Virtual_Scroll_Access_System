package vsas;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.PrintStream;

import org.junit.jupiter.api.Test;

class AppTest {

    @Test
    void greetingIsCorrect() {
        assertEquals(
                "Welcome to the Virtual Scroll Access System",
                App.getGreeting()
        );
    }

    @Test
    void mainPrintsGreeting() {
        PrintStream original = System.out;
        ByteArrayOutputStream out = new ByteArrayOutputStream();

        System.setOut(new PrintStream(out));

        try {
            App.main(new String[0]);
        } finally {
            System.setOut(original);
        }

        assertEquals(
                App.getGreeting(),
                out.toString().trim()
        );
    }

    @Test
    void displayUserInfoShowsNameAndUserType() {
        String result = App.displayUserInfo(
                "Regina",
                "Admin"
        );

        assertEquals(
                "Welcome, Regina!\nUser Type: Admin",
                result
        );
    }

    @Test
    void exitOptionStopsApplication() {
        InputStream originalIn = System.in;
        PrintStream originalOut = System.out;

        ByteArrayInputStream in =
                new ByteArrayInputStream("4\n".getBytes());

        ByteArrayOutputStream out =
                new ByteArrayOutputStream();

        System.setIn(in);
        System.setOut(new PrintStream(out));

        try {
            App app = new App();
            app.run();
        } finally {
            System.setIn(originalIn);
            System.setOut(originalOut);
        }

        assertTrue(
                out.toString().contains("Exiting VSAS.")
        );
    }

    @Test
    void invalidOptionShowsErrorMessage() {
        InputStream originalIn = System.in;
        PrintStream originalOut = System.out;

        ByteArrayInputStream in =
                new ByteArrayInputStream("9\n4\n".getBytes());

        ByteArrayOutputStream out =
                new ByteArrayOutputStream();

        System.setIn(in);
        System.setOut(new PrintStream(out));

        try {
            App app = new App();
            app.run();
        } finally {
            System.setIn(originalIn);
            System.setOut(originalOut);
        }

        assertTrue(
                out.toString().contains(
                        "Invalid option. Please try again."
                )
        );
    }

    @Test
    void registerOptionIsHandled() {
        InputStream originalIn = System.in;
        PrintStream originalOut = System.out;

        ByteArrayInputStream in =
                new ByteArrayInputStream("1\n4\n".getBytes());

        ByteArrayOutputStream out =
                new ByteArrayOutputStream();

        System.setIn(in);
        System.setOut(new PrintStream(out));

        try {
            App app = new App();
            app.run();
        } finally {
            System.setIn(originalIn);
            System.setOut(originalOut);
        }

        assertTrue(
                out.toString().contains("Register selected.")
        );
    }
    @Test
    void loginOptionIsHandled() {
        InputStream originalIn = System.in;
        PrintStream originalOut = System.out;

        ByteArrayInputStream in =
                new ByteArrayInputStream("2\n4\n".getBytes());

        ByteArrayOutputStream out =
                new ByteArrayOutputStream();

        System.setIn(in);
        System.setOut(new PrintStream(out));

        try {
            App app = new App();
            app.run();
        } finally {
            System.setIn(originalIn);
            System.setOut(originalOut);
        }

        assertTrue(
                out.toString().contains("Login selected.")
        );
    }

    @Test
    void guestOptionIsHandled() {
        InputStream originalIn = System.in;
        PrintStream originalOut = System.out;

        ByteArrayInputStream in =
                new ByteArrayInputStream("3\n4\n".getBytes());

        ByteArrayOutputStream out =
                new ByteArrayOutputStream();

        System.setIn(in);
        System.setOut(new PrintStream(out));

        try {
            App app = new App();
            app.run();
        } finally {
            System.setIn(originalIn);
            System.setOut(originalOut);
        }

        assertTrue(
                out.toString().contains("Continuing as guest.")
        );
    }
}