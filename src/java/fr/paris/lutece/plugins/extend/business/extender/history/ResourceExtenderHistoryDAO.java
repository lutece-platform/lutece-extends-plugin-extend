/*
 * Copyright (c) 2002-2021, City of Paris
 * All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions
 * are met:
 *
 *  1. Redistributions of source code must retain the above copyright notice
 *     and the following disclaimer.
 *
 *  2. Redistributions in binary form must reproduce the above copyright notice
 *     and the following disclaimer in the documentation and/or other materials
 *     provided with the distribution.
 *
 *  3. Neither the name of 'Mairie de Paris' nor 'Lutece' nor the names of its
 *     contributors may be used to endorse or promote products derived from
 *     this software without specific prior written permission.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS"
 * AND ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE
 * IMPLIED WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE
 * ARE DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT HOLDERS OR CONTRIBUTORS BE
 * LIABLE FOR ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR
 * CONSEQUENTIAL DAMAGES (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF
 * SUBSTITUTE GOODS OR SERVICES; LOSS OF USE, DATA, OR PROFITS; OR BUSINESS
 * INTERRUPTION) HOWEVER CAUSED AND ON ANY THEORY OF LIABILITY, WHETHER IN
 * CONTRACT, STRICT LIABILITY, OR TORT (INCLUDING NEGLIGENCE OR OTHERWISE)
 * ARISING IN ANY WAY OUT OF THE USE OF THIS SOFTWARE, EVEN IF ADVISED OF THE
 * POSSIBILITY OF SUCH DAMAGE.
 *
 * License 1.0
 */
package fr.paris.lutece.plugins.extend.business.extender.history;

import fr.paris.lutece.plugins.extend.business.extender.ResourceExtenderDTOFilter;
import fr.paris.lutece.portal.service.plugin.Plugin;
import fr.paris.lutece.util.sql.DAOUtil;

import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import jakarta.enterprise.context.ApplicationScoped;

import org.apache.commons.collections.CollectionUtils;

/**
 *
 * ResourceExtenderHistoryDAO
 *
 */
@ApplicationScoped
public class ResourceExtenderHistoryDAO implements IResourceExtenderHistoryDAO
{
    private static final String SQL_QUERY_INSERT = " INSERT INTO extend_resource_extender_history ( extender_type, id_resource, resource_type, user_guid, ip_address ) "
            + " VALUES ( ?, ?, ?, ?, ? ) ";
    private static final String SQL_QUERY_SELECT_ALL = " SELECT id_history, extender_type, id_resource, resource_type, user_guid, ip_address, date_creation "
            + " FROM extend_resource_extender_history ";
    private static final String SQL_QUERY_SELECT = SQL_QUERY_SELECT_ALL + " WHERE id_history = ? ";
    private static final String SQL_QUERY_DELETE = " DELETE FROM extend_resource_extender_history WHERE id_history = ? ";
    private static final String SQL_QUERY_DELETE_BY_RESOURCE = " DELETE FROM extend_resource_extender_history WHERE extender_type = ? AND resource_type = ? ";
    private static final String SQL_QUERY_FILTER_BY_ID_RESOURCE = " AND id_resource = ? ";
    private static final String SQL_QUERY_FILTER_WITHOUT_SPECIFIC_EXTENDER = " AND id_resource NOT IN ( SELECT id_resource FROM extend_resource_extender WHERE extender_type = ? AND resource_type = ? AND id_resource <> ? ) ";
    private static final String SQL_QUERY_FIND_BY_ID_LIST_RESOURCES = SQL_QUERY_SELECT_ALL
            + " WHERE extender_type= ? and  resource_type = ? and   id_resource IN ( ";

