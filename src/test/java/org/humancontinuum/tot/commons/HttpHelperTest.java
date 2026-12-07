/*
 * Copyright 2015 sathyasy.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.humancontinuum.tot.commons;

import org.humancontinuum.tot.commons.http.HttpHelper;
import org.humancontinuum.tot.commons.util.StringUtils;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.Timeout;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * These tests call real servers (google.com, httpbin.org).
 * When the machine is offline, or a server cannot be reached, the tests are skipped instead of failing.
 * Each test is also capped by a timeout so a hanging connection cannot block the build.
 *
 * @author sathyasy
 */
public class HttpHelperTest {

    private static final int PROBE_TIMEOUT_MS = 3000;

    private static boolean httpbinReachable;
    private static boolean googleReachable;

    @Rule
    public Timeout perTestTimeout = new Timeout(15, TimeUnit.SECONDS);

    @BeforeClass
    public static void probeNetwork() {
        httpbinReachable = canConnect("httpbin.org", 443);
        googleReachable = canConnect("google.com", 80);
        if (!httpbinReachable || !googleReachable) {
            System.out.println("HttpHelperTest: network unavailable (httpbin=" + httpbinReachable
                    + ", google=" + googleReachable + "), affected tests will be skipped");
        }
    }

    private static boolean canConnect(String host, int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), PROBE_TIMEOUT_MS);
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    /**
     * Runs a network call and skips the test if it fails because of the network
     * (DNS failure, refused connection, socket timeout and similar).
     */
    private static <T> T online(NetworkCall<T> call) {
        try {
            return call.run();
        } catch (IOException e) {
            Assume.assumeNoException("network call failed, skipping", e);
            return null; // unreachable, assumeNoException always throws
        }
    }

    @FunctionalInterface
    private interface NetworkCall<T> {
        T run() throws IOException;
    }

    @Test
    public void testGETContent() {
        Assume.assumeTrue("google.com not reachable", googleReachable);
        String response = online(() -> HttpHelper.GETContent("http://google.com", null));
        assertNotNull(response);
        assertTrue(!StringUtils.isEmpty(response));
    }

    @Test
    public void testGET() {
        Assume.assumeTrue("httpbin.org not reachable", httpbinReachable);
        int responseCode = online(() -> HttpHelper.GET("https://httpbin.org/get", null));
        assertEquals(200, responseCode);
    }

    @Test
    public void testGET_HttpStatusCode_Custom() {
        Assume.assumeTrue("httpbin.org not reachable", httpbinReachable);
        int responseCode = online(() -> HttpHelper.GET("https://httpbin.org/status/500", null));
        assertEquals(500, responseCode);
    }

    @Test
    public void testPOST() {
        Assume.assumeTrue("httpbin.org not reachable", httpbinReachable);
        InputStream targetStream = new ByteArrayInputStream("Hello".getBytes());
        String response = online(() -> HttpHelper.POST("https://httpbin.org/post", targetStream, null));
        assertNotNull(response);
    }

    @Test
    public void testPOSTJson() {
        Assume.assumeTrue("httpbin.org not reachable", httpbinReachable);
        InputStream targetStream = new ByteArrayInputStream("Hello".getBytes());
        String response = online(() -> HttpHelper.POST_Json("https://httpbin.org/post", targetStream, null));
        assertNotNull(response);
    }

    @Test
    public void testPUT() {
        Assume.assumeTrue("httpbin.org not reachable", httpbinReachable);
        int responseCode = online(() -> HttpHelper.PUT("https://httpbin.org/put", "Hello", null));
        assertEquals(200, responseCode);
    }

    @Test
    public void testDELETE() {
        Assume.assumeTrue("httpbin.org not reachable", httpbinReachable);
        int responseCode = online(() -> HttpHelper.DELETE("https://httpbin.org/delete", null));
        assertEquals(200, responseCode);
    }
}
