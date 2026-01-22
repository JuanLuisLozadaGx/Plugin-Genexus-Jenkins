package org.jenkinsci.plugins.genexus18.scm;

import hudson.model.TaskListener;
import java.io.IOException;
import java.util.Date;
import java.util.logging.Level;
import java.util.logging.Logger;
import com.genexus.gxserver.client.info.RevisionInfo;
import com.genexus.gxserver.client.clients.RevisionsQuery;
import com.genexus.gxserver.client.clients.TeamWorkService2Client;

public class GetLastRevisionTask {

    private final TaskListener listener;
    private final GXSConnection gxsConnection;
    private final Date fromTimestamp;
    private final Date toTimestamp;

    public GetLastRevisionTask(TaskListener listener, GXSConnection gxsConnection) {
        this(listener, gxsConnection, null, null);
    }

    public GetLastRevisionTask(TaskListener listener, GXSConnection gxsConnection, Date fromTimestamp, Date toTimestamp) {
        this.listener = listener;
        this.gxsConnection = gxsConnection;
        this.fromTimestamp = DateUtils.cloneIfNotNull(fromTimestamp);
        this.toTimestamp = DateUtils.cloneIfNotNull(toTimestamp);
    }

    public GXSInfo execute() throws IOException, InterruptedException {
        return getLatestRevisionInfo();
    }

    private GXSInfo getLatestRevisionInfo() throws IOException {
        try {
            TeamWorkService2Client twClient = new TeamWorkService2Client(
                    gxsConnection.getServerURL(),
                    gxsConnection.getUserName(),
                    gxsConnection.getUserPassword()
            );

            RevisionsQuery query = new RevisionsQuery(twClient, gxsConnection.getKbName(), gxsConnection.getKbVersion(), fromTimestamp, toTimestamp);

            RevisionInfo latestRevision = query.getFirstItem();
            if (latestRevision == null) {
                return new GXSInfo(gxsConnection, 0, new Date(0));
            }

            return new GXSInfo(gxsConnection, latestRevision.id, latestRevision.date);
        } catch (IOException ex) {
            Logger.getLogger(GetLastRevisionTask.class.getName()).log(Level.SEVERE, null, ex);
            throw new IOException("Error checking for last revision", ex);
        }
    }

    private static final long serialVersionUID = 1L;
}