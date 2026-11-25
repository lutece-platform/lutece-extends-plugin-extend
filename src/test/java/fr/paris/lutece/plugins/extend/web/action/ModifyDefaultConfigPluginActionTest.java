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
package fr.paris.lutece.plugins.extend.web.action;

import fr.paris.lutece.plugins.extend.business.extender.ResourceExtenderDTO;
import fr.paris.lutece.plugins.extend.service.ExtendableResourceResourceIdService;
import fr.paris.lutece.portal.business.rbac.RBAC;
import fr.paris.lutece.portal.business.rbac.RBACHome;
import fr.paris.lutece.portal.business.rbac.RBACRole;
import fr.paris.lutece.portal.business.user.AdminUser;
import fr.paris.lutece.test.LuteceTestCase;
import fr.paris.lutece.test.mocks.MockHttpServletRequest;

import jakarta.inject.Inject;

import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;

/**
 * The « modify default configuration » button is shown to the users the default configuration screen accepts.
 */
public class ModifyDefaultConfigPluginActionTest extends LuteceTestCase
{
    private static final String ROLE = "e2e_ex11_extend_config";

    @Inject
    private ModifyDefaultConfigPluginAction _action;

    @Test
    public void testButtonShownWithThePermissionOfTheScreen( )
    {
        RBAC rbac = new RBAC( );
        rbac.setRoleKey( ROLE );
        rbac.setResourceTypeKey( ResourceExtenderDTO.RESOURCE_TYPE );
        rbac.setResourceId( RBAC.WILDCARD_RESOURCES_ID );
        rbac.setPermissionKey( ExtendableResourceResourceIdService.PERMISSION_MODIFY_CONFIGURATION );
        RBACHome.create( rbac );

        try
        {
            AdminUser user = new AdminUser( );
            Map<String, RBACRole> roles = new HashMap<>( );
            roles.put( ROLE, new RBACRole( ROLE, ROLE ) );
            user.setRoles( roles );

            Map<String, Object> model = new HashMap<>( );
            _action.fillModel( new MockHttpServletRequest( ), user, model );
            assertEquals( Boolean.TRUE, model.get( "permissionModifyConfig" ) );

            model.clear( );
            _action.fillModel( new MockHttpServletRequest( ), new AdminUser( ), model );
            assertEquals( Boolean.FALSE, model.get( "permissionModifyConfig" ) );
        }
        finally
        {
            RBACHome.removeForRoleKey( ROLE );
        }
    }
}
