package org.jenkinsci.plugins.genexus18.helpers;

import hudson.FilePath;
import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.apache.commons.lang3.StringUtils;

public class ToolHelper {
    
    public static String getToolFullPath(FilePath workspace, String toolPath, String executable) 
            throws IOException, InterruptedException {
        
        if (StringUtils.isBlank(toolPath)) {
            return executable;
        }
        
        Path fullPath = Paths.get(toolPath, executable);
        FilePath toolFile = new FilePath(workspace.getChannel(), fullPath.toString());
        
        if (toolFile.exists()) {
            return fullPath.toString();
        }
        
        // Fallback to just the executable name
        return executable;
    }
    
    private ToolHelper() {
        // Utility class
    }
}