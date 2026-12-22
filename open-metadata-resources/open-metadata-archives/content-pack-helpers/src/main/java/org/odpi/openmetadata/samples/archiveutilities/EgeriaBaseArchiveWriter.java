/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.samples.archiveutilities;


import org.odpi.openmetadata.frameworks.openmetadata.definitions.ActorDefinition;
import org.odpi.openmetadata.frameworks.openmetadata.definitions.ProjectDefinition;
import org.odpi.openmetadata.frameworks.openmetadata.mapper.OpenMetadataValidValues;
import org.odpi.openmetadata.frameworks.openmetadata.refdata.ActorRoleGroup;
import org.odpi.openmetadata.frameworks.openmetadata.refdata.Category;
import org.odpi.openmetadata.frameworks.openmetadata.refdata.ScopeDefinition;
import org.odpi.openmetadata.frameworks.openmetadata.types.DataType;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataProperty;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;
import org.odpi.openmetadata.frameworks.opensurvey.controls.AnnotationType;
import org.odpi.openmetadata.opentypes.OpenMetadataTypesArchive;
import org.odpi.openmetadata.repositoryservices.archiveutilities.OMRSArchiveBuilder;
import org.odpi.openmetadata.repositoryservices.archiveutilities.OMRSArchiveWriter;
import org.odpi.openmetadata.repositoryservices.connectors.stores.archivestore.properties.OpenMetadataArchive;
import org.odpi.openmetadata.repositoryservices.connectors.stores.archivestore.properties.OpenMetadataArchiveType;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.EntityDetail;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.InstanceStatus;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.Relationship;


import java.io.File;
import java.util.*;

import static org.odpi.openmetadata.frameworks.openmetadata.mapper.OpenMetadataValidValues.constructValidValueQualifiedName;


/**
 * CocoBaseArchiveWriter provides a base class for utilities creating a physical open metadata archive file containing  definitions for
 * Coco Pharmaceuticals.
 */
public abstract class EgeriaBaseArchiveWriter extends OMRSArchiveWriter
{
    protected static final String                  archiveLicense     = "Apache 2.0";
    protected static final OpenMetadataArchiveType archiveType        = OpenMetadataArchiveType.CONTENT_PACK;
    protected static final String                  originatorName     = "Egeria Project";

    protected static final String guidMapFileName = "EgeriaContentPacksGUIDMap.json";

    /*
     * Specific values for initializing TypeDefs
     */
    protected static final String versionName   = "6.4-SNAPSHOT";

    /*
     * A version name ending in this suffix means the branch is still under development.
     */
    private static final String SNAPSHOT_SUFFIX = "-SNAPSHOT";

    /*
     * Where the archives are written, and so where the previous edition of an archive is read back from.
     */
    private static final String ARCHIVE_FOLDER_NAME = "content-packs";

    /**
     * The file name extension of an open metadata archive.
     */
    private static final String ARCHIVE_FILE_EXTENSION = ".omarchive";

    /**
     * The unique identifiers of the elements defined by each archive file that has been read to find out what
     * other archives define.  It is shared by all of the writers in a run.
     */
    private static final Map<String, Set<String>> definedElementsCache = new HashMap<>();

    private final Map<String, String> parentValidValueQNameToGUIDMap = new HashMap<>();

    protected       OMRSArchiveBuilder      archiveBuilder;
    protected       GovernanceArchiveHelper archiveHelper;
    protected final String                  archiveGUID;
    protected final String                  archiveName;
    protected final Date                    creationDate;
    protected final String                  archiveFileName;


    /**
     * Constructor for an archive.
     *
     * @param archiveGUID unique identifier of the archive
     * @param archiveName name of the archive
     * @param archiveDescription description of archive
     * @param creationDate date/time this archive writer ran
     * @param archiveFileName name of file to write archive to
     */
    protected EgeriaBaseArchiveWriter(String                  archiveGUID,
                                      String                  archiveName,
                                      String                  archiveDescription,
                                      Date                    creationDate,
                                      String                  archiveFileName)
    {
        this(archiveGUID, archiveName, archiveDescription, creationDate, archiveFileName, null);
    }


