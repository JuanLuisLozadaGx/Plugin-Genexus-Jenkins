package org.jenkinsci.plugins.genexus18.scm;

import com.cloudbees.plugins.credentials.CredentialsProvider;
import com.cloudbees.plugins.credentials.common.StandardListBoxModel;
import com.cloudbees.plugins.credentials.common.StandardUsernamePasswordCredentials;
import com.fasterxml.jackson.databind.ObjectMapper;
import edu.umd.cs.findbugs.annotations.CheckForNull;
import edu.umd.cs.findbugs.annotations.NonNull;
import hudson.EnvVars;
import hudson.Extension;
import hudson.FilePath;
import hudson.Launcher;
import hudson.Util;
import hudson.model.Computer;
import hudson.model.Item;
import hudson.model.Job;
import hudson.model.Node;
import hudson.model.Run;
import hudson.model.TaskListener;
import hudson.plugins.msbuild.MsBuildInstallation;
import hudson.scm.ChangeLogParser;
import hudson.scm.PollingResult;
import hudson.scm.PollingResult.Change;
import hudson.scm.SCM;
import hudson.scm.SCMDescriptor;
import hudson.scm.SCMRevisionState;
import hudson.util.FormValidation;
import hudson.util.ListBoxModel;
import java.io.File;
import java.io.IOException;
import java.io.PrintStream;
import java.io.Serializable;
import java.net.MalformedURLException;
import java.net.URL;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Date;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import jenkins.model.Jenkins;
import net.sf.json.JSONObject;
import org.apache.commons.io.IOCase;
import org.apache.commons.io.filefilter.WildcardFileFilter;
import org.apache.commons.lang3.StringUtils;
import org.jenkinsci.Symbol;
import org.jenkinsci.plugins.genexus18.GeneXus18Installation;
import org.jenkinsci.plugins.genexus18.helpers.CredentialsHelper;
import org.jenkinsci.plugins.genexus18.helpers.MsBuildArgumentListBuilder;
import org.jenkinsci.plugins.genexus18.helpers.MsBuildInstallationHelper;
import org.jenkinsci.plugins.genexus18.helpers.ToolHelper;
import org.jenkinsci.plugins.genexus18.builders.CommandBuilder;
import org.kohsuke.stapler.AncestorInPath;
import org.kohsuke.stapler.DataBoundConstructor;
import org.kohsuke.stapler.DataBoundSetter;
import org.kohsuke.stapler.QueryParameter;
import org.kohsuke.stapler.StaplerRequest;
import org.kohsuke.stapler.export.Exported;
import org.kohsuke.stapler.interceptor.RequirePOST;

/**
 * SCM implementation for GeneXus Server integration based on original working code
 */
@Symbol("gxserver")
public class GXServerSCM extends SCM implements Serializable {

    private static final long serialVersionUID = 1L;

    // GX installation
    private String gxInstallationId;
    private String gxCustomPath;
    private String msbuildCustomPath;

    // GXserver connection data
    private final String serverURL;
    private final String credentialsId;

    // Server KB info
    private final String kbName;
    private final String kbVersion;

    // Local KB info
    private String localKbPath;
    private String localKbVersion;

    // Local KB DB info
    private String kbDbServerInstance;
    private String kbDbCredentialsId;
    private String kbDbName;
    private boolean kbDbInSameFolder = true;

    @DataBoundConstructor
    public GXServerSCM(String serverURL, String credentialsId, String kbName, String kbVersion) {
        this.serverURL = serverURL;
        this.credentialsId = credentialsId;
        this.kbName = kbName;
        this.kbVersion = kbVersion;
        this.kbDbInSameFolder = true;
    }

    @DataBoundSetter
    public void setGxInstallationId(String gxInstallationId) {
        this.gxInstallationId = gxInstallationId;
    }

    @DataBoundSetter
    public void setGxCustomPath(String gxCustomPath) {
        this.gxCustomPath = gxCustomPath;
    }

