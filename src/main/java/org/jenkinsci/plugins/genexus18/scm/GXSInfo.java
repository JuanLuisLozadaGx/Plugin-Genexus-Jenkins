package org.jenkinsci.plugins.genexus18.scm;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.io.Serializable;
import java.util.Date;

public class GXSInfo implements Serializable {
    private static final long serialVersionUID = 1L;

    public final int revision;
    public final Date revisionDate;
    public final String serverURL;
    public final String kbName;
    public final String kbVersion;

    @JsonCreator
    public GXSInfo(@JsonProperty("revision") int revision, @JsonProperty("revisionDate") Date revisionDate) {
        this.revision = revision;
        this.revisionDate = new Date(revisionDate.getTime());
        this.serverURL = null;
        this.kbName = null;
        this.kbVersion = null;
    }

    public GXSInfo(GXSConnection connection, int revision, Date revisionDate) {
        this.revision = revision;
        this.revisionDate = new Date(revisionDate.getTime());
        this.serverURL = connection.getServerURL();
        this.kbName = connection.getKbName();
        this.kbVersion = connection.getKbVersion();
    }

    @Override
    public String toString() {
        return "GXSInfo{" + "revision=" + revision + ", revisionDate=" + revisionDate + '}';
    }

    @Override
    public int hashCode() {
        int hash = 7;
        hash = 41 * hash + this.revision;
        return hash;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (obj == null) {
            return false;
        }
        if (getClass() != obj.getClass()) {
            return false;
        }
        final GXSInfo other = (GXSInfo) obj;
        if (this.revision != other.revision) {
            return false;
        }
        return true;
    }
}