    /**
     * Constructor for an archive.
     *
     * @param archiveGUID unique identifier of the archive
     * @param archiveName name of the archive
     * @param archiveDescription description of archive
     * @param creationDate date/time this archive writer ran
     * @param archiveFileName name of file to write archive to
     * @param additionalDependencies archive that this archive is dependent on
     */
    protected EgeriaBaseArchiveWriter(String                archiveGUID,
                                      String                archiveName,
                                      String                archiveDescription,
                                      Date                  creationDate,
                                      String                archiveFileName,
                                      OpenMetadataArchive[] additionalDependencies)
    {
        this.archiveGUID = archiveGUID;
        this.archiveName = archiveName;
        this.creationDate = creationDate;

        List<OpenMetadataArchive> dependentOpenMetadataArchives = new ArrayList<>();

        /*
         * This value allows the definitions to be based on the existing open metadata types and definitions.
         */
        dependentOpenMetadataArchives.add(new OpenMetadataTypesArchive().getOpenMetadataArchive());

        /*
         * Add in any additional dependencies.
         */
        if (additionalDependencies != null)
        {
            dependentOpenMetadataArchives.addAll(Arrays.asList(additionalDependencies));
        }

        this.archiveBuilder = new OMRSArchiveBuilder(archiveGUID,
                                                     archiveName,
                                                     archiveDescription,
                                                     archiveType,
                                                     originatorName,
                                                     archiveLicense,
                                                     creationDate,
                                                     dependentOpenMetadataArchives);

        /*
         * Note: the version number is what tells a repository that the elements in a rebuilt archive are newer than
         * the ones it already stores - see getVersionNumber().  The creation date, in contrast, must be a fixed value
         * supplied by the subclass and must not move between builds: it becomes the createTime of every element in
         * the archive, and the repository uses createTime to match an incoming element to the one it already stores
         * before it compares the two version numbers.
         */
        this.archiveHelper = new GovernanceArchiveHelper(archiveBuilder,
                                                         archiveGUID,
                                                         archiveName,
                                                         archiveDescription,
                                                         originatorName,
                                                         creationDate,
                                                         getVersionNumber(archiveFileName),
                                                         versionName,
                                                         guidMapFileName);

        this.archiveFileName = archiveFileName;
    }


    /**
     * Provide an alternative archive builder.  Used when consolidating archives.
     *
     * @param archiveBuilder new archive builder
     */
    public void setArchiveBuilder(OMRSArchiveBuilder      archiveBuilder,
                                  GovernanceArchiveHelper archiveHelper)
    {
        this.archiveBuilder = archiveBuilder;
        this.archiveHelper = archiveHelper;
    }


    /**
     * Returns the open metadata archive containing new metadata entities.
     *
     * @return populated open metadata archive object
     */
    public OpenMetadataArchive getOpenMetadataArchive()
    {
        getArchiveContent();

        /*
         * The completed archive is ready to be packaged up and returned
         */
        return this.archiveBuilder.getOpenMetadataArchive();
    }


    /**
     * Implemented by subclass to add the content.
     */
    public abstract void getArchiveContent();


