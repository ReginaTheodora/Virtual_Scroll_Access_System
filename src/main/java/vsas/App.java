package vsas;

import java.util.Scanner;

/**
 * Entry point for the Virtual Scroll Access System.
 */
public class App {

    private final Scanner scanner;

    public App() {
        scanner = new Scanner(System.in);
    }

    public static String getGreeting() {
        return "Welcome to the Virtual Scroll Access System";
    }

    public static String displayUserInfo(String name, String userType) {
        return "Welcome, " + name + "!\nUser Type: " + userType;
    }

    public void run() {
        boolean running = true;

        while (running) {
            showMainMenu();

            String choice = scanner.nextLine().trim();

            switch (choice) {
                case "1":
                    System.out.println("Register selected.");
                    break;

                case "2":
                    System.out.println("Login selected.");
                    break;

                case "3":
                    System.out.println("Continuing as guest.");
                    break;

                case "4":
                    System.out.println("Exiting VSAS.");
                    running = false;
                    break;

                default:
                    System.out.println("Invalid option. Please try again.");
            }
        }
    }

    private void showMainMenu() {
        System.out.println();
        System.out.println("================================");
        System.out.println(" Virtual Scroll Access System");
        System.out.println("================================");
        System.out.println("1. Register");
        System.out.println("2. Login");
        System.out.println("3. Continue as Guest");
        System.out.println("4. Exit");
        System.out.print("Select an option: ");
    }

    public static void main(String[] args) {
        // B5: the default admin is created at startup in GuiLauncher.setUp
        System.out.println(getGreeting());
        // TODO (E2): when the team switches to the GUI, replace the line above with:
        //   vsas.gui.GuiLauncher.launch();
        // after E1 has loaded the saved data.
    }
}