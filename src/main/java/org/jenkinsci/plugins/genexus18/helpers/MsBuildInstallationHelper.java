package org.jenkinsci.plugins.genexus18.helpers;

import edu.umd.cs.findbugs.annotations.CheckForNull;
import edu.umd.cs.findbugs.annotations.NonNull;
import hudson.EnvVars;
import hudson.model.Node;
import hudson.model.TaskListener;
import hudson.plugins.msbuild.MsBuildInstallation;
import hudson.tools.ToolInstallation;
import org.apache.commons.lang3.StringUtils;
import java.io.IOException;

public class MsBuildInstallationHelper {
    
    private static MsBuildInstallation[] getInstallations() {
        MsBuildInstallation.DescriptorImpl descriptor = ToolInstallation.all().get(MsBuildInstallation.DescriptorImpl.class);
        if (descriptor == null) {
            return new MsBuildInstallation[]{};
        }
        
        return descriptor.getInstallations();
    }
    
    private static MsBuildInstallation getInstallation(String installationId) {
        if (installationId == null) {
            return null;
        }
        
        for (MsBuildInstallation i : getInstallations()) {
            if (installationId.equals(i.getName())) {
                return i;
            }
        }
        
        return null;
    }
    
    @CheckForNull
    public static MsBuildInstallation resolveInstallation(@CheckForNull String installationId, @CheckForNull Node node, @CheckForNull EnvVars env, @NonNull TaskListener listener) {
        MsBuildInstallation msb = null;
        if (StringUtils.isNotBlank(installationId)) {
            msb = getInstallation(installationId);
        }
        
        if (msb != null) {
            if (node != null) {
                try {
                    msb = msb.forNode(node, listener);
                } catch (IOException | InterruptedException e) {
                    listener.getLogger().println("Failed to get MSBuild executable: " + e.getMessage());
                }
            }
            if (env != null) {
                msb = msb.forEnvironment(env);
            }
        }
        
        return msb;
    }
    
    private MsBuildInstallationHelper() {
        // Utility class
    }
}