    /**
     * Find or create the parent set for a valid value.
     *
     * @param propertyName name of the property (can be null)
     * @return unique identifier (GUID) of the parent set
     */
    protected String getParentSet(String propertyName)
    {
        final String parentDescription = "Organizing set for valid metadata values";

        String parentQualifiedName = constructValidValueQualifiedName(null, propertyName, null, null);
        String parentSetGUID = parentValidValueQNameToGUIDMap.get(parentQualifiedName);

        if (parentSetGUID == null)
        {
            String parentDisplayName = parentQualifiedName.substring(26);

            parentSetGUID =  archiveHelper.addValidValue(null,
                                                         null,
                                                         null,
                                                         OpenMetadataType.VALID_METADATA_VALUE.typeName,
                                                         OpenMetadataType.AUTHORED_REFERENCEABLE.typeName,
                                                         null,
                                                         OpenMetadataType.VALID_METADATA_VALUE.typeName,
                                                         parentQualifiedName,
                                                         Category.VALID_METADATA_VALUES.getName(),
                                                         propertyName,
                                                         parentDisplayName,
                                                         parentDescription,
                                                         null,
                                                         OpenMetadataValidValues.VALID_METADATA_VALUES_USAGE,
                                                         null,
                                                         OpenMetadataValidValues.OPEN_METADATA_ECOSYSTEM_SCOPE,
                                                         null,
                                                         null,
                                                         false,
                                                         0,
                                                         false,
                                                         null);

            parentValidValueQNameToGUIDMap.put(parentQualifiedName, parentSetGUID);

            return parentSetGUID;
        }
        else
        {
            return parentSetGUID;
        }
    }




    /**
     * Add an annotation type as a valid metadata value to the archive.
     *
     * @param annotationType annotation type to add
     */
    protected void addAnnotationType(AnnotationType annotationType)
    {
        String qualifiedName = constructValidValueQualifiedName(null,
                                                                OpenMetadataProperty.ANNOTATION_TYPE.name,
                                                                null,
                                                                annotationType.getName());

        Map<String, String> additionalProperties = new HashMap<>();

        additionalProperties.put(OpenMetadataProperty.EXPLANATION.name, annotationType.getExplanation());
        additionalProperties.put(OpenMetadataProperty.EXPRESSION.name, annotationType.getExpression());

        if (annotationType.getMetrics() != null)
        {
            for (String metricName : annotationType.getMetrics().keySet())
            {
                additionalProperties.put("metric." + metricName, annotationType.getMetrics().get(metricName));
            }
        }

        this.addValidMetadataValue(archiveHelper.getGUID(qualifiedName),
                                   annotationType.getName(),
                                   annotationType.getSummary(),
                                   OpenMetadataProperty.ANNOTATION_TYPE.name,
                                   DataType.STRING.getDisplayName(),
                                   annotationType.getOpenMetadataTypeName(),
                                   null,
                                   annotationType.getName(),
                                   0,
                                   false,
                                   true,
                                   additionalProperties);


        if (annotationType.getAnalysisStep() != null)
        {
            String analysisStepQName = constructValidValueQualifiedName(null,
                                                                        OpenMetadataProperty.ANALYSIS_STEP.name,
                                                                        null,
                                                                        annotationType.getAnalysisStep());
            this.archiveHelper.addConsistentValidValueRelationship(qualifiedName, analysisStepQName);
        }
    }




    /**
     * Add a new valid value to an open metadata valid value set.
     *
     * @param displayName human-readable name
     * @param description description of the value
     * @param propertyName name of property
     * @param typeName type name - if values only apply to one type
     * @param mapName name of property if stored in a map
     * @param preferredValue preferred value to use
     */
    protected void addValidMetadataValue(String displayName,
                                         String description,
                                         String propertyName,
                                         String typeName,
                                         String mapName,
                                         String preferredValue)
    {
        this.addValidMetadataValue(null, displayName, description, propertyName, DataType.STRING.getDisplayName(), typeName, mapName, preferredValue, 0, false, true, null);
    }


    /**
     * Add a new valid value to an open metadata valid value set.
     *
     * @param displayName    human-readable name
     * @param description    description of the value
     * @param propertyName   name of property
     * @param dataType       type of property
     * @param typeName       type name - if values only apply to one type
     * @param mapName        name of property if stored in a map
     * @param preferredValue preferred value to use
     * @param ordinal        ordinal value for the valid value
     */
    protected void addValidMetadataValue(String displayName,
                                         String description,
                                         String propertyName,
                                         String dataType,
                                         String typeName,
                                         String mapName,
                                         String preferredValue,
                                         int    ordinal)
    {
        this.addValidMetadataValue(null, displayName, description, propertyName, dataType, typeName, mapName, preferredValue, ordinal, false, true, null);
    }