    @DataBoundSetter
    public void setMsbuildCustomPath(String msbuildCustomPath) {
        this.msbuildCustomPath = msbuildCustomPath;
    }

    @DataBoundSetter
    public void setLocalKbPath(String localKbPath) {
        this.localKbPath = localKbPath;
    }

    @DataBoundSetter
    public void setLocalKbVersion(String localKbVersion) {
        this.localKbVersion = localKbVersion;
    }

    @DataBoundSetter
    public void setKbDbServerInstance(String kbDbServerInstance) {
        this.kbDbServerInstance = kbDbServerInstance;
    }

    @DataBoundSetter
    public void setKbDbCredentialsId(String kbDbCredentialsId) {
        this.kbDbCredentialsId = kbDbCredentialsId;
    }

    @DataBoundSetter
    public void setKbDbName(String kbDbName) {
        this.kbDbName = kbDbName;
    }

    @DataBoundSetter
    public void setKbDbInSameFolder(boolean kbDbInSameFolder) {
        this.kbDbInSameFolder = kbDbInSameFolder;
    }

    @Exported
    public String getGxInstallationId() {
        return gxInstallationId;
    }

    @Exported
    public String getGxCustomPath() {
        return gxCustomPath;
    }

    @Exported
    public String getMsbuildCustomPath() {
        return msbuildCustomPath;
    }

    @Exported
    public String getServerURL() {
        return serverURL;
    }

    @Exported
    public String getCredentialsId() {
        return credentialsId;
    }

    @Exported
    public String getKbName() {
        return kbName;
    }

    @Exported
    public String getKbVersion() {
        return kbVersion;
    }

    @Exported
    public String getLocalKbPath() {
        return localKbPath;
    }

    @Exported
    public String getLocalKbVersion() {
        return localKbVersion;
    }

    @Exported
    public String getKbDbServerInstance() {
        return kbDbServerInstance;
    }

    @Exported
    public String getKbDbCredentialsId() {
        return kbDbCredentialsId;
    }

    @Exported
    public String getKbDbName() {
        return kbDbName;
    }

    @Exported
    public boolean isKbDbInSameFolder() {
        return kbDbInSameFolder;
    }

    private static Node workspaceToNode(FilePath workspace) {
        Jenkins j = Jenkins.get();
        if (workspace != null && workspace.isRemote()) {
            for (Computer c : j.getComputers()) {
                if (c.getChannel() == workspace.getChannel()) {
                    Node n = c.getNode();
                    if (n != null) {
                        return n;
                    }
                }
            }
        }
        return j;
    }

    private GeneXus18Installation getGeneXusInstallation(@CheckForNull FilePath workspace, @CheckForNull EnvVars env, @NonNull TaskListener listener) {
        Node node = workspaceToNode(workspace);
        return GeneXus18Installation.resolveInstallation(gxInstallationId, node, env, listener);
    }

    private String getGxPath(@CheckForNull FilePath workspace, @CheckForNull EnvVars env, @NonNull TaskListener listener) {
        // check for custom path first
        String customPath = getGxCustomPath();
        if (customPath != null && !customPath.isEmpty()) {
            return customPath;
        }
        
        GeneXus18Installation installation = getGeneXusInstallation(workspace, env, listener);
        if (installation != null) {
            return installation.getHome();
        }

        return "";
    }

    private String getMSBuildInstallationId(@CheckForNull FilePath workspace, @CheckForNull EnvVars env, @NonNull TaskListener listener) {
        GeneXus18Installation installation = getGeneXusInstallation(workspace, env, listener);
        if (installation != null) {
            return installation.getMsBuildInstallationId();
        }

        return "";
    }

