package org.jenkinsci.plugins.genexus18.helpers;

import hudson.util.ArgumentListBuilder;
import java.util.List;
import java.util.ArrayList;
import org.apache.commons.lang3.StringUtils;

public class MsBuildArgumentListBuilder extends ArgumentListBuilder {
    
    private final String projectFile;
    private List<String> targets = new ArrayList<>();
    
    public MsBuildArgumentListBuilder(String projectFile) {
        this.projectFile = projectFile;
    }
    
    public MsBuildArgumentListBuilder addTargets(String... targetNames) {
        for (String target : targetNames) {
            if (StringUtils.isNotBlank(target)) {
                targets.add(target);
            }
        }
        return this;
    }
    
    public MsBuildArgumentListBuilder addProperty(String name, Object value) {
        return addProperty(name, value, false);
    }
    
    public MsBuildArgumentListBuilder addProperty(String name, Object value, boolean isSecret) {
        if (StringUtils.isNotBlank(name) && value != null) {
            String propertyArg = "/p:" + name + "=" + value.toString();
            if (isSecret) {
                add(propertyArg, true);
            } else {
                add(propertyArg);
            }
        }
        return this;
    }
    
    public ArgumentListBuilder build() {
        ArgumentListBuilder args = new ArgumentListBuilder();
        
        // Add all current arguments
        for (String arg : toList()) {
            args.add(arg);
        }
        
        // Add project file
        if (StringUtils.isNotBlank(projectFile)) {
            args.add(projectFile);
        }
        
        // Add targets
        if (!targets.isEmpty()) {
            args.add("/t:" + String.join(";", targets));
        }
        
        return args;
    }
    
    @Override
    public String toString() {
        return build().toString();
    }
}