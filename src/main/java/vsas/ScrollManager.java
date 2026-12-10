package vsas;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Keeps track of all scrolls in the system.
 * Scroll IDs and names are unique, ignoring upper/lower case.
 */
public class ScrollManager {

    private final List<Scroll> scrolls = new ArrayList<>();

    public void addScroll(Scroll scroll) {
        Objects.requireNonNull(scroll, "scroll");
        if (isIdTaken(scroll.getId())) {
            throw new IllegalArgumentException("Scroll ID already exists: " + scroll.getId());
        }
        if (isNameTaken(scroll.getName())) {
            throw new IllegalArgumentException("Scroll name already exists: " + scroll.getName());
        }
        scrolls.add(scroll);
    }

    //replace an existing scroll with an edited version that has the same ID.
    //the new name must not clash with any other scroll's name
    public void replaceScroll(Scroll updated) {
        Objects.requireNonNull(updated, "updated");

        int index = indexOfId(updated.getId());
        if (index == -1) {
            throw new IllegalArgumentException("Scroll not found: " + updated.getId());
        }

        // The name may stay the same, but can't be taken by a different scroll
        Optional<Scroll> sameName = findByName(updated.getName());
        if (sameName.isPresent() && !sameName.get().getId().equalsIgnoreCase(updated.getId())) {
            throw new IllegalArgumentException("Scroll name already exists: " + updated.getName());
        }

        scrolls.set(index, updated);
    }

    // Position of the scroll with this ID in the list, or -1 if not found
    private int indexOfId(String id) {
        for (int i = 0; i < scrolls.size(); i++) {
            if (scrolls.get(i).getId().equalsIgnoreCase(id)) {
                return i;
            }
        }
        return -1;
    }

    public Optional<Scroll> findById(String id) {
        return scrolls.stream()
                .filter(scroll -> scroll.getId().equalsIgnoreCase(id))
                .findFirst();
    }

    public Optional<Scroll> findByName(String name) {
        return scrolls.stream()
                .filter(scroll -> scroll.getName().equalsIgnoreCase(name))
                .findFirst();
    }

    public boolean isIdTaken(String id) {
        return findById(id).isPresent();
    }

    public boolean isNameTaken(String name) {
        return findByName(name).isPresent();
    }

    /** @return true if a scroll with this ID (ignoring case) was removed (C3) */
    public boolean removeScroll(String id) {
        return scrolls.removeIf(scroll -> scroll.getId().equalsIgnoreCase(id));
    }

    public List<Scroll> getScrolls() {
        return Collections.unmodifiableList(scrolls);
    }
}
