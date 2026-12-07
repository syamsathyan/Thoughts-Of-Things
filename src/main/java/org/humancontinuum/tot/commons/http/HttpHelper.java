/*
 * Copyright 2014 Syam Sathyan.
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
package org.humancontinuum.tot.commons.http;

import org.humancontinuum.tot.commons.io.StreamHelper;

import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Map;

/**
 * Small HTTP helpers built on {@link HttpURLConnection}.
 * <p>
 * Every request uses a connect timeout and a read timeout, so a server that does not answer
 * cannot block the caller forever. A timeout raises {@link java.net.SocketTimeoutException},
 * which is an {@link IOException}.
 * <p>
 * Timeouts are chosen per call. Methods without a {@link Timeouts} argument use {@link Timeouts#DEFAULT}
 * ({@value Timeouts#DEFAULT_CONNECT_MS} ms to connect, {@value Timeouts#DEFAULT_READ_MS} ms between reads).
 * To use other values, pass a {@link Timeouts} to the matching overload:
 * <pre>{@code
 * HttpHelper.GET(url, headers, new HttpHelper.Timeouts(2_000, 5_000));
 * }</pre>
 * There is no shared or mutable timeout setting, so one caller cannot change the timeouts of another.
 *
 * @author Syam Sathyan
 */
public class HttpHelper {

    private static final String GET = "GET";
    private static final String POST = "POST";
    private static final String PUT = "PUT";
    private static final String DELETE = "DELETE";
    private static final String USER_AGENT = "Mozilla/5.0";

    /**
     * Immutable connect and read timeouts for a single request, in milliseconds.
     * A value of 0 means wait without limit.
     *
     * @param connectMillis time allowed to open a connection
     * @param readMillis    time allowed to wait for data while reading the response
     */
    public record Timeouts(int connectMillis, int readMillis) {

        /** Default connect timeout, in milliseconds. */
        public static final int DEFAULT_CONNECT_MS = 10_000;
        /** Default read timeout, in milliseconds. */
        public static final int DEFAULT_READ_MS = 30_000;

        /** The timeouts used when a method is called without a {@code Timeouts} argument. */
        public static final Timeouts DEFAULT = new Timeouts(DEFAULT_CONNECT_MS, DEFAULT_READ_MS);

        /**
         * @throws IllegalArgumentException if either value is negative
         */
        public Timeouts {
            if (connectMillis < 0 || readMillis < 0) {
                throw new IllegalArgumentException(
                        "Timeouts must be >= 0, got connect=" + connectMillis + ", read=" + readMillis);
            }
        }
    }

    private static HttpURLConnection open(String url, Timeouts timeouts) throws IOException {
        if (timeouts == null) {
            throw new IllegalArgumentException("timeouts must not be null, use Timeouts.DEFAULT");
        }
        HttpURLConnection con = (HttpURLConnection) new URL(url).openConnection();
        con.setConnectTimeout(timeouts.connectMillis());
        con.setReadTimeout(timeouts.readMillis());
        return con;
    }

    // ########### GET #############

    public static int GET(String url, Map<String, String> headers) throws IOException {
        return GET(url, headers, Timeouts.DEFAULT);
    }

    public static int GET(String url, Map<String, String> headers, Timeouts timeouts) throws IOException {
        HttpURLConnection con = open(url, timeouts);
        con.setRequestMethod(GET);
        con.setRequestProperty("User-Agent", USER_AGENT);
        if (headers != null) {
            for (Map.Entry<String, String> entry : headers.entrySet()) {
                con.setRequestProperty(entry.getKey(), entry.getValue());
            }
        }
        return con.getResponseCode();
    }

    public static String GETContent(String url, Map<String, String> headers) throws IOException {
        return GETContent(url, headers, Timeouts.DEFAULT);
    }

    public static String GETContent(String url, Map<String, String> headers, Timeouts timeouts) throws IOException {
        HttpURLConnection con = open(url, timeouts);
        con.setRequestMethod(GET);
        con.setRequestProperty("User-Agent", USER_AGENT);
        int responseCode = con.getResponseCode();
        if (responseCode == HttpURLConnection.HTTP_OK) { // success
            BufferedReader in = new BufferedReader(new InputStreamReader(
                    con.getInputStream()));
            String inputLine;
            StringBuilder response = new StringBuilder();

            while ((inputLine = in.readLine()) != null) {
                response.append(inputLine);
            }
            in.close();
            return response.toString();
        } else {
            throw new IOException("Invalid Response");
        }
    }

    public final static InputStream GETStream(String url, Map<String, String> headers) throws IOException {
        return GETStream(url, headers, Timeouts.DEFAULT);
    }