    /**
     * Add a new valid value to an open metadata valid value set.
     *
     * @param suppliedGUID predefined guid
     * @param displayName human-readable name
     * @param description description of the value
     * @param propertyName name of property
     * @param dataType type of property
     * @param typeName type name - if values only apply to one type
     * @param mapName name of property if stored in a map
     * @param preferredValue preferred value to use
     * @param ordinal ordinal value for the valid value
     * @param isDefaultValue is this the default value?
     * @param isCaseSensitive is this case sensitive?
     * @param additionalProperties additional properties or null
     */
    protected void addValidMetadataValue(String             suppliedGUID,
                                         String             displayName,
                                         String             description,
                                         String             propertyName,
                                         String             dataType,
                                         String             typeName,
                                         String             mapName,
                                         String             preferredValue,
                                         int                ordinal,
                                         boolean            isDefaultValue,
                                         boolean            isCaseSensitive,
                                         Map<String,String> additionalProperties)
    {
        String validValueSetGUID = this.getParentSet(propertyName);

        if (validValueSetGUID != null)
        {
            String qualifiedName = constructValidValueQualifiedName(typeName,
                                                                    propertyName,
                                                                    mapName,
                                                                    preferredValue);

            this.archiveHelper.addValidValue(suppliedGUID,
                                             validValueSetGUID,
                                             validValueSetGUID,
                                             OpenMetadataType.VALID_METADATA_VALUE.typeName,
                                             OpenMetadataType.AUTHORED_REFERENCEABLE.typeName,
                                             null,
                                             OpenMetadataType.VALID_METADATA_VALUE.typeName,
                                             qualifiedName,
                                             Category.VALID_METADATA_VALUES.getName(),
                                             propertyName,
                                             displayName,
                                             description,
                                             mapName,
                                             typeName,
                                             dataType,
                                             OpenMetadataValidValues.OPEN_METADATA_ECOSYSTEM_SCOPE,
                                             preferredValue,
                                             null,
                                             isCaseSensitive,
                                             ordinal,
                                             isDefaultValue,
                                             additionalProperties);
        }
    }




    /**
     * Creates a perspective.
     *
     * @param guid  unique identifier for the enum
     * @param displayName  name for the enum
     * @param identifier      identifier for the enum
     * @param description  description of the use of this value
     * @param url          optional url for the term
     */
    protected void addPerspective(String guid,
                                  String qualifiedName,
                                  String displayName,
                                  String identifier,
                                  String description,
                                  String url)
    {
        archiveHelper.setGUID(qualifiedName, guid);

        archiveHelper.addPerspective(qualifiedName,
                                     identifier,
                                     displayName,
                                     description,
                                     url);
    }

