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
package fr.paris.lutece.plugins.extend.business.extender;

import fr.paris.lutece.plugins.extend.web.action.ResourceExtenderSearchFields;
import fr.paris.lutece.test.mocks.MockHttpServletRequest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * The sort of the extender list only accepts the columns of the list.
 */
public class ResourceExtenderDTOFilterSortTest
{
    private static final String SQL = "SELECT id_extender FROM extend_resource_extender ";

    @Test
    public void testUnknownSortAttributeIsNotWrittenInTheQuery( )
    {
        for ( String strAttribute : new String [ ] {
                "foo", "(SELECT SLEEP(3))", "id_resource; DROP TABLE x", "resource_type DESC, (SELECT 1)"
        } )
        {
            ResourceExtenderDTOFilter filter = new ResourceExtenderDTOFilter( );
            filter.setSortedAttributeName( strAttribute );
            String strQuery = filter.buildSQLQuery( SQL );
            assertFalse( strQuery.contains( "ORDER BY" ), strQuery );
        }
    }

    @Test
    public void testColumnsOfTheListAreSorted( )
    {
        for ( String strAttribute : new String [ ] {
                "extender_type", "id_resource", "resource_type"
        } )
        {
            ResourceExtenderDTOFilter filter = new ResourceExtenderDTOFilter( );
            filter.setSortedAttributeName( strAttribute );
            filter.setAscSort( true );
            assertTrue( filter.buildSQLQuery( SQL ).contains( " ORDER BY " + strAttribute ), strAttribute );
        }
    }

    @Test
    public void testSearchFieldsIgnoreUnknownSortAttribute( )
    {
        ResourceExtenderSearchFields fields = new ResourceExtenderSearchFields( );
        MockHttpServletRequest request = new MockHttpServletRequest( );
        request.addParameter( "sorted_attribute_name", "(SELECT SLEEP(3))" );
        fields.setSortedAttributeName( request );
        assertEquals( "", fields.getSortedAttributeName( ) );

        request = new MockHttpServletRequest( );
        request.addParameter( "sorted_attribute_name", "resource_type" );
        fields.setSortedAttributeName( request );
        assertEquals( "resource_type", fields.getSortedAttributeName( ) );
    }
}
