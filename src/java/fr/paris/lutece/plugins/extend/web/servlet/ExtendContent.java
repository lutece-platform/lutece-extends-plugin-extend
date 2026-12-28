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
package fr.paris.lutece.plugins.extend.web.servlet;

import fr.paris.lutece.plugins.extend.business.extender.ResourceExtenderDTO;
import fr.paris.lutece.plugins.extend.business.extender.ResourceExtenderDTOFilter;
import fr.paris.lutece.plugins.extend.service.IExtendableResourceManager;
import fr.paris.lutece.portal.business.page.Page;
import fr.paris.lutece.portal.service.resource.IExtendableResource;
import fr.paris.lutece.plugins.extend.service.extender.IResourceExtenderService;
import fr.paris.lutece.plugins.extend.service.extender.ResourceExtenderService;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import org.apache.commons.beanutils.BeanUtils;
import org.apache.commons.lang3.StringUtils;

import java.io.IOException;
import java.io.PrintWriter;

import java.lang.reflect.InvocationTargetException;
import java.nio.charset.StandardCharsets;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.enterprise.inject.spi.CDI;

/**
 *
 * ExtendContent
 *
 */
public class ExtendContent extends HttpServlet
{
    private static final Logger LOGGER = LogManager.getLogger( );
    private static final long serialVersionUID = 21000508333817457L;
    private static final String CONTENT_TYPE_HTML = "text/html";
    private static final String SQL_PATTERN_CHARACTERS = "%*";

    /**
     * {@inheritDoc}
     */
    @Override
    protected void doGet( HttpServletRequest request, HttpServletResponse response ) throws ServletException, IOException
    {
        ResourceExtenderDTO resourceExtender = new ResourceExtenderDTO( );

        try
        {
            BeanUtils.populate( resourceExtender, request.getParameterMap( ) );
        }
        catch( IllegalAccessException e )
        {
            LOGGER.error( "The parameters of the request cannot be copied in the extender to display", e );
        }
        catch( InvocationTargetException e )
        {
            LOGGER.error( "The parameters of the request cannot be copied in the extender to display", e );
        }

        response.setContentType( CONTENT_TYPE_HTML );
        response.setCharacterEncoding( StandardCharsets.UTF_8.name( ) );

        if ( !isExistingResource( resourceExtender, CDI.current( ).select( IExtendableResourceManager.class ).get( ), request ) )
        {
            return;
        }

        IResourceExtenderService extenderService = CDI.current( ).select( ResourceExtenderService.class ).get( );
        String strHtml = extenderService.getContent( resourceExtender.getIdExtendableResource( ), resourceExtender.getExtendableResourceType( ),
                resourceExtender.getExtenderType( ), resourceExtender.getParameters( ), request );

        PrintWriter out = response.getWriter( );
        out.println( strHtml );
    }

    /**
     * Tells whether the request names one resource that can be extended: an extender type, a resource id and a resource type, none of them
     * blank, no wildcard id nor SQL pattern in the type, and a resource that exists when a service of its type can look it up. The servlet is
     * anonymous: without this check, any request would create hits and history rows for invented resources, or fail on a null resource.
     *
     * @param resourceExtender
     *            the extender read from the request
     * @param resourceManager
     *            the manager of the extendable resources
     * @param request
     *            the request
     * @return true if the extenders of the resource can be rendered
     */
    static boolean isExistingResource( ResourceExtenderDTO resourceExtender, IExtendableResourceManager resourceManager, HttpServletRequest request )
    {
        String strIdResource = resourceExtender.getIdExtendableResource( );
        String strResourceType = resourceExtender.getExtendableResourceType( );

        if ( StringUtils.isAnyBlank( resourceExtender.getExtenderType( ), strIdResource, strResourceType )
                || ResourceExtenderDTOFilter.WILDCARD_ID_RESOURCE.equals( strIdResource ) || StringUtils.containsAny( strResourceType, SQL_PATTERN_CHARACTERS ) )
        {
            return false;
        }

        if ( resourceManager.getExtendableResourceService( strResourceType ) == null )
        {
            return true;
        }

        // the page service of the core returns an empty page (id 0) for an unknown id
        IExtendableResource resource = resourceManager.getResource( strIdResource, strResourceType );

        if ( ( resource == null ) || !strIdResource.equals( resource.getIdExtendableResource( ) ) )
        {
            return false;
        }

        // a page restricted to a role the visitor does not hold: same rule as the portal
        return !( resource instanceof Page ) || ( (Page) resource ).isVisible( request );
    }
}
