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
package fr.paris.lutece.plugins.extend.service.extender;

import fr.paris.lutece.api.user.User;
import fr.paris.lutece.plugins.extend.business.extender.IResourceExtenderDAO;
import fr.paris.lutece.plugins.extend.business.extender.ResourceExtenderDTO;
import fr.paris.lutece.plugins.extend.business.extender.ResourceExtenderDTOFilter;
import fr.paris.lutece.plugins.extend.service.ExtendPlugin;
import fr.paris.lutece.plugins.extend.service.ExtendableResourceResourceIdService;
import fr.paris.lutece.plugins.extend.service.IExtendableResourceManager;
import fr.paris.lutece.plugins.extend.service.type.IExtendableResourceTypeService;
import fr.paris.lutece.portal.business.user.AdminUser;
import fr.paris.lutece.portal.service.plugin.Plugin;
import fr.paris.lutece.portal.service.rbac.RBACService;
import fr.paris.lutece.portal.service.resource.IExtendableResource;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import fr.paris.lutece.util.ReferenceList;

import org.apache.commons.lang3.StringUtils;
import jakarta.transaction.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

import jakarta.enterprise.inject.spi.CDI;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.inject.Named;
import jakarta.inject.Inject;
import jakarta.enterprise.inject.Instance;
import jakarta.enterprise.context.ApplicationScoped;

import fr.paris.lutece.portal.service.cache.Lutece107Cache;
import fr.paris.lutece.portal.service.cache.LuteceCache;


/**
 *
 * ResourceExtenderService
 *
 */
@ApplicationScoped
@Named( "extend.resourceExtenderService" )
public class ResourceExtenderService implements IResourceExtenderService
{
    private static final Logger LOGGER = LogManager.getLogger( );
    /** Extender type of the markers that render every extender of a resource */
    public static final String EXTENDER_TYPE_ALL = "all";

    /** The Constant BEAN_SERVICE. */
    // public static final String BEAN_SERVICE = "extend.resourceExtenderService";

    @Inject
    private IResourceExtenderDAO _extenderDAO;

    @Inject
    private IExtendableResourceTypeService _extendableResourceTypeService;

    @Inject
    private IExtendableResourceManager _extendableResourceManager;

    @Inject
    private Instance<IResourceExtender> _resourceServices;

