/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.frameworks.auditlog;

import org.odpi.openmetadata.frameworks.auditlog.messagesets.AuditLogMessageDefinition;
import org.odpi.openmetadata.frameworks.auditlog.messagesets.AuditLogRecordSeverity;
import org.odpi.openmetadata.frameworks.auditlog.requestid.RequestId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.lang.ref.WeakReference;
import java.util.*;

/**
 * AuditLog is the superclass of audit log implementations.  It is concrete
 * and so can be used directly as well.
 */
public class AuditLog extends MessageFormatter
{
    private static final Logger log = LoggerFactory.getLogger(AuditLog.class);

    private static final RequestId requestId = new RequestId();

    private final AuditLogDestination        destination;          /* Initialized in the constructor */
    private final AuditLogReportingComponent reportingComponent;   /* Initialized in the constructor */

    /*
     * Children are held weakly.  A child is used by the component it was created for, and many components (for
     * example the connectors inside every REST client) are dropped without being disconnected.  Holding their
     * audit logs strongly kept every one of them for the life of the server.  A child stays in this audit log's
     * report for as long as its component is reachable, or until it is released.
     */
    private final List<WeakReference<AuditLog>> childAuditLogs = new ArrayList<>();   /* Guarded by synchronizing on itself */
    protected AuditLogActivity          auditLogActivity       = new AuditLogActivity();

    /*
     * The audit log that created this one with createNewAuditLog(), so release() can remove it from its parent.
     */
    private volatile AuditLog parentAuditLog = null;


    /**
     * Typical constructor: each component using the audit log will create their own AuditLog instance and
     * will push log records to it.
     *
     * @param destination destination for the log records
     * @param componentId numerical identifier for the component
     * @param componentDevelopmentStatus  development status
     * @param componentName display name for the component
     * @param componentDescription description of the component
     * @param componentWikiURL link to more information
     */
    public AuditLog(AuditLogDestination        destination,
                    int                        componentId,
                    ComponentDevelopmentStatus componentDevelopmentStatus,
                    String                     componentName,
                    String                     componentDescription,
                    String                     componentWikiURL)
    {
        this.destination = destination;
        this.reportingComponent = new AuditLogReportingComponent(componentId,
                                                                 componentDevelopmentStatus,
                                                                 componentName,
                                                                 componentDescription,
                                                                 componentWikiURL);
    }


    /**
     * Constructor used to create the root audit log for a process/server
     *
     * @param destination  new logging destination
     * @param reportingComponent information about the component that will use this instance of the audit log.
     */
    public AuditLog(AuditLogDestination  destination,
                    ComponentDescription reportingComponent)
    {
        this.destination = destination;
        this.reportingComponent = new AuditLogReportingComponent(reportingComponent.getComponentId(),
                                                                 reportingComponent.getComponentDevelopmentStatus(),
                                                                 reportingComponent.getComponentName(),
                                                                 reportingComponent.getComponentDescription(),
                                                                 reportingComponent.getComponentWikiURL());
    }


    /**
     * Clone request is used to create an audit log for a component outside the OMRS.
     *
     * @param componentId numerical identifier for the component
     * @param componentDevelopmentStatus  development status
     * @param componentName display name for the component
     * @param componentDescription description of the component
     * @param componentWikiURL link to more information
     * @return new logging destination
     */
    public AuditLog  createNewAuditLog(int                        componentId,
                                       ComponentDevelopmentStatus componentDevelopmentStatus,
                                       String                     componentName,
                                       String                     componentDescription,
                                       String                     componentWikiURL)
    {
        AuditLog childAuditLog = new AuditLog(destination,
                                              componentId,
                                              componentDevelopmentStatus,
                                              componentName,
                                              componentDescription,
                                              componentWikiURL);

        log.debug("New audit log for component {}", componentName);
        addChildAuditLog(childAuditLog);

        return childAuditLog;
    }


