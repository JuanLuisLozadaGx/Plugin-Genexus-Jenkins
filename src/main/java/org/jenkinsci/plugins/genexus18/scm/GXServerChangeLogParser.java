package org.jenkinsci.plugins.genexus18.scm;

import hudson.model.Run;
import hudson.scm.ChangeLogParser;
import hudson.scm.ChangeLogSet;
import hudson.scm.EditType;
import hudson.scm.RepositoryBrowser;
import org.xml.sax.SAXException;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

/**
 * Parser for GXServer changelog files
 */
public class GXServerChangeLogParser extends ChangeLogParser {

    private static final Logger LOGGER = Logger.getLogger(GXServerChangeLogParser.class.getName());

    @Override
    public ChangeLogSet<? extends ChangeLogSet.Entry> parse(Run build, RepositoryBrowser<?> browser, File changelogFile) 
            throws IOException, SAXException {
        
        List<GXServerChangeLogEntry> entries = new ArrayList<>();
        
        try {
            if (changelogFile.exists() && changelogFile.length() > 0) {
                entries = parseChangelogFile(changelogFile);
            }
        } catch (Exception e) {
            LOGGER.log(Level.WARNING, "Failed to parse GXServer changelog", e);
        }
        
        return new GXServerChangeLogSet(build, browser, entries);
    }

    private List<GXServerChangeLogEntry> parseChangelogFile(File changelogFile) 
            throws ParserConfigurationException, SAXException, IOException {
        
        List<GXServerChangeLogEntry> entries = new ArrayList<>();
        
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        DocumentBuilder builder = factory.newDocumentBuilder();
        Document doc = builder.parse(changelogFile);
        
        NodeList changeNodes = doc.getElementsByTagName("change");
        
        for (int i = 0; i < changeNodes.getLength(); i++) {
            Node changeNode = changeNodes.item(i);
            if (changeNode.getNodeType() == Node.ELEMENT_NODE) {
                Element changeElement = (Element) changeNode;
                
                String revision = getElementText(changeElement, "revision");
                String author = getElementText(changeElement, "author");
                String message = getElementText(changeElement, "message");
                String timestampStr = getElementText(changeElement, "timestamp");
                
                long timestamp = 0;
                try {
                    if (timestampStr != null) {
                        timestamp = Long.parseLong(timestampStr);
                    }
                } catch (NumberFormatException e) {
                    LOGGER.log(Level.WARNING, "Invalid timestamp in changelog: " + timestampStr, e);
                }
                
                List<String> affectedPaths = parseAffectedPaths(changeElement);
                
                GXServerChangeLogEntry entry = new GXServerChangeLogEntry(revision, author, message, timestamp, affectedPaths);
                entries.add(entry);
            }
        }
        
        return entries;
    }

    private String getElementText(Element parent, String tagName) {
        NodeList nodes = parent.getElementsByTagName(tagName);
        if (nodes.getLength() > 0) {
            Node node = nodes.item(0);
            return node.getTextContent();
        }
        return null;
    }

    private List<String> parseAffectedPaths(Element changeElement) {
        List<String> paths = new ArrayList<>();
        
        NodeList pathNodes = changeElement.getElementsByTagName("path");
        for (int i = 0; i < pathNodes.getLength(); i++) {
            Node pathNode = pathNodes.item(i);
            if (pathNode.getNodeType() == Node.ELEMENT_NODE) {
                String path = pathNode.getTextContent();
                if (path != null && !path.trim().isEmpty()) {
                    paths.add(path.trim());
                }
            }
        }
        
        return paths;
    }

    /**
     * ChangeLogSet implementation for GXServer
     */
    public static class GXServerChangeLogSet extends ChangeLogSet<GXServerChangeLogEntry> {
        private final List<GXServerChangeLogEntry> entries;

        public GXServerChangeLogSet(Run<?, ?> build, RepositoryBrowser<?> browser, List<GXServerChangeLogEntry> entries) {
            super(build, browser);
            this.entries = entries != null ? entries : new ArrayList<>();
        }

        @Override
        public boolean isEmptySet() {
            return entries.isEmpty();
        }

        public Object[] toArray() {
            return entries.toArray();
        }

        @Override
        public java.util.Iterator<GXServerChangeLogEntry> iterator() {
            return entries.iterator();
        }

        @Override
        public String getKind() {
            return "gxserver";
        }
    }

    /**
     * Individual changelog entry for GXServer
     */
    public static class GXServerChangeLogEntry extends ChangeLogSet.Entry {
        private final String revision;
        private final String author;
        private final String message;
        private final long timestamp;
        private final List<String> affectedPaths;

        public GXServerChangeLogEntry(String revision, String author, String message, long timestamp, List<String> affectedPaths) {
            this.revision = revision;
            this.author = author;
            this.message = message;
            this.timestamp = timestamp;
            this.affectedPaths = affectedPaths != null ? affectedPaths : new ArrayList<>();
        }

        @Override
        public Collection<String> getAffectedPaths() {
            return new ArrayList<>(affectedPaths);
        }

        @Override
        public hudson.model.User getAuthor() {
            return hudson.model.User.getOrCreateByIdOrFullName(author != null ? author : "unknown");
        }

        @Override
        public String getMsg() {
            return message != null ? message : "";
        }

        @Override
        public String getCommitId() {
            return revision;
        }

        @Override
        public long getTimestamp() {
            return timestamp;
        }

        public String getRevision() {
            return revision;
        }

        public List<String> getAffectedPathsList() {
            return new ArrayList<>(affectedPaths);
        }

        @Override
        public Collection<? extends ChangeLogSet.AffectedFile> getAffectedFiles() {
            List<ChangeLogSet.AffectedFile> files = new ArrayList<>();
            for (String path : affectedPaths) {
                files.add(new GXServerAffectedFile(path));
            }
            return files;
        }
    }

    /**
     * Affected file implementation for GXServer
     */
    public static class GXServerAffectedFile implements ChangeLogSet.AffectedFile {
        private final String path;

        public GXServerAffectedFile(String path) {
            this.path = path;
        }

        @Override
        public String getPath() {
            return path;
        }

        @Override
        public EditType getEditType() {
            // For simplicity, assume all changes are edits
            // In a real implementation, this could be determined from GXServer metadata
            return EditType.EDIT;
        }
    }
}