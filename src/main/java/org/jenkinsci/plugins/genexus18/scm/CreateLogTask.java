package org.jenkinsci.plugins.genexus18.scm;

import hudson.model.TaskListener;
import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.Date;
import java.util.logging.Level;
import java.util.logging.Logger;
import com.genexus.gxserver.client.info.RevisionInfo;
import com.genexus.gxserver.client.clients.RevisionsQuery;
import com.genexus.gxserver.client.clients.TeamWorkService2Client;

public class CreateLogTask {

    private final TaskListener listener;
    private final GXSConnection gxsConnection;
    private final File changelogFile;
    private final Date fromTimestamp;
    private final Date toTimestamp;

    public CreateLogTask(TaskListener listener, GXSConnection gxsConnection, File changelogFile, Date fromTimestamp, Date toTimestamp) {
        this.listener = listener;
        this.gxsConnection = gxsConnection;
        this.changelogFile = changelogFile;
        this.fromTimestamp = DateUtils.cloneIfNotNull(fromTimestamp);
        this.toTimestamp = DateUtils.cloneIfNotNull(toTimestamp);
    }

    public boolean execute() throws IOException, InterruptedException {
        try {
            TeamWorkService2Client twClient = new TeamWorkService2Client(
                    gxsConnection.getServerURL(),
                    gxsConnection.getUserName(),
                    gxsConnection.getUserPassword()
            );

            RevisionsQuery query = new RevisionsQuery(twClient, gxsConnection.getKbName(), gxsConnection.getKbVersion(), fromTimestamp, toTimestamp);

            try (PrintWriter writer = new PrintWriter(changelogFile, "UTF-8")) {
                writer.println("<?xml version='1.0' encoding='UTF-8'?>");
                writer.println("<changelog>");

                for (RevisionInfo revision : query) {
                    writer.println("  <logentry revision=\"" + revision.id + "\">");
                    writer.println("    <author>" + escapeXml(revision.author) + "</author>");
                    writer.println("    <date>" + revision.date + "</date>");
                    writer.println("    <msg>" + escapeXml(revision.comment) + "</msg>");
                    writer.println("  </logentry>");
                }

                writer.println("</changelog>");
            }

            return true;
        } catch (IOException ex) {
            Logger.getLogger(CreateLogTask.class.getName()).log(Level.SEVERE, null, ex);
            return false;
        }
    }

    private String escapeXml(String text) {
        if (text == null) return "";
        
        return text.replace("&", "&amp;")
                  .replace("<", "&lt;")
                  .replace(">", "&gt;")
                  .replace("\"", "&quot;")
                  .replace("'", "&apos;");
    }
}