    /**
     * Add an audit log created by this audit log to its list of children, so that it is included in this
     * audit log's report.
     *
     * @param childAuditLog new child audit log
     */
    protected void addChildAuditLog(AuditLog childAuditLog)
    {
        if (childAuditLog != null)
        {
            childAuditLog.parentAuditLog = this;

            synchronized (childAuditLogs)
            {
                childAuditLogs.removeIf(child -> child.get() == null);
                childAuditLogs.add(new WeakReference<>(childAuditLog));
            }
        }
    }


    /**
     * Remove a child audit log from this audit log.  Its activity is no longer included in this audit log's report,
     * and it can be garbage collected once its component no longer uses it.  Records logged through the child
     * audit log after it is released still go to the destination.
     *
     * @param childAuditLog child audit log to release
     */
    public void releaseChildAuditLog(AuditLog childAuditLog)
    {
        if (childAuditLog != null)
        {
            synchronized (childAuditLogs)
            {
                childAuditLogs.removeIf(child -> (child.get() == null) || (child.get() == childAuditLog));
            }

            if (childAuditLog.parentAuditLog == this)
            {
                childAuditLog.parentAuditLog = null;
            }
        }
    }


    /**
     * Release this audit log from the audit log that created it.  This is called when the component using
     * this audit log is shutting down, so it leaves the parent's report straight away rather than when it is
     * garbage collected.  It does nothing if this audit log has no parent or has already been released.
     */
    public void release()
    {
        AuditLog parent = parentAuditLog;

        if (parent != null)
        {
            parent.releaseChildAuditLog(this);
        }
    }


    /**
     * Constructor used to create the root audit log for OMRS
     *
     * @param childComponent information about the component that will use this instance of the audit log.
     * @return new logging destination
     */
    public AuditLog  createNewAuditLog(ComponentDescription childComponent)
    {
        return createNewAuditLog(childComponent.getComponentId(),
                                 childComponent.getComponentDevelopmentStatus(),
                                 childComponent.getComponentName(),
                                 childComponent.getComponentDescription(),
                                 childComponent.getComponentWikiURL());
    }


    /**
     * Log an audit log message.
     *
     * @param actionDescription short description of the activity
     * @param messageDefinition message content to log
     */
    public void logMessage(String                    actionDescription,
                           AuditLogMessageDefinition messageDefinition)
    {
        this.storeLogRecord(actionDescription, messageDefinition, null, null);
    }


    /**
     * Log an audit log message.
     *
     * @param actionDescription short description of the activity
     * @param messageDefinition message content to log
     * @param additionalInformation supporting information
     */
    public void logMessage(String                    actionDescription,
                           AuditLogMessageDefinition messageDefinition,
                           String                    additionalInformation)
    {
        List<String> additionalInformationArray = null;

        if (additionalInformation != null)
        {
            additionalInformationArray = new ArrayList<>();
            additionalInformationArray.add(additionalInformation);
        }

        this.storeLogRecord(actionDescription, messageDefinition, additionalInformationArray, null);
    }


    /**
     * Log an audit log message.
     *
     * @param actionDescription short description of the activity
     * @param messageDefinition message content to log
     * @param additionalInformation supporting information
     */
    public void logMessage(String                    actionDescription,
                           AuditLogMessageDefinition messageDefinition,
                           List<String>              additionalInformation)
    {
        this.storeLogRecord(actionDescription, messageDefinition, additionalInformation, null);
    }


    /**
     * Log an audit log message associated with a caught exception.
     *
     * @param actionDescription short description of the activity
     * @param messageDefinition message content to log
     * @param caughtException the exception associated with the message
     */
    public void logException(String                    actionDescription,
                             AuditLogMessageDefinition messageDefinition,
                             Throwable                 caughtException)
    {
        this.storeLogRecord(actionDescription, messageDefinition, null, caughtException);
    }