    /**
     * The read timeout also applies to every later read from the returned stream.
     */
    public final static InputStream GETStream(String url, Map<String, String> headers, Timeouts timeouts) throws IOException {
        HttpURLConnection con = open(url, timeouts);
        con.setRequestMethod(GET);
        con.setRequestProperty("User-Agent", USER_AGENT);
        if (headers != null) {
            for (Map.Entry<String, String> entry : headers.entrySet()) {
                con.setRequestProperty(entry.getKey(), entry.getValue());
            }
        }
        return con.getInputStream();
    }

    // ########### POST #############

    public final static String POST_Json(String url, InputStream input, Map<String, String> headers) throws IOException {
        return POST_Json(url, input, headers, Timeouts.DEFAULT);
    }

    public final static String POST_Json(String url, InputStream input, Map<String, String> headers, Timeouts timeouts) throws IOException {
        HttpURLConnection con = open(url, timeouts);
        if (headers != null) {
            for (Map.Entry<String, String> entry : headers.entrySet()) {
                con.setRequestProperty(entry.getKey(), entry.getValue());
            }
        }
        con.setDoOutput(true);
        con.setDoInput(true);
        con.setInstanceFollowRedirects(false);
        con.setRequestMethod(POST);
        con.setRequestProperty("User-Agent", USER_AGENT);
        con.setRequestProperty("Content-Type", "application/json");
        con.setRequestProperty("charset", "utf-8");
        con.setRequestProperty("Content-Length", "" + -1);
        con.setUseCaches(false);

        //Copy Streams
        return copyStream_Bidirectional(con, input);
    }

    public final static String POST(String url, InputStream input, Map<String, String> headers) throws IOException {
        return POST(url, input, headers, Timeouts.DEFAULT);
    }

    public final static String POST(String url, InputStream input, Map<String, String> headers, Timeouts timeouts) throws IOException {
        HttpURLConnection con = open(url, timeouts);
        if (headers != null) {
            for (Map.Entry<String, String> entry : headers.entrySet()) {
                con.setRequestProperty(entry.getKey(), entry.getValue());
            }
        }
        con.setDoOutput(true);
        con.setDoInput(true);
        con.setInstanceFollowRedirects(false);
        con.setRequestMethod(POST);
        con.setRequestProperty("User-Agent", USER_AGENT);
        con.setRequestProperty("Content-Length", "" + -1);
        con.setUseCaches(false);
        //Copy Streams
        return copyStream_Bidirectional(con, input);
    }

    // ########### PUT #############

    public static int PUT(String url, String content, Map<String, String> headers) throws IOException {
        return PUT(url, content, headers, Timeouts.DEFAULT);
    }

    public static int PUT(String url, String content, Map<String, String> headers, Timeouts timeouts) throws IOException {
        // Create the connection and use it to upload the new object using the pre-signed URL
        HttpURLConnection con = open(url, timeouts);
        if (headers != null) {
            for (Map.Entry<String, String> entry : headers.entrySet()) {
                con.setRequestProperty(entry.getKey(), entry.getValue());
            }
        }
        con.setDoOutput(true);
        con.setRequestMethod(PUT);
        con.setRequestProperty("User-Agent", USER_AGENT);
        con.setUseCaches(false);
        OutputStreamWriter out = new OutputStreamWriter(con.getOutputStream());
        out.write(content);
        out.close();
        // Check the HTTP response code. To complete the upload and make the object available,
        // you must interact with the connection object in some way.
        return con.getResponseCode();
    }

    // ########### DELETE #############

    public final static int DELETE(String url, Map<String, String> headers) throws IOException {
        return DELETE(url, headers, Timeouts.DEFAULT);
    }

    public final static int DELETE(String url, Map<String, String> headers, Timeouts timeouts) throws IOException {
        HttpURLConnection con = open(url, timeouts);
        con.setRequestMethod(DELETE);
        con.setRequestProperty("User-Agent", USER_AGENT);
        if (headers != null) {
            for (Map.Entry<String, String> entry : headers.entrySet()) {
                con.setRequestProperty(entry.getKey(), entry.getValue());
            }
        }
        // Check the HTTP response code. To complete the upload and make the object available,
        // you must interact with the connection object in some way.
        return con.getResponseCode();
    }

    //########### PRIVATE STREAM Copiers #############
    private final static String copyStream_Bidirectional(HttpURLConnection con, InputStream ins) throws IOException {
        //Write Body
        OutputStream ous = con.getOutputStream();
        StreamHelper.copy(ins, ous);
        ous.flush();
        //Read response
        StringWriter sw = new StringWriter();
        InputStream responseStream = con.getInputStream();
        InputStreamReader in = new InputStreamReader(responseStream);
        StreamHelper.copy(in, sw);
        return sw.toString();
    }
}
