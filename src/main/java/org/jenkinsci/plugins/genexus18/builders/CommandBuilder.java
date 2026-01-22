package org.jenkinsci.plugins.genexus18.builders;

import hudson.EnvVars;
import hudson.FilePath;
import hudson.Launcher;
import hudson.model.Run;
import hudson.model.TaskListener;
import hudson.util.ArgumentListBuilder;
import java.io.IOException;
import org.jenkinsci.plugins.genexus18.helpers.MsBuildArgumentListBuilder;

public class CommandBuilder {
    
    private final ArgumentListBuilder args;
    
    public CommandBuilder(ArgumentListBuilder args) {
        this.args = args.clone();
    }
    
    public CommandBuilder(MsBuildArgumentListBuilder msbuildArgs) {
        this.args = msbuildArgs.build();
    }
    
    public boolean perform(Run<?, ?> build, FilePath workspace, Launcher launcher, TaskListener listener) 
            throws IOException, InterruptedException {
        
        listener.getLogger().println("Executing: " + args.toString());
        
        EnvVars env = build.getEnvironment(listener);
        
        int exitCode = launcher.launch()
                .cmds(args)
                .envs(env)
                .pwd(workspace)
                .stdout(listener.getLogger())
                .stderr(listener.getLogger())
                .join();
        
        if (exitCode == 0) {
            listener.getLogger().println("Command executed successfully");
            return true;
        } else {
            listener.getLogger().println("Command failed with exit code: " + exitCode);
            return false;
        }
    }
    
    public ArgumentListBuilder getArgs() {
        return args.clone();
    }
}