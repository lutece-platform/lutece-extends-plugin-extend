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
package fr.paris.lutece.plugins.extend.util;

import fr.paris.lutece.portal.service.util.RepeatedErrorLog;
import org.apache.commons.lang3.StringUtils;
import com.fasterxml.jackson.core.JsonParser.Feature;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 *
 * JSONUtils
 *
 */
public final class JSONUtils
{
    private static final Logger LOGGER = LogManager.getLogger( );
    private static final RepeatedErrorLog PARAMETER_ERRORS = new RepeatedErrorLog( LOGGER );
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper( ).configure( Feature.ALLOW_UNQUOTED_FIELD_NAMES, true );

    /**
     * Instantiates a new jSON utils.
     */
    private JSONUtils( )
    {
    }

    /**
     * Parses the parameters.
     *
     * @param strParameters
     *            the str parameters
     * @return the jSON object, or null when there are no parameters or they cannot be read
     */
    public static ObjectNode parseParameters( String strParameters )
    {
        if ( StringUtils.isBlank( strParameters ) )
        {
            return null;
        }

        try
        {
            return OBJECT_MAPPER.readValue( strParameters, ObjectNode.class );
        }
        catch( IllegalArgumentException | JsonProcessingException iae )
        {
            PARAMETER_ERRORS.warnWithoutException( "json", "The parameters of an extender marker in a page are not valid JSON, they are ignored: "
                    + iae.getClass( ).getSimpleName( ) );
        }

        return null;
    }
}
