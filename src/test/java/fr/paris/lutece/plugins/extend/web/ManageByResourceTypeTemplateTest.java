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
package fr.paris.lutece.plugins.extend.web;

import static org.junit.jupiter.api.Assertions.assertTrue;

import freemarker.cache.FileTemplateLoader;
import freemarker.cache.MultiTemplateLoader;
import freemarker.cache.StringTemplateLoader;
import freemarker.cache.TemplateLoader;
import freemarker.core.HTMLOutputFormat;
import freemarker.template.Configuration;

import java.io.File;
import java.io.StringWriter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

/**
 * The tab « by resource type » offers the enable / disable buttons of an extender whatever its type needs a configuration.
 */
public class ManageByResourceTypeTemplateTest
{
    private static final String TEMPLATES_ROOT = "webapp/WEB-INF/templates";
    private static final String COMMONS = "admin/plugins/extend/extend_commons.html";
    private static final String TEMPLATE = "admin/plugins/extend/manage_resource_extenders_by_resource_type.html";
    private static final String MACROS = "macros.ftl";
    private static final String [ ] NESTED_MACROS = {
            "pageContainer", "pageColumn", "pageHeader", "tform", "btnGroup", "tabs", "tabList", "tabLink", "div", "p", "button", "sort", "modal",
            "modalHeader", "modalBody", "input", "formGroup", "select", "manageFeature", "manageFeatureItem", "manageFeatureItemColumn", "empty",
            "paginationAdmin"
    };

    private static String render( Map<String, Object> model ) throws Exception
    {
        StringBuilder sbMacros = new StringBuilder( );

        for ( String strMacro : NESTED_MACROS )
        {
            sbMacros.append( "<#macro " ).append( strMacro ).append( " rest...><#nested></#macro>" );
        }

        sbMacros.append( "<#macro aButton href='' rest...><a href=\"${href}\"><#nested></a></#macro>" );

        StringTemplateLoader macros = new StringTemplateLoader( );
        macros.putTemplate( MACROS, sbMacros.toString( ) );

        Configuration cfg = new Configuration( Configuration.VERSION_2_3_0 );
        cfg.setOutputFormat( HTMLOutputFormat.INSTANCE );
        cfg.setAutoEscapingPolicy( Configuration.ENABLE_IF_DEFAULT_AUTO_ESCAPING_POLICY );
        cfg.setTemplateLoader( new MultiTemplateLoader( new TemplateLoader [ ] {
                macros, new FileTemplateLoader( new File( TEMPLATES_ROOT ) )
        } ) );
        cfg.addAutoInclude( MACROS );
        cfg.addAutoInclude( COMMONS );

        StringWriter writer = new StringWriter( );
        cfg.getTemplate( TEMPLATE ).process( model, writer );

        return writer.toString( );
    }

    private static Map<String, Object> model( boolean bActive )
    {
        Map<String, Object> model = new HashMap<>( );
        model.put( "resourceExtenderActions", List.of( ) );
        model.put( "filter", Map.of( ) );
        model.put( "extenderTypesForFilter", List.of( ) );
        model.put( "resourceTypesForFilter", List.of( ) );
        model.put( "extenderTypeLabels", Map.of( ) );
        model.put( "resourceTypeLabels", Map.of( ) );
        model.put( "paginator", Map.of( ) );
        model.put( "listExtenders", List.of( Map.of( "key", "hit", "configRequired", false, "historyEnable", true, "stateEnable", true ) ) );
        model.put( "listResourceExtenders", List.of( Map.of( "idExtender", 7, "extenderType", "hit", "idExtendableResource", "*",
                "extendableResourceType", "PAGE", "isActive", bActive ) ) );
        model.put( "mapActionPermissions", Map.of( "7", Map.of( "MODIFY_CONFIG", true, "DELETE", true, "VIEW_INFO", true ) ) );

        return model;
    }

    @Test
    public void testExtenderWithoutConfigurationCanBeDisabledAndEnabled( ) throws Exception
    {
        String strHtml = render( model( true ) );
        assertTrue( strHtml.contains( "view=confirmDisableExtender&amp;idExtender=7" ), strHtml );
        assertTrue( strHtml.contains( "view=confirmRemoveResourceExtender&amp;idExtender=7" ), strHtml );

        strHtml = render( model( false ) );
        assertTrue( strHtml.contains( "view=confirmEnableExtender&amp;idExtender=7" ), strHtml );
    }
}
