/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.adapters.repositoryservices.postgres.repositoryconnector.database;


import org.odpi.openmetadata.adapters.connectors.resource.jdbc.JDBCResourceConnector;
import org.odpi.openmetadata.adapters.connectors.resource.jdbc.mappers.BaseMapper;
import org.odpi.openmetadata.adapters.connectors.resource.jdbc.properties.ColumnType;
import org.odpi.openmetadata.adapters.connectors.resource.jdbc.properties.JDBCDataValue;
import org.odpi.openmetadata.adapters.repositoryservices.postgres.repositoryconnector.ffdc.PostgresErrorCode;
import org.odpi.openmetadata.adapters.repositoryservices.postgres.repositoryconnector.mappers.*;
import org.odpi.openmetadata.adapters.repositoryservices.postgres.repositoryconnector.schema.RepositoryColumn;
import org.odpi.openmetadata.adapters.repositoryservices.postgres.repositoryconnector.schema.RepositoryTable;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.PropertyServerException;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.InstanceChange;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.InstanceStatus;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.typedefs.TypeDefCategory;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.typedefs.TypeDefLink;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.repositoryconnector.OMRSRepositoryHelper;
import org.odpi.openmetadata.repositoryservices.ffdc.exception.RepositoryErrorException;

import java.sql.SQLException;
import java.util.*;

/**
 * Manages the connection between the repository connector and the database.
 * Note, a single JDBC Connection can only be used from a single thread.
 * <br><br>
 * The JDBC connection is supplied by {@link JDBCResourceConnector}, which caches one connection per thread and
 * runs with auto-commit turned off.  This means every statement issued through a DatabaseStore opens a database
 * transaction that stays open until it is explicitly ended.  A DatabaseStore is therefore a single unit of work
 * and must be managed with try-with-resources so that the transaction is always ended, even when an exception is
 * thrown part way through:
 * <pre>
 *     try (DatabaseStore databaseStore = new DatabaseStore(jdbcResourceConnector, repositoryName, repositoryHelper))
 *     {
 *         ... read and write operations ...
 *
 *         databaseStore.commit();   // only needed if the unit of work made changes
 *     }
 * </pre>
 * Callers that only read do not need to call {@link #commit()}: {@link #close()} rolls the read transaction back,
 * which releases the snapshot the database is holding on their behalf.  Callers that make changes must call
 * {@link #commit()} as the last action of the unit of work; if they do not, {@link #close()} discards those changes.
 * <br><br>
 * Note that {@link #close()} deliberately does not close the underlying JDBC connection since it is owned - and
 * reused - by the resource connector.  It only ends the transaction.
 */
public class DatabaseStore implements AutoCloseable
{
    private final JDBCResourceConnector jdbcResourceConnector;
    private final java.sql.Connection   jdbcConnection;
    private final String                repositoryName;
    private final OMRSRepositoryHelper  repositoryHelper;

    private final BaseMapper baseMapper;

    /*
     * Set to true once the unit of work has been committed so that close() knows there is nothing left to roll back.
     */
    private boolean committed = false;

    /**
     * Create access to the entity store.
     *
     * @param jdbcResourceConnector connector to the database
     * @param repositoryName name of this repository
     * @param repositoryHelper helper
     */
    public DatabaseStore(JDBCResourceConnector jdbcResourceConnector,
                         String                repositoryName,
                         OMRSRepositoryHelper  repositoryHelper) throws RepositoryErrorException
    {
        final String methodName = "DatabaseStore";

        this.jdbcResourceConnector = jdbcResourceConnector;
        this.repositoryName        = repositoryName;
        this.repositoryHelper      = repositoryHelper;

        this.baseMapper = new BaseMapper(repositoryName);

        try
        {
            this.jdbcConnection = jdbcResourceConnector.getDataSource().getConnection();
        }
        catch (SQLException sqlException)
        {
            throw new RepositoryErrorException(PostgresErrorCode.UNEXPECTED_EXCEPTION.getMessageDefinition(repositoryName,
                                                                                                           sqlException.getClass().getName(),
                                                                                                           methodName,
                                                                                                           sqlException.getMessage()),
                                               this.getClass().getName(),
                                               methodName,
                                               sqlException);
        }
    }


    /**
     * Rewrite every stored supertype chain that no longer matches the type system.
     * <br><br>
     * This is the unconditional form of {@link #repairSuperTypeChains(String, List)}, and it is what a server
     * runs at start-up.  It is driven off the difference between what is stored and what the type system now
     * says, so it needs no knowledge of which types have moved: the patch that moved a type is only how the
     * type arrived at its current shape, not the record of what that shape is.  That also means it repairs
     * chains that went stale for reasons a patch never sees - rows written by an older build, a restored dump,
     * or reference copies that arrived from a cohort member on a different level of the types.
     * <br><br>
     * Only the distinct chains are examined, not the rows: there is one per type in use, so this is a handful
     * of small queries however large the repository is.  A repository that is already correct issues one query
     * per instance table and no updates at all.
     * <br><br>
     * A chain whose own type is no longer in the type system is left alone.  Its correct shape is unknowable -
     * the type is gone - and rewriting it from an empty supertype list would strip a chain that is probably
     * still right.
     *
     * @return number of distinct chains rewritten, across all the instance tables
     * @throws RepositoryErrorException problem communicating with the database
     */
    public int repairSuperTypeChains() throws RepositoryErrorException
    {
        final String methodName = "repairSuperTypeChains";

        int repairCount = 0;

        for (RepositoryTable repositoryTable : new RepositoryTable[]{RepositoryTable.ENTITY,
                                                                     RepositoryTable.RELATIONSHIP,
                                                                     RepositoryTable.CLASSIFICATION})
        {
            String tableName      = repositoryTable.getTableName();
            String typeNameColumn = RepositoryColumn.TYPE_NAME.getColumnName();

            String selectChains = "select distinct " + typeNameColumn + " from " + tableName + ";";

            /*
             * Only the one column is selected, so only the one column may be described - see the note in
             * repairSuperTypeChains(String, List).
             */
            Map<String, Integer> typeNameColumnMap = new HashMap<>();

            typeNameColumnMap.put(typeNameColumn, RepositoryColumn.TYPE_NAME.getColumnType().getJdbcType());

            try
            {
                List<Map<String, JDBCDataValue>> rows = jdbcResourceConnector.getMatchingRows(jdbcConnection,
                                                                                              selectChains,
                                                                                              typeNameColumnMap);

                if (rows == null)
                {
                    continue;
                }

                for (Map<String, JDBCDataValue> row : rows)
                {
                    String storedChain = baseMapper.getStringPropertyFromColumn(typeNameColumn, row, true);

                    String requiredChain = this.getRequiredChain(storedChain);

                    if ((requiredChain != null) && (! requiredChain.equals(storedChain)))
                    {
                        jdbcResourceConnector.issueSQLCommand(jdbcConnection,
                                                              "update " + tableName +
                                                                      " set " + typeNameColumn + " = '" + requiredChain + "'" +
                                                                      " where " + typeNameColumn + " = '" + storedChain + "';");
                        repairCount++;
                    }
                }
            }
            catch (PropertyServerException sqlException)
            {
                throw new RepositoryErrorException(PostgresErrorCode.UNEXPECTED_EXCEPTION.getMessageDefinition(repositoryName,
                                                                                                               sqlException.getClass().getName(),
                                                                                                               methodName,
                                                                                                               sqlException.getMessage()),
                                                   this.getClass().getName(),
                                                   methodName,
                                                   sqlException);
            }
        }

        return repairCount;
    }


    /**
     * Return the chain that a stored type_name value should hold, given the type system as it is now.  The
     * leading segment of the stored value is the instance's own type; everything after it is that type's
     * supertypes, so the whole remainder is rebuilt from the type system rather than parsed.
     *
     * @param storedChain the value held in the type_name column - ":Type:Super:Super:"
     * @return the value it should hold, or null if it cannot be worked out and the stored value must stand
     */
    private String getRequiredChain(String storedChain)
    {
        final String methodName = "getRequiredChain";

        if ((storedChain == null) || (storedChain.length() < 3) || (! storedChain.startsWith(":")))
        {
            return null;
        }

        int endOfOwnType = storedChain.indexOf(":", 1);

        if (endOfOwnType < 0)
        {
            return null;
        }

        String ownTypeName = storedChain.substring(1, endOfOwnType);

        if (repositoryHelper.getTypeDefByName(repositoryName, ownTypeName) == null)
        {
            /*
             * The type is no longer defined, so what its chain should be is unknowable.
             */
            return null;
        }

        StringBuilder requiredChain = new StringBuilder(":" + ownTypeName + ":");

        List<TypeDefLink> superTypes = repositoryHelper.getSuperTypes(repositoryName, ownTypeName);

        if (superTypes != null)
        {
            for (TypeDefLink superType : superTypes)
            {
                if ((superType != null) && (superType.getName() != null))
                {
                    requiredChain.append(superType.getName()).append(":");
                }
            }
        }

        return requiredChain.toString();
    }



    /**
     * Rewrite the stored supertype chains of a type whose place in the type hierarchy has changed.
     * <br><br>
     * Every instance row carries its type's supertype chain, denormalised into type_name as
     * ":Type:Super:Super:" when the row is written (see RepositoryMapper.setUpTypeNameInRow()), and a search
     * for a supertype matches against it with "type_name like '%:Super:%'" (see QueryBuilder.getTypeClause()).
     * That makes a search for a supertype fast, but it also freezes the hierarchy as it stood when each row was
     * written.  When a TypeDefPatch gives a type a new supertype - which is how a type that was defined
     * standalone is later brought under a more general one, so that existing instances answer searches for the
     * new supertype - the rows already written keep the old chain and stay invisible to exactly the searches the
     * patch was meant to make them visible to.  This rewrites them.
     * <br><br>
     * The rewrite is driven off the distinct chains actually stored rather than off the type system, because the
     * patched type may appear in the chain of any number of its own subtypes as well as in its own rows, and
     * everything after it in a chain is by definition its supertypes - so replacing the remainder of the chain
     * after the patched type's own name is correct wherever the type appears.  Rows whose chain already matches
     * are left alone, which is what makes this cheap to run on every server start: on a repository that is
     * already correct, it issues one small query per table and no updates at all.
     * <br><br>
     * Every version of a row is rewritten, not just the current one, so that historical (asOfTime) queries see
     * the same hierarchy as queries against the present.
     *
     * @param typeName the type whose supertypes have changed
     * @param superTypeChain the type's new supertypes, outermost last, each followed by a colon - empty if the
     *                       type no longer has any
     * @return number of distinct chains rewritten, across all the instance tables
     * @throws RepositoryErrorException problem communicating with the database
     */
    public int repairSuperTypeChains(String       typeName,
                                     List<String> superTypeChain) throws RepositoryErrorException
    {
        final String methodName = "repairSuperTypeChains";

        String marker = ":" + typeName + ":";

        StringBuilder newSuffixBuilder = new StringBuilder();

        for (String superTypeName : superTypeChain)
        {
            newSuffixBuilder.append(superTypeName).append(":");
        }

        String newSuffix    = newSuffixBuilder.toString();
        int    repairCount  = 0;

        for (RepositoryTable repositoryTable : new RepositoryTable[]{RepositoryTable.ENTITY,
                                                                     RepositoryTable.RELATIONSHIP,
                                                                     RepositoryTable.CLASSIFICATION})
        {
            String tableName      = repositoryTable.getTableName();
            String typeNameColumn = RepositoryColumn.TYPE_NAME.getColumnName();

            String selectChains = "select distinct " + typeNameColumn + " from " + tableName +
                    " where " + typeNameColumn + " like '%" + marker + "%';";

            /*
             * Only the one column is selected, so only the one column may be described - getMatchingRows()
             * reads every column the map names out of the result set, and the table's full map would have it
             * looking for columns this query never asked for.
             */
            Map<String, Integer> typeNameColumnMap = new HashMap<>();

            typeNameColumnMap.put(typeNameColumn, RepositoryColumn.TYPE_NAME.getColumnType().getJdbcType());

            try
            {
                List<Map<String, JDBCDataValue>> rows = jdbcResourceConnector.getMatchingRows(jdbcConnection,
                                                                                              selectChains,
                                                                                              typeNameColumnMap);

                if (rows == null)
                {
                    continue;
                }

                for (Map<String, JDBCDataValue> row : rows)
                {
                    String storedChain = baseMapper.getStringPropertyFromColumn(typeNameColumn, row, true);

                    if (storedChain == null)
                    {
                        continue;
                    }

                    String requiredChain = storedChain.substring(0, storedChain.indexOf(marker) + marker.length()) + newSuffix;

                    if (! requiredChain.equals(storedChain))
                    {
                        jdbcResourceConnector.issueSQLCommand(jdbcConnection,
                                                              "update " + tableName +
                                                                      " set " + typeNameColumn + " = '" + requiredChain + "'" +
                                                                      " where " + typeNameColumn + " = '" + storedChain + "';");
                        repairCount++;
                    }
                }
            }
            catch (PropertyServerException sqlException)
            {
                throw new RepositoryErrorException(PostgresErrorCode.UNEXPECTED_EXCEPTION.getMessageDefinition(repositoryName,
                                                                                                               sqlException.getClass().getName(),
                                                                                                               methodName,
                                                                                                               sqlException.getMessage()),
                                                   this.getClass().getName(),
                                                   methodName,
                                                   sqlException);
            }
        }

        return repairCount;
    }


    /**
     * Extract the repository control table from the database schema.  This is used to validate that the
     * server is using the correct repository.
     *
     * @return contents of the control table (only 1 row expected)
     * @throws RepositoryErrorException problem connecting to the database
     */
    public ControlMapper getControlTable() throws RepositoryErrorException
    {
        final String methodName = "getControlTable";

        try
        {
            List<Map<String, JDBCDataValue>> controlTable = jdbcResourceConnector.getRows(jdbcConnection,
                                                                                          RepositoryTable.CONTROL.getTableName(),
                                                                                          RepositoryTable.CONTROL.getColumnNameTypeMap());

            if (controlTable == null)
            {
                return null;
            }

            return new ControlMapper(repositoryName, controlTable);
        }
        catch (PropertyServerException sqlException)
        {
            throw new RepositoryErrorException(PostgresErrorCode.UNEXPECTED_EXCEPTION.getMessageDefinition(repositoryName,
                                                                                                           sqlException.getClass().getName(),
                                                                                                           methodName,
                                                                                                           sqlException.getMessage()),
                                               this.getClass().getName(),
                                               methodName,
                                               sqlException);
        }
    }


