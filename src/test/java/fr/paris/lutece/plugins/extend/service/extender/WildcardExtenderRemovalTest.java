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
package fr.paris.lutece.plugins.extend.service.extender;

import fr.paris.lutece.plugins.extend.business.extender.ResourceExtenderDTO;
import fr.paris.lutece.plugins.extend.business.extender.ResourceExtenderDTOFilter;
import fr.paris.lutece.plugins.extend.business.extender.history.ResourceExtenderHistoryFilter;
import fr.paris.lutece.plugins.extend.modules.hit.business.Hit;
import fr.paris.lutece.plugins.extend.modules.hit.service.IHitService;
import fr.paris.lutece.plugins.extend.service.extender.history.IResourceExtenderHistoryService;
import fr.paris.lutece.test.LuteceTestCase;

import jakarta.inject.Inject;

import org.junit.jupiter.api.Test;

/**
 * Removing an extender on all the resources of a type keeps the hits and the history of the resources that keep their own extender.
 */
public class WildcardExtenderRemovalTest extends LuteceTestCase
{
    private static final String EXTENDER_TYPE = "hit";
    private static final String RESOURCE_TYPE = "PAGE";
    private static final String ID_KEPT = "424250";
    private static final String ID_WILDCARD_ONLY = "424251";

    @Inject
    private IResourceExtenderService _extenderService;
    @Inject
    private IHitService _hitService;
    @Inject
    private IResourceExtenderHistoryService _historyService;

    @Test
    public void testRemovingWildcardKeepsDataOfSpecificExtenders( )
    {
        ResourceExtenderDTO specific = newExtender( ID_KEPT );
        ResourceExtenderDTO wildcard = newExtender( ResourceExtenderDTOFilter.WILDCARD_ID_RESOURCE );

        try
        {
            for ( String strId : new String [ ] {
                    ID_KEPT, ID_WILDCARD_ONLY
            } )
            {
                Hit hit = new Hit( );
                hit.setIdExtendableResource( strId );
                hit.setExtendableResourceType( RESOURCE_TYPE );
                hit.setNbHits( 3 );
                _hitService.create( hit );
                _historyService.create( EXTENDER_TYPE, strId, RESOURCE_TYPE, "guid" );
            }

            assertNotNull( _hitService.findByParameters( ID_KEPT, RESOURCE_TYPE ), "hit created" );

            // what ResourceExtenderJspBean.doRemoveResourceExtender does
            _extenderService.remove( wildcard.getIdExtender( ) );
            assertNotNull( _hitService.findByParameters( ID_KEPT, RESOURCE_TYPE ), "hit kept after removing the extender row" );
            _extenderService.doDeleteResourceAddOn( wildcard );
            _historyService.removeByResource( EXTENDER_TYPE, ResourceExtenderDTOFilter.WILDCARD_ID_RESOURCE, RESOURCE_TYPE );

            assertNotNull( _hitService.findByParameters( ID_KEPT, RESOURCE_TYPE ), "hits of the resource with its own extender" );
            assertEquals( 1, countHistory( ID_KEPT ), "history of the resource with its own extender" );
            assertNull( _hitService.findByParameters( ID_WILDCARD_ONLY, RESOURCE_TYPE ) );
            assertEquals( 0, countHistory( ID_WILDCARD_ONLY ) );
        }
        finally
        {
            _extenderService.remove( specific.getIdExtender( ) );
            _extenderService.remove( wildcard.getIdExtender( ) );
            _hitService.removeByResource( ID_KEPT, RESOURCE_TYPE );
            _hitService.removeByResource( ID_WILDCARD_ONLY, RESOURCE_TYPE );
            _historyService.removeByResource( EXTENDER_TYPE, ID_KEPT, RESOURCE_TYPE );
            _historyService.removeByResource( EXTENDER_TYPE, ID_WILDCARD_ONLY, RESOURCE_TYPE );
        }
    }

    private int countHistory( String strIdResource )
    {
        ResourceExtenderHistoryFilter filter = new ResourceExtenderHistoryFilter( );
        filter.setExtenderType( EXTENDER_TYPE );
        filter.setIdExtendableResource( strIdResource );
        filter.setExtendableResourceType( RESOURCE_TYPE );

        return _historyService.findByFilter( filter ).size( );
    }

    private ResourceExtenderDTO newExtender( String strIdResource )
    {
        ResourceExtenderDTO extender = new ResourceExtenderDTO( );
        extender.setExtenderType( EXTENDER_TYPE );
        extender.setIdExtendableResource( strIdResource );
        extender.setExtendableResourceType( RESOURCE_TYPE );
        extender.setIsActive( true );
        _extenderService.create( extender );

        return extender;
    }
}
