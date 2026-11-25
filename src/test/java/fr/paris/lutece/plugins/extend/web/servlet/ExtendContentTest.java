/*
 * Copyright (c) 2002-2026, City of Paris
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
package fr.paris.lutece.plugins.extend.web.servlet;

import fr.paris.lutece.plugins.extend.business.extender.ResourceExtenderDTO;
import fr.paris.lutece.plugins.extend.business.extender.ResourceExtenderDTOFilter;
import fr.paris.lutece.plugins.extend.modules.hit.service.IHitService;
import fr.paris.lutece.plugins.extend.service.IExtendableResourceManager;
import fr.paris.lutece.plugins.extend.service.extender.IResourceExtenderService;
import fr.paris.lutece.test.LuteceTestCase;
import fr.paris.lutece.test.mocks.MockHttpServletRequest;
import fr.paris.lutece.test.mocks.MockHttpServletResponse;

import fr.paris.lutece.portal.business.page.Page;
import fr.paris.lutece.portal.service.page.PageExtendableResourceService;
import fr.paris.lutece.portal.service.resource.IExtendableResource;
import fr.paris.lutece.portal.service.resource.IExtendableResourceService;

import jakarta.inject.Inject;
import jakarta.servlet.http.HttpServletRequest;

import java.util.List;

import org.junit.jupiter.api.Test;

/**
 * The anonymous servlet of the client-side mode only renders the extenders of an existing resource named by its id and type.
 */
public class ExtendContentTest extends LuteceTestCase
{
    private static final String EXTENDER_TYPE = "hit";
    private static final String RESOURCE_TYPE = "PAGE";

    @Inject
    private IResourceExtenderService _extenderService;
    @Inject
    private IHitService _hitService;
    @Inject
    private IExtendableResourceManager _resourceManager;

    private MockHttpServletResponse get( String strExtenderType, String strIdResource, String strResourceType ) throws Exception
    {
        MockHttpServletRequest request = new MockHttpServletRequest( );

        if ( strExtenderType != null )
        {
            request.addParameter( "extenderType", strExtenderType );
        }

        if ( strIdResource != null )
        {
            request.addParameter( "idExtendableResource", strIdResource );
        }

        if ( strResourceType != null )
        {
            request.addParameter( "extendableResourceType", strResourceType );
        }

        MockHttpServletResponse response = new MockHttpServletResponse( );
        new ExtendContent( ).doGet( request, response );

        return response;
    }

    /**
     * Without resource, nothing is rendered nor stored (it used to insert a hit with a null resource: SQL error).
     *
     * @throws Exception
     *             if the servlet fails
     */
    @Test
    public void testBlankResourceRendersNothing( ) throws Exception
    {
        ResourceExtenderDTO extender = newWildcardHitExtender( );

        try
        {
            get( EXTENDER_TYPE, null, null );
            get( EXTENDER_TYPE, " ", RESOURCE_TYPE );
            get( EXTENDER_TYPE, "1", null );
            assertNull( _hitService.findByParameters( null, null ) );
        }
        finally
        {
            _extenderService.remove( extender.getIdExtender( ) );
        }
    }

