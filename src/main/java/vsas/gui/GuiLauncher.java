
package vsas.gui;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Clock;

import javax.swing.SwingUtilities;

import vsas.AdminUserDirectory;
import vsas.AdminUserService;
import vsas.DataStorage;
import vsas.DefaultAdminInitializer;
import vsas.PBKDF2PasswordHasher;
import vsas.PasswordHasher;
import vsas.Scroll;
import vsas.ScrollDeleteService;
import vsas.ScrollDownloadService;
import vsas.ScrollEditService;
import vsas.ScrollManager;
import vsas.ScrollStatisticsService;
import vsas.ScrollUploadService;
import vsas.User;
import vsas.UserManager;

public final class GuiLauncher {

    private GuiLauncher() {
    }

    public static void launch() {
        SwingUtilities.invokeLater(
                GuiLauncher::startApplication
        );
    }

    static void startApplication() {
        MainFrame mainFrame = new MainFrame();
        setUp(mainFrame);
        mainFrame.open();
    }

    // Default application setup
    static Navigator setUp(MainFrame mainFrame) {
        return setUp(
                mainFrame,
                new UserManager(),
                new PBKDF2PasswordHasher(),
                Path.of("data")
        );
    }

    // E1: Setup with a custom data directory for testing
    static Navigator setUp(
            MainFrame mainFrame,
            Path dataDirectory) {

        return setUp(
                mainFrame,
                new UserManager(),
                new PBKDF2PasswordHasher(),
                dataDirectory
        );
    }

    // A5: Setup with provided user management for testing
    static Navigator setUp(
            MainFrame mainFrame,
            UserManager userManager,
            PasswordHasher passwordHasher) {

        return setUp(
                mainFrame,
                userManager,
                passwordHasher,
                Path.of("data")
        );
    }