    private String getMsBuildPath(@CheckForNull FilePath workspace, @CheckForNull EnvVars env, @NonNull TaskListener listener) {
        // check for custom path first
        String customPath = getMsbuildCustomPath();
        if (customPath != null && !customPath.isEmpty()) {
            return customPath;
        }

        String installationId = getMSBuildInstallationId(workspace, env, listener);
        Node node = workspaceToNode(workspace);
        MsBuildInstallation msbuildTool = MsBuildInstallationHelper.resolveInstallation(installationId, node, env, listener);
        if (msbuildTool != null) {
            return msbuildTool.getHome();
        }

        return "";
    }

    @Override
    public ChangeLogParser createChangeLogParser() {
        return new GXServerChangeLogParser();
    }

    @Override
    public DescriptorImpl getDescriptor() {
        return (DescriptorImpl) super.getDescriptor();
    }

    @Override
    public PollingResult compareRemoteRevisionWith(@Nonnull Job<?, ?> project, @Nullable Launcher launcher,
            @Nullable FilePath workspace, @Nonnull TaskListener listener, @Nonnull SCMRevisionState _baseline)
            throws IOException, InterruptedException {
        PrintStream logStream = listener.getLogger();
        
        logStream.println("Starting GXserver polling");
        final GXSRevisionState baseline = getSafeBaseline(project, launcher, workspace, listener, _baseline);
        logStream.println("Baseline: Revision #" + baseline.getRevision() + " " + baseline.getRevisionDate());

        try {
            GXSConnection gxs = getGXSConnection(project);
            GetLastRevisionTask getLastRevisionTask = new GetLastRevisionTask(listener, gxs, baseline.getRevisionDate(), new Date());
            GXSInfo currentInfo = getLastRevisionTask.execute();
            GXSRevisionState currentState = new GXSRevisionState(currentInfo.revision, currentInfo.revisionDate);
            Change stateChange = currentState.getRevision() > baseline.getRevision() ? Change.SIGNIFICANT : Change.NONE;
            PollingResult result = new PollingResult(baseline, currentState, stateChange);
            
            logStream.println("Current State: Revision #" + currentState.getRevision() + " " + currentState.getRevisionDate());
            logStream.println("Changes on polling result: " + stateChange.toString());
            logStream.println("GXserver Polling was completed successfully");

            return result;
        } catch (IOException | InterruptedException ex) {
            listener.error("GXserver Polling failed: " + ex.toString());
            listener.error(ex.getMessage());
            
            logStream.println("GXserver polling returning 'BUILD_NOW' result due to error");
            return PollingResult.BUILD_NOW;
        }
    }

    @Nonnull
    private GXSRevisionState getSafeBaseline(@Nonnull Job<?, ?> project, @Nullable Launcher launcher,
            @Nullable FilePath workspace, @Nonnull TaskListener listener, @Nonnull SCMRevisionState _baseline)
            throws IOException, InterruptedException {
        GXSRevisionState baseline = null;
        if (_baseline instanceof GXSRevisionState) {
            baseline = (GXSRevisionState) _baseline;
        } else if (project.getLastBuild() != null) {
            baseline = (GXSRevisionState) calcRevisionsFromBuild(project.getLastBuild(),
                    launcher != null ? workspace : null, launcher, listener);
        }

        if (baseline == null) {
            baseline = GXSRevisionState.MIN_REVISION;
        }

        return baseline;
    }

    @Override
    public boolean requiresWorkspaceForPolling() {
        return false;
    }

    @Override
    public void checkout(Run<?, ?> build, Launcher launcher, FilePath workspace, TaskListener listener,
            File changelogFile, SCMRevisionState baseline) throws IOException, InterruptedException {

        // Ensures workspace is created
        workspace.mkdirs();

        listener.getLogger().println("Checking out (or updating) " + getKbName() + " from " + getServerURL());
        Date updateTimestamp = new Date();
        listener.getLogger().println("Using the following timestamp for revisions:" + updateTimestamp.toString());

        EnvVars environment = build.getEnvironment(listener);
        CommandBuilder builder = createCheckoutOrUpdateAction(workspace, environment, listener, build.getParent());

        if (!builder.perform(build, workspace, launcher, listener)) {
            listener.error("Checkout (or update) from GeneXus Server failed");
            throw new IOException("error executing checkout/update from GeneXus Server");
        }

        // Create new revision file
        GXSConnection gxs = getGXSConnection(build.getParent());
        GXSInfo currentInfo = calcCurrentInfo(workspace, listener, gxs, baseline, updateTimestamp);
        saveRevisionFile(build, currentInfo);

        if (changelogFile != null) {
            calcChangeLog(build, workspace, changelogFile, baseline, listener, gxs, currentInfo);
        }
    }

