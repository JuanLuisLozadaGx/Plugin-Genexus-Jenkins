package org.jenkinsci.plugins.genexus18.scm;

import hudson.Extension;
import hudson.model.AbstractDescribableImpl;
import hudson.model.Descriptor;
import java.io.Serializable;
import org.apache.commons.lang3.StringUtils;
import org.kohsuke.stapler.DataBoundConstructor;
import org.kohsuke.stapler.export.Exported;
import org.kohsuke.stapler.export.ExportedBean;

@ExportedBean
public class GXSConnection extends AbstractDescribableImpl<GXSConnection> implements Serializable {

    private static final long serialVersionUID = 1L;

    private final String serverURL;
    private final String userName;
    private final String userPassword;
    private final String kbName;
    private final String kbVersion;
    
    private static final String DEFAULT_SERVER_URL = "https://sandbox.genexusserver.com/v18";

    @DataBoundConstructor
    public GXSConnection(String serverURL, String userName, String userPassword, String kbName, String kbVersion) {
        this.serverURL = serverURL;
        this.userName = userName;
        this.userPassword = userPassword;
        this.kbName = kbName;
        this.kbVersion = kbVersion;
    }

    @Exported
    public String getServerURL() {
        return StringUtils.defaultIfBlank(serverURL, DEFAULT_SERVER_URL);
    }

    @Exported
    public String getUserName() {
        return userName;
    }

    @Exported
    public String getUserPassword() {
        return userPassword;
    }

    @Exported
    public String getKbName() {
        return kbName;
    }

    @Exported
    public String getKbVersion() {
        return kbVersion;
    }

    @Extension
    public static class DescriptorImpl extends Descriptor<GXSConnection> {

        @Override
        public String getDisplayName() {
            return "GXserver connection";
        }
    }
}