    /**
     * Save the control table row to the database.
     *
     * @param controlMapper control mapper filled with the desired values.
     *
     * @throws RepositoryErrorException problem connecting to the database
     */
    public void saveControlTable(ControlMapper controlMapper) throws RepositoryErrorException
    {
        final String methodName = "saveControlTable";

        try
        {
             jdbcResourceConnector.insertRowIntoTable(jdbcConnection,
                                                      RepositoryTable.CONTROL.getTableName(),
                                                      controlMapper.getControlTableRow());
        }
        catch (PropertyServerException sqlException)
        {
            throw new RepositoryErrorException(PostgresErrorCode.UNEXPECTED_EXCEPTION.getMessageDefinition(repositoryName,
                                                                                                           sqlException.getClass().getName(),
                                                                                                           methodName,
                                                                                                           sqlException.getMessage()),
                                               this.getClass().getName(),
                                               methodName,
                                               sqlException);
        }
    }


    /**
     * Retrieve the stored copy of a type definition.
     *
     * @param typeGUID unique identifier of the type definition
     * @return mapper for the stored row, or null if the type definition is not stored
     * @throws RepositoryErrorException problem communicating with the database
     */
    public TypeDefinitionMapper getTypeDefinition(String typeGUID) throws RepositoryErrorException
    {
        final String methodName = "getTypeDefinition";

        try
        {
            Map<String, JDBCDataValue> typeDefinitionRow = jdbcResourceConnector.getMatchingRow(jdbcConnection,
                                                                                                RepositoryTable.TYPE_DEFINITION.getTableName(),
                                                                                                RepositoryColumn.TYPE_GUID.getColumnName() + " = " + getSQLStringLiteral(typeGUID),
                                                                                                RepositoryTable.TYPE_DEFINITION.getColumnNameTypeMap());

            if (typeDefinitionRow == null)
            {
                return null;
            }

            return new TypeDefinitionMapper(repositoryName, typeDefinitionRow);
        }
        catch (PropertyServerException sqlException)
        {
            throw new RepositoryErrorException(PostgresErrorCode.UNEXPECTED_EXCEPTION.getMessageDefinition(repositoryName,
                                                                                                           sqlException.getClass().getName(),
                                                                                                           methodName,
                                                                                                           sqlException.getMessage()),
                                               this.getClass().getName(),
                                               methodName,
                                               sqlException);
        }
    }


    /**
     * Retrieve all the stored type definitions in the order they were first stored.  The unique identifier
     * breaks ties so that the order is the same on every call.
     *
     * @return list of mappers for the stored rows (empty if there are none)
     * @throws RepositoryErrorException problem communicating with the database
     */
    public List<TypeDefinitionMapper> getTypeDefinitions() throws RepositoryErrorException
    {
        final String methodName = "getTypeDefinitions";

        List<TypeDefinitionMapper> typeDefinitions = new ArrayList<>();

        try
        {
            List<Map<String, JDBCDataValue>> typeDefinitionRows = jdbcResourceConnector.getMatchingRows(jdbcConnection,
                                                                                                        "select * from " + RepositoryTable.TYPE_DEFINITION.getTableName() +
                                                                                                                " order by " + RepositoryColumn.FIRST_STORED_TIME.getColumnName() +
                                                                                                                ", " + RepositoryColumn.TYPE_GUID.getColumnName() + ";",
                                                                                                        RepositoryTable.TYPE_DEFINITION.getColumnNameTypeMap());

            if (typeDefinitionRows != null)
            {
                for (Map<String, JDBCDataValue> typeDefinitionRow : typeDefinitionRows)
                {
                    typeDefinitions.add(new TypeDefinitionMapper(repositoryName, typeDefinitionRow));
                }
            }

            return typeDefinitions;
        }
        catch (PropertyServerException sqlException)
        {
            throw new RepositoryErrorException(PostgresErrorCode.UNEXPECTED_EXCEPTION.getMessageDefinition(repositoryName,
                                                                                                           sqlException.getClass().getName(),
                                                                                                           methodName,
                                                                                                           sqlException.getMessage()),
                                               this.getClass().getName(),
                                               methodName,
                                               sqlException);
        }
    }


    /**
     * Store a type definition, replacing any row already held for it.  The insert used by the resource
     * connector ignores a row whose key is already present ("on conflict do nothing"), so the old row is
     * deleted first.  Both statements are in this unit of work, so the replacement is seen as a whole or not
     * at all.
     *
     * @param typeDefinitionMapper mapper for the new row
     * @throws RepositoryErrorException problem communicating with the database
     */
    public void saveTypeDefinition(TypeDefinitionMapper typeDefinitionMapper) throws RepositoryErrorException
    {
        final String methodName = "saveTypeDefinition";

        try
        {
            this.deleteTypeDefinition(typeDefinitionMapper.getTypeGUID());

            jdbcResourceConnector.insertRowIntoTable(jdbcConnection,
                                                     RepositoryTable.TYPE_DEFINITION.getTableName(),
                                                     typeDefinitionMapper.getTypeDefinitionRow());
        }
        catch (PropertyServerException sqlException)
        {
            throw new RepositoryErrorException(PostgresErrorCode.UNEXPECTED_EXCEPTION.getMessageDefinition(repositoryName,
                                                                                                           sqlException.getClass().getName(),
                                                                                                           methodName,
                                                                                                           sqlException.getMessage()),
                                               this.getClass().getName(),
                                               methodName,
                                               sqlException);
        }
    }


    /**
     * Remove the stored copy of a type definition.  Nothing happens if it is not stored.
     *
     * @param typeGUID unique identifier of the type definition
     * @throws RepositoryErrorException problem communicating with the database
     */
    public void removeTypeDefinition(String typeGUID) throws RepositoryErrorException
    {
        final String methodName = "removeTypeDefinition";

        try
        {
            this.deleteTypeDefinition(typeGUID);
        }
        catch (PropertyServerException sqlException)
        {
            throw new RepositoryErrorException(PostgresErrorCode.UNEXPECTED_EXCEPTION.getMessageDefinition(repositoryName,
                                                                                                           sqlException.getClass().getName(),
                                                                                                           methodName,
                                                                                                           sqlException.getMessage()),
                                               this.getClass().getName(),
                                               methodName,
                                               sqlException);
        }
    }


    /**
     * Issue the delete of a type definition's row.
     *
     * @param typeGUID unique identifier of the type definition
     * @throws PropertyServerException problem communicating with the database
     */
    private void deleteTypeDefinition(String typeGUID) throws PropertyServerException
    {
        jdbcResourceConnector.issueSQLCommand(jdbcConnection,
                                              "delete from " + RepositoryTable.TYPE_DEFINITION.getTableName() +
                                                      " where " + RepositoryColumn.TYPE_GUID.getColumnName() + " = " + getSQLStringLiteral(typeGUID) + ";");
    }


    /**
     * Return whether any instance of a type is stored - an entity, entity proxy, relationship or classification,
     * in any version and any status.  Soft-deleted instances are still rows in these tables, with a current_status
     * of DELETED, so they count; only purged instances, whose rows are gone, do not.
     * <br><br>
     * Each table is asked only whether one matching row exists ("limit 1"), and the tables are asked in turn so
     * that the search stops at the first table that holds one.  There is no index on type_guid, so a type with no
     * instances costs a scan of each table.  That is accepted because this is only asked when a type definition
     * is about to be deleted, which is rare, whereas an index would be paid for on every instance written.
     *
     * @param typeGUID unique identifier of the type definition
     * @return boolean
     * @throws RepositoryErrorException problem communicating with the database
     */
    public boolean isTypeInstantiated(String typeGUID) throws RepositoryErrorException
    {
        final String methodName = "isTypeInstantiated";

        try
        {
            for (RepositoryTable repositoryTable : new RepositoryTable[]{RepositoryTable.ENTITY,
                                                                         RepositoryTable.RELATIONSHIP,
                                                                         RepositoryTable.CLASSIFICATION})
            {
                long instanceCount = jdbcResourceConnector.countMatchingRows(jdbcConnection,
                                                                             "select count(*) from (select 1 from " + repositoryTable.getTableName() +
                                                                                     " where " + RepositoryColumn.TYPE_GUID.getColumnName() + " = " + getSQLStringLiteral(typeGUID) +
                                                                                     " limit 1) as instances;");

                if (instanceCount > 0)
                {
                    return true;
                }
            }

            return false;
        }
        catch (PropertyServerException sqlException)
        {
            throw new RepositoryErrorException(PostgresErrorCode.UNEXPECTED_EXCEPTION.getMessageDefinition(repositoryName,
                                                                                                           sqlException.getClass().getName(),
                                                                                                           methodName,
                                                                                                           sqlException.getMessage()),
                                               this.getClass().getName(),
                                               methodName,
                                               sqlException);
        }
    }


    /**
     * Return a value as a SQL string literal.  The resource connector's query methods take SQL text rather than
     * bound parameters, so a value from a caller is quoted here instead: each single quote inside it is doubled,
     * which is all a PostgreSQL literal needs when standard_conforming_strings is on (the default since
     * PostgreSQL 9.1), since a backslash is then an ordinary character.
     *
     * @param value value to quote
     * @return quoted value, or "null" if the value is null
     */
    static String getSQLStringLiteral(String value)
    {
        if (value == null)
        {
            return "null";
        }

        return "'" + value.replace("'", "''") + "'";
    }


    /**
     * Retrieve details about an entity from the store.  The entity mapper is returned to allow the caller to choose
     * what style of entity to return.
     *
     * @param guid unique identifier of the entity
     * @return entity mapper containing all that is known about the latest version of the entity
     * @throws RepositoryErrorException either a problem accessing the database or a mapping problem with the contents retrieved
     */
    public EntityMapper getEntityForUpdate(String guid) throws RepositoryErrorException
    {
        return this.getEntityFromStore(guid, null);
    }


    /**
     * Retrieve a relationship from the database.
     *
     * @param guid unique identifier of the relationship
     * @return  Relationship mapper
     * @throws RepositoryErrorException problem communicating with the database, or mapping the values returned
     */
    public RelationshipMapper getRelationshipForUpdate(String guid) throws RepositoryErrorException
    {
        return getRelationshipFromStore(guid, null);
    }


    /**
     * Retrieve details about an entity from the store.  The entity mapper is returned to allow the caller to choose
     * what style of entity to return.
     *
     * @param entityGUID unique identifier of the entity
     * @param classificationName name of classification
     * @return classification mapper containing all that is known about the latest version of the classification
     * @throws RepositoryErrorException either a problem accessing the database or a mapping problem with the contents retrieved
     */
    public ClassificationMapper getClassificationForUpdate(String entityGUID,
                                                           String classificationName) throws RepositoryErrorException
    {
        final String methodName = "getClassificationForUpdate";

        try
        {
            Map<String, JDBCDataValue> classificationRow = jdbcResourceConnector.getMatchingRow(jdbcConnection,
                                                                                                RepositoryTable.CLASSIFICATION.getTableName(),
                                                                                                RepositoryColumn.INSTANCE_GUID.getColumnName() + " = '" + entityGUID +
                                                                                                        "' and " + RepositoryColumn.CLASSIFICATION_NAME.getColumnName() + " = '" + classificationName + "'" +
                                                                                                        getAsOfTimeClause(null),
                                                                                                RepositoryTable.CLASSIFICATION.getColumnNameTypeMap());

            if (classificationRow != null)
            {
                BaseMapper baseMapper = new BaseMapper(repositoryName);

                long version = baseMapper.getLongPropertyFromColumn(RepositoryColumn.VERSION.getColumnName(), classificationRow, true);

                String whereClause = RepositoryColumn.INSTANCE_GUID.getColumnName() + " = '" + entityGUID +
                        "' and " + RepositoryColumn.CLASSIFICATION_NAME.getColumnName() + " = '" + classificationName +
                        "' and " + RepositoryColumn.VERSION.getColumnName() + " = " + version;


                List<Map<String, JDBCDataValue>> classificationProperties = jdbcResourceConnector.getMatchingRows(jdbcConnection,
                                                                                                                  RepositoryTable.CLASSIFICATION_ATTRIBUTE_VALUE.getTableName(),
                                                                                                                  whereClause,
                                                                                                                  RepositoryTable.CLASSIFICATION_ATTRIBUTE_VALUE.getColumnNameTypeMap());
                return new ClassificationMapper(classificationRow, classificationProperties, repositoryHelper, repositoryName);
            }
            else
            {
                return null;
            }
        }
        catch (PropertyServerException sqlException)
        {
            throw new RepositoryErrorException(PostgresErrorCode.UNEXPECTED_EXCEPTION.getMessageDefinition(repositoryName,
                                                                                                           sqlException.getClass().getName(),
                                                                                                           methodName,
                                                                                                           sqlException.getMessage()),
                                               this.getClass().getName(),
                                               methodName,
                                               sqlException);
        }
    }