    private GXSConnection getGXSConnection(Item context) {
        String userName = "";
        String userPassword = "";

        StandardUsernamePasswordCredentials upCredentials = getServerCredentials(context);
        if (upCredentials != null) {
            userName = upCredentials.getUsername();
            userPassword = upCredentials.getPassword().getPlainText();
        }
        GXSConnection gxs = new GXSConnection(getServerURL(), userName, userPassword, getKbName(), getKbVersion());
        return gxs;
    }

    private StandardUsernamePasswordCredentials getServerCredentials(Item context) {
        return CredentialsHelper.getUsernameCredentials(context, getCredentialsId(), getServerURL());
    }

    private StandardUsernamePasswordCredentials getKbDbCredentials(Item context) {
        return CredentialsHelper.getUsernameCredentials(context, getKbDbCredentialsId(), null);
    }

    private GXSInfo calcCurrentInfo(FilePath workspace, TaskListener listener, GXSConnection gxs,
            SCMRevisionState baseline, Date updateTimestamp) throws IOException, InterruptedException {
        Date minDate = new Date(0);

        // try asking for changes after the baseline
        if (baseline instanceof GXSRevisionState) {
            Date baseDate = ((GXSRevisionState) baseline).getRevisionDate();
            if (baseDate.after(minDate)) {
                // ask for changes at or after baseDate
                GXSInfo currentInfo = calcCurrentInfo(workspace, listener, gxs, baseDate, updateTimestamp);

                if (currentInfo.revisionDate.compareTo(baseDate) >= 0) {
                    return currentInfo;
                }
                listener.getLogger().println("Found no revision on or after base line " + baseline.toString()
                        + ". Server reverted to past state?");
            }
        }

        return calcCurrentInfo(workspace, listener, gxs, minDate, updateTimestamp);
    }

    private GXSInfo calcCurrentInfo(FilePath workspace, TaskListener listener, GXSConnection gxs, Date minDate,
            Date maxDate) throws IOException, InterruptedException {
        GetLastRevisionTask getLastRevisionTask = new GetLastRevisionTask(listener, gxs, minDate, maxDate);
        return getLastRevisionTask.execute();
    }

    private void calcChangeLog(Run<?, ?> build, FilePath workspace, File changelogFile, SCMRevisionState baseline,
            TaskListener listener, GXSConnection gxs, GXSInfo currentInfo) throws IOException, InterruptedException {

        GXSRevisionState _baseline = getSafeBaseline(build, baseline);
        boolean created = false;
        if (currentInfo.revisionDate.after(_baseline.getRevisionDate())) {
            CreateLogTask createLogTask = new CreateLogTask(listener, gxs, changelogFile, _baseline.getRevisionDate(), currentInfo.revisionDate);
            created = createLogTask.execute();
        }

        if (!created) {
            createEmptyChangeLogFile(changelogFile, listener, "log");
        }
    }
    
    private void createEmptyChangeLogFile(File changelogFile, TaskListener listener, String rootElement) throws IOException {
        try (java.io.PrintWriter writer = new java.io.PrintWriter(changelogFile, "UTF-8")) {
            writer.println("<?xml version='1.0' encoding='UTF-8'?>");
            writer.println("<" + rootElement + ">");
            writer.println("</" + rootElement + ">");
        }
        listener.getLogger().println("Created empty changelog");
    }