    /**
     * {@inheritDoc}
     */
    @Override
    public void insert( ResourceExtenderHistory history, Plugin plugin )
    {
        try ( DAOUtil daoUtil = new DAOUtil( SQL_QUERY_INSERT, Statement.RETURN_GENERATED_KEYS, plugin ) )
        {

            int nIndex = 1;

            daoUtil.setString( nIndex++, history.getExtenderType( ) );
            daoUtil.setString( nIndex++, history.getIdExtendableResource( ) );
            daoUtil.setString( nIndex++, history.getExtendableResourceType( ) );
            daoUtil.setString( nIndex++, history.getUserGuid( ) );
            daoUtil.setString( nIndex, history.getIpAddress( ) );

            daoUtil.executeUpdate( );

            if ( daoUtil.nextGeneratedKey( ) )
            {
                history.setIdHistory( daoUtil.getGeneratedKeyInt( 1 ) );
            }
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public ResourceExtenderHistory load( int nIdHistory, Plugin plugin )
    {
        try ( DAOUtil daoUtil = new DAOUtil( SQL_QUERY_SELECT, plugin ) )
        {
            daoUtil.setInt( 1, nIdHistory );
            daoUtil.executeQuery( );

            ResourceExtenderHistory history = null;

            if ( daoUtil.next( ) )
            {
                int nIndex = 1;
                history = new ResourceExtenderHistory( );
                history.setIdHistory( daoUtil.getLong( nIndex++ ) );
                history.setExtenderType( daoUtil.getString( nIndex++ ) );
                history.setIdExtendableResource( daoUtil.getString( nIndex++ ) );
                history.setExtendableResourceType( daoUtil.getString( nIndex++ ) );
                history.setUserGuid( daoUtil.getString( nIndex++ ) );
                history.setIpAddress( daoUtil.getString( nIndex++ ) );
                history.setDateCreation( daoUtil.getTimestamp( nIndex ) );
            }

            return history;
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<ResourceExtenderHistory> loadByFilter( ResourceExtenderHistoryFilter filter, Plugin plugin )
    {
        List<ResourceExtenderHistory> listHistories = new ArrayList<ResourceExtenderHistory>( );
        try ( DAOUtil daoUtil = new DAOUtil( filter.buildSQLQuery( SQL_QUERY_SELECT_ALL ), plugin ) )
        {
            filter.setFilterValues( daoUtil );
            daoUtil.executeQuery( );

            while ( daoUtil.next( ) )
            {
                int nIndex = 1;
                ResourceExtenderHistory history = new ResourceExtenderHistory( );
                history.setIdHistory( daoUtil.getLong( nIndex++ ) );
                history.setExtenderType( daoUtil.getString( nIndex++ ) );
                history.setIdExtendableResource( daoUtil.getString( nIndex++ ) );
                history.setExtendableResourceType( daoUtil.getString( nIndex++ ) );
                history.setUserGuid( daoUtil.getString( nIndex++ ) );
                history.setIpAddress( daoUtil.getString( nIndex++ ) );
                history.setDateCreation( daoUtil.getTimestamp( nIndex ) );

                listHistories.add( history );
            }

            return listHistories;
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<ResourceExtenderHistory> loadByListIdResource( List<String> listIdResource, String strExtendableResourceType, String strExtenderType,
            Plugin plugin )
    {
        List<ResourceExtenderHistory> listHistories = new ArrayList<>( );

        StringBuilder sbSql = new StringBuilder( SQL_QUERY_FIND_BY_ID_LIST_RESOURCES );
        if ( CollectionUtils.isNotEmpty( listIdResource ) )
        {
            sbSql.append( listIdResource.stream( ).map( s -> "?" ).collect( Collectors.joining( "," ) ) );
            sbSql.append( ")" );

            try ( DAOUtil daoUtil = new DAOUtil( sbSql.toString( ), plugin ) )
            {
                int nIndex = 0;
                daoUtil.setString( ++nIndex, strExtenderType );
                daoUtil.setString( ++nIndex, strExtendableResourceType );

                for ( String idResource : listIdResource )
                {
                    daoUtil.setString( ++nIndex, idResource );
                }
                daoUtil.executeQuery( );

                while ( daoUtil.next( ) )
                {
                    nIndex = 1;
                    ResourceExtenderHistory history = new ResourceExtenderHistory( );
                    history.setIdHistory( daoUtil.getLong( nIndex++ ) );
                    history.setExtenderType( daoUtil.getString( nIndex++ ) );
                    history.setIdExtendableResource( daoUtil.getString( nIndex++ ) );
                    history.setExtendableResourceType( daoUtil.getString( nIndex++ ) );
                    history.setUserGuid( daoUtil.getString( nIndex++ ) );
                    history.setIpAddress( daoUtil.getString( nIndex++ ) );
                    history.setDateCreation( daoUtil.getTimestamp( nIndex ) );

                    listHistories.add( history );

                }
            }
        }
        return listHistories;

    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void delete( int nIdHistory, Plugin plugin )
    {
        try ( DAOUtil daoUtil = new DAOUtil( SQL_QUERY_DELETE, plugin ) )
        {
            daoUtil.setInt( 1, nIdHistory );

            daoUtil.executeUpdate( );
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void deleteByResource( String strExtenderType, String strIdExtendableResource, String strExtendableResourceType, Plugin plugin )
    {
        boolean bWildcard = ResourceExtenderDTOFilter.WILDCARD_ID_RESOURCE.equals( strIdExtendableResource );
        StringBuilder sbSql = new StringBuilder( SQL_QUERY_DELETE_BY_RESOURCE );

        // the wildcard keeps the history of the resources that keep their own extender of the same type
        sbSql.append( bWildcard ? SQL_QUERY_FILTER_WITHOUT_SPECIFIC_EXTENDER : SQL_QUERY_FILTER_BY_ID_RESOURCE );

        try ( DAOUtil daoUtil = new DAOUtil( sbSql.toString( ), plugin ) )
        {
            int nIndex = 1;
            daoUtil.setString( nIndex++, strExtenderType );
            daoUtil.setString( nIndex++, strExtendableResourceType );

            if ( bWildcard )
            {
                daoUtil.setString( nIndex++, strExtenderType );
                daoUtil.setString( nIndex++, strExtendableResourceType );
                daoUtil.setString( nIndex, ResourceExtenderDTOFilter.WILDCARD_ID_RESOURCE );
            }
            else
            {
                daoUtil.setString( nIndex, strIdExtendableResource );
            }

            daoUtil.executeUpdate( );
        }
    }
}
