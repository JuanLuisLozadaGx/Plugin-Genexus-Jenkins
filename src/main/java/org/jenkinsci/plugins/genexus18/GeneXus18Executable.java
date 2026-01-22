package org.jenkinsci.plugins.genexus18;

/**
 * Enum representing the different GeneXus executables
 */
public enum GeneXus18Executable {
    
    GENEXUS("genexus"),
    TEAMDEV("teamdev");

    private final String name;

    GeneXus18Executable(String name) {
        this.name = name;
    }

    public String getName() {
        return getName(false);
    }

    String getName(boolean isUnix) {
        if (isUnix) {
            return name;
        }
        return name + ".exe";
    }
}