    /**
     * Creates Project Hierarchy and dependencies.
     *
     * @param projectDefinitions - list of project definitions to create.
     */
    protected void writeProjects(ProjectDefinition[] projectDefinitions)
    {
        for (ProjectDefinition projectDefinition : projectDefinitions)
        {
            archiveHelper.addProject(null,
                                     projectDefinition.getQualifiedName(),
                                     projectDefinition.getIdentifier(),
                                     projectDefinition.getDisplayName(),
                                     projectDefinition.getMission(),
                                     projectDefinition.getDescription(),
                                     projectDefinition.getURL(),
                                     creationDate,
                                     null,
                                     null,
                                     null,
                                     projectDefinition.getProjectStatus().getName(),
                                     projectDefinition.isCampaign(),
                                     projectDefinition.isTask(),
                                     projectDefinition.getProjectTypeClassification(),
                                     null,
                                     null,
                                     null);

            String projectManagerQName = projectDefinition.getQualifiedName() + ":ProjectManager";

            archiveHelper.addActorRole(OpenMetadataType.PERSON_ROLE.typeName,
                                       List.of(ActorRoleGroup.PROJECT_MANAGER.getName()),
                                       projectManagerQName,
                                       projectDefinition.getIdentifier() + ":ProjectManager",
                                       projectDefinition.getDisplayName() + " project manager",
                                       "Person responsible for ensuring the project stays on track, meeting its goals with the time and resources budget and reporting status and issues to the sponsor.",
                                       ScopeDefinition.WITHIN_ORGANIZATION.getPreferredValue(),
                                       true,
                                       1,
                                       null,
                                       null);

            String projectTeamQName = projectDefinition.getQualifiedName() + ":ProjectTeam";

            if ((projectDefinition.getMembers() != null) || (! projectDefinition.isTask()))
            {
                archiveHelper.addActorRole(OpenMetadataType.PERSON_ROLE.typeName,
                                           List.of(ActorRoleGroup.TEAM_MEMBER.getName()),
                                           projectTeamQName,
                                           projectDefinition.getIdentifier() + ":ProjectTeam",
                                           projectDefinition.getDisplayName() + " project team",
                                           "Project team members that perform the assign tasks to meet the projects goals, paying attention to their use of time and resources as directed by the project leader.",
                                           ScopeDefinition.WITHIN_ORGANIZATION.getPreferredValue(),
                                           false,
                                           0,
                                           null,
                                           null);
            }

            String projectSponsorQName = projectDefinition.getQualifiedName() + ":ProjectSponsor";

            archiveHelper.addActorRole(OpenMetadataType.PERSON_ROLE.typeName,
                                       List.of(ActorRoleGroup.EXECUTIVE_SPONSOR.getName()),
                                       projectSponsorQName,
                                       projectDefinition.getIdentifier() + ":ProjectSponsor",
                                       projectDefinition.getDisplayName() + " project sponsor",
                                       "Person responsible for funding the project and overseeing the project's progress and use of resources.  May act a mentor to the project leader.",
                                       ScopeDefinition.WITHIN_ORGANIZATION.getPreferredValue(),
                                       true,
                                       1,
                                       null,
                                       null);

            archiveHelper.addProjectManagementRelationship(projectDefinition.getQualifiedName(),
                                                           projectManagerQName);

            if (projectDefinition.getControllingProject() != null)
            {
                archiveHelper.addProjectHierarchyRelationship(projectDefinition.getControllingProject().getQualifiedName(),
                                                              projectDefinition.getQualifiedName());
            }

            if (projectDefinition.getDependentOn() != null)
            {
                for (ProjectDefinition dependentOnProject : projectDefinition.getDependentOn())
                {
                    archiveHelper.addProjectDependencyRelationship(dependentOnProject.getQualifiedName(),
                                                                   projectDefinition.getQualifiedName(),
                                                                   null);
                }
            }

            if (projectDefinition.getLeader() != null)
            {
                archiveHelper.addPersonRoleAppointmentRelationship(projectDefinition.getLeader().getQualifiedName(),
                                                                   projectManagerQName,
                                                                   false,
                                                                   0);

            }

            if (projectDefinition.getMembers() != null)
            {
                for (ActorDefinition member : projectDefinition.getMembers())
                {
                    archiveHelper.addPersonRoleAppointmentRelationship(member.getQualifiedName(),
                                                                       projectTeamQName,
                                                                       false,
                                                                       0);
                }
            }

            if (projectDefinition.getSponsor() != null)
            {
                archiveHelper.addPersonRoleAppointmentRelationship(projectDefinition.getSponsor().getQualifiedName(),
                                                                   projectSponsorQName,
                                                                   false,
                                                                   0);

            }
        }
    }


    /**
     * Generates and writes out the open metadata archive created in the builder.
     */
    public void writeOpenMetadataArchive()
    {
        writeOpenMetadataArchive(null);
    }


