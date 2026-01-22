package org.jenkinsci.plugins.genexus18.helpers;

import com.cloudbees.plugins.credentials.CredentialsProvider;
import com.cloudbees.plugins.credentials.common.StandardListBoxModel;
import com.cloudbees.plugins.credentials.common.StandardUsernamePasswordCredentials;
import com.cloudbees.plugins.credentials.domains.DomainRequirement;
import hudson.model.Item;
import hudson.security.ACL;
import jenkins.model.Jenkins;
import org.apache.commons.lang3.StringUtils;

import java.util.Collections;
import java.util.List;

/**
 * Helper class for managing Jenkins credentials in GeneXus plugin
 */
public class CredentialsHelper {

    private CredentialsHelper() {
        // Utility class
    }

    /**
     * Retrieves username/password credentials by ID
     */
    public static StandardUsernamePasswordCredentials getUsernameCredentials(Item context, String credentialsId, String serverUrl) {
        if (StringUtils.isBlank(credentialsId)) {
            return null;
        }

        List<DomainRequirement> domainRequirements = Collections.emptyList();
        if (StringUtils.isNotBlank(serverUrl)) {
            // Could add domain requirements based on server URL if needed
        }

        List<StandardUsernamePasswordCredentials> credentials = CredentialsProvider.lookupCredentials(
            StandardUsernamePasswordCredentials.class,
            context,
            null,
            domainRequirements
        );

        for (StandardUsernamePasswordCredentials credential : credentials) {
            if (credentialsId.equals(credential.getId())) {
                return credential;
            }
        }

        return null;
    }

    /**
     * Gets a list of available credentials for dropdown selection
     */
    public static StandardListBoxModel getCredentialsList(Item context, String currentCredentialsId, String serverUrl) {
        StandardListBoxModel result = new StandardListBoxModel();
        
        if (context == null) {
            if (!Jenkins.get().hasPermission(Jenkins.ADMINISTER)) {
                result.includeCurrentValue(currentCredentialsId);
                return result;
            }
        } else {
            if (!context.hasPermission(Item.EXTENDED_READ) && !context.hasPermission(CredentialsProvider.USE_ITEM)) {
                result.includeCurrentValue(currentCredentialsId);
                return result;
            }
        }

        List<DomainRequirement> domainRequirements = Collections.emptyList();
        
        // Add empty option
        result.includeEmptyValue();
        
        // Get all available username/password credentials
        List<StandardUsernamePasswordCredentials> credentials = CredentialsProvider.lookupCredentials(
            StandardUsernamePasswordCredentials.class,
            context,
            null,
            domainRequirements
        );
        
        for (StandardUsernamePasswordCredentials credential : credentials) {
            String id = credential.getId();
            String description = credential.getDescription();
            String displayName = StringUtils.isNotBlank(description) ? 
                credential.getUsername() + " (" + description + ")" : credential.getUsername();
            result.add(displayName, id);
        }
        
        // Include current value if not already present
        result.includeCurrentValue(currentCredentialsId);
        
        return result;
    }

    /**
     * Validates that credentials exist and are accessible
     */
    public static boolean validateCredentials(Item context, String credentialsId, String serverUrl) {
        if (StringUtils.isBlank(credentialsId)) {
            return true; // Optional credentials
        }
        
        return getUsernameCredentials(context, credentialsId, serverUrl) != null;
    }
}