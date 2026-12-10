
package vsas;

import java.nio.file.Path;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ScrollStatisticsServiceTest {

    private ScrollManager scrollManager;
    private ScrollStatisticsService statisticsService;

    @BeforeEach
    void setUp() {
        scrollManager = new ScrollManager();
        statisticsService =
                new ScrollStatisticsService(scrollManager);

        Scroll scroll = new Scroll(
                "S001",
                "Test Scroll",
                "U001",
                LocalDate.of(2026, 10, 26),
                Path.of("test-scroll.txt")
        );

        scroll.incrementDownloadCount();
        scroll.incrementDownloadCount();

        scrollManager.addScroll(scroll);
    }

    @Test
    void adminCanViewStatistics() {
        User admin = createUser(Role.ADMIN);

        assertEquals(
                1,
                statisticsService.getStatistics(admin).size()
        );
        assertEquals(
                1,
                statisticsService.getTotalUploads(admin)
        );
        assertEquals(
                2,
                statisticsService.getTotalDownloads(admin)
        );
    }

    @Test
    void normalUserCannotViewStatistics() {
        User user = createUser(Role.USER);

        assertThrows(
                IllegalStateException.class,
                () -> statisticsService.getStatistics(user)
        );
    }

    @Test
    void guestCannotViewStatistics() {
        User guest = createUser(Role.GUEST);

        assertThrows(
                IllegalStateException.class,
                () -> statisticsService.getStatistics(guest)
        );
    }

    @Test
    void nullUserCannotViewStatistics() {
        assertThrows(
                IllegalStateException.class,
                () -> statisticsService.getStatistics(null)
        );
    }

    @Test
    void normalUserCannotViewTotals() {
        User user = createUser(Role.USER);

        assertThrows(
                IllegalStateException.class,
                () -> statisticsService.getTotalUploads(user)
        );

        assertThrows(
                IllegalStateException.class,
                () -> statisticsService.getTotalDownloads(user)
        );
    }

    private User createUser(Role role) {
        return new User(
                "Test User",
                "test@example.com",
                "0400000000",
                "U001",
                "testuser",
                "hashedPassword",
                role
        );
    }
}