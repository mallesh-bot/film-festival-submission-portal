package edu.sst.filmfestivalsubmissionportal.service;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

final class Tags {

    private Tags() {
    }

    // trimmed and lowercased, so "Documentary" and "documentary" are stored as one tag
    static Set<String> normalize(Set<String> tags) {
        Set<String> result = new HashSet<>();
        if (tags != null) {
            tags.forEach(tag -> result.add(tag.strip().toLowerCase(Locale.ROOT)));
        }
        return result;
    }
}