    /**
     * Log an audit log message associated with a caught exception.
     *
     * @param actionDescription short description of the activity
     * @param messageDefinition message content to log
     * @param additionalInformation supporting information
     * @param caughtException the exception associated with the message
     */
    public void logException(String                    actionDescription,
                             AuditLogMessageDefinition messageDefinition,
                             String                    additionalInformation,
                             Throwable                 caughtException)
    {
        List<String> additionalInformationArray = null;

        if (additionalInformation != null)
        {
            additionalInformationArray = new ArrayList<>();
            additionalInformationArray.add(additionalInformation);
        }

        this.storeLogRecord(actionDescription, messageDefinition, additionalInformationArray, caughtException);
    }


    /**
     * Log an audit log message associated with a caught exception.
     *
     * @param actionDescription short description of the activity
     * @param messageDefinition message content to log
     * @param additionalInformation supporting information
     * @param caughtException the exception associated with the message
     */
    public void logException(String                    actionDescription,
                             AuditLogMessageDefinition messageDefinition,
                             List<String>              additionalInformation,
                             Throwable                 caughtException)
    {
        this.storeLogRecord(actionDescription, messageDefinition, additionalInformation, caughtException);
    }


    /**
     * Build a log record and pass it to the destination if it is set up.
     *
     * @param actionDescription short description of the activity
     * @param messageDefinition message content to log
     * @param additionalInformation supporting information
     * @param caughtException the exception associated with the message
     */
    private void storeLogRecord(String                    actionDescription,
                                AuditLogMessageDefinition messageDefinition,
                                List<String>              additionalInformation,
                                Throwable                 caughtException)
    {
        if (destination != null)
        {
            destination.addLogRecord(
                    this.createLogRecord(actionDescription,
                                         messageDefinition,
                                         additionalInformation,
                                         caughtException));
        }
    }


    /**
     * Turn the message parameters into a log record.
     *
     * @param actionDescription short description of the activity
     * @param messageDefinition message content to log
     * @param additionalInformation supporting information
     * @param caughtException the exception associated with the message
     * @return filled out log record.
     */
    private AuditLogRecord createLogRecord(String                    actionDescription,
                                           AuditLogMessageDefinition messageDefinition,
                                           List<String>              additionalInformation,
                                           Throwable                 caughtException)
    {
        AuditLogRecord logRecord = new AuditLogRecord();

        logRecord.setGUID(UUID.randomUUID().toString());
        logRecord.setTimeStamp(new Date());

        if (destination != null)
        {
            logRecord.setOriginatorProperties(destination.getOriginatorProperties());
        }

        logRecord.setOriginatorComponent(reportingComponent);
        logRecord.setActionDescription(actionDescription);
        logRecord.setThreadId(Thread.currentThread().threadId());
        logRecord.setThreadName(Thread.currentThread().getName());
        logRecord.setRequestId(requestId.getRequestId());

        if (messageDefinition != null)
        {
            AuditLogRecordSeverity severity = messageDefinition.getSeverity();

            if (severity != null)
            {
                logRecord.setSeverityCode(severity.getOrdinal());
                logRecord.setSeverity(severity.getName());

                auditLogActivity.countRecord(severity.getOrdinal(), severity.getName());
            }

            logRecord.setMessageId(messageDefinition.getMessageId());
            logRecord.setMessageText(this.getFormattedMessageText(messageDefinition));
            logRecord.setMessageParameters(messageDefinition.getMessageParams());
            logRecord.setSystemAction(messageDefinition.getSystemAction());
            logRecord.setUserAction(messageDefinition.getUserAction());
            logRecord.setMessageURL(messageDefinition.getURL());
        }

        logRecord.setAdditionalInformation(additionalInformation);

        if (caughtException != null)
        {
            logRecord.setExceptionClassName(caughtException.getClass().getName());
            logRecord.setExceptionMessage(caughtException.getMessage());

            StringWriter stackTrace = new StringWriter();
            caughtException.printStackTrace(new PrintWriter(stackTrace));

            logRecord.setExceptionStackTrace(stackTrace.toString());
        }

        return logRecord;
    }