    private GXSRevisionState getSafeBaseline(Run<?, ?> build, SCMRevisionState baseline) throws IOException {
        GXSRevisionState _baseline = GXSRevisionState.MIN_REVISION;
        if (baseline instanceof GXSRevisionState) {
            _baseline = (GXSRevisionState) baseline;
        } else if (build != null) {
            build = build.getPreviousBuild();
            if (build != null) {
                _baseline = parseRevisionFile(build, true);
            }
        }

        return _baseline;
    }

    private static void saveRevisionFile(Run<?, ?> build, GXSInfo info) throws IOException {
        saveRevisionFile(getRevisionFile(build), info);
    }

    private static void saveRevisionFile(File file, GXSInfo info) throws IOException {
        ObjectMapper mapper = new ObjectMapper();
        mapper.writeValue(file, info);
    }

    static GXSRevisionState parseRevisionFile(Run<?, ?> build, boolean findClosest) throws IOException {
        if (findClosest) {
            for (Run<?, ?> b = build; b != null; b = b.getPreviousBuild()) {
                if (getRevisionFile(b).exists()) {
                    build = b;
                    break;
                }
            }
        }

        File file = getRevisionFile(build);
        if (!file.exists()) {
            return GXSRevisionState.MIN_REVISION;
        }

        GXSInfo info = loadRevisionFile(file);
        return new GXSRevisionState(info.revision, info.revisionDate);
    }

    private static GXSInfo loadRevisionFile(File file) throws IOException {
        ObjectMapper mapper = new ObjectMapper();
        return mapper.readValue(file, GXSInfo.class);
    }

    private CommandBuilder createCheckoutOrUpdateAction(FilePath workspace, EnvVars environment, TaskListener listener, Item context) throws IOException, InterruptedException {
        if (!kbAlreadyExists(getWorkingDirectory(workspace))) {
            return createCheckoutAction(workspace, environment, listener, context);
        }

        return createUpdateAction(workspace, environment, listener, context);
    }

    private MsBuildArgumentListBuilder createBaseMsBuildArgs(FilePath workspace, EnvVars environment, TaskListener listener, Item context, String... targetNames) {
        MsBuildArgumentListBuilder msbArgs = new MsBuildArgumentListBuilder(getMsBuildFile(workspace, environment, listener));
        msbArgs.addTargets(targetNames);

        msbArgs.addProperty("GX_PROGRAM_DIR", getGxPath(workspace, environment, listener));

        StandardUsernamePasswordCredentials serverCredentials = getServerCredentials(context);
        if (serverCredentials != null) {
            msbArgs.addProperty("ServerUsername", serverCredentials.getUsername(), true);
            msbArgs.addProperty("ServerPassword", serverCredentials.getPassword().getPlainText(), true);
        }

        if (StringUtils.isNotBlank(getKbVersion())) {
            msbArgs.addProperty("ServerKbVersion", getKbVersion());
        }

        msbArgs.addProperty("WorkingDirectory", getWorkingDirectory(workspace).getRemote());

        StandardUsernamePasswordCredentials kbDbCredentials = getKbDbCredentials(context);
        if (kbDbCredentials != null) {
            msbArgs.addProperty("DbaseUseIntegratedSecurity", false);
            msbArgs.addProperty("DbaseServerUsername", kbDbCredentials.getUsername(), true);
            msbArgs.addProperty("DbaseServerPassword", kbDbCredentials.getPassword().getPlainText(), true);
        }

        return msbArgs;
    }

    private CommandBuilder createUpdateAction(FilePath workspace, EnvVars environment, TaskListener listener, Item context) throws IOException, InterruptedException {
        MsBuildArgumentListBuilder msbArgs = createBaseMsBuildArgs(workspace, environment, listener, context, "Update");

        if (StringUtils.isNotBlank(getLocalKbVersion())) {
            msbArgs.addProperty("WorkingVersion", getLocalKbVersion());
        }

        return createMsBuildAction(workspace, environment, listener, msbArgs);
    }

