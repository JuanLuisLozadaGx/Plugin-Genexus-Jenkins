package org.jenkinsci.plugins.genexus18;

import edu.umd.cs.findbugs.annotations.CheckForNull;
import edu.umd.cs.findbugs.annotations.NonNull;
import hudson.EnvVars;
import hudson.Extension;
import hudson.Launcher;
import hudson.Util;
import hudson.init.Initializer;
import hudson.model.EnvironmentSpecific;
import hudson.model.Node;
import hudson.model.TaskListener;
import hudson.plugins.msbuild.MsBuildInstallation;
import hudson.remoting.VirtualChannel;
import hudson.slaves.NodeSpecific;
import hudson.tools.ToolDescriptor;
import hudson.tools.ToolInstallation;
import hudson.tools.ToolProperty;
import hudson.util.ListBoxModel;
import jenkins.model.Jenkins;
import jenkins.security.MasterToSlaveCallable;
import net.sf.json.JSONObject;
import org.apache.commons.lang.StringUtils;
import org.jenkinsci.Symbol;
import org.kohsuke.stapler.DataBoundConstructor;
import org.kohsuke.stapler.StaplerRequest;
import org.kohsuke.stapler.interceptor.RequirePOST;

import java.io.File;
import java.io.IOException;
import java.util.Collections;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

import static hudson.init.InitMilestone.EXTENSIONS_AUGMENTED;

