package com.praveen.crypto.config;

import io.restassured.RestAssured;
import io.restassured.specification.ProxySpecification;

import java.net.URI;

/**
 * Egress proxy setup shared by the Rest Assured tests (TestNG API suite and
 * Cucumber API steps). The sandbox egress proxy requires authentication:
 * credentials come from the https_proxy environment variable, exactly like
 * Maven's settings.xml and the local CONNECT forwarder. Sandbox only —
 * on a normal machine with no proxy env vars this is a no-op.
 */
public final class ProxyConfig {

    private ProxyConfig() {
    }

    public static void applyToRestAssured() {
        RestAssured.useRelaxedHTTPSValidation();
        // Prefer the local CONNECT forwarder: it sends Proxy-Authorization
        // pre-emptively, which Apache HttpClient will not do on its own
        // (it waits for a 407 challenge the egress proxy answers with a
        // connection reset instead).
        if (isListening("127.0.0.1", 18080)) {
            RestAssured.proxy("127.0.0.1", 18080);
            return;
        }
        String envProxy = System.getenv("https_proxy");
        if (envProxy == null || envProxy.isBlank()) {
            envProxy = System.getenv("HTTPS_PROXY");
        }
        if (envProxy == null || envProxy.isBlank()) {
            return;
        }
        URI uri = URI.create(envProxy);
        String userInfo = uri.getUserInfo();
        if (userInfo != null && userInfo.contains(":")) {
            String[] parts = userInfo.split(":", 2);
            RestAssured.proxy(new ProxySpecification(uri.getHost(), uri.getPort(), "http")
                    .withAuth(parts[0], parts[1]));
        } else {
            RestAssured.proxy(uri.getHost(), uri.getPort());
        }
    }

    private static boolean isListening(String host, int port) {
        try (java.net.Socket s = new java.net.Socket(host, port)) {
            return true;
        } catch (java.io.IOException e) {
            return false;
        }
    }
}
