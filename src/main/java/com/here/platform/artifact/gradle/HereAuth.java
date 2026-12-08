/*
 * Copyright (C) 2019-2026 HERE Europe B.V.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
 * SPDX-License-Identifier: Apache-2.0
 * License-Filename: LICENSE
 */
package com.here.platform.artifact.gradle;

import com.here.account.auth.JwtClientAssertionProvider;
import com.here.account.auth.provider.FromProperties;
import com.here.account.http.HttpProvider;
import com.here.account.http.apache.ApacheHttpClientProvider;
import com.here.account.oauth2.ClientAuthorizationRequestProvider;
import com.here.account.oauth2.HereAccount;
import com.here.account.oauth2.TokenEndpoint;
import com.here.account.util.SettableSystemClock;
import org.apache.http.client.config.RequestConfig;
import org.apache.http.impl.client.HttpClientBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Properties;

/**
 * Responsible for a handling of HERE authentication
 */
public class HereAuth {

    private static final Logger LOG = LoggerFactory.getLogger(HereAuth.class);

    private static final int OAUTH_CONNECTION_TIMEOUT_IN_MS = 20000;

    private static final int OAUTH_REQUEST_TIMEOUT_IN_MS = 20000;

    private static final String HERE_ENDPOINT_URL_KEY = "here.token.endpoint.url";

    private static HereAuth INSTANCE;

    private Properties hereCredentials;

    HereAuth(CredentialsResolver credentialsResolver) {
        this.hereCredentials = credentialsResolver.resolveCredentials();
    }

    /**
     * Get or create singleton instance
     * 
     * @return HereAuth instance
     */
    public static HereAuth getInstance() {
        if (INSTANCE == null) {
            INSTANCE = new HereAuth(new CredentialsResolver());
        }
        return INSTANCE;
    }

    /**
     * Return token endpoint URL based on resolved credentials
     * 
     * @return token endpoint URL
     */
    public String getTokenEndpointUrl() {
        return hereCredentials.getProperty(HERE_ENDPOINT_URL_KEY);
    }

    /**
     * Request new bearer token
     * 
     * @return token
     */
    public String getToken() {
        ClientAuthorizationRequestProvider provider = createClientAuthorizationRequestProvider(hereCredentials);
        TokenEndpoint tokenEndpoint = HereAccount.getTokenEndpoint(createHttpProvider(), provider);
        return tokenEndpoint.requestToken(provider.getNewAccessTokenRequest()).getAccessToken();
    }

    /**
     * OAuth 2.1 {@code private_key_jwt} when {@code here.auth.method=private_key_jwt}, OAuth 2.0 client credentials
     * otherwise
     */
    static ClientAuthorizationRequestProvider createClientAuthorizationRequestProvider(Properties properties) {
        if (CredentialsResolver.isPrivateKeyJwt(properties)) {
            LOG.debug("Selected OAuth 2.1 private_key_jwt authentication");
            return new JwtClientAssertionProvider(new SettableSystemClock(), properties);
        }
        LOG.debug("Selected OAuth 2.0 client credentials authentication");
        return new FromProperties(new SettableSystemClock(), properties);
    }

    HttpProvider createHttpProvider() {
        RequestConfig.Builder requestConfigBuilder = RequestConfig
            .custom()
            .setConnectTimeout(OAUTH_CONNECTION_TIMEOUT_IN_MS)
            .setConnectionRequestTimeout(OAUTH_REQUEST_TIMEOUT_IN_MS);
        HttpClientBuilder clientBuilder =
                HttpClientBuilder.create().useSystemProperties().setDefaultRequestConfig(requestConfigBuilder.build());
        return ApacheHttpClientProvider
            .builder()
            .setHttpClient(clientBuilder.build())
            .setDoCloseHttpClient(true)
            .build();
    }

}