    /**
     * Return the list of home classifications for an entity.
     *
     * @param guid unique identifier of the entity
     * @param localMetadataCollectionId unique identifier of the local metadata collection
     * @param asOfTime database time
     * @return list of classifications or null
     * @throws RepositoryErrorException problem communicating with the database
     */
    public List<ClassificationMapper> getHomeClassifications(String guid,
                                                             String localMetadataCollectionId,
                                                             Date   asOfTime) throws RepositoryErrorException
    {
        final String methodName = "getHomeClassifications";

        try
        {
            String whereClause = RepositoryColumn.INSTANCE_GUID.getColumnName() + " = '" + guid + "' and " + RepositoryColumn.METADATA_COLLECTION_GUID.getColumnName() + " = '" + localMetadataCollectionId + "' " + this.getAsOfTimeClause(asOfTime) + ";";

            List<Map<String, JDBCDataValue>> classifications = jdbcResourceConnector.getMatchingRows(jdbcConnection,
                                                                                                     RepositoryTable.CLASSIFICATION.getTableName(),
                                                                                                     whereClause,
                                                                                                     RepositoryTable.CLASSIFICATION.getColumnNameTypeMap());

            List<ClassificationMapper> classificationMappers = null;

            if (classifications != null)
            {
                classificationMappers = new ArrayList<>();

                for (Map<String, JDBCDataValue> classificationRow : classifications)
                {
                    if (classificationRow != null)
                    {
                        String classificationName = baseMapper.getStringPropertyFromColumn(RepositoryColumn.CLASSIFICATION_NAME.getColumnName(), classificationRow, true);
                        long   version            = baseMapper.getLongPropertyFromColumn(RepositoryColumn.VERSION.getColumnName(), classificationRow, true);

                        String classificationWhereClause = RepositoryColumn.INSTANCE_GUID.getColumnName() + " = '" + guid + "' and " + RepositoryColumn.VERSION.getColumnName() + " = " + version + " and " + RepositoryColumn.CLASSIFICATION_NAME.getColumnName() + " = '" + classificationName + "';";

                        List<Map<String, JDBCDataValue>> classificationProperties = jdbcResourceConnector.getMatchingRows(jdbcConnection,
                                                                                                                          RepositoryTable.CLASSIFICATION_ATTRIBUTE_VALUE.getTableName(),
                                                                                                                          classificationWhereClause,
                                                                                                                          RepositoryTable.CLASSIFICATION_ATTRIBUTE_VALUE.getColumnNameTypeMap());

                        ClassificationMapper classificationMapper = new ClassificationMapper(classificationRow,
                                                                                             classificationProperties,
                                                                                             repositoryHelper,
                                                                                             repositoryName);

                        classificationMappers.add(classificationMapper);
                    }
                }
            }

            return classificationMappers;
        }
        catch (PropertyServerException sqlException)
        {
            throw new RepositoryErrorException(PostgresErrorCode.UNEXPECTED_EXCEPTION.getMessageDefinition(repositoryName,
                                                                                                           sqlException.getClass().getName(),
                                                                                                           methodName,
                                                                                                           sqlException.getMessage()),
                                               this.getClass().getName(),
                                               methodName,
                                               sqlException);
        }
    }


    /**
     * Retrieve the version of an entity from the database that was active at the requested time.
     * Null is returned if there were no active instance.
     *
     * @param guid unique identifier of the entity
     * @param asOfTime requested time for the version
     * @return entity mapper
     * @throws RepositoryErrorException problem communicating with the database, or mapping the values returned
     */
    public EntityMapper getEntityFromStore(String guid,
                                           Date   asOfTime) throws RepositoryErrorException
    {
        final String methodName = "getEntityFromStore";

        try
        {
            Map<String, JDBCDataValue> entityRow = jdbcResourceConnector.getMatchingRow(jdbcConnection,
                                                                                        RepositoryTable.ENTITY.getTableName(),
                                                                                        RepositoryColumn.INSTANCE_GUID.getColumnName() + " = '" + guid + "'" + getAsOfTimeClause(asOfTime),
                                                                                        RepositoryTable.ENTITY.getColumnNameTypeMap());

            return this.getCompleteEntityFromStore(guid, entityRow, asOfTime);
        }
        catch (PropertyServerException sqlException)
        {
            throw new RepositoryErrorException(PostgresErrorCode.UNEXPECTED_EXCEPTION.getMessageDefinition(repositoryName,
                                                                                                           sqlException.getClass().getName(),
                                                                                                           methodName,
                                                                                                           sqlException.getMessage()),
                                               this.getClass().getName(),
                                               methodName,
                                               sqlException);
        }
    }


    /**
     * Retrieve the version of a relationship from the database that was active at the requested time.
     * Null is returned if there were no active instance.
     *
     * @param guid unique identifier of the relationship
     * @param asOfTime requested time for the version
     * @return relationship mapper
     * @throws RepositoryErrorException problem communicating with the database, or mapping the values returned
     */
    public RelationshipMapper getRelationshipFromStore(String guid,
                                                       Date   asOfTime) throws RepositoryErrorException
    {
        final String methodName = "getRelationshipFromStore";

        try
        {
            Map<String, JDBCDataValue> relationshipRow = jdbcResourceConnector.getMatchingRow(jdbcConnection,
                                                                                              RepositoryTable.RELATIONSHIP.getTableName(),
                                                                                              RepositoryColumn.INSTANCE_GUID.getColumnName() + " = '" + guid + "'" + getAsOfTimeClause(asOfTime),
                                                                                              RepositoryTable.RELATIONSHIP.getColumnNameTypeMap());

            return this.getCompleteRelationshipFromStore(guid, relationshipRow, asOfTime);
        }
        catch (PropertyServerException sqlException)
        {
            throw new RepositoryErrorException(PostgresErrorCode.UNEXPECTED_EXCEPTION.getMessageDefinition(repositoryName,
                                                                                                           sqlException.getClass().getName(),
                                                                                                           methodName,
                                                                                                           sqlException.getMessage()),
                                               this.getClass().getName(),
                                               methodName,
                                               sqlException);
        }
    }


    /**
     * This query is issued against the entity table and the entity attribute table.
     *
     * @param classificationQueryBuilder filled with conditions for the where clause for the SQL query
     * @param entityQueryBuilder filled with conditions for the where clause for the SQL query
     * @param asOfTime database time
     * @return list of matching entity mappers or null if nothing matches
     * @throws RepositoryErrorException problem communicating with the database, or mapping the values returned
     */
    public List<EntityMapper> retrieveEntitiesByProperties(QueryBuilder entityQueryBuilder,
                                                           QueryBuilder classificationQueryBuilder,
                                                           Date         asOfTime) throws RepositoryErrorException
    {
        final String methodName = "retrieveEntitiesByProperties";

        // No "distinct" - the entity table's primary key is (instance_guid, version) and the where clause built
        // by getAsOfTimeWhereClause() only ever narrows rows via EXISTS/IN subqueries, never a join, so this
        // query cannot return duplicate rows on its own. "distinct" is more than redundant here: postgres
        // rejects "order by <expression not in the select list>" on a "select distinct" query, which would
        // otherwise block PROPERTY_ASCENDING/PROPERTY_DESCENDING sequencing (see QueryBuilder.getSequencingPropertyOrderClause()).
        String sqlEntityQuery = "select * from " + RepositoryTable.ENTITY.getTableName() + " where " + entityQueryBuilder.getAsOfTimeWhereClause();

        try
        {
            List<Map<String, JDBCDataValue>> entityRows;

            if (classificationQueryBuilder == null)
            {
                entityRows = jdbcResourceConnector.getMatchingRows(jdbcConnection,
                                                                   sqlEntityQuery + entityQueryBuilder.getSequenceAndPaging(RepositoryTable.ENTITY.getTableName()),
                                                                   RepositoryTable.ENTITY.getColumnNameTypeMap());
            }
            else
            {
                entityRows = jdbcResourceConnector.getMatchingRows(jdbcConnection,
                                                                   sqlEntityQuery +
                                                                           classificationQueryBuilder.getClassificationMembershipClause(
                                                                                   RepositoryColumn.INSTANCE_GUID.getColumnName(RepositoryTable.ENTITY.getTableName())) +
                                                                           entityQueryBuilder.getSequenceAndPaging(RepositoryTable.ENTITY.getTableName()),
                                                                   RepositoryTable.ENTITY.getColumnNameTypeMap());
            }

            if (entityRows != null)
            {
                Map<String, EntityMapper> entityMappers = this.getCompleteEntitiesFromStore(entityRows, asOfTime);
                return new ArrayList<>(entityMappers.values());
            }
        }
        catch (PropertyServerException sqlException)
        {
            throw new RepositoryErrorException(PostgresErrorCode.UNEXPECTED_EXCEPTION.getMessageDefinition(repositoryName,
                                                                                                           sqlException.getClass().getName(),
                                                                                                           methodName,
                                                                                                           sqlException.getMessage()),
                                               this.getClass().getName(),
                                               methodName,
                                               sqlException);
        }

        return null;
    }


    /**
     * Count the entities that match the supplied criteria, without fetching and mapping the matching rows.
     * This query is issued against the entity table and the entity attribute table.
     *
     * @param entityQueryBuilder filled with conditions for the where clause for the SQL query
     * @param classificationQueryBuilder filled with conditions for the where clause for the SQL query
     * @param localMetadataCollectionId unique identifier of this repository's metadata collection - the count is
     *                                  restricted to the entities that this repository is responsible for
     *                                  counting (those it homes, plus any it is replicatedBy for) so that a
     *                                  federated count does not double-count entities replicated across more
     *                                  than one member of a cohort.  This restriction applies only to this count
     *                                  query - findEntities() continues to return every stored replica.
     * @return count of matching entities
     * @throws RepositoryErrorException problem communicating with the database
     */
    public long countEntitiesByProperties(QueryBuilder entityQueryBuilder,
                                          QueryBuilder classificationQueryBuilder,
                                          String       localMetadataCollectionId) throws RepositoryErrorException
    {
        final String methodName = "countEntitiesByProperties";

        String entityGUIDColumn = RepositoryColumn.INSTANCE_GUID.getColumnName(RepositoryTable.ENTITY.getTableName());
        String sqlEntityQuery = "select count(distinct " + entityGUIDColumn + ") from " + RepositoryTable.ENTITY.getTableName() + " where " +
                entityQueryBuilder.getAsOfTimeWhereClause() + entityQueryBuilder.getLocalMetadataCollectionClause(localMetadataCollectionId);

        try
        {
            if (classificationQueryBuilder == null)
            {
                return jdbcResourceConnector.countMatchingRows(jdbcConnection, sqlEntityQuery);
            }
            else
            {
                return jdbcResourceConnector.countMatchingRows(jdbcConnection,
                                                              sqlEntityQuery +
                                                                      classificationQueryBuilder.getClassificationMembershipClause(entityGUIDColumn));
            }
        }
        catch (PropertyServerException sqlException)
        {
            throw new RepositoryErrorException(PostgresErrorCode.UNEXPECTED_EXCEPTION.getMessageDefinition(repositoryName,
                                                                                                           sqlException.getClass().getName(),
                                                                                                           methodName,
                                                                                                           sqlException.getMessage()),
                                               this.getClass().getName(),
                                               methodName,
                                               sqlException);
        }
    }


    /**
     * This query is issued against the relationship table.
     *
     * @param queryBuilder where clause for the SQL query
     * @param asOfTime database time
     * @return list of matching relationship mappers or null if nothing matches
     * @throws RepositoryErrorException problem communicating with the database, or mapping the values returned
     */
    public List<RelationshipMapper> retrieveRelationships(QueryBuilder queryBuilder,
                                                          Date         asOfTime) throws RepositoryErrorException
    {
        final String methodName = "retrieveRelationships";

        // See the equivalent comment in retrieveEntitiesByProperties() - no "distinct" needed (the where clause
        // only narrows rows via EXISTS/IN subqueries, never a join), and it would otherwise block
        // PROPERTY_ASCENDING/PROPERTY_DESCENDING sequencing.
        String sqQuery = "select * from " + RepositoryTable.RELATIONSHIP.getTableName() + " where " + queryBuilder.getAsOfTimeWhereClause();
        try
        {
            List<Map<String, JDBCDataValue>> relationshipRows = jdbcResourceConnector.getMatchingRows(jdbcConnection,
                                                                                                      sqQuery + queryBuilder.getSequenceAndPaging(RepositoryTable.RELATIONSHIP.getTableName()),
                                                                                                      RepositoryTable.RELATIONSHIP.getColumnNameTypeMap());

            if (relationshipRows != null)
            {
                return this.getCompleteRelationshipsFromStore(relationshipRows, asOfTime);
            }
        }
        catch (PropertyServerException sqlException)
        {
            throw new RepositoryErrorException(PostgresErrorCode.UNEXPECTED_EXCEPTION.getMessageDefinition(repositoryName,
                                                                                                           sqlException.getClass().getName(),
                                                                                                           methodName,
                                                                                                           sqlException.getMessage()),
                                               this.getClass().getName(),
                                               methodName,
                                               sqlException);
        }

        return null;
    }


    /**
     * This query is issued against the relationship table and the relationship attribute table.
     *
     * @param queryBuilder populated with details of the where clause for the SQL query
     * @param asOfTime database time
     * @return list of matching relationship mappers or null if nothing matches
     * @throws RepositoryErrorException problem communicating with the database, or mapping the values returned
     */
    public List<RelationshipMapper> retrieveRelationshipsByProperties(QueryBuilder queryBuilder,
                                                                      Date         asOfTime) throws RepositoryErrorException
    {
        final String methodName = "retrieveRelationshipsByProperties";

        // See the equivalent comment in retrieveEntitiesByProperties() - no "distinct" needed (the where clause
        // only narrows rows via EXISTS/IN subqueries, never a join), and it would otherwise block
        // PROPERTY_ASCENDING/PROPERTY_DESCENDING sequencing.
        String sqlQuery = "select * from " + RepositoryTable.RELATIONSHIP.getTableName() + " where " + queryBuilder.getAsOfTimeWhereClause() + queryBuilder.getSequenceAndPaging(RepositoryTable.RELATIONSHIP.getTableName());

        try
        {
            List<Map<String, JDBCDataValue>> relationshipRows = jdbcResourceConnector.getMatchingRows(jdbcConnection,
                                                                                                      sqlQuery,
                                                                                                      RepositoryTable.RELATIONSHIP.getColumnNameTypeMap());

            if (relationshipRows != null)
            {
                return this.getCompleteRelationshipsFromStore(relationshipRows, asOfTime);
            }
        }
        catch (PropertyServerException sqlException)
        {
            throw new RepositoryErrorException(PostgresErrorCode.UNEXPECTED_EXCEPTION.getMessageDefinition(repositoryName,
                                                                                                           sqlException.getClass().getName(),
                                                                                                           methodName,
                                                                                                           sqlException.getMessage()),
                                               this.getClass().getName(),
                                               methodName,
                                               sqlException);
        }

        return null;
    }


