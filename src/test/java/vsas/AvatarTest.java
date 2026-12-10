package vsas;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

class AvatarTest {

    @Test
    void offersFiveChoicesStartingWithDefault() {
        assertEquals(List.of(Avatar.DEFAULT, Avatar.BLUE_CIRCLE, Avatar.GREEN_SQUARE,
                Avatar.ORANGE_TRIANGLE, Avatar.PURPLE_DIAMOND), List.of(Avatar.values()));
    }

    @Test
    void eachChoiceHasADistinctLook() {
        long distinctLooks = Arrays.stream(Avatar.values())
                .map(a -> a.getShape() + ":" + a.getRgb())
                .distinct()
                .count();

        assertEquals(Avatar.values().length, distinctLooks);
        assertEquals(Avatar.Shape.CIRCLE, Avatar.DEFAULT.getShape());
        assertEquals(0x9E9E9E, Avatar.DEFAULT.getRgb());
        assertNotEquals(Avatar.DEFAULT.getRgb(), Avatar.BLUE_CIRCLE.getRgb());
    }

    @Test
    void dropDownsShowFriendlyNames() {
        assertEquals("Default", Avatar.DEFAULT.toString());
        assertEquals("Orange triangle", Avatar.ORANGE_TRIANGLE.toString());
        assertEquals("Purple diamond", Avatar.PURPLE_DIAMOND.getDisplayName());
    }

    @Test
    void readsSavedNames() {
        for (Avatar avatar : Avatar.values()) {
            assertEquals(avatar, Avatar.fromSaved(avatar.name()));
        }
        assertEquals(Avatar.GREEN_SQUARE, Avatar.fromSaved(" GREEN_SQUARE "));
    }

    @Test
    void blankOrUnknownSavedValuesBecomeDefault() {
        assertEquals(Avatar.DEFAULT, Avatar.fromSaved(null));
        assertEquals(Avatar.DEFAULT, Avatar.fromSaved(""));
        assertEquals(Avatar.DEFAULT, Avatar.fromSaved("RAINBOW_STAR"));
        assertEquals(Avatar.DEFAULT, Avatar.fromSaved("blue_circle"));   // names are exact
    }
}
