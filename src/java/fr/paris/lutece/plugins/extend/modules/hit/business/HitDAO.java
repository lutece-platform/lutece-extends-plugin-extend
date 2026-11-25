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
package fr.paris.lutece.plugins.extend.modules.hit.business;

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
 * InteractionHitDAO
 *
 */

@ApplicationScoped
public class HitDAO implements IHitDAO
{
    private static final String SQL_QUERY_NEW_PK = " SELECT max( id_hit ) FROM extend_extender_hit ";
    private static final String SQL_QUERY_INSERT = " INSERT INTO extend_extender_hit (id_resource, resource_type, nb_hits) VALUES ( ?,?,? ) ";
    private static final String SQL_QUERY_UPDATE = " UPDATE extend_extender_hit SET id_resource = ?, resource_type = ?, nb_hits = ? WHERE id_hit = ? ";
    private static final String SQL_QUERY_INCREMENT = " UPDATE extend_extender_hit SET nb_hits = nb_hits + 1 WHERE id_hit = ? ";
    private static final String SQL_QUERY_DELETE = " DELETE FROM extend_extender_hit WHERE id_hit = ? ";
    private static final String SQL_QUERY_DELETE_BY_RESOURCE = " DELETE FROM extend_extender_hit WHERE resource_type = ? ";
    private static final String SQL_QUERY_FILTER_BY_ID_RESOURCE = " AND id_resource = ? ";
    private static final String SQL_QUERY_FILTER_WITHOUT_SPECIFIC_EXTENDER = " AND id_resource NOT IN ( SELECT id_resource FROM extend_resource_extender WHERE extender_type = ? AND resource_type = ? AND id_resource <> ? ) ";
    private static final String EXTENDER_TYPE_HIT = "hit";
    private static final String SQL_QUERY_SELECT_ID_MOST_HITED_RESOURCES = " SELECT DISTINCT(id_resource) FROM extend_extender_hit WHERE resource_type = ? ORDER BY nb_hits  ";
    private static final String SQL_QUERY_SELECT_ALL = " SELECT id_hit, id_resource, resource_type, nb_hits FROM extend_extender_hit ";
    private static final String SQL_QUERY_SELECT = SQL_QUERY_SELECT_ALL + " WHERE id_hit = ? ";
    private static final String SQL_QUERY_SELECT_BY_PARAMETERS = SQL_QUERY_SELECT_ALL + " WHERE id_resource = ? AND resource_type = ? ";
    private static final String SQL_QUERY_SELECT_BY_ID_RESOURCE_LIST = SQL_QUERY_SELECT_ALL + " WHERE resource_type = ? AND id_resource IN ( ";
    private static final String SQL_FILTER_ID_LIST_END = " ) ";
    private static final String SQL_LIMIT = " LIMIT ";
    private static final String CONSTANT_COMMA = ",";
    private static final String CONSTANT_QUESTION_MARK = "?";