    /**
     * Return the map of properties used to describe the originator process/server.
     *
     * @return map of name-value pairs
     */
    public Map<String, String> getOriginatorProperties()
    {
        if (destination != null)
        {
            return destination.getOriginatorProperties();
        }

        return null;
    }


    /**
     * Return a report describing the audit log's properties and activity.
     *
     * @return audit log report structure
     */
    public AuditLogReport getReport()
    {
        AuditLogReport report = new AuditLogReport();

        report.setReportingComponent(reportingComponent);

        List<AuditLog> currentChildAuditLogs = new ArrayList<>();

        synchronized (childAuditLogs)
        {
            for (WeakReference<AuditLog> child : childAuditLogs)
            {
                AuditLog childAuditLog = child.get();

                if (childAuditLog != null)
                {
                    currentChildAuditLogs.add(childAuditLog);
                }
            }
        }

        if (! currentChildAuditLogs.isEmpty())
        {
            List<AuditLogReport>  nestedReports = new ArrayList<>();

            for (AuditLog auditLog : currentChildAuditLogs)
            {
                if (auditLog != null)
                {
                    nestedReports.add(auditLog.getReport());
                }
            }

            if (! nestedReports.isEmpty())
            {
                report.setChildAuditLogReports(nestedReports);
            }
        }

        report.setSeverityIdentification(auditLogActivity.getSeverityIdentificationMap());
        report.setSeverityCount(auditLogActivity.getSeverityCountMap());

        return report;
    }


    /**
     * Count up the number of records of each severity logged by a component.
     */
    public static class AuditLogActivity
    {
        private final  Map<Integer, List<String>> severityIdentificationMap = new HashMap<>();
        private final Map<Integer, Integer>      severityCountMap          = new HashMap<>();

        /**
         * Update the maps with information about another log record.
         *
         * @param severityCode severity code of the message
         * @param severityName name associated with the severity code
         */
        public synchronized void countRecord(int    severityCode,
                                             String severityName)
        {
            if (severityIdentificationMap.containsKey(severityCode))
            {
                List<String>   severityNames = severityIdentificationMap.get(severityCode);

                if (! severityNames.contains(severityName))
                {
                    severityNames.add(severityName);
                    severityIdentificationMap.put(severityCode, severityNames);
                }
            }
            else
            {
                List<String>   severityNames = new ArrayList<>();

                severityNames.add(severityName);
                severityIdentificationMap.put(severityCode, severityNames);
            }

            int severityCount = 0;

            if (severityCountMap.containsKey(severityCode))
            {
                severityCount = severityCountMap.get(severityCode);
            }

            severityCount ++;
            severityCountMap.put(severityCode, severityCount);

        }


        /**
         * Return a deep clone of the severityIdentificationMap.
         *
         * @return map of severity codes to list of severity names associated with it.
         */
        synchronized Map<Integer, List<String>> getSeverityIdentificationMap()
        {
            if (! severityIdentificationMap.isEmpty())
            {
                Map<Integer, List<String>>  result = new HashMap<>();

                for (Integer  severityCode : severityIdentificationMap.keySet())
                {
                    List<String>  severityNames = severityIdentificationMap.get(severityCode);

                    if ((severityNames != null) && (! severityNames.isEmpty()))
                    {
                        result.put(severityCode, new ArrayList<>(severityNames));
                    }
                }

                if (! result.isEmpty())
                {
                    return result;
                }
            }

            return null;
        }


        /**
         * Return a deep clone of the severityCountMap.
         *
         * @return map of severity code to log record count
         */
        synchronized Map<Integer, Integer> getSeverityCountMap()
        {
            if (! severityCountMap.isEmpty())
            {
                Map<Integer, Integer>  result = new HashMap<>();

                for (Integer  severityCode : severityCountMap.keySet())
                {
                    Integer  severityCount = severityCountMap.get(severityCode);

                    result.put(severityCode, severityCount);
                }

                return result;
            }

            return null;
        }
    }
}