    private CommandBuilder createCheckoutAction(FilePath workspace, EnvVars environment, TaskListener listener, Item context) throws IOException, InterruptedException {
        MsBuildArgumentListBuilder msbArgs = createBaseMsBuildArgs(workspace, environment, listener, context, "Checkout");

        msbArgs.addProperty("ServerUrl", getServerURL());
        msbArgs.addProperty("ServerKbAlias", getKbName());
        msbArgs.addProperty("GetAllKbVersions", false);

        if (StringUtils.isNotBlank(getKbDbServerInstance())) {
            msbArgs.addProperty("DbaseServerInstance", getKbDbServerInstance());
        }

        msbArgs.addProperty("DbaseName", getSafeKbDbName(getKbName(), getKbDbName()));
        msbArgs.addProperty("CreateDbInKbFolder", isKbDbInSameFolder());

        return createMsBuildAction(workspace, environment, listener, msbArgs);
    }

    private FilePath getWorkingDirectory(FilePath workspace) {
        if (!StringUtils.isBlank(getLocalKbPath())) {
            return new FilePath(workspace, getLocalKbPath());
        }

        return workspace.child(getKbName());
    }

    private String getMsBuildFile(FilePath workspace, EnvVars environment, TaskListener listener) {
        final String teamDevMsBuildFile = "TeamDev.msbuild";
        Path teamDevPath = Paths.get(getGxPath(workspace, environment, listener), teamDevMsBuildFile);
        return teamDevPath.toString();
    }

    private CommandBuilder createMsBuildAction(FilePath workspace, EnvVars environment, TaskListener listener, MsBuildArgumentListBuilder msbArgs) throws IOException, InterruptedException {
        String msbuildExePath = ToolHelper.getToolFullPath(
                workspace,
                getMsBuildPath(workspace, environment, listener),
                "msbuild.exe");
        msbArgs.prepend(msbuildExePath);
        return new CommandBuilder(msbArgs);
    }

    private static String getSafeKbDbName(String kbName, String kbDbName) {
        if (StringUtils.isNotBlank(kbDbName)) {
            return kbDbName;
        }

        return "GX_KB_" + kbName + "_" + UUID.randomUUID().toString();
    }

    public static File getRevisionFile(Run<?, ?> build) {
        return new File(build.getRootDir(), "GXServer_revision.txt");
    }

    @Override
    @Nonnull
    public SCMRevisionState calcRevisionsFromBuild(@Nonnull Run<?, ?> build, @Nullable FilePath workspace,
            @Nullable Launcher launcher, @Nonnull TaskListener listener) throws IOException, InterruptedException {
        return parseRevisionFile(build, true);
    }

    private boolean kbAlreadyExists(FilePath workingDirectory) {
        try {
            return !(workingDirectory.list(new WildcardFileFilter("*.gxw", IOCase.INSENSITIVE)).isEmpty());
        } catch (IOException | InterruptedException ex) {
            Logger.getLogger(GXServerSCM.class.getName()).log(Level.SEVERE, null, ex);
            return false;
        }
    }

    @Override
    public String getKey() {
        StringBuilder b = new StringBuilder("gxserver");
        b.append(' ').append(serverURL);
        b.append(',').append(kbName);
        if (!StringUtils.isBlank(kbVersion)) {
            b.append(',').append(kbVersion);
        }
        return b.toString();
    }

    @Extension
    public static final class DescriptorImpl extends SCMDescriptor<GXServerSCM> {

        public static final String DEFAULT_GENEXUS_PATH = "C:\\Program Files (x86)\\GeneXus\\GeneXus18";
        public static final String DEFAULT_SERVER_URL = "https://sandbox.genexusserver.com/v18";

        @Override
        public boolean isApplicable(Job project) {
            return true;
        }

        public DescriptorImpl() {
            super(GXServerSCM.class, null);
            load();
        }

        @Override
        public SCM newInstance(@Nullable StaplerRequest req, @Nonnull JSONObject formData) throws FormException {
            return super.newInstance(req, formData);
        }