    @Inject
    @LuteceCache( cacheName = "extenderCache", keyType = String.class, valueType = Object.class, enable = true )
    Lutece107Cache<String, Object> _extenderCache;

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional
    public void create( ResourceExtenderDTO extender )
    {
        // Check if the resource type exists or not
        if ( isExtendable( extender ) )
        {
            _extenderDAO.insert( extender, ExtendPlugin.getPlugin( ) );
            _extenderCache.resetCache( );
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional
    public void update( ResourceExtenderDTO extender )
    {
        // Check if the resource type exists or not
        if ( isExtendable( extender ) )
        {
            _extenderDAO.store( extender, ExtendPlugin.getPlugin( ) );
            _extenderCache.resetCache( );
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional
    public void remove( int nIdExtender )
    {
        _extenderDAO.delete( nIdExtender, ExtendPlugin.getPlugin( ) );
        _extenderCache.resetCache( );
    }

    // CHECKS

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean isAuthorized( String strIdExtendableResource, String strExtendableResourceType, String strExtenderType )
    {
        String strKey = new StringBuilder( "Authorized_" ).append( strExtenderType ).append( '_' ).append( strIdExtendableResource ).append( '_' )
                .append( strExtendableResourceType ).toString( );
        Boolean isAuthorized = (Boolean) _extenderCache.get( strKey );
        if ( isAuthorized == null )
        {
            ResourceExtenderDTOFilter filter = new ResourceExtenderDTOFilter( strExtenderType, strIdExtendableResource, strExtendableResourceType );
            filter.setWideSearch( false );
            filter.setIncludeWildcardResource( true );

            List<Integer> listResources = findIdsByFilter( filter );

            isAuthorized = ( listResources != null ) && !listResources.isEmpty( );

            _extenderCache.put( strKey, isAuthorized );
        }

        return isAuthorized;
    }

    /**
     * Checks whether an enabled extender of the given type is added to the resource or to every resource of its type: a disabled extender is not
     * displayed, although it still counts as installed for {@link #isAuthorized(String, String, String)}.
     *
     * @param strIdExtendableResource
     *            the id of the extendable resource
     * @param strExtendableResourceType
     *            the type of the extendable resource
     * @param strExtenderType
     *            the extender type
     * @return true if an enabled extender is found
     */
    private boolean isEnabled( String strIdExtendableResource, String strExtendableResourceType, String strExtenderType )
    {
        String strKey = new StringBuilder( "Enabled_" ).append( strExtenderType ).append( '_' ).append( strIdExtendableResource ).append( '_' )
                .append( strExtendableResourceType ).toString( );
        Boolean isEnabled = (Boolean) _extenderCache.get( strKey );
        if ( isEnabled == null )
        {
            ResourceExtenderDTOFilter filter = new ResourceExtenderDTOFilter( strExtenderType, strIdExtendableResource, strExtendableResourceType );
            filter.setWideSearch( false );
            filter.setIncludeWildcardResource( true );

            isEnabled = _extenderDAO.loadByFilter( filter, ExtendPlugin.getPlugin( ) ).stream( ).anyMatch( ResourceExtenderDTO::isIsActive );

            _extenderCache.put( strKey, isEnabled );
        }

        return isEnabled;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean isAuthorizedToAllResources( String strExtendableResourceType, String strExtenderType )
    {
        ResourceExtenderDTOFilter filter = new ResourceExtenderDTOFilter( strExtenderType, ResourceExtenderDTOFilter.WILDCARD_ID_RESOURCE,
                strExtendableResourceType );
        filter.setWideSearch( false );

        List<ResourceExtenderDTO> listResources = findByFilter( filter );

        return ( listResources != null ) && !listResources.isEmpty( );
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean isAuthorizedToAllResources( int nIdExtender )
    {
        ResourceExtenderDTOFilter filter = new ResourceExtenderDTOFilter( );
        filter.setFilterIdExtender( nIdExtender );
        filter.setFilterIdExtendableResource( ResourceExtenderDTOFilter.WILDCARD_ID_RESOURCE );
        filter.setWideSearch( false );

        List<ResourceExtenderDTO> listResources = findByFilter( filter );

        return ( listResources != null ) && !listResources.isEmpty( );
    }

    /**
     * Tells whether an extender may be stored: its resource type is served by a resource service, or its resource exists as a default resource.
     *
     * @param extender
     *            the extender
     * @return true when the extender may be stored
     */
    private boolean isExtendable( ResourceExtenderDTO extender )
    {
        return ( extender != null )
                && ( ( _extendableResourceTypeService.findByPrimaryKey( extender.getExtendableResourceType( ), Locale.getDefault( ) ) != null ) || ( _extendableResourceManager
                        .getResource( extender.getIdExtendableResource( ), extender.getExtendableResourceType( ) ) != null ) );
    }

    // FINDERS

    /**
     * {@inheritDoc}
     */
    @Override
    public ResourceExtenderDTO findByPrimaryKey( int nIdExtender )
    {
        ResourceExtenderDTO resourceExtender = _extenderDAO.load( nIdExtender, ExtendPlugin.getPlugin( ) );

        if ( resourceExtender != null )
        {
            resourceExtender.setName( getExtendableResourceName( resourceExtender ) );
        }

        return resourceExtender;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<ResourceExtenderDTO> findAll( )
    {
        List<ResourceExtenderDTO> listResourceExtenders = _extenderDAO.loadAll( ExtendPlugin.getPlugin( ) );

        for ( ResourceExtenderDTO resourceExtender : listResourceExtenders )
        {
            resourceExtender.setName( getExtendableResourceName( resourceExtender ) );
        }

        return listResourceExtenders;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<ResourceExtenderDTO> findByFilter( ResourceExtenderDTOFilter filter )
    {
        List<ResourceExtenderDTO> listResourceExtenders = _extenderDAO.loadByFilter( filter, ExtendPlugin.getPlugin( ) );

        for ( ResourceExtenderDTO resourceExtender : listResourceExtenders )
        {
            resourceExtender.setName( getExtendableResourceName( resourceExtender ) );
        }

        return listResourceExtenders;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public ResourceExtenderDTO findResourceExtender( String strExtenderType, String strIdExtendableResource, String strExtendableResourceType )
    {
        ResourceExtenderDTOFilter filter = new ResourceExtenderDTOFilter( strExtenderType, strIdExtendableResource, strExtendableResourceType );
        filter.setWideSearch( false );

        List<ResourceExtenderDTO> listResources = findByFilter( filter );

        if ( ( listResources != null ) && ( listResources.size( ) == 1 ) )
        {
            ResourceExtenderDTO resourceExtender = listResources.get( 0 );
            resourceExtender.setName( getExtendableResourceName( resourceExtender ) );

            return resourceExtender;
        }

        return null;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public ResourceExtenderDTO findWildCardResourceExtender( String strExtenderType, String strExtendableResourceType )
    {
        ResourceExtenderDTOFilter filter = new ResourceExtenderDTOFilter( strExtenderType, ResourceExtenderDTOFilter.WILDCARD_ID_RESOURCE,
                strExtendableResourceType );
        filter.setWideSearch( false );

        List<ResourceExtenderDTO> listResources = findByFilter( filter );

        if ( ( listResources != null ) && ( listResources.size( ) == 1 ) )
        {
            ResourceExtenderDTO resourceExtender = listResources.get( 0 );
            resourceExtender.setName( getExtendableResourceName( resourceExtender ) );

            return resourceExtender;
        }

        return null;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public ResourceExtenderDTO findResourceExtenderIncludingWildcard( String strExtenderType, String strIdExtendableResource, String strExtendableResourceType )
    {
        String strKey = new StringBuilder( "ResourceExtenderDTO_" ).append( strExtenderType ).append( '_' ).append( strIdExtendableResource ).append( '_' )
                .append( strExtendableResourceType ).toString( );

        ResourceExtenderDTO found = (ResourceExtenderDTO) _extenderCache.get( strKey );

        if ( found == null )
        {
            ResourceExtenderDTOFilter filter = new ResourceExtenderDTOFilter( strExtenderType, strIdExtendableResource, strExtendableResourceType );
            filter.setWideSearch( false );
            filter.setIncludeWildcardResource( true );

            List<ResourceExtenderDTO> listResources = findByFilter( filter );

            if ( ( listResources == null ) || listResources.isEmpty( ) )
            {
                LOGGER.debug( "No ResourceExtenderDTO found for {}, {}, {}.", strExtenderType, strIdExtendableResource, strExtendableResourceType );

                return null;
            }

            if ( listResources.size( ) == 1 )
            {
                found = listResources.get( 0 );
            }
            else if ( listResources.size( ) == 2 )
            {
                if ( listResources.get( 0 ).getIdExtendableResource( ).equals( strIdExtendableResource ) )
                {
                    found = listResources.get( 0 );
                }
                else
                {
                    found = listResources.get( 1 );
                }
            }
            else
            {
                LOGGER.warn( "More than 2 ResourceExtenderDTO found for {}, {}, {}.", strExtenderType, strIdExtendableResource,
                        strExtendableResourceType );

                return null;
            }

            found.setName( getExtendableResourceName( found ) );

            _extenderCache.put( strKey, found );
        }

        return found;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<Integer> findIdsByFilter( ResourceExtenderDTOFilter filter )
    {
        return _extenderDAO.loadIdsByFilter( filter, ExtendPlugin.getPlugin( ) );
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<ResourceExtenderDTO> findByListIds( List<Integer> listIds )
    {
        List<ResourceExtenderDTO> listResourceExtenders = _extenderDAO.loadByListIds( listIds, ExtendPlugin.getPlugin( ) );

        for ( ResourceExtenderDTO resourceExtender : listResourceExtenders )
        {
            resourceExtender.setName( getExtendableResourceName( resourceExtender ) );
        }

        return listResourceExtenders;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public ReferenceList getExtenderTypes( Locale locale )
    {
        ReferenceList refExtenderTypes = new ReferenceList( );

        for ( IResourceExtender extender : getResourceExtenders( ) )
        {
            refExtenderTypes.addItem( extender.getKey( ), extender.getTitle( locale ) );
        }

        return refExtenderTypes;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Map<String, Boolean> getExtenderTypesInstalled( String strIdExtendableResource, String strExtendableResourceType, Plugin plugin )
    {
        Map<String, Boolean> mapExtenderTypesInstalled = new HashMap<String, Boolean>( );

        ResourceExtenderDTOFilter filter = new ResourceExtenderDTOFilter( );
        filter.setFilterIdExtendableResource( strIdExtendableResource );
        filter.setFilterExtendableResourceType( strExtendableResourceType );

        List<ResourceExtenderDTO> listResourceExtender = _extenderDAO.loadByFilter( filter, plugin );

        for ( ResourceExtenderDTO extender : listResourceExtender )
        {
            mapExtenderTypesInstalled.put( extender.getExtenderType( ), Boolean.FALSE );
        }

        if ( !ResourceExtenderDTOFilter.WILDCARD_ID_RESOURCE.equals( strIdExtendableResource ) )
        {
            filter.setFilterIdExtendableResource( ResourceExtenderDTOFilter.WILDCARD_ID_RESOURCE );
            filter.setFilterExtendableResourceType( strExtendableResourceType );
            listResourceExtender = _extenderDAO.loadByFilter( filter, plugin );

            for ( ResourceExtenderDTO extender : listResourceExtender )
            {
                mapExtenderTypesInstalled.put( extender.getExtenderType( ), Boolean.TRUE );
            }
        }

        return mapExtenderTypesInstalled;
    }

    /**
     * {@inheritDoc} The extender type {@value #EXTENDER_TYPE_ALL}, written by the page template of the core (<code>@Extender[id,PAGE,all]@</code>),
     * renders the content of every extender added to the resource, or to every resource of its type.
     */
    @Override
    public String getContent( String strIdExtendableResource, String strExtendableResourceType, String strExtenderType, String strParameters,
            HttpServletRequest request )
    {
        if ( EXTENDER_TYPE_ALL.equals( strExtenderType ) )
        {
            return getContentOfAllExtenders( strIdExtendableResource, strExtendableResourceType, strParameters, request );
        }

        if ( isEnabled( strIdExtendableResource, strExtendableResourceType, strExtenderType ) )
        {
            for ( IResourceExtender extender : getResourceExtenders( ) )
            {
                if ( extender.isInvoked( strExtenderType ) )
                {
                    return extender.getContent( strIdExtendableResource, strExtendableResourceType, strParameters, request );
                }
            }
        }

        return StringUtils.EMPTY;
    }

    /**
     * Gets the content of every extender added to the resource, or to every resource of its type, in the order of the extenders of the application
     *
     * @param strIdExtendableResource
     *            the id of the extendable resource
     * @param strExtendableResourceType
     *            the type of the extendable resource
     * @param strParameters
     *            the parameters of the marker
     * @param request
     *            the request
     * @return the contents of the extenders of the resource
     */
    private String getContentOfAllExtenders( String strIdExtendableResource, String strExtendableResourceType, String strParameters,
            HttpServletRequest request )
    {
        StringBuilder sbContent = new StringBuilder( );
        for ( IResourceExtender extender : getResourceExtenders( ) )
        {
            if ( isEnabled( strIdExtendableResource, strExtendableResourceType, extender.getKey( ) ) )
            {
                sbContent.append( StringUtils.defaultString(
                        extender.getContent( strIdExtendableResource, strExtendableResourceType, strParameters, request ) ) );
            }
        }

        return sbContent.toString( );
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void doCreateResourceAddOn( ResourceExtenderDTO resourceExtender )
    {
        for ( IResourceExtender extender : getResourceExtenders( ) )
        {
            if ( extender.isInvoked( resourceExtender.getExtenderType( ) ) )
            {
                extender.doCreateResourceAddOn( resourceExtender );
            }
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void doDeleteResourceAddOn( ResourceExtenderDTO resourceExtender )
    {
        for ( IResourceExtender extender : getResourceExtenders( ) )
        {
            if ( extender.isInvoked( resourceExtender.getExtenderType( ) ) )
            {
                extender.doDeleteResourceAddOn( resourceExtender );
            }
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<IResourceExtender> getResourceExtenders( )
    {
        return _resourceServices.stream( ).collect( Collectors.toList( ) );
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public IResourceExtender getResourceExtender( String strExtenderType )
    {
        for ( IResourceExtender extender : getResourceExtenders( ) )
        {
            if ( extender.isInvoked( strExtenderType ) )
            {
                return extender;
            }
        }

        return null;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String getExtendableResourceName( ResourceExtenderDTO resourceExtender )
    {
        return getExtendableResourceName( resourceExtender.getIdExtendableResource( ), resourceExtender.getExtendableResourceType( ) );
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String getExtendableResourceName( String strIdExtendableResource, String strExtendableResourceType )
    {
        IExtendableResource extendableResource = _extendableResourceManager.getResource( strIdExtendableResource, strExtendableResourceType );

        // If no resource is found, then try to fetch the resource with a wildcard id '*'
        if ( extendableResource == null )
        {
            extendableResource = _extendableResourceManager.getResource( ResourceExtenderDTOFilter.WILDCARD_ID_RESOURCE, strExtendableResourceType );
        }

        if ( extendableResource != null )
        {
            return extendableResource.getExtendableResourceName( );
        }

        return StringUtils.EMPTY;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public IExtendableResource getExtendableResource( String strIdExtendableResource, String strExtendableResourceType )
    {
        IExtendableResource extendableResource = _extendableResourceManager.getResource( strIdExtendableResource, strExtendableResourceType );

        // If no resource is found, then try to fetch the resource with a wildcard id '*'
        if ( extendableResource == null )
        {
            extendableResource = _extendableResourceManager.getResource( ResourceExtenderDTOFilter.WILDCARD_ID_RESOURCE, strExtendableResourceType );
        }

        return extendableResource;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public IExtendableResource getExtendableResource( ResourceExtenderDTO resourceExtender )
    {
        return getExtendableResource( resourceExtender.getIdExtendableResource( ), resourceExtender.getExtendableResourceType( ) );
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Map<String, Map<String, Boolean>> getActionPermissions( List<Integer> listIds, AdminUser user )
    {
        Map<String, Map<String, Boolean>> mapActionPermissions = new HashMap<String, Map<String, Boolean>>( );

        for ( int nId : listIds )
        {
            Map<String, Boolean> mapPermissions = new HashMap<String, Boolean>( );
            mapPermissions.put( ExtendableResourceResourceIdService.PERMISSION_MODIFY_CONFIGURATION, RBACService.isAuthorized(
                    ResourceExtenderDTO.RESOURCE_TYPE, Integer.toString( nId ), ExtendableResourceResourceIdService.PERMISSION_MODIFY_CONFIGURATION, (User) user ) );
            mapPermissions.put( ExtendableResourceResourceIdService.PERMISSION_VIEW_INFO, RBACService.isAuthorized( ResourceExtenderDTO.RESOURCE_TYPE,
                    Integer.toString( nId ), ExtendableResourceResourceIdService.PERMISSION_VIEW_INFO, (User) user ) );
            mapPermissions.put( ExtendableResourceResourceIdService.PERMISSION_VIEW_HISTORY, RBACService.isAuthorized( ResourceExtenderDTO.RESOURCE_TYPE,
                    Integer.toString( nId ), ExtendableResourceResourceIdService.PERMISSION_VIEW_HISTORY, (User) user ) );
            mapPermissions.put( ExtendableResourceResourceIdService.PERMISSION_DELETE, RBACService.isAuthorized( ResourceExtenderDTO.RESOURCE_TYPE,
                    Integer.toString( nId ), ExtendableResourceResourceIdService.PERMISSION_DELETE, (User) user ) );

            mapActionPermissions.put( Integer.toString( nId ), mapPermissions );
        }

        return mapActionPermissions;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String getExtendableResourceUrl( String strIdResource, String strResourceType )
    {
        return _extendableResourceManager.getExtendableResourceService( strResourceType ).getResourceUrl( strIdResource, strResourceType );
    }

}
