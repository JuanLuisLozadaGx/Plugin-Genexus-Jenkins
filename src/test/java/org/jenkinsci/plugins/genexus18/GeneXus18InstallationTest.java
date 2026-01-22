package org.jenkinsci.plugins.genexus18;

import hudson.tools.ToolInstallation;
import org.junit.Rule;
import org.junit.Test;
import org.jvnet.hudson.test.JenkinsRule;

import static org.junit.Assert.*;

/**
 * Basic test cases for GeneXusInstallation
 */
public class GeneXus18InstallationTest {

    @Rule
    public JenkinsRule jenkins = new JenkinsRule();

    @Test
    public void testDefaultInstallation() {
        // Test that default installation can be created
        GeneXus18Installation installation = GeneXus18Installation.getDefaultInstallation();
        assertNotNull("Default installation should be created", installation);
        assertEquals("Default installation should have correct name", 
            GeneXus18Installation.DEFAULT, installation.getName());
        assertEquals("Default installation should have correct path", 
            GeneXus18Installation.DEFAULT_INSTALLATION_PATH, installation.getHome());
    }

    @Test
    public void testInstallationConfiguration() {
        // Test installation with custom configuration
        String name = "Test GX18";
        String home = "C:\\GeneXus\\Test";
        String msBuildId = "MSBuild-Test";
        String version = "Update 14";

        GeneXus18Installation installation = new GeneXus18Installation(
            name, home, msBuildId, version);

        assertEquals(name, installation.getName());
        assertEquals(home, installation.getHome());
        assertEquals(msBuildId, installation.getMsBuildInstallationId());
        assertEquals(version, installation.getVersion());
    }

    @Test
    public void testDescriptor() {
        // Test that descriptor is properly registered
        GeneXus18Installation.DescriptorImpl descriptor = 
            ToolInstallation.all().get(GeneXus18Installation.DescriptorImpl.class);
        
        assertNotNull("Descriptor should be registered", descriptor);
        assertEquals("GeneXus", descriptor.getDisplayName());
    }
}