        @Override
        public String getDisplayName() {
            return "GeneXus Server";
        }

        @Override
        public boolean configure(StaplerRequest req, JSONObject formData) throws FormException {
            save();
            return super.configure(req, formData);
        }

        @RequirePOST
        public ListBoxModel doFillGxInstallationIdItems() {
            ListBoxModel items = new ListBoxModel();
            items.add("(Custom)", "");
            // Only show configured installations from GeneXus Installations section
            for (GeneXus18Installation installation : GeneXus18Installation.getInstallations()) {
                items.add(installation.getName(), installation.getName());
            }
            return items;
        }

        @RequirePOST
        public ListBoxModel doFillCredentialsIdItems(@AncestorInPath Item item, @QueryParameter String credentialsId,
                @QueryParameter String serverURL) {
            StandardListBoxModel result = new StandardListBoxModel();
            if (!userCanSelect(item)) {
                return result;
            }

            return CredentialsHelper.getCredentialsList(item, credentialsId, serverURL);
        }

        @RequirePOST
        public ListBoxModel doFillKbDbCredentialsIdItems(@AncestorInPath Item item,
                @QueryParameter String kbDbCredentialsId, @QueryParameter String kbDbServerInstance) {
            StandardListBoxModel result = new StandardListBoxModel();
            if (!userCanSelect(item)) {
                return result;
            }

            return CredentialsHelper.getCredentialsList(item, kbDbCredentialsId, null);
        }

        private Boolean userCanSelect(Item item) {
            if (item == null) {
                return Jenkins.get().hasPermission(Jenkins.ADMINISTER);
            }

            return (item.hasPermission(Item.EXTENDED_READ) || item.hasPermission(CredentialsProvider.USE_ITEM));
        }

        @RequirePOST
        public FormValidation doCheckServerURL(@QueryParameter String value) {
            String url = Util.fixEmptyAndTrim(value);
            if (url == null) {
                return FormValidation.error("Server URL is required");
            }

            try {
                new URL(url);
            } catch (MalformedURLException ex) {
                return FormValidation.error("Invalid Server URL. " + ex.getMessage());
            }

            return FormValidation.ok();
        }

        @RequirePOST
        public FormValidation doCheckCredentialsId(@AncestorInPath Item item, @QueryParameter String value,
                @QueryParameter String serverURL) {
            if (!userCanSelect(item)) {
                return FormValidation.ok();
            }

            if (value == null || value.isEmpty()) {
                return FormValidation.ok();
            }

            String url = Util.fixEmptyAndTrim(serverURL);
            if (url == null) {
                return FormValidation.ok();
            }

            try {
                StandardUsernamePasswordCredentials credentials = CredentialsHelper.getUsernameCredentials(item, value, url);
                if (credentials == null) {
                    return FormValidation.error("Cannot find currently selected credentials");
                }
            } catch (Exception e) {
                return FormValidation.error("Unable to access the repository");
            }

            return FormValidation.ok();
        }

        public FormValidation doCheckKbDbServerInstance(@QueryParameter String value) {
            return FormValidation.ok();
        }

        @RequirePOST
        public FormValidation doCheckKbDbCredentialsId(@AncestorInPath Item item, @QueryParameter String value,
                @QueryParameter String kBDbServerInstance) {
            if (!userCanSelect(item)) {
                return FormValidation.ok();
            }

            if (value == null || value.isEmpty()) {
                return FormValidation.ok();
            }

            try {
                StandardUsernamePasswordCredentials credentials = CredentialsHelper.getUsernameCredentials(item, value, null);
                if (credentials == null) {
                    return FormValidation.error("Cannot find currently selected credentials");
                }
            } catch (Exception e) {
                return FormValidation.error("Unable to access the server");
            }

            return FormValidation.ok();
        }
    }

    private static final Logger LOGGER = Logger.getLogger(GXServerSCM.class.getName());
}