    /**
     * Count the relationships that match the requested conditions, without fetching and mapping the matching rows.
     * This query is issued against the relationship table and the relationship attribute table.
     *
     * @param queryBuilder populated with details of the where clause for the SQL query
     * @param localMetadataCollectionId unique identifier of this repository's metadata collection - the count is
     *                                  restricted to the relationships that this repository is responsible for
     *                                  counting (those it homes, plus any it is replicatedBy for) so that a
     *                                  federated count does not double-count relationships replicated across
     *                                  more than one member of a cohort.  This restriction applies only to this
     *                                  count query - findRelationships() continues to return every stored
     *                                  replica.
     * @return count of matching relationships
     * @throws RepositoryErrorException problem communicating with the database
     */
    public long countRelationshipsByProperties(QueryBuilder queryBuilder,
                                               String       localMetadataCollectionId) throws RepositoryErrorException
    {
        final String methodName = "countRelationshipsByProperties";

        String relationshipGUIDColumn = RepositoryColumn.INSTANCE_GUID.getColumnName(RepositoryTable.RELATIONSHIP.getTableName());
        String sqlQuery = "select count(distinct " + relationshipGUIDColumn + ") from " + RepositoryTable.RELATIONSHIP.getTableName() + " where " +
                queryBuilder.getAsOfTimeWhereClause() + queryBuilder.getLocalMetadataCollectionClause(localMetadataCollectionId);

        try
        {
            return jdbcResourceConnector.countMatchingRows(jdbcConnection, sqlQuery);
        }
        catch (PropertyServerException sqlException)
        {
            throw new RepositoryErrorException(PostgresErrorCode.UNEXPECTED_EXCEPTION.getMessageDefinition(repositoryName,
                                                                                                           sqlException.getClass().getName(),
                                                                                                           methodName,
                                                                                                           sqlException.getMessage()),
                                               this.getClass().getName(),
                                               methodName,
                                               sqlException);
        }
    }


    /**
     * Retrieve the related information for an entity's classification.
     * Null is returned if there were no active instance.
     *
     * @param guid unique identifier of the entity
     * @param classificationRow appropriate row from table
     * @return entity mapper
     * @throws RepositoryErrorException problem communicating with the database, or mapping the values returned
     */
    public ClassificationMapper getCompleteClassificationFromStore(String                     guid,
                                                                   String                     classificationName,
                                                                   Map<String, JDBCDataValue> classificationRow) throws RepositoryErrorException
    {
        final String methodName = "getCompleteClassificationFromStore";

        try
        {
            if (classificationRow != null)
            {
                Object versionObject = classificationRow.get(RepositoryColumn.VERSION.getColumnName()).getDataValue();

                if (versionObject != null)
                {
                    String whereClause = RepositoryColumn.INSTANCE_GUID.getColumnName() + " = '" + guid + "' and " +
                            RepositoryColumn.CLASSIFICATION_NAME.getColumnName() + " = '" + classificationName + "' and " +
                            RepositoryColumn.VERSION.getColumnName() + " = " + versionObject;

                    List<Map<String, JDBCDataValue>> matchingRows = jdbcResourceConnector.getMatchingRows(jdbcConnection,
                                                                                                          RepositoryTable.CLASSIFICATION_ATTRIBUTE_VALUE.getTableName(),
                                                                                                          whereClause,
                                                                                                          RepositoryTable.CLASSIFICATION_ATTRIBUTE_VALUE.getColumnNameTypeMap());


                    return new ClassificationMapper(classificationRow,
                                                    matchingRows,
                                                    repositoryHelper,
                                                    repositoryName);
                }
            }
        }
        catch (PropertyServerException sqlException)
        {
            throw new RepositoryErrorException(PostgresErrorCode.UNEXPECTED_EXCEPTION.getMessageDefinition(repositoryName,
                                                                                                           sqlException.getClass().getName(),
                                                                                                           methodName,
                                                                                                           sqlException.getMessage()),
                                               this.getClass().getName(),
                                               methodName,
                                               sqlException);
        }

        return null;
    }


    /**
     * Retrieve the related information for an entity.
     * Null is returned if there were no active instance.
     *
     * @param guid unique identifier of the entity
     * @param entityRow appropriate row from table
     * @param asOfTime database time
     * @return entity mapper
     * @throws RepositoryErrorException problem communicating with the database, or mapping the values returned
     */
    public EntityMapper getCompleteEntityFromStore(String                     guid,
                                                   Map<String, JDBCDataValue> entityRow,
                                                   Date                       asOfTime) throws RepositoryErrorException
    {
        final String methodName = "getCompleteEntityFromStore";

        try
        {
            if (entityRow != null)
            {
                Object versionObject = entityRow.get(RepositoryColumn.VERSION.getColumnName()).getDataValue();

                if (versionObject != null)
                {
                    String whereClause = RepositoryColumn.INSTANCE_GUID.getColumnName() + " = '" + guid + "' and " + RepositoryColumn.VERSION.getColumnName() + " = " + versionObject;

                    List<Map<String, JDBCDataValue>> entityProperties = jdbcResourceConnector.getMatchingRows(jdbcConnection,
                                                                                                              RepositoryTable.ENTITY_ATTRIBUTE_VALUE.getTableName(),
                                                                                                              whereClause,
                                                                                                              RepositoryTable.ENTITY_ATTRIBUTE_VALUE.getColumnNameTypeMap());

                    Map<String, List<ClassificationMapper>> classificationMappersForEntityGUIDs = getClassificationMappersForEntityGUIDs(RepositoryColumn.INSTANCE_GUID.getColumnName() + " = '" + guid + "'" + getAsOfTimeClause(asOfTime));

                    return new EntityMapper(entityRow,
                                            entityProperties,
                                            classificationMappersForEntityGUIDs.get(guid),
                                            repositoryHelper,
                                            repositoryName);
                }
            }
        }
        catch (PropertyServerException sqlException)
        {
            throw new RepositoryErrorException(PostgresErrorCode.UNEXPECTED_EXCEPTION.getMessageDefinition(repositoryName,
                                                                                                           sqlException.getClass().getName(),
                                                                                                           methodName,
                                                                                                           sqlException.getMessage()),
                                               this.getClass().getName(),
                                               methodName,
                                               sqlException);
        }

        return null;
    }


    /**
     * Retrieve the related information for a relationship.
     * Null is returned if there was no active instance.
     *
     * @param guid unique identifier of the relationship
     * @param relationshipRow appropriate row from table
     * @param asOfTime time for the database query
     * @return relationship mapper
     * @throws RepositoryErrorException problem communicating with the database, or mapping the values returned
     */
    public RelationshipMapper getCompleteRelationshipFromStore(String                     guid,
                                                               Map<String, JDBCDataValue> relationshipRow,
                                                               Date                       asOfTime) throws RepositoryErrorException
    {
        final String methodName = "getCompleteRelationshipFromStore";

        try
        {
            if (relationshipRow != null)
            {
                long   version = baseMapper.getLongPropertyFromColumn(RepositoryColumn.VERSION.getColumnName(), relationshipRow, true);
                String end1GUID = baseMapper.getStringPropertyFromColumn(RepositoryColumn.END_1_GUID.getColumnName(), relationshipRow, true);
                String end2GUID = baseMapper.getStringPropertyFromColumn(RepositoryColumn.END_2_GUID.getColumnName(), relationshipRow, true);

                String whereClause = RepositoryColumn.INSTANCE_GUID.getColumnName() + " = '" + guid + "' and " + RepositoryColumn.VERSION.getColumnName() + " = " + version;

                List<Map<String, JDBCDataValue>> relationshipProperties = jdbcResourceConnector.getMatchingRows(jdbcConnection,
                                                                                                                RepositoryTable.RELATIONSHIP_ATTRIBUTE_VALUE.getTableName(),
                                                                                                                whereClause,
                                                                                                                RepositoryTable.RELATIONSHIP_ATTRIBUTE_VALUE.getColumnNameTypeMap());

                EntityMapper end1Mapper = this.getEntityFromStore(end1GUID, asOfTime);
                EntityMapper end2Mapper = this.getEntityFromStore(end2GUID, asOfTime);

                return new RelationshipMapper(relationshipRow, relationshipProperties, end1Mapper, end2Mapper, repositoryHelper, repositoryName);
            }
        }
        catch (PropertyServerException sqlException)
        {
            throw new RepositoryErrorException(PostgresErrorCode.UNEXPECTED_EXCEPTION.getMessageDefinition(repositoryName,
                                                                                                           sqlException.getClass().getName(),
                                                                                                           methodName,
                                                                                                           sqlException.getMessage()),
                                               this.getClass().getName(),
                                               methodName,
                                               sqlException);
        }

        return null;
    }


    /**
     * Retrieve the entities requested.
     *
     * @param entityGUIDs list of GUIDs to retrieve
     * @param asOfTime time required
     * @return map of guids and the corresponding entity mapper
     * @throws RepositoryErrorException problem retrieving values from the database
     */
    private Map<String, EntityMapper> getCompleteEntitiesFromGUIDs(List<String> entityGUIDs,
                                                                   Date         asOfTime) throws RepositoryErrorException
    {
        final String methodName = "getCompleteEntitiesFromGUIDs";

        // LinkedHashMap (not HashMap) so that the order in which entities were found in the database - which,
        // for callers that care about it, is the order the requested ORDER BY clause put them in - survives
        // being funnelled through this map rather than being scrambled by HashMap's unspecified iteration order.
        Map<String, EntityMapper> entities = new LinkedHashMap<>();

        if ((entityGUIDs != null) && (!entityGUIDs.isEmpty()))
        {
            try
            {
                QueryBuilder queryBuilder = new QueryBuilder(RepositoryTable.ENTITY.getTableName(),
                                                             RepositoryTable.ENTITY_ATTRIBUTE_VALUE.getTableName(),
                                                             repositoryHelper,
                                                             repositoryName);

                queryBuilder.setGUIDList(entityGUIDs);
                queryBuilder.setAsOfTime(asOfTime);

                /*
                 * These are the ends of relationships that have already been selected, so they are needed whatever
                 * their status.  The default filter leaves out DELETED entities, and a deleted relationship found by a
                 * search that includes deleted relationships - restore looks for exactly those - often has a deleted
                 * end.  Without it the relationship was built with no end and the mapping failed.  An empty list
                 * means every status.
                 */
                queryBuilder.setLimitResultsByStatus(new ArrayList<>());

                List<Map<String, JDBCDataValue>> entityRows = jdbcResourceConnector.getMatchingRows(jdbcConnection,
                                                                                                    RepositoryTable.ENTITY.getTableName(),
                                                                                                    queryBuilder.getAsOfTimeWhereClause() + queryBuilder.getSequenceAndPaging(RepositoryTable.ENTITY.getTableName()),
                                                                                                    RepositoryTable.ENTITY.getColumnNameTypeMap());

                return this.getCompleteEntitiesFromStore(entityRows, asOfTime);
            }
            catch (PropertyServerException sqlException)
            {
                throw new RepositoryErrorException(PostgresErrorCode.UNEXPECTED_EXCEPTION.getMessageDefinition(repositoryName,
                                                                                                               sqlException.getClass().getName(),
                                                                                                               methodName,
                                                                                                               sqlException.getMessage()),
                                                   this.getClass().getName(),
                                                   methodName,
                                                   sqlException);
            }
        }

        return entities;
    }


    /**
     * Retrieve the related information for a list of entities that were identified in a query.
     * Null is returned if there were no instances returned from the query.
     *
     * @param entityRows list of database rows for the matching entities
     * @param asOfTime time for the database query
     * @return map of guids to entity mappers
     * @throws RepositoryErrorException problem communicating with the database, or mapping the values returned
     */
    private Map<String, EntityMapper> getCompleteEntitiesFromStore(List<Map<String, JDBCDataValue>> entityRows,
                                                                   Date                             asOfTime) throws RepositoryErrorException
    {
        if ((entityRows != null) && (! entityRows.isEmpty()))
        {
            /*
             * Get the attributes for each of the entities returned
             */
            Map<String, DatabaseResultRows> databaseResultRowsMap = this.getAttributesDatabaseResults(entityRows,
                                                                                                      RepositoryTable.ENTITY,
                                                                                                      RepositoryTable.ENTITY_ATTRIBUTE_VALUE);

            /*
             * Entities have an additional complication in that they have classifications.  These are matched by
             * asOfTime because their versions are independent of the entity versions.
             */
            QueryBuilder queryBuilder = new QueryBuilder(RepositoryTable.CLASSIFICATION.getTableName(),
                                                         RepositoryTable.CLASSIFICATION_ATTRIBUTE_VALUE.getTableName(),
                                                         repositoryHelper,
                                                         repositoryName);

            queryBuilder.setGUIDList(new ArrayList<>(databaseResultRowsMap.keySet()));
            queryBuilder.setAsOfTime(asOfTime);

            Map<String, List<ClassificationMapper>> classificationMappersForEntityGUIDs = getClassificationMappersForEntityGUIDs(queryBuilder.getAsOfTimeWhereClause() + queryBuilder.getSequenceAndPaging(RepositoryTable.CLASSIFICATION.getTableName()));

            /*
             * All of the information is assembled to build the entity mappers.
             */
            if (! databaseResultRowsMap.isEmpty())
            {
                // LinkedHashMap so the ORDER BY-established order from the originating SQL query (preserved by
                // databaseResultRowsMap being a LinkedHashMap too - see getAttributesDatabaseResults) survives
                // through to retrieveEntitiesByProperties()'s `new ArrayList<>(entityMappers.values())`, rather
                // than being scrambled by HashMap's unspecified iteration order.
                Map<String, EntityMapper> entityMappers = new LinkedHashMap<>();

                for (String instanceGUID : databaseResultRowsMap.keySet())
                {
                    DatabaseResultRows databaseResultRows = databaseResultRowsMap.get(instanceGUID);

                    entityMappers.put(instanceGUID, new EntityMapper(databaseResultRows.principleTableRow,
                                                                     databaseResultRows.propertyTableRows,
                                                                     classificationMappersForEntityGUIDs.get(instanceGUID),
                                                                     repositoryHelper,
                                                                     repositoryName));
                }

                return entityMappers;
            }
        }

        return null;
    }


