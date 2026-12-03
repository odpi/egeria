<!-- SPDX-License-Identifier: CC-BY-4.0 -->
<!-- Copyright Contributors to the Egeria project. -->


# SurveyServiceAuditCode

The SurveyServiceAuditCode is used to define the message content for the OMRS Audit Log.

|  |  |
|---|---|
| **Type of message** | Audit log messages |
| **Number of messages** | 19 |
| **Message identifiers begin** | `SURVEY-ACTION-SERVICE-` |
| **Java class** | `org.odpi.openmetadata.adapters.connectors.surveyaction.ffdc.SurveyServiceAuditCode` |
| **Module** | [open-metadata-implementation/adapters/open-connectors/file-survey-connectors](../../../open-metadata-implementation/adapters/open-connectors/file-survey-connectors) |
| **Source** | [SurveyServiceAuditCode.java](../../../open-metadata-implementation/adapters/open-connectors/file-survey-connectors/src/main/java/org/odpi/openmetadata/adapters/connectors/surveyaction/ffdc/SurveyServiceAuditCode.java) |


## Messages

| Message Id | Severity | Message |
|---|---|---|
| [SURVEY-ACTION-SERVICE-0002](#survey-action-service-0002) | INFO | The survey action service {0} is creating log file {1} which is catalogued as CSVFile asset {2} |
| [SURVEY-ACTION-SERVICE-0003](#survey-action-service-0003) | INFO | The survey action service {0} is overriding log file {1} |
| [SURVEY-ACTION-SERVICE-0004](#survey-action-service-0004) | INFO | The survey action service {0} is surveying the {1} folder (directory) with an analysis level of {2} |
| [SURVEY-ACTION-SERVICE-0005](#survey-action-service-0005) | INFO | The survey action service {0} is has surveyed {1} files and folders (directories) |
| [SURVEY-ACTION-SERVICE-0006](#survey-action-service-0006) | ERROR | The survey action service {0} received an unexpected IO exception {1} when it attempted to access the attributes of file {2}; the error message was: {3} |
| [SURVEY-ACTION-SERVICE-0007](#survey-action-service-0007) | INFO | The survey action service {0} is not counting the values in the columns of Parquet file {1} because the DuckDB JDBC driver is not available |
| [SURVEY-ACTION-SERVICE-0008](#survey-action-service-0008) | EXCEPTION | The survey action service {0} was not able to count the values in column {1} of Parquet file {2}; the exception was {3} with message: {4} |
| [SURVEY-ACTION-SERVICE-0009](#survey-action-service-0009) | INFO | The survey action service {0} is checking directory {1} against the layout described by {2}; the layout standard rule is {3} and the enforcement mode is {4} |
| [SURVEY-ACTION-SERVICE-0010](#survey-action-service-0010) | INFO | The survey action service {0} has checked directory {1} against its layout: {2} checks were made, {3} violations were found and the conformance score is {4} |
| [SURVEY-ACTION-SERVICE-0011](#survey-action-service-0011) | INFO | The survey action service {0} has proposed a layout for directory {1}: {2} of {3} sibling directories share the most common structure, giving a homogeneity of {4} and a confidence of {5} |
| [SURVEY-ACTION-SERVICE-0012](#survey-action-service-0012) | INFO | The survey action service {0} found {1} layout violations in directory {2}; path violation annotations are created for the first {3} only |
| [SURVEY-ACTION-SERVICE-0013](#survey-action-service-0013) | ERROR | The survey action service {0} is not able to use the layout {1} attached to directory {2}; the problem is: {3} |
| [SURVEY-ACTION-SERVICE-0014](#survey-action-service-0014) | EXCEPTION | The survey action service {0} was not able to retrieve the layout standard for directory {1}; the exception was {2} with message: {3} |
| [SURVEY-ACTION-SERVICE-0015](#survey-action-service-0015) | INFO | The governance action service {0} has adopted layout {1} as the layout standard for directory {2}; the rule is {3} and the enforcement mode is {4} |
| [SURVEY-ACTION-SERVICE-0016](#survey-action-service-0016) | INFO | The governance action service {0} has not adopted a layout for element {1}; the guard is {2} and the reason is: {3} |
| [SURVEY-ACTION-SERVICE-0017](#survey-action-service-0017) | INFO | The survey action service {0} is using {1} compound asset rules to survey directory {2}: {3} |
| [SURVEY-ACTION-SERVICE-0018](#survey-action-service-0018) | ERROR | The survey action service {0} is ignoring a compound asset rule from the open metadata reference data because it is not valid: {1} |
| [SURVEY-ACTION-SERVICE-0019](#survey-action-service-0019) | INFO | The survey action service {0} found {1} compound assets in directory {2}; of the {3} directories checked for change, {4} were unchanged since an earlier survey and their {5} files were not profiled again |
| [SURVEY-ACTION-SERVICE-0020](#survey-action-service-0020) | INFO | The {0} survey action service is recording path names beneath {2} for the files it finds in local directory {1} |

----

### SURVEY-ACTION-SERVICE-0002

> The survey action service {0} is creating log file {1} which is catalogued as CSVFile asset {2}

|  |  |
|---|---|
| **Java constant** | `SurveyServiceAuditCode.CREATING_LOG_FILE` |
| **Severity** | INFO - The server is providing information about its normal operation. |
| **Message inserts** | `{0}`, `{1}`, `{2}` |
| **Further reading** | <https://egeria-project.org/concepts/survey-action-service/> |

**System action**

This message tells the survey team that a particular survey log file is being created.

**User action**

No specific action is required.  The results are added to the log file and the asset for this log file is catalogued as a CSV file.


----

### SURVEY-ACTION-SERVICE-0003

> The survey action service {0} is overriding log file {1}

|  |  |
|---|---|
| **Java constant** | `SurveyServiceAuditCode.REUSING_LOG_FILE` |
| **Severity** | INFO - The server is providing information about its normal operation. |
| **Message inserts** | `{0}`, `{1}` |
| **Further reading** | <https://egeria-project.org/concepts/survey-action-service/> |

**System action**

This message warns the survey team that a particular survey log file is being reused.

**User action**

No specific action is required.  The new results are appended to the existing results.


----

### SURVEY-ACTION-SERVICE-0004

> The survey action service {0} is surveying the {1} folder (directory) with an analysis level of {2}

|  |  |
|---|---|
| **Java constant** | `SurveyServiceAuditCode.SURVEYING_FOLDER` |
| **Severity** | INFO - The server is providing information about its normal operation. |
| **Message inserts** | `{0}`, `{1}`, `{2}` |
| **Further reading** | <https://egeria-project.org/concepts/survey-action-service/> |

**System action**

This message shows that the starting folder to survey.

**User action**

No specific action is required.  This message is marking the start of the survey process.


----

### SURVEY-ACTION-SERVICE-0005

> The survey action service {0} is has surveyed {1} files and folders (directories)

|  |  |
|---|---|
| **Java constant** | `SurveyServiceAuditCode.PROGRESS_REPORT` |
| **Severity** | INFO - The server is providing information about its normal operation. |
| **Message inserts** | `{0}`, `{1}` |
| **Further reading** | <https://egeria-project.org/concepts/survey-action-service/> |

**System action**

This message shows that the progress of the survey.

**User action**

No specific action is required.  This message is marking the progress of the survey process.


----

### SURVEY-ACTION-SERVICE-0006

> The survey action service {0} received an unexpected IO exception {1} when it attempted to access the attributes of file {2}; the error message was: {3}

|  |  |
|---|---|
| **Java constant** | `SurveyServiceAuditCode.FILE_IO_ERROR` |
| **Severity** | ERROR - An error occurred. This may restrict some of the server's operations. |
| **Message inserts** | `{0}`, `{1}`, `{2}`, `{3}` |
| **Further reading** | <https://egeria-project.org/concepts/survey-action-service/> |

**System action**

The file is skipped and will not appear in the totals for this folder.  However a separate request for action annotation with a log file of all of the inaccessible files is created.

**User action**

If this file is of interest and you want it to be included in the survey report, use the details from the error message to determine the cause of the access error; retry the survey once it is resolved.


----

### SURVEY-ACTION-SERVICE-0007

> The survey action service {0} is not counting the values in the columns of Parquet file {1} because the DuckDB JDBC driver is not available

|  |  |
|---|---|
| **Java constant** | `SurveyServiceAuditCode.PARQUET_VALUES_NOT_READ` |
| **Severity** | INFO - The server is providing information about its normal operation. |
| **Message inserts** | `{0}`, `{1}` |
| **Further reading** | <https://egeria-project.org/concepts/survey-action-service/> |

**System action**

The survey continues.  The profile of each column is built from the statistics in the file's footer, and so it includes the range of values, and the number of values and nulls, but not how many times each value occurs.

**User action**

If the counts of each value are needed, add the DuckDB JDBC driver (org.duckdb:duckdb\_jdbc) to the class path of the engine host and rerun the survey.  It is included in the OMAG Server Platform.


----

### SURVEY-ACTION-SERVICE-0008

> The survey action service {0} was not able to count the values in column {1} of Parquet file {2}; the exception was {3} with message: {4}

|  |  |
|---|---|
| **Java constant** | `SurveyServiceAuditCode.PARQUET_VALUES_READ_FAILED` |
| **Severity** | EXCEPTION - An unexpected exception occurred. Details of the exception and stack trace are included in the log record. |
| **Message inserts** | `{0}`, `{1}`, `{2}`, `{3}`, `{4}` |
| **Further reading** | <https://egeria-project.org/concepts/survey-action-service/> |

**System action**

The survey continues.  The profile of this column is built from the statistics in the file's footer and does not include how many times each value occurs.

**User action**

Use the details from the exception to determine why the values could not be read.  The file may have been changed or removed while the survey was running, in which case rerun the survey.


----

### SURVEY-ACTION-SERVICE-0009

> The survey action service {0} is checking directory {1} against the layout described by {2}; the layout standard rule is {3} and the enforcement mode is {4}

|  |  |
|---|---|
| **Java constant** | `SurveyServiceAuditCode.VALIDATING_LAYOUT` |
| **Severity** | INFO - The server is providing information about its normal operation. |
| **Message inserts** | `{0}`, `{1}`, `{2}`, `{3}`, `{4}` |
| **Further reading** | <https://egeria-project.org/concepts/survey-action-service/> |

**System action**

The survey compares each file and directory beneath the surveyed directory with the layout.

**User action**

No action is required.  This message shows which layout standard applies to the surveyed directory.


----

### SURVEY-ACTION-SERVICE-0010

> The survey action service {0} has checked directory {1} against its layout: {2} checks were made, {3} violations were found and the conformance score is {4}

|  |  |
|---|---|
| **Java constant** | `SurveyServiceAuditCode.LAYOUT_VALIDATED` |
| **Severity** | INFO - The server is providing information about its normal operation. |
| **Message inserts** | `{0}`, `{1}`, `{2}`, `{3}`, `{4}` |
| **Further reading** | <https://egeria-project.org/concepts/survey-action-service/> |

**System action**

The conformance score and the violations are recorded in a directory structure annotation.  If the layout standard is enforced, a path violation annotation is created for each violation in the Produce Actions analysis step.

**User action**

If there are violations, review the directory structure annotation in the survey report and either correct the files and directories or change the layout.


----

### SURVEY-ACTION-SERVICE-0011

> The survey action service {0} has proposed a layout for directory {1}: {2} of {3} sibling directories share the most common structure, giving a homogeneity of {4} and a confidence of {5}

|  |  |
|---|---|
| **Java constant** | `SurveyServiceAuditCode.LAYOUT_PROPOSED` |
| **Severity** | INFO - The server is providing information about its normal operation. |
| **Message inserts** | `{0}`, `{1}`, `{2}`, `{3}`, `{4}`, `{5}` |
| **Further reading** | <https://egeria-project.org/concepts/survey-action-service/> |

**System action**

The proposed layout is recorded in a directory structure annotation.  Nothing is enforced.

**User action**

Review the proposed layout in the survey report.  To adopt it, set it up as a DirectorySchemaType attached to the directory.


----

### SURVEY-ACTION-SERVICE-0012

> The survey action service {0} found {1} layout violations in directory {2}; path violation annotations are created for the first {3} only

|  |  |
|---|---|
| **Java constant** | `SurveyServiceAuditCode.PATH_VIOLATIONS_CAPPED` |
| **Severity** | INFO - The server is providing information about its normal operation. |
| **Message inserts** | `{0}`, `{1}`, `{2}`, `{3}` |
| **Further reading** | <https://egeria-project.org/concepts/survey-action-service/> |

**System action**

The survey continues.  Every violation is counted in the conformance score, but only the first ones each have a path violation annotation.

**User action**

Correct the violations and rerun the survey to see the others, or increase the maxPathViolations request parameter.


----

### SURVEY-ACTION-SERVICE-0013

> The survey action service {0} is not able to use the layout {1} attached to directory {2}; the problem is: {3}

|  |  |
|---|---|
| **Java constant** | `SurveyServiceAuditCode.INVALID_LAYOUT` |
| **Severity** | ERROR - An error occurred. This may restrict some of the server's operations. |
| **Message inserts** | `{0}`, `{1}`, `{2}`, `{3}` |
| **Further reading** | <https://egeria-project.org/concepts/survey-action-service/> |

**System action**

The survey continues without checking the layout of the directory.

**User action**

Correct the name pattern of the path segment named in the message and rerun the survey.


----

### SURVEY-ACTION-SERVICE-0014

> The survey action service {0} was not able to retrieve the layout standard for directory {1}; the exception was {2} with message: {3}

|  |  |
|---|---|
| **Java constant** | `SurveyServiceAuditCode.LAYOUT_NOT_READ` |
| **Severity** | EXCEPTION - An unexpected exception occurred. Details of the exception and stack trace are included in the log record. |
| **Message inserts** | `{0}`, `{1}`, `{2}`, `{3}` |
| **Further reading** | <https://egeria-project.org/concepts/survey-action-service/> |

**System action**

The survey continues.  No directory structure annotation or path violation annotations are produced for the directory.

**User action**

Use the details from the exception to determine why the layout standard could not be retrieved.  The userId of the survey action service may not have access to the layout or its rule.


----

### SURVEY-ACTION-SERVICE-0015

> The governance action service {0} has adopted layout {1} as the layout standard for directory {2}; the rule is {3} and the enforcement mode is {4}

|  |  |
|---|---|
| **Java constant** | `SurveyServiceAuditCode.LAYOUT_ADOPTED` |
| **Severity** | INFO - The server is providing information about its normal operation. |
| **Message inserts** | `{0}`, `{1}`, `{2}`, `{3}`, `{4}` |
| **Further reading** | <https://egeria-project.org/concepts/governance-action-service/> |

**System action**

The layout is stored as a DirectorySchemaType.  Either it is attached to the directory, or it is attached to a new LayoutStandardRule that governs the directory.

**User action**

No action is required.  The next folder survey checks the directory against this layout.


----

### SURVEY-ACTION-SERVICE-0016

> The governance action service {0} has not adopted a layout for element {1}; the guard is {2} and the reason is: {3}

|  |  |
|---|---|
| **Java constant** | `SurveyServiceAuditCode.LAYOUT_NOT_ADOPTED` |
| **Severity** | INFO - The server is providing information about its normal operation. |
| **Message inserts** | `{0}`, `{1}`, `{2}`, `{3}` |
| **Further reading** | <https://egeria-project.org/concepts/governance-action-service/> |

**System action**

The governance action service makes no change for this element and returns the guard.

**User action**

Use the reason in the message to decide what to change, then run the governance action again.


----

### SURVEY-ACTION-SERVICE-0017

> The survey action service {0} is using {1} compound asset rules to survey directory {2}: {3}

|  |  |
|---|---|
| **Java constant** | `SurveyServiceAuditCode.COMPOUND_ASSET_RULES` |
| **Severity** | INFO - The server is providing information about its normal operation. |
| **Message inserts** | `{0}`, `{1}`, `{2}`, `{3}` |

**System action**

A directory, or group of files, that matches one of the rules is reported as a single data set.  The files inside it are counted and measured but are not surveyed individually.

**User action**

No action is required.  To survey every file individually, set the compoundAssetFolding request parameter to NONE.  To add a rule, add a valid metadata value for the compoundAssetRule property or use the compoundAssetRules request parameter.


----

### SURVEY-ACTION-SERVICE-0018

> The survey action service {0} is ignoring a compound asset rule from the open metadata reference data because it is not valid: {1}

|  |  |
|---|---|
| **Java constant** | `SurveyServiceAuditCode.INVALID_COMPOUND_ASSET_RULE` |
| **Severity** | ERROR - An error occurred. This may restrict some of the server's operations. |
| **Message inserts** | `{0}`, `{1}` |

**System action**

The survey continues with the other rules.  Directories that this rule was intended to recognize are surveyed file by file.

**User action**

Correct the additional properties of the valid metadata value for the compoundAssetRule property that is named in the message, then run the survey again.


----

### SURVEY-ACTION-SERVICE-0019

> The survey action service {0} found {1} compound assets in directory {2}; of the {3} directories checked for change, {4} were unchanged since an earlier survey and their {5} files were not profiled again

|  |  |
|---|---|
| **Java constant** | `SurveyServiceAuditCode.CHANGE_DETECTION_RESULT` |
| **Severity** | INFO - The server is providing information about its normal operation. |
| **Message inserts** | `{0}`, `{1}`, `{2}`, `{3}`, `{4}`, `{5}` |

**System action**

The figures for an unchanged directory are taken from the change fingerprint annotation recorded by the earlier survey.  A directory is unchanged if the names, sizes and last modified times of everything beneath it are the same.

**User action**

No action is required.  To profile every directory again, for example after adding to the file reference data, set the changeDetection request parameter to FULL\_RESCAN.


----

### SURVEY-ACTION-SERVICE-0020

> The {0} survey action service is recording path names beneath {2} for the files it finds in local directory {1}

|  |  |
|---|---|
| **Java constant** | `SurveyServiceAuditCode.CANONICAL_PATH_NAMES` |
| **Severity** | INFO - The server is providing information about its normal operation. |
| **Message inserts** | `{0}`, `{1}`, `{2}` |
| **Further reading** | <https://egeria-project.org/concepts/survey-action-service/> |

**System action**

The surveyed directory is catalogued with a path name that is different from the place it is mounted on this machine.  The path names in the survey report use the catalogued path name so that they match the catalogued files, and the results of surveys run on other machines.

**User action**

No action is required.  To use a different path name, set the canonicalPathName request parameter.


----

*This page is generated from the message set definitions in the Egeria source by the [messages-and-codes](../../../open-metadata-resources/open-metadata-dev-utilities/messages-and-codes) utility.  Do not edit it by hand - change the message set and rebuild.*

License: [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/),
Copyright Contributors to the Egeria project.