    /**
     * Return the version number to stamp on every element in this archive.
     * <br>
     * A repository decides whether to accept the elements in a rebuilt archive by comparing their version number
     * with the version it already stores, so the number has to increase from one edition of an archive to the next.
     * How it increases depends on whether the branch is still under development:
     * <ul>
     *     <li>While the branch is a <b>snapshot</b>, the build time is used.  Development builds happen in no
     *     particular order and a developer needs each one to supersede the last, which the clock gives for free.</li>
     *     <li>Once the branch is a <b>release</b>, the previous edition's version plus one is used.  A released
     *     branch is rebuilt long after it was cut - to pick up a fix, or simply to reproduce the build - and using
     *     the clock there would stamp those elements with a version far higher than the releases that came after
     *     it.  A repository would then treat the older release's content as the newer, and rebuilding 6.1 today
     *     would quietly overwrite 6.2 content.  Creeping up by one keeps a released archive just above its own
     *     predecessor and well below every release that followed.</li>
     * </ul>
     *
     * @param archiveFileName name of the file this archive is written to, used to find its previous edition
     * @return version number
     */
    private long getVersionNumber(String archiveFileName)
    {
        if (versionName.endsWith(SNAPSHOT_SUFFIX))
        {
            return new Date().getTime();
        }

        long previousVersionNumber = getPreviousVersionNumber(archiveFileName);

        if (previousVersionNumber == 0)
        {
            /*
             * There is no previous edition of this archive to move on from - it is new in this release - so there is
             * nothing for it to have to supersede, and the build time is as good a starting point as any.
             */
            return new Date().getTime();
        }

        return previousVersionNumber + 1;
    }


    /**
     * Return the highest version number stamped on the elements of the previous edition of this archive, or zero if
     * there is no previous edition to read (or it cannot be understood).  The elements of an edition do not all
     * share one version: an element that has not changed keeps the version it had - see writeOpenMetadataArchive().
     *
     * @param archiveFileName name of the file this archive is written to
     * @return version number of the previous edition, or zero
     */
    private long getPreviousVersionNumber(String archiveFileName)
    {
        File archiveFile = this.getPreviousEditionFile(archiveFileName, null);

        if (archiveFile == null)
        {
            return 0;
        }

        long previousVersionNumber = new ArchiveVersionStabilizer().getHighestVersion(super.readOpenMetadataArchive(archiveFile.getPath()));

        if (previousVersionNumber == 0)
        {
            /*
             * Say so rather than falling back on the build time in silence: in a release build that fallback is the
             * very thing this method exists to avoid.
             */
            System.out.println("Unable to read the previous version number from " + archiveFile.getPath()
                                       + ".  Falling back on the build time for the version number.");
        }

        return previousVersionNumber;
    }


    /**
     * Return the file holding the previous edition of this archive, or null if there is none.  The archive is written
     * to the requested folder if one is given, and otherwise into the content-packs folder or the working directory.
     *
     * @param archiveFileName name of the file this archive is written to
     * @param pathName path the archive is about to be written to, or null if not known yet
     * @return file or null
     */
    private File getPreviousEditionFile(String archiveFileName,
                                        String pathName)
    {
        if (pathName != null)
        {
            File archiveFile = new File(pathName);

            if (archiveFile.exists())
            {
                return archiveFile;
            }
        }

        File archiveFile = new File(ARCHIVE_FOLDER_NAME + "/" + archiveFileName);

        if (archiveFile.exists())
        {
            return archiveFile;
        }

        archiveFile = new File(archiveFileName);

        if (archiveFile.exists())
        {
            return archiveFile;
        }

        return null;
    }


    /**
     * Return the unique identifiers of the entities and relationships that the other archives in the folder of
     * this archive define.  An element that is deleted in an archive is not defined by it.
     *
     * @param archiveFile file holding this archive
     * @return set of unique identifiers - may be empty but not null
     */
    private Set<String> getElementsDefinedElsewhere(File archiveFile)
    {
        Set<String> definedElsewhere = new HashSet<>();

        File   folder       = archiveFile.getAbsoluteFile().getParentFile();
        File[] archiveFiles = (folder == null) ? null : folder.listFiles((directory, name) -> name.endsWith(ARCHIVE_FILE_EXTENSION));

        if (archiveFiles != null)
        {
            for (File otherArchiveFile : archiveFiles)
            {
                if (! otherArchiveFile.getName().equals(archiveFile.getName()))
                {
                    definedElsewhere.addAll(this.getElementsDefinedBy(otherArchiveFile));
                }
            }
        }

        return definedElsewhere;
    }