    /**
     * Retrieve the related information for a list of relationships that were identified in a query.
     * Null is returned if there were no instances returned from the query.
     *
     * @param relationshipRows list of the matching relationships
     * @param asOfTime time for the database query
     * @return list of relationship mappers
     * @throws RepositoryErrorException problem communicating with the database, or mapping the values returned
     */
    private List<RelationshipMapper> getCompleteRelationshipsFromStore(List<Map<String, JDBCDataValue>> relationshipRows,
                                                                       Date                             asOfTime) throws RepositoryErrorException
    {
        if ((relationshipRows != null) && (! relationshipRows.isEmpty()))
        {
            Map<String, DatabaseResultRows> mapperResultRowsMap = this.getAttributesDatabaseResults(relationshipRows,
                                                                                                    RepositoryTable.RELATIONSHIP,
                                                                                                    RepositoryTable.RELATIONSHIP_ATTRIBUTE_VALUE);

            if (! mapperResultRowsMap.isEmpty())
            {
                /*
                 * Relationships each link to two entities.  Retrieve details about the linked ends
                 */
                List<String> entityGUIDs = new ArrayList<>();
                for (Map<String, JDBCDataValue> relationshipRow : relationshipRows)
                {
                    String entityGUID = baseMapper.getStringPropertyFromColumn(RepositoryColumn.END_1_GUID.getColumnName(), relationshipRow, true);

                    if (! entityGUIDs.contains(entityGUID))
                    {
                        entityGUIDs.add(entityGUID);
                    }

                    entityGUID = baseMapper.getStringPropertyFromColumn(RepositoryColumn.END_2_GUID.getColumnName(), relationshipRow, true);

                    if (! entityGUIDs.contains(entityGUID))
                    {
                        entityGUIDs.add(entityGUID);
                    }
                }

                Map<String, EntityMapper> entityEnds = getCompleteEntitiesFromGUIDs(entityGUIDs, asOfTime);

                /*
                 * All of the information is available to create the relationships
                 */
                List<RelationshipMapper> relationshipMappers = new ArrayList<>();

                for (DatabaseResultRows databaseResultRows : mapperResultRowsMap.values())
                {
                    String end1GUID = baseMapper.getStringPropertyFromColumn(RepositoryColumn.END_1_GUID.getColumnName(), databaseResultRows.principleTableRow, true);
                    String end2GUID = baseMapper.getStringPropertyFromColumn(RepositoryColumn.END_2_GUID.getColumnName(), databaseResultRows.principleTableRow, true);

                    EntityMapper end1Mapper = entityEnds.get(end1GUID);
                    EntityMapper end2Mapper = entityEnds.get(end2GUID);

                    relationshipMappers.add(new RelationshipMapper(databaseResultRows.principleTableRow, databaseResultRows.propertyTableRows, end1Mapper, end2Mapper, repositoryHelper, repositoryName));
                }

                return relationshipMappers;
            }
        }

        return null;
    }


    /**
     * Retrieve the attribute rows that match the instance rows returned.
     *
     * @param instanceRows rows from principle instance table (entity or relationship)
     * @param principleTable table holding instance header
     * @param attributesTable the attributes table to retrieve from
     * @return organised database results
     * @throws RepositoryErrorException unexpected exception retrieving values from the database
     */
    private Map<String, DatabaseResultRows> getAttributesDatabaseResults(List<Map<String, JDBCDataValue>> instanceRows,
                                                                         RepositoryTable                  principleTable,
                                                                         RepositoryTable                  attributesTable) throws RepositoryErrorException
    {
        final String methodName = "getAttributesDatabaseResults";

        try
        {
            // LinkedHashMap (not HashMap) so that the row order the originating SQL query's ORDER BY clause
            // established (instanceRows is iterated below in that order) is preserved when this map's entries
            // are later iterated by callers such as getCompleteEntitiesFromStore() and
            // getCompleteRelationshipsFromStore() - HashMap's iteration order bears no relation to insertion
            // order, so any requested sequencing (GUID, creation date, property value, ...) would otherwise be
            // silently lost between the database returning correctly-ordered rows and the client receiving them.
            Map<String, DatabaseResultRows> databaseResultRowsMap = new LinkedHashMap<>();

            QueryBuilder queryBuilder = new QueryBuilder(principleTable.getTableName(),
                                                         attributesTable.getTableName(),
                                                         repositoryHelper,
                                                         repositoryName);
            List<String> instanceGUIDs  = new ArrayList<>();

            StringBuilder instanceWhereClause = new StringBuilder();
            boolean       firstInstance       = true;

            /*
             * Step through the results and use the first row returned for each instance GUID.
             * Build up a composite query that returns all of the attributes for all of
             * the instances.
             */
            for (Map<String, JDBCDataValue> instanceRow : instanceRows)
            {
                String instanceGUID = baseMapper.getStringPropertyFromColumn(RepositoryColumn.INSTANCE_GUID.getColumnName(), instanceRow, true);

                if (! instanceGUIDs.contains(instanceGUID))
                {
                    /*
                     * New instance.
                     */
                    instanceGUIDs.add(instanceGUID);

                    /*
                     * The retrieve of the properties is by version for speed.
                     */
                    long version = baseMapper.getLongPropertyFromColumn(RepositoryColumn.VERSION.getColumnName(), instanceRow, true);

                    if (firstInstance)
                    {
                        firstInstance = false;
                    }
                    else
                    {
                        instanceWhereClause.append(" or ");
                    }

                    instanceWhereClause.append(queryBuilder.getPrimaryKeysClause(instanceGUID, version, null));

                    DatabaseResultRows databaseResultRows = new DatabaseResultRows();
                    databaseResultRows.principleTableRow = instanceRow;

                    databaseResultRowsMap.put(instanceGUID, databaseResultRows);
                }
            }

            /*
             * Retrieve the attribute rows and organize them by instance GUID.
             */
            List<Map<String, JDBCDataValue>> attributeRows = jdbcResourceConnector.getMatchingRows(jdbcConnection,
                                                                                                   attributesTable.getTableName(),
                                                                                                   instanceWhereClause.toString(),
                                                                                                   attributesTable.getColumnNameTypeMap());

            if (attributeRows != null)
            {
                for (Map<String, JDBCDataValue> attributeRow : attributeRows)
                {
                    String instanceGUID = baseMapper.getStringPropertyFromColumn(RepositoryColumn.INSTANCE_GUID.getColumnName(), attributeRow, true);

                    DatabaseResultRows databaseResultRows = databaseResultRowsMap.get(instanceGUID);

                    if (databaseResultRows.propertyTableRows == null)
                    {
                        databaseResultRows.propertyTableRows = new ArrayList<>();
                    }

                    databaseResultRows.propertyTableRows.add(attributeRow);
                }
            }

            return databaseResultRowsMap;
        }
        catch (PropertyServerException sqlException)
        {
            throw new RepositoryErrorException(PostgresErrorCode.UNEXPECTED_EXCEPTION.getMessageDefinition(repositoryName,
                                                                                                           sqlException.getClass().getName(),
                                                                                                           methodName,
                                                                                                           sqlException.getMessage()),
                                               this.getClass().getName(),
                                               methodName,
                                               sqlException);
        }
    }


    /**
     * Return the list of classifications for each of the requested entityGUIDs.
     *
     * @param whereClause the lists the required guids and the asOfTime.
     * @return map of guids to lists of associated classification mappers (maybe empty but not null)
     * @throws RepositoryErrorException unexpected problem retrieving related information from the database.
     */
    private Map<String, List<ClassificationMapper>> getClassificationMappersForEntityGUIDs(String whereClause) throws RepositoryErrorException
    {
        final String methodName = "getClassificationMappersForEntityGUIDs";

        Map<String, List<ClassificationMapper>> classificationMappersForEntity = new HashMap<>();

        try
        {
            /*
             * Retrieve the rows of classifications for the requested entities at the requested time.
             */
            List<Map<String, JDBCDataValue>> classifications = jdbcResourceConnector.getMatchingRows(jdbcConnection,
                                                                                                     RepositoryTable.CLASSIFICATION.getTableName(),
                                                                                                     whereClause,
                                                                                                     RepositoryTable.CLASSIFICATION.getColumnNameTypeMap());

            if (classifications != null)
            {
                /*
                 * Since one or more of the entities has at least one classification, then we need to match the version
                 * of these classifications with the entity GUID, in order to retrieve the correct version of the
                 * classification for the desired time.  (This is because the version of the classification is
                 * independent of the version of the entity).
                 */
                Map<String, DatabaseResultRows> mapperResultRowsMap = new HashMap<>();
                QueryBuilder                    queryBuilder        = new QueryBuilder(RepositoryTable.CLASSIFICATION.getTableName(),
                                                                                       RepositoryTable.CLASSIFICATION_ATTRIBUTE_VALUE.getTableName(),
                                                                                       repositoryHelper,
                                                                                       repositoryName);

                StringBuilder classificationWhereClause = new StringBuilder();

                boolean       firstClassification       = true;

                for (Map<String, JDBCDataValue> classificationRow : classifications)
                {
                    String instanceGUID       = baseMapper.getStringPropertyFromColumn(RepositoryColumn.INSTANCE_GUID.getColumnName(), classificationRow, true);
                    String classificationName = baseMapper.getStringPropertyFromColumn(RepositoryColumn.CLASSIFICATION_NAME.getColumnName(), classificationRow, true);
                    long   version            = baseMapper.getLongPropertyFromColumn(RepositoryColumn.VERSION.getColumnName(), classificationRow, true);

                    if (firstClassification)
                    {
                        firstClassification = false;
                    }
                    else
                    {
                        classificationWhereClause.append(" or ");
                    }

                    classificationWhereClause.append(queryBuilder.getPrimaryKeysClause(instanceGUID, version, classificationName));

                    DatabaseResultRows databaseResultRows = mapperResultRowsMap.get(instanceGUID);

                    if (databaseResultRows == null)
                    {
                        databaseResultRows = new DatabaseResultRows();
                    }

                    if (databaseResultRows.propertyTableRows == null)
                    {
                        databaseResultRows.propertyTableRows = new ArrayList<>();
                    }

                    if (databaseResultRows.classifications == null)
                    {
                        databaseResultRows.classifications = new HashMap<>();
                    }

                    DatabaseResultRows classificationMapperRow = databaseResultRows.classifications.get(classificationName);

                    if (classificationMapperRow == null)
                    {
                        classificationMapperRow = new DatabaseResultRows();
                    }

                    classificationMapperRow.principleTableRow = classificationRow;

                    databaseResultRows.classifications.put(classificationName, classificationMapperRow);
                    mapperResultRowsMap.put(instanceGUID, databaseResultRows);
                }

                /*
                 * Now we know which versions of each classification we need for each entity, we can retrieve all of the attributes for all of these entities.
                 * The returned rows are then organizes with their classification into mapperResultRowsMap.
                 */
                List<Map<String, JDBCDataValue>> classificationAttributes = jdbcResourceConnector.getMatchingRows(jdbcConnection,
                                                                                                                  RepositoryTable.CLASSIFICATION_ATTRIBUTE_VALUE.getTableName(),
                                                                                                                  classificationWhereClause.toString(),
                                                                                                                  RepositoryTable.CLASSIFICATION_ATTRIBUTE_VALUE.getColumnNameTypeMap());

                if (classificationAttributes != null)
                {
                    for (Map<String, JDBCDataValue> classificationAttributeRow : classificationAttributes)
                    {
                        String instanceGUID       = baseMapper.getStringPropertyFromColumn(RepositoryColumn.INSTANCE_GUID.getColumnName(), classificationAttributeRow, true);
                        String classificationName = baseMapper.getStringPropertyFromColumn(RepositoryColumn.CLASSIFICATION_NAME.getColumnName(), classificationAttributeRow, true);

                        DatabaseResultRows databaseResultRows = mapperResultRowsMap.get(instanceGUID);

                        DatabaseResultRows classificationAttributesMapperResults = databaseResultRows.classifications.get(classificationName);

                        if (classificationAttributesMapperResults.propertyTableRows == null)
                        {
                            classificationAttributesMapperResults.propertyTableRows = new ArrayList<>();
                        }

                        classificationAttributesMapperResults.propertyTableRows.add(classificationAttributeRow);
                    }
                }

                /*
                 * All of the results are retrieved and organized.  What remains is to build the classification
                 * mappers for each entity.
                 */
                if (! mapperResultRowsMap.isEmpty())
                {
                    for (String instanceGUID : mapperResultRowsMap.keySet())
                    {
                        DatabaseResultRows databaseResultRows = mapperResultRowsMap.get(instanceGUID);


                        if ((databaseResultRows != null) && (databaseResultRows.classifications != null))
                        {
                            List<ClassificationMapper> classificationMappers = new ArrayList<>();

                            for (String classificationName : databaseResultRows.classifications.keySet())
                            {
                                DatabaseResultRows classificationMapperResults = databaseResultRows.classifications.get(classificationName);
                                ClassificationMapper classificationMapper = new ClassificationMapper(classificationMapperResults.principleTableRow,
                                                                                                     classificationMapperResults.propertyTableRows,
                                                                                                     repositoryHelper,
                                                                                                     repositoryName);

                                classificationMappers.add(classificationMapper);
                            }

                            if (! classificationMappers.isEmpty())
                            {
                                classificationMappersForEntity.put(instanceGUID, classificationMappers);
                            }
                        }
                    }
                }

            }
        }
        catch (PropertyServerException sqlException)
        {
            throw new RepositoryErrorException(PostgresErrorCode.UNEXPECTED_EXCEPTION.getMessageDefinition(repositoryName,
                                                                                                           sqlException.getClass().getName(),
                                                                                                           methodName,
                                                                                                           sqlException.getMessage()),
                                               this.getClass().getName(),
                                               methodName,
                                               sqlException);
        }

        return classificationMappersForEntity;
    }


    /**
     * Gather information from a database retrieval that can be used to build a mapper
     * (entity or relationship).
     */
    static class DatabaseResultRows
    {
        Map<String, JDBCDataValue>       principleTableRow = null;
        List<Map<String, JDBCDataValue>> propertyTableRows = null;

        Map<String, DatabaseResultRows> classifications = null;
    }



    /**
     * Return the list of versions for an entity.
     *
     * @param guid unique identifier of the instance
     * @param fromTime starting time
     * @param toTime ending time
     * @param oldestFirst ordering
     * @return list of instance versions
     * @throws RepositoryErrorException problem communicating with the database
     */
    public List<EntityMapper> getEntityHistoryFromStore(String  guid,
                                                        Date    fromTime,
                                                        Date    toTime,
                                                        boolean oldestFirst) throws RepositoryErrorException
    {
        final String methodName = "getEntityHistoryFromStore";

        List<EntityMapper> entityMappers = new ArrayList<>();

        try
        {
            List<Map<String, JDBCDataValue>> entityRows = jdbcResourceConnector.getMatchingRows(jdbcConnection,
                                                                                                RepositoryTable.ENTITY.getTableName(),
                                                                                                RepositoryColumn.INSTANCE_GUID.getColumnName() + " = '" + guid + "'" +
                                                                                                        getDateRangeClause(fromTime, toTime, oldestFirst),
                                                                                                RepositoryTable.ENTITY.getColumnNameTypeMap());

            if (entityRows != null)
            {
                for (Map<String, JDBCDataValue> entityRow : entityRows)
                {
                    Date versionEndTime = baseMapper.getDatePropertyFromColumn(RepositoryColumn.VERSION_END_TIME.getColumnName(), entityRow, false);

                    entityMappers.add(this.getCompleteEntityFromStore(guid, entityRow, versionEndTime));
                }
            }
        }
        catch (PropertyServerException sqlException)
        {
            throw new RepositoryErrorException(PostgresErrorCode.UNEXPECTED_EXCEPTION.getMessageDefinition(repositoryName,
                                                                                                           sqlException.getClass().getName(),
                                                                                                           methodName,
                                                                                                           sqlException.getMessage()),
                                               this.getClass().getName(),
                                               methodName,
                                               sqlException);
        }

        if (! entityMappers.isEmpty())
        {
            return entityMappers;
        }

        return null;
    }