public final class GeneXus18Installation extends ToolInstallation
        implements NodeSpecific<GeneXus18Installation>, EnvironmentSpecific<GeneXus18Installation> {

    public static final String DEFAULT = "GeneXus18-Default";
    public static final String DEFAULT_INSTALLATION_PATH = "C:\\Program Files (x86)\\GeneXus\\GeneXus18";
    
    private static final long serialVersionUID = 1L;
    private static final Logger LOGGER = Logger.getLogger(GeneXus18Installation.class.getName());

    private final String msBuildInstallationId;
    private final String version;

    @DataBoundConstructor
    public GeneXus18Installation(String name, String home, String msBuildInstallationId, String version, List<? extends ToolProperty<?>> properties) {
        super(Util.fixEmptyAndTrim(name), Util.fixEmptyAndTrim(home), properties);
        this.msBuildInstallationId = Util.fixEmptyAndTrim(msBuildInstallationId);
        this.version = Util.fixEmptyAndTrim(version);
    }

    public GeneXus18Installation(String name, String home, String msBuildInstallationId, String version) {
        this(name, home, msBuildInstallationId, version, Collections.emptyList());
    }

    public String getMsBuildInstallationId() {
        return msBuildInstallationId;
    }

    public String getVersion() {
        return version;
    }

    @Override
    public void buildEnvVars(EnvVars env) {
        String home = getHome();
        if (home != null) {
            env.put("GX_PROGRAM_DIR", home);
            env.put("GENEXUS18_HOME", home);
            env.put("GX_VERSION", "18");
            if (version != null) {
                env.put("GX_UPDATE", version);
            }
        }
    }

    public static GeneXus18Installation getDefaultInstallation() {
        GeneXus18Installation tool = getInstallation(DEFAULT);
        if (tool != null) {
            return tool;
        }

        GeneXus18Installation[] installations = getInstallations();
        if (installations.length == 0) {
            onLoaded();
            installations = getInstallations();
        }

        return installations.length > 0 ? installations[0] : null;
    }

    @Override
    public GeneXus18Installation forNode(Node node, TaskListener log) throws IOException, InterruptedException {
        return new GeneXus18Installation(getName(), translateFor(node, log), getMsBuildInstallationId(), getVersion());
    }

    @Override
    public GeneXus18Installation forEnvironment(EnvVars environment) {
        return new GeneXus18Installation(getName(), environment.expand(getHome()), getMsBuildInstallationId(), getVersion());
    }

    public String getExecutable(GeneXus18Executable executable, Launcher launcher) throws IOException, InterruptedException {
        return getFilePath(executable.getName(launcher.isUnix()), launcher);
    }

    public String getFilePath(String fileName, Launcher launcher) throws IOException, InterruptedException {
        VirtualChannel channel = launcher.getChannel();
        if (channel == null) {
            return null;
        }

        String gxHome = Util.replaceMacro(getHome(), EnvVars.masterEnvVars);
        return channel.call(new FileValidator(gxHome, fileName));
    }

    public String getExecutable(Launcher launcher) throws IOException, InterruptedException {
        return getExecutable(GeneXus18Executable.GENEXUS, launcher);
    }

    public static GeneXus18Installation[] getInstallations() {
        DescriptorImpl descriptor = ToolInstallation.all().get(DescriptorImpl.class);
        return descriptor != null ? descriptor.getInstallations() : new GeneXus18Installation[]{};
    }

    private static GeneXus18Installation getInstallation(String installationId) {
        if (installationId == null) {
            return null;
        }

        for (GeneXus18Installation installation : getInstallations()) {
            if (installationId.equals(installation.getName())) {
                return installation;
            }
        }
        return null;
    }

    @CheckForNull
    public static GeneXus18Installation resolveInstallation(@CheckForNull String installationId,
            @CheckForNull Node builtOn, @CheckForNull EnvVars env, @NonNull TaskListener listener) {

        GeneXus18Installation gx = null;
        if (StringUtils.isNotBlank(installationId)) {
            gx = getInstallation(installationId);
        }

        if (gx == null) {
            listener.getLogger().println("Selected GeneXus installation does not exist. Using Default");
            gx = getDefaultInstallation();
        }

        if (gx != null) {
            if (builtOn != null) {
                try {
                    gx = gx.forNode(builtOn, listener);
                } catch (IOException | InterruptedException e) {
                    listener.getLogger().println("Failed to resolve GeneXus installation for node: " + e.getMessage());
                }
            }
            if (env != null) {
                gx = gx.forEnvironment(env);
            }
        }
        return gx;
    }

    @Initializer(after = EXTENSIONS_AUGMENTED)
    public static void onLoaded() {
        // Do not create any default installations
        // Administrators should manually configure GeneXus installations as needed
        LOGGER.log(Level.INFO, "GeneXus plugin loaded - no automatic installations created");
    }

    @Extension
    @Symbol("genexus18")
    public static final class DescriptorImpl extends ToolDescriptor<GeneXus18Installation> {

        public DescriptorImpl() {
            super();
            load();
            // Clear any existing installations on first load to prevent unwanted defaults
            // Administrators should manually configure only the installations they need
            GeneXus18Installation[] existing = super.getInstallations();
            if (existing != null && existing.length > 0) {
                super.setInstallations(new GeneXus18Installation[0]);
                save();
                LOGGER.log(Level.INFO, "Cleared existing GeneXus installations - please configure manually");
            }
        }

        @Override
        public String getDisplayName() {
            return "GeneXus";
        }

        @Override
        public GeneXus18Installation[] getInstallations() {
            load();
            return super.getInstallations();
        }

        @Override
        public void setInstallations(GeneXus18Installation... installations) {
            super.setInstallations(installations);
            save();
        }

        @Override
        public boolean configure(StaplerRequest req, JSONObject json) throws FormException {
            super.configure(req, json);
            save();
            return true;
        }

        public MsBuildInstallation.DescriptorImpl getMSBuildToolDescriptor() {
            return ToolInstallation.all().get(MsBuildInstallation.DescriptorImpl.class);
        }

        @RequirePOST
        public ListBoxModel doFillMsBuildInstallationIdItems() {
            ListBoxModel items = new ListBoxModel();
            items.add("(Default)", "");

            MsBuildInstallation.DescriptorImpl msbuildDescriptor = getMSBuildToolDescriptor();
            if (msbuildDescriptor != null) {
                for (MsBuildInstallation installation : msbuildDescriptor.getInstallations()) {
                    items.add(installation.getName(), installation.getName());
                }
            }
            return items;
        }

        @RequirePOST
        public ListBoxModel doFillVersionItems() {
            ListBoxModel items = new ListBoxModel();
            items.add("Update 15", "Update 15");
            items.add("Update 14", "Update 14");
            items.add("Update 13", "Update 13");
            items.add("Update 12", "Update 12");
            items.add("Update 11", "Update 11");
            items.add("Update 10", "Update 10");
            items.add("Update 9", "Update 9");
            items.add("Update 8", "Update 8");
            items.add("Update 7", "Update 7");
            items.add("Update 6", "Update 6");
            items.add("Update 5", "Update 5");
            items.add("Update 4", "Update 4");
            items.add("Update 3", "Update 3");
            items.add("Update 2", "Update 2");
            items.add("Update 1", "Update 1");
            items.add("Other", "Other");
            return items;
        }
    }

    private static class FileValidator extends MasterToSlaveCallable<String, IOException> {
        private static final long serialVersionUID = 1L;
        private final String basePath;
        private final String fileName;

        FileValidator(String basePath, String fileName) {
            this.basePath = basePath;
            this.fileName = fileName;
        }

        @Override
        public String call() throws IOException {
            File exe = new File(basePath, fileName);
            if (exe.exists()) {
                return exe.getPath();
            }
            return null;
        }
    }
}