package org.jenkinsci.plugins.genexus18.scm;

import java.util.Date;

public class DateUtils {
    
    public static Date cloneIfNotNull(Date date) {
        if (date == null) {
            return null;
        }
        return new Date(date.getTime());
    }
    
    private DateUtils() {
        // Utility class
    }
}