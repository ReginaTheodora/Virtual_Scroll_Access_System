
package vsas;

import java.util.regex.Pattern;

import com.google.i18n.phonenumbers.NumberParseException;
import com.google.i18n.phonenumbers.PhoneNumberUtil;
import com.google.i18n.phonenumbers.Phonenumber;

public final class ContactValidator {

    private static final Pattern LOCAL_PART =
            Pattern.compile(
                    "[A-Za-z0-9_%+\\-]+(?:\\.[A-Za-z0-9_%+\\-]+)*"
            );

    private static final Pattern DOMAIN_LABEL =
            Pattern.compile(
                    "[A-Za-z0-9](?:[A-Za-z0-9-]{0,61}[A-Za-z0-9])?"
            );

    private static final Pattern PHONE_FORMAT =
            Pattern.compile("\\+[1-9][0-9]{1,14}");

    // IMP-7: Unicode letters (incl. accents), spaces, hyphens and apostrophes (' or ’)
    private static final Pattern FULL_NAME_CHARACTERS =
            Pattern.compile("[\\p{L}\\p{M} '’-]+");

    public static final int FULL_NAME_MAX_LENGTH = 50;

    public static final String FULL_NAME_REQUIRED = "Full name is required.";
    public static final String FULL_NAME_CHARACTERS_MESSAGE =
            "Full name can only contain letters, spaces, hyphens and apostrophes.";
    public static final String FULL_NAME_TOO_SHORT = "Full name must contain at least 2 letters.";
    public static final String FULL_NAME_TOO_LONG =
            "Full name must be " + FULL_NAME_MAX_LENGTH + " characters or fewer.";

    private ContactValidator() {
    }

    public static void validateEmail(String email) {

        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException(
                    "Email is required."
            );
        }

        if (email.length() > 254) {
            throw new IllegalArgumentException(
                    "Email address exceeds maximum length."
            );
        }

        int at = email.indexOf('@');

        if (at <= 0 || at != email.lastIndexOf('@')) {
            throw invalidEmail();
        }

        String local = email.substring(0, at);
        String domain = email.substring(at + 1);

        if (local.length() > 64
                || !LOCAL_PART.matcher(local).matches()) {
            throw invalidEmail();
        }

        String[] labels = domain.split("\\.", -1);

        if (labels.length < 2 || domain.length() > 253) {
            throw invalidEmail();
        }

        for (String label : labels) {
            if (!DOMAIN_LABEL.matcher(label).matches()) {
                throw invalidEmail();
            }
        }

        String tld = labels[labels.length - 1];

        if (!tld.matches("[A-Za-z]{2,}")) {
            throw invalidEmail();
        }
    }

    public static void validatePhone(String phone) {

        if (phone == null || phone.isBlank()) {
            throw new IllegalArgumentException(
                    "Phone number is required."
            );
        }

        if (!PHONE_FORMAT.matcher(phone).matches()) {
            throw new IllegalArgumentException(
                    "Phone number must use international format, "
                            + "e.g. +61412345678."
            );
        }

        PhoneNumberUtil util = PhoneNumberUtil.getInstance();

        try {
            Phonenumber.PhoneNumber parsed =
                    util.parse(phone, "ZZ");

            boolean valid = util.isValidNumber(parsed);

            boolean canonical =
                    util.format(
                            parsed,
                            PhoneNumberUtil.PhoneNumberFormat.E164
                    ).equals(phone);

            if (!valid || !canonical) {
                throw new IllegalArgumentException(
                        "Invalid international phone number."
                );
            }

        } catch (NumberParseException e) {
            throw new IllegalArgumentException(
                    "Invalid international phone number."
            );
        }
    }

    /**
     * IMP-7: Checks a full name typed at registration or in My Profile.
     * Not used when loading users.txt, so older saved names still load.
     *
     * @return the name with outer spaces removed and inner runs of spaces collapsed
     * @throws IllegalArgumentException if the name is blank, too short, too long
     *         or contains anything other than letters, spaces, hyphens and apostrophes
     */
    public static String validateFullName(String fullName) {

        if (fullName == null || fullName.isBlank()) {
            throw new IllegalArgumentException(FULL_NAME_REQUIRED);
        }

        String cleaned = fullName.trim().replaceAll("\\s+", " ");

        if (cleaned.codePointCount(0, cleaned.length()) > FULL_NAME_MAX_LENGTH) {
            throw new IllegalArgumentException(FULL_NAME_TOO_LONG);
        }

        if (!FULL_NAME_CHARACTERS.matcher(cleaned).matches()) {
            throw new IllegalArgumentException(FULL_NAME_CHARACTERS_MESSAGE);
        }

        long letters = cleaned.codePoints().filter(Character::isLetter).count();

        if (letters < 2) {
            throw new IllegalArgumentException(FULL_NAME_TOO_SHORT);
        }

        return cleaned;
    }

    private static IllegalArgumentException invalidEmail() {
        return new IllegalArgumentException(
                "Invalid email address format."
        );
    }
}