    /**
     * Return the versions of the entities, relationships and classifications that became the latest version in
     * a period of time.  Each version is a change to the repository.  The versions of a purged instance are no
     * longer in the tables and so they are not returned.
     *
     * @param fromTime start of the period (inclusive) - null means from the earliest change
     * @param toTime end of the period (exclusive)
     * @param maxChanges maximum number of changes to return, taking the oldest first - 0 for no limit
     * @return list of changes, oldest first
     * @throws RepositoryErrorException problem communicating with the database
     */
    public List<InstanceChange> getInstanceChangesFromStore(Date fromTime,
                                                            Date toTime,
                                                            int  maxChanges) throws RepositoryErrorException
    {
        final String methodName = "getInstanceChangesFromStore";

        final String instanceCategoryColumn      = "instance_category";
        final String previousStatusColumn        = "previous_status";
        final String previousEffectiveFromColumn = "previous_effective_from_time";
        final String previousEffectiveToColumn   = "previous_effective_to_time";

        /*
         * Each version is joined to the version before it, so that the caller can tell a restore from an update,
         * and a change to the effectivity dates from a change to the properties.  The versions of an instance
         * created in this repository are numbered consecutively.
         */
        String sqlCommand = this.getInstanceChangesSelect(TypeDefCategory.ENTITY_DEF, RepositoryTable.ENTITY, fromTime, toTime) +
                " union all " +
                this.getInstanceChangesSelect(TypeDefCategory.RELATIONSHIP_DEF, RepositoryTable.RELATIONSHIP, fromTime, toTime) +
                " union all " +
                this.getInstanceChangesSelect(TypeDefCategory.CLASSIFICATION_DEF, RepositoryTable.CLASSIFICATION, fromTime, toTime) +
                " order by " + RepositoryColumn.VERSION_START_TIME.getColumnName() + ", " +
                               RepositoryColumn.INSTANCE_GUID.getColumnName() + ", " +
                               instanceCategoryColumn + ", " +
                               RepositoryColumn.CLASSIFICATION_NAME.getColumnName() + ", " +
                               RepositoryColumn.VERSION.getColumnName();

        if (maxChanges > 0)
        {
            sqlCommand = sqlCommand + " limit " + maxChanges;
        }

        Map<String, Integer> columnNameTypeMap = new HashMap<>();

        columnNameTypeMap.put(instanceCategoryColumn, ColumnType.STRING.getJdbcType());
        columnNameTypeMap.put(previousStatusColumn, ColumnType.STRING.getJdbcType());
        columnNameTypeMap.put(previousEffectiveFromColumn, ColumnType.DATE.getJdbcType());
        columnNameTypeMap.put(previousEffectiveToColumn, ColumnType.DATE.getJdbcType());

        for (RepositoryColumn column : instanceChangeColumns)
        {
            columnNameTypeMap.put(column.getColumnName(), column.getColumnType().getJdbcType());
        }

        columnNameTypeMap.put(RepositoryColumn.CLASSIFICATION_NAME.getColumnName(), ColumnType.STRING.getJdbcType());
        columnNameTypeMap.put(RepositoryColumn.END_1_GUID.getColumnName(), ColumnType.STRING.getJdbcType());
        columnNameTypeMap.put(RepositoryColumn.END_2_GUID.getColumnName(), ColumnType.STRING.getJdbcType());

        List<InstanceChange> changes = new ArrayList<>();

        try
        {
            List<Map<String, JDBCDataValue>> rows = jdbcResourceConnector.getMatchingRows(jdbcConnection, sqlCommand, columnNameTypeMap);

            if (rows != null)
            {
                for (Map<String, JDBCDataValue> row : rows)
                {
                    InstanceChange change = new InstanceChange();

                    change.setInstanceCategory(this.getInstanceCategory(baseMapper.getStringPropertyFromColumn(instanceCategoryColumn, row, true)));
                    change.setInstanceGUID(baseMapper.getStringPropertyFromColumn(RepositoryColumn.INSTANCE_GUID.getColumnName(), row, true));
                    change.setClassificationName(baseMapper.getStringPropertyFromColumn(RepositoryColumn.CLASSIFICATION_NAME.getColumnName(), row, false));
                    change.setTypeName(this.getTypeNameFromChain(baseMapper.getStringPropertyFromColumn(RepositoryColumn.TYPE_NAME.getColumnName(), row, false)));
                    change.setVersion(baseMapper.getLongPropertyFromColumn(RepositoryColumn.VERSION.getColumnName(), row, true));
                    change.setChangeTime(baseMapper.getDatePropertyFromColumn(RepositoryColumn.VERSION_START_TIME.getColumnName(), row, true));
                    change.setStatus(this.getInstanceStatus(baseMapper.getStringPropertyFromColumn(RepositoryColumn.CURRENT_STATUS.getColumnName(), row, false)));
                    change.setPreviousStatus(this.getInstanceStatus(baseMapper.getStringPropertyFromColumn(previousStatusColumn, row, false)));
                    change.setEffectiveFromTime(baseMapper.getDatePropertyFromColumn(RepositoryColumn.EFFECTIVE_FROM_TIME.getColumnName(), row, false));
                    change.setEffectiveToTime(baseMapper.getDatePropertyFromColumn(RepositoryColumn.EFFECTIVE_TO_TIME.getColumnName(), row, false));
                    change.setPreviousEffectiveFromTime(baseMapper.getDatePropertyFromColumn(previousEffectiveFromColumn, row, false));
                    change.setPreviousEffectiveToTime(baseMapper.getDatePropertyFromColumn(previousEffectiveToColumn, row, false));
                    change.setUpdatedBy(baseMapper.getStringPropertyFromColumn(RepositoryColumn.UPDATED_BY.getColumnName(), row, false));
                    change.setMetadataCollectionId(baseMapper.getStringPropertyFromColumn(RepositoryColumn.METADATA_COLLECTION_GUID.getColumnName(), row, false));
                    change.setEntityOneGUID(baseMapper.getStringPropertyFromColumn(RepositoryColumn.END_1_GUID.getColumnName(), row, false));
                    change.setEntityTwoGUID(baseMapper.getStringPropertyFromColumn(RepositoryColumn.END_2_GUID.getColumnName(), row, false));
                    change.setLastOperationId(baseMapper.getStringPropertyFromColumn(RepositoryColumn.LAST_OPERATION_ID.getColumnName(), row, false));

                    if (change.getUpdatedBy() == null)
                    {
                        /*
                         * The first version of an instance has no updatedBy.
                         */
                        change.setUpdatedBy(baseMapper.getStringPropertyFromColumn(RepositoryColumn.CREATED_BY.getColumnName(), row, false));
                    }

                    changes.add(change);
                }
            }
        }
        catch (PropertyServerException sqlException)
        {
            throw new RepositoryErrorException(PostgresErrorCode.UNEXPECTED_EXCEPTION.getMessageDefinition(repositoryName,
                                                                                                           sqlException.getClass().getName(),
                                                                                                           methodName,
                                                                                                           sqlException.getMessage()),
                                               this.getClass().getName(),
                                               methodName,
                                               sqlException);
        }

        return changes;
    }


    /*
     * The columns that every instance table has, and that describe a change.
     */
    private static final RepositoryColumn[] instanceChangeColumns = new RepositoryColumn[]{
            RepositoryColumn.INSTANCE_GUID,
            RepositoryColumn.TYPE_NAME,
            RepositoryColumn.VERSION,
            RepositoryColumn.VERSION_START_TIME,
            RepositoryColumn.CURRENT_STATUS,
            RepositoryColumn.EFFECTIVE_FROM_TIME,
            RepositoryColumn.EFFECTIVE_TO_TIME,
            RepositoryColumn.CREATED_BY,
            RepositoryColumn.UPDATED_BY,
            RepositoryColumn.METADATA_COLLECTION_GUID,
            RepositoryColumn.LAST_OPERATION_ID};


    /**
     * Create the select statement that retrieves the versions of one kind of instance that became the latest
     * version in a period of time.
     *
     * @param instanceCategory kind of instance
     * @param table table that holds the instances
     * @param fromTime start of the period (inclusive) - null means from the earliest change
     * @param toTime end of the period (exclusive)
     * @return SQL
     */
    private String getInstanceChangesSelect(TypeDefCategory instanceCategory,
                                            RepositoryTable table,
                                            Date            fromTime,
                                            Date            toTime)
    {
        final String current  = "c";
        final String previous = "p";

        StringBuilder sql = new StringBuilder("select '");

        sql.append(instanceCategory.getOrdinal()).append("' as instance_category");

        for (RepositoryColumn column : instanceChangeColumns)
        {
            sql.append(", ").append(current).append(".").append(column.getColumnName());
        }

        if (table == RepositoryTable.CLASSIFICATION)
        {
            sql.append(", ").append(current).append(".").append(RepositoryColumn.CLASSIFICATION_NAME.getColumnName());
        }
        else
        {
            sql.append(", cast(null as text) as ").append(RepositoryColumn.CLASSIFICATION_NAME.getColumnName());
        }

        if (table == RepositoryTable.RELATIONSHIP)
        {
            sql.append(", ").append(current).append(".").append(RepositoryColumn.END_1_GUID.getColumnName());
            sql.append(", ").append(current).append(".").append(RepositoryColumn.END_2_GUID.getColumnName());
        }
        else
        {
            sql.append(", cast(null as text) as ").append(RepositoryColumn.END_1_GUID.getColumnName());
            sql.append(", cast(null as text) as ").append(RepositoryColumn.END_2_GUID.getColumnName());
        }

        sql.append(", ").append(previous).append(".").append(RepositoryColumn.CURRENT_STATUS.getColumnName()).append(" as previous_status");
        sql.append(", ").append(previous).append(".").append(RepositoryColumn.EFFECTIVE_FROM_TIME.getColumnName()).append(" as previous_effective_from_time");
        sql.append(", ").append(previous).append(".").append(RepositoryColumn.EFFECTIVE_TO_TIME.getColumnName()).append(" as previous_effective_to_time");

        sql.append(" from ").append(table.getTableName()).append(" ").append(current);
        sql.append(" left join ").append(table.getTableName()).append(" ").append(previous);
        sql.append(" on ").append(previous).append(".").append(RepositoryColumn.INSTANCE_GUID.getColumnName());
        sql.append(" = ").append(current).append(".").append(RepositoryColumn.INSTANCE_GUID.getColumnName());
        sql.append(" and ").append(previous).append(".").append(RepositoryColumn.VERSION.getColumnName());
        sql.append(" = ").append(current).append(".").append(RepositoryColumn.VERSION.getColumnName()).append(" - 1");

        if (table == RepositoryTable.CLASSIFICATION)
        {
            sql.append(" and ").append(previous).append(".").append(RepositoryColumn.CLASSIFICATION_NAME.getColumnName());
            sql.append(" = ").append(current).append(".").append(RepositoryColumn.CLASSIFICATION_NAME.getColumnName());
        }

        /*
         * The literals keep their milliseconds (see getAsOfTimeClause).
         */
        sql.append(" where ").append(current).append(".").append(RepositoryColumn.VERSION_START_TIME.getColumnName());
        sql.append(" < '").append(new java.sql.Timestamp(toTime.getTime())).append("'");

        if (fromTime != null)
        {
            sql.append(" and ").append(current).append(".").append(RepositoryColumn.VERSION_START_TIME.getColumnName());
            sql.append(" >= '").append(new java.sql.Timestamp(fromTime.getTime())).append("'");
        }

        if (table == RepositoryTable.ENTITY)
        {
            /*
             * An entity proxy is a stub for an entity that is stored somewhere else.
             */
            sql.append(" and (").append(current).append(".").append(RepositoryColumn.IS_PROXY.getColumnName()).append(" is null or ");
            sql.append(current).append(".").append(RepositoryColumn.IS_PROXY.getColumnName()).append(" = false)");
        }

        return sql.toString();
    }


    /**
     * The type name column holds the name of the instance's type followed by the names of its supertypes,
     * each wrapped in colons - for example ":Location:Referenceable:OpenMetadataRoot:".  Return the first
     * name, which is the type of the instance.
     *
     * @param storedTypeName value from the type name column
     * @return type name, or null
     */
    private String getTypeNameFromChain(String storedTypeName)
    {
        if ((storedTypeName == null) || (! storedTypeName.startsWith(":")))
        {
            return storedTypeName;
        }

        int endOfTypeName = storedTypeName.indexOf(':', 1);

        return (endOfTypeName > 1) ? storedTypeName.substring(1, endOfTypeName) : storedTypeName;
    }


    /**
     * Convert the category stored in a change row into its enum.
     *
     * @param ordinal ordinal of the enum as a string
     * @return enum
     */
    private TypeDefCategory getInstanceCategory(String ordinal)
    {
        for (TypeDefCategory typeDefCategory : TypeDefCategory.values())
        {
            if (String.valueOf(typeDefCategory.getOrdinal()).equals(ordinal))
            {
                return typeDefCategory;
            }
        }

        return TypeDefCategory.UNKNOWN_DEF;
    }


    /**
     * Convert the name of a status stored in a row into its enum.
     *
     * @param statusName name of the status
     * @return enum, or null if there is no status
     */
    private InstanceStatus getInstanceStatus(String statusName)
    {
        if (statusName != null)
        {
            for (InstanceStatus instanceStatus : InstanceStatus.values())
            {
                if (instanceStatus.getName().equals(statusName))
                {
                    return instanceStatus;
                }
            }
        }

        return null;
    }


