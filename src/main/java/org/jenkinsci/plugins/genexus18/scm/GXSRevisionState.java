package org.jenkinsci.plugins.genexus18.scm;

import hudson.scm.SCMRevisionState;
import java.io.Serializable;
import java.util.Date;

public class GXSRevisionState extends SCMRevisionState implements Serializable {
    private static final long serialVersionUID = 1L;

    public static final GXSRevisionState MIN_REVISION = new GXSRevisionState(0, new Date(0));

    private final int revision;
    private final Date revisionDate;

    public GXSRevisionState(int revision, Date revisionDate) {
        this.revision = revision;
        this.revisionDate = new Date(revisionDate.getTime());
    }

    public int getRevision() {
        return revision;
    }

    public Date getRevisionDate() {
        return new Date(revisionDate.getTime());
    }

    @Override
    public String toString() {
        return "GXSRevisionState{" + "revision=" + revision + ", revisionDate=" + revisionDate + '}';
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
        final GXSRevisionState other = (GXSRevisionState) obj;
        if (this.revision != other.revision) {
            return false;
        }
        return true;
    }
}