    /**
     * {@inheritDoc}
     */
    @Override
    public void insert( Hit hit, Plugin plugin )
    {
        try ( DAOUtil daoUtil = new DAOUtil( SQL_QUERY_INSERT, Statement.RETURN_GENERATED_KEYS, plugin ) )
        {
            int nIndex = 1;

            daoUtil.setString( nIndex++, hit.getIdExtendableResource( ) );
            daoUtil.setString( nIndex++, hit.getExtendableResourceType( ) );
            daoUtil.setInt( nIndex, hit.getNbHits( ) );

            daoUtil.executeUpdate( );

            if ( daoUtil.nextGeneratedKey( ) )
            {
                hit.setIdHit( daoUtil.getGeneratedKeyInt( 1 ) );
            }
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void store( Hit hit, Plugin plugin )
    {
        try ( DAOUtil daoUtil = new DAOUtil( SQL_QUERY_UPDATE, plugin ) )
        {
            int nIndex = 1;

            daoUtil.setString( nIndex++, hit.getIdExtendableResource( ) );
            daoUtil.setString( nIndex++, hit.getExtendableResourceType( ) );
            daoUtil.setInt( nIndex++, hit.getNbHits( ) );

            daoUtil.setInt( nIndex, hit.getIdHit( ) );

            daoUtil.executeUpdate( );
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void increment( int nIdHit, Plugin plugin )
    {
        try ( DAOUtil daoUtil = new DAOUtil( SQL_QUERY_INCREMENT, plugin ) )
        {
            daoUtil.setInt( 1, nIdHit );
            daoUtil.executeUpdate( );
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void delete( int nIdHit, Plugin plugin )
    {
        try ( DAOUtil daoUtil = new DAOUtil( SQL_QUERY_DELETE, plugin ) )
        {

            daoUtil.setInt( 1, nIdHit );

            daoUtil.executeUpdate( );
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void deleteByResource( String strIdResource, String strResourceType, Plugin plugin )
    {
        boolean bWildcard = ResourceExtenderDTOFilter.WILDCARD_ID_RESOURCE.equals( strIdResource );
        StringBuilder sbSql = new StringBuilder( SQL_QUERY_DELETE_BY_RESOURCE );

        // the wildcard keeps the hits of the resources that keep their own hit extender
        sbSql.append( bWildcard ? SQL_QUERY_FILTER_WITHOUT_SPECIFIC_EXTENDER : SQL_QUERY_FILTER_BY_ID_RESOURCE );

        try ( DAOUtil daoUtil = new DAOUtil( sbSql.toString( ), plugin ) )
        {

            int nIndex = 0;
            daoUtil.setString( ++nIndex, strResourceType );

            if ( bWildcard )
            {
                daoUtil.setString( ++nIndex, EXTENDER_TYPE_HIT );
                daoUtil.setString( ++nIndex, strResourceType );
                daoUtil.setString( ++nIndex, ResourceExtenderDTOFilter.WILDCARD_ID_RESOURCE );
            }
            else
            {
                daoUtil.setString( ++nIndex, strIdResource );
            }

            daoUtil.executeUpdate( );
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Hit load( int nIdHit, Plugin plugin )
    {
        try ( DAOUtil daoUtil = new DAOUtil( SQL_QUERY_SELECT, plugin ) )
        {
            daoUtil.setInt( 1, nIdHit );
            daoUtil.executeQuery( );

            Hit hit = null;

            int nIndex = 1;

            if ( daoUtil.next( ) )
            {
                hit = new Hit( );
                hit.setIdHit( daoUtil.getInt( nIndex++ ) );
                hit.setIdExtendableResource( daoUtil.getString( nIndex++ ) );
                hit.setExtendableResourceType( daoUtil.getString( nIndex++ ) );
                hit.setNbHits( daoUtil.getInt( nIndex ) );
            }

            return hit;
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Hit loadByParameters( String strIdExtendableResource, String strExtendableResourceType, Plugin plugin )
    {
        try ( DAOUtil daoUtil = new DAOUtil( SQL_QUERY_SELECT_BY_PARAMETERS, plugin ) )
        {
            int nIndex = 1;
            daoUtil.setString( nIndex++, strIdExtendableResource );
            daoUtil.setString( nIndex, strExtendableResourceType );
            daoUtil.executeQuery( );

            Hit hit = null;

            if ( daoUtil.next( ) )
            {
                nIndex = 1;
                hit = new Hit( );
                hit.setIdHit( daoUtil.getInt( nIndex++ ) );
                hit.setIdExtendableResource( daoUtil.getString( nIndex++ ) );
                hit.setExtendableResourceType( daoUtil.getString( nIndex++ ) );
                hit.setNbHits( daoUtil.getInt( nIndex ) );
            }

            return hit;
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<Integer> findIdMostHitedResources( String strExtendableResourceType, int nItemsOffset, int nMaxItemsNumber, Plugin plugin )
    {
        List<Integer> listIds;

        if ( nMaxItemsNumber > 0 )
        {
            listIds = new ArrayList<Integer>( nMaxItemsNumber );
        }
        else
        {
            listIds = new ArrayList<Integer>( );
        }

        StringBuilder sbSQL = new StringBuilder( SQL_QUERY_SELECT_ID_MOST_HITED_RESOURCES );

        if ( nMaxItemsNumber > 0 )
        {
            sbSQL.append( SQL_LIMIT );

            if ( nItemsOffset > 0 )
            {
                sbSQL.append( CONSTANT_QUESTION_MARK ).append( CONSTANT_COMMA );
            }

            sbSQL.append( CONSTANT_QUESTION_MARK );
        }

        int nIndex = 1;
        try ( DAOUtil daoUtil = new DAOUtil( sbSQL.toString( ), plugin ) )
        {
            daoUtil.setString( nIndex++, strExtendableResourceType );

            if ( nMaxItemsNumber > 0 )
            {
                if ( nItemsOffset > 0 )
                {
                    daoUtil.setInt( nIndex++, nItemsOffset );
                }

                daoUtil.setInt( nIndex, nMaxItemsNumber );
            }

            daoUtil.executeQuery( );

            while ( daoUtil.next( ) )
            {
                listIds.add( daoUtil.getInt( 1 ) );
            }

            return listIds;
        }
    }

    @Override
    public List<Hit> findByResourceList( List<String> listIdExtendableResource, String strExtendableResourceType, Plugin plugin )
    {
        List<Hit> listHit = new ArrayList<>( );
        StringBuilder sbSql = new StringBuilder( SQL_QUERY_SELECT_BY_ID_RESOURCE_LIST );
        if ( CollectionUtils.isNotEmpty( listIdExtendableResource ) )
        {
            sbSql.append( listIdExtendableResource.stream( ).map( s -> "?" ).collect( Collectors.joining( "," ) ) );
            sbSql.append( SQL_FILTER_ID_LIST_END );

            try ( DAOUtil daoUtil = new DAOUtil( sbSql.toString( ), plugin ) )
            {
                int nIndex = 0;

                daoUtil.setString( ++nIndex, strExtendableResourceType );
                for ( String id : listIdExtendableResource )
                {
                    daoUtil.setString( ++nIndex, id );
                }
                daoUtil.executeQuery( );

                while ( daoUtil.next( ) )
                {
                    nIndex = 1;

                    Hit hit = new Hit( );
                    hit.setIdHit( daoUtil.getInt( nIndex++ ) );
                    hit.setIdExtendableResource( daoUtil.getString( nIndex++ ) );
                    hit.setExtendableResourceType( daoUtil.getString( nIndex++ ) );
                    hit.setNbHits( daoUtil.getInt( nIndex ) );
                    listHit.add( hit );
                }

            }
        }
        return listHit;
    }
}