    /**
     * Return the unique identifiers of the entities and relationships that an archive defines.  The result is
     * remembered for as long as the file is unchanged, because one run writes many archives and each needs to
     * know what all of the others define.
     *
     * @param archiveFile file holding the archive
     * @return set of unique identifiers - empty if the archive cannot be read
     */
    private Set<String> getElementsDefinedBy(File archiveFile)
    {
        String cacheKey = archiveFile.getAbsolutePath() + ":" + archiveFile.lastModified() + ":" + archiveFile.length();

        Set<String> definedElements = definedElementsCache.get(cacheKey);

        if (definedElements == null)
        {
            definedElements = new HashSet<>();

            try
            {
                OpenMetadataArchive otherArchive = super.readOpenMetadataArchive(archiveFile.getPath());

                if ((otherArchive != null) && (otherArchive.getArchiveInstanceStore() != null))
                {
                    List<EntityDetail> entities      = otherArchive.getArchiveInstanceStore().getEntities();
                    List<Relationship> relationships = otherArchive.getArchiveInstanceStore().getRelationships();

                    if (entities != null)
                    {
                        for (EntityDetail entity : entities)
                        {
                            if (entity.getStatus() != InstanceStatus.DELETED)
                            {
                                definedElements.add(entity.getGUID());
                            }
                        }
                    }

                    if (relationships != null)
                    {
                        for (Relationship relationship : relationships)
                        {
                            if (relationship.getStatus() != InstanceStatus.DELETED)
                            {
                                definedElements.add(relationship.getGUID());
                            }
                        }
                    }
                }
            }
            catch (Exception error)
            {
                System.out.println("Unable to read " + archiveFile.getPath() + " to find the elements it defines: " + error);
            }

            definedElementsCache.put(cacheKey, definedElements);
        }

        return definedElements;
    }


    /**
     * Generates and writes out the open metadata archive created in the builder.
     *
     * @param folderName name of the folder to add the archive into
     */
    public void writeOpenMetadataArchive(String folderName)
    {
        try
        {
            String pathName = archiveFileName;

            if (folderName != null)
            {
                pathName = folderName + "/" + archiveFileName;
            }

            OpenMetadataArchive openMetadataArchive = this.getOpenMetadataArchive();

            /*
             * Elements that have not changed since the previous edition keep the version they had, so that
             * rebuilding an archive without changing its content reproduces it exactly, and a repository reloading
             * it only replaces what has changed.
             */
            File previousEditionFile = this.getPreviousEditionFile(archiveFileName, pathName);

            if (previousEditionFile != null)
            {
                ArchiveVersionStabilizer stabilizer      = new ArchiveVersionStabilizer();
                OpenMetadataArchive      previousEdition = super.readOpenMetadataArchive(previousEditionFile.getPath());

                int keptCount = stabilizer.stabilizeVersions(openMetadataArchive, previousEdition);

                System.out.println("Kept the previous version of " + keptCount + " unchanged elements from " + previousEditionFile.getPath());

                /*
                 * Elements removed since the previous edition are written in deleted status, so that loading this
                 * edition soft-deletes them from the repositories that loaded an earlier one.
                 * An element that another archive in the same folder now defines has moved rather than gone,
                 * and is left alone.
                 */
                int deletedCount = stabilizer.addDeletedVersions(openMetadataArchive,
                                                                 previousEdition,
                                                                 this.getElementsDefinedElsewhere(previousEditionFile));

                if (deletedCount > 0)
                {
                    System.out.println("Added the deleted version of " + deletedCount + " elements removed since " + previousEditionFile.getPath());
                }
            }

            System.out.println("Writing to file: " + pathName);
            super.writeOpenMetadataArchive(pathName, openMetadataArchive);
        }
        catch (Exception error)
        {
            System.out.println("error is " + error);
        }

        archiveHelper.saveGUIDs();
        archiveHelper.saveUsedGUIDs();
    }
}
