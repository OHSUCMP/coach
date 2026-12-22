package edu.ohsu.cmp.coach.prevent;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public enum PreventSex {
    MALE,
    FEMALE;

    private static final Pattern SEX_LABEL = Pattern.compile("(fe)?male", Pattern.CASE_INSENSITIVE);

    /** Parses the full label, ignoring ASCII case as in PyPREVENT. */
    public static PreventSex parse(String label) {
        if (label != null) {
            Matcher matcher = SEX_LABEL.matcher(label);
            if (matcher.matches()) {
                return matcher.group(1) == null ? MALE : FEMALE;
            }
        }
        throw new IllegalArgumentException("Sex must be either 'male' or 'female'.");
    }
}