    /**
     * Return the list of versions for an entity's classification.
     *
     * @param guid unique identifier of the instance
     * @param classificationName name of the classification within entity
     * @param fromTime starting time
     * @param toTime ending time
     * @param oldestFirst ordering
     * @return list of instance versions
     * @throws RepositoryErrorException problem communicating with the database
     */
    public List<ClassificationMapper> getClassificationHistoryFromStore(String  guid,
                                                                        String  classificationName,
                                                                        Date    fromTime,
                                                                        Date    toTime,
                                                                        boolean oldestFirst) throws RepositoryErrorException
    {
        final String methodName = "getClassificationHistoryFromStore";

        List<ClassificationMapper> classificationMappers = new ArrayList<>();

        try
        {
            List<Map<String, JDBCDataValue>> matchingRows = jdbcResourceConnector.getMatchingRows(jdbcConnection,
                                                                                                RepositoryTable.CLASSIFICATION.getTableName(),
                                                                                                RepositoryColumn.INSTANCE_GUID.getColumnName() + " = '" + guid + "' and " +
                                                                                                        RepositoryColumn.CLASSIFICATION_NAME.getColumnName() + " = '" + classificationName + "'" +
                                                                                                        getDateRangeClause(fromTime, toTime, oldestFirst),
                                                                                                RepositoryTable.CLASSIFICATION.getColumnNameTypeMap());

            if (matchingRows != null)
            {
                for (Map<String, JDBCDataValue> classificationRow : matchingRows)
                {
                    classificationMappers.add(this.getCompleteClassificationFromStore(guid, classificationName, classificationRow));
                }
            }
        }
        catch (PropertyServerException sqlException)
        {
            throw new RepositoryErrorException(PostgresErrorCode.UNEXPECTED_EXCEPTION.getMessageDefinition(repositoryName,
                                                                                                           sqlException.getClass().getName(),
                                                                                                           methodName,
                                                                                                           sqlException.getMessage()),
                                               this.getClass().getName(),
                                               methodName,
                                               sqlException);
        }

        if (! classificationMappers.isEmpty())
        {
            return classificationMappers;
        }

        return null;
    }


    /**
     * Return the list of versions for a relationship.
     *
     * @param guid unique identifier of the relationship
     * @param fromTime starting time
     * @param toTime ending time
     * @param oldestFirst ordering
     * @return list of instance versions
     * @throws RepositoryErrorException problem communicating with the database, or mapping the values returned
     */
    public List<RelationshipMapper> getRelationshipHistoryFromStore(String  guid,
                                                                    Date    fromTime,
                                                                    Date    toTime,
                                                                    boolean oldestFirst) throws RepositoryErrorException
    {
        final String methodName = "getRelationshipHistoryFromStore";

        List<RelationshipMapper> relationshipMappers = new ArrayList<>();

        try
        {
            List<Map<String, JDBCDataValue>> relationshipRows = jdbcResourceConnector.getMatchingRows(jdbcConnection,
                                                                                                      RepositoryTable.RELATIONSHIP.getTableName(),
                                                                                                      RepositoryColumn.INSTANCE_GUID.getColumnName() + " = '" + guid + "'" +
                                                                                                              getDateRangeClause(fromTime, toTime, oldestFirst),
                                                                                                      RepositoryTable.RELATIONSHIP.getColumnNameTypeMap());

            if (relationshipRows != null)
            {
                for (Map<String, JDBCDataValue> relationshipRow : relationshipRows)
                {
                    Date asOfTime = baseMapper.getDatePropertyFromColumn(RepositoryColumn.VERSION_START_TIME.getColumnName(), relationshipRow, true);
                    relationshipMappers.add(this.getCompleteRelationshipFromStore(guid, relationshipRow, asOfTime));
                }
            }
        }
        catch (PropertyServerException sqlException)
        {
            throw new RepositoryErrorException(PostgresErrorCode.UNEXPECTED_EXCEPTION.getMessageDefinition(repositoryName,
                                                                                                           sqlException.getClass().getName(),
                                                                                                           methodName,
                                                                                                           sqlException.getMessage()),
                                               this.getClass().getName(),
                                               methodName,
                                               sqlException);
        }

        if (! relationshipMappers.isEmpty())
        {
            return relationshipMappers;
        }

        return null;
    }


    /**
     * Create the part of the where clause that ensures that the correct version is returned.
     *
     * @param asOfTime database time to issue the query for - null means the latest version
     * @return fragment of SQL
     */
    private String getAsOfTimeClause(Date asOfTime)
    {
        if (asOfTime == null)
        {
            return " and " + RepositoryColumn.VERSION_END_TIME.getColumnName() + " is null";
        }
        else
        {
            // java.util.Date's own toString() (what plain string concatenation of a Date would produce here)
            // has no sub-second precision at all, unlike the millisecond-precision timestamps this same
            // asOfTime is compared against (version_start_time/version_end_time) - wrapping in
            // java.sql.Timestamp keeps the millisecond component in the generated SQL literal.
            String asOfTimeLiteral = new java.sql.Timestamp(asOfTime.getTime()).toString();
            // A version is current from its version_start_time up to, and including, its version_end_time:
            // the end time is set to one millisecond before the next version starts (see getVersionEndDate).
            // Both comparisons therefore include the boundary.  When either excluded it, there was a
            // millisecond at each change when no version of the instance was current, and an asOfTime read
            // for that moment reported that the instance did not exist.
            return " and (" + RepositoryColumn.VERSION_START_TIME.getColumnName() + " <= '" + asOfTimeLiteral + "' and (" + RepositoryColumn.VERSION_END_TIME.getColumnName() + " is null or " + RepositoryColumn.VERSION_END_TIME.getColumnName() + " >= '" + asOfTimeLiteral + "'))";
        }
    }


    /**
     * Create the part of the where clause that ensures that the correct version is returned.
     *
     * @param fromTime starting time
     * @param toTime ending time
     * @param oldestFirst ordering
     * @return fragment of SQL
     */
    private String getDateRangeClause(Date    fromTime,
                                      Date    toTime,
                                      boolean oldestFirst)
    {
        /*
         * The literals keep their milliseconds (see getAsOfTimeClause) - versions created within the same second
         * are otherwise indistinguishable.
         */
        String fromTimeLiteral = (fromTime == null) ? null : new java.sql.Timestamp(fromTime.getTime()).toString();
        String toTimeLiteral   = (toTime == null) ? null : new java.sql.Timestamp(toTime.getTime()).toString();

        if ((fromTime == null) && (toTime == null))
        {
            return getOrderByDateClause(oldestFirst);
        }
        else if (fromTime == null)
        {
            return " and (" + RepositoryColumn.VERSION_START_TIME.getColumnName() + " < '" + toTimeLiteral + "')" + getOrderByDateClause(oldestFirst);
        }
        else if (toTime == null)
        {
            return " and (" + RepositoryColumn.VERSION_END_TIME.getColumnName() + " is null or " + RepositoryColumn.VERSION_END_TIME.getColumnName() + " > '" + fromTimeLiteral + "')" + getOrderByDateClause(oldestFirst);
        }
        else
        {
            return " and (" + RepositoryColumn.VERSION_START_TIME.getColumnName() + " < '" + toTimeLiteral + "' and (" + RepositoryColumn.VERSION_END_TIME.getColumnName() + " is null or " + RepositoryColumn.VERSION_END_TIME.getColumnName() + " > '" + fromTimeLiteral + "'))" + getOrderByDateClause(oldestFirst);
        }
    }


    /**
     * Create an order by statement.
     *
     * @param oldestFirst ordering
     * @return fragment of sql
     */
    private String getOrderByDateClause(boolean oldestFirst)
    {
        if (oldestFirst)
        {
            return " order by " + RepositoryColumn.VERSION_START_TIME.getColumnName() + " asc";
        }
        else
        {
            return " order by " + RepositoryColumn.VERSION_START_TIME.getColumnName() + " desc";
        }
    }


    /**
     * Add an entity to the database.  Its header information (and effectivity dates) goes into the
     * entity table. The properties go into the entity attribute values table.
     *
     * @param entityMapper details about the entity
     * @throws RepositoryErrorException problem communicating with the database, or mapping the values returned
     */
    public void addEntityToStore(EntityMapper entityMapper) throws RepositoryErrorException
    {
        final String methodName = "addEntityToStore";

        try
        {
            jdbcResourceConnector.insertRowIntoTable(jdbcConnection,
                                                     RepositoryTable.ENTITY.getTableName(),
                                                     entityMapper.getEntityTableRow());

            jdbcResourceConnector.insertRowsIntoTable(jdbcConnection,
                                                      RepositoryTable.ENTITY_ATTRIBUTE_VALUE.getTableName(),
                                                      entityMapper.getEntityPropertiesTableRows());

            /*
             * Classifications are updated independently of entities.  Therefore, we only update them if the version of
             * the classification supplied by the caller is new or has a version later than the stored value.
             */
            List<ClassificationMapper> classificationMappers = entityMapper.getClassificationMappers();

            if (classificationMappers != null)
            {
                for (ClassificationMapper classificationMapper : classificationMappers)
                {
                    ClassificationMapper storedClassification = this.getClassificationForUpdate(classificationMapper.getEntityGUID(), classificationMapper.getClassification().getName());

                    if (storedClassification == null)
                    {
                        this.saveClassification(classificationMapper);
                    }
                    else if (classificationMapper.getClassification().getVersion() > storedClassification.getClassification().getVersion())
                    {
                        this.updatePreviousClassificationVersionEndTime(storedClassification, this.getVersionEndDate(classificationMapper.getClassification().getUpdateTime()));
                        this.saveClassification(classificationMapper);
                    }
                }
            }
        }
        catch (PropertyServerException sqlException)
        {
            throw new RepositoryErrorException(PostgresErrorCode.UNEXPECTED_EXCEPTION.getMessageDefinition(repositoryName,
                                                                                                           sqlException.getClass().getName(),
                                                                                                           methodName,
                                                                                                           sqlException.getMessage()),
                                               this.getClass().getName(),
                                               methodName,
                                               sqlException);
        }
    }


    /**
     * Determine the end time for the previous version of an entity, relationship or classification.
     *
     * @param updateTime update time from next version
     * @return date - 1 millisecond earlier than that the update time
     * @throws RepositoryErrorException no update time in next version
     */
    public Date getVersionEndDate(Date updateTime) throws RepositoryErrorException
    {
        final String methodName = "getVersionEndDate";

        if (updateTime != null)
        {
            long versionEndDate = updateTime.getTime() - 1;

            return new Date(versionEndDate);
        }

        throw new RepositoryErrorException(PostgresErrorCode.MISSING_MAPPING_VALUE.getMessageDefinition("updateTime",
                                                                                                        methodName,
                                                                                                        this.getClass().getName()),
                                           this.getClass().getName(),
                                           methodName);
    }


    /**
     * Add an entity proxy to the database only if the entity is not known.  Its header information (and effectivity dates) goes into the
     * entity table. The properties go into the entity attribute values table.
     *
     * @param entityMapper details about the entity
     * @throws RepositoryErrorException problem communicating with the database, or mapping the values returned
     */
    public void addEntityProxyToStore(EntityMapper entityMapper) throws RepositoryErrorException
    {
        final String methodName = "addEntityProxyToStore";

        try
        {
            EntityMapper existingEntity = this.getEntityForUpdate(entityMapper.getEntityProxy().getGUID());

            if (existingEntity == null)
            {
                /*
                 * The entity proxy is only added if there is no known entity.
                 */
                jdbcResourceConnector.insertRowIntoTable(jdbcConnection,
                                                         RepositoryTable.ENTITY.getTableName(),
                                                         entityMapper.getEntityTableRow());

                jdbcResourceConnector.insertRowsIntoTable(jdbcConnection,
                                                          RepositoryTable.ENTITY_ATTRIBUTE_VALUE.getTableName(),
                                                          entityMapper.getUniquePropertiesTableRows());

                saveClassifications(entityMapper.getClassificationMappers());
            }
        }
        catch (PropertyServerException sqlException)
        {
            throw new RepositoryErrorException(PostgresErrorCode.UNEXPECTED_EXCEPTION.getMessageDefinition(repositoryName,
                                                                                                           sqlException.getClass().getName(),
                                                                                                           methodName,
                                                                                                           sqlException.getMessage()),
                                               this.getClass().getName(),
                                               methodName,
                                               sqlException);
        }
    }


    /**
     * Save a list of classifications into the database.
     *
     * @param classificationMappers classification mappers
     * @throws RepositoryErrorException problem communicating with the database
     */
    private void saveClassifications(List<ClassificationMapper> classificationMappers) throws RepositoryErrorException
    {
        if (classificationMappers != null)
        {
            for (ClassificationMapper classificationMapper : classificationMappers)
            {
                saveClassification(classificationMapper);
            }
        }
    }


    /**
     * Maintain a classification within the entity.
     *
     * @param classificationMapper classification to update
     * @throws RepositoryErrorException problem communicating with the database
     */
    public void saveClassification(ClassificationMapper classificationMapper) throws RepositoryErrorException
    {
        final String methodName = "saveClassification";

        if (classificationMapper != null)
        {
            try
            {
                jdbcResourceConnector.insertRowIntoTable(jdbcConnection,
                                                         RepositoryTable.CLASSIFICATION.getTableName(),
                                                         classificationMapper.getClassificationTableRow());

                jdbcResourceConnector.insertRowsIntoTable(jdbcConnection,
                                                          RepositoryTable.CLASSIFICATION_ATTRIBUTE_VALUE.getTableName(),
                                                          classificationMapper.getClassificationPropertiesTableRows());
            }
            catch (PropertyServerException sqlException)
            {
                throw new RepositoryErrorException(PostgresErrorCode.UNEXPECTED_EXCEPTION.getMessageDefinition(repositoryName,
                                                                                                               sqlException.getClass().getName(),
                                                                                                               methodName,
                                                                                                               sqlException.getMessage()),
                                                   this.getClass().getName(),
                                                   methodName,
                                                   sqlException);
            }
        }
    }