    // Combined E1 and A5 setup
    static Navigator setUp(
            MainFrame mainFrame,
            UserManager userManager,
            PasswordHasher passwordHasher,
            Path dataDirectory) {

        Navigator navigator = new Navigator(mainFrame);
        ScrollManager scrollManager = new ScrollManager();

        ScrollUploadService uploadService =
                new ScrollUploadService(
                        scrollManager,
                        dataDirectory.resolve("scrolls"),
                        Clock.systemDefaultZone()
                );

        // E1: Save scroll metadata after successful uploads
        uploadService.setOnUploadSuccess(scroll -> {
            try {
                DataStorage.saveScrolls(
                        scrollManager.getScrolls(),
                        dataDirectory.resolve("scrolls.txt")
                );
            } catch (IOException ex) {
                throw new RuntimeException(
                        "Failed to save scroll data.", ex
                );
            }
        });

        // C2: Save scroll metadata after successful edits
        ScrollEditService editService =
                new ScrollEditService(scrollManager);

        editService.setOnEditSuccess(scroll -> {
            try {
                DataStorage.saveScrolls(
                        scrollManager.getScrolls(),
                        dataDirectory.resolve("scrolls.txt")
                );
            } catch (IOException ex) {
                throw new IllegalStateException(
                        "Failed to save scroll data.", ex
                );
            }
        });

        // C3: Save scroll metadata after successful deletions
        ScrollDeleteService deleteService =
                new ScrollDeleteService(scrollManager);

        deleteService.setOnDeleteSuccess(scroll -> {
            try {
                DataStorage.saveScrolls(
                        scrollManager.getScrolls(),
                        dataDirectory.resolve("scrolls.txt")
                );
            } catch (IOException ex) {
                throw new RuntimeException(
                        "Failed to save scroll data.", ex
                );
            }
        });

        // E1: Restore users and scrolls at startup
        try {
            for (User user : DataStorage.loadUsers(
                    dataDirectory.resolve("users.txt"))) {

                userManager.addUser(user);
            }

            for (Scroll scroll : DataStorage.loadScrolls(
                    dataDirectory.resolve("scrolls.txt"))) {

                scrollManager.addScroll(scroll);
            }

        } catch (IOException e) {
            throw new IllegalStateException(
                    "Failed to load saved application data.", e
            );
        }

        // B5: Create the default admin on first run (only if no admin was loaded),
        // and save it so it isn't created again next time
        boolean adminCreated = new DefaultAdminInitializer(
                userManager,
                passwordHasher,
                System.out
        ).ensureDefaultAdmin();

        if (adminCreated) {
            try {
                DataStorage.saveUsers(
                        userManager.getUsers(),
                        dataDirectory.resolve("users.txt")
                );
            } catch (IOException e) {
                throw new IllegalStateException(
                        "Failed to save the default admin account.", e
                );
            }
        }

        WelcomeScreen welcomeScreen =
                new WelcomeScreen(navigator);

        navigator.registerScreen(welcomeScreen);

        RegisterScreen registerScreen =
                new RegisterScreen(
                        navigator,
                        userManager,
                        passwordHasher
                );

        // E1: Save users after registration
        registerScreen.setOnRegistrationSuccess(user -> {
            try {
                DataStorage.saveUsers(
                        userManager.getUsers(),
                        dataDirectory.resolve("users.txt")
                );

            } catch (IOException e) {
                throw new IllegalStateException(
                        "Failed to save user data.", e
                );
            }
        });

        navigator.registerScreen(registerScreen);

        LoginScreen loginScreen =
                new LoginScreen(
                        navigator,
                        userManager,
                        passwordHasher
                );

        // A5: Update the header after successful login
        loginScreen.setOnLoginSuccess(user -> {
            // IMP-7: show the username (display name), not the full name
            mainFrame.setCurrentUser(
                    user.getUsername(),
                    user.getRole().getDisplayName(),
                    user.getAvatar()   // IMP-6
            );
        });

        navigator.registerScreen(loginScreen);

        // A4: Register profile and password management
        ProfileScreen profileScreen =
                new ProfileScreen(
                        navigator,
                        userManager,
                        passwordHasher,
                        loginScreen::getLoggedInUser
                );

        // A4: Persist updated profile and password data
        profileScreen.setOnProfileUpdated(user -> {
            try {
                DataStorage.saveUsers(
                        userManager.getUsers(),
                        dataDirectory.resolve("users.txt")
                );

                // IMP-7: show the username (display name), not the full name
                mainFrame.setCurrentUser(
                        user.getUsername(),
                        user.getRole().getDisplayName(),
                        user.getAvatar()   // IMP-6
                );

            } catch (IOException e) {
                throw new IllegalStateException(
                        "Failed to save updated user data.", e
                );
            }
        });

        navigator.registerScreen(profileScreen);

        // E1: Connect upload functionality and persistence
        ViewScrollsScreen viewScrollsScreen =
                new ViewScrollsScreen(
                        navigator,
                        scrollManager
                );

        viewScrollsScreen.setUploadService(
                uploadService,
                loginScreen::getLoggedInUser
        );

        // IMP-7: show uploaders by username, looked up from their unique ID
        viewScrollsScreen.setUploaderNames(id ->
                userManager.findById(id)
                        .map(User::getUsername)
                        .orElse(null)
        );

        // C3: Connect delete functionality
        viewScrollsScreen.setDeleteService(deleteService);

        // D2 + B4: Keep existing download functionality
        // and persist statistics after successful downloads.
        ScrollDownloadService downloadService =
                new ScrollDownloadService();

        // B4: Save updated download counts to scrolls.txt
        downloadService.setOnDownloadSuccess(scroll -> {
            try {
                DataStorage.saveScrolls(
                        scrollManager.getScrolls(),
                        dataDirectory.resolve("scrolls.txt")
                );
            } catch (IOException ex) {
                throw new IllegalStateException(
                        "Failed to save download statistics.", ex
                );
            }
        });

        // D2: Connect the download service to View Scrolls
        viewScrollsScreen.setDownloadService(downloadService);

        // C2: Connect edit functionality and persistence
        viewScrollsScreen.setEditService(editService);

        // A7: Clear session and return to Welcome Screen
        viewScrollsScreen.setOnLogout(() -> {
            loginScreen.logout();
            mainFrame.clearCurrentUser();
            navigator.showScreen(WelcomeScreen.ID);

            // IMP-5: confirm the logout (after showing, which clears old messages)
            welcomeScreen.showMessage(WelcomeScreen.LOGGED_OUT_MESSAGE);
        });

        navigator.registerScreen(viewScrollsScreen);

        // B4: Register the admin-only statistics screen.
        ScrollStatisticsService statisticsService =
                new ScrollStatisticsService(scrollManager);

        AdminStatisticsScreen adminStatisticsScreen =
                new AdminStatisticsScreen(
                        navigator,
                        statisticsService,
                        loginScreen::getLoggedInUser
                );

        navigator.registerScreen(adminStatisticsScreen);

        // B1: Register the admin-only Admin Panel (lists all users)
        AdminScreen adminScreen =
                new AdminScreen(
                        navigator,
                        new AdminUserDirectory(userManager),
                        loginScreen::getLoggedInUser
                );

        AdminUserService adminUserService =
        new AdminUserService(userManager, passwordHasher, scrollManager);

        // B3: save scrolls.txt when a deleted user's scrolls are removed
        adminUserService.setOnScrollsChanged(() -> {
            try {
                DataStorage.saveScrolls(
                        scrollManager.getScrolls(),
                        dataDirectory.resolve("scrolls.txt")
                );
            } catch (IOException e) {
                throw new IllegalStateException("Failed to save scroll data.", e);
            }
        });

        // B2: Save users.txt after an admin changes the user list
        adminUserService.setOnUsersChanged(user -> {
            try {
                DataStorage.saveUsers(
                        userManager.getUsers(),
                        dataDirectory.resolve("users.txt")
                );
            } catch (IOException e) {
                throw new IllegalStateException("Failed to save users.", e);
            }
        });

        adminScreen.addTab(
                "Create User",
                new CreateUserTab(
                        adminUserService,
                        loginScreen::getLoggedInUser,
                        adminScreen::refreshUsers
                ).getPanel()
        );


        // B3: Admins can delete other users
        adminScreen.addTab(
                "Delete User",
                new DeleteUserTab(
                        adminUserService,
                        loginScreen::getLoggedInUser,
                        adminScreen::refreshUsers
                ).getPanel()
        );

        navigator.registerScreen(adminScreen);

        navigator.showScreen(WelcomeScreen.ID);

        return navigator;
    }

    public static void main(String[] args) {
        launch();
    }
}