    /**
     * A resource that does not exist, the wildcard id or a SQL pattern as type create no hit.
     *
     * @throws Exception
     *             if the servlet fails
     */
    @Test
    public void testUnknownResourceCreatesNoHit( ) throws Exception
    {
        assertNotNull( _resourceManager.getExtendableResourceService( RESOURCE_TYPE ), "no resource service for PAGE in the test context" );
        ResourceExtenderDTO extender = newWildcardHitExtender( );

        try
        {
            get( EXTENDER_TYPE, "zz-not-a-page", RESOURCE_TYPE );
            get( EXTENDER_TYPE, "987654", RESOURCE_TYPE );
            get( EXTENDER_TYPE, ResourceExtenderDTOFilter.WILDCARD_ID_RESOURCE, RESOURCE_TYPE );
            get( EXTENDER_TYPE, "1", "%" );
            get( EXTENDER_TYPE, "1", "PA%" );

            assertNull( _hitService.findByParameters( "zz-not-a-page", RESOURCE_TYPE ) );
            assertNull( _hitService.findByParameters( "987654", RESOURCE_TYPE ) );
            assertNull( _hitService.findByParameters( ResourceExtenderDTOFilter.WILDCARD_ID_RESOURCE, RESOURCE_TYPE ) );
            assertNull( _hitService.findByParameters( "1", "%" ) );
            assertNull( _hitService.findByParameters( "1", "PA%" ) );
        }
        finally
        {
            _extenderService.remove( extender.getIdExtender( ) );
            _hitService.removeByResource( "zz-not-a-page", RESOURCE_TYPE );
            _hitService.removeByResource( "987654", RESOURCE_TYPE );
            _hitService.removeByResource( "1", "%" );
            _hitService.removeByResource( "1", "PA%" );
        }
    }

    /**
     * An existing page is still counted (page 1 exists in the test database).
     *
     * @throws Exception
     *             if the servlet fails
     */
    @Test
    public void testExistingResourceIsRendered( ) throws Exception
    {
        ResourceExtenderDTO extender = newWildcardHitExtender( );
        boolean bHitBefore = _hitService.findByParameters( "1", RESOURCE_TYPE ) != null;

        try
        {
            get( EXTENDER_TYPE, "1", RESOURCE_TYPE );
            assertNotNull( _hitService.findByParameters( "1", RESOURCE_TYPE ) );
        }
        finally
        {
            _extenderService.remove( extender.getIdExtender( ) );

            if ( !bHitBefore )
            {
                _hitService.removeByResource( "1", RESOURCE_TYPE );
            }
        }
    }

    /**
     * A page restricted to a role the visitor does not hold is not rendered (same rule as the portal: Page.isVisible).
     */
    @Test
    public void testPageNotVisibleIsNotRendered( )
    {
        Page restricted = new Page( )
        {
            private static final long serialVersionUID = 1L;

            @Override
            public boolean isVisible( HttpServletRequest request )
            {
                return false;
            }
        };
        restricted.setId( 42 );

        Page open = new Page( );
        open.setId( 43 );

        ResourceExtenderDTO extender = new ResourceExtenderDTO( );
        extender.setExtenderType( EXTENDER_TYPE );
        extender.setExtendableResourceType( RESOURCE_TYPE );

        extender.setIdExtendableResource( "42" );
        assertFalse( ExtendContent.isExistingResource( extender, pageManager( restricted ), new MockHttpServletRequest( ) ) );
        extender.setIdExtendableResource( "43" );
        assertTrue( ExtendContent.isExistingResource( extender, pageManager( open ), new MockHttpServletRequest( ) ) );
    }

    private static IExtendableResourceManager pageManager( Page page )
    {
        return new IExtendableResourceManager( )
        {
            @Override
            public List<IExtendableResourceService> getExtendableResourceServices( )
            {
                return List.of( );
            }

            @Override
            public IExtendableResourceService getExtendableResourceService( String strResourceType )
            {
                return new PageExtendableResourceService( );
            }

            @Override
            public IExtendableResource getResource( String strIdResource, String strResourceType )
            {
                return page;
            }

            @Override
            public boolean useDefaultExtendableResourceService( String strIdResource, String strResourceType )
            {
                return false;
            }
        };
    }

    private ResourceExtenderDTO newWildcardHitExtender( )
    {
        ResourceExtenderDTO extender = new ResourceExtenderDTO( );
        extender.setExtenderType( EXTENDER_TYPE );
        extender.setIdExtendableResource( ResourceExtenderDTOFilter.WILDCARD_ID_RESOURCE );
        extender.setExtendableResourceType( RESOURCE_TYPE );
        extender.setIsActive( true );
        _extenderService.create( extender );

        return extender;
    }
}