    /**
     * Add a relationship to the database.  Its header information (and effectivity dates) goes into the
     * relationship table. The properties go into the relationship attribute values table.
     *
     * @param relationshipMapper details about the relationship
     * @throws RepositoryErrorException problem communicating with the database, or mapping the values returned
     */
    public void addRelationshipToStore(RelationshipMapper relationshipMapper) throws RepositoryErrorException
    {
        final String methodName = "addRelationshipToStore";

        try
        {
            /*
             * The entity proxies are only added if the entity is unknown.
             */
            this.addEntityProxyToStore(relationshipMapper.getEnd1Mapper());
            this.addEntityProxyToStore(relationshipMapper.getEnd2Mapper());

            jdbcResourceConnector.insertRowIntoTable(jdbcConnection,
                                                     RepositoryTable.RELATIONSHIP.getTableName(),
                                                     relationshipMapper.getRelationshipTableRow());

            jdbcResourceConnector.insertRowsIntoTable(jdbcConnection,
                                                      RepositoryTable.RELATIONSHIP_ATTRIBUTE_VALUE.getTableName(),
                                                      relationshipMapper.getRelationshipPropertiesTableRows());
        }
        catch (PropertyServerException sqlException)
        {
            throw new RepositoryErrorException(PostgresErrorCode.UNEXPECTED_EXCEPTION.getMessageDefinition(repositoryName,
                                                                                                           sqlException.getClass().getName(),
                                                                                                           methodName,
                                                                                                           sqlException.getMessage()),
                                               this.getClass().getName(),
                                               methodName,
                                               sqlException);
        }
    }


    /**
     * Update the version end date in an entity to the database.
     *
     * @param entityMapper details about the entity
     * @param versionEndTime time that the previous version ended
     * @throws RepositoryErrorException problem communicating with the database, or mapping the values returned
     */
    public void updatePreviousEntityVersionEndTime(EntityMapper entityMapper,
                                                   Date         versionEndTime) throws RepositoryErrorException
    {
        final String methodName = "updatePreviousEntityVersionEndTime";

        try
        {
            // java.util.Date's own toString() (what plain string concatenation of versionEndTime would produce
            // here) has no sub-second precision, unlike version_start_time/create_time/update_time which are
            // all bound as proper JDBC parameters elsewhere and so keep their millisecond component - that
            // mismatch left a gap immediately after every update/delete where asOfTime queries landing in it
            // found no matching version at all. java.sql.Timestamp's toString() keeps the milliseconds.
            String versionEndTimeLiteral = new java.sql.Timestamp(versionEndTime.getTime()).toString();

            jdbcResourceConnector.issueSQLCommand(jdbcConnection,
                                                  "update " + RepositoryTable.ENTITY.getTableName() +
                                                          " set " + RepositoryColumn.VERSION_END_TIME.getColumnName() + " = '" + versionEndTimeLiteral +
                                                          "' where " + RepositoryColumn.INSTANCE_GUID.getColumnName() + " = '" + entityMapper.getEntityDetail().getGUID() + "' and " + RepositoryColumn.VERSION.getColumnName() + " = " + entityMapper.getEntityDetail().getVersion() + ";");
        }
        catch (PropertyServerException sqlException)
        {
            throw new RepositoryErrorException(PostgresErrorCode.UNEXPECTED_EXCEPTION.getMessageDefinition(repositoryName,
                                                                                                           sqlException.getClass().getName(),
                                                                                                           methodName,
                                                                                                           sqlException.getMessage()),
                                               this.getClass().getName(),
                                               methodName,
                                               sqlException);
        }
    }


    /**
     * Update the version end date in an entity's classification to the database.
     *
     * @param classificationMapper details about the classification
     * @param versionEndTime time that the previous version ended
     * @throws RepositoryErrorException problem communicating with the database, or mapping the values returned
     */
    public void updatePreviousClassificationVersionEndTime(ClassificationMapper classificationMapper,
                                                           Date                 versionEndTime) throws RepositoryErrorException
    {
        final String methodName = "updatePreviousClassificationVersionEndTime";

        try
        {
            // See the equivalent comment in updatePreviousEntityVersionEndTime() - java.sql.Timestamp's
            // toString() is used instead of versionEndTime's own toString() to keep millisecond precision.
            String versionEndTimeLiteral = new java.sql.Timestamp(versionEndTime.getTime()).toString();

            jdbcResourceConnector.issueSQLCommand(jdbcConnection,
                                                  "update " + RepositoryTable.CLASSIFICATION.getTableName() +
                                                          " set " + RepositoryColumn.VERSION_END_TIME.getColumnName() + " = '" + versionEndTimeLiteral +
                                                          "' where " + RepositoryColumn.INSTANCE_GUID.getColumnName() + " = '" + classificationMapper.getEntityGUID() +
                                                          "' and " + RepositoryColumn.CLASSIFICATION_NAME.getColumnName() + " = '" + classificationMapper.getClassification().getName() +
                                                          "' and " + RepositoryColumn.VERSION.getColumnName() + " = " + classificationMapper.getClassification().getVersion() + ";");
        }
        catch (PropertyServerException sqlException)
        {
            throw new RepositoryErrorException(PostgresErrorCode.UNEXPECTED_EXCEPTION.getMessageDefinition(repositoryName,
                                                                                                           sqlException.getClass().getName(),
                                                                                                           methodName,
                                                                                                           sqlException.getMessage()),
                                               this.getClass().getName(),
                                               methodName,
                                               sqlException);
        }
    }


    /**
     * Update the version end date in a relationship to the database.
     *
     * @param relationshipMapper details about the relationship
     * @param versionEndTime time that the previous version ended
     * @throws RepositoryErrorException problem communicating with the database, or mapping the values returned
     */
    public void updatePreviousRelationshipVersionEndTime(RelationshipMapper relationshipMapper,
                                                         Date         versionEndTime) throws RepositoryErrorException
    {
        final String methodName = "updatePreviousRelationshipVersionEndTime";

        try
        {
            // See the equivalent comment in updatePreviousEntityVersionEndTime() - java.sql.Timestamp's
            // toString() is used instead of versionEndTime's own toString() to keep millisecond precision.
            String versionEndTimeLiteral = new java.sql.Timestamp(versionEndTime.getTime()).toString();

            jdbcResourceConnector.issueSQLCommand(jdbcConnection,
                                                  "update " + RepositoryTable.RELATIONSHIP.getTableName() +
                                                          " set " + RepositoryColumn.VERSION_END_TIME.getColumnName() + " = '" + versionEndTimeLiteral +
                                                          "' where " + RepositoryColumn.INSTANCE_GUID.getColumnName() + " = '" + relationshipMapper.getRelationship().getGUID() + "' and " + RepositoryColumn.VERSION.getColumnName() + " = " + relationshipMapper.getRelationship().getVersion() + ";");
        }
        catch (PropertyServerException sqlException)
        {
            throw new RepositoryErrorException(PostgresErrorCode.UNEXPECTED_EXCEPTION.getMessageDefinition(repositoryName,
                                                                                                           sqlException.getClass().getName(),
                                                                                                           methodName,
                                                                                                           sqlException.getMessage()),
                                               this.getClass().getName(),
                                               methodName,
                                               sqlException);
        }
    }


    /**
     * Purge a classification from the database
     *
     * @param entityGUID unique identifier
     * @param classificationName name of classification to remove
     * @throws RepositoryErrorException problem communicating with the database
     */
    public void purgeClassification(String entityGUID,
                                    String classificationName) throws RepositoryErrorException
    {
        final String methodName = "purgeClassification";

        try
        {
            jdbcResourceConnector.issueSQLCommand(jdbcConnection,
                                                  "delete from " + RepositoryTable.CLASSIFICATION.getTableName() +
                                                          " where " + RepositoryColumn.INSTANCE_GUID.getColumnName() + " = '" + entityGUID + "' and " + RepositoryColumn.CLASSIFICATION_NAME.getColumnName() + " = '" + classificationName + "';");
        }
        catch (PropertyServerException sqlException)
        {
            throw new RepositoryErrorException(PostgresErrorCode.UNEXPECTED_EXCEPTION.getMessageDefinition(repositoryName,
                                                                                                           sqlException.getClass().getName(),
                                                                                                           methodName,
                                                                                                           sqlException.getMessage()),
                                               this.getClass().getName(),
                                               methodName,
                                               sqlException);
        }
    }


    /**
     * Remove (purge) an entity from the repository.  This method relies on the foreign key relationships
     * to remove all versions of the entity, and its linked relationships and classifications.  This request
     * could ripple updates into all tables except the repository control table.
     *
     * @param guid unique identifier of the entity
     * @throws RepositoryErrorException problem communicating with the database
     */
    public void purgeEntity(String guid) throws RepositoryErrorException
    {
        final String methodName = "purgeEntity";


        try
        {
            List<Map<String, JDBCDataValue>> relationshipRows = jdbcResourceConnector.getMatchingRows(jdbcConnection,
                                                                                                      RepositoryTable.RELATIONSHIP.getTableName(),
                                                                                                      "(" + RepositoryColumn.END_1_GUID.getColumnName() + " = '" + guid +
                                                                                                      "' or " + RepositoryColumn.END_2_GUID.getColumnName() + " = '" + guid + "')",
                                                                                                      RepositoryTable.RELATIONSHIP.getColumnNameTypeMap());

            if (relationshipRows != null)
            {
                for (Map<String, JDBCDataValue> relationshipRow : relationshipRows)
                {
                    String relationshipGUID = baseMapper.getStringPropertyFromColumn(RepositoryColumn.INSTANCE_GUID.getColumnName(), relationshipRow, true);

                    this.purgeRelationship(relationshipGUID);
                }
            }

            jdbcResourceConnector.issueSQLCommand(jdbcConnection,
                                                  "delete from " + RepositoryTable.ENTITY.getTableName() +
                                                          " where " + RepositoryColumn.INSTANCE_GUID.getColumnName() + " = '" + guid + "';");
            jdbcResourceConnector.issueSQLCommand(jdbcConnection,
                                                  "delete from " + RepositoryTable.ENTITY_ATTRIBUTE_VALUE.getTableName() +
                                                          " where " + RepositoryColumn.INSTANCE_GUID.getColumnName() + " = '" + guid + "';");
            jdbcResourceConnector.issueSQLCommand(jdbcConnection,
                                                  "delete from " + RepositoryTable.CLASSIFICATION.getTableName() +
                                                          " where " + RepositoryColumn.INSTANCE_GUID.getColumnName() + " = '" + guid + "';");
            jdbcResourceConnector.issueSQLCommand(jdbcConnection,
                                                  "delete from " + RepositoryTable.CLASSIFICATION_ATTRIBUTE_VALUE.getTableName() +
                                                          " where " + RepositoryColumn.INSTANCE_GUID.getColumnName() + " = '" + guid + "';");
        }
        catch (PropertyServerException sqlException)
        {
            throw new RepositoryErrorException(PostgresErrorCode.UNEXPECTED_EXCEPTION.getMessageDefinition(repositoryName,
                                                                                                           sqlException.getClass().getName(),
                                                                                                           methodName,
                                                                                                           sqlException.getMessage()),
                                               this.getClass().getName(),
                                               methodName,
                                               sqlException);
        }
    }


    /**
     * Remove (purge) a relationship from the repository.  This method relies on the foreign key relationships
     * to properly remove all of the versions and properties associated with the relationship.
     * It should have no effect on the entities and classification tables.
     *
     * @param guid unique identifier of the entity
     * @throws RepositoryErrorException problem communicating with the database
     */
    public void purgeRelationship(String guid) throws RepositoryErrorException
    {
        final String methodName = "purgeRelationship";

        try
        {
            jdbcResourceConnector.issueSQLCommand(jdbcConnection,
                                                  "delete from " + RepositoryTable.RELATIONSHIP.getTableName() +
                                                          " where " + RepositoryColumn.INSTANCE_GUID.getColumnName() + " = '" + guid + "';");
            jdbcResourceConnector.issueSQLCommand(jdbcConnection,
                                                  "delete from " + RepositoryTable.RELATIONSHIP_ATTRIBUTE_VALUE.getTableName() +
                                                          " where " + RepositoryColumn.INSTANCE_GUID.getColumnName() + " = '" + guid + "';");
        }
        catch (PropertyServerException sqlException)
        {
            throw new RepositoryErrorException(PostgresErrorCode.UNEXPECTED_EXCEPTION.getMessageDefinition(repositoryName,
                                                                                                           sqlException.getClass().getName(),
                                                                                                           methodName,
                                                                                                           sqlException.getMessage()),
                                               this.getClass().getName(),
                                               methodName,
                                               sqlException);
        }
    }


    /**
     * Commit the changes made by this unit of work.  This must be called as the last action of any unit of work
     * that has made changes; otherwise {@link #close()} discards them.  Units of work that only read do not need
     * to call this method.
     *
     * @throws RepositoryErrorException problem committing the transaction
     */
    public void commit() throws RepositoryErrorException
    {
        final String methodName = "commit";

        try
        {
            jdbcConnection.commit();

            committed = true;
        }
        catch (Exception sqlException)
        {
            throw new RepositoryErrorException(PostgresErrorCode.UNEXPECTED_EXCEPTION.getMessageDefinition(repositoryName,
                                                                                                           sqlException.getClass().getName(),
                                                                                                           methodName,
                                                                                                           sqlException.getMessage()),
                                               this.getClass().getName(),
                                               methodName,
                                               sqlException);
        }
    }


    /**
     * End the unit of work and return the JDBC connection to the pool.  If {@link #commit()} has not been called
     * then any changes made by this unit of work are rolled back - this is what ends the transaction when the unit
     * of work is read-only, and what discards a partial update when the unit of work failed part way through.
     * <br><br>
     * The connection is always released, even if the rollback fails, so that a broken connection cannot strand a
     * slot in the pool.
     *
     * @throws RepositoryErrorException problem ending the transaction
     */
    @Override
    public void close() throws RepositoryErrorException
    {
        final String methodName = "close";

        try
        {
            if (! committed)
            {
                jdbcConnection.rollback();
            }
        }
        catch (Exception sqlException)
        {
            throw new RepositoryErrorException(PostgresErrorCode.UNEXPECTED_EXCEPTION.getMessageDefinition(repositoryName,
                                                                                                           sqlException.getClass().getName(),
                                                                                                           methodName,
                                                                                                           sqlException.getMessage()),
                                               this.getClass().getName(),
                                               methodName,
                                               sqlException);
        }
        finally
        {
            try
            {
                jdbcConnection.close();
            }
            catch (Exception sqlException)
            {
                /*
                 * The connection is already being discarded; a failure to hand it back must not mask the outcome
                 * of the unit of work itself.
                 */
            }
        }
    }
}
