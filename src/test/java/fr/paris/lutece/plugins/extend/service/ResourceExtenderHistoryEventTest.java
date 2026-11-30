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
package fr.paris.lutece.plugins.extend.service;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import fr.paris.lutece.plugins.extend.service.extender.history.IResourceExtenderHistoryService;
import fr.paris.lutece.portal.business.event.ResourceEvent;
import fr.paris.lutece.portal.service.event.EventAction;
import fr.paris.lutece.portal.service.event.Type;
import fr.paris.lutece.test.LuteceTestCase;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.inject.Inject;

/**
 * Removing the history of an extender of all the resources of a type (wildcard id) fires no update event: the listeners read the id as
 * the one of a single resource
 */
public class ResourceExtenderHistoryEventTest extends LuteceTestCase
{
    private static final String RESOURCE_TYPE = "JUNIT_EXTEND_EVENT";

    @Inject
    private IResourceExtenderHistoryService _historyService;
    @Inject
    private UpdatedResources _updatedResources;

    /**
     * Records the update events of the test resource type
     */
    @ApplicationScoped
    public static class UpdatedResources
    {
        private final List<String> _listIds = new ArrayList<>( );

        public void updated( @Observes @Type( EventAction.UPDATE ) ResourceEvent event )
        {
            if ( RESOURCE_TYPE.equals( event.getTypeResource( ) ) )
            {
                _listIds.add( event.getIdResource( ) );
            }
        }

        List<String> getIds( )
        {
            return _listIds;
        }
    }

    @Test
    public void testNoEventForTheWildcard( )
    {
        _updatedResources.getIds( ).clear( );
        _historyService.removeByResource( "hit", "*", RESOURCE_TYPE );
        assertTrue( _updatedResources.getIds( ).isEmpty( ), "no event for the wildcard id" );

        _historyService.removeByResource( "hit", "42", RESOURCE_TYPE );
        assertEquals( List.of( "42" ), _updatedResources.getIds( ), "event for a single resource" );
    }
}
